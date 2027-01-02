package dev.calarm.app.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
    val blurQuality = LocalBlurQuality.current
    val reducedMotion = LocalReducedMotion.current
    val surfaceColor = MaterialTheme.colorScheme.background
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerLow
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val animatedAccentState = animateColorAsState(
        targetValue = accentColor,
        animationSpec = if (reducedMotion) snap() else calarmFastEffectsSpec(),
        label = "backdropAccent"
    )

    val ambientEnabled = blurQuality != BlurQuality.SOLID_MATERIAL

    when (backgroundStyle) {
        BackgroundStyle.PURE_BLACK -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        }

        BackgroundStyle.PURE_WHITE -> {
            val baseBrush = remember {
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFF3F6FB)
                    )
                )
            }
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(baseBrush)
                    .ambientRefractionPools(
                        enabled = ambientEnabled,
                        primaryGlowProvider = { lerp(Color(0xFFDCE6FF), animatedAccentState.value, 0.25f) },
                        secondaryGlow = Color(0xFFE4F4EE),
                        alphaScale = 0.24f
                    )
            )
        }

        BackgroundStyle.MATERIAL_DYNAMIC -> {
            val baseBrush = remember(surfaceColor, surfaceVariant, primaryColor, isLight) {
                val topTint = lerp(surfaceColor, primaryColor, if (isLight) 0.08f else 0.12f)
                Brush.verticalGradient(
                    colors = listOf(topTint, surfaceColor, surfaceVariant)
                )
            }
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(baseBrush)
                    .ambientRefractionPools(
                        enabled = ambientEnabled,
                        primaryGlowProvider = { primaryColor },
                        secondaryGlow = tertiaryColor,
                        alphaScale = (if (isLight) 0.15f else 0.20f) * intensity.coerceAtMost(1.25f)
                    )
            )
        }

        BackgroundStyle.GRADIENT -> {
            val baseBrush = remember(gradientPreset) {
                Brush.linearGradient(
                    colors = listOf(
                        Color(gradientPreset.startArgb),
                        Color(gradientPreset.midArgb),
                        Color(gradientPreset.endArgb)
                    )
                )
            }
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(baseBrush)
                    .ambientRefractionPools(
                        enabled = ambientEnabled,
                        primaryGlowProvider = { animatedAccentState.value },
                        secondaryGlow = secondaryColor,
                        alphaScale = (if (isLight) 0.14f else 0.19f) * intensity.coerceAtMost(1.2f)
                    )
            )
        }

        BackgroundStyle.TEMPLATE_TONAL -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .templateTonalBackdrop(
                        isLight = isLight,
                        accentState = animatedAccentState,
                        secondaryGlow = secondaryColor,
                        intensity = intensity,
                        ambientEnabled = ambientEnabled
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
                                    ?: decodeSampledBitmap(file.absolutePath, maxDimension = 1920)?.asImageBitmap()?.also {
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
                    val fallbackBrush = remember(surfaceColor, primaryColor) {
                        Brush.verticalGradient(
                            colors = listOf(
                                lerp(surfaceColor, primaryColor, 0.10f),
                                surfaceColor
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(fallbackBrush)
                    )
                }
            }
        }
    }
}

private fun decodeSampledBitmap(path: String, maxDimension: Int): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
    var sampleSize = 1
    while (maxSide / sampleSize > maxDimension) {
        sampleSize *= 2
    }
    return BitmapFactory.decodeFile(
        path,
        BitmapFactory.Options().apply { inSampleSize = sampleSize }
    )
}

private fun Modifier.templateTonalBackdrop(
    isLight: Boolean,
    accentState: State<Color>,
    secondaryGlow: Color,
    intensity: Float,
    ambientEnabled: Boolean
): Modifier {
    val clampedIntensity = intensity.coerceAtMost(1.25f)
    val baseColor = if (isLight) Color(0xFFF5F7FB) else Color(0xFF0C1018)
    val topFraction = (if (isLight) 0.16f else 0.24f) * clampedIntensity
    val midFraction = (if (isLight) 0.06f else 0.10f) * clampedIntensity
    val poolAlpha = ((if (isLight) 0.18f else 0.24f) * clampedIntensity).coerceIn(0.05f, 0.30f)

    return drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val accent = accentState.value
        val top = lerp(baseColor, accent, topFraction)
        val mid = lerp(baseColor, accent, midFraction)
        drawRect(
            brush = Brush.verticalGradient(colors = listOf(top, mid, baseColor))
        )
        if (ambientEnabled) {
            val minDim = size.minDimension
            val primaryCenter = Offset(x = size.width * 0.22f, y = size.height * 0.15f)
            val primaryRadius = minDim * 0.85f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = poolAlpha), Color.Transparent),
                    center = primaryCenter,
                    radius = primaryRadius
                ),
                radius = primaryRadius,
                center = primaryCenter
            )
            val secondaryCenter = Offset(x = size.width * 0.82f, y = size.height * 0.74f)
            val secondaryRadius = minDim * 0.78f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryGlow.copy(alpha = poolAlpha * 0.82f), Color.Transparent),
                    center = secondaryCenter,
                    radius = secondaryRadius
                ),
                radius = secondaryRadius,
                center = secondaryCenter
            )
        }
    }
}

private fun Modifier.ambientRefractionPools(
    enabled: Boolean,
    primaryGlowProvider: () -> Color,
    secondaryGlow: Color,
    alphaScale: Float
): Modifier {
    if (!enabled || alphaScale <= 0f) return this
    val clampedAlpha = alphaScale.coerceIn(0.05f, 0.30f)
    return drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val minDim = size.minDimension
        val primaryCenter = Offset(x = size.width * 0.22f, y = size.height * 0.15f)
        val primaryRadius = minDim * 0.85f
        val primaryGlow = primaryGlowProvider()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow.copy(alpha = clampedAlpha), Color.Transparent),
                center = primaryCenter,
                radius = primaryRadius
            ),
            radius = primaryRadius,
            center = primaryCenter
        )

        val secondaryCenter = Offset(x = size.width * 0.82f, y = size.height * 0.74f)
        val secondaryRadius = minDim * 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryGlow.copy(alpha = clampedAlpha * 0.82f), Color.Transparent),
                center = secondaryCenter,
                radius = secondaryRadius
            ),
            radius = secondaryRadius,
            center = secondaryCenter
        )
    }
}
