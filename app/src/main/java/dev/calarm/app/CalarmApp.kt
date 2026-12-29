package dev.calarm.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import dev.calarm.app.data.repository.CalarmRepository
import dev.calarm.app.service.LiveIslandManager
import dev.calarm.app.service.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class CalarmApp : Application() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var liveIslandManager: LiveIslandManager

    @Inject
    lateinit var repository: CalarmRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        notificationHelper.ensureChannels()
        liveIslandManager.ensureChannel()
        appScope.launch {
            repository.ensureStarterTemplates()
        }
    }
}
