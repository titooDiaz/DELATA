package com.delata.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.delata.R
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
 * Renders the exact DELATA brand mark imported from logo.svg as vector drawables,
 * with playful mascot motion synchronized locally (zero Firebase bandwidth).
 */
@Composable
fun DelataMascotBadge(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    mood: MascotMood = MascotMood.IDLE,
    showBadgeBackground: Boolean = true,
    contentDescriptionText: String = "Logotipo DELATA"
) {
    val bobYState: State<Float> = if (mood == MascotMood.IDLE || mood == MascotMood.CELEBRATE) {
        rememberFloatOffset(
            amplitude = if (mood == MascotMood.CELEBRATE) 9f else 4f,
            durationMs = if (mood == MascotMood.CELEBRATE) 900 else 1900
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val trembleXState: State<Float> = rememberTrembleOffset(enabled = mood == MascotMood.TENSE, amplitude = 5f)
    val tilt = when (mood) {
        MascotMood.POINTING -> -8f
        MascotMood.PEEK -> 10f
        MascotMood.CELEBRATE -> -4f
        else -> 0f
    }

    val shape = RoundedCornerShape(size * 0.25f)
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationX = trembleXState.value.dp.toPx()
                translationY = bobYState.value.dp.toPx()
                rotationZ = tilt
            }
            .semantics { contentDescription = contentDescriptionText },
        contentAlignment = Alignment.Center
    ) {
        if (showBadgeBackground) {
            // Solid offset bottom lip matching physical card aesthetic
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = (size * 0.055f))
                    .clip(shape)
                    .background(DelataColors.DeepRed)
            )
            Image(
                painter = painterResource(id = R.drawable.delata_logo_full),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.delata_logo_hand),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
