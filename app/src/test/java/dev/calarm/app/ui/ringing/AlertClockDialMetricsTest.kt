package dev.calarm.app.ui.ringing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class AlertClockDialMetricsTest {

    @Test
    fun dialSizesMaintainSafeConcentricClearance() {
        val configs = listOf(
            resolveAlertClockDialMetrics(compact = false, narrow = false, fontScale = 1.0f),
            resolveAlertClockDialMetrics(compact = false, narrow = true, fontScale = 1.0f),
            resolveAlertClockDialMetrics(compact = true, narrow = false, fontScale = 1.0f)
        )
        configs.forEach { m ->
            assertTrue("ring must enclose core with margin", m.ringSizeDp - m.coreSizeDp >= 24f)
            assertTrue("outer must enclose ring with margin", m.outerSizeDp - m.ringSizeDp >= 28f)
        }
    }

    @Test
    fun worstCaseTimeDigitsStayInsideScallopedInnerDiameterAcrossFontScales() {
        val scales = listOf(0.85f, 1.0f, 1.15f, 1.3f, 1.5f, 2.0f)
        val modes = listOf(
            false to false,
            false to true,
            true to false
        )
        for ((compact, narrow) in modes) {
            for (scale in scales) {
                val m = resolveAlertClockDialMetrics(compact = compact, narrow = narrow, fontScale = scale)
                val renderedSp = m.timeFontSp * scale
                // Worst-case 5-char time ("23:59") in bold tabular sans is ~2.78x font size.
                val estimatedWidthDp = renderedSp * 2.78f
                // SoftBoom / SoftBurst scalloped inner valley diameter is ~0.78x core diameter.
                val innerSafeDiameterDp = m.coreSizeDp * 0.78f
                assertTrue(
                    "Digits ($estimatedWidthDp dp) must fit inside inner safe diameter ($innerSafeDiameterDp dp) for compact=$compact narrow=$narrow scale=$scale",
                    estimatedWidthDp < innerSafeDiameterDp - 16f
                )
            }
        }
    }

    @Test
    fun invalidFontScaleFallsBackSafely() {
        val zero = resolveAlertClockDialMetrics(compact = false, narrow = false, fontScale = 0f)
        val negative = resolveAlertClockDialMetrics(compact = false, narrow = false, fontScale = -1f)
        val nan = resolveAlertClockDialMetrics(compact = false, narrow = false, fontScale = Float.NaN)
        assertEquals(48f, zero.timeFontSp, 0.01f)
        assertEquals(48f, negative.timeFontSp, 0.01f)
        assertEquals(48f, nan.timeFontSp, 0.01f)
    }

    @Test
    fun millisToNextMinuteAlignsToMinuteBoundary() {
        assertEquals(60_000L, computeMillisToNextMinute(LocalTime.of(8, 0, 0, 0)))
        assertEquals(1_000L, computeMillisToNextMinute(LocalTime.of(8, 0, 59, 0)))
        assertEquals(500L, computeMillisToNextMinute(LocalTime.of(8, 0, 59, 500_000_000)))
        assertEquals(250L, computeMillisToNextMinute(LocalTime.of(8, 0, 59, 950_000_000)))
    }
}
