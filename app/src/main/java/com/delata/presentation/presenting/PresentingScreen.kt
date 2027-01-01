package com.delata.presentation.presenting

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.domain.game.QuestionNormalizer
import com.delata.domain.model.AuthorVisibility
import com.delata.domain.model.GameState
import com.delata.domain.model.Player
import com.delata.domain.model.RoomMetadata
import com.delata.domain.model.RoomSnapshot
import com.delata.ui.animation.rememberTrembleOffset
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataDialog
import com.delata.ui.components.DelataMascotBadge
import com.delata.ui.components.DelataTimer
import com.delata.ui.components.MascotMood
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing
import com.delata.ui.theme.DelataTheme
import com.delata.ui.theme.LocalDelataMotion

@Composable
fun StartingCountdownScreen(remainingSeconds: Int) {
    val shown = remainingSeconds.coerceIn(1, 3)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PrimaryRed)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DelataMascotBadge(size = 104.dp, mood = MascotMood.CELEBRATE, showBadgeBackground = false)
            Spacer(Modifier.height(14.dp))
            Text(
                text = "PREPÁRENSE...",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White.copy(alpha = 0.9f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "$shown",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp),
                color = DelataColors.Yellow
            )
        }
    }
}

@Composable
fun SelectingScreen() {
    val trembleState = rememberTrembleOffset(enabled = true, amplitude = 4f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.Purple)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DelataMascotBadge(
                size = 96.dp,
                mood = MascotMood.PEEK,
                showBadgeBackground = false,
                modifier = Modifier.graphicsLayer {
                    translationX = trembleState.value.dp.toPx()
                }
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "MEZCLANDO CARTAS...",
                style = MaterialTheme.typography.displaySmall,
                color = DelataColors.PaperWhite,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Seleccionando la siguiente pregunta del grupo",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PresentingScreen(
    snapshot: RoomSnapshot,
    remainingSeconds: Int = 0,
    totalSeconds: Int = 0,
    myUid: String? = null,
    onSkipQuestion: () -> Unit = {},
    onTapFeedback: () -> Unit = {},
    timerContent: @Composable () -> Unit = {
        DelataTimer(remainingSeconds = remainingSeconds, totalSeconds = totalSeconds)
    }
) {
    val motion = LocalDelataMotion.current
    val isPreview = LocalInspectionMode.current
    val isHost = myUid != null && snapshot.metadata.hostUid == myUid
    var showSkipConfirm by remember(snapshot.gameState.roundKey) { mutableStateOf(false) }
    val flip = remember(snapshot.gameState.roundKey) {
        Animatable(if (motion.reduceAnimations || isPreview) 180f else 0f)
    }
    val isFront by remember(flip) {
        derivedStateOf { flip.value >= 90f }
    }

    LaunchedEffect(snapshot.gameState.roundKey) {
        if (!motion.reduceAnimations) {
            flip.snapTo(0f)
            flip.animateTo(180f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        }
    }

    val state = snapshot.gameState
    val qBody = QuestionNormalizer.stripPrefix(state.activeQuestionText)
    val author = if (snapshot.settings.authorVisibility == AuthorVisibility.VISIBLE && state.activeQuestionAuthorUid.isNotBlank()) {
        snapshot.players[state.activeQuestionAuthorUid]
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PaperWhite)
            .safeDrawingPadding()
            .padding(DelataSpacing.Lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            timerContent()
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Pregunta ${state.roundIndex + 1} de ${state.totalQuestionsInCycle.coerceAtLeast(1)}",
                style = MaterialTheme.typography.labelMedium,
                color = DelataColors.InkMuted
            )
        }

        // Flip card!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    rotationY = flip.value
                    cameraDistance = 12f * density
                },
            contentAlignment = Alignment.Center
        ) {
            if (!isFront) {
                DelataCard(
                    containerColor = DelataColors.PrimaryRed,
                    borderColor = DelataColors.DeepRed,
                    shadowColor = DelataColors.DeepRed,
                    shadowOffset = 8.dp,
                    shape = DelataShapes.ExtraLarge,
                    contentPadding = PaddingValues(36.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DelataMascotBadge(size = 96.dp, mood = MascotMood.TENSE, showBadgeBackground = false)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "DELATA",
                            style = MaterialTheme.typography.displaySmall,
                            color = DelataColors.PaperWhite
                        )
                    }
                }
            } else {
                DelataCard(
                    modifier = Modifier.graphicsLayer { rotationY = 180f },
                    containerColor = DelataColors.CardWhite,
                    borderColor = DelataColors.PrimaryRed,
                    shadowColor = DelataColors.DarkRed.copy(alpha = 0.35f),
                    shadowOffset = 8.dp,
                    shape = DelataShapes.ExtraLarge,
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "¿QUIÉN ES MÁS PROBABLE QUE...?",
                            style = MaterialTheme.typography.labelLarge,
                            color = DelataColors.PrimaryRed,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = qBody.ifBlank { state.activeQuestionText },
                            style = MaterialTheme.typography.displaySmall,
                            color = DelataColors.InkBlack,
                            textAlign = TextAlign.Center
                        )
                        if (author != null) {
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = "Pregunta de ${author.avatar.emoji} ${author.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = DelataColors.PurpleDark
                            )
                        }
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DelataMascotBadge(size = 56.dp, mood = MascotMood.POINTING)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Piensa bien... en segundos votas.",
                style = MaterialTheme.typography.titleMedium,
                color = DelataColors.InkMuted
            )
            if (isHost) {
                Spacer(Modifier.height(10.dp))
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
    }

    if (showSkipConfirm) {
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

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun PresentingScreenPreview() {
    DelataTheme {
        PresentingScreen(
            snapshot = RoomSnapshot(
                metadata = RoomMetadata(roomCode = "D7K4P", hostUid = "p1"),
                players = mapOf(
                    "p1" to Player(uid = "p1", name = "Andrés", avatarId = "fox", isHost = true, joinedAt = 1L)
                ),
                gameState = GameState(
                    cycle = 1,
                    roundIndex = 1,
                    totalQuestionsInCycle = 4,
                    activeQuestionText = "¿Quién es más probable que mande un audio de 8 minutos?"
                )
            ),
            remainingSeconds = 4,
            totalSeconds = 5,
            myUid = "p1"
        )
    }
}
