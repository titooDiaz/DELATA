package com.delata.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes

/**
 * Custom 3D Back Arrow Canvas Icon
 */
@Composable
fun Delata3DBackArrowIcon(
    modifier: Modifier = Modifier,
    arrowColor: Color = DelataColors.InkBlack,
    shadowColor: Color = DelataColors.BorderGray
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val strokeWidth = 3.6.dp.toPx()
        val shadowOffsetY = 1.8.dp.toPx()

        // 3D Shadow Path
        val shadowPath = Path().apply {
            moveTo(w * 0.58f, h * 0.22f + shadowOffsetY)
            lineTo(w * 0.24f, h * 0.50f + shadowOffsetY)
            lineTo(w * 0.58f, h * 0.78f + shadowOffsetY)
            moveTo(w * 0.24f, h * 0.50f + shadowOffsetY)
            lineTo(w * 0.82f, h * 0.50f + shadowOffsetY)
        }
        drawPath(
            path = shadowPath,
            color = shadowColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Main Arrow Path
        val mainPath = Path().apply {
            moveTo(w * 0.58f, h * 0.22f)
            lineTo(w * 0.24f, h * 0.50f)
            lineTo(w * 0.58f, h * 0.78f)
            moveTo(w * 0.24f, h * 0.50f)
            lineTo(w * 0.82f, h * 0.50f)
        }
        drawPath(
            path = mainPath,
            color = arrowColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Standardized 3D Tactile Back Button for all screens.
 */
@Composable
fun DelataBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    depth: Dp = 3.dp,
    style: DelataButtonStyle = DelataButtonStyle.SECONDARY,
    onTapFeedback: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val (topColor, lipColor, arrowColor, borderColor) = when (style) {
        DelataButtonStyle.PRIMARY -> Quad(DelataColors.PrimaryRed, DelataColors.DarkRed, Color.White, DelataColors.DeepRed.copy(alpha = 0.25f))
        DelataButtonStyle.SECONDARY -> Quad(DelataColors.CardWhite, DelataColors.BorderGray, DelataColors.InkBlack, DelataColors.BorderGray)
        else -> Quad(DelataColors.CardWhite, DelataColors.BorderGray, DelataColors.InkBlack, DelataColors.BorderGray)
    }

    val effectiveOffset by animateDpAsState(
        targetValue = if (pressed) depth else 0.dp,
        animationSpec = spring(stiffness = 900f, dampingRatio = 0.7f),
        label = "backBtnPressOffset"
    )

    Box(
        modifier = modifier
            .height(height + depth)
            .width(56.dp)
            .semantics {
                role = Role.Button
                contentDescription = "Volver"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                onTapFeedback?.invoke()
                onClick()
            }
    ) {
        // Bottom 3D lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .clip(DelataShapes.Medium)
                .background(lipColor)
        )
        // Top face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = effectiveOffset)
                .clip(DelataShapes.Medium)
                .background(topColor)
                .border(BorderStroke(1.5.dp, borderColor), DelataShapes.Medium),
            contentAlignment = Alignment.Center
        ) {
            Delata3DBackArrowIcon(
                arrowColor = arrowColor,
                shadowColor = lipColor.copy(alpha = 0.5f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Tactile 3D Badge wrapper for Settings Icons
 */
@Composable
fun Delata3DBadge(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 40.dp,
    containerColor: Color = DelataColors.PrimaryRed,
    lipColor: Color = DelataColors.DarkRed,
    borderColor: Color = DelataColors.InkBlack.copy(alpha = 0.2f),
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.size(badgeSize),
        contentAlignment = Alignment.Center
    ) {
        // Bottom lip
        Box(
            modifier = Modifier
                .size(badgeSize)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(12.dp))
                .background(lipColor)
        )
        // Top Face
        Box(
            modifier = Modifier
                .size(badgeSize)
                .offset(y = (-2.5).dp)
                .clip(RoundedCornerShape(12.dp))
                .background(containerColor)
                .border(1.5.dp, borderColor, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/**
 * 3D Gear Settings Icon
 */
@Composable
fun Delata3DSettingsHeaderIcon(modifier: Modifier = Modifier) {
    Delata3DBadge(
        badgeSize = 42.dp,
        containerColor = DelataColors.Yellow,
        lipColor = DelataColors.YellowDark,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.width * 0.42f
            val innerR = size.width * 0.22f
            val holeR = size.width * 0.12f

            // Shadow gear center
            drawCircle(
                color = DelataColors.InkBlack.copy(alpha = 0.25f),
                radius = outerR,
                center = Offset(cx, cy + 1.5.dp.toPx())
            )

            // Gear Teeth (8 teeth)
            for (i in 0 until 8) {
                val angle = Math.toRadians((i * 45).toDouble())
                val tx = cx + (outerR * Math.cos(angle)).toFloat()
                val ty = cy + (outerR * Math.sin(angle)).toFloat()
                drawCircle(
                    color = DelataColors.InkBlack,
                    radius = 3.2.dp.toPx(),
                    center = Offset(tx, ty)
                )
                drawCircle(
                    color = DelataColors.CardWhite,
                    radius = 2.2.dp.toPx(),
                    center = Offset(tx, ty)
                )
            }

            // Central Gear Body
            drawCircle(
                color = DelataColors.InkBlack,
                radius = innerR + 1.5.dp.toPx(),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = DelataColors.CardWhite,
                radius = innerR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = DelataColors.InkBlack,
                radius = holeR,
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * 3D Speaker / Sound Icon for Header
 */
@Composable
fun Delata3DSoundIcon(modifier: Modifier = Modifier) {
    Delata3DBadge(
        badgeSize = 42.dp,
        containerColor = DelataColors.PrimaryRed,
        lipColor = DelataColors.DarkRed,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height

            // Speaker body path
            val spkPath = Path().apply {
                moveTo(w * 0.15f, h * 0.35f)
                lineTo(w * 0.35f, h * 0.35f)
                lineTo(w * 0.60f, h * 0.18f)
                lineTo(w * 0.60f, h * 0.82f)
                lineTo(w * 0.35f, h * 0.65f)
                lineTo(w * 0.15f, h * 0.65f)
                close()
            }
            // Shadow
            val shadowSpk = Path().apply {
                addPath(spkPath, Offset(0f, 1.5.dp.toPx()))
            }
            drawPath(shadowSpk, DelataColors.DarkRed)
            drawPath(spkPath, Color.White)
            drawPath(spkPath, DelataColors.InkBlack, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            // Waves
            val wave1 = Path().apply {
                moveTo(w * 0.72f, h * 0.33f)
                quadraticTo(w * 0.85f, h * 0.50f, w * 0.72f, h * 0.67f)
            }
            drawPath(wave1, DelataColors.Yellow, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(wave1, DelataColors.InkBlack, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/**
 * 3D Audio Effects Icon
 */
@Composable
fun Delata3DEffectsIcon(modifier: Modifier = Modifier) {
    Delata3DBadge(
        badgeSize = 36.dp,
        containerColor = DelataColors.Blue,
        lipColor = DelataColors.BlueDark,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height

            val notePath = Path().apply {
                moveTo(w * 0.55f, h * 0.20f)
                lineTo(w * 0.85f, h * 0.15f)
                lineTo(w * 0.85f, h * 0.65f)
                lineTo(w * 0.55f, h * 0.70f)
                close()
            }
            drawPath(notePath, DelataColors.Yellow)

            drawCircle(Color.White, radius = 3.5.dp.toPx(), center = Offset(w * 0.40f, h * 0.72f))
            drawCircle(DelataColors.InkBlack, radius = 3.5.dp.toPx(), center = Offset(w * 0.40f, h * 0.72f), style = Stroke(1.2.dp.toPx()))

            drawCircle(Color.White, radius = 3.5.dp.toPx(), center = Offset(w * 0.75f, h * 0.65f))
            drawCircle(DelataColors.InkBlack, radius = 3.5.dp.toPx(), center = Offset(w * 0.75f, h * 0.65f), style = Stroke(1.2.dp.toPx()))

            drawLine(DelataColors.InkBlack, Offset(w * 0.50f, h * 0.25f), Offset(w * 0.50f, h * 0.72f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(DelataColors.InkBlack, Offset(w * 0.85f, h * 0.20f), Offset(w * 0.85f, h * 0.65f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/**
 * 3D Tension Sound Icon (Clock / Flame)
 */
@Composable
fun Delata3DTensionIcon(modifier: Modifier = Modifier) {
    Delata3DBadge(
        badgeSize = 36.dp,
        containerColor = DelataColors.Orange,
        lipColor = DelataColors.YellowDark,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f + 1.dp.toPx()
            val r = size.width * 0.38f

            // Clock face
            drawCircle(DelataColors.InkBlack, radius = r + 1.2.dp.toPx(), center = Offset(cx, cy))
            drawCircle(Color.White, radius = r, center = Offset(cx, cy))

            // Clock hands
            drawLine(DelataColors.PrimaryRed, Offset(cx, cy), Offset(cx, cy - r * 0.65f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(DelataColors.InkBlack, Offset(cx, cy), Offset(cx + r * 0.5f, cy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)

            // Top button
            drawRect(DelataColors.InkBlack, topLeft = Offset(cx - 2.dp.toPx(), cy - r - 3.5.dp.toPx()), size = Size(4.dp.toPx(), 3.5.dp.toPx()))
        }
    }
}

/**
 * 3D Haptics Icon (Vibrating Device)
 */
@Composable
fun Delata3DHapticsIcon(modifier: Modifier = Modifier) {
    Delata3DBadge(
        badgeSize = 36.dp,
        containerColor = DelataColors.Purple,
        lipColor = DelataColors.PurpleDark,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height

            // Center Phone
            drawRoundRect(
                color = DelataColors.InkBlack,
                topLeft = Offset(w * 0.32f, h * 0.15f),
                size = Size(w * 0.36f, h * 0.70f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.36f, h * 0.20f),
                size = Size(w * 0.28f, h * 0.60f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )

            // Vibration waves
            val leftWave = Path().apply {
                moveTo(w * 0.18f, h * 0.30f)
                lineTo(w * 0.10f, h * 0.50f)
                lineTo(w * 0.18f, h * 0.70f)
            }
            drawPath(leftWave, DelataColors.Yellow, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val rightWave = Path().apply {
                moveTo(w * 0.82f, h * 0.30f)
                lineTo(w * 0.90f, h * 0.50f)
                lineTo(w * 0.82f, h * 0.70f)
            }
            drawPath(rightWave, DelataColors.Yellow, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/**
 * 3D Accessibility Icon
 */
@Composable
fun Delata3DAccessibilityIcon(modifier: Modifier = Modifier) {
    Delata3DBadge(
        badgeSize = 42.dp,
        containerColor = DelataColors.Purple,
        lipColor = DelataColors.PurpleDark,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f

            // 3D Person / Sparkle Figure
            drawCircle(DelataColors.Yellow, radius = 3.5.dp.toPx(), center = Offset(cx, cy - 6.dp.toPx()))
            drawCircle(DelataColors.InkBlack, radius = 3.5.dp.toPx(), center = Offset(cx, cy - 6.dp.toPx()), style = Stroke(1.2.dp.toPx()))

            // Arms outstretched
            val arms = Path().apply {
                moveTo(cx - 8.dp.toPx(), cy - 1.dp.toPx())
                lineTo(cx + 8.dp.toPx(), cy - 1.dp.toPx())
            }
            drawPath(arms, Color.White, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            drawPath(arms, DelataColors.InkBlack, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))

            // Body line
            val body = Path().apply {
                moveTo(cx, cy - 1.dp.toPx())
                lineTo(cx - 4.dp.toPx(), cy + 8.dp.toPx())
                moveTo(cx, cy - 1.dp.toPx())
                lineTo(cx + 4.dp.toPx(), cy + 8.dp.toPx())
            }
            drawPath(body, Color.White, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            drawPath(body, DelataColors.InkBlack, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/**
 * 3D Motion Reduction Icon
 */
@Composable
fun Delata3DMotionIcon(modifier: Modifier = Modifier) {
    Delata3DBadge(
        badgeSize = 36.dp,
        containerColor = DelataColors.Green,
        lipColor = DelataColors.GreenDark,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height

            val spark = Path().apply {
                moveTo(w * 0.50f, h * 0.10f)
                lineTo(w * 0.30f, h * 0.55f)
                lineTo(w * 0.55f, h * 0.55f)
                lineTo(w * 0.45f, h * 0.90f)
                lineTo(w * 0.75f, h * 0.40f)
                lineTo(w * 0.50f, h * 0.40f)
                close()
            }
            drawPath(spark, DelataColors.Yellow)
            drawPath(spark, DelataColors.InkBlack, style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Miter))
        }
    }
}

/**
 * 3D Particles Icon (Confetti Sparkles)
 */
@Composable
fun Delata3DParticlesIcon(modifier: Modifier = Modifier) {
    Delata3DBadge(
        badgeSize = 36.dp,
        containerColor = DelataColors.Yellow,
        lipColor = DelataColors.YellowDark,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height

            // Main star
            drawCircle(Color.White, radius = 4.dp.toPx(), center = Offset(w * 0.4f, h * 0.4f))
            drawCircle(DelataColors.InkBlack, radius = 4.dp.toPx(), center = Offset(w * 0.4f, h * 0.4f), style = Stroke(1.2.dp.toPx()))

            // Little floating confetti dots
            drawCircle(DelataColors.PrimaryRed, radius = 2.5.dp.toPx(), center = Offset(w * 0.75f, h * 0.25f))
            drawCircle(DelataColors.Blue, radius = 2.5.dp.toPx(), center = Offset(w * 0.25f, h * 0.75f))
            drawCircle(DelataColors.Purple, radius = 2.2.dp.toPx(), center = Offset(w * 0.80f, h * 0.70f))
        }
    }
}

/**
 * 3D Privacy & Security Icon
 */
@Composable
fun Delata3DPrivacyIcon(modifier: Modifier = Modifier) {
    Delata3DBadge(
        badgeSize = 42.dp,
        containerColor = DelataColors.Blue,
        lipColor = DelataColors.BlueDark,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height

            // Shield path
            val shield = Path().apply {
                moveTo(w * 0.50f, h * 0.12f)
                lineTo(w * 0.85f, h * 0.25f)
                lineTo(w * 0.85f, h * 0.58f)
                quadraticTo(w * 0.85f, h * 0.88f, w * 0.50f, h * 0.95f)
                quadraticTo(w * 0.15f, h * 0.88f, w * 0.15f, h * 0.58f)
                lineTo(w * 0.15f, h * 0.25f)
                close()
            }
            drawPath(shield, DelataColors.Yellow)
            drawPath(shield, Color.White, style = Stroke(2.dp.toPx()))
            drawPath(shield, DelataColors.InkBlack, style = Stroke(1.5.dp.toPx()))

            // Keyhole / Checkmark inside
            drawCircle(DelataColors.InkBlack, radius = 2.5.dp.toPx(), center = Offset(w * 0.50f, h * 0.45f))
            drawLine(DelataColors.InkBlack, Offset(w * 0.50f, h * 0.45f), Offset(w * 0.50f, h * 0.65f), strokeWidth = 2.dp.toPx())
        }
    }
}

/** 3D Flame Icon */
@Composable
fun Delata3DFireIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height
        val shadowOffsetY = 1.2.dp.toPx()

        val outerFlame = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            cubicTo(w * 0.70f, h * 0.30f, w * 0.90f, h * 0.50f, w * 0.90f, h * 0.70f)
            cubicTo(w * 0.90f, h * 0.90f, w * 0.70f, h * 0.95f, w * 0.50f, h * 0.95f)
            cubicTo(w * 0.30f, h * 0.95f, w * 0.10f, h * 0.90f, w * 0.10f, h * 0.70f)
            cubicTo(w * 0.10f, h * 0.48f, w * 0.32f, h * 0.32f, w * 0.50f, h * 0.10f)
            close()
        }
        val shadowFlame = Path().apply { addPath(outerFlame, Offset(0f, shadowOffsetY)) }
        drawPath(shadowFlame, DelataColors.DarkRed)
        drawPath(outerFlame, DelataColors.PrimaryRed)
        drawPath(outerFlame, DelataColors.InkBlack, style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        val innerFlame = Path().apply {
            moveTo(w * 0.50f, h * 0.45f)
            cubicTo(w * 0.65f, h * 0.58f, w * 0.75f, h * 0.70f, w * 0.75f, h * 0.80f)
            cubicTo(w * 0.75f, h * 0.90f, w * 0.62f, h * 0.92f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.38f, h * 0.92f, w * 0.25f, h * 0.90f, w * 0.25f, h * 0.80f)
            cubicTo(w * 0.25f, h * 0.68f, w * 0.38f, h * 0.58f, w * 0.50f, h * 0.45f)
            close()
        }
        drawPath(innerFlame, DelataColors.Yellow)
    }
}

/** 3D Ticket Icon */
@Composable
fun Delata3DTicketIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        val ticketPath = Path().apply {
            moveTo(w * 0.15f, h * 0.25f)
            lineTo(w * 0.85f, h * 0.25f)
            lineTo(w * 0.85f, h * 0.42f)
            arcTo(rect = androidx.compose.ui.geometry.Rect(w * 0.75f, h * 0.42f, w * 0.85f, h * 0.58f), startAngleDegrees = 270f, sweepAngleDegrees = -180f, forceMoveTo = false)
            lineTo(w * 0.85f, h * 0.75f)
            lineTo(w * 0.15f, h * 0.75f)
            lineTo(w * 0.15f, h * 0.58f)
            arcTo(rect = androidx.compose.ui.geometry.Rect(w * 0.15f, h * 0.42f, w * 0.25f, h * 0.58f), startAngleDegrees = 90f, sweepAngleDegrees = -180f, forceMoveTo = false)
            close()
        }
        val shadowPath = Path().apply { addPath(ticketPath, Offset(0f, 1.4.dp.toPx())) }
        drawPath(shadowPath, DelataColors.BlueDark)
        drawPath(ticketPath, DelataColors.Blue)
        drawPath(ticketPath, DelataColors.InkBlack, style = Stroke(1.4.dp.toPx()))

        drawLine(
            color = Color.White,
            start = Offset(w * 0.50f, h * 0.32f),
            end = Offset(w * 0.50f, h * 0.68f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/** 3D Playing Cards Icon */
@Composable
fun Delata3DCardsIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        drawRoundRect(
            color = DelataColors.DarkRed,
            topLeft = Offset(w * 0.10f, h * 0.25f),
            size = Size(w * 0.45f, h * 0.65f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = DelataColors.PrimaryRed,
            topLeft = Offset(w * 0.10f, h * 0.20f),
            size = Size(w * 0.45f, h * 0.65f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = DelataColors.InkBlack,
            topLeft = Offset(w * 0.10f, h * 0.20f),
            size = Size(w * 0.45f, h * 0.65f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(1.2.dp.toPx())
        )

        drawRoundRect(
            color = DelataColors.BorderGray,
            topLeft = Offset(w * 0.40f, h * 0.18f),
            size = Size(w * 0.50f, h * 0.70f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.40f, h * 0.12f),
            size = Size(w * 0.50f, h * 0.70f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = DelataColors.InkBlack,
            topLeft = Offset(w * 0.40f, h * 0.12f),
            size = Size(w * 0.50f, h * 0.70f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(1.3.dp.toPx())
        )

        val diamond = Path().apply {
            moveTo(w * 0.65f, h * 0.35f)
            lineTo(w * 0.75f, h * 0.47f)
            lineTo(w * 0.65f, h * 0.59f)
            lineTo(w * 0.55f, h * 0.47f)
            close()
        }
        drawPath(diamond, DelataColors.PrimaryRed)
    }
}

/** 3D Tactile Gear Icon */
@Composable
fun Delata3DGearIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = drawContext.size.width / 2f
        val cy = drawContext.size.height / 2f
        val outerR = drawContext.size.width * 0.40f
        val innerR = drawContext.size.width * 0.22f

        for (i in 0 until 6) {
            val angle = Math.toRadians((i * 60).toDouble())
            val tx = cx + (outerR * Math.cos(angle)).toFloat()
            val ty = cy + (outerR * Math.sin(angle)).toFloat()
            drawCircle(color = DelataColors.YellowDark, radius = 2.8.dp.toPx(), center = Offset(tx, ty + 1.dp.toPx()))
            drawCircle(color = DelataColors.Yellow, radius = 2.8.dp.toPx(), center = Offset(tx, ty))
            drawCircle(color = DelataColors.InkBlack, radius = 2.8.dp.toPx(), center = Offset(tx, ty), style = Stroke(1.dp.toPx()))
        }
        drawCircle(color = DelataColors.YellowDark, radius = innerR, center = Offset(cx, cy + 1.2.dp.toPx()))
        drawCircle(color = DelataColors.Yellow, radius = innerR, center = Offset(cx, cy))
        drawCircle(color = DelataColors.InkBlack, radius = innerR, center = Offset(cx, cy), style = Stroke(1.3.dp.toPx()))
        drawCircle(color = DelataColors.InkBlack, radius = innerR * 0.45f, center = Offset(cx, cy))
    }
}

/** 3D Clipboard / Copy Icon */
@Composable
fun Delata3DCopyIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        drawRoundRect(DelataColors.YellowDark, topLeft = Offset(w * 0.20f, h * 0.25f), size = Size(w * 0.60f, h * 0.70f), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()))
        drawRoundRect(DelataColors.Yellow, topLeft = Offset(w * 0.20f, h * 0.20f), size = Size(w * 0.60f, h * 0.70f), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()))
        drawRoundRect(DelataColors.InkBlack, topLeft = Offset(w * 0.20f, h * 0.20f), size = Size(w * 0.60f, h * 0.70f), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()), style = Stroke(1.3.dp.toPx()))

        drawRoundRect(Color.White, topLeft = Offset(w * 0.30f, h * 0.32f), size = Size(w * 0.40f, h * 0.50f), cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()))
        drawLine(DelataColors.InkBlack, Offset(w * 0.36f, h * 0.45f), Offset(w * 0.64f, h * 0.45f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(DelataColors.InkBlack, Offset(w * 0.36f, h * 0.60f), Offset(w * 0.58f, h * 0.60f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)

        drawRoundRect(DelataColors.PrimaryRed, topLeft = Offset(w * 0.35f, h * 0.12f), size = Size(w * 0.30f, h * 0.12f), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()))
    }
}

/** 3D Share Icon */
@Composable
fun Delata3DShareIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        val box = Path().apply {
            moveTo(w * 0.20f, h * 0.45f)
            lineTo(w * 0.20f, h * 0.85f)
            lineTo(w * 0.80f, h * 0.85f)
            lineTo(w * 0.80f, h * 0.45f)
        }
        val shadowBox = Path().apply { addPath(box, Offset(0f, 1.2.dp.toPx())) }
        drawPath(shadowBox, DelataColors.BlueDark, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(box, DelataColors.Blue, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(box, DelataColors.InkBlack, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        val arrow = Path().apply {
            moveTo(w * 0.50f, h * 0.15f)
            lineTo(w * 0.32f, h * 0.38f)
            moveTo(w * 0.50f, h * 0.15f)
            lineTo(w * 0.68f, h * 0.38f)
            moveTo(w * 0.50f, h * 0.15f)
            lineTo(w * 0.50f, h * 0.62f)
        }
        drawPath(arrow, DelataColors.Yellow, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(arrow, DelataColors.InkBlack, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** 3D Crown Icon */
@Composable
fun Delata3DCrownIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        val crown = Path().apply {
            moveTo(w * 0.15f, h * 0.80f)
            lineTo(w * 0.15f, h * 0.35f)
            lineTo(w * 0.35f, h * 0.55f)
            lineTo(w * 0.50f, h * 0.25f)
            lineTo(w * 0.65f, h * 0.55f)
            lineTo(w * 0.85f, h * 0.35f)
            lineTo(w * 0.85f, h * 0.80f)
            close()
        }
        val shadowCrown = Path().apply { addPath(crown, Offset(0f, 1.3.dp.toPx())) }
        drawPath(shadowCrown, DelataColors.YellowDark)
        drawPath(crown, DelataColors.Yellow)
        drawPath(crown, DelataColors.InkBlack, style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        drawCircle(DelataColors.PrimaryRed, radius = 2.dp.toPx(), center = Offset(w * 0.15f, h * 0.35f))
        drawCircle(DelataColors.PrimaryRed, radius = 2.2.dp.toPx(), center = Offset(w * 0.50f, h * 0.25f))
        drawCircle(DelataColors.PrimaryRed, radius = 2.dp.toPx(), center = Offset(w * 0.85f, h * 0.35f))
    }
}

/** 3D Ban / Kick Icon */
@Composable
fun Delata3DBanIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = drawContext.size.width / 2f
        val cy = drawContext.size.height / 2f
        val r = drawContext.size.width * 0.40f

        drawCircle(DelataColors.DarkRed, radius = r, center = Offset(cx, cy + 1.2.dp.toPx()))
        drawCircle(DelataColors.PrimaryRed, radius = r, center = Offset(cx, cy))
        drawCircle(DelataColors.InkBlack, radius = r, center = Offset(cx, cy), style = Stroke(1.4.dp.toPx()))

        val slash = Path().apply {
            moveTo(cx - r * 0.65f, cy + r * 0.65f)
            lineTo(cx + r * 0.65f, cy - r * 0.65f)
        }
        drawPath(slash, Color.White, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(slash, DelataColors.InkBlack, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** 3D Trophy / Award Icon */
@Composable
fun Delata3DTrophyIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        val cup = Path().apply {
            moveTo(w * 0.25f, h * 0.15f)
            lineTo(w * 0.75f, h * 0.15f)
            lineTo(w * 0.70f, h * 0.55f)
            cubicTo(w * 0.65f, h * 0.70f, w * 0.35f, h * 0.70f, w * 0.30f, h * 0.55f)
            close()
        }
        val shadowCup = Path().apply { addPath(cup, Offset(0f, 1.2.dp.toPx())) }
        drawPath(shadowCup, DelataColors.YellowDark)
        drawPath(cup, DelataColors.Yellow)
        drawPath(cup, DelataColors.InkBlack, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        drawRect(DelataColors.InkBlack, topLeft = Offset(w * 0.45f, h * 0.65f), size = Size(w * 0.10f, h * 0.15f))
        drawRect(DelataColors.YellowDark, topLeft = Offset(w * 0.30f, h * 0.80f), size = Size(w * 0.40f, h * 0.10f))
        drawRect(DelataColors.InkBlack, topLeft = Offset(w * 0.30f, h * 0.80f), size = Size(w * 0.40f, h * 0.10f), style = Stroke(1.2.dp.toPx()))
    }
}

/** 3D Lightbulb Idea Icon */
@Composable
fun Delata3DIdeaIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = drawContext.size.width / 2f
        val cy = drawContext.size.height * 0.40f
        val r = drawContext.size.width * 0.32f

        drawCircle(DelataColors.YellowDark, radius = r, center = Offset(cx, cy + 1.2.dp.toPx()))
        drawCircle(DelataColors.Yellow, radius = r, center = Offset(cx, cy))
        drawCircle(DelataColors.InkBlack, radius = r, center = Offset(cx, cy), style = Stroke(1.3.dp.toPx()))

        drawRect(DelataColors.BorderGray, topLeft = Offset(cx - 3.5.dp.toPx(), cy + r - 1.dp.toPx()), size = Size(7.dp.toPx(), 5.dp.toPx()))
        drawRect(DelataColors.InkBlack, topLeft = Offset(cx - 3.5.dp.toPx(), cy + r - 1.dp.toPx()), size = Size(7.dp.toPx(), 5.dp.toPx()), style = Stroke(1.dp.toPx()))
    }
}

/** 3D Dice Icon */
@Composable
fun Delata3DDiceIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        drawRoundRect(DelataColors.BorderGray, topLeft = Offset(w * 0.15f, h * 0.18f), size = Size(w * 0.70f, h * 0.70f), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(Color.White, topLeft = Offset(w * 0.15f, h * 0.15f), size = Size(w * 0.70f, h * 0.70f), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(DelataColors.InkBlack, topLeft = Offset(w * 0.15f, h * 0.15f), size = Size(w * 0.70f, h * 0.70f), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()), style = Stroke(1.3.dp.toPx()))

        drawCircle(DelataColors.PrimaryRed, radius = 2.2.dp.toPx(), center = Offset(w * 0.35f, h * 0.35f))
        drawCircle(DelataColors.PrimaryRed, radius = 2.2.dp.toPx(), center = Offset(w * 0.65f, h * 0.65f))
        drawCircle(DelataColors.PrimaryRed, radius = 2.2.dp.toPx(), center = Offset(w * 0.50f, h * 0.50f))
    }
}

/** 3D Paper Airplane Send Icon */
@Composable
fun Delata3DSendIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        val plane = Path().apply {
            moveTo(w * 0.15f, h * 0.50f)
            lineTo(w * 0.85f, h * 0.15f)
            lineTo(w * 0.55f, h * 0.85f)
            lineTo(w * 0.42f, h * 0.58f)
            close()
        }
        val shadowPlane = Path().apply { addPath(plane, Offset(0f, 1.3.dp.toPx())) }
        drawPath(shadowPlane, DelataColors.DarkRed)
        drawPath(plane, DelataColors.PrimaryRed)
        drawPath(plane, DelataColors.InkBlack, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        drawLine(Color.White, Offset(w * 0.85f, h * 0.15f), Offset(w * 0.42f, h * 0.58f), strokeWidth = 1.2.dp.toPx())
    }
}

/** 3D Checkmark Icon */
@Composable
fun Delata3DCheckIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        val check = Path().apply {
            moveTo(w * 0.20f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.75f)
            lineTo(w * 0.82f, h * 0.25f)
        }
        val shadowCheck = Path().apply { addPath(check, Offset(0f, 1.4.dp.toPx())) }
        drawPath(shadowCheck, DelataColors.GreenDark, style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(check, DelataColors.Green, style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(check, Color.White, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** 3D Refresh Icon */
@Composable
fun Delata3DRefreshIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = drawContext.size.width / 2f
        val cy = drawContext.size.height / 2f
        val r = drawContext.size.width * 0.35f

        val arc = Path().apply {
            addArc(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r), 30f, 290f)
        }
        drawPath(arc, DelataColors.BlueDark, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
        drawPath(arc, DelataColors.Blue, style = Stroke(2.0.dp.toPx(), cap = StrokeCap.Round))

        val tip = Path().apply {
            moveTo(cx + r * 0.7f, cy - r * 0.4f)
            lineTo(cx + r * 1.1f, cy - r * 0.1f)
            lineTo(cx + r * 0.5f, cy + r * 0.2f)
            close()
        }
        drawPath(tip, DelataColors.Blue)
        drawPath(tip, DelataColors.InkBlack, style = Stroke(1.dp.toPx()))
    }
}

/** 3D Detective Spy Icon */
@Composable
fun Delata3DSpyIcon(modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        val brim = Path().apply {
            moveTo(w * 0.10f, h * 0.48f)
            quadraticTo(w * 0.50f, h * 0.40f, w * 0.90f, h * 0.48f)
            quadraticTo(w * 0.50f, h * 0.58f, w * 0.10f, h * 0.48f)
            close()
        }
        drawPath(brim, DelataColors.InkBlack)

        val crown = Path().apply {
            moveTo(w * 0.25f, h * 0.45f)
            cubicTo(w * 0.25f, h * 0.15f, w * 0.75f, h * 0.15f, w * 0.75f, h * 0.45f)
            close()
        }
        drawPath(crown, DelataColors.InkBlack)

        drawRect(DelataColors.PrimaryRed, topLeft = Offset(w * 0.26f, h * 0.38f), size = Size(w * 0.48f, h * 0.08f))

        drawRoundRect(DelataColors.InkBlack, topLeft = Offset(w * 0.20f, h * 0.60f), size = Size(w * 0.26f, h * 0.22f), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()))
        drawRoundRect(DelataColors.InkBlack, topLeft = Offset(w * 0.54f, h * 0.60f), size = Size(w * 0.26f, h * 0.22f), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()))
        drawLine(DelataColors.InkBlack, Offset(w * 0.44f, h * 0.64f), Offset(w * 0.56f, h * 0.64f), strokeWidth = 2.dp.toPx())
    }
}

/** 3D Zipper / Silence Icon */
@Composable
fun Delata3DZipIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = drawContext.size.width / 2f
        val cy = drawContext.size.height / 2f
        val r = drawContext.size.width * 0.40f

        drawCircle(DelataColors.PurpleDark, radius = r, center = Offset(cx, cy + 1.2.dp.toPx()))
        drawCircle(DelataColors.Purple, radius = r, center = Offset(cx, cy))
        drawCircle(DelataColors.InkBlack, radius = r, center = Offset(cx, cy), style = Stroke(1.3.dp.toPx()))

        drawLine(DelataColors.Yellow, Offset(cx - r * 0.5f, cy), Offset(cx + r * 0.5f, cy), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(DelataColors.InkBlack, Offset(cx - r * 0.5f, cy), Offset(cx + r * 0.5f, cy), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(DelataColors.InkBlack, Offset(cx - r * 0.25f, cy - 2.dp.toPx()), Offset(cx - r * 0.25f, cy + 2.dp.toPx()), strokeWidth = 1.2.dp.toPx())
        drawLine(DelataColors.InkBlack, Offset(cx, cy - 2.dp.toPx()), Offset(cx, cy + 2.dp.toPx()), strokeWidth = 1.2.dp.toPx())
        drawLine(DelataColors.InkBlack, Offset(cx + r * 0.25f, cy - 2.dp.toPx()), Offset(cx + r * 0.25f, cy + 2.dp.toPx()), strokeWidth = 1.2.dp.toPx())
    }
}

/** 3D Prediction Crystal Ball Icon */
@Composable
fun Delata3DPredictionIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = drawContext.size.width / 2f
        val cy = drawContext.size.height * 0.42f
        val r = drawContext.size.width * 0.35f

        drawRect(DelataColors.YellowDark, topLeft = Offset(cx - r * 0.6f, cy + r * 0.7f), size = Size(r * 1.2f, r * 0.4f))
        drawRect(DelataColors.InkBlack, topLeft = Offset(cx - r * 0.6f, cy + r * 0.7f), size = Size(r * 1.2f, r * 0.4f), style = Stroke(1.dp.toPx()))

        drawCircle(DelataColors.PurpleDark, radius = r, center = Offset(cx, cy + 1.2.dp.toPx()))
        drawCircle(DelataColors.Purple, radius = r, center = Offset(cx, cy))
        drawCircle(DelataColors.InkBlack, radius = r, center = Offset(cx, cy), style = Stroke(1.3.dp.toPx()))

        drawCircle(Color.White.copy(alpha = 0.8f), radius = 2.dp.toPx(), center = Offset(cx - r * 0.35f, cy - r * 0.35f))
    }
}

/** 3D Test Lab Flask Icon */
@Composable
fun Delata3DTestIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = drawContext.size.width
        val h = drawContext.size.height

        val flask = Path().apply {
            moveTo(w * 0.40f, h * 0.15f)
            lineTo(w * 0.60f, h * 0.15f)
            lineTo(w * 0.60f, h * 0.40f)
            lineTo(w * 0.85f, h * 0.85f)
            lineTo(w * 0.15f, h * 0.85f)
            lineTo(w * 0.40f, h * 0.40f)
            close()
        }
        val shadowFlask = Path().apply { addPath(flask, Offset(0f, 1.2.dp.toPx())) }
        drawPath(shadowFlask, DelataColors.PurpleDark)
        drawPath(flask, DelataColors.Purple)
        drawPath(flask, DelataColors.InkBlack, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        val liquid = Path().apply {
            moveTo(w * 0.28f, h * 0.62f)
            lineTo(w * 0.72f, h * 0.62f)
            lineTo(w * 0.82f, h * 0.82f)
            lineTo(w * 0.18f, h * 0.82f)
            close()
        }
        drawPath(liquid, DelataColors.Green)
    }
}

/** Dispatcher to convert emoji strings into custom 3D minimal Canvas icons */
@Composable
fun Delata3DEmojiIcon(
    emoji: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    when (emoji) {
        "🔥" -> Delata3DFireIcon(modifier = modifier, size = size)
        "🎟️" -> Delata3DTicketIcon(modifier = modifier, size = size)
        "🃏" -> Delata3DCardsIcon(modifier = modifier, size = size)
        "🎛️", "⚙️" -> Delata3DGearIcon(modifier = modifier, size = size)
        "📋" -> Delata3DCopyIcon(modifier = modifier, size = size)
        "📤" -> Delata3DShareIcon(modifier = modifier, size = size)
        "👑" -> Delata3DCrownIcon(modifier = modifier, size = size)
        "🚫" -> Delata3DBanIcon(modifier = modifier, size = size)
        "🏆", "📊" -> Delata3DTrophyIcon(modifier = modifier, size = size)
        "💡" -> Delata3DIdeaIcon(modifier = modifier, size = size)
        "🎲" -> Delata3DDiceIcon(modifier = modifier, size = size)
        "📨", "🚀" -> Delata3DSendIcon(modifier = modifier, size = size)
        "✓" -> Delata3DCheckIcon(modifier = modifier, size = size)
        "↻" -> Delata3DRefreshIcon(modifier = modifier, size = size)
        "🕵️" -> Delata3DSpyIcon(modifier = modifier, size = size)
        "🤐" -> Delata3DZipIcon(modifier = modifier, size = size)
        "🔮" -> Delata3DPredictionIcon(modifier = modifier, size = size)
        "🧪" -> Delata3DTestIcon(modifier = modifier, size = size)
        "←" -> Delata3DBackArrowIcon(modifier = modifier.size(size))
        else -> Text(text = emoji, style = MaterialTheme.typography.bodyLarge)
    }
}

