package com.delata.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.delata.DelataApplication
import com.delata.audio.DelataSound
import com.delata.data.datasource.QuestionCatalogSource
import com.delata.data.repository.AnonymousSessionResetStatus
import com.delata.data.repository.DelataRoomRepository
import com.delata.data.repository.PreferencesStore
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
import com.delata.domain.model.IntensityLevel
import com.delata.domain.model.LocalQuestion
import com.delata.domain.model.PlayerAward
import com.delata.domain.model.PlayerStatRow
import com.delata.domain.model.QuestionCategory
import com.delata.domain.model.RoomSnapshot
import com.delata.domain.model.SpecialEvent
import com.delata.haptics.DelataHaptic
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EntryMode { CREATE, JOIN }

data class PhaseTimerState(
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0
) {
    companion object {
        val EMPTY = PhaseTimerState()
    }
}

sealed interface DelataUiEffect {
    data class NavigateToRoom(val roomCode: String) : DelataUiEffect
    data object NavigateHome : DelataUiEffect
    data class ShowToast(val message: String) : DelataUiEffect
    data class PlayConfetti(val roundKey: String) : DelataUiEffect
}

data class DelataUiState(
    val activeRoomCode: String? = null,
    val pendingReconnectRoomCode: String? = null,
    val myUid: String? = null,
    val entryMode: EntryMode = EntryMode.CREATE,
    val room: RoomSnapshot? = null,
    val isLoading: Boolean = false,
    val activeError: DelataError? = null,
    val submittedInCycle: Int = -1,
    val submittedQuestionsCycle: Int = -1,
    val submittedQuestionsCount: Int = 0,
    val isSubmittingQuestion: Boolean = false,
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
    private val repo: DelataRoomRepository,
    private val prefsStore: PreferencesStore,
    private val catalog: QuestionCatalogSource,
    private val feedback: FeedbackController,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val tickerIntervalMs: Long = 250L,
    private val coordinator: RoomCoordinator = RoomCoordinator(repo)
) : ViewModel() {

    val prefs: StateFlow<UserPreferences> = prefsStore.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences()
    )

    private val restoredRoomCode: String? =
        savedStateHandle.get<String>(KEY_ACTIVE_ROOM_CODE)?.takeIf { it.isNotBlank() }

    private val restoredEntryMode: EntryMode =
        savedStateHandle.get<String>(KEY_ENTRY_MODE)
            ?.let { runCatching { EntryMode.valueOf(it) }.getOrNull() }
            ?: EntryMode.CREATE

    private val _uiState = MutableStateFlow(
        DelataUiState(
            activeRoomCode = restoredRoomCode,
            entryMode = restoredEntryMode,
            isLoading = restoredRoomCode != null,
            submittedInCycle = savedStateHandle.get<Int>(KEY_SUBMITTED_IN_CYCLE) ?: -1,
            submittedQuestionsCycle = savedStateHandle.get<Int>(KEY_SUBMITTED_CYCLE) ?: -1,
            submittedQuestionsCount = savedStateHandle.get<Int>(KEY_SUBMITTED_COUNT) ?: 0,
            myDraftQuestion = savedStateHandle.get<String>(KEY_DRAFT_QUESTION).orEmpty(),
            votedRoundKey = savedStateHandle.get<String>(KEY_VOTED_ROUND_KEY),
            mySelectedVoteUid = savedStateHandle.get<String>(KEY_SELECTED_VOTE_UID),
            predictedRoundKey = savedStateHandle.get<String>(KEY_PREDICTED_ROUND_KEY),
            mySelectedPredictionUid = savedStateHandle.get<String>(KEY_SELECTED_PREDICTION_UID)
        )
    )
    val uiState: StateFlow<DelataUiState> = _uiState.asStateFlow()

    private val _timerState = MutableStateFlow(PhaseTimerState.EMPTY)
    val timerState: StateFlow<PhaseTimerState> = _timerState.asStateFlow()

    private val _effects = Channel<DelataUiEffect>(Channel.BUFFERED)
    val effects: Flow<DelataUiEffect> = _effects.receiveAsFlow()

    private var roomJob: Job? = null
    private var tickerJob: Job? = null
    private var lastPhaseObserved: GamePhase? = null
    private var lastPlayerCountObserved: Int = 0
    private var lastRoundKeyObserved: String? = null
    private var lastTickSoundSec: Int = -1
    private var lastConfettiRoundKey: String? = savedStateHandle.get<String>(KEY_LAST_CONFETTI_ROUND)
    private var rehydratedRoundKey: String? = null
    private var submittedCycle: Int = savedStateHandle.get<Int>(KEY_SUBMITTED_CYCLE) ?: -1
    private var submittedCount: Int = savedStateHandle.get<Int>(KEY_SUBMITTED_COUNT) ?: 0
    private var isAppInForeground: Boolean = true

    init {
        viewModelScope.launch {
            prefs.collect { p ->
                feedback.applyPreferences(
                    soundEnabled = p.soundEnabled,
                    tensionSoundEnabled = p.tensionSoundEnabled,
                    soundVolume = p.soundVolume,
                    hapticsEnabled = p.hapticsEnabled
                )
            }
        }
        viewModelScope.launch {
            prefsStore.preferences
                .distinctUntilChangedBy { it.useLocalEmulator to it.emulatorHost }
                .collect { p ->
                    val configured = repo.isConfigured(p.useLocalEmulator, p.emulatorHost)
                    _uiState.update {
                        it.copy(
                            firebaseConfigured = configured,
                            isEmulatorActive = repo.isEmulatorActive
                        )
                    }
                }
        }
        viewModelScope.launch {
            val initialPrefs = prefsStore.preferences.first()
            if (restoredRoomCode != null) {
                reconnectFromSavedState(restoredRoomCode, initialPrefs)
            } else {
                val lastCode = initialPrefs.lastActiveRoomCode?.takeIf { it.isNotBlank() }
                if (lastCode != null) {
                    val reconnectable = repo.isRoomReconnectable(
                        rawCode = lastCode,
                        useLocalEmulator = initialPrefs.useLocalEmulator,
                        emulatorHost = initialPrefs.emulatorHost
                    )
                    if (reconnectable) {
                        _uiState.update { it.copy(pendingReconnectRoomCode = lastCode) }
                    } else {
                        prefsStore.setLastActiveRoomCode(null)
                    }
                }
            }
        }
    }

    private suspend fun reconnectFromSavedState(code: String, currentPrefs: UserPreferences) {
        when (val res = repo.reconnectRoom(code, currentPrefs.useLocalEmulator, currentPrefs.emulatorHost)) {
            is RepoResult.Ok -> {
                prefsStore.setLastActiveRoomCode(res.value)
                savedStateHandle[KEY_ACTIVE_ROOM_CODE] = res.value
                startObservingRoom(res.value, preserveRestoredState = true)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        activeRoomCode = res.value,
                        pendingReconnectRoomCode = null,
                        myUid = repo.currentUid()
                    )
                }
                _effects.trySend(DelataUiEffect.NavigateToRoom(res.value))
            }
            is RepoResult.Err -> {
                val kickedError = if (res.error is DelataError.Kicked) res.error else null
                leaveLocally(error = kickedError, emitNavigateHome = true)
                if (kickedError == null) {
                    _effects.trySend(DelataUiEffect.ShowToast("La sala anterior ya no está disponible."))
                }
            }
        }
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        if (isAppInForeground == inForeground) return
        isAppInForeground = inForeground
        feedback.setForeground(inForeground)
        if (!inForeground) {
            tickerJob?.cancel()
            tickerJob = null
        } else {
            val snap = _uiState.value.room
            if (snap != null) {
                updateTimerState(snap, playTickSound = false)
            }
            if (_uiState.value.activeRoomCode != null) {
                startTicker()
            }
        }
    }

    fun feedbackTap() {
        feedback.playSound(DelataSound.TAP)
        feedback.triggerHaptic(DelataHaptic.TAP)
    }

    fun feedbackConfirm() {
        feedback.playSound(DelataSound.CONFIRM)
        feedback.triggerHaptic(DelataHaptic.CONFIRM)
    }

    fun feedbackError() {
        feedback.playSound(DelataSound.ERROR)
        feedback.triggerHaptic(DelataHaptic.ERROR)
    }

    fun testSoundAndHaptic() {
        feedback.playSound(DelataSound.AWARD)
        feedback.triggerHaptic(DelataHaptic.CONFIRM)
    }

    fun clearError() {
        _uiState.update { it.copy(activeError = null) }
    }

    fun setEntryMode(mode: EntryMode) {
        savedStateHandle[KEY_ENTRY_MODE] = mode.name
        _uiState.update { it.copy(entryMode = mode, activeError = null) }
    }

    // --- Preferences ---
    fun setSoundEnabled(v: Boolean) = viewModelScope.launch { prefsStore.setSoundEnabled(v) }
    fun setTensionSoundEnabled(v: Boolean) = viewModelScope.launch { prefsStore.setTensionSoundEnabled(v) }
    fun setSoundVolume(v: Float) = viewModelScope.launch { prefsStore.setSoundVolume(v) }
    fun setHapticsEnabled(v: Boolean) = viewModelScope.launch { prefsStore.setHapticsEnabled(v) }
    fun setReduceAnimations(v: Boolean) = viewModelScope.launch { prefsStore.setReduceAnimations(v) }
    fun setDisableParticles(v: Boolean) = viewModelScope.launch { prefsStore.setDisableParticles(v) }
    fun setUseLocalEmulator(v: Boolean) = viewModelScope.launch { prefsStore.setUseLocalEmulator(v) }
    fun setEmulatorHost(host: String) = viewModelScope.launch { prefsStore.setEmulatorHost(host) }
    fun markHowToSeen() = viewModelScope.launch { prefsStore.markHowToSeen() }

    // --- Room Lifecycle ---
    fun createRoom(name: String, avatarId: String) {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            feedbackError()
            _uiState.update { it.copy(activeError = DelataError.Unexpected("Escribe un nombre de al menos 2 letras.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, activeError = null, pendingReconnectRoomCode = null) }
            prefsStore.saveProfile(cleanName, avatarId)
            val p = prefs.value
            when (val res = repo.createRoom(cleanName, avatarId, p.useLocalEmulator, p.emulatorHost)) {
                is RepoResult.Ok -> {
                    feedbackConfirm()
                    prefsStore.setLastActiveRoomCode(res.value)
                    savedStateHandle[KEY_ACTIVE_ROOM_CODE] = res.value
                    startObservingRoom(res.value, preserveRestoredState = false)
                    _uiState.update { it.copy(isLoading = false, activeRoomCode = res.value, myUid = repo.currentUid()) }
                    _effects.trySend(DelataUiEffect.NavigateToRoom(res.value))
                }
                is RepoResult.Err -> {
                    feedbackError()
                    _uiState.update { it.copy(isLoading = false, activeError = res.error) }
                }
            }
        }
    }

    fun joinRoom(rawCode: String, name: String, avatarId: String) {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            feedbackError()
            _uiState.update { it.copy(activeError = DelataError.Unexpected("Escribe un nombre de al menos 2 letras.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, activeError = null, pendingReconnectRoomCode = null) }
            prefsStore.saveProfile(cleanName, avatarId)
            val p = prefs.value
            when (val res = repo.joinRoom(rawCode, cleanName, avatarId, p.useLocalEmulator, p.emulatorHost)) {
                is RepoResult.Ok -> {
                    feedbackConfirm()
                    prefsStore.setLastActiveRoomCode(res.value)
                    savedStateHandle[KEY_ACTIVE_ROOM_CODE] = res.value
                    startObservingRoom(res.value, preserveRestoredState = false)
                    _uiState.update { it.copy(isLoading = false, activeRoomCode = res.value, myUid = repo.currentUid()) }
                    _effects.trySend(DelataUiEffect.NavigateToRoom(res.value))
                }
                is RepoResult.Err -> {
                    feedbackError()
                    _uiState.update { it.copy(isLoading = false, activeError = res.error) }
                }
            }
        }
    }

    fun reconnectToPendingRoom() {
        val code = _uiState.value.pendingReconnectRoomCode ?: return
        feedbackConfirm()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, activeError = null, pendingReconnectRoomCode = null) }
            val p = prefs.value
            when (val res = repo.reconnectRoom(code, p.useLocalEmulator, p.emulatorHost)) {
                is RepoResult.Ok -> {
                    prefsStore.setLastActiveRoomCode(res.value)
                    savedStateHandle[KEY_ACTIVE_ROOM_CODE] = res.value
                    startObservingRoom(res.value, preserveRestoredState = false)
                    _uiState.update { it.copy(isLoading = false, activeRoomCode = res.value, myUid = repo.currentUid()) }
                    _effects.trySend(DelataUiEffect.NavigateToRoom(res.value))
                }
                is RepoResult.Err -> {
                    feedbackError()
                    prefsStore.setLastActiveRoomCode(null)
                    _uiState.update { it.copy(isLoading = false, activeError = res.error) }
                }
            }
        }
    }

    fun dismissPendingReconnect() {
        feedbackTap()
        _uiState.update { it.copy(pendingReconnectRoomCode = null) }
        viewModelScope.launch { prefsStore.setLastActiveRoomCode(null) }
    }

    private fun startObservingRoom(code: String, preserveRestoredState: Boolean) {
        roomJob?.cancel()
        tickerJob?.cancel()
        coordinator.reset()
        lastPhaseObserved = null
        lastPlayerCountObserved = 0
        lastRoundKeyObserved = null
        lastTickSoundSec = -1
        rehydratedRoundKey = null

        if (!preserveRestoredState) {
            submittedCycle = -1
            submittedCount = 0
            lastConfettiRoundKey = null
            savedStateHandle.remove<Int>(KEY_SUBMITTED_CYCLE)
            savedStateHandle.remove<Int>(KEY_SUBMITTED_COUNT)
            savedStateHandle.remove<Int>(KEY_SUBMITTED_IN_CYCLE)
            savedStateHandle.remove<String>(KEY_DRAFT_QUESTION)
            savedStateHandle.remove<String>(KEY_VOTED_ROUND_KEY)
            savedStateHandle.remove<String>(KEY_SELECTED_VOTE_UID)
            savedStateHandle.remove<String>(KEY_PREDICTED_ROUND_KEY)
            savedStateHandle.remove<String>(KEY_SELECTED_PREDICTION_UID)
            savedStateHandle.remove<String>(KEY_LAST_CONFETTI_ROUND)
            _uiState.update {
                it.copy(
                    submittedInCycle = -1,
                    submittedQuestionsCycle = -1,
                    submittedQuestionsCount = 0,
                    isSubmittingQuestion = false,
                    myDraftQuestion = "",
                    votedRoundKey = null,
                    mySelectedVoteUid = null,
                    predictedRoundKey = null,
                    mySelectedPredictionUid = null
                )
            }
        }
        catalog.resetSession()

        roomJob = viewModelScope.launch {
            repo.observeRoom(code).collect { snapshot ->
                onRoomUpdated(code, snapshot)
            }
        }
        if (isAppInForeground) {
            startTicker()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(tickerIntervalMs)
                if (!isAppInForeground) continue
                val snap = _uiState.value.room ?: continue
                val codeNow = _uiState.value.activeRoomCode ?: continue
                updateTimerState(snap, playTickSound = true)
                coordinator.evaluateTick(
                    code = codeNow,
                    uid = repo.currentUid(),
                    snapshot = snap,
                    serverNowMs = serverNow(snap),
                    scope = viewModelScope
                )
            }
        }
    }

    private fun serverNow(snapshot: RoomSnapshot): Long = clockMs() + snapshot.serverTimeOffsetMs

    private fun updateTimerState(snapshot: RoomSnapshot, playTickSound: Boolean) {
        val phase = snapshot.gameState.phase
        val totalSec = GameStateMachine.durationSecondsFor(phase, snapshot.settings)
        val endsAt = snapshot.gameState.phaseEndsAt
        if (totalSec <= 0 || endsAt <= 0L) {
            if (_timerState.value != PhaseTimerState.EMPTY) {
                _timerState.value = PhaseTimerState.EMPTY
            }
            return
        }

        val remMs = (endsAt - serverNow(snapshot)).coerceAtLeast(0L)
        val remSec = ((remMs + 999L) / 1000L).toInt()
        val next = PhaseTimerState(remainingSeconds = remSec, totalSeconds = totalSec)
        if (_timerState.value != next) {
            _timerState.value = next
        }

        // Subtle countdown ticks in the last 3 seconds of active timed phases
        if (playTickSound && isAppInForeground && remSec in 1..3 && remSec != lastTickSoundSec &&
            (phase == GamePhase.WRITING || phase == GamePhase.VOTING || phase == GamePhase.STARTING)
        ) {
            lastTickSoundSec = remSec
            feedback.playSound(DelataSound.TICK)
            feedback.triggerHaptic(DelataHaptic.TICK)
        }
    }

    private fun onRoomUpdated(code: String, snapshot: RoomSnapshot) {
        val uid = repo.currentUid()
        if (snapshot.metadata.status == "DELETED") {
            leaveLocally(DelataError.RoomNotFound, emitNavigateHome = true)
            return
        }
        val self = if (uid != null) snapshot.players[uid] else null
        if (self?.isKicked == true) {
            leaveLocally(DelataError.Kicked, emitNavigateHome = true)
            return
        }

        val activeCount = snapshot.activePlayers.size
        if (lastPlayerCountObserved in 1 until activeCount && snapshot.gameState.phase == GamePhase.LOBBY) {
            feedback.playSound(DelataSound.PLAYER_JOIN)
            feedback.triggerHaptic(DelataHaptic.TAP)
        }
        lastPlayerCountObserved = activeCount

        val phase = snapshot.gameState.phase
        if (phase == GamePhase.WRITING && submittedCycle != snapshot.gameState.cycle) {
            submittedCycle = snapshot.gameState.cycle
            submittedCount = 0
            savedStateHandle[KEY_SUBMITTED_CYCLE] = submittedCycle
            savedStateHandle[KEY_SUBMITTED_COUNT] = 0
        }
        if (phase != lastPhaseObserved) {
            lastTickSoundSec = -1
            when (phase) {
                GamePhase.PRESENTING -> {
                    feedback.playSound(DelataSound.CARD_FLIP)
                    feedback.triggerHaptic(DelataHaptic.CONFIRM)
                }
                GamePhase.VOTING -> {
                    feedback.playSound(DelataSound.TRANSITION)
                    feedback.triggerHaptic(DelataHaptic.TAP)
                }
                GamePhase.SUSPENSE -> {
                    feedback.playSound(DelataSound.SUSPENSE)
                    feedback.triggerHaptic(DelataHaptic.SUSPENSE)
                }
                GamePhase.REVEALING -> {
                    val ev = snapshot.currentResult?.specialEvent ?: SpecialEvent.NONE
                    when (ev) {
                        SpecialEvent.UNANIMITY -> {
                            feedback.playSound(DelataSound.UNANIMITY)
                            feedback.triggerHaptic(DelataHaptic.UNANIMITY)
                        }
                        SpecialEvent.SPLIT_GROUP -> {
                            feedback.playSound(DelataSound.TIE)
                            feedback.triggerHaptic(DelataHaptic.WARNING)
                        }
                        else -> {
                            feedback.playSound(DelataSound.REVEAL)
                            feedback.triggerHaptic(DelataHaptic.REVEAL)
                        }
                    }
                }
                GamePhase.CYCLE_RESULTS -> {
                    feedback.playSound(DelataSound.AWARD)
                    feedback.triggerHaptic(DelataHaptic.UNANIMITY)
                }
                else -> {}
            }
            lastPhaseObserved = phase
        }

        val roundKey = snapshot.gameState.roundKey
        if (phase == GamePhase.REVEALING) {
            val res = snapshot.currentResult
            if (res != null && res.roundKey == roundKey && res.totalVotes > 0 && !res.isTie && lastConfettiRoundKey != res.roundKey) {
                lastConfettiRoundKey = res.roundKey
                savedStateHandle[KEY_LAST_CONFETTI_ROUND] = res.roundKey
                _effects.trySend(DelataUiEffect.PlayConfetti(res.roundKey))
            }
        }

        if (roundKey != lastRoundKeyObserved) {
            lastRoundKeyObserved = roundKey
            if (phase == GamePhase.PRESENTING || phase == GamePhase.VOTING) {
                val keepVote = _uiState.value.votedRoundKey == roundKey
                val keepPred = _uiState.value.predictedRoundKey == roundKey
                if (!keepVote) {
                    savedStateHandle.remove<String>(KEY_SELECTED_VOTE_UID)
                    savedStateHandle.remove<String>(KEY_VOTED_ROUND_KEY)
                }
                if (!keepPred) {
                    savedStateHandle.remove<String>(KEY_SELECTED_PREDICTION_UID)
                    savedStateHandle.remove<String>(KEY_PREDICTED_ROUND_KEY)
                }
                if (!keepVote || !keepPred) {
                    _uiState.update {
                        it.copy(
                            votedRoundKey = if (keepVote) it.votedRoundKey else null,
                            mySelectedVoteUid = if (keepVote) it.mySelectedVoteUid else null,
                            predictedRoundKey = if (keepPred) it.predictedRoundKey else null,
                            mySelectedPredictionUid = if (keepPred) it.mySelectedPredictionUid else null
                        )
                    }
                }
            }
        }

        // Rehydrate own vote & prediction from private RTDB leaf nodes after Process Death / reconnect
        if (phase == GamePhase.VOTING && uid != null && rehydratedRoundKey != roundKey) {
            val needsVote = uid in snapshot.progress.votedUids &&
                (_uiState.value.votedRoundKey != roundKey || _uiState.value.mySelectedVoteUid == null)
            val needsPred = uid in snapshot.progress.predictedUids &&
                (_uiState.value.predictedRoundKey != roundKey || _uiState.value.mySelectedPredictionUid == null)
            if (needsVote || needsPred) {
                rehydratedRoundKey = roundKey
                viewModelScope.launch {
                    val choices = repo.fetchMyRoundChoices(code, roundKey)
                    if (_uiState.value.activeRoomCode != code) return@launch
                    if (_uiState.value.room?.gameState?.roundKey != roundKey) return@launch
                    choices.voteTargetUid?.let { vote ->
                        savedStateHandle[KEY_VOTED_ROUND_KEY] = roundKey
                        savedStateHandle[KEY_SELECTED_VOTE_UID] = vote
                    }
                    choices.predictionTargetUid?.let { pred ->
                        savedStateHandle[KEY_PREDICTED_ROUND_KEY] = roundKey
                        savedStateHandle[KEY_SELECTED_PREDICTION_UID] = pred
                    }
                    if (choices.voteTargetUid != null || choices.predictionTargetUid != null) {
                        _uiState.update {
                            it.copy(
                                votedRoundKey = if (choices.voteTargetUid != null) roundKey else it.votedRoundKey,
                                mySelectedVoteUid = choices.voteTargetUid ?: it.mySelectedVoteUid,
                                predictedRoundKey = if (choices.predictionTargetUid != null) roundKey else it.predictedRoundKey,
                                mySelectedPredictionUid = choices.predictionTargetUid ?: it.mySelectedPredictionUid
                            )
                        }
                    }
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
                submittedQuestionsCycle = submittedCycle,
                submittedQuestionsCount = submittedCount,
                awards = awards,
                playerStats = pStats,
                groupStats = gStats
            )
        }
        updateTimerState(snapshot, playTickSound = false)

        // Trigger early advance if coordinator and all connected eligible players completed writing/voting
        coordinator.evaluateEarlyAdvance(code, uid, snapshot, viewModelScope)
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
            savedStateHandle[KEY_DRAFT_QUESTION] = text
            _uiState.update { it.copy(myDraftQuestion = text) }
        }
    }

    fun requestSuggestion(category: QuestionCategory? = _uiState.value.selectedSuggestionCategory) {
        val maxIntensity = _uiState.value.room?.settings?.intensity ?: IntensityLevel.FRIENDS
        val pick = catalog.nextSuggestion(category, maxIntensity)
        feedback.playSound(DelataSound.CARD_FLIP)
        feedback.triggerHaptic(DelataHaptic.TAP)
        _uiState.update { it.copy(selectedSuggestionCategory = category, currentSuggestion = pick) }
    }

    fun useSuggestion(q: LocalQuestion) {
        val body = QuestionNormalizer.stripPrefix(q.text).take(QuestionNormalizer.MAX_LENGTH)
        feedbackConfirm()
        savedStateHandle[KEY_DRAFT_QUESTION] = body
        _uiState.update { it.copy(myDraftQuestion = body, currentSuggestion = null) }
    }

    fun useRandomDirectly() {
        val maxIntensity = _uiState.value.room?.settings?.intensity ?: IntensityLevel.FRIENDS
        val pick = catalog.nextSuggestion(null, maxIntensity) ?: return
        val body = QuestionNormalizer.stripPrefix(pick.text).take(QuestionNormalizer.MAX_LENGTH)
        feedbackConfirm()
        savedStateHandle[KEY_DRAFT_QUESTION] = body
        _uiState.update { it.copy(myDraftQuestion = body, currentSuggestion = null) }
    }

    fun submitMyQuestion() {
        if (_uiState.value.isSubmittingQuestion) return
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
        _uiState.update { it.copy(isSubmittingQuestion = true) }
        viewModelScope.launch {
            when (val res = repo.submitQuestion(code, cycle, draft, markDone = markDone, index = indexToSubmit)) {
                is RepoResult.Ok -> {
                    submittedCount = indexToSubmit + 1
                    savedStateHandle[KEY_SUBMITTED_CYCLE] = submittedCycle
                    savedStateHandle[KEY_SUBMITTED_COUNT] = submittedCount
                    savedStateHandle[KEY_DRAFT_QUESTION] = ""
                    if (markDone) {
                        savedStateHandle[KEY_SUBMITTED_IN_CYCLE] = cycle
                    }
                    feedback.playSound(DelataSound.SUBMIT)
                    feedback.triggerHaptic(DelataHaptic.CONFIRM)
                    _uiState.update {
                        it.copy(
                            isSubmittingQuestion = false,
                            submittedQuestionsCycle = cycle,
                            submittedQuestionsCount = submittedCount,
                            submittedInCycle = if (markDone) cycle else it.submittedInCycle,
                            myDraftQuestion = ""
                        )
                    }
                }
                is RepoResult.Err -> {
                    feedbackError()
                    _uiState.update { it.copy(isSubmittingQuestion = false, activeError = res.error) }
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
            savedStateHandle[KEY_SUBMITTED_IN_CYCLE] = snap.gameState.cycle
            savedStateHandle[KEY_DRAFT_QUESTION] = ""
            _uiState.update {
                it.copy(
                    submittedInCycle = snap.gameState.cycle,
                    myDraftQuestion = ""
                )
            }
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
                    savedStateHandle[KEY_VOTED_ROUND_KEY] = rk
                    savedStateHandle[KEY_SELECTED_VOTE_UID] = targetUid
                    feedback.playSound(DelataSound.VOTE)
                    feedback.triggerHaptic(DelataHaptic.CONFIRM)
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
                    savedStateHandle[KEY_PREDICTED_ROUND_KEY] = rk
                    savedStateHandle[KEY_SELECTED_PREDICTION_UID] = targetUid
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
        feedback.playSound(DelataSound.TAP)
        feedback.triggerHaptic(DelataHaptic.TAP)
        viewModelScope.launch { repo.sendReaction(code, snap.gameState.roundKey, emoji) }
    }

    fun advanceFromReveal() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        feedbackConfirm()
        coordinator.runExclusive(viewModelScope) {
            repo.presentNextQuestionOrCycleResults(code, snap)
        }
    }

    fun skipQuestion() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        val uid = _uiState.value.myUid ?: repo.currentUid() ?: return
        if (snap.metadata.hostUid != uid) return
        if (snap.gameState.phase != GamePhase.PRESENTING && snap.gameState.phase != GamePhase.VOTING) return
        feedbackConfirm()
        coordinator.runExclusive(viewModelScope) {
            repo.presentNextQuestionOrCycleResults(code, snap)
        }
    }

    fun startAnotherCycle() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        feedbackConfirm()
        coordinator.runExclusive(viewModelScope) {
            repo.startNextCycle(code, snap)
        }
    }

    fun backToLobbyFromStats() {
        val code = _uiState.value.activeRoomCode ?: return
        val snap = _uiState.value.room ?: return
        feedbackTap()
        coordinator.runExclusive(viewModelScope) {
            repo.returnToLobby(code, snap)
        }
    }

    fun finishRoom() {
        val code = _uiState.value.activeRoomCode ?: return
        feedbackTap()
        viewModelScope.launch {
            repo.finishAndCloseRoom(code)
            leaveLocally(null, emitNavigateHome = true)
        }
    }

    fun leaveRoom() {
        val code = _uiState.value.activeRoomCode
        val snap = _uiState.value.room
        feedbackTap()
        viewModelScope.launch {
            if (code != null && snap != null) {
                repo.leaveRoom(code, snap)
            }
            leaveLocally(null, emitNavigateHome = true)
        }
    }

    fun resetAnonymousSessionAndLocalData() {
        if (_uiState.value.isLoading) return
        val activeCode = _uiState.value.activeRoomCode
        val activeSnap = _uiState.value.room
        val currentPrefs = prefs.value
        feedbackTap()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, activeError = null) }
            try {
                if (activeCode != null && activeSnap != null) {
                    repo.leaveRoom(activeCode, activeSnap)
                }
                val status = repo.resetAnonymousSession(
                    useLocalEmulator = currentPrefs.useLocalEmulator,
                    emulatorHost = currentPrefs.emulatorHost
                )
                prefsStore.clearAll()
                catalog.resetSession()
                savedStateHandle.remove<String>(KEY_ENTRY_MODE)
                resetLocalRoomState(
                    error = null,
                    clearLastActiveRoomInPrefs = false,
                    emitNavigateHome = activeCode != null
                )
                feedbackConfirm()
                val message = when (status) {
                    AnonymousSessionResetStatus.DELETED ->
                        "Sesión anónima eliminada y datos locales borrados."
                    AnonymousSessionResetStatus.SIGNED_OUT_FALLBACK ->
                        "Sesión cerrada y datos locales borrados (sin conexión para eliminar en servidor)."
                    AnonymousSessionResetStatus.NO_ACTIVE_SESSION ->
                        "Datos locales borrados y sesión restablecida."
                }
                _effects.trySend(DelataUiEffect.ShowToast(message))
            } catch (_: Throwable) {
                feedbackError()
                _uiState.update { it.copy(isLoading = false) }
                _effects.trySend(
                    DelataUiEffect.ShowToast("No se pudo completar el restablecimiento. Intenta de nuevo.")
                )
            }
        }
    }

    private fun leaveLocally(error: DelataError?, emitNavigateHome: Boolean) {
        resetLocalRoomState(
            error = error,
            clearLastActiveRoomInPrefs = true,
            emitNavigateHome = emitNavigateHome
        )
    }

    private fun resetLocalRoomState(
        error: DelataError?,
        clearLastActiveRoomInPrefs: Boolean,
        emitNavigateHome: Boolean
    ) {
        roomJob?.cancel()
        tickerJob?.cancel()
        roomJob = null
        tickerJob = null
        coordinator.reset()
        lastPhaseObserved = null
        lastPlayerCountObserved = 0
        lastRoundKeyObserved = null
        lastTickSoundSec = -1
        lastConfettiRoundKey = null
        rehydratedRoundKey = null
        submittedCycle = -1
        submittedCount = 0
        savedStateHandle.remove<String>(KEY_ACTIVE_ROOM_CODE)
        savedStateHandle.remove<String>(KEY_DRAFT_QUESTION)
        savedStateHandle.remove<Int>(KEY_SUBMITTED_IN_CYCLE)
        savedStateHandle.remove<Int>(KEY_SUBMITTED_CYCLE)
        savedStateHandle.remove<Int>(KEY_SUBMITTED_COUNT)
        savedStateHandle.remove<String>(KEY_VOTED_ROUND_KEY)
        savedStateHandle.remove<String>(KEY_SELECTED_VOTE_UID)
        savedStateHandle.remove<String>(KEY_PREDICTED_ROUND_KEY)
        savedStateHandle.remove<String>(KEY_SELECTED_PREDICTION_UID)
        savedStateHandle.remove<String>(KEY_LAST_CONFETTI_ROUND)
        if (clearLastActiveRoomInPrefs) {
            viewModelScope.launch { prefsStore.setLastActiveRoomCode(null) }
        }
        _timerState.value = PhaseTimerState.EMPTY
        _uiState.update {
            DelataUiState(
                entryMode = if (clearLastActiveRoomInPrefs) it.entryMode else EntryMode.CREATE,
                activeError = error,
                firebaseConfigured = it.firebaseConfigured,
                isEmulatorActive = it.isEmulatorActive
            )
        }
        if (emitNavigateHome) {
            _effects.trySend(DelataUiEffect.NavigateHome)
        }
    }

    override fun onCleared() {
        roomJob?.cancel()
        tickerJob?.cancel()
        _effects.close()
        super.onCleared()
    }

    companion object {
        internal const val KEY_ACTIVE_ROOM_CODE = "active_room_code"
        internal const val KEY_ENTRY_MODE = "entry_mode"
        internal const val KEY_DRAFT_QUESTION = "draft_question"
        internal const val KEY_SUBMITTED_IN_CYCLE = "submitted_in_cycle"
        internal const val KEY_SUBMITTED_CYCLE = "submitted_cycle"
        internal const val KEY_SUBMITTED_COUNT = "submitted_count"
        internal const val KEY_VOTED_ROUND_KEY = "voted_round_key"
        internal const val KEY_SELECTED_VOTE_UID = "selected_vote_uid"
        internal const val KEY_PREDICTED_ROUND_KEY = "predicted_round_key"
        internal const val KEY_SELECTED_PREDICTION_UID = "selected_prediction_uid"
        internal const val KEY_LAST_CONFETTI_ROUND = "last_confetti_round"

        fun factory(app: DelataApplication): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(
                    modelClass: Class<T>,
                    extras: CreationExtras
                ): T = GameViewModel(
                    repo = app.delataRepository,
                    prefsStore = app.preferencesRepository,
                    catalog = app.questionCatalog,
                    feedback = AndroidFeedbackController(app.soundManager, app.hapticManager),
                    savedStateHandle = extras.createSavedStateHandle()
                ) as T
            }
    }
}
