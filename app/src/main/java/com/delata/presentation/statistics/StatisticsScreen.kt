package com.delata.presentation.statistics

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.delata.domain.model.AwardType
import com.delata.domain.model.GroupStats
import com.delata.domain.model.Player
import com.delata.domain.model.PlayerAward
import com.delata.domain.model.PlayerStatRow
import com.delata.domain.model.RoomMetadata
import com.delata.domain.model.RoomSnapshot
import com.delata.ui.components.DelataAwardCard
import com.delata.ui.components.DelataAvatar
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataSpacing
import com.delata.ui.theme.DelataTheme

@Composable
fun StatisticsScreen(
    snapshot: RoomSnapshot,
    myUid: String?,
    awards: List<PlayerAward>,
    playerStats: List<PlayerStatRow>,
    groupStats: GroupStats?,
    onNextCycle: () -> Unit,
    onBackToLobby: () -> Unit,
    onFinishRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onTapFeedback: () -> Unit
) {
    val context = LocalContext.current
    val isHost = myUid != null && snapshot.metadata.hostUid == myUid
    var awardIndex by remember(awards.size) { mutableIntStateOf(0) }
    var showFullSummary by remember(awards.size) { mutableIntStateOf(if (awards.isEmpty()) 1 else 0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PaperWhite)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(DelataSpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(DelataSpacing.Md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "🏆 RESUMEN DEL CICLO ${snapshot.gameState.cycle}",
            style = MaterialTheme.typography.headlineLarge,
            color = DelataColors.PrimaryRed,
            textAlign = TextAlign.Center
        )

        if (showFullSummary == 0 && awards.isNotEmpty()) {
            Text(
                text = "Premio ${awardIndex + 1} de ${awards.size}",
                style = MaterialTheme.typography.labelMedium,
                color = DelataColors.InkMuted
            )
            DelataAwardCard(award = awards[awardIndex.coerceIn(0, awards.lastIndex)])
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (awardIndex > 0) {
                    DelataButton(
                        text = "ANTERIOR",
                        style = DelataButtonStyle.SECONDARY,
                        onClick = { awardIndex-- },
                        height = 50.dp,
                        depth = 3.dp,
                        modifier = Modifier.weight(1f),
                        onTapFeedback = onTapFeedback
                    )
                }
                DelataButton(
                    text = if (awardIndex < awards.lastIndex) "SIGUIENTE PREMIO" else "VER TABLA FINAL",
                    leadingEmoji = if (awardIndex < awards.lastIndex) "→" else "📊",
                    onClick = {
                        if (awardIndex < awards.lastIndex) {
                            awardIndex++
                        } else {
                            showFullSummary = 1
                        }
                    },
                    style = DelataButtonStyle.ACCENT_PURPLE,
                    height = 50.dp,
                    depth = 3.dp,
                    modifier = Modifier.weight(1.4f),
                    onTapFeedback = onTapFeedback
                )
            }
        } else {
            // Group stats highlights
            groupStats?.let { gs ->
                DelataCard(
                    containerColor = DelataColors.CreamWarm,
                    shadowOffset = 4.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text("📊 Números de la partida", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
                    Spacer(Modifier.height(10.dp))
                    StatLine("Preguntas jugadas", "${gs.totalQuestions}")
                    StatLine("Votos totales", "${gs.totalVotes}")
                    StatLine("Unanimidades", "${gs.unanimityCount}")
                    StatLine("Empates", "${gs.tieCount}")
                    gs.mostVotedPlayerName?.let { StatLine("Más señalado", it) }
                    if (gs.durationSeconds > 0) StatLine("Duración acumulada", "${gs.durationSeconds}s")
                    gs.topConsensusQuestion?.let {
                        Spacer(Modifier.height(8.dp))
                        Text("Mayor consenso:", style = MaterialTheme.typography.labelSmall, color = DelataColors.GreenDark)
                        Text(it, style = MaterialTheme.typography.bodySmall, color = DelataColors.InkBlack)
                    }
                    gs.mostDividedQuestion?.let {
                        Spacer(Modifier.height(6.dp))
                        Text("Pregunta más dividida:", style = MaterialTheme.typography.labelSmall, color = DelataColors.PurpleDark)
                        Text(it, style = MaterialTheme.typography.bodySmall, color = DelataColors.InkBlack)
                    }
                }
            }

            // Player breakdown
            DelataCard(shadowOffset = 4.dp, contentPadding = PaddingValues(16.dp)) {
                Text("👥 Estadísticas por jugador", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
                Spacer(Modifier.height(10.dp))
                playerStats.forEach { row ->
                    key(row.player.uid) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DelataAvatar(avatarId = row.player.avatarId, size = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.player.name, style = MaterialTheme.typography.titleSmall, color = DelataColors.InkBlack)
                                Text(
                                    text = "Ganó ${row.timesMostVoted}x • ${row.votesReceived} votos (${row.voteSharePercent}%) • Predicciones ${row.predictionsCorrect}/${row.predictionsTotal}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DelataColors.InkMuted
                                )
                            }
                        }
                    }
                }
            }

            if (awards.isNotEmpty()) {
                DelataButton(
                    text = "VER PREMIOS DE NUEVO",
                    leadingEmoji = "🏆",
                    style = DelataButtonStyle.SECONDARY,
                    onClick = {
                        awardIndex = 0
                        showFullSummary = 0
                    },
                    height = 46.dp,
                    depth = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                    onTapFeedback = onTapFeedback
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        DelataButton(
            text = "COMPARTIR RESULTADOS",
            leadingEmoji = "📤",
            style = DelataButtonStyle.ACCENT_YELLOW,
            onClick = {
                val summary = buildShareSummaryText(
                    roomCode = snapshot.metadata.roomCode,
                    cycle = snapshot.gameState.cycle,
                    awards = awards,
                    playerStats = playerStats,
                    groupStats = groupStats
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "DELATA — Resumen del Ciclo ${snapshot.gameState.cycle}")
                    putExtra(Intent.EXTRA_TEXT, summary)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "Compartir resultados DELATA"))
                }
            },
            height = 50.dp,
            depth = 3.dp,
            modifier = Modifier.fillMaxWidth(),
            onTapFeedback = onTapFeedback
        )

        if (isHost) {
            DelataButton(
                text = "NUEVAS PREGUNTAS (OTRO CICLO)",
                leadingEmoji = "🔥",
                onClick = onNextCycle,
                style = DelataButtonStyle.PRIMARY,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth(),
                onTapFeedback = onTapFeedback
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DelataButton(
                    text = "VOLVER A SALA",
                    style = DelataButtonStyle.ACCENT_BLUE,
                    onClick = onBackToLobby,
                    height = 48.dp,
                    depth = 3.dp,
                    modifier = Modifier.weight(1f),
                    onTapFeedback = onTapFeedback
                )
                DelataButton(
                    text = "FINALIZAR",
                    style = DelataButtonStyle.SECONDARY,
                    onClick = onFinishRoom,
                    height = 48.dp,
                    depth = 3.dp,
                    modifier = Modifier.weight(1f),
                    onTapFeedback = onTapFeedback
                )
            }
        } else {
            DelataButton(
                text = "SALIR DE LA SALA",
                style = DelataButtonStyle.SECONDARY,
                onClick = onLeaveRoom,
                height = 48.dp,
                depth = 3.dp,
                modifier = Modifier.fillMaxWidth(),
                onTapFeedback = onTapFeedback
            )
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = DelataColors.InkMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = DelataColors.InkBlack)
    }
}

internal fun buildShareSummaryText(
    roomCode: String,
    cycle: Int,
    awards: List<PlayerAward>,
    playerStats: List<PlayerStatRow>,
    groupStats: GroupStats?
): String = buildString {
    val roomSuffix = if (roomCode.isNotBlank()) " (Sala $roomCode)" else ""
    append("🔥 DELATA — Resumen del Ciclo $cycle$roomSuffix\n")

    if (awards.isNotEmpty()) {
        append("\n🏆 Premios destacados:\n")
        awards.forEach { award ->
            append("• ${award.type.emoji} ${award.type.title}: ${award.playerName} (${award.statHeadline})\n")
        }
    } else if (playerStats.isNotEmpty()) {
        append("\n👥 Jugadores destacados:\n")
        playerStats.sortedByDescending { it.votesReceived }.take(3).forEachIndexed { idx, row ->
            append("${idx + 1}. ${row.player.name} — ${row.votesReceived} votos (${row.voteSharePercent}%)\n")
        }
    }

    if (groupStats != null) {
        append("\n📊 Datos del grupo:\n")
        append("• Preguntas jugadas: ${groupStats.totalQuestions}\n")
        append("• Votos totales: ${groupStats.totalVotes}\n")
        append("• Unanimidades: ${groupStats.unanimityCount} • Empates: ${groupStats.tieCount}\n")
        groupStats.mostVotedPlayerName?.let { append("• Más señalado: $it\n") }
        groupStats.topConsensusQuestion?.let { append("• Mayor consenso: $it\n") }
    }

    append("\nTodos tienen secretos. Tus amigos tienen pruebas. 🃏")
}

@Preview(showBackground = true, widthDp = 412, heightDp = 1040)
@Composable
private fun StatisticsScreenPreview() {
    val p1 = Player(uid = "p1", name = "Andrés", avatarId = "fox", isHost = true, joinedAt = 1L)
    val p2 = Player(uid = "p2", name = "Vale", avatarId = "cat", joinedAt = 2L)
    val awards = listOf(
        PlayerAward(
            type = AwardType.USUAL_SUSPECT,
            playerUid = "p2",
            playerName = "Vale",
            avatarId = "cat",
            statHeadline = "Señalada en 3 de 4 rondas",
            description = AwardType.USUAL_SUSPECT.tagline
        )
    )
    val stats = listOf(
        PlayerStatRow(p2, timesMostVoted = 3, votesReceived = 9, voteSharePercent = 56, votesCast = 4, questionsCreated = 1, predictionsCorrect = 2, predictionsTotal = 4, ties = 0, streak = 3, roundsWithZeroVotes = 0, majorityMatches = 3, minorityVotes = 1),
        PlayerStatRow(p1, timesMostVoted = 1, votesReceived = 4, voteSharePercent = 25, votesCast = 4, questionsCreated = 1, predictionsCorrect = 3, predictionsTotal = 4, ties = 0, streak = 1, roundsWithZeroVotes = 1, majorityMatches = 4, minorityVotes = 0)
    )
    val group = GroupStats(
        totalQuestions = 4,
        totalVotes = 16,
        unanimityCount = 1,
        tieCount = 0,
        topConsensusQuestion = "¿Quién es más probable que mande un audio de 8 minutos?",
        mostDividedQuestion = "¿Quién sobreviviría más en una isla desierta?",
        mostReactedQuestion = null,
        mostVotedPlayerName = "Vale",
        durationSeconds = 180,
        fastestRoundSeconds = 22
    )
    DelataTheme {
        StatisticsScreen(
            snapshot = RoomSnapshot(
                metadata = RoomMetadata(roomCode = "D7K4P", hostUid = "p1"),
                players = mapOf("p1" to p1, "p2" to p2)
            ),
            myUid = "p1",
            awards = awards,
            playerStats = stats,
            groupStats = group,
            onNextCycle = {},
            onBackToLobby = {},
            onFinishRoom = {},
            onLeaveRoom = {},
            onTapFeedback = {}
        )
    }
}
