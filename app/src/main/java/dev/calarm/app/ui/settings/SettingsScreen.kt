package dev.calarm.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.calarm.app.BuildConfig
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.GradientPreset
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.ThemePolarity
import dev.calarm.app.service.DeviceIslandInfo
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.LiquidGlassSurface
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    state: CalarmUiState,
    deviceIslandInfo: DeviceIslandInfo,
    canPostPromotedLiveUpdates: Boolean,
    onSetLiveIslandWindow: (LiveIslandWindow) -> Unit,
    onTestLiveIsland: () -> Unit,
    onOpenLiveIslandSettings: () -> Unit,
    onSetBackgroundStyle: (BackgroundStyle) -> Unit,
    onSetGradientPreset: (GradientPreset) -> Unit,
    onSetThemePolarity: (ThemePolarity) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onSetWallpaperDimAlpha: (Float) -> Unit,
    onSetWallpaperUseLightText: (Boolean) -> Unit,
    onSetBlurQuality: (BlurQuality) -> Unit,
    onSet24HourClock: (Boolean) -> Unit,
    onSetDefaultSnooze: (Int) -> Unit,
    onSetDefaultDelay: (Int) -> Unit,
    onPreviewAlarmRing: (vibrateOnly: Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val accent = MaterialTheme.colorScheme.primary
    val bottomClearance = if (state.nextUpcoming != null) 202.dp else 118.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Backdrop Studio — User-selectable backgrounds (no forced dark neon blobs)
        item(key = "backdrop_studio") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                tintAlpha = 0.58f
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Backdrop & Contrast", style = MaterialTheme.typography.titleLarge)
                    }

                    // 2x3 Visual Backdrop Selector Grid
                    val rows = BackgroundStyle.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                pair.forEach { style ->
                                    val selected = prefs.backgroundStyle == style
                                    BackdropStyleTile(
                                        style = style,
                                        selected = selected,
                                        accent = accent,
                                        onClick = { onSetBackgroundStyle(style) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Contextual options depending on selected Backdrop Style
                    when (prefs.backgroundStyle) {
                        BackgroundStyle.MATERIAL_DYNAMIC, BackgroundStyle.TEMPLATE_TONAL -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Surface polarity", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemePolarity.entries.forEach { polarity ->
                                        ToggleButton(
                                            checked = prefs.themePolarity == polarity,
                                            onCheckedChange = { onSetThemePolarity(polarity) },
                                            modifier = Modifier.weight(1f),
                                            colors = ToggleButtonDefaults.colors(
                                                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                checkedContainerColor = accent,
                                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        ) {
                                            Text(polarity.displayName, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }

                        BackgroundStyle.GRADIENT -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Studio gradient preset", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(GradientPreset.entries) { preset ->
                                        val selected = prefs.gradientPreset == preset
                                        Column(
                                            modifier = Modifier
                                                .width(108.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(18.dp)
                                                )
                                                .clickable { onSetGradientPreset(preset) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(54.dp)
                                                    .background(
                                                        Brush.linearGradient(
                                                            colors = listOf(
                                                                Color(preset.startArgb),
                                                                Color(preset.midArgb),
                                                                Color(preset.endArgb)
                                                            )
                                                        )
                                                    )
                                            )
                                            Text(
                                                text = preset.displayName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        BackgroundStyle.CUSTOM_WALLPAPER -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onPickWallpaper,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (prefs.customWallpaperPath == null) "Choose Photo" else "Change Photo",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (prefs.customWallpaperPath != null) {
                                        OutlinedButton(
                                            onClick = onClearWallpaper,
                                            shape = RoundedCornerShape(18.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove wallpaper")
                                        }
                                    }
                                }

                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Contrast scrim", style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            "${(prefs.wallpaperDimAlpha * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Slider(
                                        value = prefs.wallpaperDimAlpha,
                                        onValueChange = onSetWallpaperDimAlpha,
                                        valueRange = 0f..0.80f
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ToggleButton(
                                        checked = prefs.wallpaperUseLightText,
                                        onCheckedChange = { onSetWallpaperUseLightText(true) },
                                        modifier = Modifier.weight(1f),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = accent,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text("Dark Glass / Light Text", style = MaterialTheme.typography.labelSmall)
                                    }
                                    ToggleButton(
                                        checked = !prefs.wallpaperUseLightText,
                                        onCheckedChange = { onSetWallpaperUseLightText(false) },
                                        modifier = Modifier.weight(1f),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = accent,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text("Bright Glass / Dark Text", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        BackgroundStyle.PURE_BLACK, BackgroundStyle.PURE_WHITE -> Unit
                    }
                }
            }
        }

        // Live Island / Origin Island / Now Bar / Hyper Island Card
        item(key = "live_island") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                tintAlpha = 0.58f
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SmartButton, contentDescription = null, tint = accent)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(deviceIslandInfo.featureName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    deviceIslandInfo.osName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (canPostPromotedLiveUpdates) Color(0xFF1FBF92).copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                )
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (canPostPromotedLiveUpdates) "Ready" else "Allow in OS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (canPostPromotedLiveUpdates) Color(0xFF1FBF92) else MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Text(
                        text = deviceIslandInfo.setupHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Supports Vivo Origin Island, Samsung Now Bar, Xiaomi Hyper Island, OPPO/OnePlus/Realme Live Alerts, Honor Magic Capsule & Android 16 Live Updates.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("When to show live countdown capsule", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiveIslandWindow.entries.forEach { window ->
                                ToggleButton(
                                    checked = prefs.liveIslandWindow == window,
                                    onCheckedChange = { onSetLiveIslandWindow(window) },
                                    colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        checkedContainerColor = accent,
                                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text(window.displayName, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onTestLiveIsland,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("Test Capsule", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onOpenLiveIslandSettings,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text("OS Permission")
                        }
                    }
                }
            }
        }

        // Liquid Glass & Blur Quality
        item(key = "visual_engine") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                tintAlpha = 0.58f
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Liquid Glass Surface", style = MaterialTheme.typography.titleLarge)
                    }

                    BlurQuality.entries.forEach { quality ->
                        val selected = prefs.blurQuality == quality
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable { onSetBlurQuality(quality) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(quality.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    quality.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Alarm & Delay Defaults
        item(key = "alarm_defaults") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                tintAlpha = 0.58f
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Alarm & Delay Defaults", style = MaterialTheme.typography.titleLarge)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("24-hour clock", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = prefs.use24HourClock,
                            onCheckedChange = onSet24HourClock
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Default quick delay", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 30).forEach { mins ->
                                ToggleButton(
                                    checked = prefs.defaultQuickDelayMinutes == mins,
                                    onCheckedChange = { onSetDefaultDelay(mins) },
                                    colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        checkedContainerColor = accent,
                                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text("+${mins}m")
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Default snooze duration", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 20, 30).forEach { mins ->
                                ToggleButton(
                                    checked = prefs.defaultSnoozeMinutes == mins,
                                    onCheckedChange = { onSetDefaultSnooze(mins) },
                                    colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        checkedContainerColor = accent,
                                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text("${mins}m")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Test Ringing & Permissions
        item(key = "test_and_perms") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                tintAlpha = 0.58f
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Test & Reliability", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Preview the full-screen Liquid Glass ringing dial or verify exact alarm permissions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onPreviewAlarmRing(false) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Test Alarm", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onPreviewAlarmRing(true) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Test Vibrate")
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestPermissions,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("Check Alarm & Notification Permissions")
                    }
                }
            }
        }

        // Open Source Card
        item(key = "about") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                tintAlpha = 0.52f
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = accent)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Calarm v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Free & Open Source • GNU GPL v3.0 • Liquid Glass × Material 3 Expressive",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackdropStyleTile(
    style: BackgroundStyle,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatchBrush = when (style) {
        BackgroundStyle.MATERIAL_DYNAMIC -> Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceContainerHigh)
        )
        BackgroundStyle.PURE_BLACK -> Brush.linearGradient(listOf(Color.Black, Color(0xFF141418)))
        BackgroundStyle.PURE_WHITE -> Brush.linearGradient(listOf(Color.White, Color(0xFFEAEEF6)))
        BackgroundStyle.GRADIENT -> Brush.linearGradient(
            listOf(Color(0xFF0E131D), Color(0xFF1E324B), Color(0xFF152822))
        )
        BackgroundStyle.TEMPLATE_TONAL -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.45f), MaterialTheme.colorScheme.surfaceContainer)
        )
        BackgroundStyle.CUSTOM_WALLPAPER -> Brush.linearGradient(
            listOf(Color(0xFF394A6D), Color(0xFF526D82), Color(0xFF9DB2BF))
        )
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) accent.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(swatchBrush)
                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = if (style == BackgroundStyle.PURE_WHITE) Color(0xFF0E1320) else Color.White,
                    modifier = Modifier
                        .padding(end = 7.dp)
                        .size(18.dp)
                )
            }
        }
        Column {
            Text(
                text = style.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = style.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
