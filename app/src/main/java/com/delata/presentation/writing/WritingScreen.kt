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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.domain.game.QuestionNormalizer
import com.delata.domain.model.LocalQuestion
import com.delata.domain.model.QuestionCategory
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

@Composable
fun WritingScreen(
    snapshot: RoomSnapshot,
    myUid: String?,
    draft: String,
    remainingSeconds: Int,
    totalSeconds: Int,
    submitted: Boolean,
    suggestion: LocalQuestion?,
    selectedCategory: QuestionCategory?,
    onDraftChange: (String) -> Unit,
    onRequestSuggestion: (QuestionCategory?) -> Unit,
    onUseSuggestion: (LocalQuestion) -> Unit,
    onUseRandom: () -> Unit,
    onSubmit: () -> Unit,
    onPass: () -> Unit,
    onTapFeedback: () -> Unit
) {
    var showSuggestionSheet by remember { mutableStateOf(false) }
    val doneCount = snapshot.progress.submittedUids.size
    val totalPlayers = snapshot.activePlayers.size.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PaperWhite)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(DelataSpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(DelataSpacing.Md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DelataTimer(remainingSeconds = remainingSeconds, totalSeconds = totalSeconds)

        Text(
            text = "Ciclo ${snapshot.gameState.cycle} • Escritura secreta",
            style = MaterialTheme.typography.labelMedium,
            color = DelataColors.PurpleDark
        )

        if (submitted) {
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
                        text = "¡PREGUNTA ENVIADA!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = DelataColors.GreenDark,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Nadie puede ver tu carta hasta que empiece la votación.",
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
                text = "ENVIAR PREGUNTA",
                leadingEmoji = "📨",
                onClick = onSubmit,
                enabled = draft.trim().length >= QuestionNormalizer.MIN_LENGTH,
                height = 58.dp,
                modifier = Modifier.fillMaxWidth()
            )

            DelataButton(
                text = "PASAR ESTA VEZ",
                onClick = onPass,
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
