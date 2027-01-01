package com.delata.presentation

import com.delata.audio.DelataSound
import com.delata.audio.SoundManager
import com.delata.haptics.DelataHaptic
import com.delata.haptics.HapticManager

interface FeedbackController {
    fun applyPreferences(
        soundEnabled: Boolean,
        tensionSoundEnabled: Boolean,
        soundVolume: Float,
        hapticsEnabled: Boolean
    )

    fun setForeground(inForeground: Boolean)
    fun playSound(sound: DelataSound)
    fun triggerHaptic(haptic: DelataHaptic)
}

class AndroidFeedbackController(
    private val soundManager: SoundManager,
    private val hapticManager: HapticManager
) : FeedbackController {

    @Volatile
    private var isForeground: Boolean = true

    override fun applyPreferences(
        soundEnabled: Boolean,
        tensionSoundEnabled: Boolean,
        soundVolume: Float,
        hapticsEnabled: Boolean
    ) {
        soundManager.enabled = soundEnabled
        soundManager.tensionEnabled = tensionSoundEnabled
        soundManager.volume = soundVolume
        hapticManager.enabled = hapticsEnabled
    }

    override fun setForeground(inForeground: Boolean) {
        isForeground = inForeground
        if (inForeground) {
            soundManager.autoResume()
        } else {
            soundManager.autoPause()
        }
    }

    override fun playSound(sound: DelataSound) {
        if (!isForeground) return
        soundManager.play(sound)
    }

    override fun triggerHaptic(haptic: DelataHaptic) {
        if (!isForeground) return
        hapticManager.trigger(haptic)
    }
}
