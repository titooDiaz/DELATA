package com.delata

import android.app.Application
import com.delata.audio.SoundManager
import com.delata.data.datasource.LocalQuestionCatalog
import com.delata.data.repository.DelataRepository
import com.delata.data.repository.UserPreferencesRepository
import com.delata.haptics.HapticManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DelataApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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
        appScope.launch { questionCatalog.preload() }
        delataRepository = DelataRepository(this, questionCatalog)
        soundManager = SoundManager(this, appScope)
        hapticManager = HapticManager(this)
    }

    override fun onTerminate() {
        appScope.cancel()
        soundManager.release()
        super.onTerminate()
    }
}
