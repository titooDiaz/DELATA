package com.delata

import com.delata.domain.game.AwardCalculator
import com.delata.domain.game.GameStateMachine
import com.delata.domain.game.QuestionNormalizer
import com.delata.domain.game.RawSubmission
import com.delata.domain.game.ResultCalculator
import com.delata.domain.game.RoomCodeGenerator
import com.delata.domain.model.AwardType
import com.delata.domain.model.GameMode
import com.delata.domain.model.GamePhase
import com.delata.domain.model.GameSettings
import com.delata.domain.model.GameState
import com.delata.domain.model.Player
import com.delata.domain.model.RoomSnapshot
import com.delata.domain.model.SpecialEvent
import com.delata.domain.model.VoteVisibility
import com.delata.presentation.statistics.buildShareSummaryText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineUnitTest {

    private val players = listOf(
        Player(uid = "p1", name = "Andrés", isHost = true, joinedAt = 1),
        Player(uid = "p2", name = "Vale", joinedAt = 2),
        Player(uid = "p3", name = "Mateo", joinedAt = 3),
        Player(uid = "p4", name = "Sofía", joinedAt = 4)
    )
    private val uids = players.map { it.uid }.toSet()

    @Test
    fun roomCodeGenerator_excludesAmbiguousChars() {
        repeat(100) {
            val code = RoomCodeGenerator.generate()
            assertEquals(5, code.length)
            assertTrue(RoomCodeGenerator.isValid(code))
            assertFalse(code.contains('0'))
            assertFalse(code.contains('O'))
            assertFalse(code.contains('1'))
            assertFalse(code.contains('I'))
        }
        assertFalse(RoomCodeGenerator.isValid("ABC01"))
        assertTrue(RoomCodeGenerator.isValid("d7-k4p"))
    }

    @Test
    fun questionNormalizer_deduplicatesAndValidates() {
        assertTrue(QuestionNormalizer.validate("abc") is QuestionNormalizer.ValidationResult.Invalid)
        assertTrue(QuestionNormalizer.validate("a".repeat(121)) is QuestionNormalizer.ValidationResult.Invalid)
        val valid = QuestionNormalizer.validate("¿Quién es más probable que tenga una doble vida?")
        assertTrue(valid is QuestionNormalizer.ValidationResult.Valid)
        assertEquals("¿Quién es más probable que tenga una doble vida?", (valid as QuestionNormalizer.ValidationResult.Valid).fullText)

        val subs = listOf(
            RawSubmission("1", "p1", "llegue tarde a su boda"),
            RawSubmission("2", "p2", "¿Quién es más probable que llegue tarde a su boda?"),
            RawSubmission("3", "p3", "sobreviva al apocalipsis!")
        )
        val deduped = QuestionNormalizer.deduplicateAndShuffle(subs, seed = 42L)
        assertEquals(2, deduped.size)
    }

    @Test
    fun stateMachine_enforcesVersionAndTransitions() {
        val settings = GameSettings()
        val lobby = GameState(phase = GamePhase.LOBBY, version = 1L)
        assertNull(GameStateMachine.buildTransition(lobby, expectedVersion = 99L, GamePhase.STARTING, settings, 1000L))
        assertNull(GameStateMachine.buildTransition(lobby, expectedVersion = 1L, GamePhase.REVEALING, settings, 1000L))

        val starting = GameStateMachine.buildTransition(lobby, expectedVersion = 1L, GamePhase.STARTING, settings, 1000L)
        assertNotNull(starting)
        assertEquals(GamePhase.STARTING, starting!!.phase)
        assertEquals(2L, starting.version)
        assertEquals(4000L, starting.phaseEndsAt)
    }

    @Test
    fun resultCalculator_detectsUnanimityAndRespectsPrivacy() {
        val r = ResultCalculator.calculate(
            roundKey = "c1_r0", cycle = 1, roundIndex = 0,
            questionId = "q1", questionText = "¿Quién?", authorUid = "p2",
            rawVotes = mapOf("p1" to "p2", "p3" to "p2", "p4" to "p2"),
            rawPredictions = mapOf("p1" to "p2", "p3" to "p1"),
            eligibleUids = uids,
            previousResult = null,
            priorWinnerAppearances = emptyMap(),
            voteVisibility = VoteVisibility.SECRET,
            durationMs = 12000L
        )
        assertEquals(SpecialEvent.UNANIMITY, r.specialEvent)
        assertEquals(listOf("p2"), r.winnerUids)
        assertEquals(100, r.topPercentage)
        assertTrue(r.revealedVotes.isEmpty()) // SECRET keeps individual ballots hidden!
        assertEquals(true, r.predictionHits["p1"])
        assertEquals(false, r.predictionHits["p3"])
    }

    @Test
    fun resultCalculator_detectsTieAndNoVotes() {
        val tie = ResultCalculator.calculate(
            roundKey = "c1_r1", cycle = 1, roundIndex = 1,
            questionId = "q2", questionText = "¿Quién?", authorUid = "p1",
            rawVotes = mapOf("p1" to "p2", "p2" to "p3", "p3" to "p2", "p4" to "p3"),
            rawPredictions = emptyMap(),
            eligibleUids = uids,
            previousResult = null,
            priorWinnerAppearances = emptyMap(),
            voteVisibility = VoteVisibility.VISIBLE_AT_END,
            durationMs = 10000L
        )
        assertTrue(tie.isTie)
        assertEquals(SpecialEvent.SPLIT_GROUP, tie.specialEvent)
        assertEquals(4, tie.revealedVotes.size)

        val empty = ResultCalculator.calculate(
            roundKey = "c1_r2", cycle = 1, roundIndex = 2,
            questionId = "q3", questionText = "¿Quién?", authorUid = "",
            rawVotes = mapOf("p1" to ResultCalculator.PASS_VOTE),
            rawPredictions = emptyMap(),
            eligibleUids = uids,
            previousResult = null,
            priorWinnerAppearances = emptyMap(),
            voteVisibility = VoteVisibility.SECRET,
            durationMs = 5000L
        )
        assertEquals(SpecialEvent.NO_VOTES, empty.specialEvent)
        assertEquals(0, empty.totalVotes)
    }

    @Test
    fun resultCalculator_detectsDoubleDelationAndChaos() {
        val r1 = ResultCalculator.calculate(
            roundKey = "c1_r0", cycle = 1, roundIndex = 0,
            questionId = "q1", questionText = "¿Quién 1?", authorUid = "p1",
            rawVotes = mapOf("p1" to "p2", "p3" to "p2", "p4" to "p1"),
            rawPredictions = emptyMap(),
            eligibleUids = uids, previousResult = null, priorWinnerAppearances = emptyMap(),
            voteVisibility = VoteVisibility.SECRET, durationMs = 10000L
        )
        val r2 = ResultCalculator.calculate(
            roundKey = "c1_r1", cycle = 1, roundIndex = 1,
            questionId = "q2", questionText = "¿Quién 2?", authorUid = "p1",
            rawVotes = mapOf("p1" to "p2", "p3" to "p2", "p4" to "p3"),
            rawPredictions = emptyMap(),
            eligibleUids = uids, previousResult = r1, priorWinnerAppearances = mapOf("p2" to 1),
            voteVisibility = VoteVisibility.SECRET, durationMs = 10000L
        )
        assertEquals(SpecialEvent.DOUBLE_DELATION, r2.specialEvent)

        val chaosEntropy = ResultCalculator.computeNormalizedEntropy(mapOf("p1" to 2, "p2" to 2, "p3" to 2), 6)
        assertTrue(chaosEntropy > 0.99)
    }

    @Test
    fun awardCalculator_producesExpectedAwardsAndGroupStats() {
        val r1 = ResultCalculator.calculate(
            "c1_r0", 1, 0, "q1", "Q1", "p1",
            mapOf("p1" to "p2", "p2" to "p1", "p3" to "p2", "p4" to "p2"),
            mapOf("p1" to "p2", "p3" to "p2"),
            uids, null, emptyMap(), VoteVisibility.VISIBLE_AT_END, 15000L
        )
        val r2 = ResultCalculator.calculate(
            "c1_r1", 1, 1, "q2", "Q2", "p2",
            mapOf("p1" to "p2", "p2" to "p3", "p3" to "p2", "p4" to "p2"),
            mapOf("p1" to "p2", "p3" to "p1"),
            uids, r1, mapOf("p2" to 1), VoteVisibility.VISIBLE_AT_END, 10000L
        )
        val awards = AwardCalculator.computeAwards(players, listOf(r1, r2))
        val types = awards.map { it.type }.toSet()
        assertTrue(AwardType.USUAL_SUSPECT in types)
        assertTrue(AwardType.DETECTIVE in types)
        assertTrue(AwardType.INNOCENT in types)
        assertTrue(AwardType.FAVORITE_TARGET in types)

        val gs = AwardCalculator.computeGroupStats(players, listOf(r1, r2))
        assertEquals(2, gs.totalQuestions)
        assertEquals(8, gs.totalVotes)
        assertEquals("Vale", gs.mostVotedPlayerName)
        assertEquals(25L, gs.durationSeconds)
        assertEquals(10L, gs.fastestRoundSeconds)
    }

    @Test
    fun stateMachine_chainedWritingSelectingPresentingUpdatesRoundKeyAndRejectsStaleVersion() {
        val settings = GameSettings()
        val writing = GameState(
            phase = GamePhase.WRITING,
            version = 4L,
            cycle = 2,
            roundIndex = 0,
            activeRoundKey = "c2_r0"
        )
        val selecting = GameStateMachine.buildTransition(
            current = writing,
            expectedVersion = 4L,
            target = GamePhase.SELECTING,
            settings = settings,
            nowMs = 10_000L
        )
        assertNotNull(selecting)
        assertEquals(GamePhase.SELECTING, selecting!!.phase)
        assertEquals(5L, selecting.version)
        assertEquals("c2_r0", selecting.activeRoundKey)

        // Using stale version 4 must fail
        assertNull(
            GameStateMachine.buildTransition(
                current = selecting,
                expectedVersion = 4L,
                target = GamePhase.PRESENTING,
                settings = settings,
                nowMs = 10_200L
            )
        )

        val presenting = GameStateMachine.buildTransition(
            current = selecting,
            expectedVersion = selecting.version,
            target = GamePhase.PRESENTING,
            settings = settings,
            nowMs = 10_200L,
            roundIndex = 1,
            totalQuestionsInCycle = 3,
            questionId = "q_1",
            questionText = "¿Quién pierde el bus?"
        )
        assertNotNull(presenting)
        assertEquals(GamePhase.PRESENTING, presenting!!.phase)
        assertEquals(6L, presenting.version)
        assertEquals("c2_r1", presenting.activeRoundKey)
        assertEquals("c2_r1", presenting.roundKey)
    }

    @Test
    fun roomSnapshot_excludesKickedAndHasLeftFromActiveAndConnectedPlayers() {
        val snapshot = RoomSnapshot(
            players = mapOf(
                "host" to Player(uid = "host", name = "Host", isHost = true, isConnected = true, isKicked = false, hasLeft = false, joinedAt = 1L),
                "ok" to Player(uid = "ok", name = "Ok", isConnected = true, isKicked = false, hasLeft = false, joinedAt = 2L),
                "off" to Player(uid = "off", name = "Off", isConnected = false, isKicked = false, hasLeft = false, joinedAt = 3L),
                "left" to Player(uid = "left", name = "Left", isConnected = false, isKicked = false, hasLeft = true, joinedAt = 4L),
                "kicked" to Player(uid = "kicked", name = "Kicked", isConnected = false, isKicked = true, hasLeft = false, joinedAt = 5L)
            )
        )
        assertEquals(listOf("host", "ok", "off"), snapshot.activePlayers.map { it.uid })
        assertEquals(listOf("host", "ok"), snapshot.connectedPlayers.map { it.uid })
    }

    @Test
    fun resultCalculator_reactionCountUnlocksDramaKingAndMostReactedQuestion() {
        val r1 = ResultCalculator.calculate(
            roundKey = "c1_r0",
            cycle = 1,
            roundIndex = 0,
            questionId = "q1",
            questionText = "¿Quién arma el drama?",
            authorUid = "p2",
            rawVotes = mapOf("p1" to "p3", "p2" to "p3", "p4" to "p1"),
            rawPredictions = emptyMap(),
            eligibleUids = uids,
            previousResult = null,
            priorWinnerAppearances = emptyMap(),
            voteVisibility = VoteVisibility.SECRET,
            durationMs = 9_000L,
            reactionCount = 5
        )
        assertEquals(5, r1.reactionCount)

        val awards = AwardCalculator.computeAwards(players, listOf(r1))
        val dramaKing = awards.firstOrNull { it.type == AwardType.DRAMA_KING }
        assertNotNull(dramaKing)
        assertEquals("p2", dramaKing!!.playerUid)

        val gs = AwardCalculator.computeGroupStats(players, listOf(r1))
        assertEquals("¿Quién arma el drama?", gs.mostReactedQuestion)
    }

    @Test
    fun stateMachine_validatesComplete12x12TransitionMatrix() {
        val settings = GameSettings()
        val expected: Map<GamePhase, Set<GamePhase>> = mapOf(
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
        assertEquals(GamePhase.entries.toSet(), expected.keys)

        var validCount = 0
        var invalidCount = 0
        val nowMs = 20_000L
        for (from in GamePhase.entries) {
            val allowedTargets = expected.getValue(from)
            val current = GameState(
                phase = from,
                version = 3L,
                cycle = 2,
                roundIndex = 1,
                activeRoundKey = "c2_r1"
            )
            for (to in GamePhase.entries) {
                val shouldAllow = to in allowedTargets
                assertEquals(
                    "canTransition($from -> $to)",
                    shouldAllow,
                    GameStateMachine.canTransition(from, to)
                )
                val built = GameStateMachine.buildTransition(
                    current = current,
                    expectedVersion = 3L,
                    target = to,
                    settings = settings,
                    nowMs = nowMs
                )
                if (shouldAllow) {
                    validCount++
                    assertNotNull("buildTransition($from -> $to) should succeed", built)
                    assertEquals(to, built!!.phase)
                    assertEquals(4L, built.version)
                    assertEquals("c2_r1", built.activeRoundKey)
                    val dur = GameStateMachine.durationSecondsFor(to, settings)
                    val expectedEnd = if (dur > 0) nowMs + dur * 1000L else 0L
                    assertEquals(expectedEnd, built.phaseEndsAt)
                } else {
                    invalidCount++
                    assertNull("buildTransition($from -> $to) should return null", built)
                }
            }
        }
        assertEquals(144, validCount + invalidCount)
        assertEquals(expected.values.sumOf { it.size }, validCount)
    }

    @Test
    fun stateMachine_helpersCoverDurationsModesNextPhasesAndExpiration() {
        val settings = GameSettings(
            writingSec = 40,
            readingSec = 6,
            votingSec = 20,
            suspenseSec = 4,
            resultsSec = 12,
            maxCycles = 3
        )
        assertEquals(0, GameStateMachine.durationSecondsFor(GamePhase.LOBBY, settings))
        assertEquals(0, GameStateMachine.durationSecondsFor(GamePhase.CONFIGURING, settings))
        assertEquals(3, GameStateMachine.durationSecondsFor(GamePhase.STARTING, settings))
        assertEquals(40, GameStateMachine.durationSecondsFor(GamePhase.WRITING, settings))
        assertEquals(2, GameStateMachine.durationSecondsFor(GamePhase.SELECTING, settings))
        assertEquals(6, GameStateMachine.durationSecondsFor(GamePhase.PRESENTING, settings))
        assertEquals(20, GameStateMachine.durationSecondsFor(GamePhase.VOTING, settings))
        assertEquals(4, GameStateMachine.durationSecondsFor(GamePhase.SUSPENSE, settings))
        assertEquals(12, GameStateMachine.durationSecondsFor(GamePhase.REVEALING, settings))
        assertEquals(8, GameStateMachine.durationSecondsFor(GamePhase.REACTIONS, settings)) // coerced to <= 8
        assertEquals(0, GameStateMachine.durationSecondsFor(GamePhase.CYCLE_RESULTS, settings))
        assertEquals(0, GameStateMachine.durationSecondsFor(GamePhase.FINISHED, settings))

        assertEquals(GamePhase.WRITING, GameStateMachine.nextPhaseAfterStart(settings.copy(gameMode = GameMode.CLASSIC)))
        assertEquals(GamePhase.SELECTING, GameStateMachine.nextPhaseAfterStart(settings.copy(gameMode = GameMode.AUTOMATIC)))

        assertEquals(
            GamePhase.PRESENTING,
            GameStateMachine.nextPhaseAfterReveal(GameState(roundIndex = 0, totalQuestionsInCycle = 2), settings)
        )
        assertEquals(
            GamePhase.CYCLE_RESULTS,
            GameStateMachine.nextPhaseAfterReveal(GameState(roundIndex = 1, totalQuestionsInCycle = 2), settings)
        )

        assertEquals(
            GamePhase.WRITING,
            GameStateMachine.nextPhaseAfterCycleResults(GameState(cycle = 2), settings)
        )
        assertEquals(
            GamePhase.FINISHED,
            GameStateMachine.nextPhaseAfterCycleResults(GameState(cycle = 3), settings)
        )
        assertEquals(
            GamePhase.SELECTING,
            GameStateMachine.nextPhaseAfterCycleResults(
                GameState(cycle = 99),
                settings.copy(maxCycles = 0, gameMode = GameMode.AUTOMATIC)
            )
        )

        assertFalse(GameStateMachine.shouldAdvanceEarlyWriting(1, 0))
        assertFalse(GameStateMachine.shouldAdvanceEarlyWriting(2, 3))
        assertTrue(GameStateMachine.shouldAdvanceEarlyWriting(3, 3))
        assertFalse(GameStateMachine.shouldAdvanceEarlyVoting(0, 0))
        assertFalse(GameStateMachine.shouldAdvanceEarlyVoting(1, 2))
        assertTrue(GameStateMachine.shouldAdvanceEarlyVoting(2, 2))

        assertFalse(GameStateMachine.isPhaseExpired(GameState(phaseEndsAt = 0L), estimatedServerNow = 999_999L))
        assertFalse(GameStateMachine.isPhaseExpired(GameState(phaseEndsAt = 10_000L), estimatedServerNow = 9_999L))
        assertTrue(GameStateMachine.isPhaseExpired(GameState(phaseEndsAt = 10_000L), estimatedServerNow = 10_000L))
        assertFalse(GameStateMachine.isPhaseExpired(GameState(phaseEndsAt = 10_000L), estimatedServerNow = 14_499L, graceMs = 4_500L))
        assertTrue(GameStateMachine.isPhaseExpired(GameState(phaseEndsAt = 10_000L), estimatedServerNow = 14_500L, graceMs = 4_500L))
    }

    @Test
    fun resultCalculator_coversAllSpecialEventsAndVoteVisibilities() {
        val fivePlayers = players + Player(uid = "p5", name = "Lucas", joinedAt = 5)
        val fiveUids = fivePlayers.map { it.uid }.toSet()

        val noVotes = ResultCalculator.calculate(
            "c1_r0", 1, 0, "q0", "Q0", "p1",
            mapOf("p1" to ResultCalculator.PASS_VOTE), emptyMap(), uids,
            null, emptyMap(), VoteVisibility.SECRET, 5_000L
        )
        val unanimity = ResultCalculator.calculate(
            "c1_r1", 1, 1, "q1", "Q1", "p1",
            mapOf("p1" to "p2", "p3" to "p2", "p4" to "p2"), emptyMap(), uids,
            null, emptyMap(), VoteVisibility.ALWAYS_ANONYMOUS, 6_000L
        )
        assertTrue(unanimity.revealedVotes.isEmpty())

        val splitGroup = ResultCalculator.calculate(
            "c1_r2", 1, 2, "q2", "Q2", "p1",
            mapOf("p1" to "p2", "p2" to "p3", "p3" to "p2", "p4" to "p3"), emptyMap(), uids,
            null, emptyMap(), VoteVisibility.VISIBLE_AT_END, 7_000L
        )
        assertEquals(4, splitGroup.revealedVotes.size)

        val doubleDelation = ResultCalculator.calculate(
            "c1_r3", 1, 3, "q3", "Q3", "p1",
            mapOf("p1" to "p2", "p3" to "p2", "p4" to "p1"), emptyMap(), uids,
            unanimity, mapOf("p2" to 1), VoteVisibility.SECRET, 8_000L
        )
        val almostUnanimous = ResultCalculator.calculate(
            "c1_r4", 1, 4, "q4", "Q4", "p1",
            mapOf("p1" to "p2", "p2" to "p3", "p3" to "p2", "p4" to "p2"), emptyMap(), uids,
            null, emptyMap(), VoteVisibility.SECRET, 8_000L
        )
        val nobodySawComing = ResultCalculator.calculate(
            "c1_r5", 1, 5, "q5", "Q5", "p1",
            mapOf("p1" to "p2", "p2" to "p3", "p3" to "p2", "p4" to "p2", "p5" to "p4"),
            mapOf("p1" to "p1", "p2" to "p3", "p3" to "p4"),
            fiveUids, null, emptyMap(), VoteVisibility.SECRET, 8_000L
        )
        val chaoticRound = ResultCalculator.calculate(
            "c1_r6", 1, 6, "q6", "Q6", "p1",
            mapOf("p1" to "p2", "p2" to "p3", "p3" to "p4", "p4" to "p5", "p5" to "p2"),
            emptyMap(), fiveUids, null, emptyMap(), VoteVisibility.SECRET, 8_000L
        )
        assertTrue(chaoticRound.dispersionScore >= 0.88)

        val unexpectedTwist = ResultCalculator.calculate(
            "c1_r7", 1, 7, "q7", "Q7", "p1",
            mapOf("p1" to "p4", "p2" to "p4", "p3" to "p4", "p4" to "p1", "p5" to "p1"),
            emptyMap(), fiveUids, null, mapOf("p1" to 2, "p2" to 1), VoteVisibility.SECRET, 8_000L
        )
        val noneEvent = ResultCalculator.calculate(
            "c1_r8", 1, 8, "q8", "Q8", "p1",
            mapOf("p1" to "p2", "p2" to "p3", "p3" to "p2", "p4" to "p2", "p5" to "p3"),
            emptyMap(), fiveUids, null, emptyMap(), VoteVisibility.SECRET, 8_000L
        )

        assertEquals(SpecialEvent.NO_VOTES, noVotes.specialEvent)
        assertEquals(SpecialEvent.UNANIMITY, unanimity.specialEvent)
        assertEquals(SpecialEvent.SPLIT_GROUP, splitGroup.specialEvent)
        assertEquals(SpecialEvent.DOUBLE_DELATION, doubleDelation.specialEvent)
        assertEquals(SpecialEvent.ALMOST_UNANIMOUS, almostUnanimous.specialEvent)
        assertEquals(SpecialEvent.NOBODY_SAW_COMING, nobodySawComing.specialEvent)
        assertEquals(SpecialEvent.CHAOTIC_ROUND, chaoticRound.specialEvent)
        assertEquals(SpecialEvent.UNEXPECTED_TWIST, unexpectedTwist.specialEvent)
        assertEquals(SpecialEvent.NONE, noneEvent.specialEvent)

        val coveredEvents = setOf(
            noVotes, unanimity, splitGroup, doubleDelation,
            almostUnanimous, nobodySawComing, chaoticRound, unexpectedTwist, noneEvent
        ).map { it.specialEvent }.toSet()
        assertEquals(SpecialEvent.entries.toSet(), coveredEvents)
    }

    @Test
    fun awardCalculator_coversAllTwelveAwardTypes() {
        // Scenario 1: rich 3-round history triggering 11 awards (all except WILDCARD)
        val r1 = ResultCalculator.calculate(
            "c1_r0", 1, 0, "q1", "Pregunta 1", "p1",
            rawVotes = mapOf("p1" to "p2", "p2" to "p3", "p3" to "p2", "p4" to "p2"),
            rawPredictions = mapOf("p1" to "p2", "p3" to "p2"),
            eligibleUids = uids, previousResult = null, priorWinnerAppearances = emptyMap(),
            voteVisibility = VoteVisibility.VISIBLE_AT_END, durationMs = 10_000L, reactionCount = 1
        )
        val r2 = ResultCalculator.calculate(
            "c1_r1", 1, 1, "q2", "Pregunta 2", "p2",
            rawVotes = mapOf("p1" to "p2", "p2" to "p3", "p3" to "p2", "p4" to "p2"),
            rawPredictions = mapOf("p1" to "p2", "p3" to "p1"),
            eligibleUids = uids, previousResult = r1, priorWinnerAppearances = mapOf("p2" to 1),
            voteVisibility = VoteVisibility.VISIBLE_AT_END, durationMs = 12_000L, reactionCount = 4
        )
        // Chaotic round authored by p3 with 3 votes on p4 -> p4 gets spike for UNPREDICTABLE (0, 0, 3)
        val r3 = ResultCalculator.calculate(
            "c1_r2", 1, 2, "q3", "Pregunta caótica", "p3",
            rawVotes = mapOf("p1" to "p4", "p2" to "p4", "p3" to "p4", "p4" to "p1"),
            rawPredictions = emptyMap(),
            eligibleUids = uids, previousResult = r2, priorWinnerAppearances = mapOf("p2" to 2),
            voteVisibility = VoteVisibility.VISIBLE_AT_END, durationMs = 9_000L, reactionCount = 0
        )

        val mainAwards = AwardCalculator.computeAwards(players, listOf(r1, r2, r3)).associateBy { it.type }

        assertEquals("p2", mainAwards.getValue(AwardType.USUAL_SUSPECT).playerUid)
        assertTrue(mainAwards.getValue(AwardType.USUAL_SUSPECT).statHeadline.contains("2 rondas"))

        assertEquals("p1", mainAwards.getValue(AwardType.INNOCENT).playerUid)
        assertEquals("p1", mainAwards.getValue(AwardType.DETECTIVE).playerUid)
        assertTrue(mainAwards.getValue(AwardType.DETECTIVE).statHeadline.contains("2 de 2"))

        assertEquals("p2", mainAwards.getValue(AwardType.CONTRARIAN).playerUid)
        assertTrue(mainAwards.getValue(AwardType.CONTRARIAN).statHeadline.contains("Contra la mayoría"))

        // p1 and p3 both matched the majority 3/3 times; p3 wins the tie-break (2 votes received vs 1)
        assertEquals("p3", mainAwards.getValue(AwardType.HIVE_MIND).playerUid)
        assertTrue(mainAwards.getValue(AwardType.HIVE_MIND).statHeadline.contains("Coincidiste en 3 de 3"))

        assertEquals("p1", mainAwards.getValue(AwardType.GHOST).playerUid)
        assertTrue(mainAwards.getValue(AwardType.GHOST).statHeadline.contains("2 rondas sin recibir"))

        // p1, p2 and p3 all authored 3-1 rounds (~81% dispersion); p1 wins insertion-order tie-break
        assertEquals("p1", mainAwards.getValue(AwardType.CHAOS_CREATOR).playerUid)
        assertTrue(mainAwards.getValue(AwardType.CHAOS_CREATOR).statHeadline.contains("división"))

        assertEquals("p2", mainAwards.getValue(AwardType.DRAMA_KING).playerUid)
        assertEquals("4 reacciones provocadas", mainAwards.getValue(AwardType.DRAMA_KING).statHeadline)

        assertEquals("p2", mainAwards.getValue(AwardType.ALMOST_UNANIMOUS_AWARD).playerUid)
        assertTrue(mainAwards.getValue(AwardType.ALMOST_UNANIMOUS_AWARD).statHeadline.contains("aplastante"))

        // p2 ([3,3,0]) and p4 ([0,0,3]) tie at std ~1.41; p2 appears first in players
        assertEquals("p2", mainAwards.getValue(AwardType.UNPREDICTABLE).playerUid)
        assertTrue(mainAwards.getValue(AwardType.UNPREDICTABLE).statHeadline.contains("Variación"))

        assertEquals("p2", mainAwards.getValue(AwardType.FAVORITE_TARGET).playerUid)
        assertTrue(mainAwards.getValue(AwardType.FAVORITE_TARGET).statHeadline.contains("6 votos"))

        // Scenario 2: minimal 1-round history with < 3 awards triggers WILDCARD fallback
        val shortRound = ResultCalculator.calculate(
            "c1_r0", 1, 0, "q1", "Pregunta única", "p1",
            rawVotes = mapOf("p1" to "p2", "p3" to "p2"),
            rawPredictions = emptyMap(),
            eligibleUids = uids, previousResult = null, priorWinnerAppearances = emptyMap(),
            voteVisibility = VoteVisibility.SECRET, durationMs = 7_000L
        )
        val shortAwards = AwardCalculator.computeAwards(players, listOf(shortRound)).associateBy { it.type }
        assertTrue(AwardType.WILDCARD in shortAwards)
        assertEquals("p1", shortAwards.getValue(AwardType.WILDCARD).playerUid)
        assertEquals("1 preguntas creadas", shortAwards.getValue(AwardType.WILDCARD).statHeadline)

        val coveredAwards = mainAwards.keys + shortAwards.keys
        assertEquals(AwardType.entries.toSet(), coveredAwards)
    }

    @Test
    fun shareSummaryFormatter_includesTitleAwardsAndGroupStats() {
        val r1 = ResultCalculator.calculate(
            "c1_r0", 1, 0, "q1", "¿Quién manda audios de 8 minutos?", "p1",
            rawVotes = mapOf("p1" to "p2", "p3" to "p2", "p4" to "p2"),
            rawPredictions = mapOf("p1" to "p2"),
            eligibleUids = uids, previousResult = null, priorWinnerAppearances = emptyMap(),
            voteVisibility = VoteVisibility.SECRET, durationMs = 10_000L
        )
        val awards = AwardCalculator.computeAwards(players, listOf(r1))
        val pStats = AwardCalculator.computePlayerStats(players, listOf(r1))
        val gStats = AwardCalculator.computeGroupStats(players, listOf(r1))

        val withAwards = buildShareSummaryText(
            roomCode = "D7K4P",
            cycle = 2,
            awards = awards,
            playerStats = pStats,
            groupStats = gStats
        )
        assertTrue(withAwards.contains("DELATA — Resumen del Ciclo 2 (Sala D7K4P)"))
        assertTrue(withAwards.contains("Premios destacados:"))
        assertTrue(withAwards.contains(awards.first().type.title))
        assertTrue(withAwards.contains("Datos del grupo:"))
        assertTrue(withAwards.contains("Preguntas jugadas: 1"))
        assertTrue(withAwards.contains("Votos totales: 3"))
        assertTrue(withAwards.contains("Mayor consenso: ¿Quién manda audios de 8 minutos?"))

        val fallbackNoAwards = buildShareSummaryText(
            roomCode = "",
            cycle = 1,
            awards = emptyList(),
            playerStats = pStats,
            groupStats = gStats
        )
        assertTrue(fallbackNoAwards.contains("DELATA — Resumen del Ciclo 1"))
        assertTrue(fallbackNoAwards.contains("Jugadores destacados:"))
        assertTrue(fallbackNoAwards.contains("1. Vale — 3 votos"))
    }
}
