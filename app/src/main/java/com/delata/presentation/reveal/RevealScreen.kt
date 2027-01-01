package com.delata.presentation.reveal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.domain.game.ResultCalculator
import com.delata.domain.model.AuthorVisibility
import com.delata.domain.model.GameState
import com.delata.domain.model.Player
import com.delata.domain.model.RoomMetadata
import com.delata.domain.model.RoomSnapshot
import com.delata.domain.model.RoundResult
import com.delata.domain.model.SpecialEvent
import com.delata.domain.model.VoteVisibility
import com.delata.ui.animation.DelataConfettiBurst
import com.delata.ui.animation.rememberPopInScale
import com.delata.ui.components.DELATA_REACTION_EMOJIS
import com.delata.ui.components.DelataAvatar
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataChip
import com.delata.ui.components.DelataReactionsOverlay
import com.delata.ui.components.DelataResultCard
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing
import com.delata.ui.theme.DelataTheme

@Composable
fun RevealScreen(
    snapshot: RoomSnapshot,
    myUid: String?,
    confettiTriggerKey: String? = null,
    onSendReaction: (String) -> Unit,
    onNext: () -> Unit,
    onTapFeedback: () -> Unit
) {
    val result = snapshot.currentResult
    val isHost = myUid != null && snapshot.metadata.hostUid == myUid
    val hasMoreQuestions = (snapshot.gameState.roundIndex + 1) < snapshot.gameState.totalQuestionsInCycle
    val popScaleState = rememberPopInScale(key = result?.roundKey ?: "empty")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PaperWhite)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(DelataSpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(DelataSpacing.Md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (result == null) {
                Text("Calculando resultados...", style = MaterialTheme.typography.headlineMedium)
                return@Column
            }

            // Special Event Banner
            if (result.specialEvent != SpecialEvent.NONE) {
                Surface(
                    shape = DelataShapes.Pill,
                    color = when (result.specialEvent) {
                        SpecialEvent.UNANIMITY -> DelataColors.Yellow
                        SpecialEvent.SPLIT_GROUP -> DelataColors.Purple
                        else -> DelataColors.PrimaryRed
                    },
                    border = BorderStroke(2.dp, DelataColors.InkBlack.copy(alpha = 0.15f))
                ) {
                    Text(
                        text = "${result.specialEvent.emoji} ${result.specialEvent.title}",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (result.specialEvent == SpecialEvent.UNANIMITY) DelataColors.InkBlack else Color.White
                    )
                }
            }

            // Winner Card
            DelataCard(
                modifier = Modifier.graphicsLayer {
                    val s = popScaleState.value
                    scaleX = s
                    scaleY = s
                },
                containerColor = when {
                    result.totalVotes == 0 -> DelataColors.CreamWarm
                    result.isTie -> DelataColors.PurpleSoft
                    else -> DelataColors.PrimaryRed
                },
                borderColor = when {
                    result.totalVotes == 0 -> DelataColors.BorderGray
                    result.isTie -> DelataColors.PurpleDark
                    else -> DelataColors.DeepRed
                },
                shadowColor = when {
                    result.totalVotes == 0 -> DelataColors.SoftGray
                    result.isTie -> DelataColors.PurpleDark.copy(alpha = 0.35f)
                    else -> DelataColors.DeepRed
                },
                shadowOffset = 7.dp,
                shape = DelataShapes.ExtraLarge,
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val onDark = result.totalVotes > 0 && !result.isTie
                    Text(
                        text = when {
                            result.totalVotes == 0 -> "NADIE QUISO DELATAR A NADIE"
                            result.isTie -> "¡EL GRUPO ESTÁ DIVIDIDO!"
                            result.specialEvent == SpecialEvent.UNANIMITY -> "¡UNANIMIDAD!"
                            else -> "¡DELATADO!"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (onDark) DelataColors.Yellow else DelataColors.InkBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))

                    if (result.totalVotes == 0) {
                        Text("🤐", fontSize = 56.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No hubo votos válidos en esta ronda.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = DelataColors.InkMuted,
                            textAlign = TextAlign.Center
                        )
                    } else if (result.isTie) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            result.winnerUids.forEach { wUid ->
                                val p = snapshot.players[wUid]
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    DelataAvatar(avatarId = p?.avatarId ?: "fox", size = 64.dp, isHighlighted = true)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = p?.name ?: "?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DelataColors.InkBlack
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Empate con ${result.topCount} votos cada uno",
                            style = MaterialTheme.typography.titleMedium,
                            color = DelataColors.PurpleDark
                        )
                    } else {
                        val winner = snapshot.players[result.winnerUids.first()]
                        DelataAvatar(avatarId = winner?.avatarId ?: "fox", size = 86.dp, isHighlighted = false)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = winner?.name?.uppercase() ?: "?",
                            style = MaterialTheme.typography.displayMedium,
                            color = DelataColors.PaperWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${result.topCount} DE ${result.totalVotes} VOTOS • ${result.topPercentage}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = DelataColors.Yellow
                        )
                    }
                }
            }

            // Question reminder + author if configured
            Text(
                text = result.questionText,
                style = MaterialTheme.typography.titleMedium,
                color = DelataColors.InkMuted,
                textAlign = TextAlign.Center
            )
            if (snapshot.settings.authorVisibility != AuthorVisibility.HIDDEN && result.authorUid.isNotBlank()) {
                val author = snapshot.players[result.authorUid]
                if (author != null) {
                    Text(
                        text = "✍️ Escrita por ${author.avatar.emoji} ${author.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = DelataColors.PurpleDark
                    )
                }
            }

            // Distribution bars
            val orderedRows = snapshot.activePlayers
                .map { it to (result.counts[it.uid] ?: 0) }
                .sortedByDescending { it.second }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                orderedRows.forEach { (player, count) ->
                    key(player.uid) {
                        DelataResultCard(
                            playerName = player.name,
                            avatarId = player.avatarId,
                            votes = count,
                            totalVotes = result.totalVotes,
                            isWinner = player.uid in result.winnerUids && count > 0
                        )
                    }
                }
            }

            // Detectives de la ronda (uses existing RoundResult.predictionHits, 0 extra RTDB bytes)
            if (result.predictionHits.isNotEmpty()) {
                val totalPredictions = result.predictionHits.size
                val hitUids = result.predictionHits.filterValues { it }.keys.toList()
                val myHit: Boolean? = myUid?.let { result.predictionHits[it] }
                val hitPlayers = hitUids
                    .mapNotNull { snapshot.players[it] }
                    .sortedByDescending { it.uid == myUid }
                val localPlayerHit = myHit == true

                DelataCard(
                    containerColor = if (localPlayerHit) DelataColors.PurpleSoft else DelataColors.CreamWarm,
                    borderColor = if (localPlayerHit) DelataColors.Purple else DelataColors.Purple.copy(alpha = 0.4f),
                    shadowColor = if (localPlayerHit) DelataColors.PurpleDark.copy(alpha = 0.28f) else DelataColors.PurpleDark.copy(alpha = 0.14f),
                    shadowOffset = if (localPlayerHit) 4.dp else 3.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🕵️ Detectives de la ronda",
                            style = MaterialTheme.typography.titleMedium,
                            color = DelataColors.PurpleDark,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = DelataShapes.Pill,
                            color = if (localPlayerHit) DelataColors.Purple else DelataColors.PurpleSoft,
                            border = BorderStroke(1.dp, DelataColors.Purple.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${hitUids.size}/$totalPredictions",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (localPlayerHit) Color.White else DelataColors.PurpleDark
                            )
                        }
                    }

                    if (myHit == true) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = DelataShapes.Medium,
                            color = DelataColors.Yellow,
                            border = BorderStroke(1.5.dp, DelataColors.YellowDark)
                        ) {
                            Text(
                                text = "🎯 ¡ACERTASTE TU PREDICCIÓN!",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = DelataColors.InkBlack,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (myHit == false) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Esta vez no atinaste tu predicción 👀",
                            style = MaterialTheme.typography.bodySmall,
                            color = DelataColors.InkMuted
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    if (hitPlayers.isEmpty()) {
                        Text(
                            text = "Nadie acertó la predicción en esta ronda 🔮",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DelataColors.InkMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            hitPlayers.forEach { player ->
                                key(player.uid) {
                                    val isMe = player.uid == myUid
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        DelataAvatar(
                                            avatarId = player.avatarId,
                                            size = 32.dp,
                                            isHighlighted = isMe
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = if (isMe) "${player.name} (Tú)" else player.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = DelataColors.InkBlack,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = DelataShapes.Pill,
                                            color = DelataColors.GreenSoft,
                                            border = BorderStroke(1.dp, DelataColors.Green.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = "✓ Acertó",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DelataColors.GreenDark
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Revealed votes if host enabled VISIBLE_AT_END
            if (snapshot.settings.voteVisibility == VoteVisibility.VISIBLE_AT_END && result.revealedVotes.isNotEmpty()) {
                DelataCard(contentPadding = PaddingValues(14.dp), containerColor = DelataColors.CreamWarm, shadowOffset = 3.dp) {
                    Text("👀 Quién votó por quién", style = MaterialTheme.typography.titleSmall, color = DelataColors.InkBlack)
                    Spacer(Modifier.height(6.dp))
                    result.revealedVotes.forEach { (voterUid, targetUid) ->
                        val voterName = snapshot.players[voterUid]?.name ?: "?"
                        val targetLabel = if (targetUid == ResultCalculator.PASS_VOTE) "Pasó 🤐" else snapshot.players[targetUid]?.name ?: "?"
                        Text(
                            text = "$voterName → $targetLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DelataColors.InkMuted
                        )
                    }
                }
            }

            // Quick emoji reactions bar
            if (snapshot.settings.reactionsEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DELATA_REACTION_EMOJIS.forEach { emoji ->
                        DelataChip(
                            text = emoji,
                            selected = false,
                            onClick = { onSendReaction(emoji) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            if (isHost) {
                DelataButton(
                    text = if (hasMoreQuestions) "SIGUIENTE PREGUNTA" else "VER PREMIOS Y ESTADÍSTICAS",
                    leadingEmoji = if (hasMoreQuestions) "🃏" else "🏆",
                    onClick = onNext,
                    style = if (hasMoreQuestions) DelataButtonStyle.ACCENT_BLUE else DelataButtonStyle.ACCENT_YELLOW,
                    height = 58.dp,
                    modifier = Modifier.fillMaxWidth(),
                    onTapFeedback = onTapFeedback
                )
            } else {
                Text(
                    text = "Esperando a que el anfitrión avance...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DelataColors.InkMuted
                )
            }
        }

        // Confetti burst triggered once per round via DelataUiEffect.PlayConfetti
        if (result != null && confettiTriggerKey != null && confettiTriggerKey == result.roundKey) {
            DelataConfettiBurst(triggerKey = confettiTriggerKey)
        }

        // Floating emoji reactions
        val roundReactions = snapshot.reactions.filter { it.roundKey == snapshot.gameState.roundKey }
        DelataReactionsOverlay(reactions = roundReactions)
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 1120)
@Composable
private fun RevealScreenPreview() {
    val players = mapOf(
        "p1" to Player(uid = "p1", name = "Andrés", avatarId = "fox", isHost = true, joinedAt = 1L),
        "p2" to Player(uid = "p2", name = "Vale", avatarId = "cat", joinedAt = 2L),
        "p3" to Player(uid = "p3", name = "Mateo", avatarId = "panda", joinedAt = 3L),
        "p4" to Player(uid = "p4", name = "Lucía", avatarId = "alien", joinedAt = 4L)
    )
    val result = RoundResult(
        roundKey = "c1_r0",
        cycle = 1,
        roundIndex = 0,
        questionId = "q1",
        questionText = "¿Quién es más probable que mande un audio de 8 minutos?",
        totalVotes = 4,
        eligibleCount = 4,
        counts = mapOf("p2" to 4),
        winnerUids = listOf("p2"),
        specialEvent = SpecialEvent.UNANIMITY,
        predictionHits = mapOf("p1" to true, "p3" to true, "p4" to false)
    )
    DelataTheme {
        RevealScreen(
            snapshot = RoomSnapshot(
                metadata = RoomMetadata(roomCode = "D7K4P", hostUid = "p1"),
                players = players,
                gameState = GameState(
                    cycle = 1,
                    roundIndex = 0,
                    totalQuestionsInCycle = 4,
                    activeRoundKey = "c1_r0"
                ),
                currentResult = result
            ),
            myUid = "p1",
            confettiTriggerKey = null,
            onSendReaction = {},
            onNext = {},
            onTapFeedback = {}
        )
    }
}
