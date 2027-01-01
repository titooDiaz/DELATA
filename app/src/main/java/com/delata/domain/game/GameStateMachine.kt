package com.delata.domain.game

import com.delata.domain.model.GameMode
import com.delata.domain.model.GamePhase
import com.delata.domain.model.GameSettings
import com.delata.domain.model.GameState

object GameStateMachine {
    const val HOST_OFFLINE_GRACE_MS = 4500L

    private val allowedTransitions: Map<GamePhase, Set<GamePhase>> = mapOf(
        GamePhase.LOBBY to setOf(GamePhase.CONFIGURING, GamePhase.STARTING, GamePhase.FINISHED),
        GamePhase.CONFIGURING to setOf(GamePhase.LOBBY, GamePhase.STARTING, GamePhase.FINISHED),
        GamePhase.STARTING to setOf(GamePhase.WRITING, GamePhase.SELECTING, GamePhase.LOBBY),
        GamePhase.WRITING to setOf(GamePhase.SELECTING, GamePhase.PRESENTING, GamePhase.LOBBY),
        GamePhase.SELECTING to setOf(GamePhase.PRESENTING, GamePhase.WRITING, GamePhase.CYCLE_RESULTS, GamePhase.LOBBY),
        GamePhase.PRESENTING to setOf(GamePhase.VOTING, GamePhase.PRESENTING, GamePhase.CYCLE_RESULTS, GamePhase.LOBBY),
        GamePhase.VOTING to setOf(GamePhase.SUSPENSE, GamePhase.REVEALING, GamePhase.PRESENTING, GamePhase.CYCLE_RESULTS, GamePhase.LOBBY),
        GamePhase.SUSPENSE to setOf(GamePhase.REVEALING, GamePhase.LOBBY),
        GamePhase.REVEALING to setOf(GamePhase.REACTIONS, GamePhase.PRESENTING, GamePhase.CYCLE_RESULTS, GamePhase.LOBBY),
        GamePhase.REACTIONS to setOf(GamePhase.PRESENTING, GamePhase.WRITING, GamePhase.CYCLE_RESULTS, GamePhase.FINISHED, GamePhase.LOBBY),
        GamePhase.CYCLE_RESULTS to setOf(GamePhase.WRITING, GamePhase.SELECTING, GamePhase.LOBBY, GamePhase.FINISHED),
        GamePhase.FINISHED to setOf(GamePhase.LOBBY)
    )

    fun canTransition(from: GamePhase, to: GamePhase): Boolean =
        allowedTransitions[from]?.contains(to) == true

    fun durationSecondsFor(phase: GamePhase, settings: GameSettings): Int = when (phase) {
        GamePhase.STARTING -> 3
        GamePhase.WRITING -> settings.writingSec
        GamePhase.SELECTING -> 2
        GamePhase.PRESENTING -> settings.readingSec
        GamePhase.VOTING -> settings.votingSec
        GamePhase.SUSPENSE -> settings.suspenseSec
        GamePhase.REVEALING -> settings.resultsSec
        GamePhase.REACTIONS -> settings.resultsSec.coerceAtMost(8)
        else -> 0
    }

    fun nextPhaseAfterStart(settings: GameSettings): GamePhase =
        if (settings.gameMode == GameMode.AUTOMATIC) GamePhase.SELECTING else GamePhase.WRITING

    fun nextPhaseAfterReveal(
        state: GameState,
        settings: GameSettings
    ): GamePhase {
        val hasMoreQuestions = (state.roundIndex + 1) < state.totalQuestionsInCycle
        return when {
            hasMoreQuestions -> GamePhase.PRESENTING
            else -> GamePhase.CYCLE_RESULTS
        }
    }

    fun nextPhaseAfterCycleResults(
        state: GameState,
        settings: GameSettings
    ): GamePhase {
        val infinite = settings.maxCycles <= 0
        return if (infinite || state.cycle < settings.maxCycles) {
            nextPhaseAfterStart(settings)
        } else {
            GamePhase.FINISHED
        }
    }

    fun shouldAdvanceEarlyWriting(submittedCount: Int, eligibleCount: Int): Boolean =
        eligibleCount > 0 && submittedCount >= eligibleCount

    fun shouldAdvanceEarlyVoting(votedCount: Int, eligibleCount: Int): Boolean =
        eligibleCount > 0 && votedCount >= eligibleCount

    fun isPhaseExpired(state: GameState, estimatedServerNow: Long, graceMs: Long = 0L): Boolean {
        if (state.phaseEndsAt <= 0L) return false
        return estimatedServerNow >= (state.phaseEndsAt + graceMs)
    }

    fun buildTransition(
        current: GameState,
        expectedVersion: Long,
        target: GamePhase,
        settings: GameSettings,
        nowMs: Long,
        coordinatorUid: String = current.coordinatorUid,
        cycle: Int = current.cycle,
        roundIndex: Int = current.roundIndex,
        totalQuestionsInCycle: Int = current.totalQuestionsInCycle,
        questionId: String = current.activeQuestionId,
        questionText: String = current.activeQuestionText,
        questionAuthorUid: String = current.activeQuestionAuthorUid,
        questionCategory: String = current.activeQuestionCategory,
        lastEventType: String = current.lastEventType
    ): GameState? {
        if (current.version != expectedVersion) return null
        if (!canTransition(current.phase, target)) return null
        val durationSec = durationSecondsFor(target, settings)
        val endsAt = if (durationSec > 0) nowMs + durationSec * 1000L else 0L
        return GameState(
            phase = target,
            version = current.version + 1L,
            cycle = cycle,
            roundIndex = roundIndex,
            totalQuestionsInCycle = totalQuestionsInCycle,
            phaseStartedAt = nowMs,
            phaseEndsAt = endsAt,
            activeQuestionId = questionId,
            activeQuestionText = questionText,
            activeQuestionAuthorUid = questionAuthorUid,
            activeQuestionCategory = questionCategory,
            coordinatorUid = coordinatorUid,
            lastEventType = lastEventType,
            suspenseMessageIndex = 0,
            activeRoundKey = "c${cycle}_r${roundIndex}"
        )
    }
}
