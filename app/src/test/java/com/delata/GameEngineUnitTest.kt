package com.delata

import com.delata.domain.game.AwardCalculator
import com.delata.domain.game.GameStateMachine
import com.delata.domain.game.QuestionNormalizer
import com.delata.domain.game.RawSubmission
import com.delata.domain.game.ResultCalculator
import com.delata.domain.game.RoomCodeGenerator
import com.delata.domain.model.AwardType
import com.delata.domain.model.GamePhase
import com.delata.domain.model.GameSettings
import com.delata.domain.model.GameState
import com.delata.domain.model.Player
import com.delata.domain.model.RoomSnapshot
import com.delata.domain.model.SpecialEvent
import com.delata.domain.model.VoteVisibility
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
}
