package com.delata.presentation

import com.delata.data.repository.DelataRoomRepository
import com.delata.domain.game.GameStateMachine
import com.delata.domain.model.GamePhase
import com.delata.domain.model.RoomSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class RoomCoordinator(
    private val repo: DelataRoomRepository
) {
    private val busy = AtomicBoolean(false)
    private var offlineHostUidTracked: String? = null
    private var offlineHostSinceMs: Long = 0L

    fun reset() {
        busy.set(false)
        offlineHostUidTracked = null
        offlineHostSinceMs = 0L
    }

    fun runExclusive(scope: CoroutineScope, block: suspend () -> Unit): Boolean {
        if (!busy.compareAndSet(false, true)) return false
        scope.launch {
            try {
                block()
            } finally {
                busy.set(false)
            }
        }
        return true
    }

    fun evaluateEarlyAdvance(
        code: String,
        uid: String?,
        snapshot: RoomSnapshot,
        scope: CoroutineScope
    ) {
        val isCoord = uid != null && (snapshot.gameState.coordinatorUid == uid || snapshot.metadata.hostUid == uid)
        if (!isCoord || busy.get()) return
        val connectedUids = snapshot.connectedPlayers.map { it.uid }.toSet()
        val eligible = connectedUids.size.coerceAtLeast(1)
        when (snapshot.gameState.phase) {
            GamePhase.WRITING -> {
                val doneConnected = snapshot.progress.submittedUids.count { it in connectedUids }
                if (GameStateMachine.shouldAdvanceEarlyWriting(doneConnected, eligible)) {
                    runExclusive(scope) {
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
                    runExclusive(scope) {
                        repo.transitionPhase(code, snapshot, GamePhase.SUSPENSE, resetProgress = false)
                    }
                }
            }
            else -> {}
        }
    }

    fun evaluateTick(
        code: String,
        uid: String?,
        snapshot: RoomSnapshot,
        serverNowMs: Long,
        scope: CoroutineScope
    ) {
        if (busy.get() || uid == null) return
        val phase = snapshot.gameState.phase
        if (phase == GamePhase.FINISHED) return

        // Reconcile coordinatorUid if current host notices a mismatch.
        if (snapshot.metadata.hostUid == uid && snapshot.gameState.coordinatorUid != uid) {
            runExclusive(scope) {
                repo.reconcileCoordinatorIfHost(code, snapshot)
            }
            return
        }

        // Offline host takeover is active in ALL non-terminal phases with a grace period.
        val hostUid = snapshot.metadata.hostUid
        val hostPlayer = snapshot.players[hostUid]
        if (hostPlayer != null && !hostPlayer.isConnected && hostUid != uid) {
            if (offlineHostUidTracked != hostUid) {
                offlineHostUidTracked = hostUid
                offlineHostSinceMs = serverNowMs
                return
            }
            if (serverNowMs - offlineHostSinceMs >= GameStateMachine.HOST_OFFLINE_GRACE_MS) {
                runExclusive(scope) {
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
        val isFallback = GameStateMachine.isPhaseExpired(snapshot.gameState, serverNowMs, graceMs = 5000L) &&
            snapshot.connectedPlayers.minByOrNull { it.joinedAt }?.uid == uid
        if (!isCoord && !isFallback) return

        if (!GameStateMachine.isPhaseExpired(snapshot.gameState, serverNowMs)) return

        when (phase) {
            GamePhase.STARTING -> runExclusive(scope) {
                val next = GameStateMachine.nextPhaseAfterStart(snapshot.settings)
                repo.transitionPhase(code, snapshot, next, resetProgress = true)
            }
            GamePhase.WRITING -> runExclusive(scope) {
                val nextState = repo.transitionPhase(code, snapshot, GamePhase.SELECTING)
                if (nextState != null) {
                    repo.buildQueueAndPresentFirst(code, snapshot.copy(gameState = nextState))
                }
            }
            GamePhase.SELECTING -> runExclusive(scope) {
                repo.buildQueueAndPresentFirst(code, snapshot)
            }
            GamePhase.PRESENTING -> runExclusive(scope) {
                repo.transitionPhase(code, snapshot, GamePhase.VOTING, resetProgress = true)
            }
            GamePhase.VOTING -> runExclusive(scope) {
                repo.transitionPhase(code, snapshot, GamePhase.SUSPENSE)
            }
            GamePhase.SUSPENSE -> runExclusive(scope) {
                repo.tallyVotesAndReveal(code, snapshot)
            }
            GamePhase.REVEALING -> {
                // Allow host/coordinator to control moving on, OR auto-advance in Lightning mode
                if (snapshot.settings.preset.name == "LIGHTNING") {
                    runExclusive(scope) {
                        repo.presentNextQuestionOrCycleResults(code, snapshot)
                    }
                }
            }
            else -> {}
        }
    }
}
