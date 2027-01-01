package com.delata

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.delata.audio.DelataSound
import com.delata.data.datasource.QuestionCatalogSource
import com.delata.data.repository.AnonymousSessionResetStatus
import com.delata.data.repository.DelataRoomRepository
import com.delata.data.repository.PlayerRoundChoices
import com.delata.data.repository.PreferencesStore
import com.delata.data.repository.RepoResult
import com.delata.data.repository.UserPreferences
import com.delata.domain.game.GameStateMachine
import com.delata.domain.model.DelataError
import com.delata.domain.model.GamePhase
import com.delata.domain.model.GameSettings
import com.delata.domain.model.GameState
import com.delata.domain.model.IntensityLevel
import com.delata.domain.model.LocalQuestion
import com.delata.domain.model.PhaseProgress
import com.delata.domain.model.Player
import com.delata.domain.model.QuestionCategory
import com.delata.domain.model.RoomMetadata
import com.delata.domain.model.RoomSnapshot
import com.delata.domain.model.RoundResult
import com.delata.domain.model.SpecialEvent
import com.delata.haptics.DelataHaptic
import com.delata.presentation.DelataUiEffect
import com.delata.presentation.FeedbackController
import com.delata.presentation.GameViewModel
import com.delata.presentation.PhaseTimerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    val dispatcher = StandardTestDispatcher()

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var store: ViewModelStore
    private lateinit var repo: FakeDelataRoomRepository
    private lateinit var prefs: FakePreferencesStore
    private lateinit var catalog: FakeQuestionCatalog
    private lateinit var feedback: FakeFeedbackController
    private var fakeNowMs: Long = 10_000L

    @Before
    fun setUp() {
        store = ViewModelStore()
        repo = FakeDelataRoomRepository()
        prefs = FakePreferencesStore()
        catalog = FakeQuestionCatalog()
        feedback = FakeFeedbackController()
        fakeNowMs = 10_000L
    }

    @After
    fun tearDown() {
        store.clear()
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        tickerIntervalMs: Long = 250L
    ): GameViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = GameViewModel(
                repo = repo,
                prefsStore = prefs,
                catalog = catalog,
                feedback = feedback,
                savedStateHandle = savedStateHandle,
                clockMs = { fakeNowMs },
                tickerIntervalMs = tickerIntervalMs
            ) as T
        }
        return ViewModelProvider(store, factory)["vm_${System.nanoTime()}", GameViewModel::class.java]
    }

    private fun runVmTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.dispatcher) {
        try {
            block()
        } finally {
            store.clear()
        }
    }

    private fun TestScope.collectEffects(vm: GameViewModel): MutableList<DelataUiEffect> {
        val list = mutableListOf<DelataUiEffect>()
        backgroundScope.launch(mainDispatcherRule.dispatcher) {
            vm.effects.collect { list.add(it) }
        }
        return list
    }

    private fun basePlayers(
        hostConnected: Boolean = true,
        p2Connected: Boolean = true,
        p3Connected: Boolean = true
    ): Map<String, Player> = mapOf(
        "u1" to Player(uid = "u1", name = "Ana", isHost = true, isConnected = hostConnected, joinedAt = 1L),
        "u2" to Player(uid = "u2", name = "Beto", isHost = false, isConnected = p2Connected, joinedAt = 2L),
        "u3" to Player(uid = "u3", name = "Caro", isHost = false, isConnected = p3Connected, joinedAt = 3L)
    )

    @Test
    fun createRoom_emitsNavigateToRoomEffectAndPersistsActiveRoomCode() = runVmTest {
        val savedState = SavedStateHandle()
        val vm = createViewModel(savedState)
        val effects = collectEffects(vm)
        runCurrent()

        repo.createRoomResult = RepoResult.Ok("ABCDE")
        vm.createRoom("Ana", "fox")
        runCurrent()

        assertEquals("ABCDE", vm.uiState.value.activeRoomCode)
        assertEquals("ABCDE", savedState.get<String>(GameViewModel.KEY_ACTIVE_ROOM_CODE))
        assertEquals("ABCDE", prefs.current.lastActiveRoomCode)
        assertEquals(listOf(DelataUiEffect.NavigateToRoom("ABCDE")), effects)
    }

    @Test
    fun leaveRoom_emitsNavigateHomeAndClearsSavedStateAndPrefs() = runVmTest {
        val savedState = SavedStateHandle()
        val vm = createViewModel(savedState)
        val effects = collectEffects(vm)
        runCurrent()

        vm.createRoom("Ana", "fox")
        runCurrent()
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1", status = "OPEN"),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.LOBBY, version = 1L, coordinatorUid = "u1")
            )
        )
        runCurrent()
        effects.clear()

        vm.leaveRoom()
        runCurrent()

        assertEquals(1, repo.leaveRoomCalls)
        assertNull(vm.uiState.value.activeRoomCode)
        assertNull(savedState.get<String>(GameViewModel.KEY_ACTIVE_ROOM_CODE))
        assertNull(prefs.current.lastActiveRoomCode)
        assertEquals(listOf(DelataUiEffect.NavigateHome), effects)
    }

    @Test
    fun finishRoom_emitsNavigateHomeAndClosesRoom() = runVmTest {
        val savedState = SavedStateHandle()
        val vm = createViewModel(savedState)
        val effects = collectEffects(vm)
        runCurrent()

        vm.createRoom("Ana", "fox")
        runCurrent()
        effects.clear()

        vm.finishRoom()
        runCurrent()

        assertEquals(1, repo.finishRoomCalls)
        assertNull(vm.uiState.value.activeRoomCode)
        assertNull(savedState.get<String>(GameViewModel.KEY_ACTIVE_ROOM_CODE))
        assertNull(prefs.current.lastActiveRoomCode)
        assertEquals(listOf(DelataUiEffect.NavigateHome), effects)
    }

    @Test
    fun revealingPhase_emitsPlayConfettiOncePerRoundKeyAndSkipsTies() = runVmTest {
        val vm = createViewModel()
        val effects = collectEffects(vm)
        runCurrent()

        vm.createRoom("Ana", "fox")
        runCurrent()
        effects.clear()

        val winResult = RoundResult(
            roundKey = "c1_r0",
            cycle = 1,
            roundIndex = 0,
            questionId = "q1",
            questionText = "¿Quién?",
            totalVotes = 3,
            counts = mapOf("u2" to 2, "u3" to 1),
            winnerUids = listOf("u2"),
            specialEvent = SpecialEvent.NONE
        )
        val winSnap = RoomSnapshot(
            metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
            players = basePlayers(),
            gameState = GameState(phase = GamePhase.REVEALING, version = 5L, cycle = 1, roundIndex = 0, activeRoundKey = "c1_r0"),
            currentResult = winResult
        )
        repo.emitRoom(winSnap)
        runCurrent()
        // Emit same round again (simulating reaction update or reconnect)
        repo.emitRoom(winSnap.copy(currentResult = winResult.copy(reactionCount = 2)))
        runCurrent()

        val confettiEffects = effects.filterIsInstance<DelataUiEffect.PlayConfetti>()
        assertEquals(listOf(DelataUiEffect.PlayConfetti("c1_r0")), confettiEffects)

        // Emit tie in next round -> no confetti
        val tieResult = RoundResult(
            roundKey = "c1_r1",
            cycle = 1,
            roundIndex = 1,
            questionId = "q2",
            questionText = "¿Quién empata?",
            totalVotes = 2,
            counts = mapOf("u2" to 1, "u3" to 1),
            winnerUids = listOf("u2", "u3"),
            specialEvent = SpecialEvent.SPLIT_GROUP
        )
        repo.emitRoom(
            winSnap.copy(
                gameState = GameState(phase = GamePhase.REVEALING, version = 6L, cycle = 1, roundIndex = 1, activeRoundKey = "c1_r1"),
                currentResult = tieResult
            )
        )
        runCurrent()

        assertEquals(1, effects.filterIsInstance<DelataUiEffect.PlayConfetti>().size)
    }

    @Test
    fun processDeath_restoresDraftVotePredictionAndAutoReconnectsWithoutReplayingConfetti() = runVmTest {
        val savedState = SavedStateHandle(
            mapOf(
                GameViewModel.KEY_ACTIVE_ROOM_CODE to "ZXCVB",
                GameViewModel.KEY_DRAFT_QUESTION to "llega tarde siempre",
                GameViewModel.KEY_VOTED_ROUND_KEY to "c1_r0",
                GameViewModel.KEY_SELECTED_VOTE_UID to "u2",
                GameViewModel.KEY_PREDICTED_ROUND_KEY to "c1_r0",
                GameViewModel.KEY_SELECTED_PREDICTION_UID to "u3",
                GameViewModel.KEY_LAST_CONFETTI_ROUND to "c1_r0"
            )
        )
        repo.reconnectResult = RepoResult.Ok("ZXCVB")

        val vm = createViewModel(savedState)
        val effects = collectEffects(vm)
        runCurrent()

        assertEquals(listOf("ZXCVB"), repo.reconnectCalls)
        assertEquals("ZXCVB", vm.uiState.value.activeRoomCode)
        assertEquals("llega tarde siempre", vm.uiState.value.myDraftQuestion)
        assertEquals("u2", vm.uiState.value.mySelectedVoteUid)
        assertEquals("u3", vm.uiState.value.mySelectedPredictionUid)
        assertTrue(effects.contains(DelataUiEffect.NavigateToRoom("ZXCVB")))

        // First VOTING snapshot on same roundKey must preserve restored vote & prediction
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ZXCVB", hostUid = "u1"),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.VOTING, version = 4L, cycle = 1, roundIndex = 0, activeRoundKey = "c1_r0"),
                progress = PhaseProgress(votedUids = setOf("u1"), predictedUids = setOf("u1"))
            )
        )
        runCurrent()
        assertEquals("u2", vm.uiState.value.mySelectedVoteUid)
        assertEquals("u3", vm.uiState.value.mySelectedPredictionUid)

        // REVEALING on same roundKey must NOT replay confetti after Process Death
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ZXCVB", hostUid = "u1"),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.REVEALING, version = 5L, cycle = 1, roundIndex = 0, activeRoundKey = "c1_r0"),
                currentResult = RoundResult(
                    roundKey = "c1_r0",
                    cycle = 1,
                    roundIndex = 0,
                    questionId = "q1",
                    questionText = "¿Quién?",
                    totalVotes = 2,
                    counts = mapOf("u2" to 2),
                    winnerUids = listOf("u2")
                )
            )
        )
        runCurrent()
        assertTrue(effects.filterIsInstance<DelataUiEffect.PlayConfetti>().isEmpty())
    }

    @Test
    fun processDeath_whenRoomClosed_emitsNavigateHomeAndToastAndClearsState() = runVmTest {
        val savedState = SavedStateHandle(mapOf(GameViewModel.KEY_ACTIVE_ROOM_CODE to "OLD99"))
        prefs.seed(UserPreferences(lastActiveRoomCode = "OLD99"))
        repo.reconnectResult = RepoResult.Err(DelataError.RoomClosed)

        val vm = createViewModel(savedState)
        val effects = collectEffects(vm)
        runCurrent()

        assertNull(vm.uiState.value.activeRoomCode)
        assertNull(savedState.get<String>(GameViewModel.KEY_ACTIVE_ROOM_CODE))
        assertNull(prefs.current.lastActiveRoomCode)
        assertTrue(effects.contains(DelataUiEffect.NavigateHome))
        assertTrue(effects.any { it is DelataUiEffect.ShowToast })
    }

    @Test
    fun coldStart_withActiveLastRoomCode_offersReconnectAndRehydratesVoteAndPrediction() = runVmTest {
        prefs.seed(UserPreferences(lastActiveRoomCode = "QWER7"))
        repo.isReconnectableResult = true
        repo.reconnectResult = RepoResult.Ok("QWER7")
        repo.roundChoicesResult = PlayerRoundChoices(voteTargetUid = "u3", predictionTargetUid = "u2")

        val vm = createViewModel()
        val effects = collectEffects(vm)
        runCurrent()

        assertEquals("QWER7", vm.uiState.value.pendingReconnectRoomCode)
        assertNull(vm.uiState.value.activeRoomCode)

        vm.reconnectToPendingRoom()
        runCurrent()

        assertEquals("QWER7", vm.uiState.value.activeRoomCode)
        assertNull(vm.uiState.value.pendingReconnectRoomCode)
        assertEquals(listOf(DelataUiEffect.NavigateToRoom("QWER7")), effects)

        // Emit VOTING where progress says u1 already voted & predicted, without local SavedStateHandle entries
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "QWER7", hostUid = "u2"),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.VOTING, version = 4L, cycle = 1, roundIndex = 0, activeRoundKey = "c1_r0"),
                progress = PhaseProgress(votedUids = setOf("u1"), predictedUids = setOf("u1"))
            )
        )
        runCurrent()

        assertEquals(listOf("QWER7" to "c1_r0"), repo.fetchRoundChoicesCalls)
        assertEquals("u3", vm.uiState.value.mySelectedVoteUid)
        assertEquals("c1_r0", vm.uiState.value.votedRoundKey)
        assertEquals("u2", vm.uiState.value.mySelectedPredictionUid)
        assertEquals("c1_r0", vm.uiState.value.predictedRoundKey)
    }

    @Test
    fun writingEarlyAdvance_ignoresDisconnectedPlayersAndChainsSelectingToPresenting() = runVmTest {
        val vm = createViewModel()
        runCurrent()

        vm.createRoom("Ana", "fox")
        runCurrent()

        val writingSnap = RoomSnapshot(
            metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
            players = basePlayers(hostConnected = true, p2Connected = true, p3Connected = false),
            gameState = GameState(phase = GamePhase.WRITING, version = 3L, cycle = 1, coordinatorUid = "u1"),
            progress = PhaseProgress(submittedUids = setOf("u1", "u2"))
        )
        repo.emitRoom(writingSnap)
        runCurrent()

        assertEquals(listOf(GamePhase.SELECTING), repo.transitionedPhases)
        assertEquals(1, repo.buildQueueCalls.size)
        // Must pass the committed SELECTING state (version = 4) returned by transitionPhase
        assertEquals(GamePhase.SELECTING, repo.buildQueueCalls.first().gameState.phase)
        assertEquals(4L, repo.buildQueueCalls.first().gameState.version)
    }

    @Test
    fun votingEarlyAdvance_ignoresDisconnectedPlayersAndTransitionsToSuspense() = runVmTest {
        val vm = createViewModel()
        runCurrent()

        vm.createRoom("Ana", "fox")
        runCurrent()

        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
                players = basePlayers(hostConnected = true, p2Connected = true, p3Connected = false),
                gameState = GameState(phase = GamePhase.VOTING, version = 6L, cycle = 1, roundIndex = 0, coordinatorUid = "u1"),
                progress = PhaseProgress(votedUids = setOf("u1", "u2"))
            )
        )
        runCurrent()

        assertEquals(listOf(GamePhase.SUSPENSE), repo.transitionedPhases)
    }

    @Test
    fun offlineHostTakeover_waits4500msGracePeriodInLobbyAndClaimsHost() = runVmTest {
        repo.uid = "u2"
        val vm = createViewModel()
        runCurrent()

        vm.joinRoom("ABCDE", "Beto", "cat")
        runCurrent()

        val lobbyWithOfflineHost = RoomSnapshot(
            metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
            players = basePlayers(hostConnected = false, p2Connected = true, p3Connected = true),
            gameState = GameState(phase = GamePhase.LOBBY, version = 1L, coordinatorUid = "u1")
        )
        repo.emitRoom(lobbyWithOfflineHost)
        runCurrent()

        // First tick starts tracking offlineHostSinceMs
        advanceTimeBy(250L)
        runCurrent()
        assertEquals(0, repo.claimHostCalls)

        // Advance just below grace period (4499ms)
        fakeNowMs += GameStateMachine.HOST_OFFLINE_GRACE_MS - 1L
        advanceTimeBy(250L)
        runCurrent()
        assertEquals(0, repo.claimHostCalls)

        // Reach grace period (4500ms) -> must attempt claim
        fakeNowMs += 1L
        advanceTimeBy(250L)
        runCurrent()
        assertEquals(1, repo.claimHostCalls)
    }

    @Test
    fun phaseTimerState_updatesOnlyOnSecondChangeAndPausesTicksAndAudioInBackground() = runVmTest {
        val vm = createViewModel()
        val timerEmissions = mutableListOf<PhaseTimerState>()
        backgroundScope.launch(mainDispatcherRule.dispatcher) {
            vm.timerState.collect { timerEmissions.add(it) }
        }
        runCurrent()

        vm.createRoom("Ana", "fox")
        runCurrent()

        val endsAt = fakeNowMs + 3_000L
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
                settings = GameSettings(votingSec = 15),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.VOTING, version = 4L, phaseStartedAt = fakeNowMs, phaseEndsAt = endsAt, coordinatorUid = "u1")
            )
        )
        runCurrent()

        val emissionsBeforeSubSecondTicks = timerEmissions.size
        assertEquals(PhaseTimerState(remainingSeconds = 3, totalSeconds = 15), vm.timerState.value)

        // Advance 200ms within the same second: timerState must NOT re-emit
        fakeNowMs += 200L
        advanceTimeBy(250L)
        runCurrent()
        assertEquals(emissionsBeforeSubSecondTicks, timerEmissions.size)
        assertTrue(feedback.playedSounds.contains(DelataSound.TICK))

        // Move to background: soundManager autoPause called, ticks and sounds stop
        feedback.playedSounds.clear()
        vm.onAppForegroundChanged(false)
        assertFalse(feedback.isForeground)

        fakeNowMs += 2_000L
        advanceTimeBy(1_000L)
        runCurrent()
        assertTrue(feedback.playedSounds.isEmpty())
        assertEquals(PhaseTimerState(remainingSeconds = 3, totalSeconds = 15), vm.timerState.value)

        // Returning to foreground refreshes timer immediately without spamming old tick sound
        vm.onAppForegroundChanged(true)
        assertTrue(feedback.isForeground)
        assertEquals(PhaseTimerState(remainingSeconds = 1, totalSeconds = 15), vm.timerState.value)
        assertTrue(feedback.playedSounds.isEmpty())
    }

    @Test
    fun prefsChange_onlyReevaluatesFirebaseConfigWhenEmulatorSettingsChange() = runVmTest {
        createViewModel()
        runCurrent()
        val initialCalls = repo.isConfiguredCalls
        assertEquals(1, initialCalls)

        prefs.setSoundVolume(0.5f)
        prefs.setReduceAnimations(true)
        prefs.setHapticsEnabled(false)
        runCurrent()
        assertEquals(1, repo.isConfiguredCalls)

        prefs.setUseLocalEmulator(true)
        runCurrent()
        assertEquals(2, repo.isConfiguredCalls)

        prefs.setEmulatorHost("192.168.1.25")
        runCurrent()
        assertEquals(3, repo.isConfiguredCalls)
    }

    @Test
    fun resetAnonymousSessionAndLocalData_deletesSessionClearsPrefsAndEmitsToast() = runVmTest {
        val savedState = SavedStateHandle(
            mapOf(GameViewModel.KEY_DRAFT_QUESTION to "borrador temporal")
        )
        prefs.seed(
            UserPreferences(
                playerName = "Ana",
                avatarId = "cat",
                soundVolume = 0.4f,
                lastActiveRoomCode = "ABCDE"
            )
        )
        repo.resetAnonymousSessionResult = AnonymousSessionResetStatus.DELETED

        val vm = createViewModel(savedState)
        val effects = collectEffects(vm)
        runCurrent()
        effects.clear()

        vm.resetAnonymousSessionAndLocalData()
        runCurrent()

        assertEquals(1, repo.resetAnonymousSessionCalls)
        assertEquals(1, prefs.clearAllCalls)
        assertEquals(1, catalog.resetSessionCalls)
        assertEquals(UserPreferences(), prefs.current)
        assertNull(vm.uiState.value.activeRoomCode)
        assertNull(vm.uiState.value.pendingReconnectRoomCode)
        assertNull(vm.uiState.value.myUid)
        assertFalse(vm.uiState.value.isLoading)
        assertNull(savedState.get<String>(GameViewModel.KEY_DRAFT_QUESTION))
        assertTrue(
            effects.any {
                it is DelataUiEffect.ShowToast && it.message == "Sesión anónima eliminada y datos locales borrados."
            }
        )
        assertFalse(effects.contains(DelataUiEffect.NavigateHome))
    }

    @Test
    fun resetAnonymousSessionAndLocalData_whenInActiveRoom_leavesRoomBeforeDeletingSessionAndNavigatesHome() = runVmTest {
        val savedState = SavedStateHandle()
        val vm = createViewModel(savedState)
        val effects = collectEffects(vm)
        runCurrent()

        vm.createRoom("Ana", "fox")
        runCurrent()
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1", status = "OPEN"),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.LOBBY, version = 1L, coordinatorUid = "u1")
            )
        )
        runCurrent()
        effects.clear()
        repo.callLog.clear()
        repo.resetAnonymousSessionResult = AnonymousSessionResetStatus.DELETED

        vm.resetAnonymousSessionAndLocalData()
        runCurrent()

        assertEquals(listOf("leaveRoom", "resetAnonymousSession"), repo.callLog)
        assertEquals(1, repo.leaveRoomCalls)
        assertEquals(1, repo.resetAnonymousSessionCalls)
        assertEquals(1, prefs.clearAllCalls)
        assertNull(vm.uiState.value.activeRoomCode)
        assertNull(savedState.get<String>(GameViewModel.KEY_ACTIVE_ROOM_CODE))
        assertNull(prefs.current.lastActiveRoomCode)
        assertTrue(effects.contains(DelataUiEffect.NavigateHome))
        assertTrue(effects.any { it is DelataUiEffect.ShowToast })
    }

    @Test
    fun resetAnonymousSessionAndLocalData_whenDeleteFailsOffline_fallsBackCleanlyAndClearsLocalData() = runVmTest {
        prefs.seed(UserPreferences(playerName = "Ana", lastActiveRoomCode = "ZXCVB"))
        repo.resetAnonymousSessionResult = AnonymousSessionResetStatus.SIGNED_OUT_FALLBACK

        val vm = createViewModel()
        val effects = collectEffects(vm)
        runCurrent()
        effects.clear()

        vm.resetAnonymousSessionAndLocalData()
        runCurrent()

        assertEquals(1, repo.resetAnonymousSessionCalls)
        assertEquals(1, prefs.clearAllCalls)
        assertEquals(UserPreferences(), prefs.current)
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(
            effects.any {
                it is DelataUiEffect.ShowToast &&
                    it.message == "Sesión cerrada y datos locales borrados (sin conexión para eliminar en servidor)."
            }
        )
    }

    @Test
    fun skipQuestion_onlyHostCanSkipDuringPresentingOrVoting() = runVmTest {
        val vm = createViewModel()
        runCurrent()

        vm.createRoom("Ana", "fox")
        runCurrent()

        // Non-host during PRESENTING -> blocked
        repo.uid = "u2"
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.PRESENTING, version = 3L, cycle = 1, roundIndex = 0, totalQuestionsInCycle = 3)
            )
        )
        runCurrent()
        vm.skipQuestion()
        runCurrent()
        assertEquals(0, repo.presentNextCalls)

        // Host during WRITING -> blocked
        repo.uid = "u1"
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.WRITING, version = 4L, cycle = 1, roundIndex = 0, totalQuestionsInCycle = 3)
            )
        )
        runCurrent()
        vm.skipQuestion()
        runCurrent()
        assertEquals(0, repo.presentNextCalls)

        // Host during PRESENTING -> allowed
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.PRESENTING, version = 5L, cycle = 1, roundIndex = 0, totalQuestionsInCycle = 3)
            )
        )
        runCurrent()
        vm.skipQuestion()
        runCurrent()
        assertEquals(1, repo.presentNextCalls)

        // Host during VOTING -> allowed
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.VOTING, version = 6L, cycle = 1, roundIndex = 1, totalQuestionsInCycle = 3)
            )
        )
        runCurrent()
        vm.skipQuestion()
        runCurrent()
        assertEquals(2, repo.presentNextCalls)
    }

    @Test
    fun multiQuestionSubmission_submitsSequentialIndicesAndLocksOnlyAtRequiredCount() = runVmTest {
        val savedState = SavedStateHandle()
        val vm = createViewModel(savedState)
        runCurrent()

        vm.createRoom("Ana", "fox")
        runCurrent()
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ABCDE", hostUid = "u1"),
                settings = GameSettings(questionsPerPlayer = 3),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.WRITING, version = 2L, cycle = 1, coordinatorUid = "u1")
            )
        )
        runCurrent()

        vm.updateDraftQuestion("pregunta numero uno")
        vm.submitMyQuestion()
        runCurrent()
        assertEquals(1, vm.uiState.value.submittedQuestionsCount)
        assertEquals(1, vm.uiState.value.submittedQuestionsCycle)
        assertEquals(-1, vm.uiState.value.submittedInCycle)
        assertEquals("", vm.uiState.value.myDraftQuestion)

        vm.updateDraftQuestion("pregunta numero dos")
        vm.submitMyQuestion()
        runCurrent()
        assertEquals(2, vm.uiState.value.submittedQuestionsCount)
        assertEquals(-1, vm.uiState.value.submittedInCycle)

        vm.updateDraftQuestion("pregunta numero tres")
        vm.submitMyQuestion()
        runCurrent()
        assertEquals(3, vm.uiState.value.submittedQuestionsCount)
        assertEquals(1, vm.uiState.value.submittedInCycle)
        assertEquals(1, savedState.get<Int>(GameViewModel.KEY_SUBMITTED_IN_CYCLE))
        assertEquals(3, savedState.get<Int>(GameViewModel.KEY_SUBMITTED_COUNT))
        assertFalse(vm.uiState.value.isSubmittingQuestion)

        assertEquals(
            listOf(
                SubmitCall(cycle = 1, text = "pregunta numero uno", markDone = false, index = 0),
                SubmitCall(cycle = 1, text = "pregunta numero dos", markDone = false, index = 1),
                SubmitCall(cycle = 1, text = "pregunta numero tres", markDone = true, index = 2)
            ),
            repo.submitQuestionCalls
        )
    }

    @Test
    fun multiQuestionSubmission_restoresProgressAndDraftAfterProcessDeathAndResetsNextCycle() = runVmTest {
        val savedState = SavedStateHandle(
            mapOf(
                GameViewModel.KEY_ACTIVE_ROOM_CODE to "ZXCVB",
                GameViewModel.KEY_SUBMITTED_CYCLE to 1,
                GameViewModel.KEY_SUBMITTED_COUNT to 1,
                GameViewModel.KEY_DRAFT_QUESTION to "borrador pendiente"
            )
        )
        repo.reconnectResult = RepoResult.Ok("ZXCVB")

        val vm = createViewModel(savedState)
        runCurrent()

        assertEquals(1, vm.uiState.value.submittedQuestionsCycle)
        assertEquals(1, vm.uiState.value.submittedQuestionsCount)
        assertEquals("borrador pendiente", vm.uiState.value.myDraftQuestion)

        // Same cycle WRITING must preserve restored count and draft
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ZXCVB", hostUid = "u1"),
                settings = GameSettings(questionsPerPlayer = 3),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.WRITING, version = 2L, cycle = 1, coordinatorUid = "u1")
            )
        )
        runCurrent()
        assertEquals(1, vm.uiState.value.submittedQuestionsCount)
        assertEquals("borrador pendiente", vm.uiState.value.myDraftQuestion)

        // Moving to cycle 2 WRITING must reset submitted count to 0
        repo.emitRoom(
            RoomSnapshot(
                metadata = RoomMetadata(roomCode = "ZXCVB", hostUid = "u1"),
                settings = GameSettings(questionsPerPlayer = 3),
                players = basePlayers(),
                gameState = GameState(phase = GamePhase.WRITING, version = 10L, cycle = 2, coordinatorUid = "u1")
            )
        )
        runCurrent()
        assertEquals(2, vm.uiState.value.submittedQuestionsCycle)
        assertEquals(0, vm.uiState.value.submittedQuestionsCount)
        assertEquals(2, savedState.get<Int>(GameViewModel.KEY_SUBMITTED_CYCLE))
        assertEquals(0, savedState.get<Int>(GameViewModel.KEY_SUBMITTED_COUNT))
    }
}

private data class SubmitCall(
    val cycle: Int,
    val text: String,
    val markDone: Boolean,
    val index: Int
)

private class FakeDelataRoomRepository : DelataRoomRepository {
    override var isEmulatorActive: Boolean = false
    var uid: String? = "u1"
    var isConfiguredCalls: Int = 0
    var createRoomResult: RepoResult<String> = RepoResult.Ok("ABCDE")
    var joinRoomResult: RepoResult<String> = RepoResult.Ok("ABCDE")
    var isReconnectableResult: Boolean = false
    var reconnectResult: RepoResult<String> = RepoResult.Ok("ABCDE")
    var roundChoicesResult: PlayerRoundChoices = PlayerRoundChoices()
    var resetAnonymousSessionResult: AnonymousSessionResetStatus = AnonymousSessionResetStatus.DELETED

    val callLog = mutableListOf<String>()
    val reconnectCalls = mutableListOf<String>()
    val fetchRoundChoicesCalls = mutableListOf<Pair<String, String>>()
    val transitionedPhases = mutableListOf<GamePhase>()
    val buildQueueCalls = mutableListOf<RoomSnapshot>()
    val submitQuestionCalls = mutableListOf<SubmitCall>()
    var leaveRoomCalls: Int = 0
    var finishRoomCalls: Int = 0
    var claimHostCalls: Int = 0
    var resetAnonymousSessionCalls: Int = 0
    var presentNextCalls: Int = 0

    private val roomFlow = MutableSharedFlow<RoomSnapshot>(replay = 1, extraBufferCapacity = 16)

    fun emitRoom(snapshot: RoomSnapshot) {
        roomFlow.tryEmit(snapshot)
    }

    override fun isConfigured(useLocalEmulator: Boolean, emulatorHost: String): Boolean {
        isConfiguredCalls++
        isEmulatorActive = useLocalEmulator
        return true
    }

    override fun currentUid(): String? = uid

    override suspend fun createRoom(
        playerName: String,
        avatarId: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String> = createRoomResult

    override suspend fun joinRoom(
        rawCode: String,
        playerName: String,
        avatarId: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String> = joinRoomResult

    override suspend fun isRoomReconnectable(
        rawCode: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): Boolean = isReconnectableResult

    override suspend fun reconnectRoom(
        rawCode: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String> {
        reconnectCalls.add(rawCode)
        return reconnectResult
    }

    override fun observeRoom(code: String): Flow<RoomSnapshot> = roomFlow

    override suspend fun fetchMyRoundChoices(code: String, roundKey: String): PlayerRoundChoices {
        fetchRoundChoicesCalls.add(code to roundKey)
        return roundChoicesResult
    }

    override suspend fun setReady(code: String, ready: Boolean) {}
    override suspend fun updateSettings(code: String, settings: GameSettings): RepoResult<Unit> = RepoResult.Ok(Unit)
    override suspend fun setRoomLocked(code: String, locked: Boolean) {}
    override suspend fun kickPlayer(code: String, targetUid: String) {}
    override suspend fun transferHost(code: String, currentHostUid: String, newHostUid: String) {}
    override suspend fun reconcileCoordinatorIfHost(code: String, snapshot: RoomSnapshot): Boolean = true

    override suspend fun tryClaimHostIfOffline(code: String, offlineHostUid: String, snapshot: RoomSnapshot): Boolean {
        claimHostCalls++
        return true
    }

    override suspend fun leaveRoom(code: String, snapshot: RoomSnapshot) {
        callLog.add("leaveRoom")
        leaveRoomCalls++
    }

    override suspend fun finishAndCloseRoom(code: String) {
        finishRoomCalls++
    }

    override suspend fun resetAnonymousSession(
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): AnonymousSessionResetStatus {
        callLog.add("resetAnonymousSession")
        resetAnonymousSessionCalls++
        if (resetAnonymousSessionResult != AnonymousSessionResetStatus.NO_ACTIVE_SESSION) {
            uid = null
        }
        return resetAnonymousSessionResult
    }

    override suspend fun submitQuestion(
        code: String,
        cycle: Int,
        questionText: String,
        category: String,
        markDone: Boolean,
        index: Int
    ): RepoResult<Unit> {
        submitQuestionCalls.add(SubmitCall(cycle = cycle, text = questionText, markDone = markDone, index = index))
        return RepoResult.Ok(Unit)
    }

    override suspend fun passWriting(code: String): RepoResult<Unit> = RepoResult.Ok(Unit)
    override suspend fun castVote(code: String, roundKey: String, targetUid: String): RepoResult<Unit> = RepoResult.Ok(Unit)
    override suspend fun castPrediction(code: String, roundKey: String, targetUid: String): RepoResult<Unit> = RepoResult.Ok(Unit)
    override suspend fun sendReaction(code: String, roundKey: String, emoji: String) {}

    override suspend fun transitionPhase(
        code: String,
        snapshot: RoomSnapshot,
        targetPhase: GamePhase,
        resetProgress: Boolean,
        cycleOverride: Int?,
        roundIndexOverride: Int?,
        totalQuestionsOverride: Int?,
        questionId: String?,
        questionText: String?,
        questionAuthorUid: String?,
        questionCategory: String?,
        lastEventType: String?
    ): GameState {
        transitionedPhases.add(targetPhase)
        return snapshot.gameState.copy(
            phase = targetPhase,
            version = snapshot.gameState.version + 1L
        )
    }

    override suspend fun buildQueueAndPresentFirst(code: String, snapshot: RoomSnapshot): Boolean {
        buildQueueCalls.add(snapshot)
        return true
    }

    override suspend fun presentNextQuestionOrCycleResults(code: String, snapshot: RoomSnapshot): Boolean {
        presentNextCalls++
        return true
    }
    override suspend fun tallyVotesAndReveal(code: String, snapshot: RoomSnapshot): Boolean = true
    override suspend fun startNextCycle(code: String, snapshot: RoomSnapshot): Boolean = true
    override suspend fun returnToLobby(code: String, snapshot: RoomSnapshot): Boolean = true
}

private class FakePreferencesStore : PreferencesStore {
    private val state = MutableStateFlow(UserPreferences())
    override val preferences: Flow<UserPreferences> = state
    val current: UserPreferences get() = state.value
    var clearAllCalls: Int = 0

    fun seed(value: UserPreferences) {
        state.value = value
    }

    override suspend fun saveProfile(name: String, avatarId: String) {
        state.update { it.copy(playerName = name, avatarId = avatarId) }
    }

    override suspend fun setSoundEnabled(value: Boolean) {
        state.update { it.copy(soundEnabled = value) }
    }

    override suspend fun setTensionSoundEnabled(value: Boolean) {
        state.update { it.copy(tensionSoundEnabled = value) }
    }

    override suspend fun setSoundVolume(value: Float) {
        state.update { it.copy(soundVolume = value) }
    }

    override suspend fun setHapticsEnabled(value: Boolean) {
        state.update { it.copy(hapticsEnabled = value) }
    }

    override suspend fun setReduceAnimations(value: Boolean) {
        state.update { it.copy(reduceAnimations = value) }
    }

    override suspend fun setDisableParticles(value: Boolean) {
        state.update { it.copy(disableParticles = value) }
    }

    override suspend fun setUseLocalEmulator(value: Boolean) {
        state.update { it.copy(useLocalEmulator = value) }
    }

    override suspend fun setEmulatorHost(host: String) {
        state.update { it.copy(emulatorHost = host) }
    }

    override suspend fun markHowToSeen() {
        state.update { it.copy(hasSeenHowTo = true) }
    }

    override suspend fun setLastActiveRoomCode(code: String?) {
        state.update { it.copy(lastActiveRoomCode = code) }
    }

    override suspend fun clearAll() {
        clearAllCalls++
        state.value = UserPreferences()
    }
}

private class FakeQuestionCatalog : QuestionCatalogSource {
    var resetSessionCalls: Int = 0
    override fun nextSuggestion(category: QuestionCategory?, maxIntensity: IntensityLevel): LocalQuestion? = null
    override fun resetSession() {
        resetSessionCalls++
    }
}

private class FakeFeedbackController : FeedbackController {
    var isForeground: Boolean = true
        private set
    val playedSounds = mutableListOf<DelataSound>()
    val triggeredHaptics = mutableListOf<DelataHaptic>()

    override fun applyPreferences(
        soundEnabled: Boolean,
        tensionSoundEnabled: Boolean,
        soundVolume: Float,
        hapticsEnabled: Boolean
    ) {}

    override fun setForeground(inForeground: Boolean) {
        isForeground = inForeground
    }

    override fun playSound(sound: DelataSound) {
        if (!isForeground) return
        playedSounds.add(sound)
    }

    override fun triggerHaptic(haptic: DelataHaptic) {
        if (!isForeground) return
        triggeredHaptics.add(haptic)
    }
}
