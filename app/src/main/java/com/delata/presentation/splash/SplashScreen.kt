package com.delata.presentation.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.delata.ui.components.DelataMascotBadge
import com.delata.ui.components.MascotMood
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.LocalDelataMotion
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val motion = LocalDelataMotion.current
    val isPreview = LocalInspectionMode.current
    val scale = remember { Animatable(if (motion.reduceAnimations || isPreview) 1f else 0.72f) }

    LaunchedEffect(Unit) {
        if (!motion.reduceAnimations) {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            delay(650L)
        } else {
            delay(350L)
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PrimaryRed)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
        ) {
            DelataMascotBadge(
                size = 132.dp,
                mood = MascotMood.IDLE,
                showBadgeBackground = false
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "DELATA",
                style = MaterialTheme.typography.displayLarge,
                color = DelataColors.PaperWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tus amigos saben demasiado.",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
        }
    }
}
