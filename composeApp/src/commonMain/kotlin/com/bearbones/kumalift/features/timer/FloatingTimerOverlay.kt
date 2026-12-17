package com.bearbones.kumalift.features.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.KumaAnimatedIcon
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaRestTimerBreathGlow
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import com.bearbones.kumalift.core.designsystem.softGlassShadow
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.core.timer.RestTimerCoordinator
import com.bearbones.kumalift.core.timer.RestTimerState
import com.bearbones.kumalift.core.timer.TimerStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingTimerOverlay(
    isAllowedLocation: Boolean,
    navBarClearanceDp: Dp,
    onCollapsedOrActiveHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    val reducedMotion = LocalKumaReducedMotion.current
    val haptic = LocalHapticFeedback.current

    val restTimer = remember { RestTimerCoordinator.getOrCreateTimer() }
    val timerState by restTimer.state.collectAsState()

    var isSetupOpen by rememberSaveable { mutableStateOf(false) }
    var selectedActivity by rememberSaveable { mutableStateOf(FloatingTimerActivity.PLANK) }
    var customActivityName by rememberSaveable { mutableStateOf("") }
    var configuredSeconds by rememberSaveable { mutableIntStateOf(FloatingTimerActivity.PLANK.defaultSeconds) }
    var hasUserAdjustedDuration by rememberSaveable { mutableStateOf(false) }
    var showManualTimeEditor by rememberSaveable { mutableStateOf(false) }

    // Freeze last visible active state so shrink transition doesn't snap text before collapsing
    var stableTimerState by remember { mutableStateOf(timerState) }
    if (timerState.isVisible) {
        stableTimerState = timerState
    }

    LaunchedEffect(isAllowedLocation) {
        if (!isAllowedLocation) {
            isSetupOpen = false
            showManualTimeEditor = false
            onCollapsedOrActiveHeightChanged(0)
        }
    }

    val visualMode = when {
        isSetupOpen -> FloatingTimerVisualMode.SETUP
        timerState.isVisible -> FloatingTimerVisualMode.ACTIVE
        else -> FloatingTimerVisualMode.COLLAPSED
    }

    val isSetupScrimVisible = isAllowedLocation && visualMode == FloatingTimerVisualMode.SETUP
    KumaBackHandler(enabled = isSetupScrimVisible) {
        isSetupOpen = false
        showManualTimeEditor = false
    }

    val selectedActivityLabel = when (selectedActivity) {
        FloatingTimerActivity.REST -> s.floatingTimerActivityRest
        FloatingTimerActivity.PLANK -> s.floatingTimerActivityPlank
        FloatingTimerActivity.STRETCHING -> s.floatingTimerActivityStretching
        FloatingTimerActivity.HIIT -> s.floatingTimerActivityHiit
        FloatingTimerActivity.CARDIO -> s.floatingTimerActivityCardio
        FloatingTimerActivity.CUSTOM -> s.floatingTimerActivityCustom
    }
    val previewContextTitle = buildContextualTimerName(
        activity = selectedActivity,
        activityLabel = selectedActivityLabel,
        customLabel = customActivityName,
        durationSeconds = configuredSeconds,
        fallbackLabel = s.floatingTimerActivityRest
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle dismiss scrim behind Setup card so outside tap collapses smoothly like Batal
        AnimatedVisibility(
            visible = isSetupScrimVisible,
            enter = fadeIn(tween(if (reducedMotion) 90 else 200, easing = KumaMotion.EaseOutQuint)),
            exit = fadeOut(tween(if (reducedMotion) 70 else 160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .then(
                        if (isSetupOpen) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                isSetupOpen = false
                                showManualTimeEditor = false
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }

        // Location-gated Floating Timer morphing pill/card above GlassNavBar
        AnimatedVisibility(
            visible = isAllowedLocation,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    start = metrics.navBarOuterHorizontalPadding,
                    end = metrics.navBarOuterHorizontalPadding,
                    bottom = navBarClearanceDp + 10.dp
                )
                .then(if (visualMode == FloatingTimerVisualMode.SETUP) Modifier.imePadding() else Modifier),
            enter = if (reducedMotion) {
                fadeIn(tween(110))
            } else {
                fadeIn(tween(220, easing = KumaMotion.EaseOutQuint)) +
                    slideInVertically(tween(260, easing = KumaMotion.EaseOutQuint)) { it / 3 } +
                    scaleIn(initialScale = 0.92f, animationSpec = KumaMotion.morphContainerSpring())
            },
            exit = if (reducedMotion) {
                fadeOut(tween(80))
            } else {
                fadeOut(tween(160)) +
                    slideOutVertically(tween(200, easing = KumaMotion.EaseOutQuint)) { it / 3 } +
                    scaleOut(targetScale = 0.92f, animationSpec = tween(160))
            }
        ) {
            val activeDisplay = if (timerState.isVisible) timerState else stableTimerState
            val isCompleted = activeDisplay.status == TimerStatus.COMPLETED
            val isOvertime = isCompleted && activeDisplay.remainingSeconds < 0

            val cornerRadius by animateDpAsState(
                targetValue = when (visualMode) {
                    FloatingTimerVisualMode.COLLAPSED -> 26.dp
                    FloatingTimerVisualMode.SETUP -> 22.dp
                    FloatingTimerVisualMode.ACTIVE -> 28.dp
                },
                animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.90f, stiffness = 460f)
            )
            val surfaceBg by animateColorAsState(
                targetValue = when (visualMode) {
                    FloatingTimerVisualMode.COLLAPSED -> colors.surfaceBright
                    FloatingTimerVisualMode.SETUP -> KumaColors.SurfaceContainerLow
                    FloatingTimerVisualMode.ACTIVE -> colors.surfaceBright
                },
                animationSpec = KumaMotion.effectsSpec(200)
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    visualMode == FloatingTimerVisualMode.ACTIVE && isOvertime -> colors.error
                    visualMode == FloatingTimerVisualMode.ACTIVE && isCompleted -> colors.accentFill
                    visualMode == FloatingTimerVisualMode.ACTIVE -> if (colors.isDark) colors.accentFill.copy(alpha = 0.85f) else colors.accentChart
                    visualMode == FloatingTimerVisualMode.SETUP -> colors.borderStrong
                    else -> colors.borderStrong.copy(alpha = 0.9f)
                },
                animationSpec = KumaMotion.effectsSpec(200)
            )

            Surface(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .onSizeChanged { size ->
                        if (visualMode != FloatingTimerVisualMode.SETUP) {
                            onCollapsedOrActiveHeightChanged(size.height)
                        }
                    }
                    .softGlassShadow(
                        cornerRadius = cornerRadius,
                        shadowColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.16f),
                        blurRadius = 22.dp,
                        offsetY = 8.dp
                    ),
                shape = RoundedCornerShape(cornerRadius),
                color = surfaceBg,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(if (visualMode == FloatingTimerVisualMode.ACTIVE) 1.5.dp else 1.dp, borderColor)
            ) {
                AnimatedContent(
                    targetState = visualMode,
                    contentAlignment = Alignment.BottomEnd,
                    transitionSpec = {
                        val contentTransform = if (reducedMotion) {
                            fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                        } else {
                            (fadeIn(tween(210, delayMillis = 45, easing = KumaMotion.EaseOutQuint)) +
                                scaleIn(initialScale = 0.94f, animationSpec = KumaMotion.morphContainerSpring())) togetherWith
                                (fadeOut(tween(115, easing = KumaMotion.EaseOutQuint)) +
                                    scaleOut(targetScale = 0.95f, animationSpec = tween(115)))
                        }
                        contentTransform using SizeTransform(clip = true) { _, _ ->
                            if (reducedMotion) snap() else KumaMotion.morphContainerSpring()
                        }
                    }
                ) { mode ->
                    when (mode) {
                        FloatingTimerVisualMode.COLLAPSED -> {
                            val (triggerInteraction, triggerScale) = rememberKumaPressScale(targetScale = 0.92f)
                            Row(
                                modifier = Modifier
                                    .kumaScale(triggerScale)
                                    .clip(RoundedCornerShape(26.dp))
                                    .clickable(
                                        interactionSource = triggerInteraction,
                                        indication = LocalIndication.current
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isSetupOpen = true
                                    }
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = s.floatingTimerTriggerLabel,
                                    tint = colors.accentText,
                                    modifier = Modifier.size(19.dp)
                                )
                                KumaFitText(
                                    text = s.floatingTimerTriggerLabel,
                                    maxLines = 1,
                                    minFontSize = 11.sp,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                )
                            }
                        }

                        FloatingTimerVisualMode.SETUP -> {
                            FloatingTimerSetupContent(
                                previewContextTitle = previewContextTitle,
                                configuredSeconds = configuredSeconds,
                                selectedActivity = selectedActivity,
                                customActivityName = customActivityName,
                                showManualTimeEditor = showManualTimeEditor,
                                onSelectActivity = { activity ->
                                    selectedActivity = activity
                                    if (!hasUserAdjustedDuration) {
                                        configuredSeconds = activity.defaultSeconds
                                    }
                                },
                                onCustomActivityChange = { customActivityName = it },
                                onSelectDurationPreset = { sec ->
                                    hasUserAdjustedDuration = true
                                    configuredSeconds = sec
                                },
                                onStepSeconds = { delta ->
                                    hasUserAdjustedDuration = true
                                    configuredSeconds = (configuredSeconds + delta).coerceIn(2, 3600)
                                },
                                onToggleManualTime = { showManualTimeEditor = !showManualTimeEditor },
                                onManualSecondsChanged = { sec ->
                                    hasUserAdjustedDuration = true
                                    configuredSeconds = sec.coerceIn(2, 3600)
                                },
                                onCancel = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isSetupOpen = false
                                    showManualTimeEditor = false
                                },
                                onStart = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val finalSec = configuredSeconds.coerceIn(2, 3600)
                                    val contextualName = buildContextualTimerName(
                                        activity = selectedActivity,
                                        activityLabel = selectedActivityLabel,
                                        customLabel = customActivityName,
                                        durationSeconds = finalSec,
                                        fallbackLabel = s.floatingTimerActivityRest
                                    )
                                    isSetupOpen = false
                                    showManualTimeEditor = false
                                    restTimer.start(finalSec, exerciseName = contextualName)
                                }
                            )
                        }

                        FloatingTimerVisualMode.ACTIVE -> {
                            FloatingTimerActiveContent(
                                timerState = activeDisplay,
                                isInteractive = timerState.isVisible,
                                isCompleted = isCompleted,
                                isOvertime = isOvertime,
                                contextTitle = resolveFloatingTimerContextTitle(
                                    rawExerciseName = activeDisplay.exerciseName,
                                    totalSeconds = activeDisplay.totalSeconds,
                                    defaultActivityLabel = s.floatingTimerActivityRest
                                ),
                                onTogglePlayPause = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isCompleted) {
                                        restTimer.dismiss()
                                    } else if (timerState.isRunning) {
                                        restTimer.pause()
                                    } else {
                                        restTimer.resume()
                                    }
                                },
                                onEditSetup = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    configuredSeconds = activeDisplay.totalSeconds.coerceIn(2, 3600)
                                    isSetupOpen = true
                                },
                                onMinus = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    restTimer.addSeconds(-15)
                                },
                                onAdd = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    restTimer.addSeconds(30)
                                },
                                onDismiss = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    restTimer.dismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FloatingTimerSetupContent(
    previewContextTitle: String,
    configuredSeconds: Int,
    selectedActivity: FloatingTimerActivity,
    customActivityName: String,
    showManualTimeEditor: Boolean,
    onSelectActivity: (FloatingTimerActivity) -> Unit,
    onCustomActivityChange: (String) -> Unit,
    onSelectDurationPreset: (Int) -> Unit,
    onStepSeconds: (Int) -> Unit,
    onToggleManualTime: () -> Unit,
    onManualSecondsChanged: (Int) -> Unit,
    onCancel: () -> Unit,
    onStart: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val durationPresets = listOf(15, 30, 45, 60, 90, 120, 180, 300)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Contextual Preview Header (reflects selected activity + duration, never generic)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 8.dp)
                    .clip(PillShape)
                    .background(colors.accentTint)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                KumaFitText(
                    text = previewContextTitle,
                    maxLines = 1,
                    minFontSize = 10.sp,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.accentTextOnTint,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            // Interactive time badge with - / + quick adjustments
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val (minusInteraction, minusScale) = rememberKumaPressScale(targetScale = 0.90f)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .kumaScale(minusScale)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = minusInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button
                        ) {
                            val step = if (configuredSeconds <= 30) -5 else -15
                            onStepSeconds(step)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(KumaColors.SurfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = s.decreaseTimerDurationDesc,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                val (clockInteraction, clockScale) = rememberKumaPressScale(targetScale = 0.94f)
                Box(
                    modifier = Modifier
                        .kumaScale(clockScale)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = clockInteraction,
                            indication = LocalIndication.current,
                            onClick = onToggleManualTime
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(KumaColors.SurfaceContainer)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatFloatingTimerClock(configuredSeconds),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.accentText,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }

                val (plusInteraction, plusScale) = rememberKumaPressScale(targetScale = 0.90f)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .kumaScale(plusScale)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = plusInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button
                        ) {
                            val step = if (configuredSeconds < 30) 5 else 15
                            onStepSeconds(step)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(KumaColors.SurfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = s.increaseTimerDurationDesc,
                            tint = colors.accentText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Manual Min / Sec inline editor when user taps countdown clock
        KumaAnimatedVisibility(visible = showManualTimeEditor) {
            var minInput by rememberSaveable(showManualTimeEditor) { mutableStateOf("${configuredSeconds / 60}") }
            var secInput by rememberSaveable(showManualTimeEditor) { mutableStateOf("${configuredSeconds % 60}") }
            var lastPushedSeconds by remember(showManualTimeEditor) { mutableIntStateOf(configuredSeconds) }

            LaunchedEffect(configuredSeconds) {
                if (configuredSeconds != lastPushedSeconds) {
                    lastPushedSeconds = configuredSeconds
                    minInput = "${configuredSeconds / 60}"
                    secInput = "${configuredSeconds % 60}"
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = minInput,
                    onValueChange = { raw ->
                        if (raw.isEmpty() || raw.matches(Regex("""^\d{1,2}$"""))) {
                            val m = raw.toIntOrNull() ?: 0
                            val sec = (secInput.toIntOrNull() ?: 0).coerceAtMost(59)
                            val coerced = (m * 60 + sec).coerceIn(2, 3600)
                            if (raw.isNotEmpty() && m * 60 + sec > 3600) {
                                minInput = "${coerced / 60}"
                                secInput = "${coerced % 60}"
                            } else {
                                minInput = raw
                            }
                            lastPushedSeconds = coerced
                            onManualSecondsChanged(coerced)
                        }
                    },
                    label = { Text(s.customRestTimerMinutes) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = colors.border,
                        focusedLabelColor = colors.accentText,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = secInput,
                    onValueChange = { raw ->
                        if (raw.isEmpty() || raw.matches(Regex("""^\d{1,2}$"""))) {
                            val m = minInput.toIntOrNull() ?: 0
                            val parsedSec = raw.toIntOrNull() ?: 0
                            val sec = parsedSec.coerceAtMost(59)
                            val coerced = (m * 60 + sec).coerceIn(2, 3600)
                            if (raw.isNotEmpty() && (parsedSec > 59 || m * 60 + sec > 3600)) {
                                minInput = "${coerced / 60}"
                                secInput = "${coerced % 60}"
                            } else {
                                secInput = raw
                            }
                            lastPushedSeconds = coerced
                            onManualSecondsChanged(coerced)
                        }
                    },
                    label = { Text(s.customRestTimerSeconds) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = colors.border,
                        focusedLabelColor = colors.accentText,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Contextual Activity Chips (wrap naturally inside sheet so none clip at screen edge)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                FloatingTimerActivity.REST to s.floatingTimerActivityRest,
                FloatingTimerActivity.PLANK to s.floatingTimerActivityPlank,
                FloatingTimerActivity.STRETCHING to s.floatingTimerActivityStretching,
                FloatingTimerActivity.HIIT to s.floatingTimerActivityHiit,
                FloatingTimerActivity.CARDIO to s.floatingTimerActivityCardio,
                FloatingTimerActivity.CUSTOM to s.floatingTimerActivityCustom
            ).forEach { (activity, label) ->
                val isSelected = selectedActivity == activity
                val (chipInteraction, chipScale) = rememberKumaPressScale(targetScale = 0.94f)
                val chipBg = animateColorAsState(
                    targetValue = if (isSelected) colors.accentFill else KumaColors.SurfaceContainer,
                    animationSpec = KumaMotion.effectsSpec(160)
                ).value
                val chipText = animateColorAsState(
                    targetValue = if (isSelected) colors.onAccentFill else colors.textPrimary,
                    animationSpec = KumaMotion.effectsSpec(160)
                ).value
                Box(
                    modifier = Modifier
                        .kumaScale(chipScale)
                        .clip(PillShape)
                        .background(chipBg)
                        .clickable(
                            interactionSource = chipInteraction,
                            indication = null
                        ) { onSelectActivity(activity) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = chipText
                        )
                    )
                }
            }
        }

        KumaAnimatedVisibility(visible = selectedActivity == FloatingTimerActivity.CUSTOM) {
            OutlinedTextField(
                value = customActivityName,
                onValueChange = { if (it.length <= 28) onCustomActivityChange(it) },
                placeholder = { Text(s.floatingTimerCustomPlaceholder) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentFill,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Quick Duration Chips
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            durationPresets.forEach { secPreset ->
                val isSelected = configuredSeconds == secPreset
                val (presetInteraction, presetScale) = rememberKumaPressScale(targetScale = 0.93f)
                val presetBg = animateColorAsState(
                    targetValue = if (isSelected) colors.accentTint else KumaColors.SurfaceContainer,
                    animationSpec = KumaMotion.effectsSpec(150)
                ).value
                val presetText = animateColorAsState(
                    targetValue = if (isSelected) colors.accentTextOnTint else colors.textSecondary,
                    animationSpec = KumaMotion.effectsSpec(150)
                ).value
                val presetBorder = animateColorAsState(
                    targetValue = if (isSelected) colors.accentFill else Color.Transparent,
                    animationSpec = KumaMotion.effectsSpec(150)
                ).value
                val label = if (secPreset >= 60 && secPreset % 60 == 0) {
                    "${secPreset / 60} ${s.minAbbrev}"
                } else {
                    s.secondsShort(secPreset)
                }
                Box(
                    modifier = Modifier
                        .kumaScale(presetScale)
                        .clip(PillShape)
                        .background(presetBg)
                        .border(1.dp, presetBorder, PillShape)
                        .clickable(
                            interactionSource = presetInteraction,
                            indication = null
                        ) { onSelectDurationPreset(secPreset) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = presetText,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }

        // Clean Dual Actions: Batal & Mulai Timer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (cancelInteraction, cancelScale) = rememberKumaPressScale(targetScale = 0.95f)
            Box(
                modifier = Modifier
                    .weight(0.82f)
                    .heightIn(min = 48.dp)
                    .kumaScale(cancelScale)
                    .clip(PillShape)
                    .background(KumaColors.SurfaceContainer)
                    .clickable(
                        interactionSource = cancelInteraction,
                        indication = LocalIndication.current,
                        onClick = onCancel
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                KumaFitText(
                    text = s.cancel,
                    maxLines = 1,
                    minFontSize = 10.sp,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                )
            }

            val (startInteraction, startScale) = rememberKumaPressScale(targetScale = 0.95f)
            Box(
                modifier = Modifier
                    .weight(1.18f)
                    .heightIn(min = 48.dp)
                    .kumaScale(startScale)
                    .clip(PillShape)
                    .background(colors.accentFill)
                    .clickable(
                        interactionSource = startInteraction,
                        indication = LocalIndication.current,
                        onClick = onStart
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                KumaFitText(
                    text = s.floatingTimerStartAction,
                    maxLines = 1,
                    minFontSize = 10.sp,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onAccentFill
                    )
                )
            }
        }
    }
}

@Composable
private fun FloatingTimerActiveContent(
    timerState: RestTimerState,
    isInteractive: Boolean,
    isCompleted: Boolean,
    isOvertime: Boolean,
    contextTitle: String,
    onTogglePlayPause: () -> Unit,
    onEditSetup: () -> Unit,
    onMinus: () -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val statusColor = animateColorAsState(
        targetValue = if (isOvertime) colors.error else colors.accentText,
        animationSpec = KumaMotion.effectsSpec(180)
    ).value

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val (ringInteraction, ringScale) = rememberKumaPressScale(enabled = isInteractive, targetScale = 0.90f)
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .kumaScale(ringScale)
                .clip(CircleShape)
                .clickable(
                    enabled = isInteractive,
                    interactionSource = ringInteraction,
                    indication = LocalIndication.current,
                    onClick = onTogglePlayPause
                ),
            contentAlignment = Alignment.Center
        ) {
            val animatedProgress = animateFloatAsState(
                targetValue = if (isCompleted) 1f else timerState.progressFraction,
                animationSpec = KumaMotion.effectsSpec(220)
            ).value
            KumaRestTimerBreathGlow(
                isVisible = isInteractive,
                isRunning = timerState.isRunning,
                isCompleted = isCompleted,
                modifier = Modifier.size(46.dp)
            )
            CircularProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.size(34.dp),
                color = if (isOvertime) colors.error else colors.accentChart,
                trackColor = colors.surfaceVariant,
                strokeWidth = 3.dp
            )
            KumaAnimatedIcon(
                imageVector = when {
                    isCompleted -> Icons.Default.Check
                    timerState.isRunning -> Icons.Default.Pause
                    else -> Icons.Default.PlayArrow
                },
                contentDescription = when {
                    isCompleted -> s.complete
                    timerState.isRunning -> s.pause
                    else -> s.play
                },
                tint = statusColor,
                modifier = Modifier.size(16.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = isInteractive, onClick = onEditSetup)
                .padding(horizontal = 2.dp)
        ) {
            Text(
                text = contextTitle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    color = if (isCompleted) statusColor else colors.textSecondary,
                    fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                )
            )
            KumaFitText(
                text = timerState.formattedTime,
                maxLines = 1,
                minFontSize = 13.sp,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor,
                    fontFeatureSettings = "tnum"
                )
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isCompleted) {
                val (minusInteraction, minusScale) = rememberKumaPressScale(enabled = isInteractive, targetScale = 0.92f)
                val minusLabel = "-${s.timerBadgeSeconds(15)}"
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = FLOATING_TIMER_MIN_TOUCH_TARGET_DP.dp, minHeight = FLOATING_TIMER_MIN_TOUCH_TARGET_DP.dp)
                        .kumaScale(minusScale)
                        .clip(PillShape)
                        .semantics { contentDescription = "${s.decreaseTimerDurationDesc} $minusLabel" }
                        .clickable(
                            enabled = isInteractive,
                            interactionSource = minusInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = onMinus
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(colors.surfaceVariant)
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = minusLabel,
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }

            val (addInteraction, addScale) = rememberKumaPressScale(enabled = isInteractive, targetScale = 0.92f)
            val addLabel = "+${s.timerBadgeSeconds(30)}"
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = FLOATING_TIMER_MIN_TOUCH_TARGET_DP.dp, minHeight = FLOATING_TIMER_MIN_TOUCH_TARGET_DP.dp)
                    .kumaScale(addScale)
                    .clip(PillShape)
                    .semantics { contentDescription = "${s.increaseTimerDurationDesc} $addLabel" }
                    .clickable(
                        enabled = isInteractive,
                        interactionSource = addInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onAdd
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = addLabel,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accentText,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            val (closeInteraction, closeScale) = rememberKumaPressScale(enabled = isInteractive, targetScale = 0.90f)
            IconButton(
                onClick = onDismiss,
                enabled = isInteractive,
                interactionSource = closeInteraction,
                modifier = Modifier
                    .size(FLOATING_TIMER_MIN_TOUCH_TARGET_DP.dp)
                    .kumaScale(closeScale)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = s.close,
                    tint = colors.textSubtle,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

internal const val FLOATING_TIMER_MIN_TOUCH_TARGET_DP = 48
