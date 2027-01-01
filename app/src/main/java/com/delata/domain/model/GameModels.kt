package com.delata.domain.model

import kotlinx.serialization.Serializable

enum class GamePhase {
    LOBBY,
    CONFIGURING,
    STARTING,
    WRITING,
    SELECTING,
    PRESENTING,
    VOTING,
    SUSPENSE,
    REVEALING,
    REACTIONS,
    CYCLE_RESULTS,
    FINISHED;

    companion object {
        fun fromWire(value: String?): GamePhase =
            entries.firstOrNull { it.name == value } ?: LOBBY
    }
}

enum class GamePreset(val label: String, val subtitle: String, val emoji: String) {
    LIGHTNING("Relámpago", "Rápido y directo", "⚡"),
    NORMAL("Normal", "El equilibrio perfecto", "🎯"),
    CHILL("Con calma", "Para charlar sin prisa", "☕"),
    CUSTOM("Personalizado", "Tú mandas en las reglas", "🛠️");

    companion object {
        fun fromWire(value: String?): GamePreset =
            entries.firstOrNull { it.name == value } ?: NORMAL
    }
}

enum class GameMode(val label: String, val description: String, val emoji: String) {
    CLASSIC("Clásico", "Todos escriben preguntas y se juegan todas.", "🃏"),
    AUTOMATIC("Automático", "Preguntas listas al instante del mazo local.", "🎲"),
    LIGHTNING("Relámpago", "Rondas ultra rápidas con menos animaciones.", "⚡"),
    MYSTERY("Misterio", "Autores ocultos y votos secretos siempre.", "🕵️"),
    BOLD("Atrevido", "Preguntas más picantes dentro de la convivencia.", "🌶️"),
    CUSTOM("Personalizado", "Ajusta cada detalle a tu grupo.", "🛠️");

    companion object {
        fun fromWire(value: String?): GameMode =
            entries.firstOrNull { it.name == value } ?: CLASSIC
    }
}

enum class AuthorVisibility(val label: String) {
    HIDDEN("Oculto"),
    VISIBLE("Visible"),
    REVEAL_AT_END("Al final");

    companion object {
        fun fromWire(value: String?): AuthorVisibility =
            entries.firstOrNull { it.name == value } ?: HIDDEN
    }
}

enum class VoteVisibility(val label: String) {
    SECRET("Secreta"),
    VISIBLE_AT_END("Visible al final"),
    ALWAYS_ANONYMOUS("Siempre anónima");

    companion object {
        fun fromWire(value: String?): VoteVisibility =
            entries.firstOrNull { it.name == value } ?: SECRET
    }
}

enum class LateJoinMode(val label: String) {
    DISABLED("Desactivada"),
    BETWEEN_CYCLES("Entre ciclos"),
    BETWEEN_ROUNDS("Entre rondas");

    companion object {
        fun fromWire(value: String?): LateJoinMode =
            entries.firstOrNull { it.name == value } ?: BETWEEN_CYCLES
    }
}

enum class IntensityLevel(val level: Int, val label: String, val description: String) {
    CALM(1, "Tranquilo", "Para cualquier grupo o familia."),
    FRIENDS(2, "Entre amigos", "Picante moderado y buenas risas."),
    BOLD(3, "Atrevido", "Más salseo, siempre con respeto.");

    companion object {
        fun fromLevel(level: Int): IntensityLevel =
            entries.firstOrNull { it.level == level } ?: FRIENDS
    }
}

enum class RevealStyle(val label: String) {
    FAST("Rápido"),
    DRAMATIC("Dramático");

    companion object {
        fun fromWire(value: String?): RevealStyle =
            entries.firstOrNull { it.name == value } ?: DRAMATIC
    }
}

data class GameSettings(
    val preset: GamePreset = GamePreset.NORMAL,
    val gameMode: GameMode = GameMode.CLASSIC,
    val writingSec: Int = 30,
    val readingSec: Int = 5,
    val votingSec: Int = 15,
    val suspenseSec: Int = 3,
    val resultsSec: Int = 10,
    val questionsPerPlayer: Int = 1,
    val maxCycles: Int = 3, // 0 = libre
    val authorVisibility: AuthorVisibility = AuthorVisibility.HIDDEN,
    val voteVisibility: VoteVisibility = VoteVisibility.SECRET,
    val allowSelfVote: Boolean = false,
    val allowVoteChange: Boolean = false,
    val allowPassVote: Boolean = true,
    val lateJoinMode: LateJoinMode = LateJoinMode.BETWEEN_CYCLES,
    val autoSuggestions: Boolean = true,
    val predictionsEnabled: Boolean = true,
    val reactionsEnabled: Boolean = true,
    val intensity: IntensityLevel = IntensityLevel.FRIENDS,
    val revealStyle: RevealStyle = RevealStyle.DRAMATIC,
    val maxPlayers: Int = 10,
    val minPlayers: Int = 3
) {
    fun applyPreset(target: GamePreset): GameSettings = when (target) {
        GamePreset.LIGHTNING -> copy(
            preset = target,
            writingSec = 20,
            readingSec = 3,
            votingSec = 10,
            suspenseSec = 2,
            resultsSec = 5,
            predictionsEnabled = false,
            revealStyle = RevealStyle.FAST
        )
        GamePreset.NORMAL -> copy(
            preset = target,
            writingSec = 30,
            readingSec = 5,
            votingSec = 15,
            suspenseSec = 3,
            resultsSec = 10,
            predictionsEnabled = true,
            revealStyle = RevealStyle.DRAMATIC
        )
        GamePreset.CHILL -> copy(
            preset = target,
            writingSec = 60,
            readingSec = 8,
            votingSec = 25,
            suspenseSec = 5,
            resultsSec = 20,
            predictionsEnabled = true,
            revealStyle = RevealStyle.DRAMATIC
        )
        GamePreset.CUSTOM -> copy(preset = target)
    }

    fun applyMode(mode: GameMode): GameSettings = when (mode) {
        GameMode.CLASSIC -> copy(gameMode = mode)
        GameMode.AUTOMATIC -> copy(gameMode = mode, autoSuggestions = true)
        GameMode.LIGHTNING -> applyPreset(GamePreset.LIGHTNING).copy(gameMode = mode)
        GameMode.MYSTERY -> copy(
            gameMode = mode,
            authorVisibility = AuthorVisibility.HIDDEN,
            voteVisibility = VoteVisibility.ALWAYS_ANONYMOUS
        )
        GameMode.BOLD -> copy(gameMode = mode, intensity = IntensityLevel.BOLD)
        GameMode.CUSTOM -> copy(gameMode = mode, preset = GamePreset.CUSTOM)
    }
}

enum class QuestionCategory(val label: String, val emoji: String) {
    HUMOR("Humor", "😂"),
    AMOR("Amor", "💘"),
    AMISTAD("Amistad", "🤝"),
    PERSONALIDAD("Personalidad", "🧠"),
    VERGUENZA("Vergüenza", "😳"),
    FUTURO("Futuro", "🔮"),
    REDES_SOCIALES("Redes sociales", "📱"),
    AVENTURAS("Aventuras", "✈️"),
    ABSURDAS("Absurdas", "🦆"),
    CAOS("Caos", "🔥"),
    MISTERIO("Misterio", "🕵️"),
    VIDA_COTIDIANA("Vida cotidiana", "☕"),
    RELACIONES("Relaciones", "💔"),
    TALENTOS("Talentos", "🎭"),
    HIPOTESIS("Hipótesis", "🛸");

    companion object {
        fun fromWire(value: String?): QuestionCategory =
            entries.firstOrNull { it.name == value } ?: HUMOR
    }
}

@Serializable
data class LocalQuestion(
    val id: String,
    val text: String,
    val category: String,
    val intensity: Int,
    val language: String = "es",
    val enabled: Boolean = true
) {
    val categoryEnum: QuestionCategory get() = QuestionCategory.fromWire(category)
}

data class Player(
    val uid: String,
    val name: String,
    val avatarId: String = "fox",
    val isHost: Boolean = false,
    val isReady: Boolean = true,
    val isConnected: Boolean = true,
    val isKicked: Boolean = false,
    val hasLeft: Boolean = false,
    val joinedAt: Long = 0L,
    val lastSeenAt: Long = 0L
) {
    val avatar: DelataAvatarOption get() = AvatarCatalog.byId(avatarId)
}

data class GameState(
    val phase: GamePhase = GamePhase.LOBBY,
    val version: Long = 0L,
    val cycle: Int = 1,
    val roundIndex: Int = 0,
    val totalQuestionsInCycle: Int = 0,
    val phaseStartedAt: Long = 0L,
    val phaseEndsAt: Long = 0L,
    val activeQuestionId: String = "",
    val activeQuestionText: String = "",
    val activeQuestionAuthorUid: String = "",
    val activeQuestionCategory: String = "",
    val coordinatorUid: String = "",
    val lastEventType: String = "",
    val suspenseMessageIndex: Int = 0,
    val activeRoundKey: String = "c${cycle}_r${roundIndex}"
) {
    val roundKey: String get() = activeRoundKey.ifBlank { "c${cycle}_r${roundIndex}" }
}

data class PhaseProgress(
    val submittedUids: Set<String> = emptySet(),
    val votedUids: Set<String> = emptySet(),
    val predictedUids: Set<String> = emptySet(),
    val eligibleCount: Int = 0
)

enum class SpecialEvent(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val priority: Int
) {
    NONE("", "", "", 0),
    NO_VOTES(
        "NADIE QUISO DELATAR",
        "Paz sospechosa en el grupo.",
        "🤐",
        100
    ),
    UNANIMITY(
        "¡UNANIMIDAD!",
        "Todos señalaron exactamente al mismo sospechoso.",
        "🚨",
        95
    ),
    SPLIT_GROUP(
        "¡EL GRUPO ESTÁ DIVIDIDO!",
        "Empate en lo más alto. Nadie se puso de acuerdo.",
        "⚔️",
        90
    ),
    DOUBLE_DELATION(
        "DOBLE DELACIÓN",
        "Dos rondas seguidas en el ojo del huracán.",
        "🎯",
        85
    ),
    ALMOST_UNANIMOUS(
        "CASI UNÁNIME",
        "Solo una persona pensó diferente.",
        "😱",
        75
    ),
    CHAOTIC_ROUND(
        "RONDA CAÓTICA",
        "Los votos salieron disparados en todas direcciones.",
        "🌪️",
        65
    ),
    UNEXPECTED_TWIST(
        "GIRO INESPERADO",
        "Nadie llevaba tantas rondas sin aparecer aquí.",
        "🔄",
        60
    ),
    NOBODY_SAW_COMING(
        "NADIE LO VIO VENIR",
        "Incluso las predicciones fallaron por completo.",
        "👀",
        55
    )
}

data class RoundResult(
    val roundKey: String,
    val cycle: Int,
    val roundIndex: Int,
    val questionId: String,
    val questionText: String,
    val authorUid: String = "",
    val totalVotes: Int = 0,
    val eligibleCount: Int = 0,
    val abstentions: Int = 0,
    val counts: Map<String, Int> = emptyMap(),
    val winnerUids: List<String> = emptyList(),
    val specialEvent: SpecialEvent = SpecialEvent.NONE,
    val revealedVotes: Map<String, String> = emptyMap(),
    val predictionHits: Map<String, Boolean> = emptyMap(),
    val reactionCount: Int = 0,
    val dispersionScore: Double = 0.0,
    val durationMs: Long = 0L
) {
    val isTie: Boolean get() = winnerUids.size > 1
    val topCount: Int get() = winnerUids.firstOrNull()?.let { counts[it] ?: 0 } ?: 0
    val topPercentage: Int get() = if (totalVotes > 0) ((topCount * 100f) / totalVotes).toInt() else 0
}

data class ReactionEvent(
    val id: String,
    val uid: String,
    val emoji: String,
    val timestamp: Long,
    val roundKey: String
)

data class RoomMetadata(
    val roomCode: String = "",
    val hostUid: String = "",
    val status: String = "OPEN", // OPEN, CLOSED, FINISHED
    val locked: Boolean = false,
    val createdAt: Long = 0L,
    val schemaVersion: Int = 1
)

data class RoomSnapshot(
    val metadata: RoomMetadata = RoomMetadata(),
    val settings: GameSettings = GameSettings(),
    val players: Map<String, Player> = emptyMap(),
    val gameState: GameState = GameState(),
    val progress: PhaseProgress = PhaseProgress(),
    val currentResult: RoundResult? = null,
    val history: List<RoundResult> = emptyList(),
    val reactions: List<ReactionEvent> = emptyList(),
    val serverTimeOffsetMs: Long = 0L,
    val isConnected: Boolean = true
) {
    val activePlayers: List<Player>
        get() = players.values
            .filter { !it.isKicked && !it.hasLeft }
            .sortedWith(compareByDescending<Player> { it.isHost }.thenBy { it.joinedAt })

    val connectedPlayers: List<Player>
        get() = activePlayers.filter { it.isConnected }

    val estimatedServerNow: Long
        get() = System.currentTimeMillis() + serverTimeOffsetMs
}

enum class AwardType(
    val title: String,
    val emoji: String,
    val tagline: String,
    val colorHex: Long
) {
    USUAL_SUSPECT("EL SOSPECHOSO HABITUAL", "🎯", "Tu nombre salió más veces que el wifi del vecino.", 0xFFF2343F),
    INNOCENT("EL INOCENTE DEL GRUPO", "😇", "Sobreviviste casi sin sospechas esta partida.", 0xFF54C78A),
    DETECTIVE("EL DETECTIVE", "🕵️", "Tu radar social estuvo peligrosamente preciso.", 0xFF4B8DFF),
    CONTRARIAN("EL CONTRERAS", "🙃", "El grupo iba por un lado y tú por otro.", 0xFF8257E5),
    HIVE_MIND("MENTE COLMENA", "🐝", "Pensaste casi igual que la mayoría.", 0xFFFFD43B),
    GHOST("EL FANTASMA", "👻", "Pasaste desapercibido en demasiadas rondas.", 0xFF665E70),
    CHAOS_CREATOR("EL CREADOR DEL CAOS", "🌪️", "Tus preguntas dividieron al grupo entero.", 0xFFFF8A3D),
    DRAMA_KING("EL REY DEL DRAMA", "🔥", "Tus preguntas encendieron todas las reacciones.", 0xFFFF5C93),
    ALMOST_UNANIMOUS_AWARD("EL CASI UNÁNIME", "🚨", "Cuando votaban por ti, no dudaban.", 0xFFC91E32),
    UNPREDICTABLE("EL IMPREDECIBLE", "🎲", "De cero votos a protagonista en un parpadeo.", 0xFF5D35BC),
    FAVORITE_TARGET("EL OBJETIVO FAVORITO", "🧲", "Imán oficial de votos acumulados.", 0xFFD92638),
    WILDCARD("EL COMODÍN", "🃏", "Una presencia imposible de ignorar en la partida.", 0xFF2662CE)
}

data class PlayerAward(
    val type: AwardType,
    val playerUid: String,
    val playerName: String,
    val avatarId: String,
    val statHeadline: String,
    val description: String,
    val available: Boolean = true
)

data class PlayerStatRow(
    val player: Player,
    val timesMostVoted: Int,
    val votesReceived: Int,
    val voteSharePercent: Int,
    val votesCast: Int,
    val questionsCreated: Int,
    val predictionsCorrect: Int,
    val predictionsTotal: Int,
    val ties: Int,
    val streak: Int,
    val roundsWithZeroVotes: Int,
    val majorityMatches: Int,
    val minorityVotes: Int
)

data class GroupStats(
    val totalQuestions: Int,
    val totalVotes: Int,
    val unanimityCount: Int,
    val tieCount: Int,
    val topConsensusQuestion: String?,
    val mostDividedQuestion: String?,
    val mostReactedQuestion: String?,
    val mostVotedPlayerName: String?,
    val durationSeconds: Long,
    val fastestRoundSeconds: Long
)

sealed interface DelataError {
    val title: String
    val message: String

    data object FirebaseNotConfigured : DelataError {
        override val title = "FIREBASE NO CONFIGURADO"
        override val message = "Para jugar online gratis en Spark, agrega google-services.json en app/ o activa el Emulador Local en Ajustes (solo debug)."
    }
    data object NoInternet : DelataError {
        override val title = "PARECE QUE ALGUIEN CORTÓ EL CABLE"
        override val message = "No hay conexión a internet. Intentando reconectar..."
    }
    data object RoomNotFound : DelataError {
        override val title = "SALA NO ENCONTRADA"
        override val message = "Revisa el código de 5 letras. Puede que la sala haya terminado."
    }
    data object RoomFull : DelataError {
        override val title = "SALA LLENA"
        override val message = "Ya no caben más sospechosos en esta partida."
    }
    data object RoomClosed : DelataError {
        override val title = "SALA CERRADA"
        override val message = "La partida ya comenzó o el anfitrión cerró el acceso."
    }
    data object InvalidCode : DelataError {
        override val title = "CÓDIGO INVÁLIDO"
        override val message = "El código debe tener 5 caracteres válidos."
    }
    data object PermissionDenied : DelataError {
        override val title = "ACCESO BLOQUEADO"
        override val message = "No tienes permiso para realizar esta acción."
    }
    data object QuotaExceeded : DelataError {
        override val title = "CUOTA GRATUITA ALCANZADA"
        override val message = "Se alcanzó temporalmente el límite del plan Spark. Intenta más tarde."
    }
    data object Kicked : DelataError {
        override val title = "TE SACARON DE LA SALA"
        override val message = "El anfitrión te retiró de la partida."
    }
    data object HostDisconnected : DelataError {
        override val title = "ANFITRIÓN DESCONECTADO"
        override val message = "Buscando nuevo coordinador para continuar la ronda..."
    }
    data class Unexpected(override val message: String) : DelataError {
        override val title = "ALGO SALIÓ MAL"
    }
}
