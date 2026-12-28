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
                val effect = when (pattern) {
                    DelataHaptic.TAP ->
                        VibrationEffect.createOneShot(18, 90)
                    DelataHaptic.CONFIRM ->
                        VibrationEffect.createOneShot(38, 175)
                    DelataHaptic.WARNING ->
                        VibrationEffect.createWaveform(longArrayOf(0, 35, 65, 35), intArrayOf(0, 150, 0, 180), -1)
                    DelataHaptic.TICK ->
                        VibrationEffect.createOneShot(16, 70)
                    DelataHaptic.SUSPENSE ->
                        VibrationEffect.createWaveform(longArrayOf(0, 28, 110, 36, 95, 48), intArrayOf(0, 90, 0, 130, 0, 190), -1)
                    DelataHaptic.REVEAL ->
                        VibrationEffect.createWaveform(longArrayOf(0, 65, 40, 110), intArrayOf(0, 220, 0, 255), -1)
                    DelataHaptic.UNANIMITY ->
                        VibrationEffect.createWaveform(longArrayOf(0, 45, 45, 45, 45, 130), intArrayOf(0, 190, 0, 220, 0, 255), -1)
                    DelataHaptic.ERROR ->
                        VibrationEffect.createWaveform(longArrayOf(0, 75, 45, 75), intArrayOf(0, 210, 0, 210), -1)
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
}
