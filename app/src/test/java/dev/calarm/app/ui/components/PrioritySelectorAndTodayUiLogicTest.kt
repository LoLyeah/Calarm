package dev.calarm.app.ui.components

import dev.calarm.app.ui.today.resolveClampedHeroFontSp
import dev.calarm.app.ui.today.resolveLaterTodayHeaderLabel
import dev.calarm.app.ui.today.splitFormattedTimeParts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrioritySelectorAndTodayUiLogicTest {

    @Test
    fun prioritySelectorSwitchesToScrollablePillsForCustomGroupsNarrowPhonesAndLargeFonts() {
        assertEquals(
            PrioritySelectorLayoutMode.CONNECTED_SEGMENT_BAR,
            resolvePrioritySelectorLayoutMode(profileCount = 4, isNarrowCompact = false, fontScale = 1.0f)
        )
        assertEquals(
            PrioritySelectorLayoutMode.CONNECTED_SEGMENT_BAR,
            resolvePrioritySelectorLayoutMode(profileCount = 4, isNarrowCompact = false, fontScale = 1.15f)
        )
        assertEquals(
            PrioritySelectorLayoutMode.SCROLLABLE_PILL_STRIP,
            resolvePrioritySelectorLayoutMode(profileCount = 5, isNarrowCompact = false, fontScale = 1.0f)
        )
        assertEquals(
            PrioritySelectorLayoutMode.SCROLLABLE_PILL_STRIP,
            resolvePrioritySelectorLayoutMode(profileCount = 4, isNarrowCompact = true, fontScale = 1.0f)
        )
        assertEquals(
            PrioritySelectorLayoutMode.SCROLLABLE_PILL_STRIP,
            resolvePrioritySelectorLayoutMode(profileCount = 4, isNarrowCompact = false, fontScale = 1.3f)
        )
    }

    @Test
    fun heroTimeSplitSeparates12HourDigitsFromMeridiemAndPreserves24Hour() {
        val (digits12, amPm12) = splitFormattedTimeParts("12:30 PM")
        assertEquals("12:30", digits12)
        assertEquals("PM", amPm12)

        val (digits24, amPm24) = splitFormattedTimeParts("07:45")
        assertEquals("07:45", digits24)
        assertNull(amPm24)
    }

    @Test
    fun heroClockFontSizeClampsSafelyUnderAccessibilityScaling() {
        val at1x = resolveClampedHeroFontSp(48f, 1.0f)
        val at15x = resolveClampedHeroFontSp(48f, 1.5f)
        val renderedAt15x = at15x * 1.5f
        assertEquals(48f, at1x, 0.01f)
        assertTrue(renderedAt15x <= 48f * 1.16f)
        assertEquals(48f, resolveClampedHeroFontSp(48f, 0f), 0.01f)
    }

    @Test
    fun laterTodayHeaderReflectsFilteredCountAndDisabledState() {
        assertEquals(
            "LATER TODAY (4)",
            resolveLaterTodayHeaderLabel(allDisabled = false, filteredOnly = false, shownCount = 4, totalCount = 4)
        )
        assertEquals(
            "LATER TODAY (2/5)",
            resolveLaterTodayHeaderLabel(allDisabled = false, filteredOnly = true, shownCount = 2, totalCount = 5)
        )
        assertEquals(
            "TURNED OFF (3)",
            resolveLaterTodayHeaderLabel(allDisabled = true, filteredOnly = false, shownCount = 3, totalCount = 3)
        )
    }
}
