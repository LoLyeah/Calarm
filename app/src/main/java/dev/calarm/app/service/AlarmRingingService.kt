package dev.calarm.app.service

import android.app.AlarmManager
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.data.repository.CalarmRepository
import dev.calarm.app.domain.model.ActiveAlertState
import dev.calarm.app.domain.model.EffectiveAlertPolicy
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.policy.AlertEscalationCurve
import dev.calarm.app.domain.policy.SafetyNetStateMachine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmRingingService : Service() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var liveIslandManager: LiveIslandManager

    @Inject
    lateinit var audioController: AlertAudioController

    @Inject
    lateinit var vibrationController: AlertVibrationController

    @Inject
    lateinit var repository: CalarmRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var outputStartJob: Job? = null
    private var escalationJob: Job? = null
    private var ringCycleTimeoutJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var isInForeground: Boolean = false

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        notificationHelper.ensureChannels()

        if (intent?.action == ACTION_STOP) {
            ensureForegroundIfNeeded()
            stopEverythingAndSelf()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_SET_GESTURE_DUCKING) {
            val paused = intent.getBooleanExtra(EXTRA_DUCK_PAUSED, false)
            if (_activeAlertState.value == null) {
                ensureForegroundIfNeeded()
                stopEverythingAndSelf()
            } else {
                applyGestureVibrationDucking(paused)
            }
            return START_NOT_STICKY
        }

        val payload = intent?.let { AlarmTriggerPayload.fromIntent(it) }
        if (payload == null) {
            ensureForegroundIfNeeded()
            stopEverythingAndSelf()
            return START_NOT_STICKY
        }

        val policy = payload.resolvedPolicy
        if (!policy.usesForegroundService) {
            ensureForegroundIfNeeded()
            notificationHelper.postLowPriorityNotification(payload)
            stopEverythingAndSelf()
            return START_NOT_STICKY
        }

        val currentState = _activeAlertState.value
        if (currentState != null && !SafetyNetStateMachine.shouldPreemptActiveAlert(currentState.tier, policy.tier)) {
            notificationHelper.postSecondaryQueuedAlertNotification(payload)
            return START_NOT_STICKY
        }

        startAlertSession(payload, policy)
        return START_NOT_STICKY
    }

    private fun startAlertSession(
        payload: AlarmTriggerPayload,
        policy: EffectiveAlertPolicy
    ) {
        cancelTrackedJobs()
        vibrationController.stop()

        acquireWakeLock(policy)
        val initialState = buildInitialAlertState(payload, policy)
        val notification = notificationHelper.buildRingingNotification(payload, initialState)
        startForegroundForPolicy(notification, policy)

        notificationHelper.cancelNotification(payload.upcomingNotificationId)
        notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
        liveIslandManager.clearCapsule()

        _activeAlarm.value = payload
        _activeAlertState.value = initialState

        outputStartJob = scope.launch {
            audioController.stopAndRestoreVolume()
            if (!isActive || _activeAlertState.value?.instanceKey != payload.instanceKey) return@launch
            beginActiveOutput(payload, policy)
        }
    }

    private fun beginActiveOutput(
        payload: AlarmTriggerPayload,
        policy: EffectiveAlertPolicy
    ) {
        val inCall = audioController.isInActivePhoneCall()
        val (curVol, maxVol) = audioController.getAlarmStreamVolumeState()
        val vhConfig = policy.veryHighConfig

        val initialSample = if (policy.tier == PriorityTier.VERY_HIGH && vhConfig != null) {
            AlertEscalationCurve.evaluateVeryHigh(
                elapsedSeconds = 0,
                config = vhConfig,
                currentStreamVolume = curVol,
                maxStreamVolume = maxVol,
                isRetrigger = payload.isSafetyNetRetrigger,
                activePhoneCall = inCall
            )
        } else {
            null
        }

        var audioStarted = false
        if (policy.playAlarmAudio) {
            val initialGain = when {
                initialSample != null -> initialSample.audioGain
                else -> AlertEscalationCurve.evaluateHighCrescendo(
                    elapsedSeconds = 0,
                    crescendoEnabled = policy.crescendoEnabled,
                    activePhoneCall = inCall
                )
            }
            audioStarted = audioController.startLoopingAlarm(payload.ringtoneUri, initialGain)
        }

        if (policy.persistentVibration) {
            val escalateVib = policy.tier == PriorityTier.VERY_HIGH &&
                (vhConfig?.escalateVibrationCadence == true)
            vibrationController.start(
                pattern = policy.vibrationPattern,
                stage = initialSample?.stage ?: 0,
                escalateCadence = escalateVib,
                repeat = true,
                scope = scope
            )
        }

        _activeAlertState.value = _activeAlertState.value?.copy(
            escalationStage = initialSample?.stage ?: 0,
            escalationProgress = initialSample?.stageProgress ?: 0f,
            secondsUntilNextStage = initialSample?.secondsUntilNextStage,
            isAudioActive = audioStarted,
            isVibrationActive = vibrationController.isVibrating,
            isVibrationDuckedForGesture = vibrationController.isDuckedForGesture,
            streamVolumeBoosted = audioController.streamVolumeBoosted
        )

        escalationJob = scope.launch {
            var elapsed = 0
            while (isActive && _activeAlertState.value?.instanceKey == payload.instanceKey) {
                delay(1_000L)
                elapsed++
                stepEscalation(payload, policy, elapsed)
            }
        }

        val timeoutMinutes = policy.ringCycleTimeoutMinutes.coerceAtLeast(1)
        ringCycleTimeoutJob = scope.launch {
            delay(timeoutMinutes * 60_000L)
            if (!isActive || _activeAlertState.value?.instanceKey != payload.instanceKey) return@launch
            if (policy.tier == PriorityTier.VERY_HIGH && policy.safetyNetEnabled) {
                runCatching {
                    repository.handleSafetyNetRingCycleTimeout(payload)
                }
            }
            stopEverythingAndSelf()
        }
    }

    private suspend fun stepEscalation(
        payload: AlarmTriggerPayload,
        policy: EffectiveAlertPolicy,
        elapsedSeconds: Int
    ) {
        val inCall = audioController.isInActivePhoneCall()
        val vhConfig = policy.veryHighConfig

        if (policy.tier == PriorityTier.VERY_HIGH && vhConfig != null) {
            val (curVol, maxVol) = audioController.getAlarmStreamVolumeState()
            val sample = AlertEscalationCurve.evaluateVeryHigh(
                elapsedSeconds = elapsedSeconds,
                config = vhConfig,
                currentStreamVolume = curVol,
                maxStreamVolume = maxVol,
                isRetrigger = payload.isSafetyNetRetrigger,
                activePhoneCall = inCall
            )

            if (policy.playAlarmAudio) {
                audioController.setGain(sample.audioGain)
                sample.targetStreamVolume?.let { targetVol ->
                    audioController.applyStreamVolumeBoostIfNeeded(targetVol)
                }
            }
            if (policy.persistentVibration && vhConfig.escalateVibrationCadence) {
                vibrationController.updateEscalationStage(sample.stage)
            }

            _activeAlertState.value = _activeAlertState.value?.copy(
                elapsedSeconds = elapsedSeconds,
                escalationStage = sample.stage,
                escalationProgress = sample.stageProgress,
                secondsUntilNextStage = sample.secondsUntilNextStage,
                isAudioActive = audioController.isPlaying,
                isVibrationActive = vibrationController.isVibrating,
                isVibrationDuckedForGesture = vibrationController.isDuckedForGesture,
                streamVolumeBoosted = audioController.streamVolumeBoosted
            )
        } else {
            if (policy.playAlarmAudio && policy.crescendoEnabled) {
                val gain = AlertEscalationCurve.evaluateHighCrescendo(
                    elapsedSeconds = elapsedSeconds,
                    crescendoEnabled = true,
                    activePhoneCall = inCall
                )
                audioController.setGain(gain)
            }
            val progress = if (policy.crescendoEnabled) {
                (elapsedSeconds.toFloat() / AlertEscalationCurve.HIGH_CRESCENDO_DURATION_SECONDS.toFloat())
                    .coerceIn(0f, 1f)
            } else {
                1f
            }
            _activeAlertState.value = _activeAlertState.value?.copy(
                elapsedSeconds = elapsedSeconds,
                escalationProgress = progress,
                isAudioActive = audioController.isPlaying,
                isVibrationActive = vibrationController.isVibrating,
                isVibrationDuckedForGesture = vibrationController.isDuckedForGesture
            )
        }
    }

    internal fun applyGestureVibrationDucking(paused: Boolean) {
        vibrationController.setGestureDucking(paused = paused, scope = scope) { isDucked ->
            _activeAlertState.value = _activeAlertState.value?.copy(
                isVibrationDuckedForGesture = isDucked
            )
        }
    }

    private fun buildInitialAlertState(
        payload: AlarmTriggerPayload,
        policy: EffectiveAlertPolicy
    ): ActiveAlertState = ActiveAlertState(
        instanceKey = payload.instanceKey,
        requestCode = payload.requestCode,
        templateId = payload.templateId,
        templateName = payload.templateName,
        accentColorArgb = payload.accentColorArgb,
        itemId = payload.itemId,
        scheduledDateIso = payload.scheduledDateIso,
        title = payload.title,
        note = payload.note,
        formattedTime = payload.formattedTime,
        tier = policy.tier,
        policy = policy,
        snoozeCountUsed = payload.snoozeCountUsed,
        elapsedSeconds = 0,
        escalationStage = if (payload.isSafetyNetRetrigger) 1 else 0,
        escalationProgress = 0f,
        secondsUntilNextStage = if (policy.tier == PriorityTier.VERY_HIGH && !payload.isSafetyNetRetrigger) {
            policy.veryHighConfig?.escalationDelaySeconds
        } else {
            null
        },
        safetyNetAttempt = payload.safetyNetAttempt,
        isRetrigger = payload.isSafetyNetRetrigger,
        isVibrationActive = policy.persistentVibration,
        isVibrationDuckedForGesture = false,
        isAudioActive = policy.playAlarmAudio,
        streamVolumeBoosted = false,
        startedAtEpochMs = System.currentTimeMillis()
    )

    private fun ensureForegroundIfNeeded() {
        if (isInForeground) return
        val transient = notificationHelper.buildTransientForegroundNotification()
        startForegroundCompat(
            notificationId = NotificationHelper.RINGING_NOTIFICATION_ID,
            notification = transient,
            wantsMediaPlayback = true,
            wantsSystemExempted = false
        )
    }

    private fun startForegroundForPolicy(
        notification: Notification,
        policy: EffectiveAlertPolicy
    ) {
        val wantsMedia = policy.playAlarmAudio
        val wantsExempt = policy.tier == PriorityTier.MEDIUM ||
            policy.tier == PriorityTier.HIGH ||
            policy.tier == PriorityTier.VERY_HIGH
        startForegroundCompat(
            notificationId = NotificationHelper.RINGING_NOTIFICATION_ID,
            notification = notification,
            wantsMediaPlayback = wantsMedia,
            wantsSystemExempted = wantsExempt
        )
    }

    private fun startForegroundCompat(
        notificationId: Int,
        notification: Notification,
        wantsMediaPlayback: Boolean,
        wantsSystemExempted: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val canExempt = canUseSystemExemptedFgs()
            val fgsType = when {
                wantsMediaPlayback && wantsSystemExempted && canExempt ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
                !wantsMediaPlayback && canExempt ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
                else ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            }
            startForeground(notificationId, notification, fgsType)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(notificationId, notification)
        }
        isInForeground = true
    }

    private fun canUseSystemExemptedFgs(): Boolean {
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            runCatching { getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true }
                .getOrDefault(false)
        val batteryExempt = runCatching {
            getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(packageName) == true
        }.getOrDefault(false)
        return exactAllowed || batteryExempt
    }

    private fun acquireWakeLock(policy: EffectiveAlertPolicy) {
        releaseWakeLock()
        val pm = getSystemService(PowerManager::class.java) ?: return
        val timeoutMs = ((policy.ringCycleTimeoutMinutes.coerceAtLeast(1) + 2) * 60_000L)
            .coerceAtLeast(16 * 60_000L)
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "calarm:ringing_wakelock"
        ).apply {
            acquire(timeoutMs)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun cancelTrackedJobs() {
        outputStartJob?.cancel()
        outputStartJob = null
        escalationJob?.cancel()
        escalationJob = null
        ringCycleTimeoutJob?.cancel()
        ringCycleTimeoutJob = null
    }

    private fun stopEverythingAndSelf() {
        cancelTrackedJobs()
        vibrationController.stop()
        _activeAlarm.value = null
        _activeAlertState.value = null
        releaseWakeLock()
        scope.launch {
            audioController.stopAndRestoreVolume()
            if (isInForeground) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                isInForeground = false
            }
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        cancelTrackedJobs()
        vibrationController.stop()
        audioController.stopSyncForDestroy()
        _activeAlarm.value = null
        _activeAlertState.value = null
        releaseWakeLock()
        if (isInForeground) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            isInForeground = false
        }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "dev.calarm.app.action.STOP_RINGING"
        const val ACTION_SET_GESTURE_DUCKING = "dev.calarm.app.action.SET_GESTURE_DUCKING"
        const val EXTRA_DUCK_PAUSED = "calarm_duck_paused"

        @Volatile
        private var activeInstance: AlarmRingingService? = null

        private val _activeAlarm = MutableStateFlow<AlarmTriggerPayload?>(null)
        val activeAlarm: StateFlow<AlarmTriggerPayload?> = _activeAlarm.asStateFlow()

        private val _activeAlertState = MutableStateFlow<ActiveAlertState?>(null)
        val activeAlertState: StateFlow<ActiveAlertState?> = _activeAlertState.asStateFlow()

        fun isRunning(): Boolean = _activeAlertState.value != null

        fun setGestureVibrationDucking(paused: Boolean) {
            activeInstance?.applyGestureVibrationDucking(paused)
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, AlarmRingingService::class.java))
            }
        }
    }
}
