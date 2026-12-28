package com.delata.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataMascotBadge
import com.delata.ui.components.MascotMood
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing

@Composable
fun HomeScreen(
    firebaseConfigured: Boolean,
    isEmulatorActive: Boolean,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onHowToPlay: () -> Unit,
    onSettings: () -> Unit,
    onTapFeedback: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PaperWhite)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DelataSpacing.Lg, vertical = DelataSpacing.Md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top status pill + Settings button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = DelataShapes.Pill,
                color = when {
                    isEmulatorActive -> DelataColors.PurpleSoft
                    firebaseConfigured -> DelataColors.GreenSoft
                    else -> DelataColors.YellowSoft
                },
                border = BorderStroke(
                    1.5.dp,
                    when {
                        isEmulatorActive -> DelataColors.Purple
                        firebaseConfigured -> DelataColors.Green
                        else -> DelataColors.YellowDark
                    }
                )
            ) {
                Text(
                    text = when {
                        isEmulatorActive -> "🧪 Emulador Local"
                        firebaseConfigured -> "● Spark Conectado"
                        else -> "⚙️ Configurar Firebase"
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = DelataColors.InkBlack
                )
            }
            DelataButton(
                text = "⚙️",
                onClick = onSettings,
                style = DelataButtonStyle.SECONDARY,
                height = 44.dp,
                depth = 3.dp,
                modifier = Modifier.width(64.dp),
                onTapFeedback = onTapFeedback
            )
        }

        Spacer(Modifier.height(DelataSpacing.Xl))

        // Hero Mascot + Title
        DelataMascotBadge(size = 112.dp, mood = MascotMood.IDLE)
        Spacer(Modifier.height(DelataSpacing.Md))
        Text(
            text = "DELATA",
            style = MaterialTheme.typography.displayLarge,
            color = DelataColors.PrimaryRed
        )
        Text(
            text = "Tus amigos saben demasiado.",
            style = MaterialTheme.typography.titleMedium,
            color = DelataColors.InkBlack,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(DelataSpacing.Lg))

        // Playful physical promo card
        DelataCard(
            rotationDegrees = -1.8f,
            containerColor = DelataColors.CreamWarm,
            borderColor = DelataColors.YellowDark.copy(alpha = 0.55f),
            shadowColor = DelataColors.YellowDark.copy(alpha = 0.25f),
            shadowOffset = 6.dp,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(text = "🕵️", fontSize = 24.sp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Todos tienen secretos.\nTus amigos tienen pruebas.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = DelataColors.InkBlack,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(DelataSpacing.Xxl))

        // Primary CTAs
        DelataButton(
            text = "CREAR PARTIDA",
            leadingEmoji = "🔥",
            onClick = onCreateRoom,
            style = DelataButtonStyle.PRIMARY,
            height = 60.dp,
            depth = 5.dp,
            modifier = Modifier.fillMaxWidth(),
            onTapFeedback = onTapFeedback
        )

        Spacer(Modifier.height(DelataSpacing.Sm))

        DelataButton(
            text = "UNIRME",
            leadingEmoji = "🎟️",
            onClick = onJoinRoom,
            style = DelataButtonStyle.ACCENT_BLUE,
            height = 58.dp,
            depth = 5.dp,
            modifier = Modifier.fillMaxWidth(),
            onTapFeedback = onTapFeedback
        )

        Spacer(Modifier.height(DelataSpacing.Lg))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DelataSpacing.Sm)
        ) {
            DelataButton(
                text = "CÓMO JUGAR",
                leadingEmoji = "🃏",
                onClick = onHowToPlay,
                style = DelataButtonStyle.SECONDARY,
                height = 50.dp,
                depth = 4.dp,
                modifier = Modifier.weight(1f),
                onTapFeedback = onTapFeedback
            )
            DelataButton(
                text = "AJUSTES",
                leadingEmoji = "🎛️",
                onClick = onSettings,
                style = DelataButtonStyle.SECONDARY,
                height = 50.dp,
                depth = 4.dp,
                modifier = Modifier.weight(1f),
                onTapFeedback = onTapFeedback
            )
        }

        Spacer(Modifier.height(DelataSpacing.Xl))

        // Honest Zero-Cost Badge
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = "Multijugador en tiempo real • Sin anuncios • $0/mes",
                style = MaterialTheme.typography.bodySmall,
                color = DelataColors.InkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
