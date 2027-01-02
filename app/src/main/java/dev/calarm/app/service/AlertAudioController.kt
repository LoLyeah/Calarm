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
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

internal interface AudioPlatformBridge {
    fun isInActivePhoneCall(): Boolean
    fun getAlarmStreamVolumeState(): Pair<Int, Int>
    fun setAlarmStreamVolume(volume: Int): Boolean
    suspend fun persistSavedStreamVolume(volume: Int)
    suspend fun clearSavedStreamVolume()
    fun clearSavedStreamVolumeSync()
    suspend fun readStrandedStreamVolume(): Int
    fun requestAlarmAudioFocus()
    fun abandonAlarmAudioFocus()
    fun startPlayback(customUri: String?, initialGain: Float, onRuntimeError: () -> Unit): Boolean
    fun startBundledFallback(gain: Float, onRuntimeError: () -> Unit): Boolean
    fun setPlaybackGain(gain: Float)
    fun stopPlayback()
}

internal class AlertAudioSessionCoordinator(
    private val bridge: AudioPlatformBridge
) {
    private val sessionToken = AtomicLong(0L)
    private val volumeLock = Any()
    private val volumeMutex = Mutex()

    @Volatile
    private var originalStreamVolume: Int? = null

    @Volatile
    private var activeGain: Float = 1.0f

    @Volatile
    private var usingBundledFallback: Boolean = false

    @Volatile
    var isPlaying: Boolean = false
        private set

    @Volatile
    var streamVolumeBoosted: Boolean = false
        private set

    fun currentSessionToken(): Long = sessionToken.get()

    fun isInActivePhoneCall(): Boolean = bridge.isInActivePhoneCall()

    fun getAlarmStreamVolumeState(): Pair<Int, Int> = bridge.getAlarmStreamVolumeState()

    fun startLoopingAlarm(customUri: String?, initialGain: Float): Boolean {
        val token = synchronized(volumeLock) {
            val nextToken = sessionToken.incrementAndGet()
            isPlaying = false
            usingBundledFallback = customUri == AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI
            bridge.stopPlayback()
            bridge.requestAlarmAudioFocus()
            nextToken
        }

        val effectiveGain = clampGainForCallState(initialGain)
        activeGain = effectiveGain

        val started = if (customUri == AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI) {
            bridge.startBundledFallback(effectiveGain) { handlePlaybackError(token) }
        } else {
            val primaryStarted = bridge.startPlayback(customUri, effectiveGain) {
                handlePlaybackError(token)
            }
            if (primaryStarted) {
                true
            } else {
                synchronized(volumeLock) {
                    if (sessionToken.get() != token) return false
                    usingBundledFallback = true
                }
                bridge.startBundledFallback(effectiveGain) { handlePlaybackError(token) }
            }
        }

        return synchronized(volumeLock) {
            if (sessionToken.get() != token) {
                bridge.stopPlayback()
                bridge.abandonAlarmAudioFocus()
                isPlaying = false
                false
            } else {
                isPlaying = started
                started
            }
        }
    }

    internal fun handlePlaybackError(token: Long) {
        val shouldTryFallback = synchronized(volumeLock) {
            if (sessionToken.get() != token) return
            if (usingBundledFallback) {
                bridge.stopPlayback()
                isPlaying = false
                return
            }
            usingBundledFallback = true
            bridge.stopPlayback()
            true
        }
        if (!shouldTryFallback) return

        val gain = clampGainForCallState(activeGain)
        val fallbackStarted = bridge.startBundledFallback(gain) { handlePlaybackError(token) }

        synchronized(volumeLock) {
            if (sessionToken.get() != token) {
                bridge.stopPlayback()
                isPlaying = false
            } else {
                isPlaying = fallbackStarted
            }
        }
    }

    fun setGain(gain: Float) {
        val clamped = clampGainForCallState(gain)
        activeGain = clamped
        synchronized(volumeLock) {
            if (!isPlaying) return
            bridge.setPlaybackGain(clamped)
        }
    }

    suspend fun applyStreamVolumeBoostIfNeeded(
        targetVolume: Int,
        expectedSessionToken: Long = sessionToken.get()
    ): Boolean {
        return volumeMutex.withLock {
            if (sessionToken.get() != expectedSessionToken || !isPlaying) return@withLock false
            if (bridge.isInActivePhoneCall()) return@withLock false
            val (current, max) = bridge.getAlarmStreamVolumeState()
            val boundedTarget = targetVolume.coerceIn(1, max)
            if (boundedTarget <= current) return@withLock false

            val shouldPersistBaseline = synchronized(volumeLock) {
                if (sessionToken.get() != expectedSessionToken || !isPlaying) return@withLock false
                if (originalStreamVolume == null) {
                    originalStreamVolume = current
                    true
                } else {
                    false
                }
            }

            if (shouldPersistBaseline) {
                runCatching {
                    withContext(Dispatchers.IO + NonCancellable) {
                        bridge.persistSavedStreamVolume(current)
                    }
                }
            }

            val applied = synchronized(volumeLock) {
                if (sessionToken.get() != expectedSessionToken || !isPlaying) {
                    false
                } else {
                    val boosted = bridge.setAlarmStreamVolume(boundedTarget)
                    if (boosted) {
                        streamVolumeBoosted = true
                    }
                    boosted
                }
            }

            if (!applied && shouldPersistBaseline) {
                val clearedByStop = synchronized(volumeLock) { originalStreamVolume == null }
                if (clearedByStop) {
                    runCatching {
                        withContext(Dispatchers.IO + NonCancellable) {
                            bridge.clearSavedStreamVolume()
                        }
                    }
                }
            }
            applied
        }
    }

    suspend fun stopAndRestoreVolume() {
        val saved = synchronized(volumeLock) {
            sessionToken.incrementAndGet()
            isPlaying = false
            usingBundledFallback = false
            bridge.stopPlayback()
            bridge.abandonAlarmAudioFocus()
            val previous = originalStreamVolume
            originalStreamVolume = null
            streamVolumeBoosted = false
            previous
        }

        if (saved != null) {
            restoreStreamVolumeOnOs(saved)
        }

        volumeMutex.withLock {
            if (saved != null || originalStreamVolume == null) {
                runCatching {
                    withContext(Dispatchers.IO + NonCancellable) {
                        bridge.clearSavedStreamVolume()
                    }
                }
            }
        }
    }

    fun stopSyncForDestroy() {
        val saved = synchronized(volumeLock) {
            sessionToken.incrementAndGet()
            isPlaying = false
            usingBundledFallback = false
            bridge.stopPlayback()
            bridge.abandonAlarmAudioFocus()
            val previous = originalStreamVolume
            originalStreamVolume = null
            streamVolumeBoosted = false
            previous
        }

        if (saved != null) {
            restoreStreamVolumeOnOs(saved)
            bridge.clearSavedStreamVolumeSync()
        }
    }

    suspend fun recoverStrandedStreamVolume(isServiceRunning: Boolean) {
        volumeMutex.withLock {
            if (isServiceRunning || isPlaying || originalStreamVolume != null) {
                return@withLock
            }
            val stranded = runCatching { bridge.readStrandedStreamVolume() }.getOrDefault(-1)
            if (stranded >= 0) {
                restoreStreamVolumeOnOs(stranded)
                runCatching { bridge.clearSavedStreamVolume() }
            }
        }
    }

    private fun clampGainForCallState(gain: Float): Float {
        val base = gain.coerceIn(0.01f, 1.0f)
        return if (bridge.isInActivePhoneCall()) {
            base.coerceAtMost(AlertEscalationCurve.ACTIVE_CALL_MAX_GAIN)
        } else {
            base
        }
    }

    private fun restoreStreamVolumeOnOs(volume: Int) {
        val (_, max) = bridge.getAlarmStreamVolumeState()
        val safeVol = volume.coerceIn(0, max)
        bridge.setAlarmStreamVolume(safeVol)
    }
}

@Singleton
class AlertAudioController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefsRepo: Lazy<UserPreferencesRepository>
) {
    private val audioManager: AudioManager
        get() = context.getSystemService(AudioManager::class.java)

    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private val playerLock = Any()

    private val coordinator = AlertAudioSessionCoordinator(AndroidAudioPlatformBridge())

    val isPlaying: Boolean
        get() = coordinator.isPlaying

    val streamVolumeBoosted: Boolean
        get() = coordinator.streamVolumeBoosted

    fun currentSessionToken(): Long = coordinator.currentSessionToken()

    fun isInActivePhoneCall(): Boolean = coordinator.isInActivePhoneCall()

    fun getAlarmStreamVolumeState(): Pair<Int, Int> = coordinator.getAlarmStreamVolumeState()

    fun startLoopingAlarm(customUri: String?, initialGain: Float): Boolean =
        coordinator.startLoopingAlarm(customUri, initialGain)

    fun setGain(gain: Float) = coordinator.setGain(gain)

    suspend fun applyStreamVolumeBoostIfNeeded(
        targetVolume: Int,
        expectedSessionToken: Long = currentSessionToken()
    ): Boolean = coordinator.applyStreamVolumeBoostIfNeeded(targetVolume, expectedSessionToken)

    suspend fun stopAndRestoreVolume() = coordinator.stopAndRestoreVolume()

    fun stopSyncForDestroy() = coordinator.stopSyncForDestroy()

    suspend fun recoverStrandedStreamVolume() =
        coordinator.recoverStrandedStreamVolume(AlarmRingingService.isRunning())

    private fun isUserUnlocked(): Boolean =
        context.getSystemService(UserManager::class.java)?.isUserUnlocked != false

    private fun deviceProtectedPrefs() = context
        .createDeviceProtectedStorageContext()
        .getSharedPreferences(DE_PREFS_NAME, Context.MODE_PRIVATE)

    private inner class AndroidAudioPlatformBridge : AudioPlatformBridge {
        override fun isInActivePhoneCall(): Boolean {
            val mode = runCatching { audioManager.mode }.getOrDefault(AudioManager.MODE_NORMAL)
            return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
        }

        override fun getAlarmStreamVolumeState(): Pair<Int, Int> {
            val current = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_ALARM) }.getOrDefault(0)
            val max = runCatching { audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) }
                .getOrDefault(7)
                .coerceAtLeast(1)
            return current to max
        }

        override fun setAlarmStreamVolume(volume: Int): Boolean = runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, volume, 0)
            true
        }.getOrDefault(false)

        override suspend fun persistSavedStreamVolume(volume: Int) {
            deviceProtectedPrefs().edit().putInt(KEY_SAVED_ALARM_STREAM_VOL, volume).commit()
            if (isUserUnlocked()) {
                prefsRepo.get().setSavedAlarmStreamVolume(volume)
            }
        }

        override suspend fun clearSavedStreamVolume() {
            deviceProtectedPrefs().edit().remove(KEY_SAVED_ALARM_STREAM_VOL).commit()
            if (isUserUnlocked()) {
                prefsRepo.get().clearSavedAlarmStreamVolume()
            }
        }

        override fun clearSavedStreamVolumeSync() {
            runCatching {
                deviceProtectedPrefs().edit().remove(KEY_SAVED_ALARM_STREAM_VOL).apply()
            }
            if (isUserUnlocked()) {
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    runCatching { prefsRepo.get().clearSavedAlarmStreamVolume() }
                }
            }
        }

        override suspend fun readStrandedStreamVolume(): Int {
            val deSaved = runCatching {
                deviceProtectedPrefs().getInt(KEY_SAVED_ALARM_STREAM_VOL, -1)
            }.getOrDefault(-1)
            val ceSaved = if (isUserUnlocked()) {
                runCatching { prefsRepo.get().getSavedAlarmStreamVolume() }.getOrDefault(-1)
            } else {
                -1
            }
            return if (deSaved >= 0) deSaved else ceSaved
        }

        override fun requestAlarmAudioFocus() {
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

        override fun abandonAlarmAudioFocus() {
            val req = audioFocusRequest ?: return
            audioFocusRequest = null
            runCatching { audioManager.abandonAudioFocusRequest(req) }
        }

        override fun startPlayback(
            customUri: String?,
            initialGain: Float,
            onRuntimeError: () -> Unit
        ): Boolean {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val candidateUris = buildList {
                customUri
                    ?.takeIf { it.isNotBlank() && it != AlarmSoundTokens.SYSTEM_DEFAULT_URI }
                    ?.let { raw -> runCatching { raw.toUri() }.getOrNull()?.let { add(it) } }
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { add(it) }
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { add(it) }
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { add(it) }
            }.distinct()

            for (uri in candidateUris) {
                if (startPlayerWithUri(uri, attrs, initialGain, onRuntimeError)) {
                    return true
                }
            }
            return false
        }

        override fun startBundledFallback(gain: Float, onRuntimeError: () -> Unit): Boolean {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            return startPlayerWithBundledFallback(attrs, gain, onRuntimeError)
        }

        override fun setPlaybackGain(gain: Float) {
            val player = synchronized(playerLock) { mediaPlayer } ?: return
            runCatching { player.setVolume(gain, gain) }
        }

        override fun stopPlayback() {
            val player = synchronized(playerLock) {
                val previous = mediaPlayer
                mediaPlayer = null
                previous
            }
            if (player != null) {
                runCatching { if (player.isPlaying) player.stop() }
                runCatching { player.release() }
            }
        }
    }

    private fun startPlayerWithUri(
        uri: Uri,
        attrs: AudioAttributes,
        gain: Float,
        onRuntimeError: () -> Unit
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
                setOnErrorListener { _, _, _ ->
                    onRuntimeError()
                    true
                }
                prepare()
                setVolume(gain, gain)
                start()
            }
            synchronized(playerLock) {
                mediaPlayer = player
            }
            true
        }.getOrElse {
            runCatching { player?.release() }
            false
        }
    }

    private fun startPlayerWithBundledFallback(
        attrs: AudioAttributes,
        gain: Float,
        onRuntimeError: () -> Unit
    ): Boolean {
        var player: MediaPlayer? = null
        return runCatching {
            context.resources.openRawResourceFd(R.raw.calarm_fallback_alarm).use { afd ->
                player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    isLooping = true
                    setOnErrorListener { _, _, _ ->
                        onRuntimeError()
                        true
                    }
                    prepare()
                    setVolume(gain, gain)
                    start()
                }
            }
            synchronized(playerLock) {
                mediaPlayer = player
            }
            true
        }.getOrElse {
            runCatching { player?.release() }
            false
        }
    }

    companion object {
        private const val DE_PREFS_NAME = "calarm_de_audio_state"
        private const val KEY_SAVED_ALARM_STREAM_VOL = "saved_alarm_stream_vol"
    }
}
