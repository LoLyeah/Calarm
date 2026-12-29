package dev.calarm.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.calarm.app.domain.model.BlurQuality
import dev.chrisbanes.haze.HazeState

val LocalHazeState = compositionLocalOf<HazeState> {
    error("LocalHazeState not provided")
}

val LocalBlurQuality = compositionLocalOf { BlurQuality.LIQUID_GLASS }

val CalarmExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

val CalarmTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 56.sp,
        lineHeight = 62.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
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
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.35.sp
    )
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalarmTheme(
    accentColor: Color = Color(0xFF6B8AFF),
    blurQuality: BlurQuality = BlurQuality.LIQUID_GLASS,
    hazeState: HazeState,
    content: @Composable () -> Unit
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "accentColor"
    )

    val secondaryAccent = lerp(animatedAccent, Color(0xFFB388FF), 0.45f)
    val tertiaryAccent = lerp(animatedAccent, Color(0xFF4CD4A9), 0.5f)
    val primaryContainer = lerp(Color(0xFF141827), animatedAccent, 0.34f)
    val surfaceTinted = lerp(Color(0xFF121624), animatedAccent, 0.08f)

    val colorScheme = darkColorScheme(
        primary = animatedAccent,
        onPrimary = Color(0xFF070B14),
        primaryContainer = primaryContainer,
        onPrimaryContainer = Color(0xFFF0F4FF),
        secondary = secondaryAccent,
        onSecondary = Color(0xFF0A0D18),
        secondaryContainer = lerp(Color(0xFF171B2C), secondaryAccent, 0.25f),
        onSecondaryContainer = Color(0xFFEAEFFF),
        tertiary = tertiaryAccent,
        onTertiary = Color(0xFF061510),
        background = Color(0xFF090C15),
        onBackground = Color(0xFFF3F6FF),
        surface = Color(0xFF0E121E),
        onSurface = Color(0xFFF3F6FF),
        surfaceVariant = surfaceTinted,
        onSurfaceVariant = Color(0xFFB3BDDA),
        surfaceContainerLowest = Color(0xFF080A12),
        surfaceContainerLow = Color(0xFF101422),
        surfaceContainer = Color(0xFF161B2C),
        surfaceContainerHigh = Color(0xFF1E2438),
        surfaceContainerHighest = Color(0xFF283049),
        outline = Color(0xFF3E4868),
        outlineVariant = Color(0xFF262D44),
        error = Color(0xFFFF6E7A),
        onError = Color(0xFF290006)
    )

    CompositionLocalProvider(
        LocalHazeState provides hazeState,
        LocalBlurQuality provides blurQuality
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
