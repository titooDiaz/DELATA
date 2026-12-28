package com.delata.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.domain.model.ReactionEvent
import com.delata.ui.theme.LocalDelataMotion
import kotlin.math.abs
import kotlin.math.roundToInt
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
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        visible.forEach { reaction ->
            FloatingEmoji(
                reaction = reaction,
                reduce = motion.reduceAnimations,
                containerWidthPx = widthPx,
                containerHeightPx = heightPx
            )
        }
    }
}

@Composable
private fun FloatingEmoji(
    reaction: ReactionEvent,
    reduce: Boolean,
    containerWidthPx: Float,
    containerHeightPx: Float
) {
    val progress = remember(reaction.id) { Animatable(0f) }
    val density = LocalDensity.current
    val laneFraction = remember(reaction.id) {
        val bucket = abs(reaction.id.hashCode()) % 7
        0.14f + (bucket / 6f) * 0.72f
    }

    LaunchedEffect(reaction.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = if (reduce) 900 else 1800, easing = LinearEasing)
        )
    }

    val p = progress.value
    if (p >= 1f) return
    val swayPx = with(density) { if (reduce) 0f else sin(p * 6f) * 18.dp.toPx() }
    val xPx = containerWidthPx * laneFraction + swayPx - with(density) { 18.dp.toPx() }
    val yPx = containerHeightPx * (0.78f - p * 0.62f)
    val alpha = (1f - (p - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier.offset {
            IntOffset(x = xPx.roundToInt(), y = yPx.roundToInt())
        }.alpha(alpha)
    ) {
        Text(text = reaction.emoji, fontSize = 36.sp)
    }
}
