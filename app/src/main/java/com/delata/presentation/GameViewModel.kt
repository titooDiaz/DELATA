package com.delata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.delata.DelataApplication
import com.delata.audio.DelataSound
import com.delata.data.repository.RepoResult
import com.delata.data.repository.UserPreferences
import com.delata.domain.game.AwardCalculator
import com.delata.domain.game.GameStateMachine
import com.delata.domain.game.QuestionNormalizer
import com.delata.domain.game.ResultCalculator
import com.delata.domain.model.DelataError
import com.delata.domain.model.GamePhase
import com.delata.domain.model.GameSettings
import com.delata.domain.model.GroupStats
import com.delata.domain.model.LocalQuestion
import com.delata.domain.model.PlayerAward
import com.delata.domain.model.PlayerStatRow
import com.delata.domain.model.QuestionCategory
import com.delata.domain.model.RoomSnapshot
import com.delata.domain.model.SpecialEvent
import com.delata.haptics.DelataHaptic
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EntryMode { CREATE, JOIN }

data class DelataUiState(
    val activeRoomCode: String? = null,
    val myUid: String? = null,
    val entryMode: EntryMode = EntryMode.CREATE,
    val room: RoomSnapshot? = null,
    val remainingSeconds: Int = 0,
    val totalPhaseSeconds: Int = 0,
    val isLoading: Boolean = false,
    val activeError: DelataError? = null,
    val infoToast: String? = null,
    val submittedInCycle: Int = -1,
    val myDraftQuestion: String = "",
    val currentSuggestion: LocalQuestion? = null,
    val selectedSuggestionCategory: QuestionCategory? = null,
    val votedRoundKey: String? = null,
    val mySelectedVoteUid: String? = null,
    val predictedRoundKey: String? = null,
    val mySelectedPredictionUid: String? = null,
    val awards: List<PlayerAward> = emptyList(),
    val playerStats: List<PlayerStatRow> = emptyList(),
    val groupStats: GroupStats? = null,
    val firebaseConfigured: Boolean = false,
    val isEmulatorActive: Boolean = false
)

class GameViewModel(
    private val app: DelataApplication
) : ViewModel() {

    private val prefsRepo = app.preferencesRepository
    private val repo = app.delataRepository
    private val catalog = app.questionCatalog
    val sound = app.soundManager
    val haptics = app.hapticManager

    val prefs: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences()
    )

    private val _uiState = MutableStateFlow(DelataUiState())
    val uiState: StateFlow<DelataUiState> = _uiState.asStateFlow()

    private var roomJob: Job? = null
    private var tickerJob: Job? = null
    private var lastPhaseObserved: GamePhase? = null
    private var lastPlayerCountObserved: Int = 0
    private var lastRoundKeyObserved: String? = null
    private var lastTickSoundSec: Int = -1
    private var coordinatorBusy: Boolean = false
    private var offlineHostUidTracked: String? = null
    private var offlineHostSinceMs: Long = 0L
    private var submittedCycle: Int = -1
    private var submittedCount: Int = 0

    init {
        viewModelScope.launch {
            prefs.collect { p ->
                sound.enabled = p.soundEnabled
                sound.tensionEnabled = p.tensionSoundEnabled
                sound.volume = p.soundVolume
                haptics.enabled = p.hapticsEnabled
                val configured = repo.isConfigured(p.useLocalEmulator, p.emulatorHost)
                _uiState.update {
                    it.copy(
                        firebaseConfigured = configured,
                        isEmulatorActive = repo.isEmulatorActive
                    )
                }
            }
        }
    }

    fun feedbackTap() {
        sound.play(DelataSound.TAP)
        haptics.trigger(DelataHaptic.TAP)
    }

    fun feedbackConfirm() {
        sound.play(DelataSound.CONFIRM)
        haptics.trigger(DelataHaptic.CONFIRM)
    }

    fun feedbackError() {
        sound.play(DelataSound.ERROR)
        haptics.trigger(DelataHaptic.ERROR)
    }

    fun testSoundAndHaptic() {
        sound.play(DelataSound.AWARD)
        haptics.trigger(DelataHaptic.CONFIRM)
    }

    fun clearError() {
        _uiState.update { it.copy(activeError = null) }
    }

    fun clearToast() {
        _uiState.update { it.copy(infoToast = null) }
    }

    fun setEntryMode(mode: EntryMode) {
        _uiState.update { it.copy(entryMode = mode, activeError = null) }
    }

    // --- Preferences ---
    fun setSoundEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setSoundEnabled(v) }
    fun setTensionSoundEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setTensionSoundEnabled(v) }
    fun setSoundVolume(v: Float) = viewModelScope.launch { prefsRepo.setSoundVolume(v) }
    fun setHapticsEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setHapticsEnabled(v) }
    fun setReduceAnimations(v: Boolean) = viewModelScope.launch { prefsRepo.setReduceAnimations(v) }
    fun setDisableParticles(v: Boolean) = viewModelScope.launch { prefsRepo.setDisableParticles(v) }
    fun setUseLocalEmulator(v: Boolean) = viewModelScope.launch { prefsRepo.setUseLocalEmulator(v) }
    fun setEmulatorHost(host: String) = viewModelScope.launch { prefsRepo.setEmulatorHost(host) }
    fun markHowToSeen() = viewModelScope.launch { prefsRepo.markHowToSeen() }

    // --- Room Lifecycle ---
    fun createRoom(name: String, avatarId: String, onSuccess: (String) -> Unit) {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            feedbackError()
            _uiState.update { it.copy(activeError = DelataError.Unexpected("Escribe un nombre de al menos 2 letras.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, activeError = null) }
            prefsRepo.saveProfile(cleanName, avatarId)
            val p = prefs.value
            when (val res = repo.createRoom(cleanName, avatarId, p.useLocalEmulator, p.emulatorHost)) {
                is RepoResult.Ok -> {
                    feedbackConfirm()
                    startObservingRoom(res.value)
                    _uiState.update { it.copy(isLoading = false, activeRoomCode = res.value, myUid = repo.currentUid()) }
                    onSuccess(res.value)
                }
                is RepoResult.Err -> {
                    feedbackError()
                    _uiState.update { it.copy(isLoading = false, activeError = res.error) }
                }
            }
        }
    }

    fun joinRoom(rawCode: String, name: String, avatarId: String, onSuccess: (String) -> Unit) {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            feedbackError()
            _uiState.update { it.copy(activeError = DelataError.Unexpected("Escribe un nombre de al menos 2 letras.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, activeError = null) }
            prefsRepo.saveProfile(cleanName, avatarId)
            val p = prefs.value
            when (val res = repo.joinRoom(rawCode, cleanName, avatarId, p.useLocalEmulator, p.emulatorHost)) {
                is RepoResult.Ok -> {
                    feedbackConfirm()
                    startObservingRoom(res.value)
                    _uiState.update { it.copy(isLoading = false, activeRoomCode = res.value, myUid = repo.currentUid()) }
                    onSuccess(res.value)
                }
                is RepoResult.Err -> {
                    feedbackError()
                    _uiState.update { it.copy(isLoading = false, activeError = res.error) }
                }
            }
        }
    }

    private fun startObservingRoom(code: String) {
        roomJob?.cancel()
        tickerJob?.cancel()
        lastPhaseObserved = null
        lastPlayerCountObserved = 0
        lastRoundKeyObserved = null
        offlineHostUidTracked = null
        offlineHostSinceMs = 0L
        submittedCycle = -1
        submittedCount = 0
        catalog.resetSession()

        roomJob = viewModelScope.launch {
            repo.observeRoom(code).collect { snapshot ->
                onRoomUpdated(code, snapshot)
            }
        }
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(250L)
                val snap = _uiState.value.room ?: continue
                val codeNow = _uiState.value.activeRoomCode ?: continue
                val totalSec = GameStateMachine.durationSecondsFor(snap.gameState.phase, snap.settings)
                val remMs = (snap.gameState.phaseEndsAt - snap.estimatedServerNow).coerceAtLeast(0L)
                val remSec = if (snap.gameState.phaseEndsAt > 0L) ((remMs + 999L) / 1000L).toInt() else 0

                _uiState.update {
                    it.copy(remainingSeconds = remSec, totalPhaseSeconds = totalSec)
                }

                // Subtle countdown ticks in the last 3 seconds of active timed phases
                if (remSec in 1..3 && remSec != lastTickSoundSec &&
                    (snap.gameState.phase == GamePhase.WRITING || snap.gameState.phase == GamePhase.VOTING || snap.gameState.phase == GamePhase.STARTING)
                ) {
                    lastTickSoundSec = remSec
                    sound.play(DelataSound.TICK)
                    haptics.trigger(DelataHaptic.TICK)
                }

                // Check host disconnect takeover & coordinator phase timeout
                maybeHandleCoordinatorTick(codeNow, snap)
            }
        }
    }

    private fun onRoomUpdated(code: String, snapshot: RoomSnapshot) {
        val uid = repo.currentUid()
        if (snapshot.metadata.status == "DELETED") {
            leaveLocally(DelataError.RoomNotFound)
            return
        }
        val self = if (uid != null) snapshot.players[uid] else null
        if (self?.isKicked == true) {
            leaveLocally(DelataError.Kicked)
            return
        }

        val activeCount = snapshot.activePlayers.size
        if (lastPlayerCountObserved in 1 until activeCount && snapshot.gameState.phase == GamePhase.LOBBY) {
            sound.play(DelataSound.PLAYER_JOIN)
            haptics.trigger(DelataHaptic.TAP)
        }
        lastPlayerCountObserved = activeCount

        val phase = snapshot.gameState.phase
        if (phase != lastPhaseObserved) {
            lastTickSoundSec = -1
            when (phase) {
                GamePhase.PRESENTING -> {
                    sound.play(DelataSound.CARD_FLIP)
                    haptics.trigger(DelataHaptic.CONFIRM)
                }
                GamePhase.VOTING -> {
                    sound.play(DelataSound.TRANSITION)
                    haptics.trigger(DelataHaptic.TAP)
                }
                GamePhase.SUSPENSE -> {
                    sound.play(DelataSound.SUSPENSE)
                    haptics.trigger(DelataHaptic.SUSPENSE)
                }
                GamePhase.REVEALING -> {
                    val ev = snapshot.currentResult?.specialEvent ?: SpecialEvent.NONE
                    when (ev) {
                        SpecialEvent.UNANIMITY -> {
                            sound.play(DelataSound.UNANIMITY)
                            haptics.trigger(DelataHaptic.UNANIMITY)
                        }
                        SpecialEvent.SPLIT_GROUP -> {
                            sound.play(DelataSound.TIE)
                            haptics.trigger(DelataHaptic.WARNING)
                        }
                        else -> {
                            sound.play(DelataSound.REVEAL)
                            haptics.trigger(DelataHaptic.REVEAL)
                        }
                    }
                }
                GamePhase.CYCLE_RESULTS -> {
                    sound.play(DelataSound.AWARD)
                    haptics.trigger(DelataHaptic.UNANIMITY)
                }
                else -> {}
            }
            lastPhaseObserved = phase
        }

        val roundKey = snapshot.gameState.roundKey
        if (roundKey != lastRoundKeyObserved) {
            lastRoundKeyObserved = roundKey
            if (phase == GamePhase.PRESENTING || phase == GamePhase.VOTING) {
                _uiState.update {
                    it.copy(
                        mySelectedVoteUid = null,
                        mySelectedPredictionUid = null
                    )
                }
            }
        }

        val awards = if (phase == GamePhase.CYCLE_RESULTS || phase == GamePhase.FINISHED) {
            AwardCalculator.computeAwards(snapshot.activePlayers, snapshot.history)
        } else _uiState.value.awards

        val pStats = if (phase == GamePhase.CYCLE_RESULTS || phase == GamePhase.FINISHED) {
            AwardCalculator.computePlayerStats(snapshot.activePlayers, snapshot.history)
        } else _uiState.value.playerStats

        val gStats = if (phase == GamePhase.CYCLE_RESULTS || phase == GamePhase.FINISHED) {
            AwardCalculator.computeGroupStats(snapshot.activePlayers, snapshot.history)
        } else _uiState.value.groupStats

        _uiState.update {
            it.copy(
                room = snapshot,
                myUid = uid,
                awards = awards,
                playerStats = pStats,
                groupStats = gStats
            )
        }

        // Trigger early advance if coordinator and all connected eligible players completed writing/voting
        val isCoord = uid != null && (snapshot.gameState.coordinatorUid == uid || snapshot.metadata.hostUid == uid)
        if (isCoord && !coordinatorBusy) {
            val connectedUids = snapshot.connectedPlayers.map { it.uid }.toSet()
            val eligible = connectedUids.size.coerceAtLeast(1)
            when (phase) {
                GamePhase.WRITING -> {
                    val doneConnected = snapshot.progress.submittedUids.count { it in connectedUids }
                    if (GameStateMachine.shouldAdvanceEarlyWriting(doneConnected, eligible)) {
                        runCoordinatorAction {
                            val nextState = repo.transitionPhase(code, snapshot, GamePhase.SELECTING, resetProgress = false)
                            if (nextState != null) {
                                repo.buildQueueAndPresentFirst(code, snapshot.copy(gameState = nextState))
                            }
                        }
                    }
                }
                GamePhase.VOTING -> {
                    val votedConnected = snapshot.progress.votedUids.count { it in connectedUids }
                    if (GameStateMachine.shouldAdvanceEarlyVoting(votedConnected, eligible)) {
                        runCoordinatorAction {
                            repo.transitionPhase(code, snapshot, GamePhase.SUSPENSE, resetProgress = false)
                        }
                    }
                }
                else -> {}
            }
        }
    }

    private fun maybeHandleCoordinatorTick(code: String, snapshot: RoomSnapshot) {
        if (coordinatorBusy) return
        val uid = repo.currentUid() ?: return
        val phase = snapshot.gameState.phase
        if (phase == GamePhase.FINISHED) return

        // Reconcile coordinatorUid if current host notices a mismatch.
        if (snapshot.metadata.hostUid == uid && snapshot.gameState.coordinatorUid != uid) {
            runCoordinatorAction {
                repo.reconcileCoordinatorIfHost(code, snapshot)
            }
            return
        }

        // Offline host takeover is active in ALL non-terminal phases with a grace period.
        val hostUid = snapshot.metadata.hostUid
        val hostPlayer = snapshot.players[hostUid]
        if (hostPlayer != null && !hostPlayer.isConnected && hostUid != uid) {
            val nowMs = snapshot.estimatedServerNow
            if (offlineHostUidTracked != hostUid) {
                offlineHostUidTracked = hostUid
                offlineHostSinceMs = nowMs
                return
            }
            if (nowMs - offlineHostSinceMs >= GameStateMachine.HOST_OFFLINE_GRACE_MS) {
                runCoordinatorAction {
                    repo.tryClaimHostIfOffline(code, hostUid, snapshot)
                }
            }
            return
        } else if (offlineHostUidTracked != null) {
            offlineHostUidTracked = null
            offlineHostSinceMs = 0L
        }

        // Phases without automatic timer expiry do not proceed to expiry transitions.
        if (phase == GamePhase.LOBBY || phase == GamePhase.CONFIGURING || phase == GamePhase.CYCLE_RESULTS) return

        val isCoord = snapshot.gameState.coordinatorUid == uid || snapshot.metadata.hostUid == uid
        // Fallback: if coordinator hasn't closed a phase 5s past deadline, oldest connected player may step in.
        val isFallback = GameStateMachine.isPhaseExpired(snapshot.gameState, snapshot.estimatedServerNow, graceMs = 5000L) &&
            snapshot.connectedPlayers.minByOrNull { it.joinedAt }?.uid == uid
        if (!isCoord && !isFallback) return

        val expired = GameStateMachine.isPhaseExpired(snapshot.gameState, snapshot.estimatedServerNow)
        if (!expired) return

        when (phase) {
            GamePhase.STARTING -> runCoordinatorAction {
                val next = GameStateMachine.nextPhaseAfterStart(snapshot.settings)
                repo.transitionPhase(code, snapshot, next, resetProgress = true)
            }
            GamePhase.WRITING -> runCoordinatorAction {
                val nextState = repo.transitionPhase(code, snapshot, GamePhase.SELECTING)
                if (nextState != null) {
                    repo.buildQueueAndPresentFirst(code, snapshot.copy(gameState = nextState))
                }
            }
            GamePhase.SELECTING -> runCoordinatorAction {
                repo.buildQueueAndPresentFirst(code, snapshot)
            }
            GamePhase.PRESENTING -> runCoordinatorAction {
                repo.transitionPhase(code, snapshot, GamePhase.VOTING, resetProgress = true)
            }
            GamePhase.VOTING -> runCoordinatorAction {
                repo.transitionPhase(code, snapshot, GamePhase.SUSPENSE)
            }
            GamePhase.SUSPENSE -> runCoordinatorAction {
                repo.tallyVotesAndReveal(code, snapshot)
            }
            GamePhase.REVEALING -> {
                // Allow host/coordinator to control moving on, OR auto-advance in Lightning mode
                if (snapshot.settings.preset.name == "LIGHTNING") {
                    runCoordinatorAction {
                        repo.presentNextQuestionOrCycleResults(code, snapshot)
                    }
                }
            }
            else -> {}
        }
    }

    private fun runCoordinatorAction(block: suspend () -> Unit) {
        if (coordinatorBusy) return
        coordinatorBusy = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                coordinatorBusy = false
            }
        }
    }

    // --- Lobby Actions ---
    fun toggleReady() {
        val code = _uiState.value.activeRoomCode ?: return
        val uid = _uiState.value.myUid ?: return
        val current = _uiState.value.room?.players?.get(uid)?.isReady ?: true
        feedbackTap()
        viewModelScope.launch { repo.setReady(code, !current) }
    }

    fun updateSettings(settings: GameSettings) {
        val code = _uiState.value.activeRoomCode ?: return
        feedbackTap()
        viewModelScope.launch {
            when (val res = repo.updateSettings(code, settings)) {
                is RepoResult.Ok -> {}
                is RepoResult.Err -> _uiState.update { it.copy(activeError = res.error) }
            }
        }
    }

    fun toggleRoomLocked() {
        val code = _uiState.value.activeRoomCode ?: return
        val locked = _uiState.value.room?.metadata?.locked ?: false
        feedbackTap()
        viewModelScope.launch { repo.setRoomLocked(code, !locked) }
    }

    fun kickPlayer(targetUid: String) {
        val code = _uiState.value.activeRoomCode ?: return
        feedbackTap()
        viewModelScope.launch { repo.kickPlayer(code, targetUid) }
    }

    fun transferHostTo(targetUid: String) {
        val code = _uiState.value.activeRoomCode ?: return
        val myUid = _uiState.value.myUid ?: return
        feedbackConfirm()
        viewModelScope.launch { repo.transferHost(code, myUid, targetUid) }
    }

    fun startGame() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        if (snap.activePlayers.size < snap.settings.minPlayers) {
            feedbackError()
            _uiState.update {
                it.copy(activeError = DelataError.Unexpected("Se necesitan al menos ${snap.settings.minPlayers} jugadores para empezar."))
            }
            return
        }
        feedbackConfirm()
        viewModelScope.launch {
            repo.transitionPhase(
                code = code,
                snapshot = snap,
                targetPhase = GamePhase.STARTING,
                resetProgress = true,
                cycleOverride = snap.gameState.cycle.coerceAtLeast(1),
                roundIndexOverride = 0
            )
        }
    }

    fun openRoomSettings() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        feedbackTap()
        viewModelScope.launch { repo.transitionPhase(code, snap, GamePhase.CONFIGURING) }
    }

    fun closeRoomSettings() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        feedbackTap()
        viewModelScope.launch { repo.transitionPhase(code, snap, GamePhase.LOBBY) }
    }

    // --- Writing Actions ---
    fun updateDraftQuestion(text: String) {
        if (text.length <= QuestionNormalizer.MAX_LENGTH) {
            _uiState.update { it.copy(myDraftQuestion = text) }
        }
    }

    fun requestSuggestion(category: QuestionCategory? = _uiState.value.selectedSuggestionCategory) {
        val maxIntensity = _uiState.value.room?.settings?.intensity ?: com.delata.domain.model.IntensityLevel.FRIENDS
        val pick = catalog.nextSuggestion(category, maxIntensity)
        sound.play(DelataSound.CARD_FLIP)
        haptics.trigger(DelataHaptic.TAP)
        _uiState.update { it.copy(selectedSuggestionCategory = category, currentSuggestion = pick) }
    }

    fun useSuggestion(q: LocalQuestion) {
        val body = QuestionNormalizer.stripPrefix(q.text).take(QuestionNormalizer.MAX_LENGTH)
        feedbackConfirm()
        _uiState.update { it.copy(myDraftQuestion = body, currentSuggestion = null) }
    }

    fun useRandomDirectly() {
        val maxIntensity = _uiState.value.room?.settings?.intensity ?: com.delata.domain.model.IntensityLevel.FRIENDS
        val pick = catalog.nextSuggestion(null, maxIntensity) ?: return
        val body = QuestionNormalizer.stripPrefix(pick.text).take(QuestionNormalizer.MAX_LENGTH)
        feedbackConfirm()
        _uiState.update { it.copy(myDraftQuestion = body, currentSuggestion = null) }
    }

    fun submitMyQuestion() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        val draft = _uiState.value.myDraftQuestion
        val validation = QuestionNormalizer.validate(draft)
        if (validation !is QuestionNormalizer.ValidationResult.Valid) {
            feedbackError()
            _uiState.update { it.copy(activeError = DelataError.Unexpected((validation as QuestionNormalizer.ValidationResult.Invalid).reason)) }
            return
        }
        val cycle = snap.gameState.cycle
        if (submittedCycle != cycle) {
            submittedCycle = cycle
            submittedCount = 0
        }
        val requiredCount = snap.settings.questionsPerPlayer.coerceIn(1, 5)
        val indexToSubmit = submittedCount.coerceIn(0, requiredCount - 1)
        val markDone = (indexToSubmit + 1) >= requiredCount
        viewModelScope.launch {
            when (val res = repo.submitQuestion(code, cycle, draft, markDone = markDone, index = indexToSubmit)) {
                is RepoResult.Ok -> {
                    submittedCount = indexToSubmit + 1
                    sound.play(DelataSound.SUBMIT)
                    haptics.trigger(DelataHaptic.CONFIRM)
                    _uiState.update {
                        it.copy(
                            submittedInCycle = if (markDone) cycle else it.submittedInCycle,
                            myDraftQuestion = ""
                        )
                    }
                }
                is RepoResult.Err -> {
                    feedbackError()
                    _uiState.update { it.copy(activeError = res.error) }
                }
            }
        }
    }

    fun passWritingRound() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        feedbackTap()
        viewModelScope.launch {
            repo.passWriting(code)
            _uiState.update { it.copy(submittedInCycle = snap.gameState.cycle) }
        }
    }

    // --- Voting & Prediction Actions ---
    fun castVote(targetUid: String) {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        val rk = snap.gameState.roundKey
        if (_uiState.value.votedRoundKey == rk && !snap.settings.allowVoteChange) return
        viewModelScope.launch {
            when (val res = repo.castVote(code, rk, targetUid)) {
                is RepoResult.Ok -> {
                    sound.play(DelataSound.VOTE)
                    haptics.trigger(DelataHaptic.CONFIRM)
                    _uiState.update { it.copy(votedRoundKey = rk, mySelectedVoteUid = targetUid) }
                }
                is RepoResult.Err -> {
                    feedbackError()
                    _uiState.update { it.copy(activeError = res.error) }
                }
            }
        }
    }

    fun passVote() = castVote(ResultCalculator.PASS_VOTE)

    fun castPrediction(targetUid: String) {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        val rk = snap.gameState.roundKey
        viewModelScope.launch {
            when (val res = repo.castPrediction(code, rk, targetUid)) {
                is RepoResult.Ok -> {
                    feedbackConfirm()
                    _uiState.update { it.copy(predictedRoundKey = rk, mySelectedPredictionUid = targetUid) }
                }
                is RepoResult.Err -> _uiState.update { it.copy(activeError = res.error) }
            }
        }
    }

    // --- Host Controls during Reveal / Cycle ---
    fun sendReaction(emoji: String) {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        if (!snap.settings.reactionsEnabled) return
        sound.play(DelataSound.TAP)
        haptics.trigger(DelataHaptic.TAP)
        viewModelScope.launch { repo.sendReaction(code, snap.gameState.roundKey, emoji) }
    }

    fun advanceFromReveal() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        feedbackConfirm()
        runCoordinatorAction {
            repo.presentNextQuestionOrCycleResults(code, snap)
        }
    }

    fun skipQuestion() {
        advanceFromReveal()
    }

    fun startAnotherCycle() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        feedbackConfirm()
        runCoordinatorAction {
            repo.startNextCycle(code, snap)
        }
    }

    fun backToLobbyFromStats() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        feedbackTap()
        runCoordinatorAction {
            repo.returnToLobby(code, snap)
        }
    }

    fun finishRoom(onDone: () -> Unit) {
        val code = _uiState.value.activeRoomCode ?: return
        feedbackTap()
        viewModelScope.launch {
            repo.finishAndCloseRoom(code)
            leaveLocally(null)
            onDone()
        }
    }

    fun leaveRoom(onDone: () -> Unit) {
        val code = _uiState.value.activeRoomCode
        val snap = _uiState.value.room
        feedbackTap()
        viewModelScope.launch {
            if (code != null && snap != null) {
                repo.leaveRoom(code, snap)
            }
            leaveLocally(null)
            onDone()
        }
    }

    private fun leaveLocally(error: DelataError?) {
        roomJob?.cancel()
        tickerJob?.cancel()
        roomJob = null
        tickerJob = null
        offlineHostUidTracked = null
        offlineHostSinceMs = 0L
        submittedCycle = -1
        submittedCount = 0
        _uiState.update {
            DelataUiState(
                activeError = error,
                firebaseConfigured = it.firebaseConfigured,
                isEmulatorActive = it.isEmulatorActive
            )
        }
    }

    override fun onCleared() {
        roomJob?.cancel()
        tickerJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(app: DelataApplication): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    GameViewModel(app) as T
            }
    }
}
