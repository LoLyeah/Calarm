package dev.calarm.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PriorityTier
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

private const val WCAG_CROSSOVER_LUMINANCE = 0.17912878f
private val TINTED_DARK_INK = Color(0xFF090D16)
private val TINTED_LIGHT_INK = Color(0xFFF8FAFF)
internal val LIGHT_REFERENCE_SURFACE = Color(0xFFDFE6F2)
internal val LIGHT_CARD_SURFACE = Color(0xFFE7ECF5)
internal val DARK_REFERENCE_SURFACE = Color(0xFF232B3D)
internal val DARK_CARD_SURFACE = Color(0xFF1A202E)
internal val AMOLED_REFERENCE_SURFACE = Color(0xFF1B1E28)
internal val AMOLED_CARD_SURFACE = Color(0xFF12141B)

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
    val takeoverSubtleInk: Color,
    val isLight: Boolean = false,
    val isAmoled: Boolean = false
) {
    fun forTier(tier: PriorityTier): PriorityColorSet = when (tier) {
        PriorityTier.LOW -> low
        PriorityTier.MEDIUM -> medium
        PriorityTier.HIGH -> high
        PriorityTier.VERY_HIGH -> veryHigh
    }

    fun forProfile(profile: PriorityProfile?, fallbackTier: PriorityTier = PriorityTier.HIGH): PriorityColorSet {
        if (profile == null) return forTier(fallbackTier)
        if (profile.isBuiltIn) return forTier(profile.baseTier)
        return derivePriorityColorSet(
            seed = Color(PriorityProfile.ensureOpaqueColor(profile.accentColorArgb)),
            isLight = isLight,
            isAmoled = isAmoled
        )
    }

    fun forResolvedPolicy(
        tier: PriorityTier,
        profileId: String?,
        profileAccentArgb: Long?
    ): PriorityColorSet {
        val isCustom = !profileId.isNullOrBlank() &&
            profileId != PriorityProfile.builtInIdFor(tier) &&
            profileAccentArgb != null
        return if (isCustom) {
            derivePriorityColorSet(
                seed = Color(PriorityProfile.ensureOpaqueColor(profileAccentArgb)),
                isLight = isLight,
                isAmoled = isAmoled
            )
        } else {
            forTier(tier)
        }
    }
}

fun wcagRelativeLuminance(color: Color): Float {
    val r = linearizeSrgbChannel(color.red)
    val g = linearizeSrgbChannel(color.green)
    val b = linearizeSrgbChannel(color.blue)
    return (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
}

fun wcagContrastRatio(foreground: Color, background: Color): Float {
    val opaqueBg = if (background.alpha < 1f) background.copy(alpha = 1f) else background
    val compositedFg = if (foreground.alpha < 1f) foreground.compositeOver(opaqueBg) else foreground
    val l1 = wcagRelativeLuminance(compositedFg)
    val l2 = wcagRelativeLuminance(opaqueBg)
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

fun Color.accessibleInkColor(): Color {
    val opaque = copy(alpha = 1f)
    val tintedDarkCr = wcagContrastRatio(TINTED_DARK_INK, opaque)
    val tintedLightCr = wcagContrastRatio(TINTED_LIGHT_INK, opaque)
    if (tintedDarkCr >= tintedLightCr && tintedDarkCr >= 4.5f) return TINTED_DARK_INK
    if (tintedLightCr > tintedDarkCr && tintedLightCr >= 4.5f) return TINTED_LIGHT_INK
    val blackCr = wcagContrastRatio(Color.Black, opaque)
    val whiteCr = wcagContrastRatio(Color.White, opaque)
    return if (blackCr >= whiteCr) Color.Black else Color.White
}

fun Color.ensureContrastOn(background: Color, minRatio: Float = 4.5f): Color {
    val opaqueFg = copy(alpha = 1f)
    val opaqueBg = background.copy(alpha = 1f)
    if (wcagContrastRatio(opaqueFg, opaqueBg) >= minRatio) return opaqueFg

    val hsl = rgbToHsl(opaqueFg.red, opaqueFg.green, opaqueFg.blue)
    val h = hsl[0]
    val s = hsl[1]
    val startL = hsl[2]
    val bgLum = wcagRelativeLuminance(opaqueBg)
    val preferDarker = bgLum >= WCAG_CROSSOVER_LUMINANCE
    val targetRatio = minRatio + 0.04f

    val primary = searchLightnessForContrast(h, s, startL, preferDarker, opaqueBg, targetRatio)
        ?: searchLightnessForContrast(h, s, startL, preferDarker, opaqueBg, minRatio)
    if (primary != null) return primary

    val alternate = searchLightnessForContrast(h, s, startL, !preferDarker, opaqueBg, targetRatio)
        ?: searchLightnessForContrast(h, s, startL, !preferDarker, opaqueBg, minRatio)
    if (alternate != null) return alternate

    val blackCr = wcagContrastRatio(Color.Black, opaqueBg)
    val whiteCr = wcagContrastRatio(Color.White, opaqueBg)
    return if (blackCr >= whiteCr) Color.Black else Color.White
}

fun Color.adaptForTextOnSurface(
    isLight: Boolean,
    surface: Color = if (isLight) LIGHT_REFERENCE_SURFACE else DARK_REFERENCE_SURFACE,
    minRatio: Float = 4.5f
): Color = ensureContrastOn(background = surface, minRatio = minRatio)

fun derivePriorityColorSet(
    seed: Color,
    isLight: Boolean,
    isAmoled: Boolean
): PriorityColorSet {
    val opaqueSeed = seed.copy(alpha = 1f)
    val surfaceRef = when {
        isLight -> LIGHT_REFERENCE_SURFACE
        isAmoled -> AMOLED_REFERENCE_SURFACE
        else -> DARK_REFERENCE_SURFACE
    }

    var accent = opaqueSeed.ensureContrastOn(surfaceRef, minRatio = 4.5f)
    val container = if (isLight) {
        val raw = lerp(Color(0xFFF7F9FD), accent, 0.12f)
        if (wcagRelativeLuminance(raw) < 0.78f) {
            lerp(Color(0xFFF9FBFF), accent, 0.08f)
        } else {
            raw
        }
    } else {
        val darkBase = if (isAmoled) Color(0xFF0A0C12) else Color(0xFF141925)
        lerp(darkBase, accent, if (isAmoled) 0.16f else 0.20f)
    }

    if (wcagContrastRatio(accent, container) < 4.5f) {
        accent = accent.ensureContrastOn(container, minRatio = 4.5f)
    }
    if (wcagContrastRatio(accent, surfaceRef) < 4.5f) {
        accent = accent.ensureContrastOn(surfaceRef, minRatio = 4.5f)
    }

    val onAccent = accent.accessibleInkColor()
    val preferredOnContainer = if (isLight) {
        lerp(TINTED_DARK_INK, accent, 0.22f)
    } else {
        lerp(TINTED_LIGHT_INK, accent, 0.20f)
    }
    val onContainer = preferredOnContainer.ensureContrastOn(container, minRatio = 4.5f)
    val borderSeed = lerp(accent, surfaceRef, 0.16f)
    val border = borderSeed.ensureContrastOn(surfaceRef, minRatio = 3.0f)

    return PriorityColorSet(
        accent = accent,
        onAccent = onAccent,
        container = container,
        onContainer = onContainer,
        border = border
    )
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

    val refSurface = when {
        isLight -> LIGHT_REFERENCE_SURFACE
        backgroundStyle == BackgroundStyle.PURE_BLACK -> AMOLED_REFERENCE_SURFACE
        else -> DARK_REFERENCE_SURFACE
    }
    return base.copy(
        low = base.low.harmonizeContainer(surfaceContainer, refSurface),
        medium = base.medium.harmonizeContainer(surfaceContainer, refSurface),
        high = base.high.harmonizeContainer(surfaceContainer, refSurface),
        veryHigh = base.veryHigh.harmonizeContainer(surfaceContainer, refSurface)
    )
}

private fun PriorityColorSet.harmonizeContainer(
    surfaceContainer: Color,
    surfaceRef: Color
): PriorityColorSet {
    val blendedContainer = lerp(container, surfaceContainer.copy(alpha = 1f), 0.12f)
    val safeAccent = accent
        .ensureContrastOn(blendedContainer, minRatio = 4.5f)
        .ensureContrastOn(surfaceRef, minRatio = 4.5f)
    val safeOnContainer = onContainer.ensureContrastOn(blendedContainer, minRatio = 4.5f)
    val safeBorder = border.ensureContrastOn(surfaceRef, minRatio = 3.0f)
    return copy(
        accent = safeAccent,
        onAccent = safeAccent.accessibleInkColor(),
        container = blendedContainer,
        onContainer = safeOnContainer,
        border = safeBorder
    )
}

private fun standardLightSemanticColors(): CalarmSemanticColors = CalarmSemanticColors(
    low = PriorityColorSet(
        accent = Color(0xFF42596E),
        onAccent = Color(0xFFF8FAFF),
        container = Color(0xFFEDF2F7),
        onContainer = Color(0xFF1A2835),
        border = Color(0xFF63768A)
    ),
    medium = PriorityColorSet(
        accent = Color(0xFF234EC2),
        onAccent = Color(0xFFF8FAFF),
        container = Color(0xFFE8EEFF),
        onContainer = Color(0xFF0E235C),
        border = Color(0xFF4A6ED4)
    ),
    high = PriorityColorSet(
        accent = Color(0xFFA34806),
        onAccent = Color(0xFFF8FAFF),
        container = Color(0xFFFEF0DC),
        onContainer = Color(0xFF4A2002),
        border = Color(0xFFB55E14)
    ),
    veryHigh = PriorityColorSet(
        accent = Color(0xFFB81934),
        onAccent = Color(0xFFF8FAFF),
        container = Color(0xFFFDE7EB),
        onContainer = Color(0xFF540615),
        border = Color(0xFFC7344E)
    ),
    statusSuccess = Color(0xFF0A6B50),
    statusSuccessContainer = Color(0xFFDCF5EC),
    onStatusSuccessContainer = Color(0xFF053628),
    statusWarning = Color(0xFF964B05),
    statusWarningContainer = Color(0xFFFDF0DC),
    onStatusWarningContainer = Color(0xFF4A2200),
    statusDanger = Color(0xFFB81934),
    statusDangerContainer = Color(0xFFFDE8EC),
    onStatusDangerContainer = Color(0xFF540615),
    inkMuted = Color(0xFF525E76),
    hairlineBorder = Color(0xFF0E1422).copy(alpha = 0.12f),
    scrimModal = Color(0xFF0A0F1A).copy(alpha = 0.38f),
    takeoverCanvas = Color(0xFFFFF8F9),
    takeoverOnCanvas = Color(0xFF1A050A),
    takeoverSubtleInk = Color(0xFF8F1128),
    isLight = true,
    isAmoled = false
)

private fun paperWhiteSemanticColors(): CalarmSemanticColors = standardLightSemanticColors().copy(
    statusSuccess = Color(0xFF08634A),
    statusSuccessContainer = Color(0xFFE2F7EF),
    onStatusSuccessContainer = Color(0xFF042F22),
    statusWarning = Color(0xFF8E4604),
    statusWarningContainer = Color(0xFFFEF2DF),
    onStatusWarningContainer = Color(0xFF452000),
    statusDanger = Color(0xFFB01731),
    statusDangerContainer = Color(0xFFFDECEF),
    onStatusDangerContainer = Color(0xFF500513),
    inkMuted = Color(0xFF4D5970),
    hairlineBorder = Color(0xFF0A0F1A).copy(alpha = 0.14f),
    scrimModal = Color(0xFF0A0F1A).copy(alpha = 0.34f),
    isLight = true,
    isAmoled = false
)

private fun standardDarkSemanticColors(): CalarmSemanticColors = CalarmSemanticColors(
    low = PriorityColorSet(
        accent = Color(0xFF93ADC4),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF18222C),
        onContainer = Color(0xFFDCE8F3),
        border = Color(0xFF6B849B)
    ),
    medium = PriorityColorSet(
        accent = Color(0xFF7FA6FF),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF162340),
        onContainer = Color(0xFFDFE9FF),
        border = Color(0xFF6386D8)
    ),
    high = PriorityColorSet(
        accent = Color(0xFFFFB347),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF2E1F0D),
        onContainer = Color(0xFFFFE5BD),
        border = Color(0xFFC9822B)
    ),
    veryHigh = PriorityColorSet(
        accent = Color(0xFFFF6E82),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF35121A),
        onContainer = Color(0xFFFFE3E7),
        border = Color(0xFFE0556D)
    ),
    statusSuccess = Color(0xFF4CD4A9),
    statusSuccessContainer = Color(0xFF102B23),
    onStatusSuccessContainer = Color(0xFFC7F9E8),
    statusWarning = Color(0xFFF6C453),
    statusWarningContainer = Color(0xFF2E230E),
    onStatusWarningContainer = Color(0xFFFFE7AD),
    statusDanger = Color(0xFFFF7582),
    statusDangerContainer = Color(0xFF331218),
    onStatusDangerContainer = Color(0xFFFFDCE0),
    inkMuted = Color(0xFF93A0BA),
    hairlineBorder = Color.White.copy(alpha = 0.14f),
    scrimModal = Color.Black.copy(alpha = 0.58f),
    takeoverCanvas = Color(0xFF0F0609),
    takeoverOnCanvas = Color(0xFFFFF6F7),
    takeoverSubtleInk = Color(0xFFFFB0BC),
    isLight = false,
    isAmoled = false
)

private fun amoledDarkSemanticColors(): CalarmSemanticColors = standardDarkSemanticColors().copy(
    low = PriorityColorSet(
        accent = Color(0xFF93ADC4),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF10161C),
        onContainer = Color(0xFFDCE8F3),
        border = Color(0xFF6B849B)
    ),
    medium = PriorityColorSet(
        accent = Color(0xFF7FA6FF),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF0F192E),
        onContainer = Color(0xFFDFE9FF),
        border = Color(0xFF6386D8)
    ),
    high = PriorityColorSet(
        accent = Color(0xFFFFB347),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF231606),
        onContainer = Color(0xFFFFE5BD),
        border = Color(0xFFC9822B)
    ),
    veryHigh = PriorityColorSet(
        accent = Color(0xFFFF6E82),
        onAccent = Color(0xFF090D16),
        container = Color(0xFF280B12),
        onContainer = Color(0xFFFFE3E7),
        border = Color(0xFFE0556D)
    ),
    statusSuccess = Color(0xFF52DFB3),
    statusSuccessContainer = Color(0xFF0B221B),
    onStatusSuccessContainer = Color(0xFFD2FCEE),
    statusWarning = Color(0xFFFFD066),
    statusWarningContainer = Color(0xFF241B08),
    onStatusWarningContainer = Color(0xFFFFEDC2),
    statusDanger = Color(0xFFFF7A86),
    statusDangerContainer = Color(0xFF290B11),
    onStatusDangerContainer = Color(0xFFFFE0E4),
    inkMuted = Color(0xFF9AA7C0),
    hairlineBorder = Color.White.copy(alpha = 0.16f),
    scrimModal = Color.Black.copy(alpha = 0.72f),
    takeoverCanvas = Color.Black,
    isLight = false,
    isAmoled = true
)

private fun linearizeSrgbChannel(channel: Float): Float {
    val c = channel.coerceIn(0f, 1f)
    return if (c <= 0.04045f) {
        c / 12.92f
    } else {
        ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }
}

private fun searchLightnessForContrast(
    hue: Float,
    saturation: Float,
    startLightness: Float,
    towardDarker: Boolean,
    background: Color,
    minRatio: Float
): Color? {
    val endLightness = if (towardDarker) 0f else 1f
    val extreme = hslToColor(hue, saturation, endLightness)
    if (wcagContrastRatio(extreme, background) < minRatio) return null

    var lo = 0f
    var hi = 1f
    var best = extreme
    for (step in 0 until 24) {
        val mid = (lo + hi) * 0.5f
        val candidateL = startLightness + (endLightness - startLightness) * mid
        val candidate = hslToColor(hue, saturation, candidateL)
        if (wcagContrastRatio(candidate, background) >= minRatio) {
            best = candidate
            hi = mid
        } else {
            lo = mid
        }
    }
    return best
}

private fun rgbToHsl(r: Float, g: Float, b: Float): FloatArray {
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val l = (max + min) * 0.5f
    val s = if (delta < 1e-6f) {
        0f
    } else {
        (delta / (1f - abs(2f * l - 1f))).coerceIn(0f, 1f)
    }
    val rawH = when {
        delta < 1e-6f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    val h = if (rawH < 0f) rawH + 360f else rawH
    return floatArrayOf(h, s, l)
}

private fun hslToColor(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c * 0.5f
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val qr = ((r1 + m).coerceIn(0f, 1f) * 255f).roundToInt() / 255f
    val qg = ((g1 + m).coerceIn(0f, 1f) * 255f).roundToInt() / 255f
    val qb = ((b1 + m).coerceIn(0f, 1f) * 255f).roundToInt() / 255f
    return Color(red = qr, green = qg, blue = qb, alpha = 1f)
}

val LocalCalarmColors = staticCompositionLocalOf {
    standardDarkSemanticColors()
}
