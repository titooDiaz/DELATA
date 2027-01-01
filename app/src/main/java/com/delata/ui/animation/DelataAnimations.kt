package com.delata.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalInspectionMode
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.LocalDelataMotion
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun rememberFloatOffset(
    amplitude: Float = 8f,
    durationMs: Int = 1800
): State<Float> {
    val motion = LocalDelataMotion.current
    if (motion.reduceAnimations || LocalInspectionMode.current) {
        return remember { mutableFloatStateOf(0f) }
    }
    val transition = rememberInfiniteTransition(label = "float")
    return transition.animateFloat(
        initialValue = -amplitude,
        targetValue = amplitude,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatVal"
    )
}

@Composable
fun rememberTrembleOffset(
    enabled: Boolean,
    amplitude: Float = 5f
): State<Float> {
    val motion = LocalDelataMotion.current
    if (!enabled || motion.reduceAnimations || LocalInspectionMode.current) {
        return remember { mutableFloatStateOf(0f) }
    }
    val transition = rememberInfiniteTransition(label = "tremble")
    return transition.animateFloat(
        initialValue = -amplitude,
        targetValue = amplitude,
        animationSpec = infiniteRepeatable(
            animation = tween(75, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trembleVal"
    )
}

@Composable
fun rememberPopInScale(
    key: Any = Unit,
    initialScale: Float = 0.84f
): State<Float> {
    val motion = LocalDelataMotion.current
    if (motion.reduceAnimations || LocalInspectionMode.current) {
        return remember { mutableFloatStateOf(1f) }
    }
    val scale = remember(key) { Animatable(initialScale) }
    LaunchedEffect(key) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }
    return scale.asState()
}

private data class ConfettiParticle(
    val xFrac: Float,
    val speed: Float,
    val drift: Float,
    val size: Float,
    val rotation: Float,
    val color: Color
)

@Composable
fun DelataConfettiBurst(
    triggerKey: Any,
    modifier: Modifier = Modifier
) {
    val motion = LocalDelataMotion.current
    if (motion.disableParticles || motion.reduceAnimations) return

    val colors = remember {
        listOf(
            DelataColors.PrimaryRed,
            DelataColors.Yellow,
            DelataColors.Purple,
            DelataColors.Blue,
            DelataColors.Green,
            DelataColors.Orange,
            DelataColors.Pink
        )
    }
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey.hashCode())
        List(38) {
            ConfettiParticle(
                xFrac = rng.nextFloat(),
                speed = 0.7f + rng.nextFloat() * 0.9f,
                drift = (rng.nextFloat() - 0.5f) * 80f,
                size = 8f + rng.nextFloat() * 10f,
                rotation = rng.nextFloat() * 360f,
                color = colors[rng.nextInt(colors.size)]
            )
        }
    }
    val progress = remember(triggerKey) { Animatable(0f) }
    var finished by remember(triggerKey) { mutableStateOf(false) }
    LaunchedEffect(triggerKey) {
        finished = false
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2100, easing = FastOutSlowInEasing)
        )
        finished = true
    }
    if (finished) return

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val p = progress.value
                if (p >= 1f) return@drawBehind
                val alpha = (1f - (p - 0.6f).coerceAtLeast(0f) / 0.4f).coerceIn(0f, 1f)
                for (i in particles.indices) {
                    val pt = particles[i]
                    val x = size.width * pt.xFrac + sin(p * 6f + pt.rotation) * 24f + pt.drift * p
                    val y = -30f + size.height * (p * pt.speed * 1.1f)
                    val rot = pt.rotation + p * 360f * if (pt.drift >= 0f) 1f else -1f
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        drawRect(
                            color = pt.color,
                            topLeft = Offset(x - pt.size / 2f, y - pt.size * 0.35f),
                            size = Size(pt.size, pt.size * 0.7f),
                            alpha = alpha
                        )
                    }
                }
            }
    )
}
