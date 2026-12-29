package dev.calarm.app.ui.ringing

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.service.AlarmReceiver
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.theme.CalarmTheme
import dev.calarm.app.ui.theme.DynamicAmbientBackground
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlin.random.Random

@AndroidEntryPoint
class AlarmRingingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenDisplay()

        val payload = AlarmTriggerPayload.fromIntent(intent)
            ?: AlarmRingingService.activeAlarm.value

        if (payload == null) {
            finish()
            return
        }

        setContent {
            val hazeState = rememberHazeState()
            val accent = Color(payload.accentColorArgb)
            CalarmTheme(
                accentColor = accent,
                blurQuality = BlurQuality.LIQUID_GLASS,
                hazeState = hazeState
            ) {
                AlarmRingingScreen(
                    payload = payload,
                    onDismiss = {
                        sendActionBroadcast(AlarmReceiver.ACTION_DISMISS, payload)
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

    private fun configureLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(KeyguardManager::class.java)
            km?.requestDismissKeyguard(this, null)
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
        extraMinutes: Int? = null
    ) {
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            this.action = action
            payload.writeToIntent(this)
            if (extraMinutes != null) {
                putExtra(AlarmReceiver.EXTRA_MINUTES, extraMinutes)
            }
        }
        sendBroadcast(intent)
    }
}

@Composable
private fun AlarmRingingScreen(
    payload: AlarmTriggerPayload,
    onDismiss: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    val hazeState = dev.calarm.app.ui.theme.LocalHazeState.current
    val accent = Color(payload.accentColorArgb)
    val haptics = LocalHapticFeedback.current

    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1_000L)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ringPulse")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )

    val canSnooze = payload.maxSnoozeCount == 0 || payload.snoozeCountUsed < payload.maxSnoozeCount

    Box(modifier = Modifier.fillMaxSize()) {
        DynamicAmbientBackground(
            accentColor = accent,
            intensity = 1.35f,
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
            // Top Template Pill
            LiquidGlassSurface(
                shape = RoundedCornerShape(50),
                tintAlpha = 0.55f
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (payload.alertMode == AlertMode.VIBRATE_ONLY) {
                            Icons.Rounded.Vibration
                        } else {
                            Icons.Rounded.NotificationsActive
                        },
                        contentDescription = null,
                        tint = accent,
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

            // Center Pulsing Liquid Glass Clock
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(220.dp)
                        .scale(haloScale)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.5.dp, accent.copy(alpha = 0.45f), CircleShape)
                ) {
                    Text(
                        text = currentTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp),
                        color = Color.White
                    )
                }

                Spacer(Modifier.height(26.dp))

                Text(
                    text = payload.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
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

            // Bottom Controls: Snooze + Quick Chips + Dismiss Challenge
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (canSnooze) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        tintAlpha = 0.62f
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
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.copy(alpha = 0.28f),
                                    contentColor = Color.White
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
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.09f))
                                            .border(
                                                1.dp,
                                                Color.White.copy(alpha = 0.16f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSnooze(mins)
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "+${mins}m",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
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
                                .height(60.dp),
                            shape = RoundedCornerShape(30.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color(0xFF070A14)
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
        tintAlpha = 0.65f,
        borderAlpha = 0.34f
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
                color = Color.White.copy(alpha = (1f - (dragOffsetPx / maxDragPx)).coerceIn(0.2f, 0.85f)),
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
                    tint = Color(0xFF070A14),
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
        shape = RoundedCornerShape(26.dp),
        tintAlpha = 0.72f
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
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF070A14))
            ) {
                Text("Verify & Dismiss", fontWeight = FontWeight.Bold)
            }
        }
    }
}
