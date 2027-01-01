package com.delata.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.delataDataStore: DataStore<Preferences> by preferencesDataStore(name = "delata_prefs")

data class UserPreferences(
    val playerName: String = "",
    val avatarId: String = "fox",
    val soundEnabled: Boolean = true,
    val tensionSoundEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val hapticsEnabled: Boolean = true,
    val reduceAnimations: Boolean = false,
    val disableParticles: Boolean = false,
    val language: String = "es",
    val useLocalEmulator: Boolean = false,
    val emulatorHost: String = "10.0.2.2",
    val hasSeenHowTo: Boolean = false,
    val lastActiveRoomCode: String? = null
)

interface PreferencesStore {
    val preferences: Flow<UserPreferences>

    suspend fun saveProfile(name: String, avatarId: String)
    suspend fun setSoundEnabled(value: Boolean)
    suspend fun setTensionSoundEnabled(value: Boolean)
    suspend fun setSoundVolume(value: Float)
    suspend fun setHapticsEnabled(value: Boolean)
    suspend fun setReduceAnimations(value: Boolean)
    suspend fun setDisableParticles(value: Boolean)
    suspend fun setUseLocalEmulator(value: Boolean)
    suspend fun setEmulatorHost(host: String)
    suspend fun markHowToSeen()
    suspend fun setLastActiveRoomCode(code: String?)
    suspend fun clearAll()
}

class UserPreferencesRepository(private val context: Context) : PreferencesStore {

    private object Keys {
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val AVATAR_ID = stringPreferencesKey("avatar_id")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val TENSION_SOUND = booleanPreferencesKey("tension_sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        val DISABLE_PARTICLES = booleanPreferencesKey("disable_particles")
        val LANGUAGE = stringPreferencesKey("language")
        val USE_LOCAL_EMULATOR = booleanPreferencesKey("use_local_emulator")
        val EMULATOR_HOST = stringPreferencesKey("emulator_host")
        val HAS_SEEN_HOWTO = booleanPreferencesKey("has_seen_howto")
        val LAST_ACTIVE_ROOM_CODE = stringPreferencesKey("last_active_room_code")
    }

    override val preferences: Flow<UserPreferences> = context.delataDataStore.data.map { prefs ->
        UserPreferences(
            playerName = prefs[Keys.PLAYER_NAME] ?: "",
            avatarId = prefs[Keys.AVATAR_ID] ?: "fox",
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            tensionSoundEnabled = prefs[Keys.TENSION_SOUND] ?: true,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.85f,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            reduceAnimations = prefs[Keys.REDUCE_ANIMATIONS] ?: false,
            disableParticles = prefs[Keys.DISABLE_PARTICLES] ?: false,
            language = prefs[Keys.LANGUAGE] ?: "es",
            useLocalEmulator = prefs[Keys.USE_LOCAL_EMULATOR] ?: false,
            emulatorHost = prefs[Keys.EMULATOR_HOST] ?: "10.0.2.2",
            hasSeenHowTo = prefs[Keys.HAS_SEEN_HOWTO] ?: false,
            lastActiveRoomCode = prefs[Keys.LAST_ACTIVE_ROOM_CODE]
        )
    }

    override suspend fun saveProfile(name: String, avatarId: String) {
        context.delataDataStore.edit {
            it[Keys.PLAYER_NAME] = name.trim().take(18)
            it[Keys.AVATAR_ID] = avatarId
        }
    }

    override suspend fun setSoundEnabled(value: Boolean) {
        context.delataDataStore.edit { it[Keys.SOUND_ENABLED] = value }
    }

    override suspend fun setTensionSoundEnabled(value: Boolean) {
        context.delataDataStore.edit { it[Keys.TENSION_SOUND] = value }
    }

    override suspend fun setSoundVolume(value: Float) {
        context.delataDataStore.edit { it[Keys.SOUND_VOLUME] = value.coerceIn(0f, 1f) }
    }

    override suspend fun setHapticsEnabled(value: Boolean) {
        context.delataDataStore.edit { it[Keys.HAPTICS_ENABLED] = value }
    }

    override suspend fun setReduceAnimations(value: Boolean) {
        context.delataDataStore.edit { it[Keys.REDUCE_ANIMATIONS] = value }
    }

    override suspend fun setDisableParticles(value: Boolean) {
        context.delataDataStore.edit { it[Keys.DISABLE_PARTICLES] = value }
    }

    override suspend fun setUseLocalEmulator(value: Boolean) {
        context.delataDataStore.edit { it[Keys.USE_LOCAL_EMULATOR] = value }
    }

    override suspend fun setEmulatorHost(host: String) {
        context.delataDataStore.edit { it[Keys.EMULATOR_HOST] = host.trim().ifBlank { "10.0.2.2" } }
    }

    override suspend fun markHowToSeen() {
        context.delataDataStore.edit { it[Keys.HAS_SEEN_HOWTO] = true }
    }

    override suspend fun setLastActiveRoomCode(code: String?) {
        context.delataDataStore.edit {
            if (code.isNullOrBlank()) {
                it.remove(Keys.LAST_ACTIVE_ROOM_CODE)
            } else {
                it[Keys.LAST_ACTIVE_ROOM_CODE] = code.trim().uppercase()
            }
        }
    }

    override suspend fun clearAll() {
        context.delataDataStore.edit { it.clear() }
    }
}
