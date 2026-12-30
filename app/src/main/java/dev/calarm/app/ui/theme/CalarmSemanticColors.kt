package dev.calarm.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.PriorityTier

@Immutable
data class PriorityColorSet(
    val accent: Color,
    val onAccent: Color,
    val container: Color,
    val onContainer: Color,
    val border: Color
)

@Immutable
data class CalarmSemanticColors(
    val low: PriorityColorSet,
    val medium: PriorityColorSet,
    val high: PriorityColorSet,
    val veryHigh: PriorityColorSet,
    val statusSuccess: Color,
    val statusSuccessContainer: Color,
    val onStatusSuccessContainer: Color,
    val statusWarning: Color,
    val statusWarningContainer: Color,
    val onStatusWarningContainer: Color,
    val statusDanger: Color,
    val statusDangerContainer: Color,
    val onStatusDangerContainer: Color,
    val inkMuted: Color,
    val hairlineBorder: Color,
    val scrimModal: Color,
    val takeoverCanvas: Color,
    val takeoverOnCanvas: Color,
    val takeoverSubtleInk: Color
) {
    fun forTier(tier: PriorityTier): PriorityColorSet = when (tier) {
        PriorityTier.LOW -> low
        PriorityTier.MEDIUM -> medium
        PriorityTier.HIGH -> high
        PriorityTier.VERY_HIGH -> veryHigh
    }
}

fun Color.accessibleInkColor(): Color =
    if (luminance() > 0.183f) Color(0xFF090D16) else Color(0xFFF8FAFF)

fun Color.adaptForTextOnSurface(isLight: Boolean): Color = when {
    isLight && luminance() > 0.42f -> lerp(this, Color(0xFF0E1422), 0.50f)
    isLight && luminance() > 0.24f -> lerp(this, Color(0xFF0E1422), 0.36f)
    !isLight && luminance() < 0.14f -> lerp(this, Color(0xFFF4F7FD), 0.48f)
    !isLight && luminance() < 0.24f -> lerp(this, Color(0xFFF4F7FD), 0.34f)
    else -> this
}

fun resolveCalarmSemanticColors(
    isLight: Boolean,
    backgroundStyle: BackgroundStyle,
    surfaceContainer: Color
): CalarmSemanticColors {
    val base = when {
        isLight && backgroundStyle == BackgroundStyle.PURE_WHITE -> paperWhiteSemanticColors()
        isLight -> standardLightSemanticColors()
        backgroundStyle == BackgroundStyle.PURE_BLACK -> amoledDarkSemanticColors()
        else -> standardDarkSemanticColors()
    }

    if (backgroundStyle != BackgroundStyle.MATERIAL_DYNAMIC) {
        return base
    }

    return base.copy(
        low = base.low.harmonizeContainer(surfaceContainer),
        medium = base.medium.harmonizeContainer(surfaceContainer),
        high = base.high.harmonizeContainer(surfaceContainer),
        veryHigh = base.veryHigh.harmonizeContainer(surfaceContainer)
    )
}

private fun PriorityColorSet.harmonizeContainer(surfaceContainer: Color): PriorityColorSet =
    copy(container = lerp(container, surfaceContainer, 0.12f))

private fun standardLightSemanticColors(): CalarmSemanticColors = CalarmSemanticColors(
    low = PriorityColorSet(
        accent = Color(0xFF4B6378),
        onAccent = Color(0xFFF8FAFF),
        container = Color(0xFFEDF2F7),
        onContainer = Color(0xFF1E2E3B),
        border = Color(0xFFC5D2DF)
    ),
    medium = PriorityColorSet(
        accent = Color(0xFF2653C9),
        onAccent = Color(0xFFF8FAFF),
        container = Color(0xFFE8EEFF),
        onContainer = Color(0xFF0E235C),
        border = Color(0xFF9CB5F5)
    ),
    high = PriorityColorSet(
        accent = Color(0xFFB45309),
        onAccent = Color(0xFFF8FAFF),
        container = Color(0xFFFEF0DC),
        onContainer = Color(0xFF4A2002),
        border = Color(0xFFE79F4C)
    ),
    veryHigh = PriorityColorSet(
        accent = Color(0xFFC81E3A),
        onAccent = Color(0xFFF8FAFF),
        container = Color(0xFFFDE7EB),
        onContainer = Color(0xFF540615),
        border = Color(0xFFE3647B)
    ),
    statusSuccess = Color(0xFF0D7A5C),
    statusSuccessContainer = Color(0xFFDCF5EC),
    onStatusSuccessContainer = Color(0xFF053628),
    statusWarning = Color(0xFFA15206),
    statusWarningContainer = Color(0xFFFDF0DC),
    onStatusWarningContainer = Color(0xFF4A2200),
    statusDanger = Color(0xFFC01E3A),
    statusDangerContainer = Color(0xFFFDE8EC),
    onStatusDangerContainer = Color(0xFF540615),
    inkMuted = Color(0xFF64718B),
    hairlineBorder = Color(0xFF0E1422).copy(alpha = 0.11f),
    scrimModal = Color(0xFF0A0F1A).copy(alpha = 0.38f),
    takeoverCanvas = Color(0xFFFFF8F9),
    takeoverOnCanvas = Color(0xFF1A050A),
    takeoverSubtleInk = Color(0xFF8F1128)
)

private fun paperWhiteSemanticColors(): CalarmSemanticColors = standardLightSemanticColors().copy(
    statusSuccess = Color(0xFF0A6E52),
    statusSuccessContainer = Color(0xFFE2F7EF),
    onStatusSuccessContainer = Color(0xFF042F22),
    statusWarning = Color(0xFF964B05),
    statusWarningContainer = Color(0xFFFEF2DF),
    onStatusWarningContainer = Color(0xFF452000),
    statusDanger = Color(0xFFB51A35),
    statusDangerContainer = Color(0xFFFDECEF),
    onStatusDangerContainer = Color(0xFF500513),
    inkMuted = Color(0xFF5B6780),
    hairlineBorder = Color(0xFF0A0F1A).copy(alpha = 0.13f),
    scrimModal = Color(0xFF0A0F1A).copy(alpha = 0.34f)
)

private fun standardDarkSemanticColors(): CalarmSemanticColors = CalarmSemanticColors(
    low = PriorityColorSet(
        accent = Color(0xFF93ADC4),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF18222C),
        onContainer = Color(0xFFDCE8F3),
        border = Color(0xFF314354)
    ),
    medium = PriorityColorSet(
        accent = Color(0xFF7AA2FF),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF162340),
        onContainer = Color(0xFFDFE9FF),
        border = Color(0xFF37569E)
    ),
    high = PriorityColorSet(
        accent = Color(0xFFFFB347),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF2E1F0D),
        onContainer = Color(0xFFFFE5BD),
        border = Color(0xFFA6651B)
    ),
    veryHigh = PriorityColorSet(
        accent = Color(0xFFFF5C72),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF35121A),
        onContainer = Color(0xFFFFE3E7),
        border = Color(0xFFBF354D)
    ),
    statusSuccess = Color(0xFF4CD4A9),
    statusSuccessContainer = Color(0xFF102B23),
    onStatusSuccessContainer = Color(0xFFC7F9E8),
    statusWarning = Color(0xFFF6C453),
    statusWarningContainer = Color(0xFF2E230E),
    onStatusWarningContainer = Color(0xFFFFE7AD),
    statusDanger = Color(0xFFFF6E7A),
    statusDangerContainer = Color(0xFF331218),
    onStatusDangerContainer = Color(0xFFFFDCE0),
    inkMuted = Color(0xFF8390AA),
    hairlineBorder = Color.White.copy(alpha = 0.13f),
    scrimModal = Color.Black.copy(alpha = 0.58f),
    takeoverCanvas = Color(0xFF0F0609),
    takeoverOnCanvas = Color(0xFFFFF6F7),
    takeoverSubtleInk = Color(0xFFFFB0BC)
)

private fun amoledDarkSemanticColors(): CalarmSemanticColors = standardDarkSemanticColors().copy(
    low = PriorityColorSet(
        accent = Color(0xFF93ADC4),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF10161C),
        onContainer = Color(0xFFDCE8F3),
        border = Color(0xFF314354)
    ),
    medium = PriorityColorSet(
        accent = Color(0xFF7AA2FF),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF0F192E),
        onContainer = Color(0xFFDFE9FF),
        border = Color(0xFF37569E)
    ),
    high = PriorityColorSet(
        accent = Color(0xFFFFB347),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF231606),
        onContainer = Color(0xFFFFE5BD),
        border = Color(0xFFA6651B)
    ),
    veryHigh = PriorityColorSet(
        accent = Color(0xFFFF5C72),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF280B12),
        onContainer = Color(0xFFFFE3E7),
        border = Color(0xFFBF354D)
    ),
    statusSuccess = Color(0xFF52DFB3),
    statusSuccessContainer = Color(0xFF0B221B),
    onStatusSuccessContainer = Color(0xFFD2FCEE),
    statusWarning = Color(0xFFFFD066),
    statusWarningContainer = Color(0xFF241B08),
    onStatusWarningContainer = Color(0xFFFFEDC2),
    statusDanger = Color(0xFFFF7884),
    statusDangerContainer = Color(0xFF290B11),
    onStatusDangerContainer = Color(0xFFFFE0E4),
    inkMuted = Color(0xFF8C98B2),
    hairlineBorder = Color.White.copy(alpha = 0.15f),
    scrimModal = Color.Black.copy(alpha = 0.72f),
    takeoverCanvas = Color.Black
)

val LocalCalarmColors = staticCompositionLocalOf {
    standardDarkSemanticColors()
}
