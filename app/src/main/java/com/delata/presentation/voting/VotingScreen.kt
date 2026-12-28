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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.delata.domain.model.RoomSnapshot
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataPlayerCard
import com.delata.ui.components.DelataProgressBar
import com.delata.ui.components.DelataTimer
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataSpacing

@Composable
fun VotingScreen(
    snapshot: RoomSnapshot,
    myUid: String?,
    remainingSeconds: Int,
    totalSeconds: Int,
    myVoteTargetUid: String?,
    myPredictionTargetUid: String?,
    onVote: (String) -> Unit,
    onPassVote: () -> Unit,
    onPredict: (String) -> Unit,
    onTapFeedback: () -> Unit
) {
    val roundKey = snapshot.gameState.roundKey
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
        DelataTimer(remainingSeconds = remainingSeconds, totalSeconds = totalSeconds)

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
                    DelataPlayerCard(
                        player = p,
                        selected = false,
                        subText = "Toca para predecir",
                        showConnectionDot = false,
                        onClick = { onPredict(p.uid) }
                    )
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
    }
}
