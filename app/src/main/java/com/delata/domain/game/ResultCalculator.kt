package com.delata.domain.game

import com.delata.domain.model.RoundResult
import com.delata.domain.model.SpecialEvent
import com.delata.domain.model.VoteVisibility
import kotlin.math.ln

object ResultCalculator {
    const val PASS_VOTE = "__PASS__"

    fun calculate(
        roundKey: String,
        cycle: Int,
        roundIndex: Int,
        questionId: String,
        questionText: String,
        authorUid: String,
        rawVotes: Map<String, String>,
        rawPredictions: Map<String, String>,
        eligibleUids: Set<String>,
        previousResult: RoundResult?,
        priorWinnerAppearances: Map<String, Int>,
        voteVisibility: VoteVisibility,
        durationMs: Long,
        reactionCount: Int = 0
    ): RoundResult {
        val counts = mutableMapOf<String, Int>()
        var abstentions = 0
        val sanitizedVotes = mutableMapOf<String, String>()

        for ((voterUid, targetUid) in rawVotes) {
            if (voterUid !in eligibleUids) continue
            sanitizedVotes[voterUid] = targetUid
            if (targetUid == PASS_VOTE || targetUid.isBlank()) {
                abstentions++
            } else if (targetUid in eligibleUids) {
                counts[targetUid] = (counts[targetUid] ?: 0) + 1
            } else {
                abstentions++
            }
        }

        val totalVotes = counts.values.sum()
        val maxVotes = counts.values.maxOrNull() ?: 0
        val winnerUids = if (maxVotes > 0) {
            counts.filterValues { it == maxVotes }.keys.sorted()
        } else emptyList()

        // Compute prediction accuracy
        val predictionHits = mutableMapOf<String, Boolean>()
        if (winnerUids.isNotEmpty()) {
            for ((uid, predictedTarget) in rawPredictions) {
                if (uid in eligibleUids && predictedTarget.isNotBlank()) {
                    predictionHits[uid] = predictedTarget in winnerUids
                }
            }
        }

        val dispersion = computeNormalizedEntropy(counts, totalVotes)
        val specialEvent = detectSpecialEvent(
            totalVotes = totalVotes,
            maxVotes = maxVotes,
            winnerUids = winnerUids,
            distinctTargets = counts.size,
            dispersion = dispersion,
            previousResult = previousResult,
            priorWinnerAppearances = priorWinnerAppearances,
            predictionHits = predictionHits
        )

        val revealedVotes = if (voteVisibility == VoteVisibility.VISIBLE_AT_END) {
            sanitizedVotes
        } else {
            emptyMap()
        }

        return RoundResult(
            roundKey = roundKey,
            cycle = cycle,
            roundIndex = roundIndex,
            questionId = questionId,
            questionText = questionText,
            authorUid = authorUid,
            totalVotes = totalVotes,
            eligibleCount = eligibleUids.size,
            abstentions = abstentions,
            counts = counts,
            winnerUids = winnerUids,
            specialEvent = specialEvent,
            revealedVotes = revealedVotes,
            predictionHits = predictionHits,
            reactionCount = reactionCount.coerceAtLeast(0),
            dispersionScore = dispersion,
            durationMs = durationMs
        )
    }

    /** Normalized Shannon entropy in [0.0, 1.0]. Higher = more chaotic/spread out. */
    fun computeNormalizedEntropy(counts: Map<String, Int>, totalVotes: Int): Double {
        if (totalVotes <= 1 || counts.size <= 1) return 0.0
        var entropy = 0.0
        for (c in counts.values) {
            if (c <= 0) continue
            val p = c.toDouble() / totalVotes.toDouble()
            entropy -= p * ln(p)
        }
        val maxEntropy = ln(counts.size.toDouble())
        return if (maxEntropy > 0.0) (entropy / maxEntropy).coerceIn(0.0, 1.0) else 0.0
    }

    private fun detectSpecialEvent(
        totalVotes: Int,
        maxVotes: Int,
        winnerUids: List<String>,
        distinctTargets: Int,
        dispersion: Double,
        previousResult: RoundResult?,
        priorWinnerAppearances: Map<String, Int>,
        predictionHits: Map<String, Boolean>
    ): SpecialEvent {
        if (totalVotes == 0 || winnerUids.isEmpty()) return SpecialEvent.NO_VOTES

        // Unanimity: all valid votes (min 3) went to 1 player
        if (totalVotes >= 3 && winnerUids.size == 1 && maxVotes == totalVotes) {
            return SpecialEvent.UNANIMITY
        }

        // Tie at the top
        if (winnerUids.size > 1) {
            return SpecialEvent.SPLIT_GROUP
        }

        val soleWinner = winnerUids.first()

        // Double delation: sole winner twice in a row
        if (previousResult != null &&
            previousResult.winnerUids.size == 1 &&
            previousResult.winnerUids.first() == soleWinner
        ) {
            return SpecialEvent.DOUBLE_DELATION
        }

        // Almost unanimous: only 1 dissenting vote out of >= 4
        if (totalVotes >= 4 && maxVotes == totalVotes - 1) {
            return SpecialEvent.ALMOST_UNANIMOUS
        }

        // Nobody saw it coming: >= 3 predictions and zero correct
        if (predictionHits.size >= 3 && predictionHits.values.none { it }) {
            return SpecialEvent.NOBODY_SAW_COMING
        }

        // Chaotic round: high entropy across >= 3 targets
        if (totalVotes >= 4 && distinctTargets >= 3 && dispersion >= 0.88) {
            return SpecialEvent.CHAOTIC_ROUND
        }

        // Unexpected twist: winner had 0 prior wins after >= 3 rounds
        val totalPriorRounds = priorWinnerAppearances.values.sum()
        if (totalPriorRounds >= 3 && (priorWinnerAppearances[soleWinner] ?: 0) == 0) {
            return SpecialEvent.UNEXPECTED_TWIST
        }

        return SpecialEvent.NONE
    }
}
