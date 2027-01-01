package com.delata.presentation.writing

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.domain.game.QuestionNormalizer
import com.delata.domain.model.GameSettings
import com.delata.domain.model.LocalQuestion
import com.delata.domain.model.PhaseProgress
import com.delata.domain.model.Player
import com.delata.domain.model.QuestionCategory
import com.delata.domain.model.RoomMetadata
import com.delata.domain.model.RoomSnapshot
import com.delata.ui.components.DelataBottomSheet
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataChip
import com.delata.ui.components.DelataMascotBadge
import com.delata.ui.components.DelataProgressBar
import com.delata.ui.components.DelataTimer
import com.delata.ui.components.MascotMood
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing
import com.delata.ui.theme.DelataTheme

@Composable
fun WritingScreen(
    snapshot: RoomSnapshot,
    myUid: String?,
    draft: String,
    remainingSeconds: Int = 0,
    totalSeconds: Int = 0,
    submitted: Boolean,
    submittedCount: Int = 0,
    isSubmitting: Boolean = false,
    suggestion: LocalQuestion?,
    selectedCategory: QuestionCategory?,
    onDraftChange: (String) -> Unit,
    onRequestSuggestion: (QuestionCategory?) -> Unit,
    onUseSuggestion: (LocalQuestion) -> Unit,
    onUseRandom: () -> Unit,
    onSubmit: () -> Unit,
    onPass: () -> Unit,
    onTapFeedback: () -> Unit,
    timerContent: @Composable () -> Unit = {
        DelataTimer(remainingSeconds = remainingSeconds, totalSeconds = totalSeconds)
    }
) {
    var showSuggestionSheet by remember { mutableStateOf(false) }
    val requiredQuestions = snapshot.settings.questionsPerPlayer.coerceIn(1, 5)
    val safeSubmittedCount = submittedCount.coerceIn(0, requiredQuestions)
    val currentQuestionNumber = (safeSubmittedCount + 1).coerceAtMost(requiredQuestions)
    val isDone = submitted || safeSubmittedCount >= requiredQuestions
    val doneCount = snapshot.progress.submittedUids.size
    val totalPlayers = snapshot.activePlayers.size.coerceAtLeast(1)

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

        Text(
            text = when {
                requiredQuestions > 1 && isDone -> "Ciclo ${snapshot.gameState.cycle} • Escritura completada"
                requiredQuestions > 1 -> "Ciclo ${snapshot.gameState.cycle} • Pregunta $currentQuestionNumber de $requiredQuestions"
                else -> "Ciclo ${snapshot.gameState.cycle} • Escritura secreta"
            },
            style = MaterialTheme.typography.labelMedium,
            color = DelataColors.PurpleDark
        )

        if (!isDone && requiredQuestions > 1) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DelataProgressBar(
                    progress = safeSubmittedCount.toFloat() / requiredQuestions.toFloat(),
                    fillColor = DelataColors.Purple,
                    height = 10.dp
                )
                Text(
                    text = if (safeSubmittedCount == 0) {
                        "Escribe $requiredQuestions preguntas para esta ronda"
                    } else {
                        "✓ $safeSubmittedCount de $requiredQuestions enviada${if (safeSubmittedCount == 1) "" else "s"} — escribe la siguiente"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (safeSubmittedCount > 0) DelataColors.GreenDark else DelataColors.InkMuted,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (isDone) {
            Spacer(Modifier.height(12.dp))
            DelataCard(
                borderColor = DelataColors.Green,
                shadowColor = DelataColors.Green.copy(alpha = 0.35f),
                shadowOffset = 7.dp,
                contentPadding = PaddingValues(28.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DelataMascotBadge(size = 86.dp, mood = MascotMood.CELEBRATE)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = when {
                            requiredQuestions > 1 && safeSubmittedCount > 1 -> "¡$safeSubmittedCount PREGUNTAS ENVIADAS!"
                            requiredQuestions > 1 && safeSubmittedCount == 0 -> "¡LISTO PARA VOTAR!"
                            else -> "¡PREGUNTA ENVIADA!"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = DelataColors.GreenDark,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (safeSubmittedCount > 1) {
                            "Nadie puede ver tus cartas hasta que empiece la votación."
                        } else {
                            "Nadie puede ver tu carta hasta que empiece la votación."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = DelataColors.InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Big tactile question card
            DelataCard(
                rotationDegrees = -1f,
                containerColor = DelataColors.CardWhite,
                borderColor = DelataColors.PrimaryRed,
                shadowColor = DelataColors.DarkRed.copy(alpha = 0.3f),
                shadowOffset = 7.dp,
                shape = DelataShapes.ExtraLarge,
                contentPadding = PaddingValues(22.dp)
            ) {
                Text(
                    text = "¿QUIÉN ES MÁS\nPROBABLE QUE...?",
                    style = MaterialTheme.typography.displaySmall,
                    color = DelataColors.PrimaryRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    placeholder = { Text("Escribe aquí el resto de tu pregunta...\nEj: tenga una doble vida") },
                    minLines = 3,
                    maxLines = 4,
                    shape = DelataShapes.Medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DelataColors.PrimaryRed,
                        unfocusedBorderColor = DelataColors.BorderGray,
                        focusedContainerColor = DelataColors.CreamWarm,
                        unfocusedContainerColor = DelataColors.CreamWarm
                    ),
                    supportingText = {
                        Text(
                            text = "${draft.length}/${QuestionNormalizer.MAX_LENGTH}",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Local Question Bank Helpers (zero network calls!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DelataButton(
                    text = "SUGERIR",
                    leadingEmoji = "💡",
                    style = DelataButtonStyle.ACCENT_PURPLE,
                    onClick = {
                        onRequestSuggestion(selectedCategory)
                        showSuggestionSheet = true
                    },
                    height = 48.dp,
                    depth = 3.dp,
                    modifier = Modifier.weight(1f),
                    onTapFeedback = onTapFeedback
                )
                DelataButton(
                    text = "ALEATORIA",
                    leadingEmoji = "🎲",
                    style = DelataButtonStyle.ACCENT_YELLOW,
                    onClick = onUseRandom,
                    height = 48.dp,
                    depth = 3.dp,
                    modifier = Modifier.weight(1f),
                    onTapFeedback = onTapFeedback
                )
            }

            DelataButton(
                text = when {
                    isSubmitting -> "ENVIANDO..."
                    requiredQuestions > 1 -> "ENVIAR PREGUNTA ($currentQuestionNumber/$requiredQuestions)"
                    else -> "ENVIAR PREGUNTA"
                },
                leadingEmoji = "📨",
                onClick = onSubmit,
                enabled = !isSubmitting && draft.trim().length >= QuestionNormalizer.MIN_LENGTH,
                height = 58.dp,
                modifier = Modifier.fillMaxWidth()
            )

            DelataButton(
                text = if (requiredQuestions > 1 && safeSubmittedCount > 0) {
                    "TERMINAR CON $safeSubmittedCount ENVIADA${if (safeSubmittedCount == 1) "" else "S"}"
                } else {
                    "PASAR ESTA VEZ"
                },
                onClick = onPass,
                enabled = !isSubmitting,
                style = DelataButtonStyle.SECONDARY,
                height = 44.dp,
                depth = 3.dp,
                modifier = Modifier.fillMaxWidth(),
                onTapFeedback = onTapFeedback
            )
        }

        Spacer(Modifier.height(4.dp))

        // Live sync progress
        DelataCard(
            contentPadding = PaddingValues(14.dp),
            containerColor = DelataColors.CreamWarm,
            shadowOffset = 3.dp
        ) {
            Text(
                text = "$doneCount de $totalPlayers jugadores ya terminaron",
                style = MaterialTheme.typography.titleSmall,
                color = DelataColors.InkBlack,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            DelataProgressBar(
                progress = doneCount.toFloat() / totalPlayers.toFloat(),
                fillColor = DelataColors.Green
            )
        }
    }

    if (showSuggestionSheet) {
        DelataBottomSheet(onDismissRequest = { showSuggestionSheet = false }) {
            Text("💡 Banco de preguntas (local)", style = MaterialTheme.typography.headlineMedium, color = DelataColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DelataChip(
                    text = "Todas",
                    selected = selectedCategory == null,
                    onClick = { onRequestSuggestion(null) }
                )
                QuestionCategory.entries.forEach { cat ->
                    DelataChip(
                        text = cat.label,
                        emoji = cat.emoji,
                        selected = selectedCategory == cat,
                        onClick = { onRequestSuggestion(cat) }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            suggestion?.let { q ->
                DelataCard(
                    borderColor = DelataColors.Purple,
                    shadowColor = DelataColors.Purple.copy(alpha = 0.28f),
                    shadowOffset = 5.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "${q.categoryEnum.emoji} ${q.categoryEnum.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = DelataColors.PurpleDark
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = q.text,
                        style = MaterialTheme.typography.headlineMedium,
                        color = DelataColors.InkBlack
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DelataButton(
                        text = "OTRA",
                        leadingEmoji = "↻",
                        style = DelataButtonStyle.SECONDARY,
                        onClick = { onRequestSuggestion(selectedCategory) },
                        height = 50.dp,
                        depth = 3.dp,
                        modifier = Modifier.weight(1f)
                    )
                    DelataButton(
                        text = "USAR ESTA",
                        leadingEmoji = "✓",
                        style = DelataButtonStyle.ACCENT_GREEN,
                        onClick = {
                            onUseSuggestion(q)
                            showSuggestionSheet = false
                        },
                        height = 50.dp,
                        depth = 3.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 960)
@Composable
private fun WritingScreenPreview() {
    val players = mapOf(
        "p1" to Player(uid = "p1", name = "Andrés", avatarId = "fox", isHost = true, joinedAt = 1L),
        "p2" to Player(uid = "p2", name = "Vale", avatarId = "cat", joinedAt = 2L),
        "p3" to Player(uid = "p3", name = "Mateo", avatarId = "panda", joinedAt = 3L),
        "p4" to Player(uid = "p4", name = "Lucía", avatarId = "alien", joinedAt = 4L)
    )
    DelataTheme {
        WritingScreen(
            snapshot = RoomSnapshot(
                metadata = RoomMetadata(roomCode = "D7K4P", hostUid = "p1"),
                settings = GameSettings(questionsPerPlayer = 3),
                players = players,
                progress = PhaseProgress(submittedUids = setOf("p2", "p4"), eligibleCount = 4)
            ),
            myUid = "p1",
            draft = "se duerma primero viendo una película",
            remainingSeconds = 22,
            totalSeconds = 30,
            submitted = false,
            submittedCount = 1,
            suggestion = null,
            selectedCategory = null,
            onDraftChange = {},
            onRequestSuggestion = {},
            onUseSuggestion = {},
            onUseRandom = {},
            onSubmit = {},
            onPass = {},
            onTapFeedback = {}
        )
    }
}
