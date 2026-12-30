package dev.calarm.app.ui.today

import dev.calarm.app.ui.theme.CalarmAdaptiveInfo
import dev.calarm.app.ui.theme.classifyFormFactor
import org.junit.Assert.assertEquals
import org.junit.Test

class TodayLayoutMetricsTest {

    @Test
    fun `compact narrow and standard portraits use single column with responsive hero clock scale`() {
        val narrowPhone = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(widthDp = 360, heightDp = 800),
            widthDp = 360,
            heightDp = 800
        )
        val narrowMetrics = resolveTodayLayoutMetrics(narrowPhone)
        assertEquals(TodayPaneMode.SINGLE_COLUMN, narrowMetrics.paneMode)
        assertEquals(14, narrowMetrics.horizontalPaddingDp)
        assertEquals(48f, narrowMetrics.heroClockSp, 0.01f)

        val standardPhone = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(widthDp = 412, heightDp = 915),
            widthDp = 412,
            heightDp = 915
        )
        val standardMetrics = resolveTodayLayoutMetrics(standardPhone)
        assertEquals(TodayPaneMode.SINGLE_COLUMN, standardMetrics.paneMode)
        assertEquals(16, standardMetrics.horizontalPaddingDp)
        assertEquals(56f, standardMetrics.heroClockSp, 0.01f)
    }

    @Test
    fun `compact landscape uses two pane split when post-rail viewport is at least 600dp`() {
        val narrowLandscape = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(widthDp = 640, heightDp = 360),
            widthDp = 640,
            heightDp = 360
        )
        assertEquals(TodayPaneMode.SINGLE_COLUMN, resolveTodayLayoutMetrics(narrowLandscape).paneMode)

        val landscapePhone = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(widthDp = 800, heightDp = 360),
            widthDp = 800,
            heightDp = 360
        )
        val metrics = resolveTodayLayoutMetrics(landscapePhone)
        assertEquals(TodayPaneMode.TWO_PANE_LANDSCAPE, metrics.paneMode)
        assertEquals(0.48f, metrics.primaryPaneWeight, 0.001f)
        assertEquals(0.52f, metrics.secondaryPaneWeight, 0.001f)
        assertEquals(48f, metrics.heroClockSp, 0.01f)
    }

    @Test
    fun `tablets split only when post-rail content width is at least 700dp`() {
        val medium700 = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(widthDp = 700, heightDp = 900),
            widthDp = 700,
            heightDp = 900
        )
        assertEquals(TodayPaneMode.SINGLE_COLUMN, resolveTodayLayoutMetrics(medium700).paneMode)

        val wideMedium = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(widthDp = 820, heightDp = 900),
            widthDp = 820,
            heightDp = 900
        )
        val wideMediumMetrics = resolveTodayLayoutMetrics(wideMedium)
        assertEquals(TodayPaneMode.TWO_PANE_TABLET, wideMediumMetrics.paneMode)
        assertEquals(0.52f, wideMediumMetrics.primaryPaneWeight, 0.001f)
        assertEquals(0.48f, wideMediumMetrics.secondaryPaneWeight, 0.001f)
        assertEquals(52f, wideMediumMetrics.heroClockSp, 0.01f)

        val expandedTablet = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(widthDp = 1100, heightDp = 760),
            widthDp = 1100,
            heightDp = 760
        )
        val expandedMetrics = resolveTodayLayoutMetrics(expandedTablet)
        assertEquals(TodayPaneMode.TWO_PANE_TABLET, expandedMetrics.paneMode)
        assertEquals(0.52f, expandedMetrics.primaryPaneWeight, 0.001f)
        assertEquals(0.48f, expandedMetrics.secondaryPaneWeight, 0.001f)
        assertEquals(56f, expandedMetrics.heroClockSp, 0.01f)
    }
}
