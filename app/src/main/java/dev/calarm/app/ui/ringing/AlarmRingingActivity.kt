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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.data.prefs.UserPreferencesRepository
import dev.calarm.app.domain.model.ActiveAlertState
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EffectiveAlertPolicy
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.policy.SafetyNetStateMachine
import dev.calarm.app.service.AlarmReceiver
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.service.NotificationHelper
import dev.calarm.app.ui.components.ExpressiveConnectedButtonGroup
import dev.calarm.app.ui.components.GlassSurfaceRole
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.PriorityBadge
import dev.calarm.app.ui.theme.CalarmHaptics
import dev.calarm.app.ui.theme.CalarmMotion
import dev.calarm.app.ui.theme.CalarmTheme
import dev.calarm.app.ui.theme.DynamicAmbientBackground
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalHazeState
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.PriorityColorSet
import dev.calarm.app.ui.theme.alertClockHero
import dev.calarm.app.ui.theme.calarmDefaultEffectsSpec
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import dev.calarm.app.ui.theme.calarmSlowSpatialSpec
import dev.calarm.app.ui.theme.resolveCalarmSemanticColors
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private val ALERT_TIME_24H_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val ALERT_TIME_12H_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm")

internal data class AlertClockDialMetrics(
    val outerSizeDp: Float,
    val ringSizeDp: Float,
    val coreSizeDp: Float,
    val timeFontSp: Float,
    val timeLineHeightSp: Float,
    val amPmFontSp: Float
)

internal fun resolveAlertClockDialMetrics(
    compact: Boolean,
    narrow: Boolean,
    fontScale: Float
): AlertClockDialMetrics {
    val outer = when {
        compact -> 236f
        narrow -> 280f
        else -> 304f
    }
    val ring = when {
        compact -> 204f
        narrow -> 244f
        else -> 264f
    }
    val core = when {
        compact -> 176f
        narrow -> 212f
        else -> 228f
    }
    val baseTimeSp = when {
        compact -> 36f
        narrow -> 44f
        else -> 48f
    }
    val baseAmPmSp = if (compact) 13f else 15f
    val safeScale = if (fontScale.isFinite() && fontScale > 0f) {
        fontScale.coerceIn(0.85f, 1.12f) / fontScale
    } else {
        1f
    }
    return AlertClockDialMetrics(
        outerSizeDp = outer,
        ringSizeDp = ring,
        coreSizeDp = core,
        timeFontSp = baseTimeSp * safeScale,
        timeLineHeightSp = (baseTimeSp + 4f) * safeScale,
        amPmFontSp = baseAmPmSp * safeScale
    )
}

internal fun computeMillisToNextMinute(now: LocalTime): Long =
    ((60L - now.second) * 1_000L - now.nano / 1_000_000L).coerceIn(250L, 60_000L)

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
        startServiceIfOpenedFromFallback(intent, initialPayload)
        val isUserUnlocked = getSystemService(UserManager::class.java)?.isUserUnlocked != false

        setContent {
            val prefsFlow = remember(isUserUnlocked) {
                if (isUserUnlocked) prefsRepo.get().preferences else flowOf(UserPreferences())
            }
            val prefs by prefsFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())
            val livePayload by AlarmRingingService.activeAlarm.collectAsStateWithLifecycle()
            val activeState by AlarmRingingService.activeAlertState.collectAsStateWithLifecycle()
            var sawLiveService by remember { mutableStateOf(livePayload != null) }
            var completingInstanceKey by remember { mutableStateOf<String?>(null) }
            var isNightstandBarDark by remember { mutableStateOf(false) }

            LaunchedEffect(livePayload?.instanceKey) {
                val active = livePayload
                if (active != null) {
                    currentPayload = active
                    sawLiveService = true
                    if (completingInstanceKey != null && active.instanceKey != completingInstanceKey) {
                        completingInstanceKey = null
                    }
                }
            }
            LaunchedEffect(sawLiveService, livePayload, completingInstanceKey) {
                if (sawLiveService && livePayload == null && completingInstanceKey == null) {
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
            val accent = Color(payload.priorityProfileAccentArgb ?: payload.accentColorArgb)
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
                val useLightBars = isLight && !isNightstandBarDark
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = useLightBars
                    controller.isAppearanceLightNavigationBars = useLightBars
                }

                key(payload.instanceKey) {
                    AlarmRingingScreen(
                        payload = payload,
                        activeState = activeState,
                        policy = resolvedPolicy,
                        prefs = prefs,
                        onNightstandDimChanged = { isNightstandBarDark = it },
                        onCommitDismiss = { confirmationAction ->
                            currentPayload = payload
                            completingInstanceKey = payload.instanceKey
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
                            completingInstanceKey = payload.instanceKey
                            AlarmRingingService.setGestureVibrationDucking(false)
                            AlarmRingingService.stopIfMatching(this@AlarmRingingActivity, payload.instanceKey)
                            sendActionBroadcast(AlarmReceiver.ACTION_SNOOZE, payload, minutes)
                            if (AlarmRingingService.activeAlarm.value == null) {
                                finish()
                            } else {
                                completingInstanceKey = null
                            }
                        },
                        onFinishAfterBeat = {
                            if (AlarmRingingService.activeAlarm.value == null) {
                                finish()
                            } else {
                                completingInstanceKey = null
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AlarmTriggerPayload.fromIntent(intent)?.let { incoming ->
            currentPayload = incoming
            startServiceIfOpenedFromFallback(intent, incoming)
        }
    }

    private fun startServiceIfOpenedFromFallback(intent: Intent?, payload: AlarmTriggerPayload) {
        val fromFallback = intent?.getBooleanExtra(NotificationHelper.EXTRA_FROM_FALLBACK_NOTIFICATION, false) == true
        if (!fromFallback) return
        if (AlarmRingingService.activeAlarm.value != null) return
        if (!payload.resolvedPolicy.usesForegroundService) return
        val serviceIntent = Intent(this, AlarmRingingService::class.java).apply {
            payload.writeToIntent(this)
        }
        runCatching {
            ContextCompat.startForegroundService(this, serviceIntent)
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

@Composable
private fun AlarmRingingScreen(
    payload: AlarmTriggerPayload,
    activeState: ActiveAlertState?,
    policy: EffectiveAlertPolicy,
    prefs: UserPreferences,
    onNightstandDimChanged: (Boolean) -> Unit,
    onCommitDismiss: (confirmationAction: String) -> Unit,
    onSnooze: (Int) -> Unit,
    onFinishAfterBeat: () -> Unit
) {
    val context = LocalContext.current
    val adaptive = LocalCalarmAdaptive.current
    val isLandscape = adaptive.isCompactLandscape || adaptive.widthDp > adaptive.heightDp
    val hazeState = LocalHazeState.current
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current

    val tier = activeState?.tier ?: policy.tier
    val activeProfileId = activeState?.priorityProfileId ?: payload.priorityProfileId ?: policy.priorityProfileId
    val activeProfileName = activeState?.priorityProfileName ?: payload.priorityProfileName ?: policy.priorityProfileName
    val activeProfileAccentArgb = activeState?.priorityProfileAccentArgb
        ?: payload.priorityProfileAccentArgb
        ?: policy.priorityProfileAccentArgb
    val tierColors = semanticColors.forResolvedPolicy(
        tier = tier,
        profileId = activeProfileId,
        profileAccentArgb = activeProfileAccentArgb
    )
    val isVeryHigh = tier == PriorityTier.VERY_HIGH

    var selectedVeryHighIntent by rememberSaveable { mutableStateOf(SafetyNetStateMachine.ACTION_IM_ON_IT) }
    var completionMessage by remember { mutableStateOf<String?>(null) }
    var nightstandDimRequested by rememberSaveable { mutableStateOf(false) }

    val elapsedSeconds = activeState?.elapsedSeconds ?: 0
    val escalationStage = activeState?.escalationStage ?: if (payload.isSafetyNetRetrigger) 1 else 0
    val escalationProgress = activeState?.escalationProgress ?: 0f
    val secondsUntilNextStage = activeState?.secondsUntilNextStage
    val safetyNetAttempt = activeState?.safetyNetAttempt ?: payload.safetyNetAttempt
    val isRetrigger = activeState?.isRetrigger ?: payload.isSafetyNetRetrigger
    val snoozeCountUsed = activeState?.snoozeCountUsed ?: payload.snoozeCountUsed

    val canUseNightstandDim = tier == PriorityTier.MEDIUM ||
        tier == PriorityTier.HIGH ||
        (tier == PriorityTier.VERY_HIGH && escalationStage == 0)

    LaunchedEffect(tier, escalationStage) {
        if (tier == PriorityTier.VERY_HIGH && escalationStage >= 1 && nightstandDimRequested) {
            nightstandDimRequested = false
        }
    }

    val isNightstandDim = nightstandDimRequested && canUseNightstandDim
    LaunchedEffect(isNightstandDim) {
        onNightstandDimChanged(isNightstandDim)
    }

    val nightstandOverlayAlpha by animateFloatAsState(
        targetValue = if (isNightstandDim) 1f else 0f,
        animationSpec = calarmDefaultEffectsSpec(),
        label = "nightstandOledAlpha"
    )
    val useNightstandPalette = nightstandOverlayAlpha >= 0.5f

    val canSnooze = policy.canSnooze(snoozeCountUsed)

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

    val targetClockInk = when {
        useNightstandPalette -> Color(0xFFE2D9CE)
        isVeryHigh -> semanticColors.takeoverOnCanvas
        else -> MaterialTheme.colorScheme.onBackground
    }
    val targetSubtleInk = when {
        useNightstandPalette -> Color(0xFF948B81)
        isVeryHigh -> semanticColors.takeoverSubtleInk
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val clockInk by animateColorAsState(
        targetValue = targetClockInk,
        animationSpec = calarmDefaultEffectsSpec(),
        label = "alertClockInk"
    )
    val subtleInk by animateColorAsState(
        targetValue = targetSubtleInk,
        animationSpec = calarmDefaultEffectsSpec(),
        label = "alertSubtleInk"
    )

    val completionFadeSpec = calarmFastEffectsSpec<Float>()
    val completionScaleSpec = calarmSlowSpatialSpec<Float>()
    val nightstandSemanticColors = remember {
        resolveCalarmSemanticColors(
            isLight = false,
            backgroundStyle = BackgroundStyle.PURE_BLACK,
            surfaceContainer = Color(0xFF14151B)
        )
    }
    val nightstandTierColors = nightstandSemanticColors.forResolvedPolicy(
        tier = tier,
        profileId = activeProfileId,
        profileAccentArgb = activeProfileAccentArgb
    )
    val nightstandColorScheme = remember(nightstandTierColors.accent, nightstandTierColors.onAccent) {
        darkColorScheme(
            primary = nightstandTierColors.accent,
            onPrimary = nightstandTierColors.onAccent,
            background = Color.Black,
            onBackground = Color(0xFFE2D9CE),
            surface = Color(0xFF101014),
            onSurface = Color(0xFFE2D9CE),
            surfaceVariant = Color(0xFF181920),
            onSurfaceVariant = Color(0xFFA9A096),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF101014),
            surfaceContainer = Color(0xFF14151B),
            surfaceContainerHigh = Color(0xFF1A1B22),
            surfaceContainerHighest = Color(0xFF22242E),
            outline = Color(0xFF4A4845),
            outlineVariant = Color(0xFF2C2C33)
        )
    }
    val baseColorScheme = MaterialTheme.colorScheme
    val baseIsLight = LocalIsLightTheme.current
    val baseContentColor = LocalContentColor.current
    val foregroundTierColors = if (useNightstandPalette) nightstandTierColors else tierColors

    Box(modifier = Modifier.fillMaxSize()) {
        DynamicAmbientBackground(
            accentColor = tierColors.accent,
            backgroundStyle = prefs.backgroundStyle,
            gradientPreset = prefs.gradientPreset,
            customWallpaperPath = prefs.customWallpaperPath,
            wallpaperDimAlpha = prefs.wallpaperDimAlpha,
            minScrimAlpha = if (isVeryHigh) 0.68f else 0.56f,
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

        if (nightstandOverlayAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = nightstandOverlayAlpha))
            )
        }

        MaterialTheme(
            colorScheme = if (useNightstandPalette) nightstandColorScheme else baseColorScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes
        ) {
            CompositionLocalProvider(
                LocalIsLightTheme provides if (useNightstandPalette) false else baseIsLight,
                LocalCalarmColors provides if (useNightstandPalette) nightstandSemanticColors else semanticColors,
                LocalContentColor provides if (useNightstandPalette) Color(0xFFE2D9CE) else baseContentColor
            ) {
                AnimatedContent(
                    targetState = completionMessage,
                    transitionSpec = {
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(completionFadeSpec) + scaleIn(completionScaleSpec, initialScale = 0.92f)) togetherWith
                                fadeOut(completionFadeSpec)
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
                val topHeaderBar: @Composable (Modifier) -> Unit = { barModifier ->
                    Row(
                        modifier = barModifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = if (isVeryHigh) Alignment.Top else Alignment.CenterVertically
                    ) {
                        if (isVeryHigh) {
                            VeryHighTelemetryStrip(
                                elapsedSeconds = elapsedSeconds,
                                escalationStage = escalationStage,
                                escalationProgress = escalationProgress,
                                secondsUntilNextStage = secondsUntilNextStage,
                                safetyNetAttempt = safetyNetAttempt,
                                isRetrigger = isRetrigger,
                                isServiceActive = activeState != null,
                                nightstandDim = useNightstandPalette,
                                profileName = activeProfileName,
                                tierColors = foregroundTierColors,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                AlertContextBadge(
                                    tier = tier,
                                    templateName = payload.templateName,
                                    profileName = activeProfileName,
                                    tierColors = foregroundTierColors,
                                    nightstandDim = useNightstandPalette
                                )
                            }
                        }

                        if (canUseNightstandDim) {
                            NightstandDimToggleButton(
                                active = isNightstandDim,
                                accentColor = foregroundTierColors.accent,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    nightstandDimRequested = !nightstandDimRequested
                                }
                            )
                        }
                    }
                }

                val heroCenterContent: @Composable (Modifier) -> Unit = { colModifier ->
                    Column(
                        modifier = colModifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isLandscape) 12.dp else 20.dp)
                    ) {
                        AlertClockWithBeacon(
                            tier = tier,
                            tierColors = foregroundTierColors,
                            escalationStage = escalationStage,
                            escalationProgress = escalationProgress,
                            isRetrigger = isRetrigger,
                            use24HourClock = prefs.use24HourClock,
                            clockInk = clockInk,
                            subtleInk = subtleInk,
                            compact = adaptive.isCompactLandscape,
                            narrow = adaptive.isNarrowCompact,
                            nightstandDim = useNightstandPalette
                        )

                        val haloColor = if (useNightstandPalette) {
                            Color.Black
                        } else if (isVeryHigh) {
                            semanticColors.takeoverCanvas
                        } else {
                            MaterialTheme.colorScheme.background
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    if (!useNightstandPalette && prefs.backgroundStyle == BackgroundStyle.CUSTOM_WALLPAPER) {
                                        val radius = size.maxDimension * 0.68f
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    haloColor.copy(alpha = 0.54f),
                                                    haloColor.copy(alpha = 0.22f),
                                                    Color.Transparent
                                                ),
                                                center = center,
                                                radius = radius
                                            ),
                                            radius = radius,
                                            center = center
                                        )
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = payload.title,
                                style = if (isVeryHigh) {
                                    MaterialTheme.typography.headlineMediumEmphasized.copy(
                                        fontSize = if (adaptive.isCompactLandscape) 24.sp else 28.sp
                                    )
                                } else {
                                    MaterialTheme.typography.headlineMediumEmphasized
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

                            val queuedCount = activeState?.queuedAlertCount ?: 0
                            val nextQueuedTitle = activeState?.queuedAlerts?.firstOrNull()?.title
                            if (queuedCount > 0) {
                                val queuedLabel = if (queuedCount == 1) {
                                    "1 more alert queued"
                                } else {
                                    "$queuedCount more alerts queued"
                                }
                                val queuedA11y = if (!nextQueuedTitle.isNullOrBlank()) {
                                    "$queuedLabel. Next up: $nextQueuedTitle"
                                } else {
                                    queuedLabel
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (useNightstandPalette) Color(0xFF1A1B22)
                                            else foregroundTierColors.container
                                        )
                                        .border(1.dp, foregroundTierColors.border, RoundedCornerShape(50))
                                        .semantics(mergeDescendants = true) {
                                            liveRegion = LiveRegionMode.Polite
                                            contentDescription = queuedA11y
                                        }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = queuedLabel,
                                        style = MaterialTheme.typography.labelMediumEmphasized,
                                        color = if (useNightstandPalette) {
                                            Color(0xFFE2D9CE)
                                        } else {
                                            foregroundTierColors.onContainer
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                val controlsColumn: @Composable (Modifier) -> Unit = { ctrlModifier ->
                    Column(
                        modifier = ctrlModifier.widthIn(max = 460.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (canSnooze) {
                            SnoozePanel(
                                tier = tier,
                                tierColors = foregroundTierColors,
                                policy = policy,
                                snoozeCountUsed = snoozeCountUsed,
                                nightstandDim = useNightstandPalette,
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
                                        containerColor = foregroundTierColors.accent,
                                        contentColor = foregroundTierColors.onAccent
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
                                        style = MaterialTheme.typography.titleMediumEmphasized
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
                                                containerColor = foregroundTierColors.accent,
                                                contentColor = foregroundTierColors.onAccent
                                            )
                                        ) {
                                            Icon(Icons.Rounded.AlarmOff, contentDescription = null)
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = "I'm on it · Dismiss",
                                                style = MaterialTheme.typography.titleMediumEmphasized
                                            )
                                        }
                                    }

                                    DismissChallenge.SLIDE -> {
                                        DragToUnlockGate(
                                            label = "Slide to dismiss",
                                            releaseLabel = "Release to dismiss",
                                            accentColor = foregroundTierColors.accent,
                                            onAccentColor = foregroundTierColors.onAccent,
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
                                            accentColor = foregroundTierColors.accent,
                                            onAccentColor = foregroundTierColors.onAccent,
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

                                ExpressiveConnectedButtonGroup(
                                    options = listOf(
                                        SafetyNetStateMachine.ACTION_IM_ON_IT,
                                        SafetyNetStateMachine.ACTION_COMPLETED
                                    ),
                                    selectedOption = selectedVeryHighIntent,
                                    onSelect = { selectedVeryHighIntent = it },
                                    accentColor = foregroundTierColors.accent,
                                    onAccentColor = foregroundTierColors.onAccent,
                                    unselectedContainerColor = if (isNightstandDim) {
                                        Color(0xFF1A1B22)
                                    } else {
                                        foregroundTierColors.container.copy(alpha = 0.72f)
                                    },
                                    unselectedContentColor = if (isNightstandDim) {
                                        Color(0xFFE2D9CE)
                                    } else {
                                        foregroundTierColors.onContainer
                                    },
                                    minHeight = 48.dp
                                ) { actionKey, isSelected ->
                                    val label = if (actionKey == SafetyNetStateMachine.ACTION_COMPLETED) {
                                        "Completed"
                                    } else {
                                        "I'm on it"
                                    }
                                    Text(
                                        text = label,
                                        style = if (isSelected) {
                                            MaterialTheme.typography.labelLargeEmphasized
                                        } else {
                                            MaterialTheme.typography.labelLarge
                                        }
                                    )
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
                                            accentColor = foregroundTierColors.accent,
                                            onAccentColor = foregroundTierColors.onAccent,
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
                                            accentColor = foregroundTierColors.accent,
                                            onAccentColor = foregroundTierColors.onAccent,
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
                                            accentColor = foregroundTierColors.accent,
                                            onAccentColor = foregroundTierColors.onAccent,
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
                                            accentColor = foregroundTierColors.accent,
                                            onAccentColor = foregroundTierColors.onAccent,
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
                                            accentColor = foregroundTierColors.accent,
                                            onAccentColor = foregroundTierColors.onAccent,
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .imePadding()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        topHeaderBar(Modifier.fillMaxWidth())

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.Center
                            ) {
                                heroCenterContent(Modifier.fillMaxWidth())
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.Center
                            ) {
                                controlsColumn(Modifier.fillMaxWidth())
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .imePadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        topHeaderBar(Modifier.widthIn(max = 520.dp))

                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                        ) {
                            val viewportHeight = maxHeight
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .heightIn(min = viewportHeight),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Spacer(Modifier.height(8.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    heroCenterContent(Modifier.fillMaxWidth())
                                }

                                controlsColumn(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp, bottom = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }
}

@Composable
private fun NightstandDimToggleButton(
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = if (active) "Exit nightstand dim mode" else "Bedside nightstand dim mode"
    if (active) {
        Box(
            modifier = modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFF141417))
                .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.WbSunny,
                contentDescription = null,
                tint = Color(0xFFD6C9B8),
                modifier = Modifier.size(20.dp)
            )
        }
    } else {
        LiquidGlassSurface(
            modifier = modifier
                .size(48.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                }
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(24.dp),
            role = GlassSurfaceRole.CHROME,
            clearGlass = true
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AlertContextBadge(
    tier: PriorityTier,
    templateName: String,
    profileName: String?,
    tierColors: PriorityColorSet,
    nightstandDim: Boolean,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(50),
        role = if (nightstandDim) GlassSurfaceRole.CARD else GlassSurfaceRole.CHROME,
        tintColor = if (nightstandDim) Color(0xFF121216) else null,
        tintAlpha = if (nightstandDim) 0.92f else 0.56f,
        contentColor = if (nightstandDim) Color(0xFFC6BEB4) else null,
        clearGlass = !nightstandDim
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PriorityBadge(
                tier = tier,
                compact = true,
                customLabel = profileName,
                customColors = tierColors
            )
            Text(
                text = templateName.ifBlank { "Calarm" },
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = if (nightstandDim) Color(0xFFC6BEB4) else MaterialTheme.colorScheme.onSurface,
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
    isServiceActive: Boolean,
    nightstandDim: Boolean,
    profileName: String?,
    tierColors: PriorityColorSet,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val vhColors = tierColors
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
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PriorityBadge(
                tier = PriorityTier.VERY_HIGH,
                customLabel = profileName,
                customColors = vhColors
            )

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
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = if (isServiceActive && escalationStage >= 1) vhColors.onAccent else vhColors.onContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (reducedMotion || nightstandDim) {
            LinearProgressIndicator(
                progress = { escalationProgress.coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
                color = vhColors.accent,
                trackColor = vhColors.border.copy(alpha = 0.35f)
            )
        } else {
            LinearWavyProgressIndicator(
                progress = { escalationProgress.coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = vhColors.accent,
                trackColor = vhColors.border.copy(alpha = 0.35f)
            )
        }

        Text(
            text = nextBumpText,
            style = MaterialTheme.typography.labelSmall,
            color = if (nightstandDim) Color(0xFF948B81) else semanticColors.takeoverSubtleInk,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AlertClockWithBeacon(
    tier: PriorityTier,
    tierColors: PriorityColorSet,
    escalationStage: Int,
    escalationProgress: Float,
    isRetrigger: Boolean,
    use24HourClock: Boolean,
    clockInk: Color,
    subtleInk: Color,
    compact: Boolean,
    narrow: Boolean,
    nightstandDim: Boolean
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current

    val dialMetrics = remember(compact, narrow, density.fontScale) {
        resolveAlertClockDialMetrics(compact = compact, narrow = narrow, fontScale = density.fontScale)
    }
    val outerSize = dialMetrics.outerSizeDp.dp
    val ringSize = dialMetrics.ringSizeDp.dp
    val coreSize = dialMetrics.coreSizeDp.dp

    val dialShape = when (tier) {
        PriorityTier.LOW, PriorityTier.MEDIUM -> MaterialShapes.Cookie12Sided.toShape()
        PriorityTier.HIGH -> MaterialShapes.SoftBurst.toShape()
        PriorityTier.VERY_HIGH -> MaterialShapes.SoftBoom.toShape()
    }

    val rawEscalationRing = when {
        escalationStage >= 2 || isRetrigger -> 1f
        escalationStage == 1 -> (0.50f + escalationProgress.coerceIn(0f, 1f) * 0.50f).coerceIn(0.50f, 1f)
        else -> (0.08f + escalationProgress.coerceIn(0f, 1f) * 0.42f).coerceIn(0.08f, 0.50f)
    }
    val animatedEscalationRing by animateFloatAsState(
        targetValue = rawEscalationRing,
        animationSpec = calarmDefaultEffectsSpec(),
        label = "escalationRingProgress"
    )

    val staticZero = remember { mutableFloatStateOf(0f) }
    val staticOne = remember { mutableFloatStateOf(1f) }
    val dialRotationState: State<Float>
    val dialBreathingScaleState: State<Float>
    if (reducedMotion || nightstandDim) {
        dialRotationState = staticZero
        dialBreathingScaleState = staticOne
    } else {
        val dialTransition = rememberInfiniteTransition(label = "expressiveClockDial")
        dialRotationState = if (tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH) {
            dialTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = if (tier == PriorityTier.VERY_HIGH) 18_000 else 28_000,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ),
                label = "dialSpin"
            )
        } else {
            staticZero
        }
        dialBreathingScaleState = dialTransition.animateFloat(
            initialValue = 0.985f,
            targetValue = 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dialBreath"
        )
    }

    val dialAccent = if (nightstandDim) tierColors.accent.copy(alpha = 0.45f) else tierColors.accent
    val ringStroke = remember(density) {
        Stroke(width = with(density) { 5.dp.toPx() }, cap = StrokeCap.Round)
    }
    val trackStroke = remember(density) {
        Stroke(width = with(density) { 3.5.dp.toPx() }, cap = StrokeCap.Round)
    }

    Box(
        modifier = Modifier.size(outerSize),
        contentAlignment = Alignment.Center
    ) {
        if (reducedMotion || nightstandDim) {
            StaticUrgencyFrame(
                color = dialAccent,
                coreSize = coreSize,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            when (tier) {
                PriorityTier.MEDIUM -> MediumPulseHalo(
                    color = tierColors.accent,
                    coreSize = coreSize,
                    modifier = Modifier.fillMaxSize()
                )
                PriorityTier.HIGH -> HighDualBeatRing(
                    color = tierColors.accent,
                    coreSize = coreSize,
                    modifier = Modifier.fillMaxSize()
                )
                PriorityTier.VERY_HIGH -> VeryHighRadarBeacon(
                    color = tierColors.accent,
                    coreSize = coreSize,
                    escalationStage = escalationStage,
                    modifier = Modifier.fillMaxSize()
                )
                PriorityTier.LOW -> Unit
            }
        }

        if (tier == PriorityTier.VERY_HIGH) {
            if (reducedMotion || nightstandDim) {
                CircularProgressIndicator(
                    progress = { animatedEscalationRing },
                    modifier = Modifier.size(ringSize),
                    color = dialAccent,
                    trackColor = dialAccent.copy(alpha = 0.22f),
                    strokeWidth = 5.dp
                )
            } else {
                CircularWavyProgressIndicator(
                    progress = { animatedEscalationRing },
                    modifier = Modifier.size(ringSize),
                    color = dialAccent,
                    trackColor = dialAccent.copy(alpha = 0.22f),
                    stroke = ringStroke,
                    trackStroke = trackStroke
                )
            }
        }

        Box(
            modifier = Modifier
                .size(coreSize)
                .graphicsLayer {
                    val s = dialBreathingScaleState.value
                    scaleX = s
                    scaleY = s
                    rotationZ = dialRotationState.value
                }
                .clip(dialShape)
                .background(
                    when {
                        nightstandDim -> Color.Black
                        tier == PriorityTier.VERY_HIGH -> LocalCalarmColors.current.takeoverCanvas.copy(alpha = 0.94f)
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    }
                )
                .border(
                    width = if (tier == PriorityTier.VERY_HIGH) 2.dp else 1.5.dp,
                    color = dialAccent.copy(alpha = if (nightstandDim) 0.48f else 0.78f),
                    shape = dialShape
                )
        )

        AlertClockDisplay(
            use24HourClock = use24HourClock,
            clockInk = clockInk,
            subtleInk = subtleInk,
            dialMetrics = dialMetrics
        )
    }
}

@Composable
private fun AlertClockDisplay(
    use24HourClock: Boolean,
    clockInk: Color,
    subtleInk: Color,
    dialMetrics: AlertClockDialMetrics
) {
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalTime.now()
            currentTime = now
            delay(computeMillisToNextMinute(now))
        }
    }

    val locale = LocalLocale.current.platformLocale
    val amPmFormatter = remember(locale) { DateTimeFormatter.ofPattern("a", locale) }
    val timeText = remember(currentTime.hour, currentTime.minute, use24HourClock) {
        currentTime.format(if (use24HourClock) ALERT_TIME_24H_FMT else ALERT_TIME_12H_FMT)
    }
    val amPmText = remember(currentTime.hour, use24HourClock, amPmFormatter, locale) {
        if (use24HourClock) null else currentTime.format(amPmFormatter).uppercase(locale)
    }

    Column(
        modifier = Modifier.widthIn(max = (dialMetrics.coreSizeDp * 0.78f).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = timeText,
            style = MaterialTheme.typography.alertClockHero.copy(
                fontSize = dialMetrics.timeFontSp.sp,
                lineHeight = dialMetrics.timeLineHeightSp.sp,
                letterSpacing = (-1.6).sp
            ),
            color = clockInk,
            maxLines = 1,
            softWrap = false
        )
        if (amPmText != null) {
            Text(
                text = amPmText,
                style = MaterialTheme.typography.titleMediumEmphasized.copy(
                    fontSize = dialMetrics.amPmFontSp.sp,
                    letterSpacing = 1.6.sp
                ),
                color = subtleInk,
                maxLines = 1,
                softWrap = false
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
            val maxR = size.minDimension / 2f - 4.dp.toPx()
            val ring1Radius = (coreRadius + 12.dp.toPx()).coerceAtMost(maxR)
            val ring2Radius = (coreRadius + 24.dp.toPx()).coerceAtMost(maxR)
            drawCircle(
                color = color.copy(alpha = 0.42f),
                radius = ring1Radius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            if (ring2Radius > ring1Radius + 4.dp.toPx()) {
                drawCircle(
                    color = color.copy(alpha = 0.20f),
                    radius = ring2Radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
    )
}

@Composable
private fun MediumPulseHalo(
    color: Color,
    coreSize: Dp,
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
            val minR = coreSize.toPx() / 2f + 10.dp.toPx()
            val maxR = (size.minDimension / 2f - 4.dp.toPx()).coerceAtLeast(minR + 6.dp.toPx())
            val radius = minR + (maxR - minR) * p
            drawCircle(
                color = color.copy(alpha = 0.14f + 0.24f * (1f - p)),
                radius = radius,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }
    )
}

@Composable
private fun HighDualBeatRing(
    color: Color,
    coreSize: Dp,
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
            val baseR = coreSize.toPx() / 2f + 10.dp.toPx()
            val maxR = (size.minDimension / 2f - 4.dp.toPx()).coerceAtLeast(baseR + 10.dp.toPx())
            val span = (maxR - baseR)
            val r1 = baseR + span * 0.45f * b
            val r2 = (baseR + span * 0.45f + span * 0.55f * b).coerceAtMost(maxR)
            drawCircle(
                color = color.copy(alpha = 0.20f + 0.45f * b),
                radius = r1,
                center = center,
                style = Stroke(width = 2.75.dp.toPx())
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
    coreSize: Dp,
    escalationStage: Int,
    modifier: Modifier = Modifier
) {
    val currentStage by rememberUpdatedState(escalationStage)
    val phaseState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastFrameNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val dtSec = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    val cycleSec = when (currentStage) {
                        0 -> 0.85f
                        1 -> 0.68f
                        else -> 0.60f
                    }
                    phaseState.floatValue = (phaseState.floatValue + dtSec / cycleSec) % 1f
                }
                lastFrameNs = frameNs
            }
        }
    }

    Box(
        modifier = modifier.drawBehind {
            val p1 = phaseState.floatValue
            val p2 = (p1 + 0.5f) % 1f
            val baseR = coreSize.toPx() / 2f + 10.dp.toPx()
            val maxR = (size.minDimension / 2f - 4.dp.toPx()).coerceAtLeast(baseR + 10.dp.toPx())
            val span = maxR - baseR

            drawCircle(
                color = color.copy(alpha = (1f - p1) * 0.65f),
                radius = baseR + span * p1,
                center = center,
                style = Stroke(width = (3.dp.toPx() * (1f - p1 * 0.4f)))
            )
            drawCircle(
                color = color.copy(alpha = (1f - p2) * 0.65f),
                radius = baseR + span * p2,
                center = center,
                style = Stroke(width = (3.dp.toPx() * (1f - p2 * 0.4f)))
            )
        }
    )
}

@Composable
private fun SnoozePanel(
    tier: PriorityTier,
    tierColors: PriorityColorSet,
    policy: EffectiveAlertPolicy,
    snoozeCountUsed: Int,
    nightstandDim: Boolean,
    onSnooze: (Int) -> Unit
) {
    val isVeryHigh = tier == PriorityTier.VERY_HIGH
    val isSafetyNetSnooze = isVeryHigh && policy.safetyNetEnabled
    val chips = remember(policy.snoozeDurationMin, isVeryHigh) {
        if (isVeryHigh) {
            listOf(policy.snoozeDurationMin, 10, 15).distinct().sorted()
        } else {
            listOf(5, 10, 15).let { base ->
                if (policy.snoozeDurationMin in base) base else (listOf(policy.snoozeDurationMin) + base).distinct().take(3)
            }
        }
    }

    val statusPillText = when {
        isSafetyNetSnooze -> "Re-alerts"
        policy.maxSnoozeCount > 0 -> "${(policy.maxSnoozeCount - snoozeCountUsed).coerceAtLeast(1)} left"
        else -> null
    }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        role = GlassSurfaceRole.CARD,
        tintColor = if (nightstandDim) Color(0xFF101014) else null,
        tintAlpha = if (nightstandDim) 0.90f else 0.72f,
        borderAlpha = 0.20f,
        accentRimColor = when {
            nightstandDim -> tierColors.border.copy(alpha = 0.35f)
            isVeryHigh -> tierColors.border.copy(alpha = 0.85f)
            else -> null
        },
        contentColor = if (nightstandDim) Color(0xFFD2C9BE) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = if (isSafetyNetSnooze) Icons.Rounded.Shield else Icons.Rounded.Snooze,
                        contentDescription = null,
                        tint = if (nightstandDim) tierColors.accent.copy(alpha = 0.72f) else tierColors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isSafetyNetSnooze) "Safety Net Snooze" else "Snooze",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = if (nightstandDim) Color(0xFFC8BFB4) else MaterialTheme.colorScheme.onSurface
                    )
                }

                if (statusPillText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (nightstandDim) Color(0xFF1D1E26)
                                else tierColors.container.copy(alpha = 0.75f)
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = statusPillText,
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = if (nightstandDim) Color(0xFFB5ACA1) else tierColors.onContainer
                        )
                    }
                }
            }

            ExpressiveConnectedButtonGroup(
                options = chips,
                selectedOption = -1,
                onSelect = onSnooze,
                accentColor = tierColors.accent,
                onAccentColor = tierColors.onAccent,
                unselectedContainerColor = if (nightstandDim) {
                    Color(0xFF1A1B22)
                } else {
                    tierColors.container.copy(alpha = 0.82f)
                },
                unselectedContentColor = if (nightstandDim) {
                    Color(0xFFE2D9CE)
                } else {
                    tierColors.onContainer
                },
                minHeight = 52.dp,
                borderForOption = { _, _ ->
                    BorderStroke(
                        width = 1.dp,
                        color = tierColors.border.copy(alpha = if (nightstandDim) 0.35f else 0.45f)
                    )
                }
            ) { mins, _ ->
                Text(
                    text = "+${mins}m",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    fontWeight = FontWeight.Bold
                )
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
    val reducedMotion = LocalReducedMotion.current
    val cardScaleSpec = calarmSlowSpatialSpec<Float>()
    val iconScaleSpec = calarmFastSpatialSpec<Float>()

    val cardScale = remember { Animatable(if (reducedMotion) 1f else 0.86f) }
    val iconScale = remember { Animatable(if (reducedMotion) 1f else 0.52f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            cardScale.animateTo(1f, cardScaleSpec)
        }
    }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay(50L)
            iconScale.animateTo(1f, iconScaleSpec)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .graphicsLayer {
                    scaleX = cardScale.value
                    scaleY = cardScale.value
                },
            shape = RoundedCornerShape(32.dp),
            tintColor = semanticColors.statusSuccessContainer,
            tintAlpha = 0.92f,
            accentRimColor = semanticColors.statusSuccess,
            contentColor = semanticColors.onStatusSuccessContainer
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
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            scaleX = iconScale.value
                            scaleY = iconScale.value
                        }
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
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
