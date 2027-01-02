package dev.calarm.app.ui.theme

import androidx.compose.ui.graphics.Color
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.ui.components.TemplateVisuals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalarmContrastSafetyTest {

    private val pathologicalSeeds: List<Color> = listOf(
        Color(0xFFFFFFFF),
        Color(0xFF000000),
        Color(0xFFFFEB3B),
        Color(0xFF8B6EFF),
        Color(0xFF767676),
        Color(0xFF001A4D),
        Color(0xFF00FF00),
        Color(0xFFFF69B4)
    )

    private val allSeeds: List<Color> =
        TemplateVisuals.accentSwatches.map { Color(it) } + pathologicalSeeds

    @Test
    fun accessibleInkColorGuaranteesAaContrastForAllBuiltInAndPathologicalColors() {
        val midGraySweep = (0..255 step 5).map { v ->
            val c = v / 255f
            Color(red = c, green = c, blue = c, alpha = 1f)
        }
        for (color in allSeeds + midGraySweep) {
            val ink = color.accessibleInkColor()
            val ratio = wcagContrastRatio(ink, color)
            assertTrue(
                "accessibleInkColor failed WCAG AA on $color: ratio=$ratio",
                ratio >= 4.5f
            )
        }
    }

    @Test
    fun adaptForTextOnSurfaceGuaranteesAaContrastAcrossLightDarkAndAmoledSurfaces() {
        val lightSurfaces = listOf(
            Color(0xFFFFFFFF),
            Color(0xFFF5F7FB),
            Color(0xFFE7ECF5),
            Color(0xFFE1EAF7),
            Color(0xFFDFE6F2)
        )
        val darkSurfaces = listOf(
            Color(0xFF000000),
            Color(0xFF0D1119),
            Color(0xFF1A202E),
            Color(0xFF232B3D)
        )

        for (seed in allSeeds) {
            val lightAdapted = seed.adaptForTextOnSurface(isLight = true)
            for (surface in lightSurfaces) {
                val ratio = wcagContrastRatio(lightAdapted, surface)
                assertTrue(
                    "Light adaptForTextOnSurface failed for $seed on $surface: ratio=$ratio",
                    ratio >= 4.5f
                )
            }

            val darkAdapted = seed.adaptForTextOnSurface(isLight = false)
            for (surface in darkSurfaces) {
                val ratio = wcagContrastRatio(darkAdapted, surface)
                assertTrue(
                    "Dark adaptForTextOnSurface failed for $seed on $surface: ratio=$ratio",
                    ratio >= 4.5f
                )
            }
        }
    }

    @Test
    fun derivePriorityColorSetGuaranteesAaTextAndNonTextBorderAcrossAllModes() {
        val modes = listOf(
            Triple(true, false, listOf(Color(0xFFFFFFFF), LIGHT_CARD_SURFACE, LIGHT_REFERENCE_SURFACE)),
            Triple(false, false, listOf(DARK_CARD_SURFACE, DARK_REFERENCE_SURFACE)),
            Triple(false, true, listOf(Color.Black, AMOLED_CARD_SURFACE, AMOLED_REFERENCE_SURFACE))
        )

        for ((isLight, isAmoled, surfaces) in modes) {
            for (seed in allSeeds) {
                val set = derivePriorityColorSet(seed = seed, isLight = isLight, isAmoled = isAmoled)

                val accentOnAccentRatio = wcagContrastRatio(set.onAccent, set.accent)
                assertTrue(
                    "onAccent/accent failed ($seed light=$isLight amoled=$isAmoled): $accentOnAccentRatio",
                    accentOnAccentRatio >= 4.5f
                )

                val onContainerRatio = wcagContrastRatio(set.onContainer, set.container)
                assertTrue(
                    "onContainer/container failed ($seed light=$isLight amoled=$isAmoled): $onContainerRatio",
                    onContainerRatio >= 4.5f
                )

                val accentOnContainerRatio = wcagContrastRatio(set.accent, set.container)
                assertTrue(
                    "accent/container failed ($seed light=$isLight amoled=$isAmoled): $accentOnContainerRatio",
                    accentOnContainerRatio >= 4.5f
                )

                for (surface in surfaces) {
                    val accentOnSurfaceRatio = wcagContrastRatio(set.accent, surface)
                    assertTrue(
                        "accent/surface failed ($seed on $surface light=$isLight amoled=$isAmoled): $accentOnSurfaceRatio",
                        accentOnSurfaceRatio >= 4.5f
                    )

                    val borderOnSurfaceRatio = wcagContrastRatio(set.border, surface)
                    assertTrue(
                        "border/surface failed ($seed on $surface light=$isLight amoled=$isAmoled): $borderOnSurfaceRatio",
                        borderOnSurfaceRatio >= 3.0f
                    )
                }
            }
        }
    }

    @Test
    fun builtInSemanticColorSetsMeetWcagAaAndNonTextContrastAcrossAllBackdrops() {
        val configs = listOf(
            Triple(true, BackgroundStyle.TEMPLATE_TONAL, LIGHT_CARD_SURFACE),
            Triple(true, BackgroundStyle.PURE_WHITE, Color.White),
            Triple(true, BackgroundStyle.MATERIAL_DYNAMIC, Color(0xFFE7ECF5)),
            Triple(false, BackgroundStyle.TEMPLATE_TONAL, DARK_REFERENCE_SURFACE),
            Triple(false, BackgroundStyle.PURE_BLACK, AMOLED_REFERENCE_SURFACE),
            Triple(false, BackgroundStyle.MATERIAL_DYNAMIC, DARK_REFERENCE_SURFACE)
        )

        for ((isLight, style, surface) in configs) {
            val semantics = resolveCalarmSemanticColors(
                isLight = isLight,
                backgroundStyle = style,
                surfaceContainer = surface
            )

            assertTrue(
                "inkMuted failed ($style light=$isLight) on $surface: ${wcagContrastRatio(semantics.inkMuted, surface)}",
                wcagContrastRatio(semantics.inkMuted, surface) >= 4.5f
            )

            for (tier in PriorityTier.entries) {
                val set = semantics.forTier(tier)
                assertTrue(
                    "$tier onAccent/accent failed ($style light=$isLight)",
                    wcagContrastRatio(set.onAccent, set.accent) >= 4.5f
                )
                assertTrue(
                    "$tier onContainer/container failed ($style light=$isLight)",
                    wcagContrastRatio(set.onContainer, set.container) >= 4.5f
                )
                assertTrue(
                    "$tier accent/container failed ($style light=$isLight): ${wcagContrastRatio(set.accent, set.container)}",
                    wcagContrastRatio(set.accent, set.container) >= 4.5f
                )
                assertTrue(
                    "$tier accent/surface failed ($style light=$isLight): ${wcagContrastRatio(set.accent, surface)}",
                    wcagContrastRatio(set.accent, surface) >= 4.5f
                )
                assertTrue(
                    "$tier border/surface failed ($style light=$isLight): ${wcagContrastRatio(set.border, surface)}",
                    wcagContrastRatio(set.border, surface) >= 3.0f
                )
            }
        }
    }
}
