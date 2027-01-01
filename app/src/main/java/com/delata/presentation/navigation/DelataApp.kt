package com.delata.presentation.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.delata.domain.model.GamePhase
import com.delata.presentation.DelataUiEffect
import com.delata.presentation.EntryMode
import com.delata.presentation.GameViewModel
import com.delata.presentation.PhaseTimerState
import com.delata.presentation.home.HomeScreen
import com.delata.presentation.howto.HowToPlayScreen
import com.delata.presentation.lobby.LobbyScreen
import com.delata.presentation.presenting.PresentingScreen
import com.delata.presentation.presenting.SelectingScreen
import com.delata.presentation.presenting.StartingCountdownScreen
import com.delata.presentation.profile.ProfileEntryScreen
import com.delata.presentation.reveal.RevealScreen
import com.delata.presentation.roomsettings.RoomSettingsScreen
import com.delata.presentation.settings.SettingsScreen
import com.delata.presentation.splash.SplashScreen
import com.delata.presentation.statistics.StatisticsScreen
import com.delata.presentation.suspense.SuspenseScreen
import com.delata.presentation.voting.VotingScreen
import com.delata.presentation.writing.WritingScreen
import com.delata.ui.components.DelataDialog
import com.delata.ui.components.DelataTimer
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val HOW_TO = "how_to"
    const val SETTINGS = "settings"
    const val ENTRY = "entry"
    const val ROOM = "room"
}

@Composable
fun DelataApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentPhase = state.room?.gameState?.phase
    val isDarkBackground = currentRoute == null ||
        currentRoute == Routes.SPLASH ||
        (currentRoute == Routes.ROOM && (
            currentPhase == GamePhase.STARTING ||
                currentPhase == GamePhase.SELECTING ||
                currentPhase == GamePhase.SUSPENSE
            ))
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDarkBackground
            controller.isAppearanceLightNavigationBars = !isDarkBackground
        }
    }
    // Non-saveable so screen rotation never replays the confetti burst.
    var activeConfettiKey by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onAppForegroundChanged(true)
                Lifecycle.Event.ON_STOP -> viewModel.onAppForegroundChanged(false)
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            withContext(Dispatchers.Main.immediate) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is DelataUiEffect.NavigateToRoom -> {
                            navController.navigate(Routes.ROOM) {
                                launchSingleTop = true
                                val hasHome = runCatching {
                                    navController.getBackStackEntry(Routes.HOME)
                                    true
                                }.getOrDefault(false)
                                if (hasHome) {
                                    popUpTo(Routes.HOME) { inclusive = false }
                                } else {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                }
                            }
                        }
                        DelataUiEffect.NavigateHome -> {
                            activeConfettiKey = null
                            val popped = navController.popBackStack(Routes.HOME, inclusive = false)
                            if (!popped) {
                                navController.navigate(Routes.HOME) {
                                    launchSingleTop = true
                                    popUpTo(navController.graph.startDestinationId) { inclusive = true }
                                }
                            }
                        }
                        is DelataUiEffect.ShowToast -> {
                            launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    message = effect.message,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                        is DelataUiEffect.PlayConfetti -> {
                            activeConfettiKey = effect.roundKey
                        }
                    }
                }
            }
        }
    }

    DelataTheme(
        darkTheme = state.room?.gameState?.phase == GamePhase.SUSPENSE,
        reduceAnimations = prefs.reduceAnimations,
        disableParticles = prefs.disableParticles
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(navController = navController, startDestination = Routes.SPLASH) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            val target = if (state.activeRoomCode != null) Routes.ROOM else Routes.HOME
                            navController.navigate(target) {
                                launchSingleTop = true
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.HOME) {
                    HomeScreen(
                        firebaseConfigured = state.firebaseConfigured,
                        isEmulatorActive = state.isEmulatorActive,
                        onCreateRoom = {
                            viewModel.setEntryMode(EntryMode.CREATE)
                            navController.navigate(Routes.ENTRY)
                        },
                        onJoinRoom = {
                            viewModel.setEntryMode(EntryMode.JOIN)
                            navController.navigate(Routes.ENTRY)
                        },
                        onHowToPlay = { navController.navigate(Routes.HOW_TO) },
                        onSettings = { navController.navigate(Routes.SETTINGS) },
                        onTapFeedback = viewModel::feedbackTap
                    )
                }

                composable(Routes.HOW_TO) {
                    HowToPlayScreen(
                        onBack = { navController.popBackStack() },
                        onDone = {
                            viewModel.markHowToSeen()
                            navController.popBackStack(Routes.HOME, inclusive = false)
                        },
                        onTapFeedback = viewModel::feedbackTap
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        prefs = prefs,
                        firebaseConfigured = state.firebaseConfigured,
                        isEmulatorActive = state.isEmulatorActive,
                        onSoundChange = viewModel::setSoundEnabled,
                        onTensionSoundChange = viewModel::setTensionSoundEnabled,
                        onVolumeChange = viewModel::setSoundVolume,
                        onHapticsChange = viewModel::setHapticsEnabled,
                        onReduceAnimationsChange = viewModel::setReduceAnimations,
                        onDisableParticlesChange = viewModel::setDisableParticles,
                        onUseEmulatorChange = viewModel::setUseLocalEmulator,
                        onEmulatorHostChange = viewModel::setEmulatorHost,
                        onTestFeedback = viewModel::testSoundAndHaptic,
                        onBack = { navController.popBackStack() },
                        onTapFeedback = viewModel::feedbackTap,
                        isResettingSession = state.isLoading,
                        onResetAnonymousSession = viewModel::resetAnonymousSessionAndLocalData
                    )
                }

                composable(Routes.ENTRY) {
                    ProfileEntryScreen(
                        mode = state.entryMode,
                        initialName = prefs.playerName,
                        initialAvatarId = prefs.avatarId,
                        isLoading = state.isLoading,
                        onCreate = viewModel::createRoom,
                        onJoin = viewModel::joinRoom,
                        onBack = { navController.popBackStack() },
                        onTapFeedback = viewModel::feedbackTap
                    )
                }

                composable(Routes.ROOM) {
                    val snap = state.room
                    if (snap == null) {
                        if (state.activeRoomCode != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(DelataColors.PaperWhite)
                                    .safeDrawingPadding(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Reconectando a la sala...",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = DelataColors.InkMuted
                                )
                            }
                        }
                        return@composable
                    }
                    val myUid = state.myUid
                    when (snap.gameState.phase) {
                        GamePhase.LOBBY -> LobbyScreen(
                            snapshot = snap,
                            myUid = myUid,
                            onToggleReady = viewModel::toggleReady,
                            onOpenSettings = viewModel::openRoomSettings,
                            onToggleLock = viewModel::toggleRoomLocked,
                            onKickPlayer = viewModel::kickPlayer,
                            onTransferHost = viewModel::transferHostTo,
                            onStartGame = viewModel::startGame,
                            onLeave = viewModel::leaveRoom,
                            onTapFeedback = viewModel::feedbackTap
                        )
                        GamePhase.CONFIGURING -> RoomSettingsScreen(
                            settings = snap.settings,
                            onUpdate = viewModel::updateSettings,
                            onBack = viewModel::closeRoomSettings,
                            onTapFeedback = viewModel::feedbackTap
                        )
                        GamePhase.STARTING -> CollectPhaseTimer(viewModel.timerState) { timer ->
                            StartingCountdownScreen(remainingSeconds = timer.remainingSeconds)
                        }
                        GamePhase.WRITING -> {
                            val mySubmittedCount = if (state.submittedQuestionsCycle == snap.gameState.cycle) {
                                state.submittedQuestionsCount
                            } else {
                                0
                            }
                            WritingScreen(
                                snapshot = snap,
                                myUid = myUid,
                                draft = state.myDraftQuestion,
                                submitted = state.submittedInCycle == snap.gameState.cycle ||
                                    (myUid != null && myUid in snap.progress.submittedUids),
                                submittedCount = mySubmittedCount,
                                isSubmitting = state.isSubmittingQuestion,
                                suggestion = state.currentSuggestion,
                                selectedCategory = state.selectedSuggestionCategory,
                                onDraftChange = viewModel::updateDraftQuestion,
                                onRequestSuggestion = viewModel::requestSuggestion,
                                onUseSuggestion = viewModel::useSuggestion,
                                onUseRandom = viewModel::useRandomDirectly,
                                onSubmit = viewModel::submitMyQuestion,
                                onPass = viewModel::passWritingRound,
                                onTapFeedback = viewModel::feedbackTap,
                                timerContent = {
                                    CollectPhaseTimer(viewModel.timerState) { timer ->
                                        DelataTimer(
                                            remainingSeconds = timer.remainingSeconds,
                                            totalSeconds = timer.totalSeconds
                                        )
                                    }
                                }
                            )
                        }
                        GamePhase.SELECTING -> SelectingScreen()
                        GamePhase.PRESENTING -> PresentingScreen(
                            snapshot = snap,
                            myUid = myUid,
                            onSkipQuestion = viewModel::skipQuestion,
                            onTapFeedback = viewModel::feedbackTap,
                            timerContent = {
                                CollectPhaseTimer(viewModel.timerState) { timer ->
                                    DelataTimer(
                                        remainingSeconds = timer.remainingSeconds,
                                        totalSeconds = timer.totalSeconds
                                    )
                                }
                            }
                        )
                        GamePhase.VOTING -> VotingScreen(
                            snapshot = snap,
                            myUid = myUid,
                            myVoteTargetUid = state.mySelectedVoteUid,
                            myPredictionTargetUid = state.mySelectedPredictionUid,
                            onVote = viewModel::castVote,
                            onPassVote = viewModel::passVote,
                            onPredict = viewModel::castPrediction,
                            onSkipQuestion = viewModel::skipQuestion,
                            onTapFeedback = viewModel::feedbackTap,
                            timerContent = {
                                CollectPhaseTimer(viewModel.timerState) { timer ->
                                    DelataTimer(
                                        remainingSeconds = timer.remainingSeconds,
                                        totalSeconds = timer.totalSeconds
                                    )
                                }
                            }
                        )
                        GamePhase.SUSPENSE -> CollectPhaseTimer(viewModel.timerState) { timer ->
                            SuspenseScreen(
                                remainingSeconds = timer.remainingSeconds,
                                totalSeconds = timer.totalSeconds
                            )
                        }
                        GamePhase.REVEALING, GamePhase.REACTIONS -> RevealScreen(
                            snapshot = snap,
                            myUid = myUid,
                            confettiTriggerKey = activeConfettiKey,
                            onSendReaction = viewModel::sendReaction,
                            onNext = viewModel::advanceFromReveal,
                            onTapFeedback = viewModel::feedbackTap
                        )
                        GamePhase.CYCLE_RESULTS, GamePhase.FINISHED -> StatisticsScreen(
                            snapshot = snap,
                            myUid = myUid,
                            awards = state.awards,
                            playerStats = state.playerStats,
                            groupStats = state.groupStats,
                            onNextCycle = viewModel::startAnotherCycle,
                            onBackToLobby = viewModel::backToLobbyFromStats,
                            onFinishRoom = viewModel::finishRoom,
                            onLeaveRoom = viewModel::leaveRoom,
                            onTapFeedback = viewModel::feedbackTap
                        )
                    }
                }
            }

            val pendingCode = state.pendingReconnectRoomCode
            if (pendingCode != null && state.activeRoomCode == null && state.activeError == null && currentRoute == Routes.HOME) {
                DelataDialog(
                    title = "VOLVER A TU PARTIDA",
                    message = "Tienes la sala $pendingCode abierta. ¿Quieres reconectarte ahora?",
                    emoji = "🔄",
                    confirmText = "RECONECTARME",
                    dismissText = "NO, GRACIAS",
                    onConfirm = viewModel::reconnectToPendingRoom,
                    onDismiss = viewModel::dismissPendingReconnect
                )
            }

            state.activeError?.let { err ->
                DelataDialog(
                    title = err.title,
                    message = err.message,
                    emoji = "🔌",
                    confirmText = "ENTENDIDO",
                    onConfirm = viewModel::clearError
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun CollectPhaseTimer(
    timerFlow: StateFlow<PhaseTimerState>,
    content: @Composable (PhaseTimerState) -> Unit
) {
    val timer by timerFlow.collectAsStateWithLifecycle()
    content(timer)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
