package com.delata.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.delata.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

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

class SoundManager(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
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

    private val loadedIds = ConcurrentHashMap<DelataSound, Int>()
    private val readySet: MutableSet<Int> = ConcurrentHashMap.newKeySet()
    private val lastPlayedMs = mutableMapOf<DelataSound, Long>()

    @Volatile private var released: Boolean = false
    @Volatile var enabled: Boolean = true
    @Volatile var tensionEnabled: Boolean = true
    @Volatile var volume: Float = 0.85f

    private val loadJob: Job

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                readySet.add(sampleId)
            }
        }
        loadJob = scope.launch(Dispatchers.IO) {
            DelataSound.entries.forEach { sound ->
                if (released || !isActive) return@launch
                runCatching {
                    val id = soundPool.load(appContext, sound.resId, 1)
                    if (id > 0) {
                        loadedIds[sound] = id
                    }
                }
            }
        }
    }

    fun play(sound: DelataSound) {
        if (released || !enabled) return
        if (sound.isTension && !tensionEnabled) return

        val id = loadedIds[sound] ?: return
        if (id !in readySet) return

        val now = System.currentTimeMillis()
        val shouldPlay = synchronized(lastPlayedMs) {
            val prev = lastPlayedMs[sound] ?: 0L
            // Prevent overlapping sound spam (min 45ms between identical effects)
            if (now - prev < 45L) {
                false
            } else {
                lastPlayedMs[sound] = now
                true
            }
        }
        if (!shouldPlay) return

        val v = volume.coerceIn(0f, 1f)
        runCatching { soundPool.play(id, v, v, 1, 0, 1f) }
    }

    fun autoPause() {
        if (released) return
        runCatching { soundPool.autoPause() }
    }

    fun autoResume() {
        if (released) return
        runCatching { soundPool.autoResume() }
    }

    fun release() {
        released = true
        loadJob.cancel()
        runCatching { soundPool.release() }
    }
}
