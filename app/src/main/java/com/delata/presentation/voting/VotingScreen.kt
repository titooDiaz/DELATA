package com.delata.presentation.voting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.delata.domain.model.GameState
import com.delata.domain.model.PhaseProgress
import com.delata.domain.model.Player
import com.delata.domain.model.RoomMetadata
import com.delata.domain.model.RoomSnapshot
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataDialog
import com.delata.ui.components.DelataPlayerCard
import com.delata.ui.components.DelataProgressBar
import com.delata.ui.components.DelataTimer
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataSpacing
import com.delata.ui.theme.DelataTheme

@Composable
fun VotingScreen(
    snapshot: RoomSnapshot,
    myUid: String?,
    remainingSeconds: Int = 0,
    totalSeconds: Int = 0,
    myVoteTargetUid: String?,
    myPredictionTargetUid: String?,
    onVote: (String) -> Unit,
    onPassVote: () -> Unit,
    onPredict: (String) -> Unit,
    onTapFeedback: () -> Unit,
    onSkipQuestion: () -> Unit = {},
    timerContent: @Composable () -> Unit = {
        DelataTimer(remainingSeconds = remainingSeconds, totalSeconds = totalSeconds)
    }
) {
    val roundKey = snapshot.gameState.roundKey
    val isHost = myUid != null && snapshot.metadata.hostUid == myUid
    var showSkipConfirm by remember(roundKey) { mutableStateOf(false) }
    val hasVoted = myVoteTargetUid != null || (myUid != null && myUid in snapshot.progress.votedUids)
    val canChange = snapshot.settings.allowVoteChange
    val showPredictions = hasVoted && snapshot.settings.predictionsEnabled && myPredictionTargetUid == null

    val eligibleTargets = snapshot.activePlayers.filter { p ->
        snapshot.settings.allowSelfVote || p.uid != myUid
    }
    val votedCount = snapshot.progress.votedUids.size
    val totalEligible = snapshot.activePlayers.size.coerceAtLeast(1)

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
        timerContent()

        DelataCard(
            containerColor = DelataColors.CreamWarm,
            borderColor = DelataColors.PrimaryRed.copy(alpha = 0.45f),
            shadowColor = DelataColors.PrimaryRed.copy(alpha = 0.16f),
            shadowOffset = 4.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Text(
                text = snapshot.gameState.activeQuestionText,
                style = MaterialTheme.typography.titleLarge,
                color = DelataColors.InkBlack,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (showPredictions) {
            Text(
                text = "🔮 PREDICCIÓN EXTRA",
                style = MaterialTheme.typography.labelLarge,
                color = DelataColors.PurpleDark
            )
            Text(
                text = "¿Quién crees que se llevará más votos?",
                style = MaterialTheme.typography.headlineMedium,
                color = DelataColors.InkBlack,
                textAlign = TextAlign.Center
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                snapshot.activePlayers.forEach { p ->
                    key(p.uid) {
                        DelataPlayerCard(
                            player = p,
                            selected = false,
                            subText = "Toca para predecir",
                            showConnectionDot = false,
                            onClick = { onPredict(p.uid) }
                        )
                    }
                }
            }
        } else {
            Text(
                text = if (hasVoted && !canChange) "🔒 VOTO SECRETO REGISTRADO" else "¿A QUIÉN DELATAS?",
                style = MaterialTheme.typography.headlineLarge,
                color = if (hasVoted && !canChange) DelataColors.GreenDark else DelataColors.PrimaryRed,
                textAlign = TextAlign.Center
            )
            if (hasVoted && myPredictionTargetUid != null) {
                val predName = snapshot.players[myPredictionTargetUid]?.name.orEmpty()
                Text(
                    text = "Tu predicción: $predName 🔮",
                    style = MaterialTheme.typography.labelMedium,
                    color = DelataColors.PurpleDark
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                eligibleTargets.forEach { player ->
                    key(player.uid) {
                        val isSelected = myVoteTargetUid == player.uid
                        DelataPlayerCard(
                            player = player,
                            selected = isSelected,
                            badgeText = if (isSelected) "✓ Elegido" else null,
                            showConnectionDot = true,
                            onClick = if (!hasVoted || canChange) { { onVote(player.uid) } } else null
                        )
                    }
                }
            }

            if (snapshot.settings.allowPassVote && (!hasVoted || canChange)) {
                Spacer(Modifier.height(4.dp))
                DelataButton(
                    text = "PASAR (NO DELATAR)",
                    leadingEmoji = "🤐",
                    onClick = onPassVote,
                    style = DelataButtonStyle.SECONDARY,
                    height = 46.dp,
                    depth = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                    onTapFeedback = onTapFeedback
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        DelataCard(
            contentPadding = PaddingValues(14.dp),
            containerColor = DelataColors.CreamWarm,
            shadowOffset = 3.dp
        ) {
            Text(
                text = "$votedCount de $totalEligible jugadores ya votaron",
                style = MaterialTheme.typography.titleSmall,
                color = DelataColors.InkBlack,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            DelataProgressBar(
                progress = votedCount.toFloat() / totalEligible.toFloat(),
                fillColor = DelataColors.Blue
            )
        }

        if (isHost) {
            DelataButton(
                text = "OMITIR PREGUNTA",
                leadingEmoji = "⏭️",
                style = DelataButtonStyle.SECONDARY,
                height = 40.dp,
                depth = 2.dp,
                modifier = Modifier.width(236.dp),
                onClick = { showSkipConfirm = true },
                onTapFeedback = onTapFeedback
            )
        }
    }

    if (showSkipConfirm) {
        val state = snapshot.gameState
        val hasMoreQuestions = (state.roundIndex + 1) < state.totalQuestionsInCycle
        DelataDialog(
            title = "¿OMITIR ESTA PREGUNTA?",
            message = if (hasMoreQuestions) {
                "Se descartará sin registrar votos y pasarán a la siguiente pregunta."
            } else {
                "Es la última pregunta del ciclo. Se cerrará el ciclo y pasarán a los resultados."
            },
            emoji = "⏭️",
            confirmText = "SÍ, OMITIR",
            dismissText = "CANCELAR",
            onConfirm = {
                showSkipConfirm = false
                onSkipQuestion()
            },
            onDismiss = { showSkipConfirm = false }
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 1040)
@Composable
private fun VotingScreenPreview() {
    val players = mapOf(
        "p1" to Player(uid = "p1", name = "Andrés", avatarId = "fox", isHost = true, joinedAt = 1L),
        "p2" to Player(uid = "p2", name = "Vale", avatarId = "cat", joinedAt = 2L),
        "p3" to Player(uid = "p3", name = "Mateo", avatarId = "panda", joinedAt = 3L),
        "p4" to Player(uid = "p4", name = "Lucía", avatarId = "alien", joinedAt = 4L)
    )
    DelataTheme {
        VotingScreen(
            snapshot = RoomSnapshot(
                metadata = RoomMetadata(roomCode = "D7K4P", hostUid = "p1"),
                players = players,
                gameState = GameState(
                    activeQuestionText = "¿Quién es más probable que mande un audio de 8 minutos?"
                ),
                progress = PhaseProgress(votedUids = setOf("p2", "p3"), eligibleCount = 4)
            ),
            myUid = "p1",
            remainingSeconds = 11,
            totalSeconds = 15,
            myVoteTargetUid = "p2",
            myPredictionTargetUid = null,
            onVote = {},
            onPassVote = {},
            onPredict = {},
            onTapFeedback = {}
        )
    }
}
