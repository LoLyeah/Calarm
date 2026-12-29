package dev.calarm.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.VibrationPattern
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmRingingService : Service() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var liveIslandManager: LiveIslandManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var crescendoJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            stopSelf()
            return START_NOT_STICKY
        }

        val payload = intent?.let { AlarmTriggerPayload.fromIntent(it) }
        if (payload == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        notificationHelper.ensureChannels()
        notificationHelper.cancelNotification(payload.upcomingNotificationId)
        liveIslandManager.clearCapsule()

        if (payload.entryType == EntryType.REMINDER) {
            handleReminderTrigger(payload)
            return START_NOT_STICKY
        }

        // Full Alarm Flow
        stopMediaAndVibration()
        acquireWakeLock()

        val notification = notificationHelper.buildRingingNotification(payload)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.RINGING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NotificationHelper.RINGING_NOTIFICATION_ID, notification)
        }

        _activeAlarm.value = payload

        if (payload.alertMode != AlertMode.VIBRATE_ONLY) {
            startAlarmAudio(payload.ringtoneUri, payload.crescendoEnabled)
        }
        if (payload.alertMode != AlertMode.SOUND_ONLY) {
            startVibration(payload.vibrationPattern, repeat = true)
        }

        // Auto-silence safety timeout after 15 minutes
        scope.launch {
            delay(15 * 60_000L)
            stopEverything()
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun handleReminderTrigger(payload: AlarmTriggerPayload) {
        notificationHelper.postReminderNotification(payload)
        if (payload.alertMode != AlertMode.SOUND_ONLY) {
            startVibration(payload.vibrationPattern, repeat = false)
        }
        if (payload.alertMode != AlertMode.VIBRATE_ONLY) {
            playGentleChime(payload.ringtoneUri)
        }
        scope.launch {
            delay(4_000L)
            stopMediaAndVibration()
            stopSelf()
        }
    }

    private fun startAlarmAudio(customUri: String?, crescendo: Boolean) {
        runCatching {
            val uri = customUri?.let { Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmRingingService, uri)
                isLooping = true
                prepare()
                if (crescendo) {
                    setVolume(0.08f, 0.08f)
                } else {
                    setVolume(1.0f, 1.0f)
                }
                start()
            }
            mediaPlayer = player

            if (crescendo) {
                crescendoJob = scope.launch {
                    val steps = 24
                    for (i in 1..steps) {
                        delay(800L)
                        val vol = (0.08f + 0.92f * (i.toFloat() / steps)).coerceAtMost(1.0f)
                        runCatching { player.setVolume(vol, vol) }
                    }
                }
            }
        }
    }

    private fun playGentleChime(customUri: String?) {
        runCatching {
            val uri = customUri?.let { Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmRingingService, uri)
                isLooping = false
                prepare()
                start()
            }
            mediaPlayer = player
        }
    }

    private fun startVibration(pattern: VibrationPattern, repeat: Boolean) {
        val vibrator = getSystemVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        val repeatIndex = if (repeat) 0 else -1
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(pattern.timings, pattern.amplitudes, repeatIndex)
        } else {
            VibrationEffect.createWaveform(pattern.timings, repeatIndex)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = android.os.VibrationAttributes.Builder()
                .setUsage(android.os.VibrationAttributes.USAGE_ALARM)
                .build()
            vibrator.vibrate(effect, attrs)
        } else {
            @Suppress("DEPRECATION")
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, attrs)
        }
    }

    private fun getSystemVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "calarm:ringing_wakelock"
        ).apply {
            acquire(16 * 60_000L)
        }
    }

    private fun stopMediaAndVibration() {
        crescendoJob?.cancel()
        crescendoJob = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { getSystemVibrator()?.cancel() }
    }

    private fun stopEverything() {
        stopMediaAndVibration()
        _activeAlarm.value = null
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        stopEverything()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "dev.calarm.app.action.STOP_RINGING"

        private val _activeAlarm = MutableStateFlow<AlarmTriggerPayload?>(null)
        val activeAlarm: StateFlow<AlarmTriggerPayload?> = _activeAlarm.asStateFlow()

        fun stop(context: Context) {
            val intent = Intent(context, AlarmRingingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
