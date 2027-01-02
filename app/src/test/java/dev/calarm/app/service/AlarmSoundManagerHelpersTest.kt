package dev.calarm.app.service

import dev.calarm.app.domain.model.AlarmSoundTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlarmSoundManagerHelpersTest {

    @Test
    fun sanitizeSystemRingtonePickerUriBlocksFileAndTokenUrisAndAllowsContentUris() {
        assertNull(sanitizeSystemRingtonePickerUri(null))
        assertNull(sanitizeSystemRingtonePickerUri(""))
        assertNull(sanitizeSystemRingtonePickerUri("   "))
        assertNull(sanitizeSystemRingtonePickerUri(AlarmSoundTokens.SYSTEM_DEFAULT_URI))
        assertNull(sanitizeSystemRingtonePickerUri(AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI))
        assertNull(
            sanitizeSystemRingtonePickerUri(
                "file:///data/user_de/0/dev.calarm.app/files/alarm_sounds/sound_550e8400-e29b-41d4-a716-446655440000.mp3"
            )
        )
        assertNull(sanitizeSystemRingtonePickerUri("FILE:///sdcard/alarm.ogg"))

        val contentUri = "content://media/internal/audio/media/42"
        assertEquals(contentUri, sanitizeSystemRingtonePickerUri(contentUri))
        assertEquals(contentUri, sanitizeSystemRingtonePickerUri("  $contentUri  "))
    }

    @Test
    fun resolveCustomFileFallbackTitleHidesGeneratedUuidNamesAndPreservesReadableNames() {
        assertEquals(
            "Custom Sound",
            resolveCustomFileFallbackTitle(
                "/data/user_de/0/dev.calarm.app/files/alarm_sounds/sound_550e8400-e29b-41d4-a716-446655440000.mp3"
            )
        )
        assertEquals(
            "Custom Sound",
            resolveCustomFileFallbackTitle(
                "/data/user_de/0/dev.calarm.app/files/alarm_sounds/SOUND_550E8400-E29B-41D4-A716-446655440000.ogg"
            )
        )
        assertEquals("Custom Sound", resolveCustomFileFallbackTitle(""))
        assertEquals("Custom Sound", resolveCustomFileFallbackTitle("/tmp/custom_.mp3"))
        assertEquals("Morning Chime", resolveCustomFileFallbackTitle("/tmp/custom_Morning Chime.mp3"))
        assertEquals("Sunrise Bell", resolveCustomFileFallbackTitle("/storage/emulated/0/Alarms/Sunrise Bell.wav"))
    }
}
