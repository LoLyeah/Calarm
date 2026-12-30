package dev.calarm.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalarmAdaptiveTest {

    @Test
    fun `classifies compact portrait phones and narrow split-screen accurately`() {
        assertEquals(CalarmFormFactor.COMPACT_PORTRAIT, classifyFormFactor(widthDp = 360, heightDp = 800))
        assertEquals(CalarmFormFactor.COMPACT_PORTRAIT, classifyFormFactor(widthDp = 412, heightDp = 915))
        assertEquals(CalarmFormFactor.COMPACT_PORTRAIT, classifyFormFactor(widthDp = 320, heightDp = 640))
        assertEquals(CalarmFormFactor.COMPACT_PORTRAIT, classifyFormFactor(widthDp = 360, heightDp = 400))
    }

    @Test
    fun `classifies landscape phones as compact landscape instead of medium tablet`() {
        assertEquals(CalarmFormFactor.COMPACT_LANDSCAPE, classifyFormFactor(widthDp = 800, heightDp = 360))
        assertEquals(CalarmFormFactor.COMPACT_LANDSCAPE, classifyFormFactor(widthDp = 915, heightDp = 412))
        assertEquals(CalarmFormFactor.COMPACT_LANDSCAPE, classifyFormFactor(widthDp = 640, heightDp = 360))
        assertEquals(CalarmFormFactor.COMPACT_LANDSCAPE, classifyFormFactor(widthDp = 480, heightDp = 479))
    }

    @Test
    fun `classifies medium foldables and expanded tablets accurately`() {
        assertEquals(CalarmFormFactor.MEDIUM_TABLET, classifyFormFactor(widthDp = 600, heightDp = 800))
        assertEquals(CalarmFormFactor.MEDIUM_TABLET, classifyFormFactor(widthDp = 700, heightDp = 900))
        assertEquals(CalarmFormFactor.MEDIUM_TABLET, classifyFormFactor(widthDp = 839, heightDp = 720))

        assertEquals(CalarmFormFactor.EXPANDED_TABLET, classifyFormFactor(widthDp = 840, heightDp = 600))
        assertEquals(CalarmFormFactor.EXPANDED_TABLET, classifyFormFactor(widthDp = 1024, heightDp = 768))
        assertEquals(CalarmFormFactor.EXPANDED_TABLET, classifyFormFactor(widthDp = 1280, heightDp = 800))
    }

    @Test
    fun `adaptive info derives post-rail content width and two-pane flags consistently`() {
        val narrowPhone = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(360, 800),
            widthDp = 360,
            heightDp = 800
        )
        assertTrue(narrowPhone.isCompactPortrait)
        assertTrue(narrowPhone.isNarrowCompact)
        assertFalse(narrowPhone.usesNavigationRail)
        assertEquals(360, narrowPhone.contentWidthDp)
        assertFalse(narrowPhone.isTwoPaneRecommended)

        val landscapePhone = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(800, 360),
            widthDp = 800,
            heightDp = 360
        )
        assertTrue(landscapePhone.isCompactLandscape)
        assertTrue(landscapePhone.usesNavigationRail)
        assertFalse(landscapePhone.supportsExpandedRail)
        assertEquals(722, landscapePhone.contentWidthDp)
        assertTrue(landscapePhone.isTwoPaneRecommended)

        val narrowMediumTablet = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(700, 900),
            widthDp = 700,
            heightDp = 900
        )
        assertTrue(narrowMediumTablet.isMediumTablet)
        assertTrue(narrowMediumTablet.usesNavigationRail)
        assertEquals(596, narrowMediumTablet.contentWidthDp)
        assertFalse(narrowMediumTablet.isTwoPaneRecommended)

        val wideMediumTablet = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(820, 900),
            widthDp = 820,
            heightDp = 900
        )
        assertTrue(wideMediumTablet.isMediumTablet)
        assertEquals(716, wideMediumTablet.contentWidthDp)
        assertTrue(wideMediumTablet.isTwoPaneRecommended)

        val foldable = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(760, 900),
            widthDp = 760,
            heightDp = 900,
            hasVerticalSeparatingHinge = true
        )
        assertTrue(foldable.isMediumTablet)
        assertEquals(656, foldable.contentWidthDp)
        assertTrue(foldable.isTwoPaneRecommended)

        val compactExpandedTablet = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(840, 600),
            widthDp = 840,
            heightDp = 600
        )
        assertTrue(compactExpandedTablet.isExpandedTablet)
        assertFalse(compactExpandedTablet.defaultRailExpanded)
        assertEquals(736, compactExpandedTablet.contentWidthDp)
        assertTrue(compactExpandedTablet.isTwoPaneRecommended)

        val largeTablet = CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(1100, 760),
            widthDp = 1100,
            heightDp = 760
        )
        assertTrue(largeTablet.isExpandedTablet)
        assertTrue(largeTablet.supportsExpandedRail)
        assertTrue(largeTablet.defaultRailExpanded)
        assertEquals(856, largeTablet.contentWidthDp)
        assertTrue(largeTablet.isTwoPaneRecommended)
    }
}
