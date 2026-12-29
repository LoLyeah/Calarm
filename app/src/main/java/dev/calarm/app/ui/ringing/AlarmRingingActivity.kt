package dev.calarm.app.ui.ringing

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.UserManager
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.data.prefs.UserPreferencesRepository
import dev.calarm.app.domain.model.ActiveAlertState
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EffectiveAlertPolicy
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.policy.SafetyNetStateMachine
import dev.calarm.app.service.AlarmReceiver
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.PriorityBadge
import dev.calarm.app.ui.theme.CalarmHaptics
import dev.calarm.app.ui.theme.CalarmMotion
import dev.calarm.app.ui.theme.CalarmTheme
import dev.calarm.app.ui.theme.DynamicAmbientBackground
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalHazeState
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.alertClockHero
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@AndroidEntryPoint
class AlarmRingingActivity : ComponentActivity() {

    @Inject
    lateinit var prefsRepo: Lazy<UserPreferencesRepository>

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
        val isUserUnlocked = getSystemService(UserManager::class.java)?.isUserUnlocked != false

        setContent {
            val prefsFlow = remember(isUserUnlocked) {
                if (isUserUnlocked) prefsRepo.get().preferences else flowOf(UserPreferences())
            }
            val prefs by prefsFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())
            val livePayload by AlarmRingingService.activeAlarm.collectAsStateWithLifecycle()
            val activeState by AlarmRingingService.activeAlertState.collectAsStateWithLifecycle()
            var sawLiveService by remember { mutableStateOf(livePayload != null) }
            var isCompleting by remember { mutableStateOf(false) }

            LaunchedEffect(livePayload) {
                if (livePayload != null) {
                    sawLiveService = true
                }
            }
            LaunchedEffect(sawLiveService, livePayload, isCompleting) {
                if (sawLiveService && livePayload == null && !isCompleting) {
                    finish()
                }
            }

            val payload = livePayload ?: currentPayload
            if (payload == null) {
                LaunchedEffect(Unit) { finish() }
                return@setContent
            }

            val resolvedPolicy = activeState?.policy ?: payload.resolvedPolicy
            val tier = activeState?.tier ?: resolvedPolicy.tier

            BackHandler(enabled = tier == PriorityTier.VERY_HIGH) { }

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
                val view = LocalView.current
                val isLight = LocalIsLightTheme.current
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = isLight
                    controller.isAppearanceLightNavigationBars = isLight
                }

                AlarmRingingScreen(
                    payload = payload,
                    activeState = activeState,
                    policy = resolvedPolicy,
                    prefs = prefs,
                    onCommitDismiss = { confirmationAction ->
                        isCompleting = true
                        AlarmRingingService.setGestureVibrationDucking(false)
                        AlarmRingingService.stopIfMatching(this@AlarmRingingActivity, payload.instanceKey)
                        if (tier == PriorityTier.VERY_HIGH) {
                            sendActionBroadcast(
                                action = AlarmReceiver.ACTION_CONFIRM_VERY_HIGH,
                                payload = payload,
                                confirmationAction = confirmationAction
                            )
                        } else {
                            sendActionBroadcast(AlarmReceiver.ACTION_DISMISS, payload)
                        }
                    },
                    onSnooze = { minutes ->
                        isCompleting = true
                        AlarmRingingService.setGestureVibrationDucking(false)
                        AlarmRingingService.stopIfMatching(this@AlarmRingingActivity, payload.instanceKey)
                        sendActionBroadcast(AlarmReceiver.ACTION_SNOOZE, payload, minutes)
                        finish()
                    },
                    onFinishAfterBeat = { finish() }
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

    override fun onDestroy() {
        AlarmRingingService.setGestureVibrationDucking(false)
        super.onDestroy()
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
    activeState: ActiveAlertState?,
    policy: EffectiveAlertPolicy,
    prefs: UserPreferences,
    onCommitDismiss: (confirmationAction: String) -> Unit,
    onSnooze: (Int) -> Unit,
    onFinishAfterBeat: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val hazeState = LocalHazeState.current
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current

    val tier = activeState?.tier ?: policy.tier
    val tierColors = semanticColors.forTier(tier)
    val isVeryHigh = tier == PriorityTier.VERY_HIGH

    var selectedVeryHighIntent by rememberSaveable { mutableStateOf(SafetyNetStateMachine.ACTION_IM_ON_IT) }
    var completionMessage by remember { mutableStateOf<String?>(null) }

    val elapsedSeconds = activeState?.elapsedSeconds ?: 0
    val escalationStage = activeState?.escalationStage ?: if (payload.isSafetyNetRetrigger) 1 else 0
    val escalationProgress = activeState?.escalationProgress ?: 0f
    val secondsUntilNextStage = activeState?.secondsUntilNextStage
    val safetyNetAttempt = activeState?.safetyNetAttempt ?: payload.safetyNetAttempt
    val isRetrigger = activeState?.isRetrigger ?: payload.isSafetyNetRetrigger
    val snoozeCountUsed = activeState?.snoozeCountUsed ?: payload.snoozeCountUsed

    val canSnooze = if (isVeryHigh) {
        policy.safetyNetEnabled
    } else {
        policy.maxSnoozeCount == 0 || snoozeCountUsed < policy.maxSnoozeCount
    }

    fun triggerCompletionBeat(confirmationAction: String) {
        if (completionMessage != null) return
        onCommitDismiss(confirmationAction)
        completionMessage = when {
            isVeryHigh && confirmationAction == SafetyNetStateMachine.ACTION_COMPLETED ->
                "Completed · Anti-ignore cleared"
            isVeryHigh -> "I'm on it · Anti-ignore cleared"
            tier == PriorityTier.MEDIUM -> "Vibration turned off"
            else -> "I'm on it · Alert dismissed"
        }
    }

    LaunchedEffect(completionMessage) {
        if (completionMessage != null) {
            delay(
                if (reducedMotion) {
                    CalarmMotion.REDUCED_COMPLETION_HOLD_MS.toLong()
                } else {
                    CalarmMotion.COMPLETION_HOLD_MS.toLong()
                }
            )
            onFinishAfterBeat()
        }
    }

    val clockInk = if (isVeryHigh) semanticColors.takeoverOnCanvas else MaterialTheme.colorScheme.onBackground
    val subtleInk = if (isVeryHigh) semanticColors.takeoverSubtleInk else MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = Modifier.fillMaxSize()) {
        DynamicAmbientBackground(
            accentColor = tierColors.accent,
            backgroundStyle = prefs.backgroundStyle,
            gradientPreset = prefs.gradientPreset,
            customWallpaperPath = prefs.customWallpaperPath,
            wallpaperDimAlpha = prefs.wallpaperDimAlpha,
            minScrimAlpha = if (isVeryHigh) 0.68f else 0f,
            intensity = if (isVeryHigh) 1.2f else 1.0f,
            modifier = Modifier.hazeSource(hazeState)
        )

        if (isVeryHigh) {
            val stageOverlayAlpha = when (escalationStage) {
                0 -> 0.56f
                1 -> 0.64f
                else -> 0.72f
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(semanticColors.takeoverCanvas.copy(alpha = stageOverlayAlpha))
            )
        }

        AnimatedContent(
            targetState = completionMessage,
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                }
            },
            label = "alertCompletionBeat"
        ) { doneLabel ->
            if (doneLabel != null) {
                CompletionBeatOverlay(
                    message = doneLabel,
                    title = payload.title
                )
            } else {
                val heroColumn: @Composable (Modifier) -> Unit = { colModifier ->
                    Column(
                        modifier = colModifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (isVeryHigh) {
                            VeryHighTelemetryStrip(
                                elapsedSeconds = elapsedSeconds,
                                escalationStage = escalationStage,
                                escalationProgress = escalationProgress,
                                secondsUntilNextStage = secondsUntilNextStage,
                                safetyNetAttempt = safetyNetAttempt,
                                isRetrigger = isRetrigger,
                                isServiceActive = activeState != null
                            )
                        } else {
                            AlertContextBadge(
                                tier = tier,
                                templateName = payload.templateName
                            )
                        }

                        AlertClockWithBeacon(
                            tier = tier,
                            escalationStage = escalationStage,
                            use24HourClock = prefs.use24HourClock,
                            clockInk = clockInk,
                            subtleInk = subtleInk,
                            compact = isLandscape
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = payload.title,
                                style = if (isVeryHigh) {
                                    MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = if (isLandscape) 24.sp else 28.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                } else {
                                    MaterialTheme.typography.headlineMedium
                                },
                                color = clockInk,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (payload.note.isNotBlank()) {
                                Text(
                                    text = payload.note,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = subtleInk,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isVeryHigh) {
                                Text(
                                    text = buildString {
                                        append(payload.templateName.ifBlank { "Calarm" })
                                        if (safetyNetAttempt > 0) {
                                            append(" · Attempt #${safetyNetAttempt + 1}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = subtleInk
                                )
                            }
                        }
                    }
                }

                val controlsColumn: @Composable (Modifier) -> Unit = { ctrlModifier ->
                    Column(
                        modifier = ctrlModifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (canSnooze) {
                            SnoozePanel(
                                tier = tier,
                                policy = policy,
                                snoozeCountUsed = snoozeCountUsed,
                                onSnooze = { mins ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSnooze(mins)
                                }
                            )
                        }

                        when (tier) {
                            PriorityTier.MEDIUM, PriorityTier.LOW -> {
                                Button(
                                    onClick = {
                                        CalarmHaptics.confirm(context)
                                        triggerCompletionBeat(SafetyNetStateMachine.ACTION_IM_ON_IT)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp),
                                    shape = RoundedCornerShape(32.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tierColors.accent,
                                        contentColor = tierColors.onAccent
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (tier == PriorityTier.MEDIUM) {
                                            Icons.Rounded.Vibration
                                        } else {
                                            Icons.Rounded.AlarmOff
                                        },
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (tier == PriorityTier.MEDIUM) {
                                            "Turn Off Vibration"
                                        } else {
                                            "I'm on it"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            PriorityTier.HIGH -> {
                                when (policy.highDismissChallenge) {
                                    DismissChallenge.NONE -> {
                                        Button(
                                            onClick = {
                                                CalarmHaptics.confirm(context)
                                                triggerCompletionBeat(SafetyNetStateMachine.ACTION_IM_ON_IT)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(64.dp),
                                            shape = RoundedCornerShape(32.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = tierColors.accent,
                                                contentColor = tierColors.onAccent
                                            )
                                        ) {
                                            Icon(Icons.Rounded.AlarmOff, contentDescription = null)
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = "I'm on it · Dismiss",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    DismissChallenge.SLIDE -> {
                                        DragToUnlockGate(
                                            label = "Slide to dismiss",
                                            releaseLabel = "Release to dismiss",
                                            accentColor = tierColors.accent,
                                            onAccentColor = tierColors.onAccent,
                                            onGestureEngagedChanged = { engaged ->
                                                AlarmRingingService.setGestureVibrationDucking(engaged)
                                            },
                                            onGatePassed = {
                                                triggerCompletionBeat(SafetyNetStateMachine.ACTION_IM_ON_IT)
                                            }
                                        )
                                    }

                                    DismissChallenge.MATH -> {
                                        QuickMathKeypadGate(
                                            problemCount = 1,
                                            accentColor = tierColors.accent,
                                            onAccentColor = tierColors.onAccent,
                                            onGestureEngagedChanged = { engaged ->
                                                AlarmRingingService.setGestureVibrationDucking(engaged)
                                            },
                                            onGatePassed = {
                                                triggerCompletionBeat(SafetyNetStateMachine.ACTION_IM_ON_IT)
                                            }
                                        )
                                    }
                                }
                            }

                            PriorityTier.VERY_HIGH -> {
                                val vhConfig = policy.veryHighConfig
                                val gateMode = policy.veryHighDismissalMode
                                    ?: vhConfig?.dismissalMode
                                    ?: VeryHighDismissalMode.PRESS_AND_HOLD

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        SafetyNetStateMachine.ACTION_IM_ON_IT to "I'm on it",
                                        SafetyNetStateMachine.ACTION_COMPLETED to "Completed"
                                    ).forEach { (actionKey, label) ->
                                        val isSelected = selectedVeryHighIntent == actionKey
                                        ToggleButton(
                                            checked = isSelected,
                                            onCheckedChange = { selectedVeryHighIntent = actionKey },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            colors = ToggleButtonDefaults.colors(
                                                containerColor = tierColors.container.copy(alpha = 0.72f),
                                                contentColor = tierColors.onContainer,
                                                checkedContainerColor = tierColors.accent,
                                                checkedContentColor = tierColors.onAccent
                                            )
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                val intentLabel = if (selectedVeryHighIntent == SafetyNetStateMachine.ACTION_COMPLETED) {
                                    "Completed"
                                } else {
                                    "I'm on it"
                                }

                                when (gateMode) {
                                    VeryHighDismissalMode.PRESS_AND_HOLD -> {
                                        HoldToConfirmGate(
                                            holdDurationSeconds = vhConfig?.holdDurationSeconds ?: 3,
                                            actionLabel = intentLabel,
                                            accentColor = tierColors.accent,
                                            onAccentColor = tierColors.onAccent,
                                            onGestureEngagedChanged = { engaged ->
                                                AlarmRingingService.setGestureVibrationDucking(engaged)
                                            },
                                            onGatePassed = {
                                                triggerCompletionBeat(selectedVeryHighIntent)
                                            }
                                        )
                                    }

                                    VeryHighDismissalMode.DRAG_TO_UNLOCK -> {
                                        DragToUnlockGate(
                                            label = "Drag to confirm · $intentLabel",
                                            releaseLabel = "Release · $intentLabel",
                                            accentColor = tierColors.accent,
                                            onAccentColor = tierColors.onAccent,
                                            onGestureEngagedChanged = { engaged ->
                                                AlarmRingingService.setGestureVibrationDucking(engaged)
                                            },
                                            onGatePassed = {
                                                triggerCompletionBeat(selectedVeryHighIntent)
                                            }
                                        )
                                    }

                                    VeryHighDismissalMode.MATH_CHALLENGE -> {
                                        QuickMathKeypadGate(
                                            problemCount = vhConfig?.mathProblemCount ?: 1,
                                            accentColor = tierColors.accent,
                                            onAccentColor = tierColors.onAccent,
                                            onGestureEngagedChanged = { engaged ->
                                                AlarmRingingService.setGestureVibrationDucking(engaged)
                                            },
                                            onGatePassed = {
                                                triggerCompletionBeat(selectedVeryHighIntent)
                                            }
                                        )
                                    }

                                    VeryHighDismissalMode.PATTERN_CHECK -> {
                                        PatternTraceGate(
                                            nodeCount = vhConfig?.patternNodeCount ?: 4,
                                            accentColor = tierColors.accent,
                                            onAccentColor = tierColors.onAccent,
                                            onGestureEngagedChanged = { engaged ->
                                                AlarmRingingService.setGestureVibrationDucking(engaged)
                                            },
                                            onGatePassed = {
                                                triggerCompletionBeat(selectedVeryHighIntent)
                                            }
                                        )
                                    }

                                    VeryHighDismissalMode.TYPE_CONFIRMATION -> {
                                        TypingConfirmGate(
                                            targetPhrase = vhConfig?.confirmationPhrase ?: "ON IT",
                                            accentColor = tierColors.accent,
                                            onAccentColor = tierColors.onAccent,
                                            onGestureEngagedChanged = { engaged ->
                                                AlarmRingingService.setGestureVibrationDucking(engaged)
                                            },
                                            onGatePassed = {
                                                triggerCompletionBeat(selectedVeryHighIntent)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .imePadding()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        heroColumn(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        )
                        controlsColumn(
                            Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .imePadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        heroColumn(Modifier.fillMaxWidth())
                        Spacer(Modifier.height(20.dp))
                        controlsColumn(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertContextBadge(
    tier: PriorityTier,
    templateName: String
) {
    LiquidGlassSurface(
        shape = RoundedCornerShape(50),
        tintAlpha = 0.56f,
        clearGlass = true
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PriorityBadge(tier = tier, compact = true)
            Text(
                text = buildString {
                    append(templateName.ifBlank { "Calarm" })
                    if (tier == PriorityTier.MEDIUM) append(" · Persistent Vibration")
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VeryHighTelemetryStrip(
    elapsedSeconds: Int,
    escalationStage: Int,
    escalationProgress: Float,
    secondsUntilNextStage: Int?,
    safetyNetAttempt: Int,
    isRetrigger: Boolean,
    isServiceActive: Boolean
) {
    val semanticColors = LocalCalarmColors.current
    val vhColors = semanticColors.veryHigh
    val elapsedFormatted = "%d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)

    val stageLabel = when {
        !isServiceActive -> "SAFETY NET · CONFIRM REQUIRED"
        escalationStage >= 2 || isRetrigger ->
            "STAGE 3 · ANTI-IGNORE ACTIVE (Attempt #${safetyNetAttempt + 1})"
        escalationStage == 1 -> "STAGE 2 · ESCALATING · $elapsedFormatted"
        else -> "STAGE 1 · ALERTING · $elapsedFormatted"
    }
    val nextBumpText = when {
        !isServiceActive -> "Complete verification to disarm anti-ignore re-triggers"
        secondsUntilNextStage != null && secondsUntilNextStage > 0 ->
            "Next intensity bump in %d:%02d".format(secondsUntilNextStage / 60, secondsUntilNextStage % 60)
        escalationStage >= 2 -> "Maximum audio & haptic urgency active"
        else -> "Ramping intensity…"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PriorityBadge(tier = PriorityTier.VERY_HIGH)

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isServiceActive && escalationStage >= 1) vhColors.accent else vhColors.container)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = stageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isServiceActive && escalationStage >= 1) vhColors.onAccent else vhColors.onContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { escalationProgress.coerceIn(0.05f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50)),
            color = vhColors.accent,
            trackColor = vhColors.border.copy(alpha = 0.35f)
        )

        Text(
            text = nextBumpText,
            style = MaterialTheme.typography.labelSmall,
            color = semanticColors.takeoverSubtleInk,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun AlertClockWithBeacon(
    tier: PriorityTier,
    escalationStage: Int,
    use24HourClock: Boolean,
    clockInk: Color,
    subtleInk: Color,
    compact: Boolean
) {
    val tierColors = LocalCalarmColors.current.forTier(tier)
    val reducedMotion = LocalReducedMotion.current
    val outerSize = if (compact) 224.dp else 280.dp
    val coreSize = if (compact) 152.dp else 188.dp

    Box(
        modifier = Modifier.size(outerSize),
        contentAlignment = Alignment.Center
    ) {
        if (reducedMotion) {
            StaticUrgencyFrame(
                color = tierColors.accent,
                coreSize = coreSize,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            when (tier) {
                PriorityTier.MEDIUM -> MediumPulseHalo(
                    color = tierColors.accent,
                    modifier = Modifier.fillMaxSize()
                )
                PriorityTier.HIGH -> HighDualBeatRing(
                    color = tierColors.accent,
                    modifier = Modifier.fillMaxSize()
                )
                PriorityTier.VERY_HIGH -> VeryHighRadarBeacon(
                    color = tierColors.accent,
                    escalationStage = escalationStage,
                    modifier = Modifier.fillMaxSize()
                )
                PriorityTier.LOW -> Unit
            }
        }

        Box(
            modifier = Modifier
                .size(coreSize)
                .clip(CircleShape)
                .background(
                    if (tier == PriorityTier.VERY_HIGH) {
                        LocalCalarmColors.current.takeoverCanvas.copy(alpha = 0.92f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    }
                )
                .border(
                    width = if (tier == PriorityTier.VERY_HIGH) 2.dp else 1.5.dp,
                    color = tierColors.accent.copy(alpha = 0.72f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            AlertClockDisplay(
                use24HourClock = use24HourClock,
                clockInk = clockInk,
                subtleInk = subtleInk,
                compact = compact
            )
        }
    }
}

@Composable
private fun AlertClockDisplay(
    use24HourClock: Boolean,
    clockInk: Color,
    subtleInk: Color,
    compact: Boolean
) {
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1_000L)
        }
    }

    val timeText = remember(currentTime, use24HourClock) {
        val pattern = if (use24HourClock) "HH:mm" else "h:mm"
        currentTime.format(DateTimeFormatter.ofPattern(pattern))
    }
    val amPmText = remember(currentTime, use24HourClock) {
        if (use24HourClock) null else currentTime.format(DateTimeFormatter.ofPattern("a"))
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = timeText,
            style = MaterialTheme.typography.alertClockHero.copy(
                fontSize = if (compact) 54.sp else 68.sp,
                lineHeight = if (compact) 58.sp else 72.sp
            ),
            color = clockInk,
            maxLines = 1,
            softWrap = false
        )
        if (amPmText != null) {
            Text(
                text = amPmText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = subtleInk
            )
        }
    }
}

@Composable
private fun StaticUrgencyFrame(
    color: Color,
    coreSize: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawBehind {
            val coreRadius = coreSize.toPx() / 2f
            val ring1Radius = coreRadius + 14.dp.toPx()
            val ring2Radius = coreRadius + 28.dp.toPx()
            drawCircle(
                color = color.copy(alpha = 0.42f),
                radius = ring1Radius,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )
            drawCircle(
                color = color.copy(alpha = 0.22f),
                radius = ring2Radius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    )
}

@Composable
private fun MediumPulseHalo(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "mediumHalo")
    val pulse = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mediumHaloPulse"
    )

    Box(
        modifier = modifier.drawBehind {
            val p = pulse.value
            val minR = size.minDimension * 0.39f
            val maxR = size.minDimension * 0.49f
            val radius = minR + (maxR - minR) * p
            drawCircle(
                color = color.copy(alpha = 0.14f + 0.22f * (1f - p)),
                radius = radius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
        }
    )
}

@Composable
private fun HighDualBeatRing(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "highBeat")
    val beat = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0f at 0
                1f at 140
                0.2f at 260
                0.85f at 380
                0f at 650
                0f at 1100
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "highDualBeat"
    )

    Box(
        modifier = modifier.drawBehind {
            val b = beat.value
            val r1 = size.minDimension * (0.41f + 0.05f * b)
            val r2 = size.minDimension * (0.45f + 0.04f * b)
            drawCircle(
                color = color.copy(alpha = 0.20f + 0.45f * b),
                radius = r1,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = color.copy(alpha = 0.10f + 0.24f * b),
                radius = r2,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    )
}

@Composable
private fun VeryHighRadarBeacon(
    color: Color,
    escalationStage: Int,
    modifier: Modifier = Modifier
) {
    val cycleMs = when (escalationStage) {
        0 -> 850
        1 -> 680
        else -> 600
    }
    val transition = rememberInfiniteTransition(label = "veryHighRadar")
    val phaseA = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(cycleMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarA"
    )

    Box(
        modifier = modifier.drawBehind {
            val p1 = phaseA.value
            val p2 = (p1 + 0.5f) % 1f
            val baseR = size.minDimension * 0.39f
            val span = size.minDimension * 0.11f

            drawCircle(
                color = color.copy(alpha = (1f - p1) * 0.65f),
                radius = baseR + span * p1,
                center = center,
                style = Stroke(width = (3.5.dp.toPx() * (1f - p1 * 0.4f)))
            )
            drawCircle(
                color = color.copy(alpha = (1f - p2) * 0.65f),
                radius = baseR + span * p2,
                center = center,
                style = Stroke(width = (3.5.dp.toPx() * (1f - p2 * 0.4f)))
            )
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SnoozePanel(
    tier: PriorityTier,
    policy: EffectiveAlertPolicy,
    snoozeCountUsed: Int,
    onSnooze: (Int) -> Unit
) {
    val tierColors = LocalCalarmColors.current.forTier(tier)
    val isVeryHigh = tier == PriorityTier.VERY_HIGH
    val chips = remember(policy.snoozeDurationMin, isVeryHigh) {
        if (isVeryHigh) {
            listOf(policy.snoozeDurationMin, 10, 15).distinct().sorted()
        } else {
            listOf(5, 10, 15).let { base ->
                if (policy.snoozeDurationMin in base) base else (listOf(policy.snoozeDurationMin) + base).distinct().take(3)
            }
        }
    }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        tintAlpha = 0.68f,
        accentRimColor = if (isVeryHigh) tierColors.border else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isVeryHigh) Icons.Rounded.Shield else Icons.Rounded.Snooze,
                    contentDescription = null,
                    tint = tierColors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isVeryHigh) {
                        "Safety Net Snooze · Re-alerts until confirmed"
                    } else if (policy.maxSnoozeCount > 0) {
                        val remaining = (policy.maxSnoozeCount - snoozeCountUsed).coerceAtLeast(1)
                        "Snooze ($remaining left)"
                    } else {
                        "Snooze"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chips.forEach { mins ->
                    ToggleButton(
                        checked = false,
                        onCheckedChange = { onSnooze(mins) },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        colors = ToggleButtonDefaults.colors(
                            containerColor = tierColors.container.copy(alpha = 0.78f),
                            contentColor = tierColors.onContainer
                        )
                    ) {
                        Text(
                            text = "+${mins}m",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionBeatOverlay(
    message: String,
    title: String
) {
    val semanticColors = LocalCalarmColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            tintColor = semanticColors.statusSuccessContainer,
            tintAlpha = 0.92f,
            accentRimColor = semanticColors.statusSuccess
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = semanticColors.statusSuccess,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = semanticColors.onStatusSuccessContainer,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = semanticColors.onStatusSuccessContainer.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
