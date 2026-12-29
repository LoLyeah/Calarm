package dev.calarm.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.data.repository.CalarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootRescheduleReceiver : BroadcastReceiver() {

    @Inject
    lateinit var directBootSnapshotStore: DirectBootSnapshotStore

    @Inject
    lateinit var repository: Lazy<CalarmRepository>

    @Inject
    lateinit var audioController: Lazy<AlertAudioController>

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ALLOWED_ACTIONS) return

        val userManager = context.getSystemService(UserManager::class.java)
        val isUnlocked = userManager?.isUserUnlocked != false

        if (!isUnlocked || action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            directBootSnapshotStore.rescheduleFromSnapshot(context)
            return
        }

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (action == Intent.ACTION_BOOT_COMPLETED) {
                    runCatching { audioController.get().recoverStrandedStreamVolume() }
                }
                repository.get().rescheduleAll(forceReRegisterAll = true)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

        private val ALLOWED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
    }
}
