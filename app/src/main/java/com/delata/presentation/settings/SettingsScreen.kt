package com.delata.presentation.settings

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.delata.BuildConfig
import com.delata.data.repository.UserPreferences
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataSpacing

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    firebaseConfigured: Boolean,
    isEmulatorActive: Boolean,
    onSoundChange: (Boolean) -> Unit,
    onTensionSoundChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onReduceAnimationsChange: (Boolean) -> Unit,
    onDisableParticlesChange: (Boolean) -> Unit,
    onUseEmulatorChange: (Boolean) -> Unit,
    onEmulatorHostChange: (String) -> Unit,
    onTestFeedback: () -> Unit,
    onBack: () -> Unit,
    onTapFeedback: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PaperWhite)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(DelataSpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(DelataSpacing.Md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DelataButton(
                text = "←",
                onClick = onBack,
                style = DelataButtonStyle.SECONDARY,
                height = 44.dp,
                depth = 3.dp,
                modifier = Modifier.width(64.dp),
                onTapFeedback = onTapFeedback
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Ajustes",
                style = MaterialTheme.typography.headlineLarge,
                color = DelataColors.InkBlack
            )
        }

        DelataCard(contentPadding = PaddingValues(18.dp), shadowOffset = 4.dp) {
            Text("🔊 Sonido y vibración", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            SettingToggleRow("Efectos de sonido", "Tap, cartas, revelaciones y premios", prefs.soundEnabled, onSoundChange)
            SettingToggleRow("Sonidos de tensión", "Tic-tac final y suspenso", prefs.tensionSoundEnabled, onTensionSoundChange)
            Spacer(Modifier.height(6.dp))
            Text("Volumen (${(prefs.soundVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = DelataColors.InkMuted)
            Slider(
                value = prefs.soundVolume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = DelataColors.PrimaryRed,
                    activeTrackColor = DelataColors.PrimaryRed
                )
            )
            SettingToggleRow("Vibraciones hápticas", "Preferencia solo de este dispositivo", prefs.hapticsEnabled, onHapticsChange)
            Spacer(Modifier.height(8.dp))
            DelataButton(
                text = "PROBAR SONIDO Y VIBRACIÓN",
                onClick = onTestFeedback,
                style = DelataButtonStyle.ACCENT_YELLOW,
                height = 48.dp,
                depth = 3.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        DelataCard(contentPadding = PaddingValues(18.dp), shadowOffset = 4.dp) {
            Text("♿ Accesibilidad", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            SettingToggleRow("Reducir animaciones", "Evita sacudidas y giros rápidos", prefs.reduceAnimations, onReduceAnimationsChange)
            SettingToggleRow("Desactivar partículas", "Oculta confeti y emojis flotantes", prefs.disableParticles, onDisableParticlesChange)
        }

        if (BuildConfig.DEBUG) {
            DelataCard(
                contentPadding = PaddingValues(18.dp),
                shadowOffset = 4.dp,
                borderColor = DelataColors.Purple,
                shadowColor = DelataColors.Purple.copy(alpha = 0.25f)
            ) {
                Text("🧪 Conexión Firebase (Debug)", style = MaterialTheme.typography.titleLarge, color = DelataColors.PurpleDark)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        isEmulatorActive -> "Usando Firebase Emulator Suite local."
                        firebaseConfigured -> "Firebase Spark detectado vía google-services.json."
                        else -> "Sin google-services.json. Agrega el archivo en app/ o activa el emulador local."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DelataColors.InkMuted
                )
                Spacer(Modifier.height(8.dp))
                SettingToggleRow(
                    "Usar Emulador Local",
                    "Puertos 9000 (RTDB) y 9099 (Auth)",
                    prefs.useLocalEmulator,
                    onUseEmulatorChange
                )
                if (prefs.useLocalEmulator) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = prefs.emulatorHost,
                        onValueChange = onEmulatorHostChange,
                        label = { Text("Host del emulador (ej. 10.0.2.2)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        DelataCard(
            contentPadding = PaddingValues(18.dp),
            shadowOffset = 4.dp,
            containerColor = DelataColors.CreamWarm
        ) {
            Text("🛡️ Privacidad y convivencia", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "DELATA usa únicamente autenticación anónima. No pedimos correo, teléfono, ubicación, cámara ni contactos. " +
                    "Las preguntas deben ser respetuosas: si alguna incomoda, usa Omitir. " +
                    "Los datos de la sala son temporales y se mantienen al mínimo para operar gratis en Firebase Spark.",
                style = MaterialTheme.typography.bodyMedium,
                color = DelataColors.InkMuted
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Idioma: Español (preparado para expansión) • v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = DelataColors.InkBlack
            )
            Text(
                text = "Fuentes: Fredoka & Nunito (SIL OFL 1.1). Audio: efectos originales DELATA.",
                style = MaterialTheme.typography.bodySmall,
                color = DelataColors.InkMuted
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = DelataColors.InkBlack)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = DelataColors.InkMuted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DelataColors.PaperWhite,
                checkedTrackColor = DelataColors.PrimaryRed
            )
        )
    }
}
