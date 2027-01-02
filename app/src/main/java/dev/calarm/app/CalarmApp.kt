package dev.calarm.app

import android.app.Application
import android.os.UserManager
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import dev.calarm.app.data.repository.CalarmRepository
import dev.calarm.app.service.AlertAudioController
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
    lateinit var repository: Lazy<CalarmRepository>

    @Inject
    lateinit var audioController: Lazy<AlertAudioController>

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        notificationHelper.ensureChannels()
        liveIslandManager.ensureChannel()

        val userManager = getSystemService(UserManager::class.java)
        val isUnlocked = userManager?.isUserUnlocked != false
        appScope.launch {
            runCatching { audioController.get().recoverStrandedStreamVolume() }
            if (isUnlocked) {
                runCatching { repository.get().ensureBuiltInPriorityProfiles() }
                runCatching { repository.get().ensureStarterTemplates(reschedule = false) }
                runCatching { repository.get().reconcileRestoredArtifacts() }
                runCatching { repository.get().rescheduleAll(forceReRegisterAll = true) }
            }
        }
    }
}
