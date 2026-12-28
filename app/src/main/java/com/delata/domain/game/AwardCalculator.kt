package com.delata.domain.game

import com.delata.domain.model.AwardType
import com.delata.domain.model.GroupStats
import com.delata.domain.model.Player
import com.delata.domain.model.PlayerAward
import com.delata.domain.model.PlayerStatRow
import com.delata.domain.model.RoundResult
import com.delata.domain.model.SpecialEvent
import kotlin.math.sqrt

object AwardCalculator {

    fun computePlayerStats(
        players: List<Player>,
        history: List<RoundResult>
    ): List<PlayerStatRow> {
        val totalVotesAll = history.sumOf { it.totalVotes }.coerceAtLeast(1)

        return players.map { player ->
            val uid = player.uid
            var timesMostVoted = 0
            var votesReceived = 0
            var votesCast = 0
            var questionsCreated = 0
            var predCorrect = 0
            var predTotal = 0
            var ties = 0
            var currentStreak = 0
            var maxStreak = 0
            var roundsWithZeroVotes = 0
            var majorityMatches = 0
            var minorityVotes = 0

            for (round in history) {
                val received = round.counts[uid] ?: 0
                votesReceived += received
                if (round.totalVotes > 0 && received == 0) roundsWithZeroVotes++
                if (round.authorUid == uid) questionsCreated++

                if (round.winnerUids.size == 1 && round.winnerUids.first() == uid) {
                    timesMostVoted++
                    currentStreak++
                    if (currentStreak > maxStreak) maxStreak = currentStreak
                } else {
                    currentStreak = 0
                }
                if (round.winnerUids.size > 1 && uid in round.winnerUids) ties++

                val voteTarget = round.revealedVotes[uid]
                if (voteTarget != null && voteTarget != ResultCalculator.PASS_VOTE) {
                    votesCast++
                    if (round.winnerUids.isNotEmpty()) {
                        if (voteTarget in round.winnerUids) majorityMatches++ else minorityVotes++
                    }
                }

                val hit = round.predictionHits[uid]
                if (hit != null) {
                    predTotal++
                    if (hit) predCorrect++
                }
            }

            PlayerStatRow(
                player = player,
                timesMostVoted = timesMostVoted,
                votesReceived = votesReceived,
                voteSharePercent = if (history.isNotEmpty()) ((votesReceived * 100f) / totalVotesAll).toInt() else 0,
                votesCast = votesCast,
                questionsCreated = questionsCreated,
                predictionsCorrect = predCorrect,
                predictionsTotal = predTotal,
                ties = ties,
                streak = maxStreak,
                roundsWithZeroVotes = roundsWithZeroVotes,
                majorityMatches = majorityMatches,
                minorityVotes = minorityVotes
            )
        }.sortedByDescending { it.timesMostVoted * 100 + it.votesReceived }
    }

    fun computeAwards(
        players: List<Player>,
        history: List<RoundResult>
    ): List<PlayerAward> {
        if (players.isEmpty() || history.isEmpty()) return emptyList()
        val stats = computePlayerStats(players, history)
        val awards = mutableListOf<PlayerAward>()

        // 1. El Sospechoso Habitual (sole most-voted wins >= 1)
        stats.filter { it.timesMostVoted >= 1 }
            .maxWithOrNull(compareBy({ it.timesMostVoted }, { it.votesReceived }, { -it.player.joinedAt }))
            ?.let { row ->
                awards.add(
                    award(
                        AwardType.USUAL_SUSPECT,
                        row.player,
                        "${row.timesMostVoted} ${if (row.timesMostVoted == 1) "ronda" else "rondas"} en primer lugar",
                        "Recibiste ${row.votesReceived} votos acumulados. Todos te tienen en la mira."
                    )
                )
            }

        // 2. El Inocente del Grupo (fewest votes received with >= 2 valid rounds)
        if (history.size >= 2) {
            stats.minWithOrNull(compareBy({ it.votesReceived }, { -it.roundsWithZeroVotes }, { it.player.joinedAt }))
                ?.let { row ->
                    awards.add(
                        award(
                            AwardType.INNOCENT,
                            row.player,
                            "Solo ${row.votesReceived} ${if (row.votesReceived == 1) "voto" else "votos"} recibidos",
                            "O eres un ángel o sabes ocultar muy bien las pruebas."
                        )
                    )
                }
        }

        // 3. El Detective (highest prediction accuracy, min 2 predictions)
        stats.filter { it.predictionsTotal >= 2 && it.predictionsCorrect >= 1 }
            .maxWithOrNull(compareBy({ it.predictionsCorrect.toDouble() / it.predictionsTotal }, { it.predictionsCorrect }))
            ?.let { row ->
                awards.add(
                    award(
                        AwardType.DETECTIVE,
                        row.player,
                        "Acertaste ${row.predictionsCorrect} de ${row.predictionsTotal} predicciones",
                        "Tu radar social estuvo peligrosamente preciso."
                    )
                )
            }

        // 4. El Contreras (most minority votes, only if votes revealed)
        stats.filter { it.minorityVotes >= 2 }
            .maxWithOrNull(compareBy({ it.minorityVotes }, { it.votesCast }))
            ?.let { row ->
                awards.add(
                    award(
                        AwardType.CONTRARIAN,
                        row.player,
                        "Contra la mayoría en ${row.minorityVotes} de ${row.votesCast} rondas",
                        "El grupo iba por un lado y tú por otro."
                    )
                )
            }

        // 5. Mente Colmena (most majority matches, only if votes revealed)
        stats.filter { it.majorityMatches >= 2 }
            .maxWithOrNull(compareBy({ it.majorityMatches }, { it.votesCast }))
            ?.let { row ->
                awards.add(
                    award(
                        AwardType.HIVE_MIND,
                        row.player,
                        "Coincidiste en ${row.majorityMatches} de ${row.votesCast} votaciones",
                        "Lees la mente del grupo mejor que el algoritmo."
                    )
                )
            }

        // 6. El Fantasma (most zero-vote rounds >= 2)
        stats.filter { it.roundsWithZeroVotes >= 2 }
            .maxWithOrNull(compareBy({ it.roundsWithZeroVotes }, { -it.votesReceived }))
            ?.let { row ->
                awards.add(
                    award(
                        AwardType.GHOST,
                        row.player,
                        "${row.roundsWithZeroVotes} rondas sin recibir un solo voto",
                        "Pasaste entre sombras como si no estuvieras en la sala."
                    )
                )
            }

        // 7. El Creador del Caos (author whose questions had highest average dispersion)
        val byAuthor = history.filter { it.authorUid.isNotBlank() }.groupBy { it.authorUid }
        byAuthor.entries
            .filter { (uid, list) -> players.any { it.uid == uid } && list.isNotEmpty() }
            .maxByOrNull { (_, list) -> list.map { it.dispersionScore }.average() }
            ?.takeIf { (_, list) -> list.map { it.dispersionScore }.average() >= 0.5 }
            ?.let { (uid, list) ->
                val p = players.first { it.uid == uid }
                val avgPct = (list.map { it.dispersionScore }.average() * 100).toInt()
                awards.add(
                    award(
                        AwardType.CHAOS_CREATOR,
                        p,
                        "$avgPct% de división en tus preguntas",
                        "Tus preguntas provocaron los debates más caóticos."
                    )
                )
            }

        // 8. El Rey del Drama (author whose questions gathered most reactions >= 2)
        byAuthor.entries
            .filter { (uid, _) -> players.any { it.uid == uid } }
            .maxByOrNull { (_, list) -> list.sumOf { it.reactionCount } }
            ?.takeIf { (_, list) -> list.sumOf { it.reactionCount } >= 2 }
            ?.let { (uid, list) ->
                val p = players.first { it.uid == uid }
                val totalRx = list.sumOf { it.reactionCount }
                awards.add(
                    award(
                        AwardType.DRAMA_KING,
                        p,
                        "$totalRx reacciones provocadas",
                        "Tus preguntas hicieron estallar la pantalla."
                    )
                )
            }

        // 9. El Casi Unánime (most UNANIMITY or ALMOST_UNANIMOUS wins)
        val nearUnanimousCounts = mutableMapOf<String, Int>()
        for (r in history) {
            if (r.winnerUids.size == 1 && (r.specialEvent == SpecialEvent.UNANIMITY || r.specialEvent == SpecialEvent.ALMOST_UNANIMOUS)) {
                val w = r.winnerUids.first()
                nearUnanimousCounts[w] = (nearUnanimousCounts[w] ?: 0) + 1
            }
        }
        nearUnanimousCounts.maxByOrNull { it.value }?.let { (uid, cnt) ->
            players.firstOrNull { it.uid == uid }?.let { p ->
                awards.add(
                    award(
                        AwardType.ALMOST_UNANIMOUS_AWARD,
                        p,
                        "$cnt ${if (cnt == 1) "votación aplastante" else "votaciones aplastantes"}",
                        "Cuando el grupo te señaló, casi no hubo dudas."
                    )
                )
            }
        }

        // 10. El Impredecible (highest std dev of votes received across >= 3 rounds)
        if (history.size >= 3) {
            players.map { p ->
                val series = history.map { (it.counts[p.uid] ?: 0).toDouble() }
                val mean = series.average()
                val variance = series.map { (it - mean) * (it - mean) }.average()
                p to sqrt(variance)
            }.maxByOrNull { it.second }
                ?.takeIf { it.second >= 0.8 }
                ?.let { (p, std) ->
                    awards.add(
                        award(
                            AwardType.UNPREDICTABLE,
                            p,
                            "Variación de ${"%.1f".format(std)} votos/ronda",
                            "De invisible a protagonista en cuestión de segundos."
                        )
                    )
                }
        }

        // 11. El Objetivo Favorito (total votes accumulated >= 2)
        stats.filter { it.votesReceived >= 2 }
            .maxByOrNull { it.votesReceived }
            ?.let { row ->
                awards.add(
                    award(
                        AwardType.FAVORITE_TARGET,
                        row.player,
                        "${row.votesReceived} votos acumulados",
                        "Concentraste el ${row.voteSharePercent}% de todos los votos del grupo."
                    )
                )
            }

        // 12. El Comodín (fallback fun award if fewer than 3 awards, tied or wildcard)
        if (awards.size < 3) {
            stats.firstOrNull { row -> awards.none { it.playerUid == row.player.uid } }?.let { row ->
                awards.add(
                    award(
                        AwardType.WILDCARD,
                        row.player,
                        "${row.questionsCreated} preguntas creadas",
                        "Le pusiste chispa y sorpresa a la partida."
                    )
                )
            }
        }

        return awards
    }

    fun computeGroupStats(
        players: List<Player>,
        history: List<RoundResult>
    ): GroupStats {
        val totalVotes = history.sumOf { it.totalVotes }
        val unanimities = history.count { it.specialEvent == SpecialEvent.UNANIMITY }
        val ties = history.count { it.isTie }
        val topConsensus = history.filter { it.totalVotes > 0 }.maxByOrNull { it.topPercentage }?.questionText
        val mostDivided = history.filter { it.totalVotes > 0 }.maxByOrNull { it.dispersionScore }?.questionText
        val mostReacted = history.filter { it.reactionCount > 0 }.maxByOrNull { it.reactionCount }?.questionText
        val voteTotals = mutableMapOf<String, Int>()
        history.forEach { r -> r.counts.forEach { (uid, c) -> voteTotals[uid] = (voteTotals[uid] ?: 0) + c } }
        val topUid = voteTotals.maxByOrNull { it.value }?.key
        val mostVotedName = players.firstOrNull { it.uid == topUid }?.name
        val totalDurationSec = history.sumOf { it.durationMs } / 1000L
        val fastestSec = history.filter { it.durationMs > 0L }.minOfOrNull { it.durationMs / 1000L } ?: 0L

        return GroupStats(
            totalQuestions = history.size,
            totalVotes = totalVotes,
            unanimityCount = unanimities,
            tieCount = ties,
            topConsensusQuestion = topConsensus,
            mostDividedQuestion = mostDivided,
            mostReactedQuestion = mostReacted,
            mostVotedPlayerName = mostVotedName,
            durationSeconds = totalDurationSec,
            fastestRoundSeconds = fastestSec
        )
    }

    private fun award(
        type: AwardType,
        player: Player,
        headline: String,
        description: String
    ) = PlayerAward(
        type = type,
        playerUid = player.uid,
        playerName = player.name,
        avatarId = player.avatarId,
        statHeadline = headline,
        description = description,
        available = true
    )
}
