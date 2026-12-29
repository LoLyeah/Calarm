package dev.calarm.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * BitChord-inspired living ambient glow canvas.
 * Renders smoothly drifting radial light orbs tinted by the active day template's accent color,
 * giving Liquid Glass surfaces rich luminous gradients to blur and refract.
 */
@Composable
fun DynamicAmbientBackground(
    accentColor: Color,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val primaryGlow by animateColorAsState(
        targetValue = accentColor,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "primaryGlow"
    )
    val secondaryGlow by animateColorAsState(
        targetValue = lerp(accentColor, Color(0xFF9E6BFF), 0.55f),
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "secondaryGlow"
    )
    val warmAccentGlow by animateColorAsState(
        targetValue = lerp(accentColor, Color(0xFF38D6B4), 0.6f),
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "warmGlow"
    )

    val infinite = rememberInfiniteTransition(label = "ambientOrbit")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientPhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF080B14))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left luminous orb (template primary)
            val orb1 = Offset(
                x = w * (0.24f + 0.12f * cos(phase)),
                y = h * (0.14f + 0.06f * sin(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.42f * intensity),
                        primaryGlow.copy(alpha = 0.14f * intensity),
                        Color.Transparent
                    ),
                    center = orb1,
                    radius = w * 0.92f
                ),
                radius = w * 0.92f,
                center = orb1
            )

            // Mid-right drifting orb (harmonic violet/secondary)
            val orb2 = Offset(
                x = w * (0.82f + 0.10f * sin(phase * 0.8f)),
                y = h * (0.42f + 0.09f * cos(phase * 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryGlow.copy(alpha = 0.30f * intensity),
                        secondaryGlow.copy(alpha = 0.08f * intensity),
                        Color.Transparent
                    ),
                    center = orb2,
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = orb2
            )

            // Bottom ambient glow (subtle reflection behind the floating nav bar & mini-bar)
            val orb3 = Offset(
                x = w * (0.36f + 0.14f * cos(phase + 1.9f)),
                y = h * (0.88f + 0.05f * sin(phase + 1.9f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        warmAccentGlow.copy(alpha = 0.24f * intensity),
                        Color.Transparent
                    ),
                    center = orb3,
                    radius = w * 0.8f
                ),
                radius = w * 0.8f,
                center = orb3
            )
        }
    }
}
