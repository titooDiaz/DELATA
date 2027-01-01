package com.delata.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class DelataHaptic {
    TAP,
    CONFIRM,
    WARNING,
    TICK,
    SUSPENSE,
    REVEAL,
    UNANIMITY,
    ERROR
}

class HapticManager(context: Context) {
    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile var enabled: Boolean = true

    fun trigger(pattern: DelataHaptic) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val hasAmplitude = vib.hasAmplitudeControl()
                val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    when (pattern) {
                        DelataHaptic.TAP ->
                            VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                        DelataHaptic.TICK ->
                            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                        DelataHaptic.CONFIRM ->
                            VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                        DelataHaptic.WARNING ->
                            waveform(longArrayOf(0, 35, 65, 35), intArrayOf(0, 150, 0, 180), hasAmplitude)
                        DelataHaptic.SUSPENSE ->
                            waveform(longArrayOf(0, 28, 110, 36, 95, 48), intArrayOf(0, 90, 0, 130, 0, 190), hasAmplitude)
                        DelataHaptic.REVEAL ->
                            waveform(longArrayOf(0, 65, 40, 110), intArrayOf(0, 220, 0, 255), hasAmplitude)
                        DelataHaptic.UNANIMITY ->
                            waveform(longArrayOf(0, 45, 45, 45, 45, 130), intArrayOf(0, 190, 0, 220, 0, 255), hasAmplitude)
                        DelataHaptic.ERROR ->
                            waveform(longArrayOf(0, 75, 45, 75), intArrayOf(0, 210, 0, 210), hasAmplitude)
                    }
                } else {
                    when (pattern) {
                        DelataHaptic.TAP ->
                            oneShot(18, 90, hasAmplitude)
                        DelataHaptic.CONFIRM ->
                            oneShot(38, 175, hasAmplitude)
                        DelataHaptic.WARNING ->
                            waveform(longArrayOf(0, 35, 65, 35), intArrayOf(0, 150, 0, 180), hasAmplitude)
                        DelataHaptic.TICK ->
                            oneShot(16, 70, hasAmplitude)
                        DelataHaptic.SUSPENSE ->
                            waveform(longArrayOf(0, 28, 110, 36, 95, 48), intArrayOf(0, 90, 0, 130, 0, 190), hasAmplitude)
                        DelataHaptic.REVEAL ->
                            waveform(longArrayOf(0, 65, 40, 110), intArrayOf(0, 220, 0, 255), hasAmplitude)
                        DelataHaptic.UNANIMITY ->
                            waveform(longArrayOf(0, 45, 45, 45, 45, 130), intArrayOf(0, 190, 0, 220, 0, 255), hasAmplitude)
                        DelataHaptic.ERROR ->
                            waveform(longArrayOf(0, 75, 45, 75), intArrayOf(0, 210, 0, 210), hasAmplitude)
                    }
                }
                vib.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                when (pattern) {
                    DelataHaptic.TAP, DelataHaptic.TICK -> vib.vibrate(18)
                    DelataHaptic.CONFIRM -> vib.vibrate(38)
                    DelataHaptic.WARNING -> vib.vibrate(longArrayOf(0, 35, 65, 35), -1)
                    DelataHaptic.SUSPENSE -> vib.vibrate(longArrayOf(0, 28, 110, 36, 95, 48), -1)
                    DelataHaptic.REVEAL -> vib.vibrate(longArrayOf(0, 65, 40, 110), -1)
                    DelataHaptic.UNANIMITY -> vib.vibrate(longArrayOf(0, 45, 45, 45, 45, 130), -1)
                    DelataHaptic.ERROR -> vib.vibrate(longArrayOf(0, 75, 45, 75), -1)
                }
            }
        }
    }

    private fun oneShot(durationMs: Long, amplitude: Int, hasAmplitude: Boolean): VibrationEffect =
        VibrationEffect.createOneShot(
            durationMs,
            if (hasAmplitude) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
        )

    private fun waveform(timings: LongArray, amplitudes: IntArray, hasAmplitude: Boolean): VibrationEffect =
        if (hasAmplitude) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }
}
