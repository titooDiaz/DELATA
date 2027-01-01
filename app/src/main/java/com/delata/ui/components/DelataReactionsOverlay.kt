package com.delata.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.domain.model.ReactionEvent
import com.delata.ui.theme.LocalDelataMotion
import kotlin.math.abs
import kotlin.math.sin

val DELATA_REACTION_EMOJIS = listOf("😂", "😱", "👀", "🤐", "🔥", "💀", "👏")

@Composable
fun DelataReactionsOverlay(
    reactions: List<ReactionEvent>,
    modifier: Modifier = Modifier
) {
    val motion = LocalDelataMotion.current
    if (motion.disableParticles) return
    val visible = reactions.takeLast(12)
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val sizeProvider = remember { { containerSize } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        visible.forEach { reaction ->
            key(reaction.id) {
                FloatingEmoji(
                    reaction = reaction,
                    reduce = motion.reduceAnimations,
                    containerSizeProvider = sizeProvider
                )
            }
        }
    }
}

@Composable
private fun FloatingEmoji(
    reaction: ReactionEvent,
    reduce: Boolean,
    containerSizeProvider: () -> IntSize
) {
    val progress = remember(reaction.id) { Animatable(0f) }
    var finished by remember(reaction.id) { mutableStateOf(false) }
    val laneFraction = remember(reaction.id) {
        val bucket = abs(reaction.id.hashCode()) % 7
        0.14f + (bucket / 6f) * 0.72f
    }

    LaunchedEffect(reaction.id) {
        finished = false
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = if (reduce) 900 else 1800, easing = LinearEasing)
        )
        finished = true
    }

    if (finished) return

    Text(
        text = reaction.emoji,
        fontSize = 36.sp,
        modifier = Modifier.graphicsLayer {
            val p = progress.value
            val cSize = containerSizeProvider()
            if (p >= 1f || cSize.width == 0 || cSize.height == 0) {
                alpha = 0f
                return@graphicsLayer
            }
            val swayPx = if (reduce) 0f else sin(p * 6f) * 18.dp.toPx()
            translationX = cSize.width * laneFraction + swayPx - 18.dp.toPx()
            translationY = cSize.height * (0.78f - p * 0.62f)
            alpha = (1f - (p - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0f, 1f)
        }
    )
}
