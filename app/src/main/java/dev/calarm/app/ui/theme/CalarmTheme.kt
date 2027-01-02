package dev.calarm.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.GradientPreset
import dev.calarm.app.domain.model.ThemePolarity
import dev.chrisbanes.haze.HazeState

val LocalHazeState = compositionLocalOf<HazeState> {
    error("LocalHazeState not provided")
}

val LocalBlurQuality = compositionLocalOf { BlurQuality.LIQUID_GLASS }

val LocalIsLightTheme = compositionLocalOf { false }

val LocalBottomChromePadding = compositionLocalOf { 118.dp }

val Typography.alertClockHero: TextStyle
    get() = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 76.sp,
        lineHeight = 80.sp,
        letterSpacing = (-2.8).sp,
        fontFeatureSettings = "tnum"
    )

val CalarmExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(38.dp)
)

val CalarmTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1.8).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum"
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp,
        fontFeatureSettings = "tnum"
    ),
    displayLargeEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 58.sp,
        lineHeight = 62.sp,
        letterSpacing = (-2.2).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMediumEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.4).sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmallEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLargeEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.0).sp
    ),
    headlineMediumEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmallEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLargeEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMediumEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmallEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyLargeEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMediumEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum"
    ),
    bodySmallEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLargeEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMediumEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmallEmphasized = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.45.sp,
        fontFeatureSettings = "tnum"
    )
)

fun resolveIsLightTheme(
    backgroundStyle: BackgroundStyle,
    gradientPreset: GradientPreset,
    themePolarity: ThemePolarity,
    wallpaperUseLightText: Boolean,
    systemDark: Boolean
): Boolean = when (backgroundStyle) {
    BackgroundStyle.PURE_WHITE -> true
    BackgroundStyle.PURE_BLACK -> false
    BackgroundStyle.GRADIENT -> gradientPreset.isLight
    BackgroundStyle.CUSTOM_WALLPAPER -> !wallpaperUseLightText
    BackgroundStyle.MATERIAL_DYNAMIC, BackgroundStyle.TEMPLATE_TONAL -> when (themePolarity) {
        ThemePolarity.LIGHT -> true
        ThemePolarity.DARK -> false
        ThemePolarity.SYSTEM -> !systemDark
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalarmTheme(
    accentColor: Color = Color(0xFF5B7FFF),
    blurQuality: BlurQuality = BlurQuality.LIQUID_GLASS,
    backgroundStyle: BackgroundStyle = BackgroundStyle.MATERIAL_DYNAMIC,
    gradientPreset: GradientPreset = GradientPreset.SLATE_MIST,
    themePolarity: ThemePolarity = ThemePolarity.SYSTEM,
    wallpaperUseLightText: Boolean = true,
    hazeState: HazeState,
    adaptiveInfo: CalarmAdaptiveInfo = rememberCalarmAdaptiveInfo(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isLight = resolveIsLightTheme(
        backgroundStyle = backgroundStyle,
        gradientPreset = gradientPreset,
        themePolarity = themePolarity,
        wallpaperUseLightText = wallpaperUseLightText,
        systemDark = systemDark
    )

    val reducedMotion = rememberReducedMotionState()
    val safeAccent = accentColor.copy(alpha = 1f)

    val colorScheme = remember(backgroundStyle, isLight, safeAccent, context) {
        when {
            backgroundStyle == BackgroundStyle.MATERIAL_DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
            }

            isLight -> {
                val deepPrimary = safeAccent.ensureContrastOn(LIGHT_REFERENCE_SURFACE, minRatio = 4.5f)
                val secondary = lerp(deepPrimary, Color(0xFF6750A4), 0.38f)
                    .ensureContrastOn(LIGHT_REFERENCE_SURFACE, minRatio = 4.5f)
                val primaryContainer = lerp(Color(0xFFF3F6FC), deepPrimary, 0.14f)
                val onPrimaryContainer = lerp(Color(0xFF090D16), deepPrimary, 0.25f)
                    .ensureContrastOn(primaryContainer, minRatio = 7.0f)
                val tertiary = Color(0xFF0A6B50)
                lightColorScheme(
                    primary = deepPrimary,
                    onPrimary = deepPrimary.accessibleInkColor(),
                    primaryContainer = primaryContainer,
                    onPrimaryContainer = onPrimaryContainer,
                    secondary = secondary,
                    onSecondary = secondary.accessibleInkColor(),
                    secondaryContainer = Color(0xFFE9ECF6),
                    onSecondaryContainer = Color(0xFF181D2E),
                    tertiary = tertiary,
                    onTertiary = tertiary.accessibleInkColor(),
                    tertiaryContainer = Color(0xFFDCF5EC),
                    onTertiaryContainer = Color(0xFF053628),
                    background = Color(0xFFF5F7FB),
                    onBackground = Color(0xFF0E1422),
                    surface = Color(0xFFFFFFFF),
                    onSurface = Color(0xFF0E1422),
                    surfaceVariant = Color(0xFFE7ECF5),
                    onSurfaceVariant = Color(0xFF455068),
                    surfaceContainerLowest = Color(0xFFFFFFFF),
                    surfaceContainerLow = Color(0xFFEEF2F8),
                    surfaceContainer = Color(0xFFE7ECF5),
                    surfaceContainerHigh = Color(0xFFDFE6F2),
                    surfaceContainerHighest = Color(0xFFD6DFEE),
                    outline = Color(0xFF68758E),
                    outlineVariant = Color(0xFFC5CFE2),
                    error = Color(0xFFB81934),
                    onError = Color(0xFFF8FAFF),
                    errorContainer = Color(0xFFFDE8EC),
                    onErrorContainer = Color(0xFF540615)
                )
            }

            else -> {
                val isAmoled = backgroundStyle == BackgroundStyle.PURE_BLACK
                val baseBg = if (isAmoled) Color(0xFF000000) else Color(0xFF0D1119)
                val surfLow = if (isAmoled) Color(0xFF0A0B0F) else Color(0xFF131823)
                val surfMid = if (isAmoled) Color(0xFF12141B) else Color(0xFF1A202E)
                val surfHigh = if (isAmoled) Color(0xFF1B1E28) else Color(0xFF232B3D)
                val resolvedPrimary = safeAccent.ensureContrastOn(surfHigh, minRatio = 4.5f)
                val secondaryAccent = lerp(resolvedPrimary, Color(0xFFA78BFA), 0.38f)
                    .ensureContrastOn(surfHigh, minRatio = 4.5f)
                val primaryContainer = lerp(surfMid, resolvedPrimary, 0.24f)
                val onPrimaryContainer = lerp(Color(0xFFF8FAFF), resolvedPrimary, 0.18f)
                    .ensureContrastOn(primaryContainer, minRatio = 7.0f)
                val secondaryContainer = lerp(surfMid, secondaryAccent, 0.20f)
                val onSecondaryContainer = lerp(Color(0xFFF8FAFF), secondaryAccent, 0.18f)
                    .ensureContrastOn(secondaryContainer, minRatio = 7.0f)
                val tertiaryAccent = Color(0xFF4CD4A9)

                darkColorScheme(
                    primary = resolvedPrimary,
                    onPrimary = resolvedPrimary.accessibleInkColor(),
                    primaryContainer = primaryContainer,
                    onPrimaryContainer = onPrimaryContainer,
                    secondary = secondaryAccent,
                    onSecondary = secondaryAccent.accessibleInkColor(),
                    secondaryContainer = secondaryContainer,
                    onSecondaryContainer = onSecondaryContainer,
                    tertiary = tertiaryAccent,
                    onTertiary = tertiaryAccent.accessibleInkColor(),
                    tertiaryContainer = Color(0xFF102B23),
                    onTertiaryContainer = Color(0xFFC7F9E8),
                    background = baseBg,
                    onBackground = Color(0xFFF3F6FC),
                    surface = surfLow,
                    onSurface = Color(0xFFF3F6FC),
                    surfaceVariant = surfMid,
                    onSurfaceVariant = Color(0xFFA6B2C9),
                    surfaceContainerLowest = baseBg,
                    surfaceContainerLow = surfLow,
                    surfaceContainer = surfMid,
                    surfaceContainerHigh = surfHigh,
                    surfaceContainerHighest = lerp(surfHigh, Color.White, 0.06f),
                    outline = Color(0xFF6B7792),
                    outlineVariant = Color(0xFF293142),
                    error = Color(0xFFFF7582),
                    onError = Color(0xFF290006),
                    errorContainer = Color(0xFF331218),
                    onErrorContainer = Color(0xFFFFDCE0)
                )
            }
        }
    }

    val semanticColors = remember(isLight, backgroundStyle, colorScheme.surfaceContainer) {
        resolveCalarmSemanticColors(
            isLight = isLight,
            backgroundStyle = backgroundStyle,
            surfaceContainer = colorScheme.surfaceContainer
        )
    }

    CompositionLocalProvider(
        LocalHazeState provides hazeState,
        LocalBlurQuality provides blurQuality,
        LocalIsLightTheme provides isLight,
        LocalCalarmColors provides semanticColors,
        LocalReducedMotion provides reducedMotion,
        LocalCalarmAdaptive provides adaptiveInfo
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = CalarmTypography,
            shapes = CalarmExpressiveShapes,
            motionScheme = MotionScheme.expressive()
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onSurface,
                content = content
            )
        }
    }
}
