package com.delata.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.delata.domain.model.AvatarCatalog
import com.delata.domain.model.Player
import com.delata.domain.model.PlayerAward
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing

enum class DelataButtonStyle {
    PRIMARY,
    SECONDARY,
    ACCENT_YELLOW,
    ACCENT_PURPLE,
    ACCENT_BLUE,
    ACCENT_GREEN,
    GHOST_DARK
}

@Composable
fun DelataButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DelataButtonStyle = DelataButtonStyle.PRIMARY,
    enabled: Boolean = true,
    leadingEmoji: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    contentDescription: String? = null,
    height: Dp = 56.dp,
    depth: Dp = 5.dp,
    shape: Shape = DelataShapes.Medium,
    maxLines: Int = 1,
    onTapFeedback: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val (topColor, lipColor, textColor, borderColor) = when (style) {
        DelataButtonStyle.PRIMARY -> Quad(DelataColors.PrimaryRed, DelataColors.DarkRed, Color.White, DelataColors.DeepRed.copy(alpha = 0.25f))
        DelataButtonStyle.SECONDARY -> Quad(DelataColors.CardWhite, DelataColors.BorderGray, DelataColors.InkBlack, DelataColors.BorderGray)
        DelataButtonStyle.ACCENT_YELLOW -> Quad(DelataColors.Yellow, DelataColors.YellowDark, DelataColors.InkBlack, DelataColors.YellowDark.copy(alpha = 0.35f))
        DelataButtonStyle.ACCENT_PURPLE -> Quad(DelataColors.Purple, DelataColors.PurpleDark, Color.White, DelataColors.PurpleDark.copy(alpha = 0.3f))
        DelataButtonStyle.ACCENT_BLUE -> Quad(DelataColors.Blue, DelataColors.BlueDark, Color.White, DelataColors.BlueDark.copy(alpha = 0.3f))
        DelataButtonStyle.ACCENT_GREEN -> Quad(DelataColors.Green, DelataColors.GreenDark, Color.White, DelataColors.GreenDark.copy(alpha = 0.3f))
        DelataButtonStyle.GHOST_DARK -> Quad(DelataColors.SuspenseSurface, Color(0xFF100C14), DelataColors.PaperWhite, DelataColors.SuspenseBorder)
    }

    val effectiveOffsetState = animateDpAsState(
        targetValue = if (pressed && enabled) depth else 0.dp,
        animationSpec = spring(stiffness = 900f, dampingRatio = 0.7f),
        label = "btnPressOffset"
    )
    val resolvedDescription = contentDescription ?: text

    Box(
        modifier = modifier
            .height(height + depth)
            .alpha(if (enabled) 1f else 0.45f)
            .semantics {
                role = Role.Button
                if (resolvedDescription.isNotEmpty()) {
                    this.contentDescription = resolvedDescription
                }
            }
            .clickable(
                enabled = enabled,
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
                .clip(shape)
                .background(lipColor)
        )
        // Top tactile face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .graphicsLayer { translationY = effectiveOffsetState.value.toPx() }
                .clip(shape)
                .background(topColor)
                .border(BorderStroke(1.5.dp, borderColor), shape)
                .padding(horizontal = if (text.isEmpty()) 0.dp else DelataSpacing.Sm),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    if (text.isNotEmpty()) Spacer(modifier = Modifier.width(8.dp))
                } else if (leadingEmoji != null) {
                    Delata3DEmojiIcon(emoji = leadingEmoji, size = 20.dp)
                    if (text.isNotEmpty()) Spacer(modifier = Modifier.width(8.dp))
                }
                if (text.isNotEmpty()) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        maxLines = maxLines,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

internal data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun DelataCard(
    modifier: Modifier = Modifier,
    containerColor: Color = DelataColors.CardWhite,
    shadowColor: Color = DelataColors.SoftGray,
    borderColor: Color = DelataColors.BorderGray,
    shadowOffset: Dp = 6.dp,
    shape: Shape = DelataShapes.Large,
    rotationDegrees: Float = 0f,
    contentPadding: PaddingValues = PaddingValues(DelataSpacing.Lg),
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier.rotate(rotationDegrees)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = shadowOffset)
                .clip(shape)
                .background(shadowColor)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor)
                .border(BorderStroke(2.dp, borderColor), shape)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun DelataChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    accentColor: Color = DelataColors.PrimaryRed,
    accentDark: Color = DelataColors.DarkRed
) {
    val bg by animateColorAsState(
        targetValue = if (selected) accentColor else DelataColors.CardWhite,
        animationSpec = tween(150),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else DelataColors.InkBlack,
        animationSpec = tween(150),
        label = "chipFg"
    )
    val border = if (selected) accentDark else DelataColors.BorderGray

    Surface(
        modifier = modifier
            .clip(DelataShapes.Pill)
            .clickable(onClick = onClick),
        color = bg,
        shape = DelataShapes.Pill,
        border = BorderStroke(if (selected) 2.dp else 1.5.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (emoji != null) {
                Text(text = emoji, fontSize = 14.sp)
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DelataAvatar(
    avatarId: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
    showBorder: Boolean = true,
    isHighlighted: Boolean = false
) {
    val option = AvatarCatalog.byId(avatarId)
    val fontSize: TextUnit = (size.value * 0.48f).sp
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(option.color.copy(alpha = 0.22f))
            .then(
                if (showBorder) {
                    Modifier.border(
                        width = if (isHighlighted) 3.dp else 2.dp,
                        color = if (isHighlighted) DelataColors.PrimaryRed else option.color,
                        shape = CircleShape
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = option.emoji,
            fontSize = fontSize,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun DelataProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = DelataColors.SoftGray,
    fillColor: Color = DelataColors.PrimaryRed,
    height: Dp = 14.dp
) {
    val animatedState = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "progressFill"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(DelataShapes.Pill)
            .background(trackColor)
            .drawBehind {
                val frac = animatedState.value
                if (frac > 0.01f) {
                    val fillW = size.width * frac
                    val radius = size.height / 2f
                    drawRoundRect(
                        color = fillColor,
                        size = Size(fillW, size.height),
                        cornerRadius = CornerRadius(radius, radius)
                    )
                    val padH = 6.dp.toPx()
                    val padV = 2.dp.toPx()
                    val stripeW = (fillW - padH * 2f).coerceAtLeast(0f)
                    if (stripeW > 0f) {
                        val stripeH = size.height * 0.28f
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(padH, padV),
                            size = Size(stripeW, stripeH),
                            cornerRadius = CornerRadius(stripeH / 2f, stripeH / 2f),
                            alpha = 0.35f
                        )
                    }
                }
            }
            .border(1.dp, DelataColors.BorderGray.copy(alpha = 0.6f), DelataShapes.Pill)
    )
}

@Composable
fun DelataTimer(
    remainingSeconds: Int,
    totalSeconds: Int,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = false
) {
    val urgent = remainingSeconds <= 5 && totalSeconds > 5
    val progress = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 0f
    val fill = when {
        urgent -> DelataColors.PrimaryRed
        progress < 0.45f -> DelataColors.Orange
        else -> DelataColors.Green
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (urgent) "⏱ ¡Últimos segundos!" else "⏱ Tiempo",
                style = MaterialTheme.typography.labelMedium,
                color = if (darkSurface) Color.White.copy(alpha = 0.85f) else if (urgent) DelataColors.PrimaryRed else DelataColors.InkMuted
            )
            Text(
                text = "${remainingSeconds.coerceAtLeast(0)}s",
                style = MaterialTheme.typography.titleMedium,
                color = if (urgent) DelataColors.PrimaryRed else if (darkSurface) Color.White else DelataColors.InkBlack
            )
        }
        Spacer(Modifier.height(6.dp))
        DelataProgressBar(
            progress = progress,
            fillColor = fill,
            trackColor = if (darkSurface) DelataColors.SuspenseBorder else DelataColors.SoftGray
        )
    }
}

@Composable
fun DelataPlayerCard(
    player: Player,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    badgeText: String? = null,
    subText: String? = null,
    showConnectionDot: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null
) {
    val borderColor = if (selected) DelataColors.PrimaryRed else if (player.isConnected) DelataColors.BorderGray else DelataColors.SoftGray
    val shadowColor = if (selected) DelataColors.DarkRed.copy(alpha = 0.35f) else DelataColors.SoftGray
    val bgColor = if (selected) DelataColors.SoftRed else DelataColors.CardWhite
    val avatarColor = player.avatar.color

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = if (selected) 2.dp else 4.dp)
                .clip(DelataShapes.Medium)
                .background(shadowColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = if (selected) 2.dp else 0.dp)
                .clip(DelataShapes.Medium)
                .background(bgColor)
                .border(BorderStroke(if (selected) 2.5.dp else 1.5.dp, borderColor), DelataShapes.Medium)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                DelataAvatar(avatarId = player.avatarId, size = 46.dp, isHighlighted = selected)
                if (showConnectionDot) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(if (player.isConnected) DelataColors.Green else DelataColors.BorderGray)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = DelataColors.InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (player.isHost) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "👑",
                            fontSize = 14.sp
                        )
                    }
                }
                if (subText != null) {
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) DelataColors.DarkRed else DelataColors.InkMuted
                    )
                }
            }
            if (badgeText != null) {
                Surface(
                    shape = DelataShapes.Pill,
                    color = avatarColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, avatarColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = DelataColors.InkBlack
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
fun DelataResultCard(
    playerName: String,
    avatarId: String,
    votes: Int,
    totalVotes: Int,
    isWinner: Boolean,
    modifier: Modifier = Modifier
) {
    val pct = if (totalVotes > 0) ((votes * 100f) / totalVotes).toInt() else 0
    val barColor = if (isWinner) DelataColors.PrimaryRed else DelataColors.Blue

    DelataCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = if (isWinner) DelataColors.SoftRed else DelataColors.CardWhite,
        borderColor = if (isWinner) DelataColors.PrimaryRed else DelataColors.BorderGray,
        shadowColor = if (isWinner) DelataColors.DarkRed.copy(alpha = 0.3f) else DelataColors.SoftGray,
        shadowOffset = 4.dp,
        shape = DelataShapes.Medium,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DelataAvatar(avatarId = avatarId, size = 40.dp, isHighlighted = isWinner)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isWinner) "★ $playerName" else playerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = DelataColors.InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$votes ($pct%)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isWinner) DelataColors.DarkRed else DelataColors.InkMuted
                    )
                }
                Spacer(Modifier.height(6.dp))
                DelataProgressBar(
                    progress = if (totalVotes > 0) votes.toFloat() / totalVotes.toFloat() else 0f,
                    fillColor = barColor,
                    height = 12.dp
                )
            }
        }
    }
}

@Composable
fun DelataAwardCard(
    award: PlayerAward,
    modifier: Modifier = Modifier
) {
    val accent = Color(award.type.colorHex)
    DelataCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = DelataColors.CardWhite,
        borderColor = accent,
        shadowColor = accent.copy(alpha = 0.35f),
        shadowOffset = 7.dp,
        shape = DelataShapes.ExtraLarge,
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = DelataShapes.Pill,
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "🏆 PREMIO DE LA PARTIDA",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = DelataColors.InkBlack
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(text = award.type.emoji, fontSize = 48.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = award.type.title,
                style = MaterialTheme.typography.headlineLarge,
                color = accent,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            DelataAvatar(avatarId = award.avatarId, size = 76.dp, isHighlighted = true)
            Spacer(Modifier.height(8.dp))
            Text(
                text = award.playerName,
                style = MaterialTheme.typography.displaySmall,
                color = DelataColors.InkBlack,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = DelataShapes.Medium,
                color = DelataColors.CreamWarm,
                border = BorderStroke(1.5.dp, DelataColors.SoftGray)
            ) {
                Text(
                    text = award.statHeadline,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = DelataColors.InkBlack,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = award.description,
                style = MaterialTheme.typography.bodyMedium,
                color = DelataColors.InkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DelataDialog(
    title: String,
    message: String,
    emoji: String = "⚠️",
    confirmText: String = "ENTENDIDO",
    dismissText: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit = onConfirm
) {
    Dialog(onDismissRequest = onDismiss) {
        DelataCard(
            shape = DelataShapes.ExtraLarge,
            shadowColor = DelataColors.InkBlack.copy(alpha = 0.25f),
            borderColor = DelataColors.InkBlack.copy(alpha = 0.1f),
            shadowOffset = 6.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = emoji, fontSize = 40.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = DelataColors.InkBlack,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DelataColors.InkMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                DelataButton(
                    text = confirmText,
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth()
                )
                if (dismissText != null) {
                    Spacer(Modifier.height(10.dp))
                    DelataButton(
                        text = dismissText,
                        onClick = onDismiss,
                        style = DelataButtonStyle.SECONDARY,
                        modifier = Modifier.fillMaxWidth(),
                        height = 48.dp,
                        depth = 3.dp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DelataBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = DelataColors.PaperWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DelataSpacing.Lg)
                .padding(bottom = DelataSpacing.Xl),
            content = content
        )
    }
}
