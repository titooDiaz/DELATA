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
    val hasSeenHowTo: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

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
    }

    val preferences: Flow<UserPreferences> = context.delataDataStore.data.map { prefs ->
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
            hasSeenHowTo = prefs[Keys.HAS_SEEN_HOWTO] ?: false
        )
    }

    suspend fun saveProfile(name: String, avatarId: String) {
        context.delataDataStore.edit {
            it[Keys.PLAYER_NAME] = name.trim().take(18)
            it[Keys.AVATAR_ID] = avatarId
        }
    }

    suspend fun setSoundEnabled(value: Boolean) {
        context.delataDataStore.edit { it[Keys.SOUND_ENABLED] = value }
    }

    suspend fun setTensionSoundEnabled(value: Boolean) {
        context.delataDataStore.edit { it[Keys.TENSION_SOUND] = value }
    }

    suspend fun setSoundVolume(value: Float) {
        context.delataDataStore.edit { it[Keys.SOUND_VOLUME] = value.coerceIn(0f, 1f) }
    }

    suspend fun setHapticsEnabled(value: Boolean) {
        context.delataDataStore.edit { it[Keys.HAPTICS_ENABLED] = value }
    }

    suspend fun setReduceAnimations(value: Boolean) {
        context.delataDataStore.edit { it[Keys.REDUCE_ANIMATIONS] = value }
    }

    suspend fun setDisableParticles(value: Boolean) {
        context.delataDataStore.edit { it[Keys.DISABLE_PARTICLES] = value }
    }

    suspend fun setUseLocalEmulator(value: Boolean) {
        context.delataDataStore.edit { it[Keys.USE_LOCAL_EMULATOR] = value }
    }

    suspend fun setEmulatorHost(host: String) {
        context.delataDataStore.edit { it[Keys.EMULATOR_HOST] = host.trim().ifBlank { "10.0.2.2" } }
    }

    suspend fun markHowToSeen() {
        context.delataDataStore.edit { it[Keys.HAS_SEEN_HOWTO] = true }
    }
}
