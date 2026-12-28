package com.delata.presentation.howto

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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing
import kotlinx.coroutines.launch

private data class TutorialCard(
    val step: String,
    val emoji: String,
    val title: String,
    val body: String,
    val accent: Color
)

@Composable
fun HowToPlayScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    onTapFeedback: () -> Unit
) {
    val cards = listOf(
        TutorialCard(
            step = "PASO 1",
            emoji = "🎟️",
            title = "Crea o entra a una sala",
            body = "Elige tu nombre y avatar. Comparte el código de 5 letras con 3 a 10 amigos desde cualquier red.",
            accent = DelataColors.PrimaryRed
        ),
        TutorialCard(
            step = "PASO 2",
            emoji = "✍️",
            title = "Escribe preguntas",
            body = "Completa «¿Quién es más probable que...?» en secreto o usa una sugerencia de nuestro mazo de 165 cartas.",
            accent = DelataColors.Purple
        ),
        TutorialCard(
            step = "PASO 3",
            emoji = "🤫",
            title = "Vota en secreto",
            body = "Nadie ve tu voto hasta que se cierra la ronda. También puedes predecir quién se llevará más votos.",
            accent = DelataColors.Blue
        ),
        TutorialCard(
            step = "PASO 4",
            emoji = "🏆",
            title = "Descubre qué piensa el grupo",
            body = "Llegan el suspenso, la revelación dramática, las reacciones en vivo y premios coleccionables de la partida.",
            accent = DelataColors.Green
        )
    )

    val pagerState = rememberPagerState(pageCount = { cards.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PaperWhite)
            .safeDrawingPadding()
            .padding(DelataSpacing.Lg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DelataButton(
                text = "←",
                onClick = onBack,
                style = DelataButtonStyle.SECONDARY,
                height = 44.dp,
                depth = 3.dp,
                modifier = Modifier.width(64.dp),
                onTapFeedback = onTapFeedback
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "¿Cómo jugar?",
                style = MaterialTheme.typography.headlineLarge,
                color = DelataColors.InkBlack
            )
        }

        Spacer(Modifier.weight(1f))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 6.dp),
            pageSpacing = 14.dp
        ) { page ->
            val card = cards[page]
            DelataCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = card.accent,
                shadowColor = card.accent.copy(alpha = 0.3f),
                shadowOffset = 7.dp,
                shape = DelataShapes.ExtraLarge,
                contentPadding = PaddingValues(28.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = card.step,
                        style = MaterialTheme.typography.labelMedium,
                        color = card.accent
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(text = card.emoji, fontSize = 64.sp)
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = DelataColors.InkBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = card.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = DelataColors.InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Dots indicator
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(cards.size) { index ->
                val active = pagerState.currentPage == index
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .height(10.dp)
                        .width(if (active) 28.dp else 10.dp)
                        .clip(CircleShape)
                        .background(if (active) DelataColors.PrimaryRed else DelataColors.SoftGray)
                )
            }
        }

        Spacer(Modifier.weight(1f))

        val isLast = pagerState.currentPage == cards.lastIndex
        DelataButton(
            text = if (isLast) "¡A JUGAR!" else "SIGUIENTE",
            leadingEmoji = if (isLast) "🔥" else null,
            onClick = {
                if (isLast) {
                    onDone()
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            onTapFeedback = onTapFeedback
        )
    }
}
