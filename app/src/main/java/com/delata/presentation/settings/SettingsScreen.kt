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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.delata.BuildConfig
import com.delata.data.repository.UserPreferences
import com.delata.ui.components.Delata3DAccessibilityIcon
import com.delata.ui.components.Delata3DPrivacyIcon
import com.delata.ui.components.Delata3DSoundIcon
import com.delata.ui.components.DelataBackButton
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataChip
import com.delata.ui.components.DelataDialog
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing
import com.delata.ui.theme.DelataTheme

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
    onTapFeedback: () -> Unit,
    isResettingSession: Boolean = false,
    onResetAnonymousSession: () -> Unit = {}
) {
    var showResetConfirmDialog by remember { mutableStateOf(false) }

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
            DelataBackButton(
                onClick = onBack,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Delata3DSoundIcon()
                Spacer(Modifier.width(10.dp))
                Text("Sonido y vibración", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            }
            Spacer(Modifier.height(10.dp))
            SettingToggleRow("Efectos de sonido", "Tap, cartas, revelaciones y premios", prefs.soundEnabled, onSoundChange)
            SettingToggleRow("Sonidos de tensión", "Tic-tac final y suspenso", prefs.tensionSoundEnabled, onTensionSoundChange)
            Spacer(Modifier.height(6.dp))
            var sliderVolume by remember(prefs.soundVolume) { mutableFloatStateOf(prefs.soundVolume) }
            Text("Volumen (${(sliderVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = DelataColors.InkMuted)
            Slider(
                value = sliderVolume,
                onValueChange = { sliderVolume = it },
                onValueChangeFinished = { onVolumeChange(sliderVolume) },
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Delata3DAccessibilityIcon()
                Spacer(Modifier.width(10.dp))
                Text("Accesibilidad", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            }
            Spacer(Modifier.height(10.dp))
            SettingToggleRow("Reducir animaciones", "Evita sacudidas y giros rápidos", prefs.reduceAnimations, onReduceAnimationsChange)
            SettingToggleRow("Desactivar partículas", "Oculta confeti y emojis flotantes", prefs.disableParticles, onDisableParticlesChange)
        }

        if (BuildConfig.DEBUG) {
            var hostInput by remember(prefs.emulatorHost) { mutableStateOf(prefs.emulatorHost) }
            DelataCard(
                contentPadding = PaddingValues(18.dp),
                shadowOffset = 4.dp,
                containerColor = DelataColors.BlueSoft,
                borderColor = DelataColors.Blue.copy(alpha = 0.55f)
            ) {
                Text(
                    text = "🧪 Emulador local (solo Debug)",
                    style = MaterialTheme.typography.titleLarge,
                    color = DelataColors.InkBlack
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        isEmulatorActive -> "● Emulador local activo (${prefs.emulatorHost})"
                        firebaseConfigured -> "● Conectado a Firebase Spark"
                        else -> "○ Sin google-services.json — activa el emulador para probar gratis"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        isEmulatorActive -> DelataColors.GreenDark
                        firebaseConfigured -> DelataColors.BlueDark
                        else -> DelataColors.InkMuted
                    }
                )
                Spacer(Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Usar Emulador Local",
                    subtitle = "Auth :9099 y RTDB :9000 (\$0 Spark)",
                    checked = prefs.useLocalEmulator,
                    onCheckedChange = onUseEmulatorChange
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = hostInput,
                    onValueChange = { hostInput = it },
                    label = { Text("Host / IP del emulador") },
                    placeholder = { Text("10.0.2.2 o IP LAN") },
                    singleLine = true,
                    shape = DelataShapes.Medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DelataColors.Blue,
                        unfocusedBorderColor = DelataColors.BorderGray,
                        focusedContainerColor = DelataColors.CardWhite,
                        unfocusedContainerColor = DelataColors.CardWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DelataChip(
                        text = "10.0.2.2",
                        selected = hostInput.trim() == "10.0.2.2",
                        onClick = {
                            hostInput = "10.0.2.2"
                            onEmulatorHostChange("10.0.2.2")
                        },
                        accentColor = DelataColors.Blue,
                        accentDark = DelataColors.BlueDark
                    )
                    DelataButton(
                        text = "APLICAR HOST",
                        style = DelataButtonStyle.ACCENT_BLUE,
                        height = 42.dp,
                        depth = 2.dp,
                        enabled = hostInput.trim().isNotEmpty() && hostInput.trim() != prefs.emulatorHost.trim(),
                        modifier = Modifier.weight(1f),
                        onClick = { onEmulatorHostChange(hostInput.trim()) },
                        onTapFeedback = onTapFeedback
                    )
                }
            }
        }

        DelataCard(
            contentPadding = PaddingValues(18.dp),
            shadowOffset = 4.dp,
            containerColor = DelataColors.CreamWarm
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Delata3DPrivacyIcon()
                Spacer(Modifier.width(10.dp))
                Text("Privacidad y convivencia", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "DELATA usa únicamente autenticación anónima. No pedimos correo, teléfono, ubicación, cámara ni contactos. " +
                    "Las preguntas deben ser respetuosas: si alguna incomoda, usa Omitir. " +
                    "Los datos de la sala son temporales y se mantienen al mínimo para operar gratis en Firebase Spark.",
                style = MaterialTheme.typography.bodyMedium,
                color = DelataColors.InkMuted
            )
            Spacer(Modifier.height(12.dp))
            DelataButton(
                text = if (isResettingSession) "RESTABLECIENDO..." else "Restablecer sesión anónima y borrar datos locales",
                onClick = { showResetConfirmDialog = true },
                style = DelataButtonStyle.PRIMARY,
                enabled = !isResettingSession,
                height = 58.dp,
                depth = 3.dp,
                maxLines = 2,
                contentDescription = "Restablecer sesión anónima y borrar datos locales",
                onTapFeedback = onTapFeedback,
                modifier = Modifier.fillMaxWidth()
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

    if (showResetConfirmDialog) {
        DelataDialog(
            title = "¿BORRAR SESIÓN Y DATOS?",
            message = "Se eliminará tu sesión anónima de Firebase y se borrarán tu nombre, avatar, ajustes y sala guardada en este dispositivo. Podrás seguir jugando con un nuevo ID anónimo.",
            emoji = "🧹",
            confirmText = "SÍ, BORRAR TODO",
            dismissText = "CANCELAR",
            onConfirm = {
                showResetConfirmDialog = false
                onResetAnonymousSession()
            },
            onDismiss = { showResetConfirmDialog = false }
        )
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

@Preview(showBackground = true, widthDp = 412, heightDp = 1520)
@Composable
private fun SettingsScreenPreview() {
    DelataTheme {
        SettingsScreen(
            prefs = UserPreferences(useLocalEmulator = true),
            firebaseConfigured = true,
            isEmulatorActive = false,
            onSoundChange = {},
            onTensionSoundChange = {},
            onVolumeChange = {},
            onHapticsChange = {},
            onReduceAnimationsChange = {},
            onDisableParticlesChange = {},
            onUseEmulatorChange = {},
            onEmulatorHostChange = {},
            onTestFeedback = {},
            onBack = {},
            onTapFeedback = {}
        )
    }
}
