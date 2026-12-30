package dev.calarm.app.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.GradientPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private object WallpaperBitmapCache {
    private var cachedKey: Pair<String, Long>? = null
    private var cachedBitmap: ImageBitmap? = null

    @Synchronized
    fun get(path: String, lastModified: Long): ImageBitmap? =
        if (cachedKey == (path to lastModified)) cachedBitmap else null

    @Synchronized
    fun put(path: String, lastModified: Long, bitmap: ImageBitmap) {
        cachedKey = path to lastModified
        cachedBitmap = bitmap
    }

    @Synchronized
    fun clear() {
        cachedKey = null
        cachedBitmap = null
    }
}

@Composable
fun DynamicAmbientBackground(
    accentColor: Color,
    modifier: Modifier = Modifier,
    backgroundStyle: BackgroundStyle = BackgroundStyle.MATERIAL_DYNAMIC,
    gradientPreset: GradientPreset = GradientPreset.SLATE_MIST,
    customWallpaperPath: String? = null,
    wallpaperDimAlpha: Float = 0.35f,
    minScrimAlpha: Float = 0f,
    intensity: Float = 1f
) {
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val blurQuality = LocalBlurQuality.current
    val surfaceColor = MaterialTheme.colorScheme.background
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerLow
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = calarmDefaultEffectsSpec(),
        label = "backdropAccent"
    )

    val driftProgress = if (
        reducedMotion ||
        blurQuality == BlurQuality.SOLID_MATERIAL ||
        backgroundStyle == BackgroundStyle.PURE_BLACK ||
        backgroundStyle == BackgroundStyle.CUSTOM_WALLPAPER
    ) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "ambientBloom")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14_000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ambientBloomDrift"
        ).value
    }

    when (backgroundStyle) {
        BackgroundStyle.PURE_BLACK -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        }

        BackgroundStyle.PURE_WHITE -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFFFFF),
                                Color(0xFFF3F6FB)
                            )
                        )
                    )
                    .ambientRefractionPools(
                        enabled = blurQuality != BlurQuality.SOLID_MATERIAL,
                        primaryGlow = lerp(Color(0xFFDCE6FF), animatedAccent, 0.25f),
                        secondaryGlow = Color(0xFFE4F4EE),
                        alphaScale = 0.24f,
                        drift = driftProgress
                    )
            )
        }

        BackgroundStyle.MATERIAL_DYNAMIC -> {
            val topTint = lerp(surfaceColor, primaryColor, if (isLight) 0.08f else 0.12f)
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(topTint, surfaceColor, surfaceVariant)
                        )
                    )
                    .ambientRefractionPools(
                        enabled = blurQuality != BlurQuality.SOLID_MATERIAL,
                        primaryGlow = primaryColor,
                        secondaryGlow = tertiaryColor,
                        alphaScale = (if (isLight) 0.15f else 0.20f) * intensity.coerceAtMost(1.25f),
                        drift = driftProgress
                    )
            )
        }

        BackgroundStyle.GRADIENT -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(gradientPreset.startArgb),
                                Color(gradientPreset.midArgb),
                                Color(gradientPreset.endArgb)
                            )
                        )
                    )
                    .ambientRefractionPools(
                        enabled = blurQuality != BlurQuality.SOLID_MATERIAL,
                        primaryGlow = animatedAccent,
                        secondaryGlow = secondaryColor,
                        alphaScale = (if (isLight) 0.14f else 0.19f) * intensity.coerceAtMost(1.2f),
                        drift = driftProgress
                    )
            )
        }

        BackgroundStyle.TEMPLATE_TONAL -> {
            val base = if (isLight) Color(0xFFF5F7FB) else Color(0xFF0C1018)
            val top = lerp(base, animatedAccent, (if (isLight) 0.16f else 0.24f) * intensity.coerceAtMost(1.2f))
            val mid = lerp(base, animatedAccent, (if (isLight) 0.06f else 0.10f) * intensity.coerceAtMost(1.2f))
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(top, mid, base)
                        )
                    )
                    .ambientRefractionPools(
                        enabled = blurQuality != BlurQuality.SOLID_MATERIAL,
                        primaryGlow = animatedAccent,
                        secondaryGlow = secondaryColor,
                        alphaScale = (if (isLight) 0.18f else 0.24f) * intensity.coerceAtMost(1.25f),
                        drift = driftProgress
                    )
            )
        }

        BackgroundStyle.CUSTOM_WALLPAPER -> {
            val wallpaperBitmap by produceState<ImageBitmap?>(initialValue = null, customWallpaperPath) {
                value = if (customWallpaperPath.isNullOrBlank()) {
                    WallpaperBitmapCache.clear()
                    null
                } else {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val file = File(customWallpaperPath)
                            if (!file.exists()) {
                                WallpaperBitmapCache.clear()
                                null
                            } else {
                                val modTime = file.lastModified()
                                WallpaperBitmapCache.get(file.absolutePath, modTime)
                                    ?: BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()?.also {
                                        WallpaperBitmapCache.put(file.absolutePath, modTime, it)
                                    }
                            }
                        }.getOrNull()
                    }
                }
            }

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(surfaceColor)
            ) {
                if (wallpaperBitmap != null) {
                    Image(
                        bitmap = wallpaperBitmap!!,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    val scrimBase = if (isLight) Color.White else Color.Black
                    val effectiveScrim = maxOf(wallpaperDimAlpha, minScrimAlpha).coerceIn(0f, 0.90f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(scrimBase.copy(alpha = effectiveScrim))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        lerp(surfaceColor, primaryColor, 0.10f),
                                        surfaceColor
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

private fun Modifier.ambientRefractionPools(
    enabled: Boolean,
    primaryGlow: Color,
    secondaryGlow: Color,
    alphaScale: Float,
    drift: Float
): Modifier {
    if (!enabled || alphaScale <= 0f) return this
    val clampedAlpha = alphaScale.coerceIn(0.05f, 0.30f)
    return drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val minDim = size.minDimension
        val primaryCenter = Offset(
            x = size.width * (0.18f + 0.10f * drift),
            y = size.height * (0.12f + 0.06f * (1f - drift))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = clampedAlpha),
                    Color.Transparent
                ),
                center = primaryCenter,
                radius = minDim * 0.85f
            ),
            radius = minDim * 0.85f,
            center = primaryCenter
        )

        val secondaryCenter = Offset(
            x = size.width * (0.86f - 0.09f * drift),
            y = size.height * (0.78f - 0.07f * drift)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryGlow.copy(alpha = clampedAlpha * 0.82f),
                    Color.Transparent
                ),
                center = secondaryCenter,
                radius = minDim * 0.78f
            ),
            radius = minDim * 0.78f,
            center = secondaryCenter
        )
    }
}
