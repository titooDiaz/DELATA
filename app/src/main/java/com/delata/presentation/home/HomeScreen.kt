package com.delata.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.delata.ui.components.Delata3DGearIcon
import com.delata.ui.components.Delata3DSpyIcon
import com.delata.ui.components.Delata3DTestIcon
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataMascotBadge
import com.delata.ui.components.MascotMood
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing
import com.delata.ui.theme.DelataTheme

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
        // Top status pill (only if emulator) + Settings button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isEmulatorActive) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isEmulatorActive) {
                Surface(
                    shape = DelataShapes.Pill,
                    color = DelataColors.PurpleSoft,
                    border = BorderStroke(1.5.dp, DelataColors.Purple)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Delata3DTestIcon(size = 16.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Emulador Local",
                            style = MaterialTheme.typography.labelSmall,
                            color = DelataColors.InkBlack
                        )
                    }
                }
            }
            DelataButton(
                text = "",
                contentDescription = "Ajustes",
                onClick = onSettings,
                style = DelataButtonStyle.SECONDARY,
                height = 44.dp,
                depth = 3.dp,
                modifier = Modifier.width(54.dp),
                onTapFeedback = onTapFeedback,
                leadingIcon = { Delata3DGearIcon(size = 22.dp) }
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
                Delata3DSpyIcon(size = 28.dp)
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
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeScreenPreview() {
    DelataTheme {
        HomeScreen(
            firebaseConfigured = true,
            isEmulatorActive = false,
            onCreateRoom = {},
            onJoinRoom = {},
            onHowToPlay = {},
            onSettings = {},
            onTapFeedback = {}
        )
    }
}
