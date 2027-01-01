package com.delata.presentation.suspense

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.ui.components.DelataMascotBadge
import com.delata.ui.components.DelataTimer
import com.delata.ui.components.MascotMood
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataTheme
import com.delata.ui.theme.LocalDelataMotion

@Composable
fun SuspenseScreen(
    remainingSeconds: Int,
    totalSeconds: Int
) {
    val motion = LocalDelataMotion.current
    val pulseScaleState: State<Float> = if (motion.reduceAnimations || LocalInspectionMode.current) {
        remember { mutableFloatStateOf(1f) }
    } else {
        val t = rememberInfiniteTransition(label = "suspensePulse")
        t.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pulseVal"
        )
    }
    val headline = if (remainingSeconds <= 1) {
        "ALGUIEN ESTÁ A PUNTO\nDE QUEDAR EXPUESTO."
    } else {
        "LOS VOTOS\nESTÁN DENTRO..."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.SuspenseBg)
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        // Pulsing background glow circle
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.Center)
                .graphicsLayer {
                    val s = pulseScaleState.value
                    scaleX = s
                    scaleY = s
                    alpha = 0.22f
                }
                .clip(CircleShape)
                .background(DelataColors.PrimaryRed)
        )

        DelataTimer(
            remainingSeconds = remainingSeconds,
            totalSeconds = totalSeconds,
            darkSurface = true,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DelataMascotBadge(size = 112.dp, mood = MascotMood.TENSE)
            Spacer(Modifier.height(24.dp))
            Text(
                text = headline,
                style = MaterialTheme.typography.displaySmall,
                color = DelataColors.PaperWhite,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "${remainingSeconds.coerceAtLeast(1)}",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp),
                color = DelataColors.Yellow
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SuspenseScreenDarkPreview() {
    DelataTheme(darkTheme = true) {
        SuspenseScreen(remainingSeconds = 2, totalSeconds = 3)
    }
}
