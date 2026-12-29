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

    val secondaryAccent = lerp(animatedAccent, Color(0xFFA78BFA), 0.48f)
    val tertiaryAccent = lerp(animatedAccent, Color(0xFF4CD4A9), 0.55f)
    val primaryContainer = lerp(Color(0xFF151C30), animatedAccent, 0.36f)
    val surfaceTinted = lerp(Color(0xFF121828), animatedAccent, 0.10f)
    val onSurfaceTinted = lerp(Color(0xFFB8C4E0), animatedAccent, 0.16f)

    val colorScheme = darkColorScheme(
        primary = animatedAccent,
        onPrimary = Color(0xFF060A14),
        primaryContainer = primaryContainer,
        onPrimaryContainer = Color(0xFFF3F6FF),
        secondary = secondaryAccent,
        onSecondary = Color(0xFF090C16),
        secondaryContainer = lerp(Color(0xFF181E32), secondaryAccent, 0.28f),
        onSecondaryContainer = Color(0xFFECF0FF),
        tertiary = tertiaryAccent,
        onTertiary = Color(0xFF041711),
        tertiaryContainer = lerp(Color(0xFF122324), tertiaryAccent, 0.28f),
        onTertiaryContainer = Color(0xFFD6FFF2),
        background = Color(0xFF070A12),
        onBackground = Color(0xFFF5F8FF),
        surface = Color(0xFF0C101C),
        onSurface = Color(0xFFF5F8FF),
        surfaceVariant = surfaceTinted,
        onSurfaceVariant = onSurfaceTinted,
        surfaceContainerLowest = Color(0xFF060810),
        surfaceContainerLow = Color(0xFF0F1424),
        surfaceContainer = Color(0xFF151C30),
        surfaceContainerHigh = Color(0xFF1E263E),
        surfaceContainerHighest = Color(0xFF283250),
        outline = Color(0xFF424E72),
        outlineVariant = Color(0xFF28314C),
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
