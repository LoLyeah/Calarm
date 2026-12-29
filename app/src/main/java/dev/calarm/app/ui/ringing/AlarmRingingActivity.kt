package dev.calarm.app.ui.ringing

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.data.prefs.UserPreferencesRepository
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.policy.SafetyNetStateMachine
import dev.calarm.app.service.AlarmReceiver
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.theme.CalarmTheme
import dev.calarm.app.ui.theme.DynamicAmbientBackground
import dev.calarm.app.ui.theme.LocalHazeState
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.random.Random

@AndroidEntryPoint
class AlarmRingingActivity : ComponentActivity() {

    @Inject
    lateinit var prefsRepo: UserPreferencesRepository

    private var currentPayload by mutableStateOf<AlarmTriggerPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenDisplay()

        val initialPayload = AlarmTriggerPayload.fromIntent(intent)
            ?: AlarmRingingService.activeAlarm.value

        if (initialPayload == null) {
            finish()
            return
        }
        currentPayload = initialPayload

        setContent {
            val prefs by prefsRepo.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
            val livePayload by AlarmRingingService.activeAlarm.collectAsStateWithLifecycle()
            val payload = livePayload ?: currentPayload
            if (payload == null) {
                LaunchedEffect(Unit) { finish() }
                return@setContent
            }

            BackHandler(enabled = payload.priorityTier == PriorityTier.VERY_HIGH) { }

            val hazeState = rememberHazeState()
            val accent = Color(payload.accentColorArgb)
            CalarmTheme(
                accentColor = accent,
                blurQuality = prefs.blurQuality,
                backgroundStyle = prefs.backgroundStyle,
                gradientPreset = prefs.gradientPreset,
                themePolarity = prefs.themePolarity,
                wallpaperUseLightText = prefs.wallpaperUseLightText,
                hazeState = hazeState
            ) {
                AlarmRingingScreen(
                    payload = payload,
                    prefs = prefs,
                    onDismiss = {
                        if (payload.priorityTier == PriorityTier.VERY_HIGH) {
                            sendActionBroadcast(
                                action = AlarmReceiver.ACTION_CONFIRM_VERY_HIGH,
                                payload = payload,
                                confirmationAction = SafetyNetStateMachine.ACTION_IM_ON_IT
                            )
                        } else {
                            sendActionBroadcast(AlarmReceiver.ACTION_DISMISS, payload)
                        }
                        finish()
                    },
                    onSnooze = { minutes ->
                        sendActionBroadcast(AlarmReceiver.ACTION_SNOOZE, payload, minutes)
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AlarmTriggerPayload.fromIntent(intent)?.let { incoming ->
            currentPayload = incoming
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val activeTier = AlarmRingingService.activeAlertState.value?.tier ?: currentPayload?.priorityTier
        if (activeTier == PriorityTier.VERY_HIGH && keyCode in BLOCKED_VOLUME_KEYS) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun configureLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun sendActionBroadcast(
        action: String,
        payload: AlarmTriggerPayload,
        extraMinutes: Int? = null,
        confirmationAction: String? = null
    ) {
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            this.action = action
            payload.writeToIntent(this)
            if (extraMinutes != null) {
                putExtra(AlarmReceiver.EXTRA_MINUTES, extraMinutes)
            }
            if (confirmationAction != null) {
                putExtra(AlarmReceiver.EXTRA_CONFIRMATION_ACTION, confirmationAction)
            }
        }
        sendBroadcast(intent)
    }

    companion object {
        private val BLOCKED_VOLUME_KEYS = setOf(
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AlarmRingingScreen(
    payload: AlarmTriggerPayload,
    prefs: UserPreferences,
    onDismiss: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    val hazeState = LocalHazeState.current
    val isLight = LocalIsLightTheme.current
    val accent = Color(payload.accentColorArgb)
    val haptics = LocalHapticFeedback.current

    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1_000L)
        }
    }

    val motion = rememberInfiniteTransition(label = "ringMotion")
    val dialScale by motion.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dialScale"
    )
    val dialRotation by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dialRotation"
    )

    val expressiveDialShape = MaterialShapes.Cookie12Sided.toShape()
    val canSnooze = payload.maxSnoozeCount == 0 || payload.snoozeCountUsed < payload.maxSnoozeCount

    Box(modifier = Modifier.fillMaxSize()) {
        DynamicAmbientBackground(
            accentColor = accent,
            backgroundStyle = prefs.backgroundStyle,
            gradientPreset = prefs.gradientPreset,
            customWallpaperPath = prefs.customWallpaperPath,
            wallpaperDimAlpha = prefs.wallpaperDimAlpha,
            intensity = 1.15f,
            modifier = Modifier.hazeSource(hazeState)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Liquid Glass Badge
            LiquidGlassSurface(
                shape = RoundedCornerShape(50),
                tintAlpha = 0.50f,
                clearGlass = true
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (payload.alertMode == AlertMode.VIBRATE_ONLY) {
                            Icons.Rounded.Vibration
                        } else {
                            Icons.Rounded.NotificationsActive
                        },
                        contentDescription = null,
                        tint = if (payload.alertMode == AlertMode.VIBRATE_ONLY) Color(0xFF4CD4A9) else accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = buildString {
                            append(payload.templateName.ifBlank { "Calarm" })
                            if (payload.alertMode == AlertMode.VIBRATE_ONLY) append(" • Vibrate Only")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Center Material 3 Expressive Cookie12Sided Liquid Glass Dial
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(244.dp)
                            .scale(dialScale)
                            .rotate(dialRotation)
                            .clip(expressiveDialShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.30f),
                                        Color(0xFFA78BFA).copy(alpha = 0.16f),
                                        Color(0xFF4CD4A9).copy(alpha = 0.22f)
                                    )
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        accent.copy(alpha = 0.30f),
                                        Color.White.copy(alpha = 0.35f)
                                    )
                                ),
                                shape = expressiveDialShape
                            )
                    )

                    Text(
                        text = currentTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(Modifier.height(28.dp))

                Text(
                    text = payload.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                if (payload.note.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = payload.note,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom Liquid Glass Snooze + Dismiss Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (canSnooze) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(30.dp),
                        tintAlpha = 0.58f
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSnooze(payload.snoozeMinutes)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(22.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.copy(alpha = if (isLight) 0.22f else 0.30f),
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Icon(Icons.Rounded.Snooze, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Snooze ${payload.snoozeMinutes} min",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(5, 15, 30).forEach { mins ->
                                    ToggleButton(
                                        checked = false,
                                        onCheckedChange = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSnooze(mins)
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    ) {
                                        Text("+${mins}m", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }

                when (payload.dismissChallenge) {
                    DismissChallenge.NONE -> {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp),
                            shape = RoundedCornerShape(31.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color(0xFF060A14)
                            )
                        ) {
                            Icon(Icons.Rounded.AlarmOff, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Dismiss Alarm",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    DismissChallenge.SLIDE -> {
                        SlideToDismissBar(
                            accentColor = accent,
                            onDismissed = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDismiss()
                            }
                        )
                    }

                    DismissChallenge.MATH -> {
                        MathDismissCard(
                            accentColor = accent,
                            onSolved = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideToDismissBar(
    accentColor: Color,
    onDismissed: () -> Unit
) {
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val thumbSize = 58.dp
    val maxDragPx = (trackWidthPx - 180f).coerceAtLeast(1f)

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() },
        shape = RoundedCornerShape(34.dp),
        tintAlpha = 0.62f,
        borderAlpha = 0.38f,
        clearGlass = true
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "Slide to dismiss",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = (1f - (dragOffsetPx / maxDragPx)).coerceIn(0.2f, 0.88f)),
                modifier = Modifier.align(Alignment.Center)
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(accentColor)
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            dragOffsetPx = (dragOffsetPx + delta).coerceIn(0f, maxDragPx)
                        },
                        onDragStopped = {
                            if (dragOffsetPx >= maxDragPx * 0.78f) {
                                onDismissed()
                            } else {
                                dragOffsetPx = 0f
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Slide to dismiss",
                    tint = Color(0xFF060A14),
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun MathDismissCard(
    accentColor: Color,
    onSolved: () -> Unit
) {
    val a = remember { Random.nextInt(12, 39) }
    val b = remember { Random.nextInt(7, 29) }
    val answer = a + b
    var input by remember { mutableStateOf("") }
    var wrongAttempt by remember { mutableStateOf(false) }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.70f
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Solve to dismiss: $a + $b = ?",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            OutlinedTextField(
                value = input,
                onValueChange = { text ->
                    input = text.filter { it.isDigit() }.take(4)
                    wrongAttempt = false
                    if (input.toIntOrNull() == answer) {
                        onSolved()
                    }
                },
                singleLine = true,
                isError = wrongAttempt,
                placeholder = { Text("Enter answer") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (input.toIntOrNull() == answer) {
                        onSolved()
                    } else {
                        wrongAttempt = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF060A14)
                )
            ) {
                Text("Verify & Dismiss", fontWeight = FontWeight.Bold)
            }
        }
    }
}
