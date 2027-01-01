package com.delata.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom 3D Back Arrow Icon (cached Path & Stroke)
 */
@Composable
fun Delata3DBackArrowIcon(
    modifier: Modifier = Modifier,
    arrowColor: Color = DelataColors.InkBlack,
    shadowColor: Color = DelataColors.BorderGray
) {
    Spacer(
        modifier = modifier
            .size(22.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = 3.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val shadowOffsetY = 1.8.dp.toPx()

                val mainPath = Path().apply {
                    moveTo(w * 0.58f, h * 0.22f)
                    lineTo(w * 0.24f, h * 0.50f)
                    lineTo(w * 0.58f, h * 0.78f)
                    moveTo(w * 0.24f, h * 0.50f)
                    lineTo(w * 0.82f, h * 0.50f)
                }
                val shadowPath = Path().apply {
                    addPath(mainPath, Offset(0f, shadowOffsetY))
                }
                onDrawBehind {
                    drawPath(path = shadowPath, color = shadowColor, style = stroke)
                    drawPath(path = mainPath, color = arrowColor, style = stroke)
                }
            }
    )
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

    val effectiveOffsetState = animateDpAsState(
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
                .graphicsLayer { translationY = effectiveOffsetState.value.toPx() }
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
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier.size(badgeSize),
        contentAlignment = Alignment.Center
    ) {
        // Bottom lip
        Box(
            modifier = Modifier
                .size(badgeSize)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(lipColor)
        )
        // Top Face
        Box(
            modifier = Modifier
                .size(badgeSize)
                .offset(y = (-2.5).dp)
                .clip(shape)
                .background(containerColor)
                .border(1.5.dp, borderColor, shape),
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
        Spacer(
            modifier = Modifier
                .size(24.dp)
                .drawWithCache {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val center = Offset(cx, cy)
                    val shadowCenter = Offset(cx, cy + 1.5.dp.toPx())
                    val outerR = size.width * 0.42f
                    val innerR = size.width * 0.22f
                    val innerBorderR = innerR + 1.5.dp.toPx()
                    val holeR = size.width * 0.12f
                    val toothOuterR = 3.2.dp.toPx()
                    val toothInnerR = 2.2.dp.toPx()
                    val teeth = Array(8) { i ->
                        val angle = Math.toRadians((i * 45).toDouble())
                        Offset(
                            x = cx + (outerR * cos(angle)).toFloat(),
                            y = cy + (outerR * sin(angle)).toFloat()
                        )
                    }
                    onDrawBehind {
                        drawCircle(
                            color = DelataColors.InkBlack,
                            radius = outerR,
                            center = shadowCenter,
                            alpha = 0.25f
                        )
                        for (i in teeth.indices) {
                            val t = teeth[i]
                            drawCircle(color = DelataColors.InkBlack, radius = toothOuterR, center = t)
                            drawCircle(color = DelataColors.CardWhite, radius = toothInnerR, center = t)
                        }
                        drawCircle(color = DelataColors.InkBlack, radius = innerBorderR, center = center)
                        drawCircle(color = DelataColors.CardWhite, radius = innerR, center = center)
                        drawCircle(color = DelataColors.InkBlack, radius = holeR, center = center)
                    }
                }
        )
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
        Spacer(
            modifier = Modifier
                .size(24.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val spkPath = Path().apply {
                        moveTo(w * 0.15f, h * 0.35f)
                        lineTo(w * 0.35f, h * 0.35f)
                        lineTo(w * 0.60f, h * 0.18f)
                        lineTo(w * 0.60f, h * 0.82f)
                        lineTo(w * 0.35f, h * 0.65f)
                        lineTo(w * 0.15f, h * 0.65f)
                        close()
                    }
                    val shadowSpk = Path().apply {
                        addPath(spkPath, Offset(0f, 1.5.dp.toPx()))
                    }
                    val wave1 = Path().apply {
                        moveTo(w * 0.72f, h * 0.33f)
                        quadraticTo(w * 0.85f, h * 0.50f, w * 0.72f, h * 0.67f)
                    }
                    val spkStroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val waveYellowStroke = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
                    val waveBlackStroke = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round)
                    onDrawBehind {
                        drawPath(shadowSpk, DelataColors.DarkRed)
                        drawPath(spkPath, Color.White)
                        drawPath(spkPath, DelataColors.InkBlack, style = spkStroke)
                        drawPath(wave1, DelataColors.Yellow, style = waveYellowStroke)
                        drawPath(wave1, DelataColors.InkBlack, style = waveBlackStroke)
                    }
                }
        )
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
        Spacer(
            modifier = Modifier
                .size(20.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val notePath = Path().apply {
                        moveTo(w * 0.55f, h * 0.20f)
                        lineTo(w * 0.85f, h * 0.15f)
                        lineTo(w * 0.85f, h * 0.65f)
                        lineTo(w * 0.55f, h * 0.70f)
                        close()
                    }
                    val headR = 3.5.dp.toPx()
                    val headStroke = Stroke(1.2.dp.toPx())
                    val stemW = 2.dp.toPx()
                    val c1 = Offset(w * 0.40f, h * 0.72f)
                    val c2 = Offset(w * 0.75f, h * 0.65f)
                    val s1Start = Offset(w * 0.50f, h * 0.25f)
                    val s1End = Offset(w * 0.50f, h * 0.72f)
                    val s2Start = Offset(w * 0.85f, h * 0.20f)
                    val s2End = Offset(w * 0.85f, h * 0.65f)
                    onDrawBehind {
                        drawPath(notePath, DelataColors.Yellow)
                        drawCircle(Color.White, radius = headR, center = c1)
                        drawCircle(DelataColors.InkBlack, radius = headR, center = c1, style = headStroke)
                        drawCircle(Color.White, radius = headR, center = c2)
                        drawCircle(DelataColors.InkBlack, radius = headR, center = c2, style = headStroke)
                        drawLine(DelataColors.InkBlack, s1Start, s1End, strokeWidth = stemW, cap = StrokeCap.Round)
                        drawLine(DelataColors.InkBlack, s2Start, s2End, strokeWidth = stemW, cap = StrokeCap.Round)
                    }
                }
        )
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
        Spacer(
            modifier = Modifier
                .size(20.dp)
                .drawWithCache {
                    val cx = size.width / 2f
                    val cy = size.height / 2f + 1.dp.toPx()
                    val r = size.width * 0.38f
                    val outerR = r + 1.2.dp.toPx()
                    val center = Offset(cx, cy)
                    val redEnd = Offset(cx, cy - r * 0.65f)
                    val blackEnd = Offset(cx + r * 0.5f, cy)
                    val handW = 2.dp.toPx()
                    val topBtnPos = Offset(cx - 2.dp.toPx(), cy - r - 3.5.dp.toPx())
                    val topBtnSize = Size(4.dp.toPx(), 3.5.dp.toPx())
                    onDrawBehind {
                        drawCircle(DelataColors.InkBlack, radius = outerR, center = center)
                        drawCircle(Color.White, radius = r, center = center)
                        drawLine(DelataColors.PrimaryRed, center, redEnd, strokeWidth = handW, cap = StrokeCap.Round)
                        drawLine(DelataColors.InkBlack, center, blackEnd, strokeWidth = handW, cap = StrokeCap.Round)
                        drawRect(DelataColors.InkBlack, topLeft = topBtnPos, size = topBtnSize)
                    }
                }
        )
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
        Spacer(
            modifier = Modifier
                .size(20.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val outerTopLeft = Offset(w * 0.32f, h * 0.15f)
                    val outerSize = Size(w * 0.36f, h * 0.70f)
                    val outerCorner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    val innerTopLeft = Offset(w * 0.36f, h * 0.20f)
                    val innerSize = Size(w * 0.28f, h * 0.60f)
                    val innerCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    val leftWave = Path().apply {
                        moveTo(w * 0.18f, h * 0.30f)
                        lineTo(w * 0.10f, h * 0.50f)
                        lineTo(w * 0.18f, h * 0.70f)
                    }
                    val rightWave = Path().apply {
                        moveTo(w * 0.82f, h * 0.30f)
                        lineTo(w * 0.90f, h * 0.50f)
                        lineTo(w * 0.82f, h * 0.70f)
                    }
                    val waveStroke = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    onDrawBehind {
                        drawRoundRect(color = DelataColors.InkBlack, topLeft = outerTopLeft, size = outerSize, cornerRadius = outerCorner)
                        drawRoundRect(color = Color.White, topLeft = innerTopLeft, size = innerSize, cornerRadius = innerCorner)
                        drawPath(leftWave, DelataColors.Yellow, style = waveStroke)
                        drawPath(rightWave, DelataColors.Yellow, style = waveStroke)
                    }
                }
        )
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
        Spacer(
            modifier = Modifier
                .size(24.dp)
                .drawWithCache {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val headCenter = Offset(cx, cy - 6.dp.toPx())
                    val headR = 3.5.dp.toPx()
                    val headStroke = Stroke(1.2.dp.toPx())
                    val arms = Path().apply {
                        moveTo(cx - 8.dp.toPx(), cy - 1.dp.toPx())
                        lineTo(cx + 8.dp.toPx(), cy - 1.dp.toPx())
                    }
                    val body = Path().apply {
                        moveTo(cx, cy - 1.dp.toPx())
                        lineTo(cx - 4.dp.toPx(), cy + 8.dp.toPx())
                        moveTo(cx, cy - 1.dp.toPx())
                        lineTo(cx + 4.dp.toPx(), cy + 8.dp.toPx())
                    }
                    val armWhiteStroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                    val bodyWhiteStroke = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
                    val outlineStroke = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round)
                    onDrawBehind {
                        drawCircle(DelataColors.Yellow, radius = headR, center = headCenter)
                        drawCircle(DelataColors.InkBlack, radius = headR, center = headCenter, style = headStroke)
                        drawPath(arms, Color.White, style = armWhiteStroke)
                        drawPath(arms, DelataColors.InkBlack, style = outlineStroke)
                        drawPath(body, Color.White, style = bodyWhiteStroke)
                        drawPath(body, DelataColors.InkBlack, style = outlineStroke)
                    }
                }
        )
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
        Spacer(
            modifier = Modifier
                .size(20.dp)
                .drawWithCache {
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
                    val stroke = Stroke(1.5.dp.toPx(), join = StrokeJoin.Miter)
                    onDrawBehind {
                        drawPath(spark, DelataColors.Yellow)
                        drawPath(spark, DelataColors.InkBlack, style = stroke)
                    }
                }
        )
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
        Spacer(
            modifier = Modifier
                .size(20.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val starC = Offset(w * 0.4f, h * 0.4f)
                    val starR = 4.dp.toPx()
                    val starStroke = Stroke(1.2.dp.toPx())
                    val dot1 = Offset(w * 0.75f, h * 0.25f)
                    val dot2 = Offset(w * 0.25f, h * 0.75f)
                    val dot3 = Offset(w * 0.80f, h * 0.70f)
                    val dotR = 2.5.dp.toPx()
                    val dotR3 = 2.2.dp.toPx()
                    onDrawBehind {
                        drawCircle(Color.White, radius = starR, center = starC)
                        drawCircle(DelataColors.InkBlack, radius = starR, center = starC, style = starStroke)
                        drawCircle(DelataColors.PrimaryRed, radius = dotR, center = dot1)
                        drawCircle(DelataColors.Blue, radius = dotR, center = dot2)
                        drawCircle(DelataColors.Purple, radius = dotR3, center = dot3)
                    }
                }
        )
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
        Spacer(
            modifier = Modifier
                .size(24.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val shield = Path().apply {
                        moveTo(w * 0.50f, h * 0.12f)
                        lineTo(w * 0.85f, h * 0.25f)
                        lineTo(w * 0.85f, h * 0.58f)
                        quadraticTo(w * 0.85f, h * 0.88f, w * 0.50f, h * 0.95f)
                        quadraticTo(w * 0.15f, h * 0.88f, w * 0.15f, h * 0.58f)
                        lineTo(w * 0.15f, h * 0.25f)
                        close()
                    }
                    val whiteStroke = Stroke(2.dp.toPx())
                    val blackStroke = Stroke(1.5.dp.toPx())
                    val keyCenter = Offset(w * 0.50f, h * 0.45f)
                    val keyEnd = Offset(w * 0.50f, h * 0.65f)
                    val keyR = 2.5.dp.toPx()
                    val keyW = 2.dp.toPx()
                    onDrawBehind {
                        drawPath(shield, DelataColors.Yellow)
                        drawPath(shield, Color.White, style = whiteStroke)
                        drawPath(shield, DelataColors.InkBlack, style = blackStroke)
                        drawCircle(DelataColors.InkBlack, radius = keyR, center = keyCenter)
                        drawLine(DelataColors.InkBlack, keyCenter, keyEnd, strokeWidth = keyW)
                    }
                }
        )
    }
}

/** 3D Flame Icon */
@Composable
fun Delata3DFireIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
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
                val innerFlame = Path().apply {
                    moveTo(w * 0.50f, h * 0.45f)
                    cubicTo(w * 0.65f, h * 0.58f, w * 0.75f, h * 0.70f, w * 0.75f, h * 0.80f)
                    cubicTo(w * 0.75f, h * 0.90f, w * 0.62f, h * 0.92f, w * 0.50f, h * 0.92f)
                    cubicTo(w * 0.38f, h * 0.92f, w * 0.25f, h * 0.90f, w * 0.25f, h * 0.80f)
                    cubicTo(w * 0.25f, h * 0.68f, w * 0.38f, h * 0.58f, w * 0.50f, h * 0.45f)
                    close()
                }
                val stroke = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(shadowFlame, DelataColors.DarkRed)
                    drawPath(outerFlame, DelataColors.PrimaryRed)
                    drawPath(outerFlame, DelataColors.InkBlack, style = stroke)
                    drawPath(innerFlame, DelataColors.Yellow)
                }
            }
    )
}

/** 3D Ticket Icon */
@Composable
fun Delata3DTicketIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val ticketPath = Path().apply {
                    moveTo(w * 0.15f, h * 0.25f)
                    lineTo(w * 0.85f, h * 0.25f)
                    lineTo(w * 0.85f, h * 0.42f)
                    arcTo(rect = Rect(w * 0.75f, h * 0.42f, w * 0.85f, h * 0.58f), startAngleDegrees = 270f, sweepAngleDegrees = -180f, forceMoveTo = false)
                    lineTo(w * 0.85f, h * 0.75f)
                    lineTo(w * 0.15f, h * 0.75f)
                    lineTo(w * 0.15f, h * 0.58f)
                    arcTo(rect = Rect(w * 0.15f, h * 0.42f, w * 0.25f, h * 0.58f), startAngleDegrees = 90f, sweepAngleDegrees = -180f, forceMoveTo = false)
                    close()
                }
                val shadowPath = Path().apply { addPath(ticketPath, Offset(0f, 1.4.dp.toPx())) }
                val stroke = Stroke(1.4.dp.toPx())
                val lineStart = Offset(w * 0.50f, h * 0.32f)
                val lineEnd = Offset(w * 0.50f, h * 0.68f)
                val lineW = 1.4.dp.toPx()
                onDrawBehind {
                    drawPath(shadowPath, DelataColors.BlueDark)
                    drawPath(ticketPath, DelataColors.Blue)
                    drawPath(ticketPath, DelataColors.InkBlack, style = stroke)
                    drawLine(
                        color = Color.White,
                        start = lineStart,
                        end = lineEnd,
                        strokeWidth = lineW,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

/** 3D Playing Cards Icon */
@Composable
fun Delata3DCardsIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                val backShadowTopLeft = Offset(w * 0.10f, h * 0.25f)
                val backTopLeft = Offset(w * 0.10f, h * 0.20f)
                val backSize = Size(w * 0.45f, h * 0.65f)
                val backStroke = Stroke(1.2.dp.toPx())
                val frontShadowTopLeft = Offset(w * 0.40f, h * 0.18f)
                val frontTopLeft = Offset(w * 0.40f, h * 0.12f)
                val frontSize = Size(w * 0.50f, h * 0.70f)
                val frontStroke = Stroke(1.3.dp.toPx())
                val diamond = Path().apply {
                    moveTo(w * 0.65f, h * 0.35f)
                    lineTo(w * 0.75f, h * 0.47f)
                    lineTo(w * 0.65f, h * 0.59f)
                    lineTo(w * 0.55f, h * 0.47f)
                    close()
                }
                onDrawBehind {
                    drawRoundRect(color = DelataColors.DarkRed, topLeft = backShadowTopLeft, size = backSize, cornerRadius = corner)
                    drawRoundRect(color = DelataColors.PrimaryRed, topLeft = backTopLeft, size = backSize, cornerRadius = corner)
                    drawRoundRect(color = DelataColors.InkBlack, topLeft = backTopLeft, size = backSize, cornerRadius = corner, style = backStroke)
                    drawRoundRect(color = DelataColors.BorderGray, topLeft = frontShadowTopLeft, size = frontSize, cornerRadius = corner)
                    drawRoundRect(color = Color.White, topLeft = frontTopLeft, size = frontSize, cornerRadius = corner)
                    drawRoundRect(color = DelataColors.InkBlack, topLeft = frontTopLeft, size = frontSize, cornerRadius = corner, style = frontStroke)
                    drawPath(diamond, DelataColors.PrimaryRed)
                }
            }
    )
}

/** 3D Tactile Gear Icon */
@Composable
fun Delata3DGearIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val center = Offset(cx, cy)
                val centerShadow = Offset(cx, cy + 1.2.dp.toPx())
                val outerR = this.size.width * 0.40f
                val innerR = this.size.width * 0.22f
                val holeR = innerR * 0.45f
                val toothR = 2.8.dp.toPx()
                val toothShadowOffset = 1.dp.toPx()
                val toothStroke = Stroke(1.dp.toPx())
                val bodyStroke = Stroke(1.3.dp.toPx())
                val teeth = Array(6) { i ->
                    val angle = Math.toRadians((i * 60).toDouble())
                    Offset(
                        x = cx + (outerR * cos(angle)).toFloat(),
                        y = cy + (outerR * sin(angle)).toFloat()
                    )
                }
                val teethShadows = Array(6) { i ->
                    Offset(teeth[i].x, teeth[i].y + toothShadowOffset)
                }
                onDrawBehind {
                    for (i in teeth.indices) {
                        drawCircle(color = DelataColors.YellowDark, radius = toothR, center = teethShadows[i])
                        drawCircle(color = DelataColors.Yellow, radius = toothR, center = teeth[i])
                        drawCircle(color = DelataColors.InkBlack, radius = toothR, center = teeth[i], style = toothStroke)
                    }
                    drawCircle(color = DelataColors.YellowDark, radius = innerR, center = centerShadow)
                    drawCircle(color = DelataColors.Yellow, radius = innerR, center = center)
                    drawCircle(color = DelataColors.InkBlack, radius = innerR, center = center, style = bodyStroke)
                    drawCircle(color = DelataColors.InkBlack, radius = holeR, center = center)
                }
            }
    )
}

/** 3D Clipboard / Copy Icon */
@Composable
fun Delata3DCopyIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val boardShadowPos = Offset(w * 0.20f, h * 0.25f)
                val boardPos = Offset(w * 0.20f, h * 0.20f)
                val boardSize = Size(w * 0.60f, h * 0.70f)
                val boardCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                val boardStroke = Stroke(1.3.dp.toPx())
                val sheetPos = Offset(w * 0.30f, h * 0.32f)
                val sheetSize = Size(w * 0.40f, h * 0.50f)
                val sheetCorner = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                val line1Start = Offset(w * 0.36f, h * 0.45f)
                val line1End = Offset(w * 0.64f, h * 0.45f)
                val line2Start = Offset(w * 0.36f, h * 0.60f)
                val line2End = Offset(w * 0.58f, h * 0.60f)
                val lineW = 1.2.dp.toPx()
                val clipPos = Offset(w * 0.35f, h * 0.12f)
                val clipSize = Size(w * 0.30f, h * 0.12f)
                onDrawBehind {
                    drawRoundRect(DelataColors.YellowDark, topLeft = boardShadowPos, size = boardSize, cornerRadius = boardCorner)
                    drawRoundRect(DelataColors.Yellow, topLeft = boardPos, size = boardSize, cornerRadius = boardCorner)
                    drawRoundRect(DelataColors.InkBlack, topLeft = boardPos, size = boardSize, cornerRadius = boardCorner, style = boardStroke)
                    drawRoundRect(Color.White, topLeft = sheetPos, size = sheetSize, cornerRadius = sheetCorner)
                    drawLine(DelataColors.InkBlack, line1Start, line1End, strokeWidth = lineW, cap = StrokeCap.Round)
                    drawLine(DelataColors.InkBlack, line2Start, line2End, strokeWidth = lineW, cap = StrokeCap.Round)
                    drawRoundRect(DelataColors.PrimaryRed, topLeft = clipPos, size = clipSize, cornerRadius = boardCorner)
                }
            }
    )
}

/** 3D Share Icon */
@Composable
fun Delata3DShareIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val boxPath = Path().apply {
                    moveTo(w * 0.20f, h * 0.45f)
                    lineTo(w * 0.20f, h * 0.85f)
                    lineTo(w * 0.80f, h * 0.85f)
                    lineTo(w * 0.80f, h * 0.45f)
                }
                val shadowBox = Path().apply { addPath(boxPath, Offset(0f, 1.2.dp.toPx())) }
                val arrow = Path().apply {
                    moveTo(w * 0.50f, h * 0.15f)
                    lineTo(w * 0.32f, h * 0.38f)
                    moveTo(w * 0.50f, h * 0.15f)
                    lineTo(w * 0.68f, h * 0.38f)
                    moveTo(w * 0.50f, h * 0.15f)
                    lineTo(w * 0.50f, h * 0.62f)
                }
                val boxStroke = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val boxOutline = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val arrowStroke = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val arrowOutline = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(shadowBox, DelataColors.BlueDark, style = boxStroke)
                    drawPath(boxPath, DelataColors.Blue, style = boxStroke)
                    drawPath(boxPath, DelataColors.InkBlack, style = boxOutline)
                    drawPath(arrow, DelataColors.Yellow, style = arrowStroke)
                    drawPath(arrow, DelataColors.InkBlack, style = arrowOutline)
                }
            }
    )
}

/** 3D Crown Icon */
@Composable
fun Delata3DCrownIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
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
                val stroke = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val gemLeft = Offset(w * 0.15f, h * 0.35f)
                val gemMid = Offset(w * 0.50f, h * 0.25f)
                val gemRight = Offset(w * 0.85f, h * 0.35f)
                val gemSideR = 2.dp.toPx()
                val gemMidR = 2.2.dp.toPx()
                onDrawBehind {
                    drawPath(shadowCrown, DelataColors.YellowDark)
                    drawPath(crown, DelataColors.Yellow)
                    drawPath(crown, DelataColors.InkBlack, style = stroke)
                    drawCircle(DelataColors.PrimaryRed, radius = gemSideR, center = gemLeft)
                    drawCircle(DelataColors.PrimaryRed, radius = gemMidR, center = gemMid)
                    drawCircle(DelataColors.PrimaryRed, radius = gemSideR, center = gemRight)
                }
            }
    )
}

/** 3D Ban / Kick Icon */
@Composable
fun Delata3DBanIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.width * 0.40f
                val center = Offset(cx, cy)
                val shadowCenter = Offset(cx, cy + 1.2.dp.toPx())
                val circleStroke = Stroke(1.4.dp.toPx())
                val slash = Path().apply {
                    moveTo(cx - r * 0.65f, cy + r * 0.65f)
                    lineTo(cx + r * 0.65f, cy - r * 0.65f)
                }
                val slashWhite = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
                val slashBlack = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round)
                onDrawBehind {
                    drawCircle(DelataColors.DarkRed, radius = r, center = shadowCenter)
                    drawCircle(DelataColors.PrimaryRed, radius = r, center = center)
                    drawCircle(DelataColors.InkBlack, radius = r, center = center, style = circleStroke)
                    drawPath(slash, Color.White, style = slashWhite)
                    drawPath(slash, DelataColors.InkBlack, style = slashBlack)
                }
            }
    )
}

/** 3D Trophy / Award Icon */
@Composable
fun Delata3DTrophyIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val cup = Path().apply {
                    moveTo(w * 0.25f, h * 0.15f)
                    lineTo(w * 0.75f, h * 0.15f)
                    lineTo(w * 0.70f, h * 0.55f)
                    cubicTo(w * 0.65f, h * 0.70f, w * 0.35f, h * 0.70f, w * 0.30f, h * 0.55f)
                    close()
                }
                val shadowCup = Path().apply { addPath(cup, Offset(0f, 1.2.dp.toPx())) }
                val cupStroke = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val baseStroke = Stroke(1.2.dp.toPx())
                val stemPos = Offset(w * 0.45f, h * 0.65f)
                val stemSize = Size(w * 0.10f, h * 0.15f)
                val basePos = Offset(w * 0.30f, h * 0.80f)
                val baseSize = Size(w * 0.40f, h * 0.10f)
                onDrawBehind {
                    drawPath(shadowCup, DelataColors.YellowDark)
                    drawPath(cup, DelataColors.Yellow)
                    drawPath(cup, DelataColors.InkBlack, style = cupStroke)
                    drawRect(DelataColors.InkBlack, topLeft = stemPos, size = stemSize)
                    drawRect(DelataColors.YellowDark, topLeft = basePos, size = baseSize)
                    drawRect(DelataColors.InkBlack, topLeft = basePos, size = baseSize, style = baseStroke)
                }
            }
    )
}

/** 3D Lightbulb Idea Icon */
@Composable
fun Delata3DIdeaIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val cx = this.size.width / 2f
                val cy = this.size.height * 0.40f
                val r = this.size.width * 0.32f
                val center = Offset(cx, cy)
                val shadowCenter = Offset(cx, cy + 1.2.dp.toPx())
                val bulbStroke = Stroke(1.3.dp.toPx())
                val baseStroke = Stroke(1.dp.toPx())
                val basePos = Offset(cx - 3.5.dp.toPx(), cy + r - 1.dp.toPx())
                val baseSize = Size(7.dp.toPx(), 5.dp.toPx())
                onDrawBehind {
                    drawCircle(DelataColors.YellowDark, radius = r, center = shadowCenter)
                    drawCircle(DelataColors.Yellow, radius = r, center = center)
                    drawCircle(DelataColors.InkBlack, radius = r, center = center, style = bulbStroke)
                    drawRect(DelataColors.BorderGray, topLeft = basePos, size = baseSize)
                    drawRect(DelataColors.InkBlack, topLeft = basePos, size = baseSize, style = baseStroke)
                }
            }
    )
}

/** 3D Dice Icon */
@Composable
fun Delata3DDiceIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val shadowPos = Offset(w * 0.15f, h * 0.18f)
                val facePos = Offset(w * 0.15f, h * 0.15f)
                val dieSize = Size(w * 0.70f, h * 0.70f)
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val stroke = Stroke(1.3.dp.toPx())
                val pipR = 2.2.dp.toPx()
                val pip1 = Offset(w * 0.35f, h * 0.35f)
                val pip2 = Offset(w * 0.65f, h * 0.65f)
                val pip3 = Offset(w * 0.50f, h * 0.50f)
                onDrawBehind {
                    drawRoundRect(DelataColors.BorderGray, topLeft = shadowPos, size = dieSize, cornerRadius = corner)
                    drawRoundRect(Color.White, topLeft = facePos, size = dieSize, cornerRadius = corner)
                    drawRoundRect(DelataColors.InkBlack, topLeft = facePos, size = dieSize, cornerRadius = corner, style = stroke)
                    drawCircle(DelataColors.PrimaryRed, radius = pipR, center = pip1)
                    drawCircle(DelataColors.PrimaryRed, radius = pipR, center = pip2)
                    drawCircle(DelataColors.PrimaryRed, radius = pipR, center = pip3)
                }
            }
    )
}

/** 3D Paper Airplane Send Icon */
@Composable
fun Delata3DSendIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val plane = Path().apply {
                    moveTo(w * 0.15f, h * 0.50f)
                    lineTo(w * 0.85f, h * 0.15f)
                    lineTo(w * 0.55f, h * 0.85f)
                    lineTo(w * 0.42f, h * 0.58f)
                    close()
                }
                val shadowPlane = Path().apply { addPath(plane, Offset(0f, 1.3.dp.toPx())) }
                val stroke = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val creaseStart = Offset(w * 0.85f, h * 0.15f)
                val creaseEnd = Offset(w * 0.42f, h * 0.58f)
                val creaseW = 1.2.dp.toPx()
                onDrawBehind {
                    drawPath(shadowPlane, DelataColors.DarkRed)
                    drawPath(plane, DelataColors.PrimaryRed)
                    drawPath(plane, DelataColors.InkBlack, style = stroke)
                    drawLine(Color.White, creaseStart, creaseEnd, strokeWidth = creaseW)
                }
            }
    )
}

/** 3D Checkmark Icon */
@Composable
fun Delata3DCheckIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val check = Path().apply {
                    moveTo(w * 0.20f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.75f)
                    lineTo(w * 0.82f, h * 0.25f)
                }
                val shadowCheck = Path().apply { addPath(check, Offset(0f, 1.4.dp.toPx())) }
                val outerStroke = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val innerStroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(shadowCheck, DelataColors.GreenDark, style = outerStroke)
                    drawPath(check, DelataColors.Green, style = outerStroke)
                    drawPath(check, Color.White, style = innerStroke)
                }
            }
    )
}

/** 3D Refresh Icon */
@Composable
fun Delata3DRefreshIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.width * 0.35f
                val arc = Path().apply {
                    addArc(Rect(cx - r, cy - r, cx + r, cy + r), 30f, 290f)
                }
                val tip = Path().apply {
                    moveTo(cx + r * 0.7f, cy - r * 0.4f)
                    lineTo(cx + r * 1.1f, cy - r * 0.1f)
                    lineTo(cx + r * 0.5f, cy + r * 0.2f)
                    close()
                }
                val darkStroke = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round)
                val blueStroke = Stroke(2.0.dp.toPx(), cap = StrokeCap.Round)
                val tipStroke = Stroke(1.dp.toPx())
                onDrawBehind {
                    drawPath(arc, DelataColors.BlueDark, style = darkStroke)
                    drawPath(arc, DelataColors.Blue, style = blueStroke)
                    drawPath(tip, DelataColors.Blue)
                    drawPath(tip, DelataColors.InkBlack, style = tipStroke)
                }
            }
    )
}

/** 3D Detective Spy Icon */
@Composable
fun Delata3DSpyIcon(modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val brim = Path().apply {
                    moveTo(w * 0.10f, h * 0.48f)
                    quadraticTo(w * 0.50f, h * 0.40f, w * 0.90f, h * 0.48f)
                    quadraticTo(w * 0.50f, h * 0.58f, w * 0.10f, h * 0.48f)
                    close()
                }
                val crown = Path().apply {
                    moveTo(w * 0.25f, h * 0.45f)
                    cubicTo(w * 0.25f, h * 0.15f, w * 0.75f, h * 0.15f, w * 0.75f, h * 0.45f)
                    close()
                }
                val bandPos = Offset(w * 0.26f, h * 0.38f)
                val bandSize = Size(w * 0.48f, h * 0.08f)
                val lensCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                val lensSize = Size(w * 0.26f, h * 0.22f)
                val lensLeftPos = Offset(w * 0.20f, h * 0.60f)
                val lensRightPos = Offset(w * 0.54f, h * 0.60f)
                val bridgeStart = Offset(w * 0.44f, h * 0.64f)
                val bridgeEnd = Offset(w * 0.56f, h * 0.64f)
                val bridgeW = 2.dp.toPx()
                onDrawBehind {
                    drawPath(brim, DelataColors.InkBlack)
                    drawPath(crown, DelataColors.InkBlack)
                    drawRect(DelataColors.PrimaryRed, topLeft = bandPos, size = bandSize)
                    drawRoundRect(DelataColors.InkBlack, topLeft = lensLeftPos, size = lensSize, cornerRadius = lensCorner)
                    drawRoundRect(DelataColors.InkBlack, topLeft = lensRightPos, size = lensSize, cornerRadius = lensCorner)
                    drawLine(DelataColors.InkBlack, bridgeStart, bridgeEnd, strokeWidth = bridgeW)
                }
            }
    )
}

/** 3D Zipper / Silence Icon */
@Composable
fun Delata3DZipIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.width * 0.40f
                val center = Offset(cx, cy)
                val shadowCenter = Offset(cx, cy + 1.2.dp.toPx())
                val circleStroke = Stroke(1.3.dp.toPx())
                val zipStart = Offset(cx - r * 0.5f, cy)
                val zipEnd = Offset(cx + r * 0.5f, cy)
                val yellowW = 2.2.dp.toPx()
                val blackW = 1.2.dp.toPx()
                val tickHalf = 2.dp.toPx()
                val t1Start = Offset(cx - r * 0.25f, cy - tickHalf)
                val t1End = Offset(cx - r * 0.25f, cy + tickHalf)
                val t2Start = Offset(cx, cy - tickHalf)
                val t2End = Offset(cx, cy + tickHalf)
                val t3Start = Offset(cx + r * 0.25f, cy - tickHalf)
                val t3End = Offset(cx + r * 0.25f, cy + tickHalf)
                onDrawBehind {
                    drawCircle(DelataColors.PurpleDark, radius = r, center = shadowCenter)
                    drawCircle(DelataColors.Purple, radius = r, center = center)
                    drawCircle(DelataColors.InkBlack, radius = r, center = center, style = circleStroke)
                    drawLine(DelataColors.Yellow, zipStart, zipEnd, strokeWidth = yellowW, cap = StrokeCap.Round)
                    drawLine(DelataColors.InkBlack, zipStart, zipEnd, strokeWidth = blackW, cap = StrokeCap.Round)
                    drawLine(DelataColors.InkBlack, t1Start, t1End, strokeWidth = blackW)
                    drawLine(DelataColors.InkBlack, t2Start, t2End, strokeWidth = blackW)
                    drawLine(DelataColors.InkBlack, t3Start, t3End, strokeWidth = blackW)
                }
            }
    )
}

/** 3D Prediction Crystal Ball Icon */
@Composable
fun Delata3DPredictionIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val cx = this.size.width / 2f
                val cy = this.size.height * 0.42f
                val r = this.size.width * 0.35f
                val basePos = Offset(cx - r * 0.6f, cy + r * 0.7f)
                val baseSize = Size(r * 1.2f, r * 0.4f)
                val baseStroke = Stroke(1.dp.toPx())
                val center = Offset(cx, cy)
                val shadowCenter = Offset(cx, cy + 1.2.dp.toPx())
                val ballStroke = Stroke(1.3.dp.toPx())
                val shineCenter = Offset(cx - r * 0.35f, cy - r * 0.35f)
                val shineR = 2.dp.toPx()
                onDrawBehind {
                    drawRect(DelataColors.YellowDark, topLeft = basePos, size = baseSize)
                    drawRect(DelataColors.InkBlack, topLeft = basePos, size = baseSize, style = baseStroke)
                    drawCircle(DelataColors.PurpleDark, radius = r, center = shadowCenter)
                    drawCircle(DelataColors.Purple, radius = r, center = center)
                    drawCircle(DelataColors.InkBlack, radius = r, center = center, style = ballStroke)
                    drawCircle(Color.White, radius = shineR, center = shineCenter, alpha = 0.8f)
                }
            }
    )
}

/** 3D Test Lab Flask Icon */
@Composable
fun Delata3DTestIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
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
                val liquid = Path().apply {
                    moveTo(w * 0.28f, h * 0.62f)
                    lineTo(w * 0.72f, h * 0.62f)
                    lineTo(w * 0.82f, h * 0.82f)
                    lineTo(w * 0.18f, h * 0.82f)
                    close()
                }
                val stroke = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(shadowFlask, DelataColors.PurpleDark)
                    drawPath(flask, DelataColors.Purple)
                    drawPath(flask, DelataColors.InkBlack, style = stroke)
                    drawPath(liquid, DelataColors.Green)
                }
            }
    )
}

/** Dispatcher to convert emoji strings into custom 3D minimal icons */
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
