package dev.calarm.app.service

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertAudioSessionTokenTest {

    private class FakeAudioPlatformBridge(
        initialVolume: Int = 3,
        private val maxVolume: Int = 7
    ) : AudioPlatformBridge {
        var inCall: Boolean = false
        var currentVolume: Int = initialVolume
        var persistedVolume: Int = -1
        var setVolumeHistory = mutableListOf<Int>()
        var primaryStartCount = 0
        var fallbackStartCount = 0
        var stopPlaybackCount = 0
        var lastPrimaryErrorCallback: (() -> Unit)? = null
        var lastFallbackErrorCallback: (() -> Unit)? = null
        var persistGate: CompletableDeferred<Unit>? = null
        var persistStarted: CompletableDeferred<Unit>? = null

        override fun isInActivePhoneCall(): Boolean = inCall

        override fun getAlarmStreamVolumeState(): Pair<Int, Int> = currentVolume to maxVolume

        override fun setAlarmStreamVolume(volume: Int): Boolean {
            currentVolume = volume
            setVolumeHistory += volume
            return true
        }

        override suspend fun persistSavedStreamVolume(volume: Int) {
            persistedVolume = volume
            persistStarted?.complete(Unit)
            persistGate?.await()
        }

        override suspend fun clearSavedStreamVolume() {
            persistedVolume = -1
        }

        override fun clearSavedStreamVolumeSync() {
            persistedVolume = -1
        }

        override suspend fun readStrandedStreamVolume(): Int = persistedVolume

        override fun requestAlarmAudioFocus() = Unit

        override fun abandonAlarmAudioFocus() = Unit

        override fun startPlayback(
            customUri: String?,
            initialGain: Float,
            onRuntimeError: () -> Unit
        ): Boolean {
            primaryStartCount++
            lastPrimaryErrorCallback = onRuntimeError
            return true
        }

        override fun startBundledFallback(gain: Float, onRuntimeError: () -> Unit): Boolean {
            fallbackStartCount++
            lastFallbackErrorCallback = onRuntimeError
            return true
        }

        override fun setPlaybackGain(gain: Float) = Unit

        override fun stopPlayback() {
            stopPlaybackCount++
        }
    }

    @Test
    fun `suspended volume boost during stopSyncForDestroy is rejected by stale sessionToken and never raises OS volume`() = runTest {
        val bridge = FakeAudioPlatformBridge(initialVolume = 2, maxVolume = 7)
        val persistStarted = CompletableDeferred<Unit>()
        val persistGate = CompletableDeferred<Unit>()
        bridge.persistStarted = persistStarted
        bridge.persistGate = persistGate

        val coordinator = AlertAudioSessionCoordinator(bridge)
        assertTrue(coordinator.startLoopingAlarm("content://alarm/1", 0.5f))
        val sessionToken = coordinator.currentSessionToken()

        var boostResult: Boolean? = null
        val boostJob = launch {
            boostResult = coordinator.applyStreamVolumeBoostIfNeeded(targetVolume = 7, expectedSessionToken = sessionToken)
        }

        persistStarted.await()
        coordinator.stopSyncForDestroy()
        persistGate.complete(Unit)
        boostJob.join()

        assertEquals(false, boostResult)
        assertEquals(2, bridge.currentVolume)
        assertFalse(bridge.setVolumeHistory.contains(7))
        assertEquals(-1, bridge.persistedVolume)
        assertFalse(coordinator.isPlaying)
        assertFalse(coordinator.streamVolumeBoosted)
    }

    @Test
    fun `media player error mid-loop switches to bundled fallback once without infinite recursion`() {
        val bridge = FakeAudioPlatformBridge()
        val coordinator = AlertAudioSessionCoordinator(bridge)

        assertTrue(coordinator.startLoopingAlarm("content://alarm/custom", 0.8f))
        assertEquals(1, bridge.primaryStartCount)
        assertEquals(0, bridge.fallbackStartCount)
        assertTrue(coordinator.isPlaying)

        bridge.lastPrimaryErrorCallback!!.invoke()
        assertEquals(1, bridge.fallbackStartCount)
        assertTrue(coordinator.isPlaying)

        bridge.lastFallbackErrorCallback!!.invoke()
        assertEquals(1, bridge.fallbackStartCount)
        assertFalse(coordinator.isPlaying)
    }
}
