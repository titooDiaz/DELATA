package com.delata.domain.model

import androidx.compose.ui.graphics.Color
import com.delata.ui.theme.DelataColors

data class DelataAvatarOption(
    val id: String,
    val emoji: String,
    val label: String,
    val colorHex: Long
) {
    val color: Color get() = Color(colorHex)
}

object AvatarCatalog {
    val options: List<DelataAvatarOption> = listOf(
        DelataAvatarOption("fox", "🦊", "Zorro", 0xFFFF8A3D),
        DelataAvatarOption("cat", "😼", "Gato", 0xFFFF5C93),
        DelataAvatarOption("alien", "👽", "Alienígena", 0xFF54C78A),
        DelataAvatarOption("ghost", "👻", "Fantasma", 0xFF8257E5),
        DelataAvatarOption("devil", "😈", "Diablillo", 0xFFF2343F),
        DelataAvatarOption("frog", "🐸", "Rana", 0xFF39B57A),
        DelataAvatarOption("panda", "🐼", "Panda", 0xFF4B8DFF),
        DelataAvatarOption("monkey", "🙈", "Mono", 0xFFD49E00),
        DelataAvatarOption("octopus", "🐙", "Pulpo", 0xFF9E5DF5),
        DelataAvatarOption("duck", "🦆", "Pato", 0xFFFFD43B),
        DelataAvatarOption("tiger", "🐯", "Tigre", 0xFFFF7847),
        DelataAvatarOption("detective", "🕵️", "Detective", 0xFF3D4559),
        DelataAvatarOption("robot", "🤖", "Robot", 0xFF42A5F5),
        DelataAvatarOption("fire", "🔥", "Fuego", 0xFFE84118),
        DelataAvatarOption("star", "😎", "Cool", 0xFF5D35BC),
        DelataAvatarOption("unicorn", "🦄", "Unicornio", 0xFFFF69B4)
    )

    fun byId(id: String): DelataAvatarOption =
        options.firstOrNull { it.id == id } ?: options.first()

    fun colorOrDefault(hex: String?): Color =
        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(DelataColors.Blue)
}
