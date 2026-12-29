package dev.calarm.app.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.getValue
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
        fontWeight = FontWeight.ExtraBold,
        fontSize = 62.sp,
        lineHeight = 66.sp,
        letterSpacing = (-2.2).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.9).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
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
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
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

    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "accentColor"
    )

    val colorScheme = when {
        backgroundStyle == BackgroundStyle.MATERIAL_DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
        }

        isLight -> {
            val deepPrimary = lerp(animatedAccent, Color(0xFF1F389C), 0.32f)
            val secondary = lerp(deepPrimary, Color(0xFF6750A4), 0.45f)
            val tertiary = Color(0xFF0E8F6E)
            lightColorScheme(
                primary = deepPrimary,
                onPrimary = Color.White,
                primaryContainer = lerp(Color(0xFFEEF2FF), deepPrimary, 0.18f),
                onPrimaryContainer = Color(0xFF0D1638),
                secondary = secondary,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE9ECF6),
                onSecondaryContainer = Color(0xFF181D2E),
                tertiary = tertiary,
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFD6F7EC),
                onTertiaryContainer = Color(0xFF053326),
                background = Color(0xFFF6F8FC),
                onBackground = Color(0xFF0E1320),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0E1320),
                surfaceVariant = Color(0xFFE9EEF7),
                onSurfaceVariant = Color(0xFF47526B),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF4F6FB),
                surfaceContainer = Color(0xFFECEFF7),
                surfaceContainerHigh = Color(0xFFE4E9F4),
                surfaceContainerHighest = Color(0xFFDCE2F0),
                outline = Color(0xFF8C97B0),
                outlineVariant = Color(0xFFD1D8E8),
                error = Color(0xFFD32F4F),
                onError = Color.White
            )
        }

        else -> {
            val secondaryAccent = lerp(animatedAccent, Color(0xFFA78BFA), 0.42f)
            val tertiaryAccent = Color(0xFF4CD4A9)
            val isAmoled = backgroundStyle == BackgroundStyle.PURE_BLACK
            val baseBg = if (isAmoled) Color(0xFF000000) else Color(0xFF0D1119)
            val surfLow = if (isAmoled) Color(0xFF0A0A0D) else Color(0xFF131823)
            val surfMid = if (isAmoled) Color(0xFF121216) else Color(0xFF1A202E)
            val surfHigh = if (isAmoled) Color(0xFF1A1B20) else Color(0xFF22293A)

            darkColorScheme(
                primary = animatedAccent,
                onPrimary = Color(0xFF060A14),
                primaryContainer = lerp(surfMid, animatedAccent, 0.30f),
                onPrimaryContainer = Color(0xFFF3F6FF),
                secondary = secondaryAccent,
                onSecondary = Color(0xFF090C16),
                secondaryContainer = lerp(surfMid, secondaryAccent, 0.24f),
                onSecondaryContainer = Color(0xFFECF0FF),
                tertiary = tertiaryAccent,
                onTertiary = Color(0xFF041711),
                tertiaryContainer = Color(0xFF122923),
                onTertiaryContainer = Color(0xFFD6FFF2),
                background = baseBg,
                onBackground = Color(0xFFF4F7FD),
                surface = surfLow,
                onSurface = Color(0xFFF4F7FD),
                surfaceVariant = surfMid,
                onSurfaceVariant = Color(0xFFA7B2C9),
                surfaceContainerLowest = baseBg,
                surfaceContainerLow = surfLow,
                surfaceContainer = surfMid,
                surfaceContainerHigh = surfHigh,
                surfaceContainerHighest = lerp(surfHigh, Color.White, 0.06f),
                outline = Color(0xFF4A556E),
                outlineVariant = Color(0xFF293142),
                error = Color(0xFFFF6E7A),
                onError = Color(0xFF290006)
            )
        }
    }

    CompositionLocalProvider(
        LocalHazeState provides hazeState,
        LocalBlurQuality provides blurQuality,
        LocalIsLightTheme provides isLight
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = CalarmTypography,
            shapes = CalarmExpressiveShapes,
            motionScheme = MotionScheme.expressive(),
            content = content
        )
    }
}
