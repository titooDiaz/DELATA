package com.delata.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.delata.domain.model.GamePhase
import com.delata.presentation.EntryMode
import com.delata.presentation.GameViewModel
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
import com.delata.ui.theme.DelataTheme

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
    val state by viewModel.uiState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val navController = rememberNavController()

    // Navigate back to Home cleanly if room becomes null while inside room screen
    LaunchedEffect(state.activeRoomCode) {
        if (state.activeRoomCode == null && navController.currentDestination?.route == Routes.ROOM) {
            navController.popBackStack(Routes.HOME, inclusive = false)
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
                            navController.navigate(Routes.HOME) {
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
                        onTapFeedback = viewModel::feedbackTap
                    )
                }

                composable(Routes.ENTRY) {
                    ProfileEntryScreen(
                        mode = state.entryMode,
                        initialName = prefs.playerName,
                        initialAvatarId = prefs.avatarId,
                        isLoading = state.isLoading,
                        onCreate = { name, avatarId ->
                            viewModel.createRoom(name, avatarId) {
                                navController.navigate(Routes.ROOM) {
                                    popUpTo(Routes.HOME) { inclusive = false }
                                }
                            }
                        },
                        onJoin = { code, name, avatarId ->
                            viewModel.joinRoom(code, name, avatarId) {
                                navController.navigate(Routes.ROOM) {
                                    popUpTo(Routes.HOME) { inclusive = false }
                                }
                            }
                        },
                        onBack = { navController.popBackStack() },
                        onTapFeedback = viewModel::feedbackTap
                    )
                }

                composable(Routes.ROOM) {
                    val snap = state.room ?: return@composable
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
                            onLeave = {
                                viewModel.leaveRoom {
                                    navController.popBackStack(Routes.HOME, inclusive = false)
                                }
                            },
                            onTapFeedback = viewModel::feedbackTap
                        )
                        GamePhase.CONFIGURING -> RoomSettingsScreen(
                            settings = snap.settings,
                            onUpdate = viewModel::updateSettings,
                            onBack = viewModel::closeRoomSettings,
                            onTapFeedback = viewModel::feedbackTap
                        )
                        GamePhase.STARTING -> StartingCountdownScreen(remainingSeconds = state.remainingSeconds)
                        GamePhase.WRITING -> WritingScreen(
                            snapshot = snap,
                            myUid = myUid,
                            draft = state.myDraftQuestion,
                            remainingSeconds = state.remainingSeconds,
                            totalSeconds = state.totalPhaseSeconds,
                            submitted = state.submittedInCycle == snap.gameState.cycle || (myUid != null && myUid in snap.progress.submittedUids),
                            suggestion = state.currentSuggestion,
                            selectedCategory = state.selectedSuggestionCategory,
                            onDraftChange = viewModel::updateDraftQuestion,
                            onRequestSuggestion = viewModel::requestSuggestion,
                            onUseSuggestion = viewModel::useSuggestion,
                            onUseRandom = viewModel::useRandomDirectly,
                            onSubmit = viewModel::submitMyQuestion,
                            onPass = viewModel::passWritingRound,
                            onTapFeedback = viewModel::feedbackTap
                        )
                        GamePhase.SELECTING -> SelectingScreen()
                        GamePhase.PRESENTING -> PresentingScreen(
                            snapshot = snap,
                            remainingSeconds = state.remainingSeconds,
                            totalSeconds = state.totalPhaseSeconds
                        )
                        GamePhase.VOTING -> VotingScreen(
                            snapshot = snap,
                            myUid = myUid,
                            remainingSeconds = state.remainingSeconds,
                            totalSeconds = state.totalPhaseSeconds,
                            myVoteTargetUid = state.mySelectedVoteUid,
                            myPredictionTargetUid = state.mySelectedPredictionUid,
                            onVote = viewModel::castVote,
                            onPassVote = viewModel::passVote,
                            onPredict = viewModel::castPrediction,
                            onTapFeedback = viewModel::feedbackTap
                        )
                        GamePhase.SUSPENSE -> SuspenseScreen(
                            remainingSeconds = state.remainingSeconds,
                            totalSeconds = state.totalPhaseSeconds
                        )
                        GamePhase.REVEALING, GamePhase.REACTIONS -> RevealScreen(
                            snapshot = snap,
                            myUid = myUid,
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
                            onFinishRoom = {
                                viewModel.finishRoom {
                                    navController.popBackStack(Routes.HOME, inclusive = false)
                                }
                            },
                            onLeaveRoom = {
                                viewModel.leaveRoom {
                                    navController.popBackStack(Routes.HOME, inclusive = false)
                                }
                            },
                            onTapFeedback = viewModel::feedbackTap
                        )
                    }
                }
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
        }
    }
}
