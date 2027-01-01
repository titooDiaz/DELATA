package com.delata.presentation.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.domain.game.RoomCodeGenerator
import com.delata.domain.model.AvatarCatalog
import com.delata.presentation.EntryMode
import com.delata.ui.components.DelataAvatar
import com.delata.ui.components.DelataBackButton
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing

@Composable
fun ProfileEntryScreen(
    mode: EntryMode,
    initialName: String,
    initialAvatarId: String,
    isLoading: Boolean,
    onCreate: (name: String, avatarId: String) -> Unit,
    onJoin: (code: String, name: String, avatarId: String) -> Unit,
    onBack: () -> Unit,
    onTapFeedback: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var avatarId by rememberSaveable { mutableStateOf(initialAvatarId) }
    var code by rememberSaveable { mutableStateOf("") }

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
                text = if (mode == EntryMode.CREATE) "Crear partida" else "Unirme a sala",
                style = MaterialTheme.typography.headlineLarge,
                color = DelataColors.InkBlack
            )
        }

        // Selected avatar preview
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DelataAvatar(avatarId = avatarId, size = 84.dp, isHighlighted = true)
            Spacer(Modifier.height(6.dp))
            Text(
                text = AvatarCatalog.byId(avatarId).label,
                style = MaterialTheme.typography.labelMedium,
                color = DelataColors.InkMuted
            )
        }

        DelataCard(contentPadding = PaddingValues(18.dp), shadowOffset = 4.dp) {
            if (mode == EntryMode.JOIN) {
                Text("Código de sala", style = MaterialTheme.typography.titleMedium, color = DelataColors.InkBlack)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = RoomCodeGenerator.normalize(it) },
                    placeholder = { Text("Ej. D7K4P") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    textStyle = MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center, letterSpacing = 6.sp),
                    shape = DelataShapes.Medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DelataColors.Blue,
                        unfocusedBorderColor = DelataColors.BorderGray
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
            }

            Text("Tu nombre en el juego", style = MaterialTheme.typography.titleMedium, color = DelataColors.InkBlack)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 18) name = it },
                placeholder = { Text("Ej. Andrés, Vale, El Profe...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = DelataShapes.Medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DelataColors.PrimaryRed,
                    unfocusedBorderColor = DelataColors.BorderGray
                ),
                supportingText = { Text("${name.length}/18 caracteres") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        DelataCard(contentPadding = PaddingValues(16.dp), shadowOffset = 4.dp) {
            Text("Elige tu avatar", style = MaterialTheme.typography.titleMedium, color = DelataColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            val rows = AvatarCatalog.options.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { option ->
                            val selected = option.id == avatarId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) option.color.copy(alpha = 0.28f) else DelataColors.CreamWarm)
                                    .border(
                                        BorderStroke(
                                            if (selected) 3.dp else 1.5.dp,
                                            if (selected) DelataColors.PrimaryRed else DelataColors.SoftGray
                                        ),
                                        CircleShape
                                    )
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Avatar ${option.label}"
                                    }
                                    .clickable {
                                        onTapFeedback()
                                        avatarId = option.id
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = option.emoji, fontSize = 28.sp)
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = DelataColors.PrimaryRed, strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (mode == EntryMode.CREATE) "Creando sala..." else "Entrando a la sala...",
                        style = MaterialTheme.typography.titleMedium,
                        color = DelataColors.InkBlack
                    )
                }
            }
        } else {
            DelataButton(
                text = if (mode == EntryMode.CREATE) "CREAR SALA" else "ENTRAR A LA SALA",
                leadingEmoji = if (mode == EntryMode.CREATE) "🚀" else "🎟️",
                onClick = {
                    if (mode == EntryMode.CREATE) {
                        onCreate(name, avatarId)
                    } else {
                        onJoin(code, name, avatarId)
                    }
                },
                style = if (mode == EntryMode.CREATE) DelataButtonStyle.PRIMARY else DelataButtonStyle.ACCENT_BLUE,
                enabled = name.trim().length >= 2 && (mode == EntryMode.CREATE || code.length == RoomCodeGenerator.CODE_LENGTH),
                height = 58.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
