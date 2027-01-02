package dev.calarm.app.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.UserManager
import androidx.core.net.toUri
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.R
import dev.calarm.app.data.prefs.UserPreferencesRepository
import dev.calarm.app.domain.model.AlarmSoundTokens
import dev.calarm.app.domain.policy.AlertEscalationCurve
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlertAudioController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefsRepo: Lazy<UserPreferencesRepository>
) {
    private val audioManager: AudioManager
        get() = context.getSystemService(AudioManager::class.java)

    private val volumeMutex = Mutex()
    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    @Volatile
    private var originalStreamVolume: Int? = null

    @Volatile
    var isPlaying: Boolean = false
        private set

    @Volatile
    var streamVolumeBoosted: Boolean = false
        private set

    fun isInActivePhoneCall(): Boolean {
        val mode = runCatching { audioManager.mode }.getOrDefault(AudioManager.MODE_NORMAL)
        return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    }

    fun getAlarmStreamVolumeState(): Pair<Int, Int> {
        val current = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_ALARM) }.getOrDefault(0)
        val max = runCatching { audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) }.getOrDefault(7).coerceAtLeast(1)
        return current to max
    }

    fun startLoopingAlarm(customUri: String?, initialGain: Float): Boolean {
        stopMediaOnly()
        requestAlarmAudioFocus()

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val effectiveGain = clampGainForCallState(initialGain)
        if (customUri == AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI) {
            val started = startPlayerWithBundledFallback(attrs, effectiveGain)
            isPlaying = started
            return started
        }

        val candidateUris = buildList {
            customUri
                ?.takeIf { it.isNotBlank() && it != AlarmSoundTokens.SYSTEM_DEFAULT_URI }
                ?.let { raw -> runCatching { raw.toUri() }.getOrNull()?.let { add(it) } }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { add(it) }
        }.distinct()

        for (uri in candidateUris) {
            val started = startPlayerWithUri(uri, attrs, effectiveGain)
            if (started) {
                isPlaying = true
                return true
            }
        }

        val fallbackStarted = startPlayerWithBundledFallback(attrs, effectiveGain)
        isPlaying = fallbackStarted
        return fallbackStarted
    }

    fun setGain(gain: Float) {
        val player = mediaPlayer ?: return
        val clamped = clampGainForCallState(gain)
        runCatching { player.setVolume(clamped, clamped) }
    }

    suspend fun applyStreamVolumeBoostIfNeeded(targetVolume: Int): Boolean {
        return volumeMutex.withLock {
            if (isInActivePhoneCall()) return@withLock false
            val (current, max) = getAlarmStreamVolumeState()
            val boundedTarget = targetVolume.coerceIn(1, max)
            if (boundedTarget <= current) return@withLock false

            if (originalStreamVolume == null) {
                originalStreamVolume = current
                runCatching {
                    withContext(Dispatchers.IO + NonCancellable) {
                        deviceProtectedPrefs().edit().putInt(KEY_SAVED_ALARM_STREAM_VOL, current).commit()
                        if (isUserUnlocked()) {
                            prefsRepo.get().setSavedAlarmStreamVolume(current)
                        }
                    }
                }
            }

            val applied = runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, boundedTarget, 0)
                true
            }.getOrDefault(false)

            if (applied) {
                streamVolumeBoosted = true
            }
            applied
        }
    }

    suspend fun stopAndRestoreVolume() {
        volumeMutex.withLock {
            stopMediaOnly()
            abandonAlarmAudioFocus()
            val saved = originalStreamVolume
            originalStreamVolume = null
            streamVolumeBoosted = false
            if (saved != null) {
                restoreStreamVolumeOnOs(saved)
                runCatching {
                    withContext(Dispatchers.IO + NonCancellable) {
                        deviceProtectedPrefs().edit().remove(KEY_SAVED_ALARM_STREAM_VOL).commit()
                        if (isUserUnlocked()) {
                            prefsRepo.get().clearSavedAlarmStreamVolume()
                        }
                    }
                }
            }
        }
    }

    fun stopSyncForDestroy() {
        stopMediaOnly()
        abandonAlarmAudioFocus()
        val saved = originalStreamVolume
        originalStreamVolume = null
        streamVolumeBoosted = false
        if (saved != null) {
            restoreStreamVolumeOnOs(saved)
            runCatching {
                deviceProtectedPrefs().edit().remove(KEY_SAVED_ALARM_STREAM_VOL).commit()
            }
            if (isUserUnlocked()) {
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    runCatching { prefsRepo.get().clearSavedAlarmStreamVolume() }
                }
            }
        }
    }

    suspend fun recoverStrandedStreamVolume() {
        volumeMutex.withLock {
            if (AlarmRingingService.isRunning() || isPlaying || originalStreamVolume != null) {
                return@withLock
            }
            val deSaved = runCatching {
                deviceProtectedPrefs().getInt(KEY_SAVED_ALARM_STREAM_VOL, -1)
            }.getOrDefault(-1)
            val ceSaved = if (isUserUnlocked()) {
                runCatching { prefsRepo.get().getSavedAlarmStreamVolume() }.getOrDefault(-1)
            } else {
                -1
            }
            val stranded = if (deSaved >= 0) deSaved else ceSaved
            if (stranded >= 0) {
                restoreStreamVolumeOnOs(stranded)
            }
            if (deSaved >= 0) {
                runCatching {
                    deviceProtectedPrefs().edit().remove(KEY_SAVED_ALARM_STREAM_VOL).commit()
                }
            }
            if (ceSaved >= 0 && isUserUnlocked()) {
                runCatching { prefsRepo.get().clearSavedAlarmStreamVolume() }
            }
        }
    }

    private fun isUserUnlocked(): Boolean =
        context.getSystemService(UserManager::class.java)?.isUserUnlocked != false

    private fun deviceProtectedPrefs() = context
        .createDeviceProtectedStorageContext()
        .getSharedPreferences(DE_PREFS_NAME, Context.MODE_PRIVATE)

    private fun startPlayerWithUri(
        uri: Uri,
        attrs: AudioAttributes,
        gain: Float
    ): Boolean {
        var player: MediaPlayer? = null
        return runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    setDataSource(uri.path)
                } else {
                    setDataSource(context, uri)
                }
                isLooping = true
                prepare()
                setVolume(gain, gain)
                start()
            }
            mediaPlayer = player
            true
        }.getOrElse {
            runCatching { player?.release() }
            false
        }
    }

    private fun startPlayerWithBundledFallback(
        attrs: AudioAttributes,
        gain: Float
    ): Boolean {
        var player: MediaPlayer? = null
        return runCatching {
            context.resources.openRawResourceFd(R.raw.calarm_fallback_alarm).use { afd ->
                player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    isLooping = true
                    prepare()
                    setVolume(gain, gain)
                    start()
                }
            }
            mediaPlayer = player
            true
        }.getOrElse {
            runCatching { player?.release() }
            false
        }
    }

    private fun clampGainForCallState(gain: Float): Float {
        val base = gain.coerceIn(0.01f, 1.0f)
        return if (isInActivePhoneCall()) {
            base.coerceAtMost(AlertEscalationCurve.ACTIVE_CALL_MAX_GAIN)
        } else {
            base
        }
    }

    private fun requestAlarmAudioFocus() {
        abandonAlarmAudioFocus()
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(attrs)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener { }
            .build()
        audioFocusRequest = request
        runCatching { audioManager.requestAudioFocus(request) }
    }

    private fun abandonAlarmAudioFocus() {
        val req = audioFocusRequest ?: return
        audioFocusRequest = null
        runCatching { audioManager.abandonAudioFocusRequest(req) }
    }

    private fun stopMediaOnly() {
        isPlaying = false
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
    }

    private fun restoreStreamVolumeOnOs(volume: Int) {
        val (_, max) = getAlarmStreamVolumeState()
        val safeVol = volume.coerceIn(0, max)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, safeVol, 0)
        }
    }

    companion object {
        private const val DE_PREFS_NAME = "calarm_de_audio_state"
        private const val KEY_SAVED_ALARM_STREAM_VOL = "saved_alarm_stream_vol"
    }
}
