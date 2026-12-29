package dev.calarm.app.service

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
}
