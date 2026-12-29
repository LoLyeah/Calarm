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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.calarm.app.BuildConfig
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.LiquidGlassSurface

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    state: CalarmUiState,
    onSetBlurQuality: (BlurQuality) -> Unit,
    onSetDynamicAmbient: (Boolean) -> Unit,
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

        // Liquid Glass & Material 3 Expressive Engine
        item(key = "visual_engine") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                tintAlpha = 0.56f
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Liquid Glass & Motion", style = MaterialTheme.typography.titleLarge)
                    }

                    BlurQuality.entries.forEach { quality ->
                        val selected = prefs.blurQuality == quality
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.04f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) accent else Color.White.copy(alpha = 0.10f),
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dynamic template aura", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tint the liquid backdrop using the active template's color",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.dynamicTemplateAmbient,
                            onCheckedChange = onSetDynamicAmbient
                        )
                    }
                }
            }
        }

        // Alarm & Delay Defaults
        item(key = "alarm_defaults") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                tintAlpha = 0.56f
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
                                        containerColor = Color.White.copy(alpha = 0.08f),
                                        contentColor = Color.White,
                                        checkedContainerColor = accent,
                                        checkedContentColor = Color(0xFF060A14)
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
                                        containerColor = Color.White.copy(alpha = 0.08f),
                                        contentColor = Color.White,
                                        checkedContainerColor = accent,
                                        checkedContentColor = Color(0xFF060A14)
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
                tintAlpha = 0.56f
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
                                contentColor = Color(0xFF060A14)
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
                tintAlpha = 0.50f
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
                            .background(accent.copy(alpha = 0.22f)),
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
