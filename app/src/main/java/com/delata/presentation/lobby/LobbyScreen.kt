package com.delata.presentation.lobby

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delata.domain.model.Player
import com.delata.domain.model.RoomMetadata
import com.delata.domain.model.RoomSnapshot
import com.delata.ui.components.DelataBottomSheet
import com.delata.ui.components.DelataButton
import com.delata.ui.components.DelataButtonStyle
import com.delata.ui.components.DelataCard
import com.delata.ui.components.DelataPlayerCard
import com.delata.ui.theme.DelataColors
import com.delata.ui.theme.DelataShapes
import com.delata.ui.theme.DelataSpacing
import com.delata.ui.theme.DelataTheme
import kotlinx.coroutines.delay

@Composable
fun LobbyScreen(
    snapshot: RoomSnapshot,
    myUid: String?,
    onToggleReady: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLock: () -> Unit,
    onKickPlayer: (String) -> Unit,
    onTransferHost: (String) -> Unit,
    onStartGame: () -> Unit,
    onLeave: () -> Unit,
    onTapFeedback: () -> Unit
) {
    val context = LocalContext.current
    val code = snapshot.metadata.roomCode
    val isHost = myUid != null && snapshot.metadata.hostUid == myUid
    val players = snapshot.activePlayers
    val me = myUid?.let { snapshot.players[it] }
    var copiedBanner by remember { mutableStateOf(false) }
    var managingPlayer by remember { mutableStateOf<Player?>(null) }

    LaunchedEffect(copiedBanner) {
        if (copiedBanner) {
            delay(2000L)
            copiedBanner = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DelataColors.PaperWhite)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(DelataSpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(DelataSpacing.Md)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DelataButton(
                text = "SALIR",
                onClick = onLeave,
                style = DelataButtonStyle.SECONDARY,
                height = 42.dp,
                depth = 3.dp,
                modifier = Modifier.width(92.dp),
                onTapFeedback = onTapFeedback
            )
            Surface(
                shape = DelataShapes.Pill,
                color = if (snapshot.isConnected) DelataColors.GreenSoft else DelataColors.YellowSoft,
                border = BorderStroke(1.5.dp, if (snapshot.isConnected) DelataColors.Green else DelataColors.YellowDark)
            ) {
                Text(
                    text = if (snapshot.isConnected) "● En línea" else "↻ Reconectando",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = DelataColors.InkBlack
                )
            }
        }

        // Big Room Code Card
        DelataCard(
            containerColor = DelataColors.PrimaryRed,
            borderColor = DelataColors.DeepRed,
            shadowColor = DelataColors.DeepRed,
            shadowOffset = 7.dp,
            shape = DelataShapes.ExtraLarge,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "CÓDIGO DE SALA",
                    style = MaterialTheme.typography.labelMedium,
                    color = DelataColors.PaperWhite.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = code.ifBlank { "-----" },
                    style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 8.sp),
                    color = DelataColors.PaperWhite,
                    textAlign = TextAlign.Center
                )
                if (copiedBanner) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "¡Código copiado!",
                        style = MaterialTheme.typography.labelSmall,
                        color = DelataColors.Yellow
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DelataButton(
                        text = "COPIAR",
                        leadingEmoji = "📋",
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("DELATA", code))
                            copiedBanner = true
                        },
                        style = DelataButtonStyle.SECONDARY,
                        height = 46.dp,
                        depth = 3.dp,
                        modifier = Modifier.weight(1f),
                        onTapFeedback = onTapFeedback
                    )
                    DelataButton(
                        text = "COMPARTIR",
                        leadingEmoji = "📤",
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "¡Únete a mi partida de DELATA! Código: $code\nTodos tienen secretos. Tus amigos tienen pruebas."
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Compartir código DELATA"))
                        },
                        style = DelataButtonStyle.ACCENT_YELLOW,
                        height = 46.dp,
                        depth = 3.dp,
                        modifier = Modifier.weight(1f),
                        onTapFeedback = onTapFeedback
                    )
                }
            }
        }

        // Settings summary pill strip
        DelataCard(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            containerColor = DelataColors.CreamWarm,
            shadowOffset = 3.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${snapshot.settings.gameMode.emoji} ${snapshot.settings.gameMode.label} • ${snapshot.settings.preset.label}",
                        style = MaterialTheme.typography.titleSmall,
                        color = DelataColors.InkBlack
                    )
                    Text(
                        text = "Escritura ${snapshot.settings.writingSec}s • Voto ${snapshot.settings.votingSec}s • ${if (snapshot.settings.maxCycles == 0) "Libre" else "${snapshot.settings.maxCycles} ciclos"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DelataColors.InkMuted
                    )
                }
                if (isHost) {
                    DelataButton(
                        text = "REGLAS",
                        onClick = onOpenSettings,
                        style = DelataButtonStyle.ACCENT_PURPLE,
                        height = 40.dp,
                        depth = 3.dp,
                        modifier = Modifier.width(104.dp),
                        onTapFeedback = onTapFeedback
                    )
                }
            }
        }

        // Players Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Jugadores (${players.size}/${snapshot.settings.maxPlayers})",
                style = MaterialTheme.typography.headlineMedium,
                color = DelataColors.InkBlack
            )
            if (isHost) {
                DelataButton(
                    text = if (snapshot.metadata.locked) "🔒 CERRADA" else "🔓 ABIERTA",
                    onClick = onToggleLock,
                    style = DelataButtonStyle.SECONDARY,
                    height = 38.dp,
                    depth = 2.dp,
                    modifier = Modifier.width(136.dp),
                    onTapFeedback = onTapFeedback
                )
            }
        }

        // Players List
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            players.forEach { player ->
                key(player.uid) {
                    val isMe = player.uid == myUid
                    DelataPlayerCard(
                        player = player,
                        selected = isMe,
                        subText = when {
                            !player.isConnected -> "Reconectando..."
                            player.isHost -> "Anfitrión de la sala"
                            isMe -> "Tú"
                            else -> "Conectado"
                        },
                        badgeText = if (player.isReady) "✓ Listo" else "Esperando",
                        onClick = if (isHost && !isMe) { { managingPlayer = player } } else null
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        if (isHost) {
            val canStart = players.size >= snapshot.settings.minPlayers
            DelataButton(
                text = if (canStart) "COMENZAR PARTIDA" else "FALTAN ${(snapshot.settings.minPlayers - players.size).coerceAtLeast(1)} JUGADORES",
                leadingEmoji = if (canStart) "🔥" else "⏳",
                onClick = onStartGame,
                enabled = canStart,
                height = 60.dp,
                depth = 5.dp,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Recomendado: 4–8 jugadores • Toca a un jugador para transferir anfitrión o expulsar.",
                style = MaterialTheme.typography.bodySmall,
                color = DelataColors.InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            DelataButton(
                text = if (me?.isReady == true) "✓ ESTOY LISTO" else "MARCARME LISTO",
                onClick = onToggleReady,
                style = if (me?.isReady == true) DelataButtonStyle.ACCENT_GREEN else DelataButtonStyle.ACCENT_YELLOW,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Esperando a que el anfitrión inicie la partida...",
                style = MaterialTheme.typography.bodyMedium,
                color = DelataColors.InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    managingPlayer?.let { target ->
        DelataBottomSheet(onDismissRequest = { managingPlayer = null }) {
            Text(
                text = "${target.avatar.emoji} ${target.name}",
                style = MaterialTheme.typography.headlineMedium,
                color = DelataColors.InkBlack
            )
            Spacer(Modifier.height(14.dp))
            DelataButton(
                text = "HACER ANFITRIÓN",
                leadingEmoji = "👑",
                style = DelataButtonStyle.ACCENT_YELLOW,
                onClick = {
                    onTransferHost(target.uid)
                    managingPlayer = null
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            DelataButton(
                text = "EXPULSAR DE LA SALA",
                leadingEmoji = "🚫",
                style = DelataButtonStyle.PRIMARY,
                onClick = {
                    onKickPlayer(target.uid)
                    managingPlayer = null
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LobbyScreenPreview() {
    val players = mapOf(
        "p1" to Player(uid = "p1", name = "Andrés", avatarId = "fox", isHost = true, isReady = true, joinedAt = 1L),
        "p2" to Player(uid = "p2", name = "Vale", avatarId = "cat", isReady = true, joinedAt = 2L),
        "p3" to Player(uid = "p3", name = "Mateo", avatarId = "panda", isReady = false, joinedAt = 3L),
        "p4" to Player(uid = "p4", name = "Lucía", avatarId = "alien", isReady = true, joinedAt = 4L)
    )
    DelataTheme {
        LobbyScreen(
            snapshot = RoomSnapshot(
                metadata = RoomMetadata(roomCode = "D7K4P", hostUid = "p1"),
                players = players
            ),
            myUid = "p1",
            onToggleReady = {},
            onOpenSettings = {},
            onToggleLock = {},
            onKickPlayer = {},
            onTransferHost = {},
            onStartGame = {},
            onLeave = {},
            onTapFeedback = {}
        )
    }
}
