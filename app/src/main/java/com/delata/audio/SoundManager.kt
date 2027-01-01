package com.delata.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.delata.R

enum class DelataSound(val resId: Int, val isTension: Boolean = false) {
    TAP(R.raw.sfx_tap),
    CONFIRM(R.raw.sfx_confirm),
    PLAYER_JOIN(R.raw.sfx_player_join),
    CARD_FLIP(R.raw.sfx_card_flip),
    SUBMIT(R.raw.sfx_submit),
    TICK(R.raw.sfx_tick, isTension = true),
    SUSPENSE(R.raw.sfx_suspense, isTension = true),
    VOTE(R.raw.sfx_vote),
    REVEAL(R.raw.sfx_reveal),
    UNANIMITY(R.raw.sfx_unanimity),
    TIE(R.raw.sfx_tie),
    AWARD(R.raw.sfx_award),
    ERROR(R.raw.sfx_error),
    TRANSITION(R.raw.sfx_transition)
}

class SoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val loadedIds = mutableMapOf<DelataSound, Int>()
    private val readySet = mutableSetOf<Int>()
    private val lastPlayedMs = mutableMapOf<DelataSound, Long>()

    @Volatile var enabled: Boolean = true
    @Volatile var tensionEnabled: Boolean = true
    @Volatile var volume: Float = 0.85f

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                synchronized(readySet) { readySet.add(sampleId) }
            }
        }
        DelataSound.entries.forEach { sound ->
            loadedIds[sound] = soundPool.load(appContext, sound.resId, 1)
        }
    }

    fun play(sound: DelataSound) {
        if (!enabled) return
        if (sound.isTension && !tensionEnabled) return
        val now = System.currentTimeMillis()
        val prev = lastPlayedMs[sound] ?: 0L
        // Prevent overlapping sound spam (min 45ms between identical effects)
        if (now - prev < 45L) return
        lastPlayedMs[sound] = now

        val id = loadedIds[sound] ?: return
        val isReady = synchronized(readySet) { id in readySet }
        if (!isReady) return
        val v = volume.coerceIn(0f, 1f)
        soundPool.play(id, v, v, 1, 0, 1f)
    }

    fun autoPause() {
        soundPool.autoPause()
    }

    fun autoResume() {
        soundPool.autoResume()
    }

    fun release() {
        soundPool.release()
    }
}
