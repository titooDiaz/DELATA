package com.delata.presentation.roomsettings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.delata.domain.model.AuthorVisibility
import com.delata.domain.model.GameMode
import com.delata.domain.model.GamePreset
import com.delata.domain.model.GameSettings
import com.delata.domain.model.IntensityLevel
import com.delata.domain.model.LateJoinMode
import com.delata.domain.model.RevealStyle
import com.delata.domain.model.VoteVisibility
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataChip
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataSpacing

@Composable
fun RoomSettingsScreen(
    settings: GameSettings,
    onUpdate: (GameSettings) -> Unit,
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
                text = "Configurar sala",
                style = MaterialTheme.typography.headlineLarge,
                color = DelataColors.InkBlack
            )
        }

        // Presets
        DelataCard(contentPadding = PaddingValues(16.dp), shadowOffset = 4.dp) {
            Text("⚡ Ritmo de partida", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GamePreset.entries.forEach { preset ->
                    DelataChip(
                        text = preset.label,
                        emoji = preset.emoji,
                        selected = settings.preset == preset,
                        onClick = { onUpdate(settings.applyPreset(preset)) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(settings.preset.subtitle, style = MaterialTheme.typography.bodySmall, color = DelataColors.InkMuted)
        }

        // Game Mode
        DelataCard(contentPadding = PaddingValues(16.dp), shadowOffset = 4.dp) {
            Text("🃏 Modo de juego", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameMode.entries.forEach { mode ->
                    DelataChip(
                        text = mode.label,
                        emoji = mode.emoji,
                        selected = settings.gameMode == mode,
                        accentColor = DelataColors.Purple,
                        accentDark = DelataColors.PurpleDark,
                        onClick = { onUpdate(settings.applyMode(mode)) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(settings.gameMode.description, style = MaterialTheme.typography.bodySmall, color = DelataColors.InkMuted)
        }

        // Timers
        DelataCard(contentPadding = PaddingValues(16.dp), shadowOffset = 4.dp) {
            Text("⏱ Tiempos por fase", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            ChipRow("Escritura", listOf(15, 30, 45, 60, 90, 120), settings.writingSec, { "${it}s" }) {
                onUpdate(settings.copy(preset = GamePreset.CUSTOM, writingSec = it))
            }
            ChipRow("Lectura", listOf(3, 5, 8, 10), settings.readingSec, { "${it}s" }) {
                onUpdate(settings.copy(preset = GamePreset.CUSTOM, readingSec = it))
            }
            ChipRow("Votación", listOf(5, 10, 15, 20, 30, 45), settings.votingSec, { "${it}s" }) {
                onUpdate(settings.copy(preset = GamePreset.CUSTOM, votingSec = it))
            }
            ChipRow("Suspenso", listOf(1, 3, 5, 8), settings.suspenseSec, { "${it}s" }) {
                onUpdate(settings.copy(preset = GamePreset.CUSTOM, suspenseSec = it))
            }
            ChipRow("Resultados", listOf(5, 10, 15, 20, 30), settings.resultsSec, { "${it}s" }) {
                onUpdate(settings.copy(preset = GamePreset.CUSTOM, resultsSec = it))
            }
        }

        // Structure & Intensity
        DelataCard(contentPadding = PaddingValues(16.dp), shadowOffset = 4.dp) {
            Text("🎯 Estructura e intensidad", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            ChipRow("Preguntas por jugador", listOf(1, 2, 3, 5), settings.questionsPerPlayer, { "$it" }) {
                onUpdate(settings.copy(questionsPerPlayer = it))
            }
            ChipRow("Ciclos", listOf(1, 2, 3, 5, 0), settings.maxCycles, { if (it == 0) "Libre" else "$it" }) {
                onUpdate(settings.copy(maxCycles = it))
            }
            Text("Intensidad del mazo", style = MaterialTheme.typography.labelMedium, color = DelataColors.InkMuted)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IntensityLevel.entries.forEach { lvl ->
                    DelataChip(
                        text = lvl.label,
                        selected = settings.intensity == lvl,
                        accentColor = DelataColors.Orange,
                        accentDark = DelataColors.OrangeDark,
                        onClick = { onUpdate(settings.copy(intensity = lvl)) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(settings.intensity.description, style = MaterialTheme.typography.bodySmall, color = DelataColors.InkMuted)
        }

        // Privacy & Voting Rules
        DelataCard(contentPadding = PaddingValues(16.dp), shadowOffset = 4.dp) {
            Text("🤫 Privacidad y reglas", style = MaterialTheme.typography.titleLarge, color = DelataColors.InkBlack)
            Spacer(Modifier.height(10.dp))

            Text("Autor de pregunta", style = MaterialTheme.typography.labelMedium, color = DelataColors.InkMuted)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuthorVisibility.entries.forEach { v ->
                    DelataChip(
                        text = v.label,
                        selected = settings.authorVisibility == v,
                        accentColor = DelataColors.Blue,
                        accentDark = DelataColors.BlueDark,
                        onClick = { onUpdate(settings.copy(authorVisibility = v)) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            Text("Identidad de votos", style = MaterialTheme.typography.labelMedium, color = DelataColors.InkMuted)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoteVisibility.entries.forEach { v ->
                    DelataChip(
                        text = v.label,
                        selected = settings.voteVisibility == v,
                        accentColor = DelataColors.Blue,
                        accentDark = DelataColors.BlueDark,
                        onClick = { onUpdate(settings.copy(voteVisibility = v)) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            Text("Entrada tardía", style = MaterialTheme.typography.labelMedium, color = DelataColors.InkMuted)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LateJoinMode.entries.forEach { v ->
                    DelataChip(
                        text = v.label,
                        selected = settings.lateJoinMode == v,
                        onClick = { onUpdate(settings.copy(lateJoinMode = v)) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            Text("Estilo de revelación", style = MaterialTheme.typography.labelMedium, color = DelataColors.InkMuted)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RevealStyle.entries.forEach { s ->
                    DelataChip(
                        text = s.label,
                        selected = settings.revealStyle == s,
                        onClick = { onUpdate(settings.copy(revealStyle = s)) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            RuleToggle("Permitir autovoto", settings.allowSelfVote) { onUpdate(settings.copy(allowSelfVote = it)) }
            RuleToggle("Permitir cambiar voto", settings.allowVoteChange) { onUpdate(settings.copy(allowVoteChange = it)) }
            RuleToggle("Sugerencias automáticas", settings.autoSuggestions) { onUpdate(settings.copy(autoSuggestions = it)) }
            RuleToggle("Predicciones después de votar", settings.predictionsEnabled) { onUpdate(settings.copy(predictionsEnabled = it)) }
            RuleToggle("Reacciones con emojis", settings.reactionsEnabled) { onUpdate(settings.copy(reactionsEnabled = it)) }
        }

        DelataButton(
            text = "GUARDAR Y VOLVER",
            leadingEmoji = "✓",
            onClick = onBack,
            style = DelataButtonStyle.ACCENT_GREEN,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun <T> ChipRow(
    title: String,
    options: List<T>,
    selected: T,
    format: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = DelataColors.InkMuted)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { opt ->
                DelataChip(
                    text = format(opt),
                    selected = opt == selected,
                    onClick = { onSelect(opt) }
                )
            }
        }
    }
}

@Composable
private fun RuleToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = DelataColors.InkBlack, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DelataColors.PaperWhite,
                checkedTrackColor = DelataColors.PrimaryRed
            )
        )
    }
}
