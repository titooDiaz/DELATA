package com.delata

import android.app.Application
import com.delata.audio.SoundManager
import com.delata.data.datasource.LocalQuestionCatalog
import com.delata.data.repository.DelataRepository
import com.delata.data.repository.UserPreferencesRepository
import com.delata.haptics.HapticManager

class DelataApplication : Application() {
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var questionCatalog: LocalQuestionCatalog
        private set
    lateinit var delataRepository: DelataRepository
        private set
    lateinit var soundManager: SoundManager
        private set
    lateinit var hapticManager: HapticManager
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(this)
        questionCatalog = LocalQuestionCatalog(this)
        delataRepository = DelataRepository(this, questionCatalog)
        soundManager = SoundManager(this)
        hapticManager = HapticManager(this)
    }

    override fun onTerminate() {
        soundManager.release()
        super.onTerminate()
    }
}
