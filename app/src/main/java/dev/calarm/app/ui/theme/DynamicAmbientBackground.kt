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
 * Luminous Liquid Aura backdrop designed to refract through Liquid Glass surfaces.
 * Shifts smoothly with the active day template's accent hue using expressive spring physics.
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
    val harmonicGlow by animateColorAsState(
        targetValue = lerp(accentColor, Color(0xFFA78BFA), 0.52f),
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "harmonicGlow"
    )
    val causticGlow by animateColorAsState(
        targetValue = lerp(accentColor, Color(0xFF4CD4A9), 0.65f),
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "causticGlow"
    )

    val infinite = rememberInfiniteTransition(label = "liquidAura")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auraPhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF090D19),
                        Color(0xFF060912),
                        Color(0xFF080C17)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Upper-left luminous liquid light pool
            val orb1 = Offset(
                x = w * (0.18f + 0.14f * cos(phase)),
                y = h * (0.11f + 0.05f * sin(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.50f * intensity),
                        primaryGlow.copy(alpha = 0.16f * intensity),
                        Color.Transparent
                    ),
                    center = orb1,
                    radius = w * 0.96f
                ),
                radius = w * 0.96f,
                center = orb1
            )

            // Center-right refracted prism glow
            val orb2 = Offset(
                x = w * (0.86f + 0.10f * sin(phase * 0.75f)),
                y = h * (0.38f + 0.08f * cos(phase * 0.75f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        harmonicGlow.copy(alpha = 0.36f * intensity),
                        harmonicGlow.copy(alpha = 0.10f * intensity),
                        Color.Transparent
                    ),
                    center = orb2,
                    radius = w * 0.88f
                ),
                radius = w * 0.88f,
                center = orb2
            )

            // Lower caustic horizon pool feeding the floating Liquid Glass dock
            val orb3 = Offset(
                x = w * (0.42f + 0.16f * cos(phase + 2.1f)),
                y = h * (0.90f + 0.04f * sin(phase + 2.1f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        causticGlow.copy(alpha = 0.30f * intensity),
                        causticGlow.copy(alpha = 0.07f * intensity),
                        Color.Transparent
                    ),
                    center = orb3,
                    radius = w * 0.86f
                ),
                radius = w * 0.86f,
                center = orb3
            )
        }
    }
}
