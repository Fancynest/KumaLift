package com.bearbones.kumalift.features.logger

import kotlinx.datetime.Clock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.yield
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaAnimatedIcon
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaFloatingToolbar
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaOriginOverlayHost
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaOriginSource
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaOriginTrigger
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.bearbones.kumalift.core.designsystem.KumaDeleteConfirmationDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.core.bluetooth.BleHeartRateManager
import com.bearbones.kumalift.core.designsystem.KeepScreenOn
import com.bearbones.kumalift.core.designsystem.KumaBadge
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.sound.SoundEvent
import com.bearbones.kumalift.core.sound.SoundManager
import com.bearbones.kumalift.core.notification.rememberNotificationPermissionLauncher
import com.bearbones.kumalift.core.notification.rememberWorkoutReminderManager
import com.bearbones.kumalift.core.timer.RestTimerCoordinator
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.KumaSetCheckbox
import com.bearbones.kumalift.core.designsystem.LocalKumaCelebrationController
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.localization.localizedEquipmentDetail
import com.bearbones.kumalift.core.localization.localizedMuscleSubtitle
import com.bearbones.kumalift.core.localization.routineRestBadgeLabel
import com.bearbones.kumalift.core.timer.RestTimer
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.formatHoldDurationCompact
import com.bearbones.kumalift.data.repository.ExerciseRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.features.library.ExerciseDetailScreen
import com.bearbones.kumalift.features.library.ExerciseDetailTab
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.EquipmentSettings
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.GymEquipmentProfile
import com.bearbones.kumalift.domain.model.IntensityScale
import com.bearbones.kumalift.domain.model.LoggingSettings
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.PlateCalculator
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.WorkoutExercise
import com.bearbones.kumalift.features.settings.GymProfilePickerDialog
import com.bearbones.kumalift.features.settings.localizedDisplayName
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveWorkoutLoggerScreen(
    workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository? = null,
    exerciseRepository: ExerciseRepository? = null,
    personalRecordRepository: com.bearbones.kumalift.data.repository.PersonalRecordRepository? = null,
    onNavigateBack: () -> Unit,
    onFinishWorkout: () -> Unit,
    onAddExerciseClick: () -> Unit
) {
    val activeWorkout by workoutRepository.activeWorkout.collectAsState()
    val completedWorkouts by workoutRepository.completedWorkouts.collectAsState()
    val repoExercises by (exerciseRepository?.exercises ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }).collectAsState()
    val allPersonalRecords by (personalRecordRepository?.personalRecords ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }).collectAsState()
    val settings = settingsRepository?.settings?.collectAsState()?.value ?: UserSettings()
    val s = LocalStrings.current
    val restTimer = remember { RestTimerCoordinator.getOrCreateTimer() }
    val timerState by restTimer.state.collectAsState()
    val holdTimerState by workoutRepository.holdTimerState.collectAsState()
    val reminderManager = rememberWorkoutReminderManager()
    val requestNotificationPermission = rememberNotificationPermissionLauncher {}

    var inspectedExerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    val inspectedExercise = inspectedExerciseId?.let { id ->
        repoExercises.find { it.id == id }
            ?: activeWorkout?.exercises?.find { it.exercise.id == id }?.exercise
    }
    var cachedInspectedExercise by remember { mutableStateOf<Exercise?>(null) }
    if (inspectedExercise != null) {
        cachedInspectedExercise = inspectedExercise
    }
    var showConfirmFinishDialog by remember { mutableStateOf(false) }
    var showEmptyFinishDialog by remember { mutableStateOf(false) }
    var showLeaveLoggerDialog by remember { mutableStateOf(false) }
    var showCancelWorkoutDialog by remember { mutableStateOf(false) }
    var smartGymTargetExerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    var smartGymOpenAlternatives by rememberSaveable { mutableStateOf(false) }
    var showProfilePickerDialog by remember { mutableStateOf(false) }

    val activeEquipmentProfile = remember(settings.equipment) { settings.equipment.effectiveActiveProfile() }
    val onSelectEquipmentProfile = remember(settingsRepository) {
        settingsRepository?.let { repo ->
            { id: String -> repo.selectEquipmentProfile(id) }
        }
    }

    val connectedBleDevice by BleHeartRateManager.connectedDevice.collectAsState()
    val currentBleBpm by BleHeartRateManager.currentHeartRateBpm.collectAsState()
    val workout = activeWorkout
    var showDeferredReturnBanner by rememberSaveable(workout?.id) { mutableStateOf(false) }

    LaunchedEffect(workout?.exercises) {
        if (workout?.exercises?.none { it.isDeferred } == true) {
            showDeferredReturnBanner = false
        }
    }

    // T10: Handle back navigation in active workout logger
    KumaBackHandler(enabled = true) {
        if (smartGymTargetExerciseId != null) {
            smartGymTargetExerciseId = null
            smartGymOpenAlternatives = false
        } else if (inspectedExerciseId != null) {
            inspectedExerciseId = null
        } else if (showConfirmFinishDialog) {
            showConfirmFinishDialog = false
        } else if (showEmptyFinishDialog) {
            showEmptyFinishDialog = false
        } else if (showCancelWorkoutDialog) {
            showCancelWorkoutDialog = false
        } else if (showLeaveLoggerDialog) {
            showLeaveLoggerDialog = false
        } else if (workout != null && settings.logging.confirmFinish) {
            showLeaveLoggerDialog = true
        } else {
            onNavigateBack()
        }
    }

    LaunchedEffect(settings) {
        RestTimerCoordinator.userSettingsProvider = { settings }
    }

    var askedNotifPermThisSession by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(workout?.id, timerState.isVisible) {
        if (!askedNotifPermThisSession &&
            workout != null &&
            (settings.notifications.restTimerAlert || settings.notifications.ongoingWorkout) &&
            !reminderManager.hasNotificationPermission()
        ) {
            askedNotifPermThisSession = true
            requestNotificationPermission()
        }
    }

    // T4: Wire keepScreenOn setting to real behavior
    KeepScreenOn(keepOn = workout != null && settings.logging.keepScreenOn)

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val celebrationController = LocalKumaCelebrationController.current
    val doFinishWorkout = {
        val currentWorkout = workoutRepository.activeWorkout.value ?: workout
        if (currentWorkout != null) {
            val previousCompleted = workoutRepository.completedWorkouts.value
            val finished = workoutRepository.finishWorkout(
                sessionRpe = 8.5,
                requireCompletedSets = true
            )
            if (finished != null) {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                restTimer.dismiss()
                com.bearbones.kumalift.domain.model.KumaStreakMilestones
                    .detectNewStreakMilestone(
                        previousWorkouts = previousCompleted,
                        finishedWorkout = finished
                    )
                    ?.let { milestoneDays ->
                        celebrationController?.showStreakMilestone(milestoneDays)
                    }
                SoundManager.trigger(SoundEvent.WORKOUT_DONE, settings)
                onFinishWorkout()
            } else {
                showEmptyFinishDialog = true
            }
        }
    }
    val handleFinishClick = {
        val currentWorkout = workoutRepository.activeWorkout.value ?: workout
        when {
            currentWorkout == null -> Unit
            currentWorkout.totalCompletedSets == 0 -> showEmptyFinishDialog = true
            settings.logging.confirmFinish -> showConfirmFinishDialog = true
            else -> doFinishWorkout()
        }
    }
    val discardWorkoutSession = {
        restTimer.dismiss()
        workoutRepository.cancelWorkout()
        onNavigateBack()
    }

    val computeElapsed = {
        if (workout == null || workout.startTimeEpochMs <= 0L) 0L
        else {
            val now = Clock.System.now().toEpochMilliseconds()
            if (workout.isPaused && workout.pausedAtEpochMs != null) {
                maxOf(0L, (workout.pausedAtEpochMs - workout.startTimeEpochMs - workout.totalPausedDurationMs) / 1000L)
            } else {
                maxOf(0L, (now - workout.startTimeEpochMs - workout.totalPausedDurationMs) / 1000L)
            }
        }
    }

    var elapsedSeconds by remember(workout?.id, workout?.startTimeEpochMs) {
        mutableStateOf(computeElapsed())
    }

    LaunchedEffect(workout?.id, workout?.startTimeEpochMs, workout?.isPaused, workout?.pausedAtEpochMs) {
        while (workout != null && workout.startTimeEpochMs > 0L) {
            elapsedSeconds = computeElapsed()
            if (workout.isPaused) break
            delay(1000)
        }
    }

    val formattedTimer = remember(elapsedSeconds) {
        val hours = elapsedSeconds / 3600
        val minutes = (elapsedSeconds % 3600) / 60
        val seconds = elapsedSeconds % 60
        if (hours > 0) {
            "${hours}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
        } else {
            "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
        }
    }

    val density = LocalDensity.current
    val isKeyboardOpen = WindowInsets.ime.getBottom(density) > 0
    val systemNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var floatingBarHeightPx by remember { mutableStateOf(0) }
    val loggerBottomClearance = when {
        isKeyboardOpen -> 24.dp
        floatingBarHeightPx > 0 -> with(density) { floatingBarHeightPx.toDp() } + 16.dp
        else -> systemNavBottom + 176.dp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KumaColors.CanvasLowest)
    ) {
        if (workout == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = s.noActiveSessionMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = KumaColors.TextMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        workoutRepository.startEmptyWorkout(s.freestyleWorkoutName)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalKumaColors.current.accentFill,
                        contentColor = LocalKumaColors.current.onAccentFill
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = s.freestyleWorkoutCardTitle,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onNavigateBack
                ) {
                    Text(
                        text = s.back,
                        color = LocalKumaColors.current.textSecondary
                    )
                }
            }
        } else {
            val metrics = KumaTheme.metrics
            val listState = rememberLazyListState()
            val coroutineScope = rememberCoroutineScope()
            Column(modifier = Modifier.fillMaxSize()) {
                // Top App Bar with statusBarsPadding
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(KumaColors.SurfaceDim)
                        .statusBarsPadding()
                        .padding(
                            horizontal = metrics.screenHorizontalPadding,
                            vertical = if (metrics.isUltraCompact) 10.dp else 14.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.smallGap)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (backMod, backTrigger) = rememberKumaOriginTrigger(
                            originKey = "logger_back_dialog",
                            cornerRadius = 10.dp,
                            tintColor = KumaColors.SurfaceContainer,
                            pressScale = 0.90f,
                            onTrigger = onNavigateBack
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .then(backMod)
                                .clickable(onClick = backTrigger),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(KumaColors.SurfaceContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = s.back,
                                    tint = KumaColors.OnSurface
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        KumaFitText(
                            text = s.workoutLogTitle,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = KumaColors.TextWhite
                            ),
                            maxLines = 2,
                            minFontSize = 13.sp
                        )
                    }

                    // Selesai Button in Top Bar
                    val (finishMod, finishTrigger) = rememberKumaOriginTrigger(
                        originKey = "logger_finish_dialog",
                        cornerRadius = 10.dp,
                        tintColor = KumaColors.ElectricLime,
                        pressScale = 0.95f
                    ) {
                        handleFinishClick()
                    }
                    Box(
                        modifier = Modifier
                            .then(finishMod)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KumaColors.ElectricLime)
                            .clickable(onClick = finishTrigger)
                            .padding(horizontal = if (metrics.isUltraCompact) 12.dp else 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        KumaFitText(
                            text = s.finish,
                            maxLines = 1,
                            minFontSize = 11.sp,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = KumaColors.OnElectricLime
                            )
                        )
                    }
                }

                // Scrollable Content
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .kumaKeyboardAvoidance()
                        .padding(horizontal = metrics.screenHorizontalPadding),
                    contentPadding = PaddingValues(bottom = loggerBottomClearance),
                    verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        // Top Telemetry Header Card
                        KumaCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = KumaColors.SurfaceContainerLow,
                            cornerRadius = 18.dp
                        ) {
                            Column(modifier = Modifier.padding(metrics.cardPadding)) {
                                @Composable
                                fun TelemetryPills() {
                                    FlowRow(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (connectedBleDevice != null) {
                                            val reducedMotion = LocalKumaReducedMotion.current
                                            val heartScale = if (reducedMotion) {
                                                1f
                                            } else {
                                                val infiniteTransition = rememberInfiniteTransition()
                                                infiniteTransition.animateFloat(
                                                    initialValue = 0.9f,
                                                    targetValue = 1.15f,
                                                    animationSpec = infiniteRepeatable(
                                                        animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                                                        repeatMode = RepeatMode.Reverse
                                                    )
                                                ).value
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(KumaColors.SurfaceContainerHigh)
                                                    .border(
                                                        1.dp,
                                                        LocalKumaColors.current.error.copy(alpha = 0.35f),
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Favorite,
                                                    contentDescription = null,
                                                    tint = LocalKumaColors.current.error,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .scale(heartScale)
                                                )
                                                Text(
                                                    text = if (currentBleBpm != null && currentBleBpm!! > 0) "${currentBleBpm} ${s.bleBpmUnit}" else "--",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        color = LocalKumaColors.current.textPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        // Timer Box (Interactive pause/resume with accurate wall-clock timer)
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (workout.isPaused) KumaColors.SurfaceContainerHighest else KumaColors.SurfaceContainerHigh)
                                                .border(
                                                    1.dp,
                                                    if (workout.isPaused) LocalKumaColors.current.warning else KumaColors.BorderDefault,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    if (workout.isPaused) {
                                                        workoutRepository.resumeWorkout()
                                                    } else {
                                                        workoutRepository.pauseWorkout()
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            KumaAnimatedIcon(
                                                imageVector = if (workout.isPaused) Icons.Default.PlayArrow else Icons.Default.Timer,
                                                contentDescription = null,
                                                tint = if (workout.isPaused) LocalKumaColors.current.warning else LocalKumaColors.current.accentText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = formattedTimer,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    color = if (workout.isPaused) LocalKumaColors.current.warning else LocalKumaColors.current.textPrimary,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                @Composable
                                fun WorkoutTitleBlock(modifier: Modifier = Modifier) {
                                    Column(modifier = modifier) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(if (LocalKumaColors.current.isDark) LocalKumaColors.current.accentFill else LocalKumaColors.current.accentChart)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = s.activeWorkoutBadge,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = LocalKumaColors.current.accentText,
                                                        letterSpacing = 0.8.sp
                                                    )
                                                )
                                            }
                                            if (settingsRepository != null && settings.equipment.resolvedProfiles().size > 1) {
                                                Row(
                                                    modifier = Modifier
                                                        .clip(PillShape)
                                                        .background(LocalKumaColors.current.surfaceVariant)
                                                        .clickable { showProfilePickerDialog = true }
                                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = activeEquipmentProfile.localizedDisplayName(s),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = LocalKumaColors.current.textPrimary,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowDown,
                                                        contentDescription = null,
                                                        tint = LocalKumaColors.current.textSecondary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = workout.title,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = if (metrics.isUltraCompact) 19.sp else 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = LocalKumaColors.current.textPrimary
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (metrics.isCompactOrNarrower && connectedBleDevice != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        WorkoutTitleBlock(modifier = Modifier.fillMaxWidth())
                                        TelemetryPills()
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        WorkoutTitleBlock(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp)
                                        )
                                        TelemetryPills()
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                // Progress Bar
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.completedTargetLabel,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KumaColors.TextSecondary
                                    )
                                    KumaFitText(
                                        text = s.completedSetsProgress(
                                            workout.totalCompletedSets,
                                            workout.totalSets,
                                            (workout.progressFraction * 100).toInt()
                                        ),
                                        maxLines = 1,
                                        minFontSize = 9.5.sp,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = LocalKumaColors.current.accentText
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                val animatedWorkoutProgress = androidx.compose.animation.core.animateFloatAsState(
                                    targetValue = workout.progressFraction,
                                    animationSpec = androidx.compose.animation.core.spring(
                                        stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                    )
                                ).value
                                LinearProgressIndicator(
                                    progress = { animatedWorkoutProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(PillShape),
                                    color = LocalKumaColors.current.accentChart,
                                    trackColor = KumaColors.SurfaceContainerHighest
                                )
                            }
                        }
                    }

                    item(key = "paused_workout_banner") {
                        KumaAnimatedVisibility(visible = workout.isPaused) {
                            KumaCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = LocalKumaColors.current.warningTint,
                                cornerRadius = 14.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(LocalKumaColors.current.warning.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Timer,
                                                contentDescription = null,
                                                tint = LocalKumaColors.current.warning,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = s.pauseWorkoutButton.uppercase(),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = LocalKumaColors.current.warning
                                                )
                                            )
                                            Text(
                                                text = s.resumeWorkoutButton,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = KumaColors.TextSecondary
                                                )
                                            )
                                        }
                                    }
                                    val (resumeInteraction, resumeScale) = rememberKumaPressScale(targetScale = 0.94f)
                                    Box(
                                        modifier = Modifier
                                            .kumaScale(resumeScale)
                                            .clip(PillShape)
                                            .background(LocalKumaColors.current.warning)
                                            .clickable(
                                                interactionSource = resumeInteraction,
                                                indication = null
                                            ) { workoutRepository.resumeWorkout() }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = s.resumeWorkoutButton,
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = LocalKumaColors.current.onWarning
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val activeExercises = workout.exercises.filterNot { it.isDeferred }
                    val deferredExercises = workout.exercises.filter { it.isDeferred }
                    val isDeloadBannerVisible = workout.title.contains("[Deload]", ignoreCase = true)
                    val isDeferredBannerVisible = showDeferredReturnBanner && deferredExercises.isNotEmpty()

                    // Deload Week Banner if active or workout marked [Deload]
                    if (isDeloadBannerVisible) {
                        item {
                            val bannerColors = LocalKumaColors.current
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bannerColors.recoveryFresh.copy(alpha = 0.12f))
                                    .border(1.dp, bannerColors.recoveryFresh.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.phaseDeload,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = bannerColors.recoveryFresh
                                        )
                                    )
                                    Text(
                                        text = s.deloadActiveBanner,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = KumaColors.TextMuted,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Deferred Return Banner (Smart Gym Mode)
                    if (isDeferredBannerVisible) {
                        item(key = "deferred_return_banner") {
                            val firstDeferred = deferredExercises.first()
                            val bannerColors = LocalKumaColors.current
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bannerColors.surface)
                                    .border(1.dp, bannerColors.border, RoundedCornerShape(16.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .fillMaxHeight()
                                        .background(bannerColors.accentFill)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val bannerExerciseTitle = if (deferredExercises.size > 1) {
                                            "${firstDeferred.exercise.name} (+${deferredExercises.size - 1})"
                                        } else {
                                            firstDeferred.exercise.name
                                        }
                                        Text(
                                            text = s.deferredBannerTitle(bannerExerciseTitle),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = bannerColors.textPrimary
                                            )
                                        )
                                        Text(
                                            text = s.deferredBannerSubtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = bannerColors.textSecondary
                                            )
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bannerColors.accentFill)
                                                .clickable(role = Role.Button) {
                                                    workoutRepository.resumeDeferredExerciseInActiveWorkout(firstDeferred.id)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = s.resumeDeferredAction,
                                                maxLines = 1,
                                                softWrap = false,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = bannerColors.onAccentFill
                                                )
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bannerColors.surfaceVariant)
                                                .border(1.dp, bannerColors.border, RoundedCornerShape(12.dp))
                                                .clickable(role = Role.Button) {
                                                    smartGymTargetExerciseId = firstDeferred.id
                                                    smartGymOpenAlternatives = true
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = s.replaceShortAction,
                                                maxLines = 1,
                                                softWrap = false,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = bannerColors.textPrimary
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Exercise Cards List
                    items(activeExercises, key = { it.id }) { we ->
                        val handleSetCompleted: (String) -> Unit = { setId ->
                            val liveAfter = workoutRepository.activeWorkout.value
                            val updatedExercise = liveAfter?.exercises?.find { it.id == we.id }
                                ?: liveAfter?.exercises?.find { it.exercise.id == we.exercise.id }
                            val updatedSet = updatedExercise?.sets?.find { it.id == setId }
                            if (updatedSet != null && updatedSet.isPr) {
                                val resolvedExercise = (updatedExercise ?: we).exercise
                                celebrationController?.showPersonalRecord(
                                    exerciseName = resolvedExercise.name,
                                    achievementText = com.bearbones.kumalift.domain.model.KumaStreakMilestones
                                        .formatPrCelebrationDetail(
                                            set = updatedSet,
                                            exercise = resolvedExercise,
                                            strings = s,
                                            weightUnit = settings.units.weightUnit,
                                            language = settings.appearance.language
                                        )
                                )
                            }
                            SoundManager.trigger(
                                if (updatedSet?.isPr == true) SoundEvent.PR else SoundEvent.SET_DONE,
                                settings
                            )

                            val hadDeferredBannerBefore = showDeferredReturnBanner
                            val hasDeferredNow = liveAfter?.exercises?.any { it.isDeferred } == true
                            if (hasDeferredNow) {
                                showDeferredReturnBanner = true
                            }
                            val bannerJustAppeared = !hadDeferredBannerBefore && hasDeferredNow

                            if (settings.logging.restTimerAutoStart) {
                                val liveExercise = updatedExercise ?: we
                                val completedSet = updatedSet ?: liveExercise.sets.firstOrNull { it.id == setId }
                                val durationSec = completedSet?.restTimerSeconds?.takeIf { it > 0 }
                                    ?: liveExercise.restTimerSeconds.takeIf { it > 0 }
                                    ?: if (settings.logging.restTimerSeparateByType) {
                                        if (liveExercise.exercise.movementType == MovementType.COMPOUND) {
                                            settings.logging.restTimerCompoundSec
                                        } else {
                                            settings.logging.restTimerIsolationSec
                                        }
                                    } else {
                                        settings.logging.restTimerDefaultSec
                                    }
                                restTimer.start(durationSec.coerceAtLeast(1), liveExercise.exercise.name)
                            }

                            if (settings.logging.smartSupersetScrolling) {
                                val liveWorkout = workoutRepository.activeWorkout.value ?: workout
                                val liveActive = liveWorkout.exercises.filterNot { it.isDeferred }
                                val targetExIdx = findNextSupersetScrollTargetIndex(
                                    exercises = liveActive,
                                    currentExerciseId = we.id
                                )
                                if (targetExIdx != null) {
                                    val liveHasDeferredBanner = (showDeferredReturnBanner || bannerJustAppeared) &&
                                        liveWorkout.exercises.any { it.isDeferred }
                                    val headerCount = 2 +
                                        (if (liveWorkout.title.contains("[Deload]", ignoreCase = true)) 1 else 0) +
                                        (if (liveHasDeferredBanner) 1 else 0)
                                    coroutineScope.launch {
                                        if (bannerJustAppeared) yield()
                                        listState.animateScrollToItem(headerCount + targetExIdx)
                                    }
                                }
                            }
                        }

                        val previousSets = remember(completedWorkouts, we.exercise.id) {
                            workoutRepository.getPreviousCompletedSetsForExercise(we.exercise.id)
                        }
                        val exercisePrs = remember(allPersonalRecords, we.exercise.id) {
                            allPersonalRecords.filter { it.exerciseId == we.exercise.id }
                        }
                        Box(modifier = Modifier.animateItem()) {
                            ExerciseLoggingCard(
                                workoutExercise = we,
                                allExercises = repoExercises,
                                exercisePrs = exercisePrs,
                                previousSessionSets = previousSets,
                                settings = settings,
                                holdTimerState = holdTimerState,
                                onToggleSet = { setId ->
                                    workoutRepository.toggleSetCompletion(
                                        exerciseId = we.id,
                                        setId = setId,
                                        currentHeartRateBpm = currentBleBpm
                                    ) { completed ->
                                        if (completed) handleSetCompleted(setId)
                                    }
                                },
                                onUpdateSet = { setId, weight, reps ->
                                    workoutRepository.updateSet(we.id, setId, weight, reps)
                                },
                                onUpdateSetImplementCount = { setId, count ->
                                    workoutRepository.updateSetImplementCount(we.id, setId, count)
                                },
                                onUpdateSetDuration = { setId, sec ->
                                    workoutRepository.updateSetDuration(we.id, setId, sec)
                                },
                                onUpdateSetType = { setId, setType ->
                                    workoutRepository.updateSetType(we.id, setId, setType)
                                },
                                onUpdateSetRpe = { setId, rpe ->
                                    workoutRepository.updateSetRpe(we.id, setId, rpe)
                                },
                                onUpdateSetPrevious = { setId, prevW, prevR ->
                                    workoutRepository.updateSetPrevious(we.id, setId, prevW, prevR)
                                },
                                onUpdateSetPreviousDuration = { setId, prevW, prevDur ->
                                    workoutRepository.updateSetPrevious(we.id, setId, prevW, null, prevDur)
                                },
                                onStartHoldCountdown = { setId, sec ->
                                    workoutRepository.startHoldCountdown(we.id, setId, sec)
                                },
                                onPauseHoldCountdown = { workoutRepository.pauseHoldCountdown() },
                                onResumeHoldCountdown = { workoutRepository.resumeHoldCountdown() },
                                onFinishHoldEarly = {
                                    val targetSetId = holdTimerState.setId
                                    workoutRepository.finishHoldCountdownEarly(currentHeartRateBpm = currentBleBpm) { completed ->
                                        if (completed && targetSetId.isNotBlank()) {
                                            handleSetCompleted(targetSetId)
                                        }
                                    }
                                },
                                onCancelHoldCountdown = { workoutRepository.cancelHoldCountdown() },
                            onUpdateRestTimer = { newRest ->
                                workoutRepository.updateExerciseRestTimer(we.id, newRest)
                            },
                            onUpdateAllSetsRestTimers = { newRest, perSetTimers ->
                                workoutRepository.updateAllSetsRestTimers(we.id, newRest, perSetTimers)
                            },
                            onUpdateSetRestTimer = { setId, restSec ->
                                workoutRepository.updateSetRestTimer(we.id, setId, restSec)
                            },
                            onAddSet = {
                                workoutRepository.addSetToExercise(we.id)
                            },
                            onRemoveLastSet = {
                                val lastSet = we.sets.lastOrNull()
                                if (lastSet != null) {
                                    workoutRepository.removeSetFromExercise(we.id, lastSet.id)
                                }
                            },
                            onRemoveExercise = {
                                workoutRepository.removeExerciseFromActiveWorkout(we.id)
                            },
                            onUpdateNotes = { notes ->
                                workoutRepository.updateExerciseNotes(we.id, notes)
                            },
                            onAddWarmupSets = {
                                workoutRepository.addWarmupSetsToExercise(we.id)
                            },
                            onReplaceExercise = { newExercise ->
                                workoutRepository.replaceExerciseInActiveWorkout(we.id, newExercise)
                            },
                            onApplyProgression = { newWeight, targetReps ->
                                workoutRepository.applyProgressionToExercise(we.id, newWeight, targetReps)
                            },
                            onToggleSuperset = {
                                val nextSs = when (we.supersetGroupId) {
                                    null -> "A"
                                    "A" -> "B"
                                    "B" -> null
                                    else -> null
                                }
                                workoutRepository.updateExerciseSupersetGroup(we.id, nextSs)
                            },
                            onViewExercise = {
                                inspectedExerciseId = we.exercise.id
                            },
                            onOpenSmartGymMode = {
                                smartGymTargetExerciseId = we.id
                                smartGymOpenAlternatives = false
                            },
                            onSelectEquipmentProfile = onSelectEquipmentProfile,
                            onUndoSessionReplacement = {
                                workoutRepository.undoSessionReplacement(we.id)
                            }
                        )
                        }
                    }

                    // Deferred Exercises Section (Smart Gym Mode)
                    if (deferredExercises.isNotEmpty()) {
                        item(key = "deferred_exercises_section") {
                            val defColors = LocalKumaColors.current
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = s.deferredSectionHeader(deferredExercises.size).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = defColors.textSecondary,
                                        letterSpacing = 0.6.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                deferredExercises.forEach { defWe ->
                                    val remainingSets = defWe.sets.count { !it.isCompleted }.takeIf { it > 0 } ?: defWe.sets.size
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(defColors.surface)
                                            .border(1.dp, defColors.border, RoundedCornerShape(16.dp))
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = defWe.exercise.name,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = defColors.textPrimary
                                                )
                                            )
                                            Text(
                                                text = "${defWe.exercise.localizedEquipmentDetail(s)} · $remainingSets ${s.setsAbbrev}",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = defColors.textSecondary
                                                )
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(defColors.accentFill)
                                                    .clickable(role = Role.Button) {
                                                        workoutRepository.resumeDeferredExerciseInActiveWorkout(defWe.id)
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = s.continueDeferredAction,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = defColors.onAccentFill
                                                    )
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(defColors.surfaceVariant)
                                                    .border(1.dp, defColors.border, RoundedCornerShape(12.dp))
                                                    .clickable(role = Role.Button) {
                                                        smartGymTargetExerciseId = defWe.id
                                                        smartGymOpenAlternatives = true
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = s.replaceShortAction,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = defColors.textPrimary
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action Buttons
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KumaColors.SurfaceContainer)
                                    .border(1.dp, KumaColors.BorderDefault, RoundedCornerShape(14.dp))
                                    .clickable(onClick = onAddExerciseClick)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.addExerciseButton,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = LocalKumaColors.current.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KumaColors.ElectricLime)
                                    .clickable { handleFinishClick() }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.finishWorkoutButton,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = KumaColors.OnElectricLime,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KumaColors.SurfaceContainer)
                                    .border(1.dp, KumaColors.ErrorRed.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .clickable { showCancelWorkoutDialog = true }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.cancelWorkoutButton,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = KumaColors.ErrorRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Stack: Rest Timer Pill + Workout Quick Actions FloatingToolbar
        AnimatedVisibility(
            visible = !isKeyboardOpen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { if (it.height > 0) floatingBarHeightPx = it.height }
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            enter = slideInVertically { it / 2 } + fadeIn(tween(150)),
            exit = slideOutVertically { it / 2 } + fadeOut(tween(120))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val reducedMotion = LocalKumaReducedMotion.current
                AnimatedVisibility(
                    visible = timerState.isVisible,
                    enter = if (reducedMotion) {
                        fadeIn(tween(110))
                    } else {
                        fadeIn(tween(220, easing = KumaMotion.EaseOutQuint)) +
                            slideInVertically(tween(240, easing = KumaMotion.EaseOutQuint)) { it / 2 } +
                            expandVertically(tween(240, easing = KumaMotion.EaseOutQuint), expandFrom = Alignment.Bottom)
                    },
                    exit = if (reducedMotion) {
                        fadeOut(tween(80))
                    } else {
                        fadeOut(tween(170)) +
                            slideOutVertically(tween(200, easing = KumaMotion.EaseOutQuint)) { it / 2 } +
                            shrinkVertically(tween(200, easing = KumaMotion.EaseOutQuint), shrinkTowards = Alignment.Bottom)
                    }
                ) {
                    FloatingRestTimerCard(
                        timerState = timerState,
                        addStepSec = settings.logging.restTimerAddStepSec,
                        subtractStepSec = settings.logging.restTimerSubtractStepSec,
                        onAdd = { restTimer.addSeconds(settings.logging.restTimerAddStepSec) },
                        onMinus = { restTimer.addSeconds(-settings.logging.restTimerSubtractStepSec) },
                        onTogglePlayPause = {
                            if (timerState.isRunning) {
                                restTimer.pause()
                            } else {
                                restTimer.resume()
                            }
                        },
                        onCustomTimer = { customSec ->
                            restTimer.start(customSec, timerState.exerciseName)
                        },
                        onDismiss = {
                            restTimer.dismiss()
                        }
                    )
                }

                if (workout != null) {
                    val toolbarColors = LocalKumaColors.current

                    KumaFloatingToolbar(
                        containerColor = KumaColors.SurfaceDim,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LoggerToolbarPill(
                            icon = if (workout.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            label = formattedTimer,
                            contentDescription = if (workout.isPaused) s.resumeWorkoutButton else s.pauseWorkoutButton,
                            backgroundColor = if (workout.isPaused) toolbarColors.warningTint else KumaColors.SurfaceContainer,
                            contentColor = if (workout.isPaused) toolbarColors.warning else toolbarColors.accentText,
                            labelColor = if (workout.isPaused) toolbarColors.warning else toolbarColors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            onClick = {
                                if (workout.isPaused) workoutRepository.resumeWorkout()
                                else workoutRepository.pauseWorkout()
                            }
                        )

                        LoggerToolbarPill(
                            icon = Icons.Default.Add,
                            label = s.addExerciseButton,
                            contentDescription = s.addExerciseButton,
                            backgroundColor = KumaColors.SurfaceContainer,
                            contentColor = toolbarColors.textPrimary,
                            modifier = Modifier.weight(1f, fill = false),
                            onClick = onAddExerciseClick
                        )

                        LoggerToolbarPill(
                            icon = Icons.Default.Check,
                            label = s.finish,
                            contentDescription = s.finish,
                            backgroundColor = toolbarColors.accentFill,
                            contentColor = toolbarColors.onAccentFill,
                            fontWeight = FontWeight.ExtraBold,
                            onClick = { handleFinishClick() }
                        )
                    }
                }
            }
        }

        // T4: Wire confirmFinish setting to confirmation dialog
        if (showConfirmFinishDialog) {
            KumaAlertDialog(
                onDismissRequest = { showConfirmFinishDialog = false },
                originKey = "logger_finish_dialog",
                title = {
                    Text(
                        text = s.finishWorkoutModalTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KumaColors.TextWhite
                        )
                    )
                },
                text = {
                    Text(
                        text = s.finishWorkoutModalMessage,
                        style = MaterialTheme.typography.bodyMedium.copy(color = KumaColors.TextSecondary)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showConfirmFinishDialog = false
                            doFinishWorkout()
                        }
                    ) {
                        Text(
                            text = s.finish,
                            color = LocalKumaColors.current.accentText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showConfirmFinishDialog = false }) {
                        Text(
                            text = s.cancel,
                            color = KumaColors.TextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                containerColor = KumaColors.SurfaceContainerHigh
            )
        }

        if (showEmptyFinishDialog) {
            val noExercises = (workoutRepository.activeWorkout.value ?: workout)?.exercises.isNullOrEmpty()
            KumaAlertDialog(
                onDismissRequest = { showEmptyFinishDialog = false },
                originKey = "logger_finish_dialog",
                title = {
                    Text(
                        text = s.emptyWorkoutFinishDialogTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KumaColors.TextWhite
                        )
                    )
                },
                text = {
                    Text(
                        text = if (noExercises) s.emptyWorkoutNoExercisesMessage else s.emptyWorkoutNoCompletedSetsMessage,
                        style = MaterialTheme.typography.bodyMedium.copy(color = KumaColors.TextSecondary)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showEmptyFinishDialog = false
                            discardWorkoutSession()
                        }
                    ) {
                        Text(
                            text = s.discardWorkoutAction,
                            color = KumaColors.ErrorRed,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEmptyFinishDialog = false }) {
                        Text(
                            text = s.stayButton,
                            color = LocalKumaColors.current.accentText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                containerColor = KumaColors.SurfaceContainerHigh
            )
        }

        if (showLeaveLoggerDialog) {
            KumaAlertDialog(
                onDismissRequest = { showLeaveLoggerDialog = false },
                originKey = "logger_back_dialog",
                title = {
                    Text(
                        text = s.minimizeWorkoutModalTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KumaColors.TextWhite
                        )
                    )
                },
                text = {
                    Text(
                        text = s.minimizeWorkoutModalMessage,
                        style = MaterialTheme.typography.bodyMedium.copy(color = KumaColors.TextSecondary)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLeaveLoggerDialog = false
                            onNavigateBack()
                        }
                    ) {
                        Text(
                            text = s.minimizeButton,
                            color = LocalKumaColors.current.accentText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLeaveLoggerDialog = false }) {
                        Text(
                            text = s.stayButton,
                            color = KumaColors.TextMuted
                        )
                    }
                },
                containerColor = KumaColors.SurfaceContainerHigh
            )
        }

        if (showCancelWorkoutDialog) {
            KumaAlertDialog(
                onDismissRequest = { showCancelWorkoutDialog = false },
                title = {
                    Text(
                        text = s.cancelWorkoutDialogTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KumaColors.TextWhite
                        )
                    )
                },
                text = {
                    Text(
                        text = s.cancelWorkoutDialogMessage,
                        style = MaterialTheme.typography.bodyMedium.copy(color = KumaColors.TextSecondary)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showCancelWorkoutDialog = false
                            discardWorkoutSession()
                        }
                    ) {
                        Text(
                            text = s.discardWorkoutAction,
                            color = KumaColors.ErrorRed,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCancelWorkoutDialog = false }) {
                        Text(
                            text = s.cancel,
                            color = KumaColors.TextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                containerColor = KumaColors.SurfaceContainerHigh
            )
        }

        val smartGymTargetWe = smartGymTargetExerciseId?.let { targetId ->
            workout?.exercises?.find { it.id == targetId }
        }
        if (smartGymTargetWe != null && workout != null) {
            val activeQueue = workout.exercises.filterNot { it.isDeferred }
            val activeIdx = activeQueue.indexOfFirst { it.id == smartGymTargetWe.id }
            val nextActiveName = if (activeIdx >= 0 && activeIdx < activeQueue.lastIndex) {
                activeQueue[activeIdx + 1].exercise.name
            } else null

            SmartGymModeSheet(
                currentExercise = smartGymTargetWe.exercise,
                nextActiveExerciseName = nextActiveName,
                allExercises = repoExercises.ifEmpty { com.bearbones.kumalift.data.local.ExerciseDataset.allExercises },
                activeProfile = activeEquipmentProfile,
                initialStep = if (smartGymOpenAlternatives) SmartGymSheetStep.ALTERNATIVES else SmartGymSheetStep.ACTIONS,
                onDefer = {
                    workoutRepository.deferExerciseInActiveWorkout(smartGymTargetWe.id)
                },
                onSwapWithNext = {
                    workoutRepository.swapExerciseWithNextInActiveWorkout(smartGymTargetWe.id)
                },
                onSelectReplacement = { chosen, preferredImpl ->
                    workoutRepository.replaceExerciseForSession(
                        workoutExerciseId = smartGymTargetWe.id,
                        newExercise = chosen,
                        preferredImplementCount = preferredImpl
                    )
                },
                onDismiss = {
                    smartGymTargetExerciseId = null
                    smartGymOpenAlternatives = false
                }
            )
        }

        if (showProfilePickerDialog && settingsRepository != null) {
            GymProfilePickerDialog(
                profiles = settings.equipment.resolvedProfiles(),
                activeProfileId = activeEquipmentProfile.id,
                onSelectProfile = { profileId -> settingsRepository.selectEquipmentProfile(profileId) },
                onDismiss = { showProfilePickerDialog = false }
            )
        }

        KumaOriginOverlayHost(
            targetState = if (inspectedExercise != null) inspectedExerciseId else null,
            originKeyFor = { "logger_exercise_detail" }
        ) {
            val detailExercise = inspectedExercise ?: cachedInspectedExercise
            if (detailExercise != null) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = KumaColors.CanvasLowest
                ) {
                    ExerciseDetailScreen(
                        exercise = detailExercise,
                        settingsRepository = settingsRepository,
                        personalRecordRepository = personalRecordRepository,
                        workoutRepository = workoutRepository,
                        initialTab = ExerciseDetailTab.HOW_TO,
                        onNavigateBack = { inspectedExerciseId = null },
                        onSaveNote = if (exerciseRepository != null) {
                            { note -> exerciseRepository.updatePinnedNote(detailExercise.id, note) }
                        } else null
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseLoggingCard(
    workoutExercise: WorkoutExercise,
    settings: UserSettings,
    allExercises: List<Exercise> = com.bearbones.kumalift.data.local.ExerciseDataset.allExercises,
    exercisePrs: List<com.bearbones.kumalift.domain.model.PersonalRecord> = emptyList(),
    previousSessionSets: List<SetLog> = emptyList(),
    holdTimerState: com.bearbones.kumalift.core.timer.HoldCountdownState = com.bearbones.kumalift.core.timer.HoldCountdownState(),
    onToggleSet: (String) -> Unit,
    onUpdateSet: (String, Double, Int?) -> Unit,
    onUpdateSetImplementCount: (String, Int) -> Unit = { _, _ -> },
    onUpdateSetDuration: (String, Int) -> Unit = { _, _ -> },
    onUpdateSetType: (String, SetType) -> Unit,
    onUpdateSetRpe: (String, Double?) -> Unit,
    onUpdateSetPrevious: (String, Double?, Int?) -> Unit = { _, _, _ -> },
    onUpdateSetPreviousDuration: (String, Double?, Int?) -> Unit = { _, _, _ -> },
    onStartHoldCountdown: (String, Int) -> Unit = { _, _ -> },
    onPauseHoldCountdown: () -> Unit = {},
    onResumeHoldCountdown: () -> Unit = {},
    onFinishHoldEarly: () -> Unit = {},
    onCancelHoldCountdown: () -> Unit = {},
    onUpdateRestTimer: (Int) -> Unit = {},
    onUpdateAllSetsRestTimers: (Int, Map<String, Int?>) -> Unit = { _, _ -> },
    onUpdateSetRestTimer: (String, Int?) -> Unit = { _, _ -> },
    onAddSet: () -> Unit,
    onRemoveLastSet: () -> Unit = {},
    onRemoveExercise: () -> Unit = {},
    onUpdateNotes: (String) -> Unit = {},
    onAddWarmupSets: () -> Unit = {},
    onReplaceExercise: (Exercise) -> Unit = {},
    onApplyProgression: (Double, Int?) -> Unit = { _, _ -> },
    onToggleSuperset: () -> Unit = {},
    onViewExercise: () -> Unit = {},
    onOpenSmartGymMode: () -> Unit = {},
    onSelectEquipmentProfile: ((String) -> Unit)? = null,
    onUndoSessionReplacement: () -> Unit = {}
) {
    val exercise = workoutExercise.exercise
    val isTimed = exercise.isIsometricTimed()
    val s = LocalStrings.current
    val reducedMotion = LocalKumaReducedMotion.current
    var showPlateCalcModal by remember { mutableStateOf(false) }
    var showRestTimerModal by remember { mutableStateOf(false) }
    var showAlternativesModal by remember { mutableStateOf(false) }
    var showRemoveExerciseConfirm by remember { mutableStateOf(false) }
    var showRemoveLastSetConfirm by remember { mutableStateOf(false) }

    if (showRemoveExerciseConfirm) {
        KumaDeleteConfirmationDialog(
            title = s.removeExerciseConfirmTitle,
            message = s.removeExerciseConfirmMessage(exercise.name),
            confirmText = s.delete,
            cancelText = s.cancel,
            onConfirm = {
                showRemoveExerciseConfirm = false
                onRemoveExercise()
            },
            onDismiss = { showRemoveExerciseConfirm = false }
        )
    }

    if (showRemoveLastSetConfirm) {
        KumaDeleteConfirmationDialog(
            title = s.removeLastSetConfirmTitle,
            message = s.removeLastSetConfirmMessage,
            confirmText = s.delete,
            cancelText = s.cancel,
            onConfirm = {
                showRemoveLastSetConfirm = false
                onRemoveLastSet()
            },
            onDismiss = { showRemoveLastSetConfirm = false }
        )
    }

    if (showAlternativesModal) {
        SmartAlternativeDialog(
            currentExercise = exercise,
            allExercises = allExercises.ifEmpty { com.bearbones.kumalift.data.local.ExerciseDataset.allExercises },
            onSelectAlternative = { newEx ->
                onReplaceExercise(newEx)
                showAlternativesModal = false
            },
            onDismiss = { showAlternativesModal = false }
        )
    }

    if (showRestTimerModal) {
        ExerciseRestTimerDialog(
            exerciseName = workoutExercise.exercise.name,
            initialExerciseSeconds = workoutExercise.restTimerSeconds,
            sets = workoutExercise.sets.map {
                Triple(it.id, it.setNumber, if (isTimed) (it.durationSeconds ?: it.targetDurationSeconds ?: 45) else (it.reps ?: 0))
            },
            initialSetTimers = workoutExercise.sets.associate { it.id to (it.restTimerSeconds ?: workoutExercise.restTimerSeconds) },
            isTimedExercise = isTimed,
            onDismiss = { showRestTimerModal = false },
            onConfirm = { exerciseSec, perSetTimers ->
                onUpdateAllSetsRestTimers(exerciseSec, perSetTimers)
                showRestTimerModal = false
            }
        )
    }

    val currentTopWeight = workoutExercise.sets.firstOrNull { it.weightKg > 0.0 }?.weightKg
        ?: previousSessionSets.firstOrNull { it.weightKg > 0.0 }?.weightKg
        ?: if (isTimed || exercise.equipment == Equipment.BODYWEIGHT) 0.0 else 60.0

    val activeEquipProfile = remember(settings.equipment) { settings.equipment.effectiveActiveProfile() }
    val repDbSet = if (exercise.equipment == Equipment.DUMBBELL && activeEquipProfile.hasLoadableDumbbell) {
        workoutExercise.sets.firstOrNull { !it.isCompleted && it.weightKg > 0.0 }
            ?: workoutExercise.sets.firstOrNull { it.weightKg > 0.0 }
    } else null

    if (showPlateCalcModal) {
        val calcWeightKg = repDbSet?.weightKg ?: currentTopWeight
        val calcImplCount = if (exercise.allowsMultipleImplements) {
            repDbSet?.implementCount
                ?: workoutExercise.sets.firstOrNull { it.setType != SetType.WARMUP }?.implementCount
                ?: activeEquipProfile.maxImplementCountFor(exercise.equipment)
        } else 1
        PlateCalculatorDialog(
            initialWeightKg = calcWeightKg,
            unit = settings.units.weightUnit,
            language = settings.appearance.language,
            equipmentContext = exercise.equipment,
            initialImplementCount = calcImplCount,
            equipmentSettings = settings.equipment,
            onSelectProfile = onSelectEquipmentProfile,
            onDismiss = { showPlateCalcModal = false },
            onConfirm = { calculatedWeight ->
                val targetSet = repDbSet ?: workoutExercise.sets.firstOrNull { it.setType != SetType.WARMUP }
                if (targetSet != null) {
                    onUpdateSet(targetSet.id, calculatedWeight, targetSet.reps)
                }
                showPlateCalcModal = false
            }
        )
    }

    val setsToAnalyze = if (previousSessionSets.isNotEmpty()) previousSessionSets else workoutExercise.sets

    val progressionAdvice = remember(
        exercise.id,
        exercise.loggingType,
        exercise.movementType,
        setsToAnalyze,
        currentTopWeight,
        settings.profile.goal,
        settings.profile.experienceLevel,
        settings.calculations.oneRepMaxFormula,
        settings.calculations.maxRepsForEstimate,
        settings.units.weightUnit
    ) {
        com.bearbones.kumalift.domain.model.ProgressionAdvisor.advise(
            exercise = exercise,
            previousSets = setsToAnalyze,
            currentWeightKg = currentTopWeight,
            trainingGoal = settings.profile.goal ?: com.bearbones.kumalift.domain.model.TrainingGoal.GENERAL,
            oneRmFormula = settings.calculations.oneRepMaxFormula,
            maxRepsForEstimate = settings.calculations.maxRepsForEstimate,
            weightUnit = settings.units.weightUnit,
            experienceLevel = settings.profile.experienceLevel ?: com.bearbones.kumalift.domain.model.ExperienceLevel.INTERMEDIATE
        )
    }

    KumaCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = KumaColors.SurfaceContainerLow,
        cornerRadius = 18.dp
    ) {
        Column(modifier = Modifier.padding(KumaTheme.metrics.cardPadding)) {
            // Superset Group Header (if part of superset)
            if (workoutExercise.supersetGroupId != null) {
                Row(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(LocalKumaColors.current.supersetBadgeTint)
                        .border(1.dp, LocalKumaColors.current.supersetBadge, PillShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(LocalKumaColors.current.supersetBadge)
                    )
                    Text(
                        text = s.supersetBadge(workoutExercise.supersetGroupId ?: ""),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = LocalKumaColors.current.supersetBadge,
                            letterSpacing = 0.5.sp
                        )
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Exercise Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KumaBadge(text = "${exercise.localizedEquipmentDetail(s)} · ${exercise.localizedMuscleSubtitle(s)}")
                        val prBadgeLabel = remember(exercise, exercisePrs, settings.units.weightUnit, settings.appearance.language, s) {
                            val timedPr = exercisePrs
                                .filter { it.isTimedPr || com.bearbones.kumalift.domain.model.PersonalRecord.isTimedPrTier(it.prTier) }
                                .maxByOrNull { it.durationSeconds ?: 0 }
                            val weightedPr = exercisePrs
                                .filter { !it.isTimedPr && !com.bearbones.kumalift.domain.model.PersonalRecord.isTimedPrTier(it.prTier) && it.weightKg > 0.0 }
                                .maxByOrNull { it.weightKg }
                            val bwRepsPr = exercisePrs
                                .filter { !it.isTimedPr && !com.bearbones.kumalift.domain.model.PersonalRecord.isTimedPrTier(it.prTier) && it.weightKg <= 0.0 && it.reps > 0 }
                                .maxByOrNull { it.reps }
                            when {
                                timedPr != null && (timedPr.durationSeconds ?: 0) > 0 -> {
                                    val durText = formatHoldDurationCompact(timedPr.durationSeconds ?: 0)
                                    val wSuffix = timedPr.weightKg.takeIf { it > 0.0 }?.let { wKg ->
                                        " @ ${UnitConverters.formatWeight(wKg, settings.units.weightUnit, settings.appearance.language)}"
                                    }.orEmpty()
                                    "${s.prBadge}: $durText$wSuffix"
                                }
                                weightedPr != null -> {
                                    val implTag = if (exercise.allowsMultipleImplements) {
                                        " (${s.implementCountChip(weightedPr.implementCount, exercise.equipment == Equipment.KETTLEBELL)})"
                                    } else ""
                                    "${s.prBadge}: ${UnitConverters.formatWeight(weightedPr.weightKg, settings.units.weightUnit, settings.appearance.language)}$implTag"
                                }
                                bwRepsPr != null -> "${s.prBadge}: ${bwRepsPr.reps} ${s.repsAbbrev}"
                                exercise.currentPrWeightKg != null && exercise.currentPrWeightKg > 0.0 -> {
                                    "${s.prBadge}: ${UnitConverters.formatWeight(exercise.currentPrWeightKg, settings.units.weightUnit, settings.appearance.language)}"
                                }
                                exercise.currentPrWeightKg == 0.0 && (exercise.currentPrReps ?: 0) > 0 -> {
                                    "${s.prBadge}: ${exercise.currentPrReps} ${s.repsAbbrev}"
                                }
                                else -> null
                            }
                        }
                        if (prBadgeLabel != null) {
                            KumaBadge(text = prBadgeLabel, isPr = true)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .kumaOriginSource(
                                originKey = "logger_exercise_detail",
                                cornerRadius = 8.dp,
                                tintColor = KumaColors.CanvasLowest
                            )
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onViewExercise)
                            .padding(vertical = 2.dp)
                    )
                    val derivedTotalCaption = if (exercise.allowsMultipleImplements) {
                        val repSet = workoutExercise.sets.lastOrNull { it.implementCount > 1 && it.weightKg > 0.0 }
                        repSet?.let {
                            formatDerivedTotalLoadCaption(
                                equipment = exercise.equipment,
                                perImplementWeightKg = it.weightKg,
                                implementCount = it.implementCount,
                                weightUnit = settings.units.weightUnit,
                                language = settings.appearance.language,
                                strings = s
                            )
                        }
                    } else null
                    if (derivedTotalCaption != null) {
                        KumaFitText(
                            text = derivedTotalCaption,
                            maxLines = 1,
                            minFontSize = 9.5.sp,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = LocalKumaColors.current.textSecondary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    if (repDbSet != null && settings.logging.plateCalculatorEnabled) {
                        val dispUnit = settings.units.weightUnit
                        val isLbUnit = dispUnit == WeightUnit.LB
                        val uLabel = if (isLbUnit) s.unitLb else s.unitKg
                        val handleW = activeEquipProfile.handleWeight(dispUnit)
                        val targetDisp = UnitConverters.toDisplayWeight(repDbSet.weightKg, dispUnit)
                        val dbSol = PlateCalculator.calculateWithInventory(
                            targetWeight = targetDisp,
                            barWeight = handleW,
                            plateInventory = activeEquipProfile.platesForEquipment(dispUnit, isDumbbell = true),
                            setsOfHandles = repDbSet.implementCount.coerceIn(1, 2)
                        )
                        val recipeText = if (dbSol.platesPerSide.isEmpty()) {
                            s.bareHandleShort
                        } else {
                            dbSol.platesPerSide.joinToString(" + ") {
                                "${it.countPerSide}×${NumberFormatUtils.formatDecimal(it.weightKg, settings.appearance.language, 3, trimTrailingZeros = true)}"
                            } + s.perSideSuffix
                        }
                        val handleText = "${NumberFormatUtils.formatDecimal(handleW, settings.appearance.language, 3, trimTrailingZeros = true)} $uLabel"
                        val captionText = if (dbSol.isExactMatch) {
                            "${s.loadableDbRecipeCaption(handleText, recipeText)} ›"
                        } else {
                            val totalText = "${NumberFormatUtils.formatDecimal(dbSol.totalCalculatedWeightKg, settings.appearance.language, 3, trimTrailingZeros = true)} $uLabel"
                            val suffix = if (dbSol.isCappedByStock) {
                                s.maxAchievableLabel(totalText)
                            } else {
                                s.nearestLoadableLabel(totalText)
                            }
                            "${s.loadableDbRecipeCaption(handleText, recipeText)} · $suffix ›"
                        }
                        Text(
                            text = captionText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (dbSol.isExactMatch) LocalKumaColors.current.accentText else LocalKumaColors.current.warning,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showPlateCalcModal = true }
                                .padding(vertical = 2.dp)
                        )
                    }
                }

                ExerciseOptionsMenuButton(
                    isSupersetGrouped = workoutExercise.supersetGroupId != null,
                    showPlateCalculator = settings.logging.plateCalculatorEnabled,
                    onAddWarmupSets = onAddWarmupSets,
                    onReplaceExercise = { showAlternativesModal = true },
                    onOpenPlateCalculator = { if (settings.logging.plateCalculatorEnabled) showPlateCalcModal = true },
                    onOpenCustomRestTimer = { showRestTimerModal = true },
                    onToggleSuperset = onToggleSuperset,
                    onRemoveExercise = { showRemoveExerciseConfirm = true }
                )
            }

            val replacedFrom = workoutExercise.replacedFromExercise
            if (replacedFrom != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.replacingExerciseLabel(replacedFrom.name),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = LocalKumaColors.current.textSecondary
                        ),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(PillShape)
                            .clickable(role = Role.Button, onClick = onUndoSessionReplacement)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = s.restoreOriginalAction,
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = LocalKumaColors.current.accentText
                            )
                        )
                    }
                }
            }

            // Utility row below title: uniform/custom rest info on left, Smart Gym Mode pill on right
            val cardColors = LocalKumaColors.current
            val allSetsCompleted = workoutExercise.sets.isNotEmpty() && workoutExercise.sets.all { it.isCompleted }
            val defaultExerciseRestSec = workoutExercise.restTimerSeconds.takeIf { it > 0 }
                ?: if (settings.logging.restTimerSeparateByType) {
                    if (exercise.movementType == MovementType.COMPOUND) settings.logging.restTimerCompoundSec
                    else settings.logging.restTimerIsolationSec
                } else {
                    settings.logging.restTimerDefaultSec
                }.coerceAtLeast(1)
            val setRestSeconds = workoutExercise.sets.map {
                it.restTimerSeconds?.takeIf { sec -> sec > 0 } ?: defaultExerciseRestSec
            }
            val uniformRestSec = if (setRestSeconds.isEmpty()) {
                defaultExerciseRestSec
            } else {
                setRestSeconds.distinct().singleOrNull()
            }
            val restLabel = s.routineRestBadgeLabel(uniformRestSec)

            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .padding(end = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = restLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = cardColors.textSecondary,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                if (!allSetsCompleted) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(PillShape)
                            .background(cardColors.surfaceVariant)
                            .border(1.dp, cardColors.border, PillShape)
                            .clickable(role = Role.Button, onClick = onOpenSmartGymMode)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Group,
                            contentDescription = null,
                            tint = cardColors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = s.equipmentBusyAction,
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                color = cardColors.textSecondary
                            )
                        )
                    }
                }
            }

            // Progression Overload Advisor Banner
            when (progressionAdvice) {
                is com.bearbones.kumalift.domain.model.ProgressionAdvice.IncreaseWeight -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LocalKumaColors.current.recoveryFresh.copy(alpha = 0.12f))
                            .border(1.dp, LocalKumaColors.current.recoveryFresh.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = s.progressionReady,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LocalKumaColors.current.recoveryFresh
                                )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            val isIndonesian = settings.appearance.language == AppLanguage.ID || s.minAbbrev == "mnt"
                            val detailsText = if (isIndonesian) progressionAdvice.detailsId else progressionAdvice.details
                            val weightUnit = settings.units.weightUnit
                            val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
                            val deltaStr = NumberFormatUtils.formatDecimal(
                                UnitConverters.toDisplayWeight(progressionAdvice.deltaKg, weightUnit),
                                settings.appearance.language,
                                1,
                                trimTrailingZeros = true
                            )
                            val e1RmText = progressionAdvice.projectedE1RmKg?.let { e1rmKg ->
                                val e1RmStr = NumberFormatUtils.formatDecimal(
                                    UnitConverters.toDisplayWeight(e1rmKg, weightUnit),
                                    settings.appearance.language,
                                    1,
                                    trimTrailingZeros = true
                                )
                                " • ${s.estimatedOneRmLabel}: $e1RmStr $unitLabel"
                            } ?: ""
                            Text(
                                text = "+$deltaStr $unitLabel ($detailsText)$e1RmText",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = LocalKumaColors.current.textSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .clip(PillShape)
                                .background(LocalKumaColors.current.recoveryFresh)
                                .clickable { onApplyProgression(progressionAdvice.suggestedWeightKg, progressionAdvice.targetReps) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = s.applyProgressionAction,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = LocalKumaColors.current.onRecoveryFresh
                                )
                            )
                        }
                    }
                }
                is com.bearbones.kumalift.domain.model.ProgressionAdvice.IncreaseReps -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LocalKumaColors.current.accentFill.copy(alpha = 0.12f))
                            .border(1.dp, LocalKumaColors.current.accentFill.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = s.progressionRepTarget,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LocalKumaColors.current.accentText
                                )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            val isIndonesian = settings.appearance.language == AppLanguage.ID || s.minAbbrev == "mnt"
                            val detailsText = if (isIndonesian) progressionAdvice.detailsId else progressionAdvice.details
                            Text(
                                text = detailsText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = LocalKumaColors.current.textSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .clip(PillShape)
                                .background(LocalKumaColors.current.accentFill)
                                .clickable { onApplyProgression(progressionAdvice.suggestedWeightKg, progressionAdvice.targetReps) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = s.applyRepTargetAction,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = LocalKumaColors.current.onAccentFill
                                )
                            )
                        }
                    }
                }
                is com.bearbones.kumalift.domain.model.ProgressionAdvice.Deload -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LocalKumaColors.current.recoveryTired.copy(alpha = 0.12f))
                            .border(1.dp, LocalKumaColors.current.recoveryTired.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = s.progressionDeload,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LocalKumaColors.current.recoveryTired
                                )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            val isIndonesian = settings.appearance.language == AppLanguage.ID || s.minAbbrev == "mnt"
                            val detailsText = if (isIndonesian) progressionAdvice.detailsId else progressionAdvice.details
                            Text(
                                text = detailsText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = LocalKumaColors.current.textSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .clip(PillShape)
                                .background(LocalKumaColors.current.recoveryTired)
                                .clickable { onApplyProgression(progressionAdvice.suggestedWeightKg, progressionAdvice.targetReps) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = s.applyProgressionAction,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = LocalKumaColors.current.onRecoveryTired
                                )
                            )
                        }
                    }
                }
                else -> {
                    // MaintainOrConsolidate or Baseline
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Set Matrix Header with adaptive widths & typography
            val matrixMetrics = KumaTheme.metrics
            val rowPadH = if (matrixMetrics.isUltraCompact) 4.dp else 10.dp
            val setColWidth = if (matrixMetrics.isUltraCompact) 28.dp else 36.dp
            val checkColWidth = if (matrixMetrics.isUltraCompact) 42.dp else 48.dp
            val colPadH = if (matrixMetrics.isUltraCompact) 2.dp else 4.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = rowPadH, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KumaFitText(
                    text = s.setColumnHeader,
                    maxLines = 1,
                    minFontSize = 6.5.sp,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                    color = KumaColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(setColWidth)
                )
                if (settings.logging.showPreviousColumn) {
                    KumaFitText(
                        text = s.prevColumnHeader,
                        maxLines = 1,
                        minFontSize = 6.5.sp,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                        color = KumaColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(if (matrixMetrics.isUltraCompact) 0.95f else 1.1f).padding(horizontal = 1.dp)
                    )
                }
                KumaFitText(
                    text = if (settings.units.weightUnit == WeightUnit.LB) s.unitLb.uppercase() else s.unitKg.uppercase(),
                    maxLines = 1,
                    minFontSize = 6.5.sp,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                    color = KumaColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(if (matrixMetrics.isUltraCompact) 1.4f else 1.25f).padding(horizontal = colPadH)
                )
                KumaFitText(
                    text = if (isTimed) s.timeColumnHeader else s.repsColumnHeader,
                    maxLines = 1,
                    minFontSize = 6.5.sp,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                    color = KumaColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(if (isTimed) 1.6f else 1.0f).padding(horizontal = colPadH)
                )
                if (settings.logging.trackIntensity) {
                    KumaFitText(
                        text = if (settings.logging.intensityScale == IntensityScale.RIR) s.rirColumnHeader else s.rpeColumnHeader,
                        maxLines = 1,
                        minFontSize = 6.5.sp,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                        color = KumaColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(if (matrixMetrics.isUltraCompact) 0.85f else 0.9f).padding(horizontal = colPadH)
                    )
                }
                KumaFitText(
                    text = s.checkColumnHeader,
                    maxLines = 1,
                    minFontSize = 5.sp,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                    color = KumaColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(checkColWidth)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Set Rows with comfortable touch targets
            workoutExercise.sets.forEach { set ->
                val isHoldingThisSet = isTimed && holdTimerState.isActive && holdTimerState.setId == set.id
                SetRowItem(
                    set = set,
                    exercise = exercise,
                    settings = settings,
                    defaultRestSeconds = defaultExerciseRestSec,
                    isTimed = isTimed,
                    isHoldingThisSet = isHoldingThisSet,
                    holdElapsedSec = if (isHoldingThisSet) holdTimerState.elapsedSeconds else null,
                    holdTargetSec = if (isHoldingThisSet) holdTimerState.targetSeconds else null,
                    onToggle = {
                        if (isHoldingThisSet) onFinishHoldEarly() else onToggleSet(set.id)
                    },
                    onWeightChange = { newWeight -> onUpdateSet(set.id, newWeight, set.reps) },
                    onImplementCountChange = { newCount -> onUpdateSetImplementCount(set.id, newCount) },
                    onRepsChange = { newReps -> onUpdateSet(set.id, set.weightKg, newReps) },
                    onDurationChange = { newSec -> onUpdateSetDuration(set.id, newSec) },
                    onStartHoldCountdown = { sec -> onStartHoldCountdown(set.id, sec) },
                    onFinishActiveHold = onFinishHoldEarly,
                    onSetTypeChange = { newType -> onUpdateSetType(set.id, newType) },
                    onRpeChange = { newRpe -> onUpdateSetRpe(set.id, newRpe) },
                    onPreviousChange = { prevW, prevVal ->
                        if (isTimed) onUpdateSetPreviousDuration(set.id, prevW, prevVal)
                        else onUpdateSetPrevious(set.id, prevW, prevVal)
                    },
                    onRestTimerChange = { newRest -> onUpdateSetRestTimer(set.id, newRest) },
                    onSelectEquipmentProfile = onSelectEquipmentProfile
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (isTimed) {
                val cardColors = LocalKumaColors.current
                val isHoldActiveHere = holdTimerState.isActive && holdTimerState.workoutExerciseId == workoutExercise.id
                val nextUncompleted = workoutExercise.sets.firstOrNull { !it.isCompleted }
                if (isHoldActiveHere) {
                    val targetCompact = formatHoldDurationCompact(holdTimerState.targetSeconds)
                    val elapsedClock = com.bearbones.kumalift.features.timer.formatFloatingTimerClock(holdTimerState.elapsedSeconds)
                    val reachedTarget = holdTimerState.hasReachedTarget
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardColors.accentFill.copy(alpha = 0.12f))
                            .border(
                                width = 1.dp,
                                color = if (reachedTarget) KumaColors.RecoveryFresh else cardColors.accentFill.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = if (reachedTarget) KumaColors.RecoveryFresh else cardColors.accentText,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.holdTimerSetLabel(holdTimerState.setNumber),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = cardColors.accentText
                                    ),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (reachedTarget) s.holdTargetReachedBadge else s.targetHoldLabel(targetCompact),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (reachedTarget) FontWeight.Bold else FontWeight.Medium,
                                        color = if (reachedTarget) KumaColors.RecoveryFresh else cardColors.textSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = elapsedClock,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (reachedTarget) KumaColors.RecoveryFresh else cardColors.textPrimary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (holdTimerState.isRunning) onPauseHoldCountdown() else onResumeHoldCountdown()
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(KumaColors.SurfaceContainerHigh)
                            ) {
                                Icon(
                                    imageVector = if (holdTimerState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (holdTimerState.isRunning) s.pause else s.play,
                                    tint = cardColors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(PillShape)
                                    .background(cardColors.accentFill)
                                    .clickable(onClick = onFinishHoldEarly)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                KumaFitText(
                                    text = s.holdStopDoneAction(elapsedClock),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    minFontSize = 10.sp,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cardColors.onAccentFill,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                            IconButton(
                                onClick = onCancelHoldCountdown,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = s.cancel,
                                    tint = cardColors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                } else if (nextUncompleted != null) {
                    val targetSec = (nextUncompleted.targetDurationSeconds ?: nextUncompleted.previousDurationSeconds ?: nextUncompleted.durationSeconds ?: 45).coerceIn(1, 3600)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(cardColors.accentFill.copy(alpha = 0.10f))
                            .border(1.dp, cardColors.accentFill.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                            .clickable { onStartHoldCountdown(nextUncompleted.id, targetSec) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = cardColors.accentText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${s.holdStartAction} · #${nextUncompleted.setNumber} (${s.targetHoldLabel(formatHoldDurationCompact(targetSec))})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = cardColors.accentText
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Add / Remove Set Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KumaColors.SurfaceContainer)
                        .clickable(onClick = onAddSet),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = s.addSetButton,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = KumaColors.OnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
                if (workoutExercise.sets.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KumaColors.SurfaceContainer)
                            .clickable { showRemoveLastSetConfirm = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = s.removeLastSetAction,
                            tint = KumaColors.TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            var isEditingNotes by remember { mutableStateOf(workoutExercise.notes.isNotBlank()) }
            var notesText by remember(workoutExercise.notes) { mutableStateOf(workoutExercise.notes) }
            val focusManager = LocalFocusManager.current

            AnimatedContent(
                targetState = isEditingNotes,
                transitionSpec = {
                    KumaMotion.expandFadeEnter(reducedMotion) togetherWith
                        KumaMotion.shrinkFadeExit(reducedMotion)
                }
            ) { editing ->
                if (editing) {
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = {
                            notesText = it
                            onUpdateNotes(it)
                        },
                        placeholder = {
                            Text(
                                text = s.exerciseNotesPlaceholder,
                                style = MaterialTheme.typography.bodySmall,
                                color = KumaColors.TextMuted
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = LocalKumaColors.current.textPrimary
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LocalKumaColors.current.accentText,
                            unfocusedBorderColor = KumaColors.BorderDefault,
                            cursorColor = LocalKumaColors.current.accentText,
                            focusedContainerColor = KumaColors.SurfaceContainer,
                            unfocusedContainerColor = KumaColors.SurfaceContainer
                        ),
                        maxLines = 3
                    )
                } else {
                    Text(
                        text = "+ ${s.exerciseNotesLabel}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = LocalKumaColors.current.accentText,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier
                            .clickable { isEditingNotes = true }
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SetRowItem(
    set: SetLog,
    exercise: Exercise,
    settings: UserSettings,
    defaultRestSeconds: Int = 90,
    isTimed: Boolean = exercise.isIsometricTimed(),
    isHoldingThisSet: Boolean = false,
    holdElapsedSec: Int? = null,
    holdTargetSec: Int? = null,
    onToggle: () -> Unit,
    onWeightChange: (Double) -> Unit,
    onImplementCountChange: (Int) -> Unit = {},
    onRepsChange: (Int) -> Unit,
    onDurationChange: (Int) -> Unit = {},
    onStartHoldCountdown: (Int) -> Unit = {},
    onFinishActiveHold: () -> Unit = {},
    onSetTypeChange: (SetType) -> Unit,
    onRpeChange: (Double?) -> Unit,
    onPreviousChange: (Double?, Int?) -> Unit = { _, _ -> },
    onRestTimerChange: (Int?) -> Unit = {},
    onSelectEquipmentProfile: ((String) -> Unit)? = null
) {
    val s = LocalStrings.current
    val bg = if (set.isCompleted) KumaColors.SurfaceContainer.copy(alpha = 0.5f) else KumaColors.SurfaceContainer
    val unit = settings.units.weightUnit
    val displayWeight = UnitConverters.toDisplayWeight(set.weightKg, unit)
    val plannedTargetSec = (set.targetDurationSeconds ?: set.previousDurationSeconds ?: set.durationSeconds ?: 45).coerceIn(1, 3600)
    val effectiveDurationSec = (set.durationSeconds ?: plannedTargetSec).coerceIn(1, 3600)

    var showWeightDialog by remember { mutableStateOf(false) }
    var showRepsDialog by remember { mutableStateOf(false) }
    var showDurationDialog by remember { mutableStateOf(false) }
    var showPrevDialog by remember { mutableStateOf(false) }
    var showRpeDialog by remember { mutableStateOf(false) }
    var showRestTimerDialog by remember { mutableStateOf(false) }

    if (showRestTimerDialog) {
        CustomRestTimerDialog(
            initialSeconds = set.restTimerSeconds ?: defaultRestSeconds,
            title = s.setRestTimerTitleWithNumber(set.setNumber),
            onDismiss = { showRestTimerDialog = false },
            onConfirm = { newSec ->
                onRestTimerChange(newSec)
                showRestTimerDialog = false
            }
        )
    }

    if (showPrevDialog) {
        PrevInputDialog(
            initialWeightKg = set.previousWeightKg,
            initialReps = if (isTimed) set.previousDurationSeconds else set.previousReps,
            unit = unit,
            isTimedExercise = isTimed,
            onDismiss = { showPrevDialog = false },
            onConfirm = { prevWeight, prevReps ->
                onPreviousChange(prevWeight, prevReps)
                showPrevDialog = false
            }
        )
    }

    if (showRpeDialog) {
        RpePickerDialog(
            initialRpe = set.rpe,
            intensityScale = settings.logging.intensityScale,
            onDismiss = { showRpeDialog = false },
            onConfirm = { newRpe ->
                onRpeChange(newRpe)
                showRpeDialog = false
            }
        )
    }

    if (showWeightDialog) {
        WeightInputDialog(
            initialWeight = displayWeight,
            unit = unit,
            showPlateCalculatorButton = settings.logging.plateCalculatorEnabled,
            equipment = exercise.equipment,
            implementCount = set.implementCount,
            language = settings.appearance.language,
            equipmentSettings = settings.equipment,
            onSelectEquipmentProfile = onSelectEquipmentProfile,
            onDismiss = { showWeightDialog = false },
            onConfirm = { newWeight ->
                val newStorageKg = UnitConverters.toStorageWeightKg(newWeight, unit)
                onWeightChange(newStorageKg)
                showWeightDialog = false
            }
        )
    }

    if (showRepsDialog) {
        RepsInputDialog(
            initialReps = set.reps ?: 8,
            onDismiss = { showRepsDialog = false },
            onConfirm = { newReps ->
                onRepsChange(newReps)
                showRepsDialog = false
            }
        )
    }

    if (showDurationDialog) {
        DurationInputDialog(
            initialSeconds = effectiveDurationSec,
            showStartCountdownButton = !set.isCompleted,
            onDismiss = { showDurationDialog = false },
            onConfirm = { newSec ->
                onDurationChange(newSec)
                showDurationDialog = false
            },
            onStartCountdown = { sec ->
                onDurationChange(sec)
                onStartHoldCountdown(sec)
                showDurationDialog = false
            }
        )
    }

    val rowMetrics = KumaTheme.metrics
    val rowPadH = if (rowMetrics.isUltraCompact) 4.dp else 10.dp
    val setColWidth = if (rowMetrics.isUltraCompact) 28.dp else 36.dp
    val checkColWidth = if (rowMetrics.isUltraCompact) 42.dp else 48.dp
    val colPadH = if (rowMetrics.isUltraCompact) 2.dp else 4.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = rowPadH, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SetTypeBadgeSelector(
            setNumber = set.setNumber,
            setType = set.setType,
            restTimerSeconds = set.restTimerSeconds,
            isCompleted = set.isCompleted,
            onSetTypeChange = onSetTypeChange,
            onOpenRestTimer = { showRestTimerDialog = true },
            modifier = Modifier.width(setColWidth)
        )

        // Previous & Set Heart Rate (respects showPreviousColumn)
        if (settings.logging.showPreviousColumn) {
            Box(
                modifier = Modifier
                    .weight(if (rowMetrics.isUltraCompact) 0.95f else 1.1f)
                    .padding(horizontal = 2.dp)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(KumaColors.SurfaceContainerHigh)
                    .clickable { showPrevDialog = true }
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val prevText = formatPreviousSetDisplay(
                    previousWeightKg = set.previousWeightKg,
                    previousReps = set.previousReps,
                    previousDurationSeconds = set.previousDurationSeconds,
                    previousImplementCount = set.previousImplementCount,
                    currentImplementCount = set.implementCount,
                    exercise = exercise,
                    weightUnit = settings.units.weightUnit,
                    language = settings.appearance.language,
                    strings = s,
                    emptyFallback = "-"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    KumaFitText(
                        text = prevText,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                        minFontSize = 7.5.sp,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (prevText == "-") KumaColors.TextMuted else KumaColors.TextWhite,
                            fontSize = 11.5.sp,
                            fontWeight = if (prevText == "-") FontWeight.Normal else FontWeight.SemiBold
                        ),
                        textAlign = TextAlign.Center
                    )
                    if (set.heartRateBpm != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = KumaColors.ErrorRed,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${set.heartRateBpm}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LocalKumaColors.current.accentText
                                )
                            )
                        }
                    }
                }
            }
        }

        // Weight input box + optional 1 DB / 2 DB selector
        Column(
            modifier = Modifier
                .weight(if (rowMetrics.isUltraCompact) 1.4f else 1.2f)
                .padding(horizontal = colPadH),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (exercise.allowsMultipleImplements) 38.dp else 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(KumaColors.SurfaceContainerHigh)
                    .clickable { showWeightDialog = true }
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                KumaFitText(
                    text = NumberFormatUtils.formatDecimal(
                        displayWeight,
                        settings.appearance.language,
                        decimals = 2,
                        trimTrailingZeros = true
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    minFontSize = 9.5.sp,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = KumaColors.TextWhite
                    )
                )
            }
            if (exercise.allowsMultipleImplements) {
                ImplementCountToggle(
                    equipment = exercise.equipment,
                    selectedCount = set.implementCount,
                    onSelectCount = onImplementCountChange
                )
            }
        }

        // Reps or TIME (Hold Target + Stopwatch / Manual Fallback) input box
        val activeColors = LocalKumaColors.current
        if (isTimed) {
            val activeElapsed = holdElapsedSec
            val activeTarget = holdTargetSec ?: plannedTargetSec
            val reachedTarget = activeElapsed != null && activeTarget > 0 && activeElapsed >= activeTarget
            Row(
                modifier = Modifier
                    .weight(1.6f)
                    .padding(horizontal = colPadH),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                isHoldingThisSet && reachedTarget -> KumaColors.RecoveryFresh.copy(alpha = 0.20f)
                                isHoldingThisSet -> activeColors.accentFill.copy(alpha = 0.22f)
                                else -> KumaColors.SurfaceContainerHigh
                            }
                        )
                        .then(
                            when {
                                isHoldingThisSet && reachedTarget -> Modifier.border(1.dp, KumaColors.RecoveryFresh, RoundedCornerShape(8.dp))
                                isHoldingThisSet -> Modifier.border(1.dp, activeColors.accentFill, RoundedCornerShape(8.dp))
                                else -> Modifier
                            }
                        )
                        .clickable {
                            if (isHoldingThisSet) onFinishActiveHold() else showDurationDialog = true
                        }
                        .padding(horizontal = 3.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isHoldingThisSet && activeElapsed != null -> {
                            KumaFitText(
                                text = com.bearbones.kumalift.features.timer.formatFloatingTimerClock(activeElapsed),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                minFontSize = 9.5.sp,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (reachedTarget) KumaColors.RecoveryFresh else activeColors.accentText,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        set.isCompleted -> {
                            KumaFitText(
                                text = formatHoldDurationCompact(effectiveDurationSec),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                minFontSize = 9.5.sp,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = KumaColors.TextWhite,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        else -> {
                            val hasCustomManualValue = set.durationSeconds != null && set.durationSeconds != plannedTargetSec
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                KumaFitText(
                                    text = if (hasCustomManualValue) {
                                        formatHoldDurationCompact(effectiveDurationSec)
                                    } else {
                                        s.targetLabel
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    minFontSize = 6.5.sp,
                                    style = if (hasCustomManualValue) {
                                        MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = KumaColors.TextWhite,
                                            fontSize = 13.sp,
                                            fontFeatureSettings = "tnum"
                                        )
                                    } else {
                                        MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            color = KumaColors.TextMuted,
                                            fontSize = 8.5.sp,
                                            lineHeight = 9.sp
                                        )
                                    }
                                )
                                KumaFitText(
                                    text = formatHoldDurationCompact(plannedTargetSec),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    minFontSize = 7.5.sp,
                                    style = if (hasCustomManualValue) {
                                        MaterialTheme.typography.labelSmall.copy(
                                            color = KumaColors.TextMuted,
                                            fontSize = 8.5.sp,
                                            fontFeatureSettings = "tnum"
                                        )
                                    } else {
                                        MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = KumaColors.TextSecondary,
                                            fontSize = 13.sp,
                                            fontFeatureSettings = "tnum"
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                if (!set.isCompleted && !isHoldingThisSet) {
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(activeColors.accentFill.copy(alpha = 0.18f))
                            .border(1.dp, activeColors.accentFill.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .clickable { onStartHoldCountdown(plannedTargetSec) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = s.holdStartAction,
                            tint = activeColors.accentText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1.0f)
                    .padding(horizontal = colPadH)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(KumaColors.SurfaceContainerHigh)
                    .clickable { showRepsDialog = true }
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                KumaFitText(
                    text = "${set.reps ?: 0}",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    minFontSize = 9.5.sp,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = KumaColors.TextWhite,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }

        // Intensity column (RPE or RIR if trackIntensity is enabled)
        if (settings.logging.trackIntensity) {
            val isRir = settings.logging.intensityScale == IntensityScale.RIR
            val intensityText = if (isRir) {
                set.rpe?.let {
                    val rir = (10.0 - it).coerceAtLeast(0.0)
                    NumberFormatUtils.formatDecimal(rir, settings.appearance.language, decimals = 1, trimTrailingZeros = true)
                } ?: "—"
            } else {
                set.rpe?.let {
                    NumberFormatUtils.formatDecimal(it, settings.appearance.language, decimals = 1, trimTrailingZeros = true)
                } ?: "—"
            }

            Box(
                modifier = Modifier
                    .weight(if (rowMetrics.isUltraCompact) 0.85f else 0.9f)
                    .padding(horizontal = colPadH)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(KumaColors.SurfaceContainerHigh)
                    .clickable { showRpeDialog = true }
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                KumaFitText(
                    text = intensityText,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    minFontSize = 9.5.sp,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (intensityText == "—") KumaColors.TextMuted else LocalKumaColors.current.accentText
                    )
                )
            }
        }

        // Complete Checkbox
        Box(
            modifier = Modifier.width(checkColWidth),
            contentAlignment = Alignment.Center
        ) {
            KumaSetCheckbox(
                isCompleted = set.isCompleted,
                onToggle = onToggle
            )
        }
    }
}

@Composable
private fun LoggerToolbarPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelColor: Color = contentColor,
    fontWeight: FontWeight = FontWeight.SemiBold
) {
    val haptic = LocalHapticFeedback.current
    val metrics = KumaTheme.metrics
    val (interactionSource, pressScale) = rememberKumaPressScale(targetScale = 0.93f)
    Row(
        modifier = modifier
            .kumaScale(pressScale)
            .clip(PillShape)
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = if (metrics.isUltraCompact) 8.dp else 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        KumaAnimatedIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(17.dp)
        )
        KumaFitText(
            text = label,
            maxLines = 1,
            minFontSize = 7.5.sp,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = fontWeight,
                color = labelColor
            )
        )
    }
}

@Composable
fun FloatingRestTimerCard(
    timerState: com.bearbones.kumalift.core.timer.RestTimerState,
    addStepSec: Int = 30,
    subtractStepSec: Int = 15,
    onAdd: () -> Unit,
    onMinus: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onCustomTimer: ((Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    var showCustomDialog by remember { mutableStateOf(false) }
    // Freeze last visible state during exit transition so COMPLETED UI doesn't flash back to PAUSED controls
    var stableState by remember { mutableStateOf(timerState) }
    if (timerState.isVisible) {
        stableState = timerState
    }
    val displayState = if (timerState.isVisible) timerState else stableState
    val isCompleted = displayState.status == com.bearbones.kumalift.core.timer.TimerStatus.COMPLETED
    val isOvertime = isCompleted && displayState.remainingSeconds < 0
    val overtimeOrAccentText = if (isOvertime) colors.error else colors.accentText

    if (showCustomDialog && onCustomTimer != null) {
        CustomRestTimerDialog(
            initialSeconds = if (displayState.remainingSeconds > 0) displayState.remainingSeconds else displayState.totalSeconds,
            onDismiss = { showCustomDialog = false },
            onConfirm = { newSeconds ->
                onCustomTimer(newSeconds)
                showCustomDialog = false
            }
        )
    }
    Row(
        modifier = Modifier
            .clip(PillShape)
            .background(colors.surfaceBright)
            .border(
                1.5.dp,
                when {
                    isOvertime -> colors.error
                    isCompleted -> colors.accentFill
                    colors.isDark -> colors.accentFill
                    else -> colors.accentChart
                },
                PillShape
            )
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 48.dp)
                .heightIn(min = 48.dp)
                .clickable(enabled = timerState.isVisible) {
                if (isCompleted) {
                    onDismiss()
                } else {
                    onTogglePlayPause()
                }
            },
            contentAlignment = Alignment.Center
        ) {
            val animatedTimerProgress = androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (isCompleted) 1f else displayState.progressFraction,
                animationSpec = tween(durationMillis = 220)
            ).value
            com.bearbones.kumalift.core.designsystem.KumaRestTimerBreathGlow(
                isVisible = timerState.isVisible,
                isRunning = displayState.isRunning,
                isCompleted = isCompleted,
                modifier = Modifier.size(46.dp)
            )
            CircularProgressIndicator(
                progress = { animatedTimerProgress },
                modifier = Modifier.size(32.dp),
                color = if (isOvertime) colors.error else colors.accentChart,
                trackColor = colors.surfaceVariant
            )
            KumaAnimatedIcon(
                imageVector = when {
                    isCompleted -> Icons.Default.Check
                    displayState.isRunning -> Icons.Default.Pause
                    else -> Icons.Default.PlayArrow
                },
                contentDescription = when {
                    isCompleted -> s.complete
                    displayState.isRunning -> s.pause
                    else -> s.play
                },
                tint = overtimeOrAccentText,
                modifier = Modifier.size(16.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .clickable(enabled = timerState.isVisible) { showCustomDialog = true }
        ) {
            Text(
                text = if (isCompleted) s.restTimerNotificationTitle else s.restTimerHeader,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    color = if (isCompleted) overtimeOrAccentText else colors.textSubtle,
                    letterSpacing = 0.sp,
                    fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.Normal
                )
            )
            KumaFitText(
                text = displayState.formattedTime,
                maxLines = 1,
                minFontSize = 13.sp,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = overtimeOrAccentText
                )
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isCompleted) {
                val (minusInteraction, minusScale) = rememberKumaPressScale(enabled = timerState.isVisible, targetScale = 0.92f)
                Box(
                    modifier = Modifier
                        .widthIn(min = 48.dp)
                        .heightIn(min = 40.dp)
                        .kumaScale(minusScale)
                        .clip(PillShape)
                        .background(colors.surfaceVariant)
                        .clickable(
                            enabled = timerState.isVisible,
                            interactionSource = minusInteraction,
                            indication = null,
                            onClick = onMinus
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "-${s.secondsShort(subtractStepSec)}",
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
            val (addInteraction, addScale) = rememberKumaPressScale(enabled = timerState.isVisible, targetScale = 0.92f)
            Box(
                modifier = Modifier
                    .widthIn(min = 48.dp)
                    .heightIn(min = 40.dp)
                    .kumaScale(addScale)
                    .clip(PillShape)
                    .background(colors.surfaceVariant)
                    .clickable(
                        enabled = timerState.isVisible,
                        interactionSource = addInteraction,
                        indication = null,
                        onClick = onAdd
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+${s.secondsShort(addStepSec)}",
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.accentText,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            IconButton(
                onClick = onDismiss,
                enabled = timerState.isVisible,
                modifier = Modifier.size(48.dp)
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

/**
 * Returns the circular next exercise index within the same superset group that still has at least
 * one uncompleted set, or null when the exercise is not in a multi-exercise superset or no
 * uncompleted peer remains.
 */
internal fun findNextSupersetScrollTargetIndex(
    exercises: List<WorkoutExercise>,
    currentExerciseId: String
): Int? {
    val currentIndex = exercises.indexOfFirst { it.id == currentExerciseId }
    if (currentIndex < 0) return null
    val groupId = exercises[currentIndex].supersetGroupId ?: return null
    if (exercises.count { it.supersetGroupId == groupId } < 2) return null

    for (offset in 1 until exercises.size) {
        val candidateIdx = (currentIndex + offset) % exercises.size
        val candidate = exercises[candidateIdx]
        if (candidate.supersetGroupId == groupId && candidate.sets.any { !it.isCompleted }) {
            return candidateIdx
        }
    }
    return null
}
