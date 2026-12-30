package dev.calarm.app.ui.theme

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.separatingVerticalHingeBounds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass
import kotlin.math.roundToInt

enum class CalarmFormFactor {
    COMPACT_PORTRAIT,
    COMPACT_LANDSCAPE,
    MEDIUM_TABLET,
    EXPANDED_TABLET
}

fun classifyFormFactor(widthDp: Int, heightDp: Int): CalarmFormFactor {
    val safeWidth = widthDp.coerceAtLeast(0)
    val safeHeight = heightDp.coerceAtLeast(0)
    if (
        safeHeight < WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND &&
        safeWidth >= WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND
    ) {
        return CalarmFormFactor.COMPACT_LANDSCAPE
    }
    if (safeWidth >= WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) {
        return CalarmFormFactor.EXPANDED_TABLET
    }
    if (safeWidth >= WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) {
        return CalarmFormFactor.MEDIUM_TABLET
    }
    return CalarmFormFactor.COMPACT_PORTRAIT
}

@Immutable
data class CalarmAdaptiveInfo(
    val formFactor: CalarmFormFactor = CalarmFormFactor.COMPACT_PORTRAIT,
    val widthDp: Int = 412,
    val heightDp: Int = 915,
    val hasTabletopHinge: Boolean = false,
    val hasVerticalSeparatingHinge: Boolean = false,
    val isWideRailExpanded: Boolean = formFactor == CalarmFormFactor.EXPANDED_TABLET && widthDp >= 1000
) {
    val isCompactPortrait: Boolean
        get() = formFactor == CalarmFormFactor.COMPACT_PORTRAIT

    val isCompactLandscape: Boolean
        get() = formFactor == CalarmFormFactor.COMPACT_LANDSCAPE

    val isMediumTablet: Boolean
        get() = formFactor == CalarmFormFactor.MEDIUM_TABLET

    val isExpandedTablet: Boolean
        get() = formFactor == CalarmFormFactor.EXPANDED_TABLET

    val isNarrowCompact: Boolean
        get() = isCompactPortrait && widthDp <= 380

    val usesNavigationRail: Boolean
        get() = formFactor != CalarmFormFactor.COMPACT_PORTRAIT

    val supportsExpandedRail: Boolean
        get() = formFactor == CalarmFormFactor.EXPANDED_TABLET

    val defaultRailExpanded: Boolean
        get() = formFactor == CalarmFormFactor.EXPANDED_TABLET && widthDp >= 1000

    val navigationRailReservedDp: Int
        get() = when (formFactor) {
            CalarmFormFactor.COMPACT_PORTRAIT -> 0
            CalarmFormFactor.COMPACT_LANDSCAPE -> 78
            CalarmFormFactor.MEDIUM_TABLET -> 104
            CalarmFormFactor.EXPANDED_TABLET -> if (isWideRailExpanded) 244 else 104
        }

    val contentWidthDp: Int
        get() = (widthDp - navigationRailReservedDp).coerceAtLeast(0)

    val isTwoPaneRecommended: Boolean
        get() = contentWidthDp >= 700 ||
            (formFactor == CalarmFormFactor.COMPACT_LANDSCAPE && contentWidthDp >= 600) ||
            (hasVerticalSeparatingHinge && contentWidthDp >= 640)
}

val LocalCalarmAdaptive = staticCompositionLocalOf {
    CalarmAdaptiveInfo()
}

@Composable
fun rememberCalarmAdaptiveInfo(): CalarmAdaptiveInfo {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val configuration = LocalConfiguration.current
    val containerDpSize = LocalWindowInfo.current.containerDpSize

    val widthDp = containerDpSize.width
        .takeIf { it != Dp.Unspecified && it.value.isFinite() }
        ?.value
        ?.roundToInt()
        ?.takeIf { it > 0 }
        ?: configuration.screenWidthDp
    val heightDp = containerDpSize.height
        .takeIf { it != Dp.Unspecified && it.value.isFinite() }
        ?.value
        ?.roundToInt()
        ?.takeIf { it > 0 }
        ?: configuration.screenHeightDp

    val posture = adaptiveInfo.windowPosture
    val hasTabletop = posture.isTabletop
    val hasVerticalHinge = posture.separatingVerticalHingeBounds.isNotEmpty()

    return remember(widthDp, heightDp, hasTabletop, hasVerticalHinge) {
        CalarmAdaptiveInfo(
            formFactor = classifyFormFactor(widthDp = widthDp, heightDp = heightDp),
            widthDp = widthDp,
            heightDp = heightDp,
            hasTabletopHinge = hasTabletop,
            hasVerticalSeparatingHinge = hasVerticalHinge
        )
    }
}
