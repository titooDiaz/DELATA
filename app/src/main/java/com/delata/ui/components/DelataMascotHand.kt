package com.delata.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.delata.ui.animation.rememberFloatOffset
import com.delata.ui.animation.rememberTrembleOffset
import com.delata.ui.theme.DelataColors

enum class MascotMood {
    IDLE,
    TENSE,
    POINTING,
    CELEBRATE,
    PEEK
}

/**
 * Vector recreation of the flat high-contrast DELATA logo:
 * rounded white hand with index finger pointing up, diagonal red shadow on a red square badge.
 */
@Composable
fun DelataMascotBadge(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    mood: MascotMood = MascotMood.IDLE,
    showBadgeBackground: Boolean = true,
    contentDescriptionText: String = "Logotipo DELATA"
) {
    val bobY = if (mood == MascotMood.IDLE || mood == MascotMood.CELEBRATE) {
        rememberFloatOffset(amplitude = if (mood == MascotMood.CELEBRATE) 9f else 4f, durationMs = if (mood == MascotMood.CELEBRATE) 900 else 1900)
    } else 0f
    val trembleX = rememberTrembleOffset(enabled = mood == MascotMood.TENSE, amplitude = 5f)
    val tilt = when (mood) {
        MascotMood.POINTING -> -8f
        MascotMood.PEEK -> 10f
        MascotMood.CELEBRATE -> -4f
        else -> 0f
    }

    val shape = RoundedCornerShape(size * 0.27f)
    Box(
        modifier = modifier
            .size(size)
            .offset(x = trembleX.dp, y = bobY.dp)
            .rotate(tilt)
            .semantics { contentDescription = contentDescriptionText },
        contentAlignment = Alignment.Center
    ) {
        if (showBadgeBackground) {
            // Solid offset bottom lip matching physical card aesthetic
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = (size * 0.06f))
                    .clip(shape)
                    .background(DelataColors.DeepRed)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(DelataColors.PrimaryRed)
            )
        }
        DelataHandGlyph(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showBadgeBackground) size * 0.08f else 0.dp),
            showDiagonalShadow = showBadgeBackground
        )
    }
}

@Composable
fun DelataHandGlyph(
    modifier: Modifier = Modifier,
    handColor: Color = DelataColors.PaperWhite,
    shadowColor: Color = DelataColors.DarkRed,
    creaseColor: Color = DelataColors.PrimaryRed,
    showDiagonalShadow: Boolean = true
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 108f
        val sy = size.height / 108f

        fun buildHandPath(dx: Float = 0f, dy: Float = 0f): Path = Path().apply {
            moveTo((48f + dx) * sx, (18f + dy) * sy)
            cubicTo((52.2f + dx) * sx, (18f + dy) * sy, (55f + dx) * sx, (21.2f + dy) * sy, (55f + dx) * sx, (25.2f + dy) * sy)
            lineTo((55f + dx) * sx, (45f + dy) * sy)
            lineTo((57.5f + dx) * sx, (45f + dy) * sy)
            cubicTo((61f + dx) * sx, (45f + dy) * sy, (63.4f + dx) * sx, (47.2f + dy) * sy, (63.7f + dx) * sx, (50.1f + dy) * sy)
            cubicTo((64.3f + dx) * sx, (49.9f + dy) * sy, (65f + dx) * sx, (49.8f + dy) * sy, (65.7f + dx) * sx, (49.8f + dy) * sy)
            cubicTo((69.2f + dx) * sx, (49.8f + dy) * sy, (71.6f + dx) * sx, (52.1f + dy) * sy, (71.9f + dx) * sx, (55.2f + dy) * sy)
            cubicTo((72.5f + dx) * sx, (55f + dy) * sy, (73.1f + dx) * sx, (54.9f + dy) * sy, (73.8f + dx) * sx, (54.9f + dy) * sy)
            cubicTo((77.2f + dx) * sx, (54.9f + dy) * sy, (79.8f + dx) * sx, (57.5f + dy) * sy, (79.8f + dx) * sx, (61f + dy) * sy)
            lineTo((79.8f + dx) * sx, (69.5f + dy) * sy)
            cubicTo((79.8f + dx) * sx, (81.8f + dy) * sy, (70.5f + dx) * sx, (89f + dy) * sy, (57f + dx) * sx, (89f + dy) * sy)
            lineTo((49f + dx) * sx, (89f + dy) * sy)
            cubicTo((38f + dx) * sx, (89f + dy) * sy, (30.5f + dx) * sx, (82f + dy) * sy, (30.5f + dx) * sx, (71f + dy) * sy)
            lineTo((30.5f + dx) * sx, (60f + dy) * sy)
            cubicTo((30.5f + dx) * sx, (55.8f + dy) * sy, (33.8f + dx) * sx, (52.6f + dy) * sy, (38f + dx) * sx, (52.6f + dy) * sy)
            cubicTo((38.8f + dx) * sx, (52.6f + dy) * sy, (39.6f + dx) * sx, (52.8f + dy) * sy, (40.3f + dx) * sx, (53f + dy) * sy)
            lineTo((40.3f + dx) * sx, (25.2f + dy) * sy)
            cubicTo((40.3f + dx) * sx, (21.2f + dy) * sy, (43.8f + dx) * sx, (18f + dy) * sy, (48f + dx) * sx, (18f + dy) * sy)
            close()
        }

        if (showDiagonalShadow) {
            // Diagonal shadow ribbon extending bottom-right
            val ribbon = Path().apply {
                moveTo(54f * sx, 22f * sy)
                lineTo(106f * sx, 74f * sy)
                lineTo(106f * sx, 106f * sy)
                lineTo(54f * sx, 106f * sy)
                lineTo(35f * sx, 85f * sy)
                close()
            }
            drawPath(path = ribbon, color = shadowColor.copy(alpha = 0.65f))
            drawPath(path = buildHandPath(dx = 4.2f, dy = 4.6f), color = shadowColor.copy(alpha = 0.9f))
        }

        drawPath(path = buildHandPath(), color = handColor)

        val stroke = Stroke(width = 3.0f * sx, cap = StrokeCap.Round)
        withTransform({}) {
            drawLine(creaseColor, Offset(40.8f * sx, 54f * sy), Offset(40.8f * sx, 66f * sy), strokeWidth = stroke.width, cap = StrokeCap.Round)
            drawLine(creaseColor, Offset(55.2f * sx, 46.8f * sy), Offset(55.2f * sx, 59.5f * sy), strokeWidth = stroke.width, cap = StrokeCap.Round)
            drawLine(creaseColor, Offset(63.8f * sx, 51f * sy), Offset(63.8f * sx, 61.5f * sy), strokeWidth = stroke.width, cap = StrokeCap.Round)
            drawLine(creaseColor, Offset(72f * sx, 56f * sy), Offset(72f * sx, 64f * sy), strokeWidth = stroke.width, cap = StrokeCap.Round)
        }
    }
}
