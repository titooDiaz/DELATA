package com.delata.data.repository

import com.delata.domain.model.GamePhase
import com.delata.domain.model.GameSettings
import com.delata.domain.model.GameState
import com.delata.domain.model.RoomSnapshot
import kotlinx.coroutines.flow.Flow

data class PlayerRoundChoices(
    val voteTargetUid: String? = null,
    val predictionTargetUid: String? = null
)

enum class AnonymousSessionResetStatus {
    DELETED,
    SIGNED_OUT_FALLBACK,
    NO_ACTIVE_SESSION
}

interface DelataRoomRepository {
    val isEmulatorActive: Boolean

    fun isConfigured(useLocalEmulator: Boolean, emulatorHost: String): Boolean
    fun currentUid(): String?

    suspend fun createRoom(
        playerName: String,
        avatarId: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String>

    suspend fun joinRoom(
        rawCode: String,
        playerName: String,
        avatarId: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String>

    suspend fun isRoomReconnectable(
        rawCode: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): Boolean

    suspend fun reconnectRoom(
        rawCode: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String>

    fun observeRoom(code: String): Flow<RoomSnapshot>

    suspend fun fetchMyRoundChoices(code: String, roundKey: String): PlayerRoundChoices

    suspend fun setReady(code: String, ready: Boolean)
    suspend fun updateSettings(code: String, settings: GameSettings): RepoResult<Unit>
    suspend fun setRoomLocked(code: String, locked: Boolean)
    suspend fun kickPlayer(code: String, targetUid: String)
    suspend fun transferHost(code: String, currentHostUid: String, newHostUid: String)
    suspend fun reconcileCoordinatorIfHost(code: String, snapshot: RoomSnapshot): Boolean
    suspend fun tryClaimHostIfOffline(code: String, offlineHostUid: String, snapshot: RoomSnapshot): Boolean
    suspend fun leaveRoom(code: String, snapshot: RoomSnapshot)
    suspend fun finishAndCloseRoom(code: String)
    suspend fun resetAnonymousSession(
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): AnonymousSessionResetStatus

    suspend fun submitQuestion(
        code: String,
        cycle: Int,
        questionText: String,
        category: String = "PERSONALIZADA",
        markDone: Boolean = true,
        index: Int = 0
    ): RepoResult<Unit>

    suspend fun passWriting(code: String): RepoResult<Unit>
    suspend fun castVote(code: String, roundKey: String, targetUid: String): RepoResult<Unit>
    suspend fun castPrediction(code: String, roundKey: String, targetUid: String): RepoResult<Unit>
    suspend fun sendReaction(code: String, roundKey: String, emoji: String)

    suspend fun transitionPhase(
        code: String,
        snapshot: RoomSnapshot,
        targetPhase: GamePhase,
        resetProgress: Boolean = false,
        cycleOverride: Int? = null,
        roundIndexOverride: Int? = null,
        totalQuestionsOverride: Int? = null,
        questionId: String? = null,
        questionText: String? = null,
        questionAuthorUid: String? = null,
        questionCategory: String? = null,
        lastEventType: String? = null
    ): GameState?

    suspend fun buildQueueAndPresentFirst(code: String, snapshot: RoomSnapshot): Boolean
    suspend fun presentNextQuestionOrCycleResults(code: String, snapshot: RoomSnapshot): Boolean
    suspend fun tallyVotesAndReveal(code: String, snapshot: RoomSnapshot): Boolean
    suspend fun startNextCycle(code: String, snapshot: RoomSnapshot): Boolean
    suspend fun returnToLobby(code: String, snapshot: RoomSnapshot): Boolean
}
