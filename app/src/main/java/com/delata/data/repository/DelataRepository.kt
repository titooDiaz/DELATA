package com.delata.data.repository

import android.content.Context
import com.delata.data.datasource.LocalQuestionCatalog
import com.delata.data.firebase.FirebaseBootstrap
import com.delata.data.firebase.FirebaseErrorMapper
import com.delata.data.firebase.FirebasePaths
import com.delata.domain.game.GameStateMachine
import com.delata.domain.game.QuestionNormalizer
import com.delata.domain.game.RawSubmission
import com.delata.domain.game.ResultCalculator
import com.delata.domain.game.RoomCodeGenerator
import com.delata.domain.model.AuthorVisibility
import com.delata.domain.model.DelataError
import com.delata.domain.model.GameMode
import com.delata.domain.model.GamePhase
import com.delata.domain.model.GamePreset
import com.delata.domain.model.GameSettings
import com.delata.domain.model.GameState
import com.delata.domain.model.IntensityLevel
import com.delata.domain.model.LateJoinMode
import com.delata.domain.model.PhaseProgress
import com.delata.domain.model.Player
import com.delata.domain.model.ReactionEvent
import com.delata.domain.model.RevealStyle
import com.delata.domain.model.RoomMetadata
import com.delata.domain.model.RoomSnapshot
import com.delata.domain.model.RoundResult
import com.delata.domain.model.SpecialEvent
import com.delata.domain.model.VoteVisibility
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

sealed interface RepoResult<out T> {
    data class Ok<T>(val value: T) : RepoResult<T>
    data class Err(val error: DelataError) : RepoResult<Nothing>
}

class DelataRepository(
    private val context: Context,
    private val questionCatalog: LocalQuestionCatalog
) : DelataRoomRepository {
    @Volatile
    private var auth: FirebaseAuth? = null

    @Volatile
    private var database: FirebaseDatabase? = null

    private val lastReactionSentMs = AtomicLong(0L)

    @Volatile
    private var lastQueueBuildKey: String? = null

    @Volatile
    override var isEmulatorActive: Boolean = false
        private set

    override fun isConfigured(useLocalEmulator: Boolean, emulatorHost: String): Boolean {
        return when (val status = FirebaseBootstrap.resolve(context, useLocalEmulator, emulatorHost)) {
            is FirebaseBootstrap.Status.Ready -> {
                auth = status.auth
                database = status.database
                isEmulatorActive = status.isEmulator
                true
            }
            FirebaseBootstrap.Status.NotConfigured -> false
        }
    }

    override fun currentUid(): String? = auth?.currentUser?.uid

    private fun requireReady(useLocalEmulator: Boolean, emulatorHost: String): Pair<FirebaseAuth, FirebaseDatabase>? {
        val status = FirebaseBootstrap.resolve(context, useLocalEmulator, emulatorHost)
        return if (status is FirebaseBootstrap.Status.Ready) {
            auth = status.auth
            database = status.database
            isEmulatorActive = status.isEmulator
            status.auth to status.database
        } else null
    }

    suspend fun ensureAnonymousAuth(
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String> {
        val (fbAuth, _) = requireReady(useLocalEmulator, emulatorHost)
            ?: return RepoResult.Err(DelataError.FirebaseNotConfigured)
        return runCatching {
            val user = fbAuth.currentUser ?: fbAuth.signInAnonymously().await().user
            user?.uid ?: return RepoResult.Err(DelataError.Unexpected("No se obtuvo UID anónimo."))
        }.fold(
            onSuccess = { RepoResult.Ok(it) },
            onFailure = { RepoResult.Err(FirebaseErrorMapper.fromThrowable(it)) }
        )
    }

    override suspend fun createRoom(
        playerName: String,
        avatarId: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String> {
        val authRes = ensureAnonymousAuth(useLocalEmulator, emulatorHost)
        val uid = when (authRes) {
            is RepoResult.Ok -> authRes.value
            is RepoResult.Err -> return authRes
        }
        val db = database ?: return RepoResult.Err(DelataError.FirebaseNotConfigured)
        val cleanName = playerName.trim().take(18).ifBlank { "Jugador" }

        repeat(6) {
            val code = RoomCodeGenerator.generate()
            val metadataRef = db.getReference(FirebasePaths.metadata(code))
            val initialMeta = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "status" to "OPEN",
                "locked" to false,
                "createdAt" to ServerValue.TIMESTAMP,
                "schemaVersion" to 1
            )
            val created = runTransactionSuspend(metadataRef) { data ->
                if (data.value != null) {
                    Transaction.abort()
                } else {
                    data.value = initialMeta
                    Transaction.success(data)
                }
            } != null
            if (created) {
                return runCatching {
                    // Step 1: write settings & host player first so RTDB rules evaluating
                    // root.child('.../players/' + auth.uid).exists() succeed on step 2.
                    val step1 = mapOf<String, Any>(
                        FirebasePaths.settings(code) to GameSettings().toMap(),
                        FirebasePaths.player(code, uid) to mapOf(
                            "uid" to uid,
                            "name" to cleanName,
                            "avatarId" to avatarId,
                            "isHost" to true,
                            "isReady" to true,
                            "isConnected" to true,
                            "isKicked" to false,
                            "hasLeft" to false,
                            "joinedAt" to ServerValue.TIMESTAMP,
                            "lastSeenAt" to ServerValue.TIMESTAMP
                        )
                    )
                    db.reference.updateChildren(step1).await()

                    val step2 = mapOf<String, Any>(
                        FirebasePaths.gameState(code) to GameState(
                            phase = GamePhase.LOBBY,
                            version = 1L,
                            coordinatorUid = uid
                        ).toMap(),
                        FirebasePaths.progress(code) to mapOf("eligibleCount" to 1)
                    )
                    db.reference.updateChildren(step2).await()
                    code
                }.fold(
                    onSuccess = { RepoResult.Ok(it) },
                    onFailure = { RepoResult.Err(FirebaseErrorMapper.fromThrowable(it)) }
                )
            }
        }
        return RepoResult.Err(DelataError.Unexpected("No se pudo generar un código libre. Intenta de nuevo."))
    }

    override suspend fun joinRoom(
        rawCode: String,
        playerName: String,
        avatarId: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String> {
        val code = RoomCodeGenerator.normalize(rawCode)
        if (!RoomCodeGenerator.isValid(code)) {
            return RepoResult.Err(DelataError.InvalidCode)
        }
        val authRes = ensureAnonymousAuth(useLocalEmulator, emulatorHost)
        val uid = when (authRes) {
            is RepoResult.Ok -> authRes.value
            is RepoResult.Err -> return authRes
        }
        val db = database ?: return RepoResult.Err(DelataError.FirebaseNotConfigured)

        return try {
            val publicSnap = try {
                db.getReference(FirebasePaths.publicRoot(code)).get().await()
            } catch (t: Throwable) {
                val mapped = FirebaseErrorMapper.fromThrowable(t)
                if (mapped is DelataError.PermissionDenied) {
                    val selfSnap = runCatching {
                        db.getReference(FirebasePaths.player(code, uid)).get().await()
                    }.getOrNull()
                    if (selfSnap?.child("isKicked")?.getValue(Boolean::class.java) == true) {
                        return RepoResult.Err(DelataError.Kicked)
                    }
                }
                throw t
            }
            if (!publicSnap.exists()) return RepoResult.Err(DelataError.RoomNotFound)

            val meta = parseMetadata(publicSnap.child("metadata"))
            val settings = parseSettings(publicSnap.child("settings"))
            val state = parseGameState(publicSnap.child("gameState"))
            val players = parsePlayers(publicSnap.child("players"))
            val existingSelf = players[uid]

            if (existingSelf?.isKicked == true) return RepoResult.Err(DelataError.Kicked)
            if (meta.status != "OPEN") return RepoResult.Err(DelataError.RoomClosed)

            if (existingSelf == null || existingSelf.hasLeft) {
                val activeCount = players.values.count { !it.isKicked && !it.hasLeft }
                if (activeCount >= settings.maxPlayers) return RepoResult.Err(DelataError.RoomFull)
                if (meta.locked) return RepoResult.Err(DelataError.RoomClosed)
                val lateAllowed = when (settings.lateJoinMode) {
                    LateJoinMode.DISABLED -> state.phase == GamePhase.LOBBY || state.phase == GamePhase.CONFIGURING
                    LateJoinMode.BETWEEN_CYCLES -> state.phase == GamePhase.LOBBY || state.phase == GamePhase.CONFIGURING || state.phase == GamePhase.CYCLE_RESULTS
                    LateJoinMode.BETWEEN_ROUNDS -> true
                }
                if (!lateAllowed) return RepoResult.Err(DelataError.RoomClosed)
            }

            // Deduplicate visible player name politely if another active player uses it
            val baseName = playerName.trim().take(18).ifBlank { "Jugador" }
            val taken = players.values
                .filter { !it.isKicked && !it.hasLeft && it.uid != uid }
                .map { it.name.lowercase() }
                .toSet()
            var finalName = baseName
            var suffix = 2
            while (finalName.lowercase() in taken && suffix < 20) {
                finalName = "${baseName.take(15)} $suffix"
                suffix++
            }

            val playerPayload = mapOf(
                "uid" to uid,
                "name" to finalName,
                "avatarId" to avatarId,
                "isHost" to (existingSelf?.isHost ?: (meta.hostUid == uid)),
                "isReady" to (existingSelf?.isReady ?: true),
                "isConnected" to true,
                "isKicked" to false,
                "hasLeft" to false,
                "joinedAt" to (existingSelf?.joinedAt?.takeIf { it > 0L } ?: ServerValue.TIMESTAMP),
                "lastSeenAt" to ServerValue.TIMESTAMP
            )
            db.getReference(FirebasePaths.player(code, uid)).setValue(playerPayload).await()
            RepoResult.Ok(code)
        } catch (t: Throwable) {
            RepoResult.Err(FirebaseErrorMapper.fromThrowable(t))
        }
    }

    override suspend fun isRoomReconnectable(
        rawCode: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): Boolean {
        val code = RoomCodeGenerator.normalize(rawCode)
        if (!RoomCodeGenerator.isValid(code)) return false
        val authRes = ensureAnonymousAuth(useLocalEmulator, emulatorHost)
        val uid = (authRes as? RepoResult.Ok)?.value ?: return false
        val db = database ?: return false
        return runCatching {
            val selfSnap = db.getReference(FirebasePaths.player(code, uid)).get().await()
            if (!selfSnap.exists()) return@runCatching false
            if (selfSnap.child("isKicked").getValue(Boolean::class.java) == true) return@runCatching false
            if (selfSnap.child("hasLeft").getValue(Boolean::class.java) == true) return@runCatching false

            val metaSnap = db.getReference(FirebasePaths.metadata(code)).get().await()
            if (!metaSnap.exists()) return@runCatching false
            parseMetadata(metaSnap).status == "OPEN"
        }.getOrDefault(false)
    }

    override suspend fun reconnectRoom(
        rawCode: String,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): RepoResult<String> {
        val code = RoomCodeGenerator.normalize(rawCode)
        if (!RoomCodeGenerator.isValid(code)) {
            return RepoResult.Err(DelataError.InvalidCode)
        }
        val authRes = ensureAnonymousAuth(useLocalEmulator, emulatorHost)
        val uid = when (authRes) {
            is RepoResult.Ok -> authRes.value
            is RepoResult.Err -> return authRes
        }
        val db = database ?: return RepoResult.Err(DelataError.FirebaseNotConfigured)

        return try {
            val selfSnap = db.getReference(FirebasePaths.player(code, uid)).get().await()
            if (!selfSnap.exists()) return RepoResult.Err(DelataError.RoomNotFound)
            if (selfSnap.child("isKicked").getValue(Boolean::class.java) == true) {
                return RepoResult.Err(DelataError.Kicked)
            }
            if (selfSnap.child("hasLeft").getValue(Boolean::class.java) == true) {
                return RepoResult.Err(DelataError.RoomClosed)
            }

            val metaSnap = db.getReference(FirebasePaths.metadata(code)).get().await()
            if (!metaSnap.exists()) return RepoResult.Err(DelataError.RoomNotFound)
            if (parseMetadata(metaSnap).status != "OPEN") {
                return RepoResult.Err(DelataError.RoomClosed)
            }

            val updates = mapOf<String, Any>(
                "${FirebasePaths.player(code, uid)}/isConnected" to true,
                "${FirebasePaths.player(code, uid)}/lastSeenAt" to ServerValue.TIMESTAMP
            )
            db.reference.updateChildren(updates).await()
            RepoResult.Ok(code)
        } catch (t: Throwable) {
            RepoResult.Err(FirebaseErrorMapper.fromThrowable(t))
        }
    }

    override suspend fun fetchMyRoundChoices(code: String, roundKey: String): PlayerRoundChoices {
        val db = database ?: return PlayerRoundChoices()
        val uid = auth?.currentUser?.uid ?: return PlayerRoundChoices()
        val vote = runCatching {
            db.getReference(FirebasePaths.playerVote(code, roundKey, uid)).get().await()
                .child("targetUid").getValue(String::class.java)
        }.getOrNull()
        val prediction = runCatching {
            db.getReference(FirebasePaths.playerPrediction(code, roundKey, uid)).get().await()
                .child("targetUid").getValue(String::class.java)
        }.getOrNull()
        return PlayerRoundChoices(
            voteTargetUid = vote,
            predictionTargetUid = prediction
        )
    }

    /**
     * Observes granular subnodes under `/rooms/{code}/public` + `.info/connected` + `.info/serverTimeOffset`
     * (never listening to global `/rooms` or monolith `public/` to minimize Spark download quota).
     */
    override fun observeRoom(code: String): Flow<RoomSnapshot> = callbackFlow {
        val db = database ?: run {
            close()
            return@callbackFlow
        }
        val uid = auth?.currentUser?.uid
        val isClosed = AtomicBoolean(false)

        var latestMetadata = RoomMetadata(roomCode = code)
        var latestSettings = GameSettings()
        var latestPlayers: Map<String, Player> = emptyMap()
        var latestGameState = GameState()
        var latestProgress = PhaseProgress()
        var latestCurrentResult: RoundResult? = null
        val historyMap = linkedMapOf<String, RoundResult>()
        var latestReactions: List<ReactionEvent> = emptyList()
        var offsetMs = 0L
        var connected = true

        var hasMetadata = false
        var hasPlayers = false
        var hasGameState = false

        fun buildSnapshot(): RoomSnapshot = RoomSnapshot(
            metadata = latestMetadata,
            settings = latestSettings,
            players = latestPlayers,
            gameState = latestGameState,
            progress = latestProgress,
            currentResult = latestCurrentResult,
            history = historyMap.values.sortedWith(compareBy({ it.cycle }, { it.roundIndex })),
            reactions = latestReactions,
            serverTimeOffsetMs = offsetMs,
            isConnected = connected
        )

        fun emitNow(force: Boolean = false) {
            if (isClosed.get()) return
            if (!force && (!hasMetadata || !hasPlayers || !hasGameState)) return
            trySend(buildSnapshot())
        }

        val metadataRef = db.getReference(FirebasePaths.metadata(code))
        val settingsRef = db.getReference(FirebasePaths.settings(code))
        val playersRef = db.getReference(FirebasePaths.players(code))
        val gameStateRef = db.getReference(FirebasePaths.gameState(code))
        val progressRef = db.getReference(FirebasePaths.progress(code))
        val currentResultRef = db.getReference(FirebasePaths.currentResult(code))
        val historyRef = db.getReference(FirebasePaths.history(code))
        val reactionsQuery = db.getReference(FirebasePaths.reactions(code))
            .orderByChild("timestamp")
            .limitToLast(16)
        val connectedRef = db.getReference(FirebasePaths.INFO_CONNECTED)
        val offsetRef = db.getReference(FirebasePaths.INFO_SERVER_TIME_OFFSET)

        val metadataListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    latestMetadata = RoomMetadata(roomCode = code, status = "DELETED")
                    hasMetadata = true
                    emitNow(force = true)
                    return
                }
                latestMetadata = parseMetadata(snapshot)
                hasMetadata = true
                emitNow()
            }

            override fun onCancelled(error: DatabaseError) {
                if (error.code == DatabaseError.PERMISSION_DENIED && uid != null) {
                    db.getReference(FirebasePaths.player(code, uid)).get()
                        .addOnSuccessListener { selfSnap ->
                            if (isClosed.get()) return@addOnSuccessListener
                            if (selfSnap.child("isKicked").getValue(Boolean::class.java) == true) {
                                val kickedPlayer = Player(
                                    uid = uid,
                                    name = selfSnap.child("name").getValue(String::class.java) ?: "Jugador",
                                    avatarId = selfSnap.child("avatarId").getValue(String::class.java) ?: "fox",
                                    isKicked = true
                                )
                                latestPlayers = latestPlayers + (uid to kickedPlayer)
                                emitNow(force = true)
                            } else {
                                connected = false
                                emitNow(force = true)
                            }
                        }
                        .addOnFailureListener {
                            connected = false
                            emitNow(force = true)
                        }
                } else {
                    connected = false
                    emitNow(force = true)
                }
            }
        }

        val settingsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    latestSettings = parseSettings(snapshot)
                    emitNow()
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val playersListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                latestPlayers = parsePlayers(snapshot)
                hasPlayers = true
                val self = if (uid != null) latestPlayers[uid] else null
                emitNow(force = self?.isKicked == true)
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val gameStateListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    latestGameState = parseGameState(snapshot)
                    hasGameState = true
                    emitNow()
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val progressListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                latestProgress = parseProgress(snapshot)
                emitNow()
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val currentResultListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                latestCurrentResult = if (snapshot.exists()) parseResult(snapshot) else null
                emitNow()
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val historyListener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val parsed = parseResult(snapshot) ?: return
                historyMap[parsed.roundKey] = parsed
                emitNow()
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                val parsed = parseResult(snapshot) ?: return
                historyMap[parsed.roundKey] = parsed
                emitNow()
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
                val key = snapshot.key ?: return
                if (historyMap.remove(key) != null) emitNow()
            }

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {}
        }

        val reactionsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                latestReactions = snapshot.children.mapNotNull { parseReaction(it) }
                    .sortedBy { it.timestamp }
                    .takeLast(16)
                emitNow()
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val connectedListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isClosed.get()) return
                connected = snapshot.getValue(Boolean::class.java) ?: false
                if (connected && uid != null) {
                    val self = latestPlayers[uid]
                    if (self?.isKicked == true || self?.hasLeft == true) {
                        emitNow()
                        return
                    }
                    val presenceRef = db.getReference(FirebasePaths.presence(code, uid))
                    val playerConnRef = db.getReference("${FirebasePaths.player(code, uid)}/isConnected")
                    val playerSeenRef = db.getReference("${FirebasePaths.player(code, uid)}/lastSeenAt")

                    presenceRef.onDisconnect().setValue(
                        mapOf("state" to "offline", "lastChanged" to ServerValue.TIMESTAMP)
                    ).addOnCompleteListener {
                        if (isClosed.get()) return@addOnCompleteListener
                        val currentSelf = latestPlayers[uid]
                        if (currentSelf?.isKicked == true || currentSelf?.hasLeft == true) return@addOnCompleteListener
                        presenceRef.setValue(mapOf("state" to "online", "lastChanged" to ServerValue.TIMESTAMP))
                    }
                    playerConnRef.onDisconnect().setValue(false).addOnCompleteListener {
                        if (isClosed.get()) return@addOnCompleteListener
                        val currentSelf = latestPlayers[uid]
                        if (currentSelf?.isKicked == true || currentSelf?.hasLeft == true) return@addOnCompleteListener
                        playerConnRef.setValue(true)
                        playerSeenRef.setValue(ServerValue.TIMESTAMP)
                    }
                }
                emitNow()
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val offsetListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                offsetMs = snapshot.getValue(Long::class.java) ?: 0L
                emitNow()
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        metadataRef.addValueEventListener(metadataListener)
        settingsRef.addValueEventListener(settingsListener)
        playersRef.addValueEventListener(playersListener)
        gameStateRef.addValueEventListener(gameStateListener)
        progressRef.addValueEventListener(progressListener)
        currentResultRef.addValueEventListener(currentResultListener)
        historyRef.addChildEventListener(historyListener)
        reactionsQuery.addValueEventListener(reactionsListener)
        connectedRef.addValueEventListener(connectedListener)
        offsetRef.addValueEventListener(offsetListener)

        awaitClose {
            isClosed.set(true)
            metadataRef.removeEventListener(metadataListener)
            settingsRef.removeEventListener(settingsListener)
            playersRef.removeEventListener(playersListener)
            gameStateRef.removeEventListener(gameStateListener)
            progressRef.removeEventListener(progressListener)
            currentResultRef.removeEventListener(currentResultListener)
            historyRef.removeEventListener(historyListener)
            reactionsQuery.removeEventListener(reactionsListener)
            connectedRef.removeEventListener(connectedListener)
            offsetRef.removeEventListener(offsetListener)
        }
    }

    override suspend fun setReady(code: String, ready: Boolean) {
        val db = database ?: return
        val uid = auth?.currentUser?.uid ?: return
        runCatching {
            db.getReference("${FirebasePaths.player(code, uid)}/isReady").setValue(ready).await()
        }
    }

    override suspend fun updateSettings(code: String, settings: GameSettings): RepoResult<Unit> {
        val db = database ?: return RepoResult.Err(DelataError.FirebaseNotConfigured)
        return runCatching {
            db.getReference(FirebasePaths.settings(code)).setValue(settings.toMap()).await()
        }.fold(
            onSuccess = { RepoResult.Ok(Unit) },
            onFailure = { RepoResult.Err(FirebaseErrorMapper.fromThrowable(it)) }
        )
    }

    override suspend fun setRoomLocked(code: String, locked: Boolean) {
        val db = database ?: return
        runCatching {
            db.getReference("${FirebasePaths.metadata(code)}/locked").setValue(locked).await()
        }
    }

    override suspend fun kickPlayer(code: String, targetUid: String) {
        val db = database ?: return
        runCatching {
            db.getReference("${FirebasePaths.player(code, targetUid)}/isKicked").setValue(true).await()
            db.getReference("${FirebasePaths.player(code, targetUid)}/isConnected").setValue(false).await()
        }
    }

    override suspend fun transferHost(code: String, currentHostUid: String, newHostUid: String) {
        val db = database ?: return
        runCatching {
            val updates = mapOf<String, Any>(
                "${FirebasePaths.metadata(code)}/hostUid" to newHostUid,
                "${FirebasePaths.player(code, currentHostUid)}/isHost" to false,
                "${FirebasePaths.player(code, newHostUid)}/isHost" to true,
                "${FirebasePaths.gameState(code)}/coordinatorUid" to newHostUid
            )
            db.reference.updateChildren(updates).await()
        }
    }

    override suspend fun reconcileCoordinatorIfHost(code: String, snapshot: RoomSnapshot): Boolean {
        val db = database ?: return false
        val uid = auth?.currentUser?.uid ?: return false
        if (snapshot.metadata.hostUid != uid || snapshot.gameState.coordinatorUid == uid) return false
        return runCatching {
            db.getReference("${FirebasePaths.gameState(code)}/coordinatorUid").setValue(uid).await()
            true
        }.getOrDefault(false)
    }

    /**
     * Automatic host takeover if the current host is marked disconnected,
     * using an atomic transaction on `public/metadata`.
     */
    override suspend fun tryClaimHostIfOffline(code: String, offlineHostUid: String, snapshot: RoomSnapshot): Boolean {
        val db = database ?: return false
        val uid = auth?.currentUser?.uid ?: return false
        val candidate = snapshot.connectedPlayers.minByOrNull { it.joinedAt } ?: return false
        if (candidate.uid != uid) return false
        val metaRef = db.getReference(FirebasePaths.metadata(code))
        val claimed = runTransactionSuspend(metaRef) { data ->
            val currentHost = data.child("hostUid").value as? String
            if (currentHost != offlineHostUid) {
                Transaction.abort()
            } else {
                data.child("hostUid").value = uid
                Transaction.success(data)
            }
        } != null
        if (claimed) {
            runCatching {
                val updates = mapOf<String, Any>(
                    "${FirebasePaths.player(code, offlineHostUid)}/isHost" to false,
                    "${FirebasePaths.player(code, uid)}/isHost" to true,
                    "${FirebasePaths.gameState(code)}/coordinatorUid" to uid
                )
                db.reference.updateChildren(updates).await()
            }
        }
        return claimed
    }

    override suspend fun leaveRoom(code: String, snapshot: RoomSnapshot) {
        val db = database ?: return
        val uid = auth?.currentUser?.uid ?: return
        runCatching {
            val presenceRef = db.getReference(FirebasePaths.presence(code, uid))
            val playerConnRef = db.getReference("${FirebasePaths.player(code, uid)}/isConnected")
            runCatching { presenceRef.onDisconnect().cancel().await() }
            runCatching { playerConnRef.onDisconnect().cancel().await() }

            val others = snapshot.activePlayers.filter { it.uid != uid && it.isConnected }
            if (snapshot.metadata.hostUid == uid && others.isNotEmpty()) {
                val nextHost = others.minByOrNull { it.joinedAt }!!
                transferHost(code, uid, nextHost.uid)
            }
            val updates = mapOf<String, Any>(
                "${FirebasePaths.player(code, uid)}/isConnected" to false,
                "${FirebasePaths.player(code, uid)}/hasLeft" to true,
                "${FirebasePaths.player(code, uid)}/lastSeenAt" to ServerValue.TIMESTAMP,
                FirebasePaths.presence(code, uid) to mapOf(
                    "state" to "offline",
                    "lastChanged" to ServerValue.TIMESTAMP
                )
            )
            db.reference.updateChildren(updates).await()
        }
    }

    override suspend fun finishAndCloseRoom(code: String) {
        val db = database ?: return
        val uid = auth?.currentUser?.uid
        runCatching {
            if (uid != null) {
                runCatching { db.getReference(FirebasePaths.presence(code, uid)).onDisconnect().cancel().await() }
                runCatching { db.getReference("${FirebasePaths.player(code, uid)}/isConnected").onDisconnect().cancel().await() }
            }
            // Step 1: mark room FINISHED and clear reactions so RTDB rules evaluating
            // metadata/status == 'FINISHED' allow purging private/ in step 2.
            val step1 = mapOf<String, Any?>(
                "${FirebasePaths.metadata(code)}/status" to "FINISHED",
                "${FirebasePaths.metadata(code)}/locked" to true,
                "${FirebasePaths.gameState(code)}/phase" to GamePhase.FINISHED.name,
                FirebasePaths.reactions(code) to null
            )
            db.reference.updateChildren(step1).await()

            // Step 2: purge private/ submissions, queue, votes, and predictions.
            db.getReference(FirebasePaths.privateRoot(code)).setValue(null).await()
        }
    }

    override suspend fun resetAnonymousSession(
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): AnonymousSessionResetStatus {
        val resolvedAuth = auth ?: requireReady(useLocalEmulator, emulatorHost)?.first
        val user = resolvedAuth?.currentUser ?: return AnonymousSessionResetStatus.NO_ACTIVE_SESSION
        return try {
            user.delete().await()
            AnonymousSessionResetStatus.DELETED
        } catch (_: Throwable) {
            runCatching { resolvedAuth.signOut() }
            AnonymousSessionResetStatus.SIGNED_OUT_FALLBACK
        }
    }

    override suspend fun submitQuestion(
        code: String,
        cycle: Int,
        questionText: String,
        category: String,
        markDone: Boolean,
        index: Int
    ): RepoResult<Unit> {
        val db = database ?: return RepoResult.Err(DelataError.FirebaseNotConfigured)
        val uid = auth?.currentUser?.uid ?: return RepoResult.Err(DelataError.PermissionDenied)
        if (index !in 0..4) {
            return RepoResult.Err(DelataError.Unexpected("Índice de pregunta inválido."))
        }
        val validation = QuestionNormalizer.validate(questionText)
        if (validation !is QuestionNormalizer.ValidationResult.Valid) {
            return RepoResult.Err(DelataError.Unexpected((validation as QuestionNormalizer.ValidationResult.Invalid).reason))
        }
        val payload = mapOf(
            "id" to "q_${uid.take(6)}_${System.currentTimeMillis()}_$index",
            "authorUid" to uid,
            "text" to validation.fullText,
            "category" to category,
            "createdAt" to ServerValue.TIMESTAMP
        )
        return runCatching {
            val updates = mutableMapOf<String, Any>(
                FirebasePaths.playerSubmission(code, cycle, uid, index) to payload
            )
            if (markDone) {
                updates["${FirebasePaths.progress(code)}/submittedUids/$uid"] = true
            }
            db.reference.updateChildren(updates).await()
        }.fold(
            onSuccess = { RepoResult.Ok(Unit) },
            onFailure = { RepoResult.Err(FirebaseErrorMapper.fromThrowable(it)) }
        )
    }

    override suspend fun passWriting(code: String): RepoResult<Unit> {
        val db = database ?: return RepoResult.Err(DelataError.FirebaseNotConfigured)
        val uid = auth?.currentUser?.uid ?: return RepoResult.Err(DelataError.PermissionDenied)
        return runCatching {
            db.getReference("${FirebasePaths.progress(code)}/submittedUids/$uid").setValue(true).await()
        }.fold(
            onSuccess = { RepoResult.Ok(Unit) },
            onFailure = { RepoResult.Err(FirebaseErrorMapper.fromThrowable(it)) }
        )
    }

    override suspend fun castVote(
        code: String,
        roundKey: String,
        targetUid: String
    ): RepoResult<Unit> {
        val db = database ?: return RepoResult.Err(DelataError.FirebaseNotConfigured)
        val uid = auth?.currentUser?.uid ?: return RepoResult.Err(DelataError.PermissionDenied)
        return runCatching {
            val updates = mapOf<String, Any>(
                FirebasePaths.playerVote(code, roundKey, uid) to mapOf(
                    "targetUid" to targetUid,
                    "votedAt" to ServerValue.TIMESTAMP
                ),
                "${FirebasePaths.progress(code)}/votedUids/$uid" to true
            )
            db.reference.updateChildren(updates).await()
        }.fold(
            onSuccess = { RepoResult.Ok(Unit) },
            onFailure = { RepoResult.Err(FirebaseErrorMapper.fromThrowable(it)) }
        )
    }

    override suspend fun castPrediction(
        code: String,
        roundKey: String,
        targetUid: String
    ): RepoResult<Unit> {
        val db = database ?: return RepoResult.Err(DelataError.FirebaseNotConfigured)
        val uid = auth?.currentUser?.uid ?: return RepoResult.Err(DelataError.PermissionDenied)
        return runCatching {
            val updates = mapOf<String, Any>(
                FirebasePaths.playerPrediction(code, roundKey, uid) to mapOf(
                    "targetUid" to targetUid,
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                "${FirebasePaths.progress(code)}/predictedUids/$uid" to true
            )
            db.reference.updateChildren(updates).await()
        }.fold(
            onSuccess = { RepoResult.Ok(Unit) },
            onFailure = { RepoResult.Err(FirebaseErrorMapper.fromThrowable(it)) }
        )
    }

    override suspend fun sendReaction(code: String, roundKey: String, emoji: String) {
        val now = System.currentTimeMillis()
        while (true) {
            val prev = lastReactionSentMs.get()
            if (now - prev < 550L) return // Rate-limit client writes to protect Spark quota
            if (lastReactionSentMs.compareAndSet(prev, now)) break
        }
        val db = database ?: return
        val uid = auth?.currentUser?.uid ?: return
        val id = "${uid.take(4)}_${now % 1000000}"
        runCatching {
            db.getReference("${FirebasePaths.reactions(code)}/$id").setValue(
                mapOf(
                    "uid" to uid,
                    "emoji" to emoji,
                    "roundKey" to roundKey,
                    "timestamp" to ServerValue.TIMESTAMP
                )
            ).await()
        }
    }

    /**
     * Optimistic transactional state transition to avoid race conditions between devices.
     * Returns the server-committed [GameState] so chained transitions do not wait on listeners.
     */
    override suspend fun transitionPhase(
        code: String,
        snapshot: RoomSnapshot,
        targetPhase: GamePhase,
        resetProgress: Boolean,
        cycleOverride: Int?,
        roundIndexOverride: Int?,
        totalQuestionsOverride: Int?,
        questionId: String?,
        questionText: String?,
        questionAuthorUid: String?,
        questionCategory: String?,
        lastEventType: String?
    ): GameState? {
        val db = database ?: return null
        val uid = auth?.currentUser?.uid ?: return null
        val expectedVersion = snapshot.gameState.version
        val expectedPhase = snapshot.gameState.phase
        val nowMs = snapshot.estimatedServerNow
        val stateRef = db.getReference(FirebasePaths.gameState(code))

        val committedSnap = runTransactionSuspend(stateRef) { data ->
            val currentPhase = GamePhase.fromWire(data.child("phase").value as? String)
            val currentVersion = (data.child("version").value as? Number)?.toLong() ?: 0L
            if (currentVersion != expectedVersion || currentPhase != expectedPhase) {
                return@runTransactionSuspend Transaction.abort()
            }
            if (!GameStateMachine.canTransition(currentPhase, targetPhase)) {
                return@runTransactionSuspend Transaction.abort()
            }
            val currentCycle = (data.child("cycle").value as? Number)?.toInt() ?: 1
            val currentRoundIndex = (data.child("roundIndex").value as? Number)?.toInt() ?: 0
            val currentState = GameState(
                phase = currentPhase,
                version = currentVersion,
                cycle = currentCycle,
                roundIndex = currentRoundIndex,
                totalQuestionsInCycle = (data.child("totalQuestionsInCycle").value as? Number)?.toInt() ?: 0,
                phaseStartedAt = (data.child("phaseStartedAt").value as? Number)?.toLong() ?: 0L,
                phaseEndsAt = (data.child("phaseEndsAt").value as? Number)?.toLong() ?: 0L,
                activeQuestionId = data.child("activeQuestionId").value as? String ?: "",
                activeQuestionText = data.child("activeQuestionText").value as? String ?: "",
                activeQuestionAuthorUid = data.child("activeQuestionAuthorUid").value as? String ?: "",
                activeQuestionCategory = data.child("activeQuestionCategory").value as? String ?: "",
                coordinatorUid = data.child("coordinatorUid").value as? String ?: "",
                lastEventType = data.child("lastEventType").value as? String ?: "",
                activeRoundKey = data.child("activeRoundKey").value as? String ?: "c${currentCycle}_r${currentRoundIndex}"
            )
            val nextCoordinatorUid = if (snapshot.metadata.hostUid == uid) {
                uid
            } else {
                currentState.coordinatorUid.ifBlank { snapshot.metadata.hostUid }
            }
            val next = GameStateMachine.buildTransition(
                current = currentState,
                expectedVersion = expectedVersion,
                target = targetPhase,
                settings = snapshot.settings,
                nowMs = nowMs,
                coordinatorUid = nextCoordinatorUid,
                cycle = cycleOverride ?: currentState.cycle,
                roundIndex = roundIndexOverride ?: currentState.roundIndex,
                totalQuestionsInCycle = totalQuestionsOverride ?: currentState.totalQuestionsInCycle,
                questionId = questionId ?: currentState.activeQuestionId,
                questionText = questionText ?: currentState.activeQuestionText,
                questionAuthorUid = questionAuthorUid ?: currentState.activeQuestionAuthorUid,
                questionCategory = questionCategory ?: currentState.activeQuestionCategory,
                lastEventType = lastEventType ?: currentState.lastEventType
            ) ?: return@runTransactionSuspend Transaction.abort()

            data.value = next.toMap()
            Transaction.success(data)
        } ?: return null

        if (resetProgress) {
            runCatching {
                db.getReference(FirebasePaths.progress(code)).setValue(
                    mapOf("eligibleCount" to snapshot.connectedPlayers.size.coerceAtLeast(1))
                ).await()
            }
        }
        return parseGameState(committedSnap)
    }

    /**
     * Coordinator builds the deterministic question queue for [cycle] from private submissions
     * (or local catalog when empty / AUTOMATIC mode), stores it under `private/questionQueue`,
     * and moves into `PRESENTING` with the first question.
     * Idempotent by `(cycle, version)` and existing `questionQueue/{cycle}`.
     */
    override suspend fun buildQueueAndPresentFirst(code: String, snapshot: RoomSnapshot): Boolean {
        val db = database ?: return false
        val cycle = snapshot.gameState.cycle
        val buildKey = "$code:$cycle:${snapshot.gameState.version}"
        if (lastQueueBuildKey == buildKey) return false

        val existingQueueSnap = runCatching {
            db.getReference(FirebasePaths.questionQueue(code, cycle)).get().await()
        }.getOrNull()

        val chosen: List<RawSubmission> = if (existingQueueSnap != null && existingQueueSnap.exists() && existingQueueSnap.childrenCount > 0L) {
            existingQueueSnap.children
                .sortedBy { it.key?.toIntOrNull() ?: Int.MAX_VALUE }
                .mapNotNull { child ->
                    val text = child.child("text").getValue(String::class.java) ?: return@mapNotNull null
                    val id = child.child("id").getValue(String::class.java) ?: child.key.orEmpty()
                    val authorUid = child.child("authorUid").getValue(String::class.java).orEmpty()
                    val cat = child.child("category").getValue(String::class.java) ?: "PERSONALIZADA"
                    RawSubmission(id = id, authorUid = authorUid, text = text, category = cat)
                }
        } else {
            val seed = (code.hashCode().toLong() * 31L) + cycle * 997L + snapshot.gameState.version
            val built: List<RawSubmission> = if (snapshot.settings.gameMode == GameMode.AUTOMATIC) {
                val targetCount = snapshot.activePlayers.size.coerceAtLeast(3) * snapshot.settings.questionsPerPlayer
                questionCatalog.pickUnique(targetCount.coerceAtMost(12), snapshot.settings.intensity, seed = seed).map {
                    RawSubmission(id = it.id, authorUid = "", text = it.text, category = it.category)
                }
            } else {
                val subsSnap = runCatching { db.getReference(FirebasePaths.submissions(code, cycle)).get().await() }.getOrNull()
                val rawList = mutableListOf<RawSubmission>()
                subsSnap?.children?.forEach { uidSnap ->
                    if (uidSnap.hasChild("text")) {
                        // Legacy flat schema fallback: submissions/{cycle}/{uid}
                        val text = uidSnap.child("text").getValue(String::class.java) ?: return@forEach
                        val id = uidSnap.child("id").getValue(String::class.java) ?: uidSnap.key.orEmpty()
                        val authorUid = uidSnap.child("authorUid").getValue(String::class.java) ?: uidSnap.key.orEmpty()
                        val cat = uidSnap.child("category").getValue(String::class.java) ?: "PERSONALIZADA"
                        rawList.add(RawSubmission(id = id, authorUid = authorUid, text = text, category = cat))
                    } else {
                        // Multi-submission schema: submissions/{cycle}/{uid}/{index}
                        val uidKey = uidSnap.key.orEmpty()
                        uidSnap.children
                            .sortedBy { it.key?.toIntOrNull() ?: Int.MAX_VALUE }
                            .forEach { idxSnap ->
                                val text = idxSnap.child("text").getValue(String::class.java) ?: return@forEach
                                val id = idxSnap.child("id").getValue(String::class.java) ?: "${uidKey}_${idxSnap.key.orEmpty()}"
                                val authorUid = idxSnap.child("authorUid").getValue(String::class.java) ?: uidKey
                                val cat = idxSnap.child("category").getValue(String::class.java) ?: "PERSONALIZADA"
                                rawList.add(RawSubmission(id = id, authorUid = authorUid, text = text, category = cat))
                            }
                    }
                }
                val deduped = QuestionNormalizer.deduplicateAndShuffle(rawList, seed)
                if (deduped.isNotEmpty()) {
                    deduped
                } else if (snapshot.settings.autoSuggestions) {
                    val targetCount = snapshot.activePlayers.size.coerceAtLeast(3)
                    questionCatalog.pickUnique(targetCount.coerceAtMost(8), snapshot.settings.intensity, seed = seed).map {
                        RawSubmission(id = it.id, authorUid = "", text = it.text, category = it.category)
                    }
                } else {
                    emptyList()
                }
            }
            if (built.isNotEmpty()) {
                val queueMap = built.mapIndexed { idx, q ->
                    idx.toString() to mapOf(
                        "id" to q.id,
                        "authorUid" to q.authorUid,
                        "text" to q.text,
                        "category" to q.category
                    )
                }.toMap()
                runCatching {
                    db.getReference(FirebasePaths.questionQueue(code, cycle)).setValue(queueMap).await()
                }
            }
            built
        }

        if (chosen.isEmpty()) {
            return transitionPhase(code, snapshot, GamePhase.WRITING, resetProgress = true) != null
        }

        val first = chosen.first()
        val visibleAuthor = if (snapshot.settings.authorVisibility == AuthorVisibility.VISIBLE) first.authorUid else ""
        val nextState = transitionPhase(
            code = code,
            snapshot = snapshot,
            targetPhase = GamePhase.PRESENTING,
            resetProgress = true,
            roundIndexOverride = 0,
            totalQuestionsOverride = chosen.size,
            questionId = first.id,
            questionText = first.text,
            questionAuthorUid = visibleAuthor,
            questionCategory = first.category
        )
        if (nextState != null) {
            lastQueueBuildKey = buildKey
            return true
        }
        return false
    }

    override suspend fun presentNextQuestionOrCycleResults(code: String, snapshot: RoomSnapshot): Boolean {
        val db = database ?: return false
        val state = snapshot.gameState

        // Persist reactionCount for the closing round before purging public/reactions.
        if (state.phase == GamePhase.REVEALING || state.phase == GamePhase.REACTIONS) {
            val rxSnap = runCatching { db.getReference(FirebasePaths.reactions(code)).get().await() }.getOrNull()
            val rxCount = rxSnap?.children?.count {
                it.child("roundKey").getValue(String::class.java) == state.roundKey
            } ?: 0
            if (rxCount > 0) {
                val rxUpdates = mutableMapOf<String, Any>(
                    "${FirebasePaths.historyRound(code, state.roundKey)}/reactionCount" to rxCount
                )
                if (snapshot.currentResult?.roundKey == state.roundKey) {
                    rxUpdates["${FirebasePaths.currentResult(code)}/reactionCount"] = rxCount
                }
                runCatching { db.reference.updateChildren(rxUpdates).await() }
            }
        }

        val nextIdx = state.roundIndex + 1
        val nextState = if (nextIdx >= state.totalQuestionsInCycle) {
            transitionPhase(code, snapshot, GamePhase.CYCLE_RESULTS, resetProgress = false)
        } else {
            val nextSnap = runCatching {
                db.getReference("${FirebasePaths.questionQueue(code, state.cycle)}/$nextIdx").get().await()
            }.getOrNull()
            val text = nextSnap?.child("text")?.getValue(String::class.java)
            if (text.isNullOrBlank()) {
                transitionPhase(code, snapshot, GamePhase.CYCLE_RESULTS, resetProgress = false)
            } else {
                val id = nextSnap.child("id").getValue(String::class.java).orEmpty()
                val rawAuthor = nextSnap.child("authorUid").getValue(String::class.java).orEmpty()
                val cat = nextSnap.child("category").getValue(String::class.java) ?: "PERSONALIZADA"
                val visibleAuthor = if (snapshot.settings.authorVisibility == AuthorVisibility.VISIBLE) rawAuthor else ""
                transitionPhase(
                    code = code,
                    snapshot = snapshot,
                    targetPhase = GamePhase.PRESENTING,
                    resetProgress = true,
                    roundIndexOverride = nextIdx,
                    questionId = id,
                    questionText = text,
                    questionAuthorUid = visibleAuthor,
                    questionCategory = cat
                )
            }
        }

        if (nextState != null) {
            runCatching { db.getReference(FirebasePaths.reactions(code)).setValue(null).await() }
            return true
        }
        return false
    }

    /**
     * Tally private votes & predictions after voting closes, store public `currentResult` + `history/{roundKey}`,
     * and transition to `REVEALING`.
     */
    override suspend fun tallyVotesAndReveal(code: String, snapshot: RoomSnapshot): Boolean {
        val db = database ?: return false
        val state = snapshot.gameState
        val roundKey = state.roundKey
        val eligibleUids = snapshot.activePlayers.map { it.uid }.toSet()

        val votesSnap = runCatching { db.getReference(FirebasePaths.votes(code, roundKey)).get().await() }.getOrNull()
        val predsSnap = runCatching { db.getReference(FirebasePaths.predictions(code, roundKey)).get().await() }.getOrNull()
        val queueItemSnap = runCatching {
            db.getReference("${FirebasePaths.questionQueue(code, state.cycle)}/${state.roundIndex}").get().await()
        }.getOrNull()
        val trueAuthorUid = queueItemSnap?.child("authorUid")?.getValue(String::class.java) ?: state.activeQuestionAuthorUid

        val rawVotes = mutableMapOf<String, String>()
        votesSnap?.children?.forEach { c ->
            val target = c.child("targetUid").getValue(String::class.java) ?: return@forEach
            val voter = c.key ?: return@forEach
            rawVotes[voter] = target
        }

        val rawPreds = mutableMapOf<String, String>()
        predsSnap?.children?.forEach { c ->
            val target = c.child("targetUid").getValue(String::class.java) ?: return@forEach
            val voter = c.key ?: return@forEach
            rawPreds[voter] = target
        }

        val priorAppearances = mutableMapOf<String, Int>()
        snapshot.history.forEach { r ->
            if (r.winnerUids.size == 1) {
                val w = r.winnerUids.first()
                priorAppearances[w] = (priorAppearances[w] ?: 0) + 1
            }
        }
        val durationMs = (snapshot.estimatedServerNow - state.phaseStartedAt).coerceAtLeast(1000L)
        val result = ResultCalculator.calculate(
            roundKey = roundKey,
            cycle = state.cycle,
            roundIndex = state.roundIndex,
            questionId = state.activeQuestionId,
            questionText = state.activeQuestionText,
            authorUid = if (snapshot.settings.authorVisibility == AuthorVisibility.HIDDEN) "" else trueAuthorUid,
            rawVotes = rawVotes,
            rawPredictions = rawPreds,
            eligibleUids = eligibleUids,
            previousResult = snapshot.history.lastOrNull(),
            priorWinnerAppearances = priorAppearances,
            voteVisibility = snapshot.settings.voteVisibility,
            durationMs = durationMs
        )

        val resultMap = result.toMap()
        val updates = mapOf<String, Any>(
            FirebasePaths.currentResult(code) to resultMap,
            FirebasePaths.historyRound(code, roundKey) to resultMap
        )
        runCatching { db.reference.updateChildren(updates).await() }

        return transitionPhase(
            code = code,
            snapshot = snapshot,
            targetPhase = GamePhase.REVEALING,
            lastEventType = result.specialEvent.name
        ) != null
    }

    override suspend fun startNextCycle(code: String, snapshot: RoomSnapshot): Boolean {
        val nextCycle = snapshot.gameState.cycle + 1
        val nextPhase = GameStateMachine.nextPhaseAfterStart(snapshot.settings)
        return transitionPhase(
            code = code,
            snapshot = snapshot,
            targetPhase = nextPhase,
            resetProgress = true,
            cycleOverride = nextCycle,
            roundIndexOverride = 0,
            totalQuestionsOverride = 0,
            questionId = "",
            questionText = "",
            questionAuthorUid = ""
        ) != null
    }

    override suspend fun returnToLobby(code: String, snapshot: RoomSnapshot): Boolean =
        transitionPhase(
            code = code,
            snapshot = snapshot,
            targetPhase = GamePhase.LOBBY,
            resetProgress = true,
            cycleOverride = snapshot.gameState.cycle + 1,
            roundIndexOverride = 0,
            totalQuestionsOverride = 0
        ) != null

    // --- Transaction Helper ---
    private suspend fun runTransactionSuspend(
        ref: com.google.firebase.database.DatabaseReference,
        handler: (MutableData) -> Transaction.Result
    ): DataSnapshot? = suspendCancellableCoroutine { cont ->
        ref.runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result = handler(currentData)
            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                if (cont.isActive) {
                    cont.resume(if (error == null && committed) currentData else null)
                }
            }
        })
    }

    // --- Serialization helpers ---
    private fun GameSettings.toMap(): Map<String, Any> = mapOf(
        "preset" to preset.name,
        "gameMode" to gameMode.name,
        "writingSec" to writingSec,
        "readingSec" to readingSec,
        "votingSec" to votingSec,
        "suspenseSec" to suspenseSec,
        "resultsSec" to resultsSec,
        "questionsPerPlayer" to questionsPerPlayer,
        "maxCycles" to maxCycles,
        "authorVisibility" to authorVisibility.name,
        "voteVisibility" to voteVisibility.name,
        "allowSelfVote" to allowSelfVote,
        "allowVoteChange" to allowVoteChange,
        "allowPassVote" to allowPassVote,
        "lateJoinMode" to lateJoinMode.name,
        "autoSuggestions" to autoSuggestions,
        "predictionsEnabled" to predictionsEnabled,
        "reactionsEnabled" to reactionsEnabled,
        "intensity" to intensity.level,
        "revealStyle" to revealStyle.name,
        "maxPlayers" to maxPlayers,
        "minPlayers" to minPlayers
    )

    private fun GameState.toMap(): Map<String, Any> = mapOf(
        "phase" to phase.name,
        "version" to version,
        "cycle" to cycle,
        "roundIndex" to roundIndex,
        "totalQuestionsInCycle" to totalQuestionsInCycle,
        "phaseStartedAt" to if (phaseStartedAt > 0L) phaseStartedAt else ServerValue.TIMESTAMP,
        "phaseEndsAt" to phaseEndsAt,
        "activeQuestionId" to activeQuestionId,
        "activeQuestionText" to activeQuestionText,
        "activeQuestionAuthorUid" to activeQuestionAuthorUid,
        "activeQuestionCategory" to activeQuestionCategory,
        "coordinatorUid" to coordinatorUid,
        "lastEventType" to lastEventType,
        "activeRoundKey" to roundKey
    )

    private fun RoundResult.toMap(): Map<String, Any> = mapOf(
        "roundKey" to roundKey,
        "cycle" to cycle,
        "roundIndex" to roundIndex,
        "questionId" to questionId,
        "questionText" to questionText,
        "authorUid" to authorUid,
        "totalVotes" to totalVotes,
        "eligibleCount" to eligibleCount,
        "abstentions" to abstentions,
        "counts" to counts,
        "winnerUids" to winnerUids,
        "specialEvent" to specialEvent.name,
        "revealedVotes" to revealedVotes,
        "predictionHits" to predictionHits,
        "reactionCount" to reactionCount,
        "dispersionScore" to dispersionScore,
        "durationMs" to durationMs
    )

    private fun parseMetadata(s: DataSnapshot): RoomMetadata = RoomMetadata(
        roomCode = s.child("roomCode").getValue(String::class.java).orEmpty(),
        hostUid = s.child("hostUid").getValue(String::class.java).orEmpty(),
        status = s.child("status").getValue(String::class.java) ?: "OPEN",
        locked = s.child("locked").getValue(Boolean::class.java) ?: false,
        createdAt = s.child("createdAt").getValue(Long::class.java) ?: 0L,
        schemaVersion = (s.child("schemaVersion").getValue(Long::class.java) ?: 1L).toInt()
    )

    private fun parseSettings(s: DataSnapshot): GameSettings = GameSettings(
        preset = GamePreset.fromWire(s.child("preset").getValue(String::class.java)),
        gameMode = GameMode.fromWire(s.child("gameMode").getValue(String::class.java)),
        writingSec = (s.child("writingSec").getValue(Long::class.java) ?: 30L).toInt(),
        readingSec = (s.child("readingSec").getValue(Long::class.java) ?: 5L).toInt(),
        votingSec = (s.child("votingSec").getValue(Long::class.java) ?: 15L).toInt(),
        suspenseSec = (s.child("suspenseSec").getValue(Long::class.java) ?: 3L).toInt(),
        resultsSec = (s.child("resultsSec").getValue(Long::class.java) ?: 10L).toInt(),
        questionsPerPlayer = (s.child("questionsPerPlayer").getValue(Long::class.java) ?: 1L).toInt(),
        maxCycles = (s.child("maxCycles").getValue(Long::class.java) ?: 3L).toInt(),
        authorVisibility = AuthorVisibility.fromWire(s.child("authorVisibility").getValue(String::class.java)),
        voteVisibility = VoteVisibility.fromWire(s.child("voteVisibility").getValue(String::class.java)),
        allowSelfVote = s.child("allowSelfVote").getValue(Boolean::class.java) ?: false,
        allowVoteChange = s.child("allowVoteChange").getValue(Boolean::class.java) ?: false,
        allowPassVote = s.child("allowPassVote").getValue(Boolean::class.java) ?: true,
        lateJoinMode = LateJoinMode.fromWire(s.child("lateJoinMode").getValue(String::class.java)),
        autoSuggestions = s.child("autoSuggestions").getValue(Boolean::class.java) ?: true,
        predictionsEnabled = s.child("predictionsEnabled").getValue(Boolean::class.java) ?: true,
        reactionsEnabled = s.child("reactionsEnabled").getValue(Boolean::class.java) ?: true,
        intensity = IntensityLevel.fromLevel((s.child("intensity").getValue(Long::class.java) ?: 2L).toInt()),
        revealStyle = RevealStyle.fromWire(s.child("revealStyle").getValue(String::class.java)),
        maxPlayers = (s.child("maxPlayers").getValue(Long::class.java) ?: 10L).toInt(),
        minPlayers = (s.child("minPlayers").getValue(Long::class.java) ?: 3L).toInt()
    )

    private fun parsePlayers(s: DataSnapshot): Map<String, Player> = buildMap {
        s.children.forEach { c ->
            val uid = c.child("uid").getValue(String::class.java) ?: c.key ?: return@forEach
            put(
                uid,
                Player(
                    uid = uid,
                    name = c.child("name").getValue(String::class.java) ?: "Jugador",
                    avatarId = c.child("avatarId").getValue(String::class.java) ?: "fox",
                    isHost = c.child("isHost").getValue(Boolean::class.java) ?: false,
                    isReady = c.child("isReady").getValue(Boolean::class.java) ?: true,
                    isConnected = c.child("isConnected").getValue(Boolean::class.java) ?: true,
                    isKicked = c.child("isKicked").getValue(Boolean::class.java) ?: false,
                    hasLeft = c.child("hasLeft").getValue(Boolean::class.java) ?: false,
                    joinedAt = c.child("joinedAt").getValue(Long::class.java) ?: 0L,
                    lastSeenAt = c.child("lastSeenAt").getValue(Long::class.java) ?: 0L
                )
            )
        }
    }

    private fun parseGameState(s: DataSnapshot): GameState {
        val cycle = (s.child("cycle").getValue(Long::class.java) ?: 1L).toInt()
        val roundIndex = (s.child("roundIndex").getValue(Long::class.java) ?: 0L).toInt()
        val rawRoundKey = s.child("activeRoundKey").getValue(String::class.java).orEmpty()
        return GameState(
            phase = GamePhase.fromWire(s.child("phase").getValue(String::class.java)),
            version = s.child("version").getValue(Long::class.java) ?: 0L,
            cycle = cycle,
            roundIndex = roundIndex,
            totalQuestionsInCycle = (s.child("totalQuestionsInCycle").getValue(Long::class.java) ?: 0L).toInt(),
            phaseStartedAt = s.child("phaseStartedAt").getValue(Long::class.java) ?: 0L,
            phaseEndsAt = s.child("phaseEndsAt").getValue(Long::class.java) ?: 0L,
            activeQuestionId = s.child("activeQuestionId").getValue(String::class.java).orEmpty(),
            activeQuestionText = s.child("activeQuestionText").getValue(String::class.java).orEmpty(),
            activeQuestionAuthorUid = s.child("activeQuestionAuthorUid").getValue(String::class.java).orEmpty(),
            activeQuestionCategory = s.child("activeQuestionCategory").getValue(String::class.java).orEmpty(),
            coordinatorUid = s.child("coordinatorUid").getValue(String::class.java).orEmpty(),
            lastEventType = s.child("lastEventType").getValue(String::class.java).orEmpty(),
            activeRoundKey = rawRoundKey.ifBlank { "c${cycle}_r${roundIndex}" }
        )
    }

    private fun parseProgress(s: DataSnapshot): PhaseProgress = PhaseProgress(
        submittedUids = s.child("submittedUids").children.mapNotNull { it.key }.toSet(),
        votedUids = s.child("votedUids").children.mapNotNull { it.key }.toSet(),
        predictedUids = s.child("predictedUids").children.mapNotNull { it.key }.toSet(),
        eligibleCount = (s.child("eligibleCount").getValue(Long::class.java) ?: 0L).toInt()
    )

    private fun parseResult(s: DataSnapshot): RoundResult? {
        val roundKey = s.child("roundKey").getValue(String::class.java) ?: return null
        val counts = s.child("counts").children.mapNotNull { c ->
            val k = c.key ?: return@mapNotNull null
            k to (c.getValue(Long::class.java) ?: 0L).toInt()
        }.toMap()
        val winners = s.child("winnerUids").children.mapNotNull { it.getValue(String::class.java) }
        val revealed = s.child("revealedVotes").children.mapNotNull { c ->
            val k = c.key ?: return@mapNotNull null
            val v = c.getValue(String::class.java) ?: return@mapNotNull null
            k to v
        }.toMap()
        val preds = s.child("predictionHits").children.mapNotNull { c ->
            val k = c.key ?: return@mapNotNull null
            val v = c.getValue(Boolean::class.java) ?: return@mapNotNull null
            k to v
        }.toMap()
        val eventName = s.child("specialEvent").getValue(String::class.java)
        return RoundResult(
            roundKey = roundKey,
            cycle = (s.child("cycle").getValue(Long::class.java) ?: 1L).toInt(),
            roundIndex = (s.child("roundIndex").getValue(Long::class.java) ?: 0L).toInt(),
            questionId = s.child("questionId").getValue(String::class.java).orEmpty(),
            questionText = s.child("questionText").getValue(String::class.java).orEmpty(),
            authorUid = s.child("authorUid").getValue(String::class.java).orEmpty(),
            totalVotes = (s.child("totalVotes").getValue(Long::class.java) ?: 0L).toInt(),
            eligibleCount = (s.child("eligibleCount").getValue(Long::class.java) ?: 0L).toInt(),
            abstentions = (s.child("abstentions").getValue(Long::class.java) ?: 0L).toInt(),
            counts = counts,
            winnerUids = winners,
            specialEvent = SpecialEvent.entries.firstOrNull { it.name == eventName } ?: SpecialEvent.NONE,
            revealedVotes = revealed,
            predictionHits = preds,
            reactionCount = (s.child("reactionCount").getValue(Long::class.java) ?: 0L).toInt(),
            dispersionScore = s.child("dispersionScore").getValue(Double::class.java) ?: 0.0,
            durationMs = s.child("durationMs").getValue(Long::class.java) ?: 0L
        )
    }

    private fun parseReaction(s: DataSnapshot): ReactionEvent? {
        val id = s.key ?: return null
        val emoji = s.child("emoji").getValue(String::class.java) ?: return null
        return ReactionEvent(
            id = id,
            uid = s.child("uid").getValue(String::class.java).orEmpty(),
            emoji = emoji,
            timestamp = s.child("timestamp").getValue(Long::class.java) ?: 0L,
            roundKey = s.child("roundKey").getValue(String::class.java).orEmpty()
        )
    }
}
