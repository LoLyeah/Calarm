package dev.calarm.app.service

import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.PriorityTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveIslandManagerTest {

    @Test
    fun `detects Vivo Origin Island and iQOO`() {
        val vivo = DeviceIslandDetector.detect(manufacturer = "vivo", brand = "vivo")
        assertEquals(DeviceIslandFamily.VIVO_ORIGIN_ISLAND, vivo.family)
        assertEquals("Origin Island", vivo.featureName)
        assertFalse(vivo.supportsHyperOsFocusExtras)

        val iqoo = DeviceIslandDetector.detect(manufacturer = "vivo", brand = "iQOO")
        assertEquals(DeviceIslandFamily.VIVO_ORIGIN_ISLAND, iqoo.family)
    }

    @Test
    fun `detects Xiaomi Hyper Island with focus extras enabled`() {
        val xiaomi = DeviceIslandDetector.detect(manufacturer = "Xiaomi", brand = "Redmi")
        assertEquals(DeviceIslandFamily.XIAOMI_HYPER_ISLAND, xiaomi.family)
        assertEquals("Hyper Island", xiaomi.featureName)
        assertTrue(xiaomi.supportsHyperOsFocusExtras)
    }

    @Test
    fun `detects Samsung Now Bar, OPlus Live Alerts, Honor Magic Capsule, and Pixel`() {
        assertEquals(
            DeviceIslandFamily.SAMSUNG_NOW_BAR,
            DeviceIslandDetector.detect("samsung", "samsung").family
        )
        assertEquals(
            DeviceIslandFamily.OPLUS_LIVE_ALERTS,
            DeviceIslandDetector.detect("OnePlus", "OnePlus").family
        )
        assertEquals(
            DeviceIslandFamily.OPLUS_LIVE_ALERTS,
            DeviceIslandDetector.detect("OPPO", "realme").family
        )
        assertEquals(
            DeviceIslandFamily.HONOR_MAGIC_CAPSULE,
            DeviceIslandDetector.detect("HONOR", "HONOR").family
        )
        assertEquals(
            DeviceIslandFamily.ANDROID_LIVE_UPDATES,
            DeviceIslandDetector.detect("Google", "google").family
        )
    }

    @Test
    fun `compact chip text always fits Android 16 seven-char limit`() {
        val samples = listOf(
            LiveIslandFormatter.compactChipText(0, "06:45", isRinging = true),
            LiveIslandFormatter.compactChipText(10, "06:45", isSnoozed = true),
            LiveIslandFormatter.compactChipText(0, "06:45"),
            LiveIslandFormatter.compactChipText(14, "06:45"),
            LiveIslandFormatter.compactChipText(135, "06:45"),
            LiveIslandFormatter.compactChipText(900, "06:45")
        )
        samples.forEach { chip ->
            assertTrue("Chip '$chip' exceeds 7 chars", chip.length <= 7)
        }
        assertEquals("Ring", samples[0])
        assertEquals("Zzz 10m", samples[1])
        assertEquals("<1m", samples[2])
        assertEquals("14m", samples[3])
        assertEquals("2h15m", samples[4])
        assertEquals("06:45", samples[5])
    }

    @Test
    fun `hyperOS focus json escapes quotes and stays within 3072 byte limit`() {
        val json = LiveIslandFormatter.buildHyperOsFocusJson(
            title = "Wake \"Early\" Routine",
            subtitle = "Weekday Flow • 06:45",
            shortChip = "12m"
        )
        assertTrue(json.contains("param_v2"))
        assertTrue(json.contains("param_island"))
        assertTrue(json.contains("""Wake \"Early\" Routine"""))
        assertTrue(json.toByteArray(Charsets.UTF_8).size < 3072)
    }

    @Test
    fun `priority and safety net chips always fit seven-char limit and use priority colors`() {
        val veryHighChips = listOf(
            LiveIslandFormatter.priorityChipText(PriorityTier.VERY_HIGH, 0, "08:00", isRinging = true),
            LiveIslandFormatter.priorityChipText(PriorityTier.VERY_HIGH, 5, "08:00", isSnoozed = true),
            LiveIslandFormatter.priorityChipText(PriorityTier.VERY_HIGH, 0, "08:00"),
            LiveIslandFormatter.priorityChipText(PriorityTier.VERY_HIGH, 45, "08:00"),
            LiveIslandFormatter.priorityChipText(PriorityTier.VERY_HIGH, 135, "08:00"),
            LiveIslandFormatter.priorityChipText(PriorityTier.VERY_HIGH, 900, "08:00"),
            LiveIslandFormatter.safetyNetPendingChipText(0),
            LiveIslandFormatter.safetyNetPendingChipText(4),
            LiveIslandFormatter.safetyNetPendingChipText(90)
        )
        veryHighChips.forEach { chip ->
            assertTrue("Critical chip '$chip' exceeds 7 chars", chip.length <= 7)
        }

        assertEquals(LiveIslandFormatter.VERY_HIGH_ACCENT_ARGB, LiveIslandFormatter.priorityAccentArgb(PriorityTier.VERY_HIGH, 0xFF112233L))
        assertEquals(LiveIslandFormatter.HIGH_ACCENT_ARGB, LiveIslandFormatter.priorityAccentArgb(PriorityTier.HIGH, 0xFF112233L))
        assertEquals(LiveIslandFormatter.MEDIUM_ACCENT_ARGB, LiveIslandFormatter.priorityAccentArgb(PriorityTier.MEDIUM, 0xFF112233L))
        assertEquals(0xFF112233L, LiveIslandFormatter.priorityAccentArgb(PriorityTier.LOW, 0xFF112233L))

        val escalatedHyperJson = LiveIslandFormatter.buildHyperOsFocusJson(
            title = "Confirm: Take Heart Medication Immediately",
            subtitle = "Confirm required • Re-triggers in 4m (Attempt #2)",
            shortChip = LiveIslandFormatter.safetyNetPendingChipText(4)
        )
        assertTrue(escalatedHyperJson.toByteArray(Charsets.UTF_8).size < 3072)
    }

    @Test
    fun `within 5 minutes window shows live pill only within 5 minutes or when snoozed`() {
        assertEquals(5L, LiveIslandWindow.WITHIN_5_MINUTES.maxMinutesAhead)
        assertEquals("5m before", LiveIslandWindow.WITHIN_5_MINUTES.displayName)

        assertTrue(
            LiveIslandFormatter.shouldShowUpcoming(
                window = LiveIslandWindow.WITHIN_5_MINUTES,
                enabled = true,
                isSnoozed = false,
                remainingMs = 5L * 60_000L,
                preReminderLeadMinutes = emptyList(),
                priorityLiveCountdownEnabled = false,
                priorityLiveCountdownLeadMinutes = 60
            )
        )
        assertTrue(
            LiveIslandFormatter.shouldShowUpcoming(
                window = LiveIslandWindow.WITHIN_5_MINUTES,
                enabled = true,
                isSnoozed = false,
                remainingMs = 2L * 60_000L,
                preReminderLeadMinutes = emptyList(),
                priorityLiveCountdownEnabled = false,
                priorityLiveCountdownLeadMinutes = 60
            )
        )
        assertFalse(
            LiveIslandFormatter.shouldShowUpcoming(
                window = LiveIslandWindow.WITHIN_5_MINUTES,
                enabled = true,
                isSnoozed = false,
                remainingMs = 5L * 60_000L + 1_000L,
                preReminderLeadMinutes = emptyList(),
                priorityLiveCountdownEnabled = false,
                priorityLiveCountdownLeadMinutes = 60
            )
        )
        assertTrue(
            LiveIslandFormatter.shouldShowUpcoming(
                window = LiveIslandWindow.WITHIN_5_MINUTES,
                enabled = true,
                isSnoozed = true,
                remainingMs = 10L * 60_000L,
                preReminderLeadMinutes = emptyList(),
                priorityLiveCountdownEnabled = false,
                priorityLiveCountdownLeadMinutes = 60
            )
        )
        assertFalse(
            LiveIslandFormatter.shouldShowUpcoming(
                window = LiveIslandWindow.WITHIN_5_MINUTES,
                enabled = false,
                isSnoozed = false,
                remainingMs = 2L * 60_000L,
                preReminderLeadMinutes = emptyList(),
                priorityLiveCountdownEnabled = false,
                priorityLiveCountdownLeadMinutes = 60
            )
        )
        assertEquals(4, LiveIslandFormatter.computeProgressPercent(minutesRemaining = 5L, windowMinutes = 5L))
        assertEquals(60, LiveIslandFormatter.computeProgressPercent(minutesRemaining = 2L, windowMinutes = 5L))
        assertEquals(100, LiveIslandFormatter.computeProgressPercent(minutesRemaining = 0L, windowMinutes = 5L))
    }
}
