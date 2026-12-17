package com.bearbones.kumalift.features.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.BigStat
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.HairlineRow
import com.bearbones.kumalift.core.designsystem.HeroButtonShape
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaDeleteConfirmationDialog
import com.bearbones.kumalift.core.designsystem.KumaEmptyStateBear
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaOriginKeys
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.SectionLabel
import com.bearbones.kumalift.core.designsystem.WeekBlockShape
import com.bearbones.kumalift.core.designsystem.kumaOriginSource
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.VolumeCalculator
import kotlin.math.roundToLong
import com.bearbones.kumalift.data.repository.DailyReadinessRepository
import com.bearbones.kumalift.data.repository.MesocycleRepository
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.RoutineRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.TrainingProgramRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.data.repository.WorkoutScheduleRepository
import com.bearbones.kumalift.domain.model.FirstDayOfWeek
import com.bearbones.kumalift.domain.model.FitnessHistoryOrganizer
import com.bearbones.kumalift.domain.model.MesocycleBlock
import com.bearbones.kumalift.domain.model.MesocyclePhase
import com.bearbones.kumalift.domain.model.ReadinessRecommendation
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.WeeklyAdherenceCalculator
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.localizedRpeTier
import com.bearbones.kumalift.domain.model.localizedTitle
import com.bearbones.kumalift.domain.model.WorkoutWidgetSnapshotCalculator
import com.bearbones.kumalift.domain.model.resolveWeeklyTargetDays
import com.bearbones.kumalift.features.calendar.WorkoutCalendarSection
import com.bearbones.kumalift.features.mesocycle.NewMesocycleDialog
import com.bearbones.kumalift.features.readiness.DailyReadinessDialog
import com.bearbones.kumalift.features.routines.WorkoutScheduleModal
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

private data class ScheduledProgramItem(
    val program: TrainingProgram,
    val scheduledRoutine: RoutineBlueprint?,
    val scheduledEventId: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
    routineRepository: RoutineRepository? = null,
    trainingProgramRepository: TrainingProgramRepository? = null,
    personalRecordRepository: PersonalRecordRepository? = null,
    workoutScheduleRepository: WorkoutScheduleRepository? = null,
    mesocycleRepository: MesocycleRepository? = null,
    dailyReadinessRepository: DailyReadinessRepository? = null,
    onStartWorkout: () -> Unit,
    onStartFreestyle: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiChat: (() -> Unit)? = null
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalKumaReducedMotion.current
    val language = settings.appearance.language

    val activeWorkout by workoutRepository.activeWorkout.collectAsState()
    val completedWorkouts by workoutRepository.completedWorkouts.collectAsState()
    var pendingStartWorkoutAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val scheduledEvents by (workoutScheduleRepository?.events ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()
    val prList by (personalRecordRepository?.personalRecords ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()
    val routines by (routineRepository?.routines ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()
    val programs by (trainingProgramRepository?.programs ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()

    val todayCheckInState = dailyReadinessRepository?.todayCheckIn?.collectAsState()
    val todayCheckIn = todayCheckInState?.value
    val activeMesocycleState = mesocycleRepository?.activeMesocycle?.collectAsState()
    val activeMesocycle = activeMesocycleState?.value

    var showScheduleModal by remember { mutableStateOf(false) }
    var showReadinessDialog by remember { mutableStateOf(false) }
    var showMesocycleCreateDialog by remember { mutableStateOf(false) }
    var showMesocycleManageDialog by remember { mutableStateOf(false) }

    val (nowInstant, tz) = com.bearbones.kumalift.core.designsystem.rememberLiveClockState()
    val nowDt = remember(nowInstant, tz) { nowInstant.toLocalDateTime(tz) }
    val todayDayOfWeek = nowDt.dayOfWeek.ordinal + 1

    val todayScheduledPrograms = remember(programs, routines, scheduledEvents, todayDayOfWeek, nowInstant, tz, s) {
        val primaryPlan = WorkoutWidgetSnapshotCalculator.resolveTodayPlan(
            programs = programs,
            routines = routines,
            scheduledEvents = scheduledEvents,
            strings = s,
            nowEpochMs = nowInstant.toEpochMilliseconds(),
            timeZone = tz
        )
        val explicitEventItem = if (primaryPlan.scheduledEventId != null && primaryPlan.routine != null) {
            val parentProgram = programs.find { it.id == primaryPlan.routine.programId }
                ?: programs.firstOrNull()
                ?: TrainingProgram.DEFAULT_HYPERTROPHY
            ScheduledProgramItem(
                program = parentProgram,
                scheduledRoutine = primaryPlan.routine,
                scheduledEventId = primaryPlan.scheduledEventId
            )
        } else null

        val routinesScheduledToday = routines.filter { routine ->
            routine.scheduledDays.contains(todayDayOfWeek) &&
                routine.id != explicitEventItem?.scheduledRoutine?.id
        }
        val routineScheduledItems = routinesScheduledToday.map { routine ->
            val parentProgram = programs.find { it.id == routine.programId }
                ?: programs.firstOrNull()
                ?: TrainingProgram.DEFAULT_HYPERTROPHY
            ScheduledProgramItem(program = parentProgram, scheduledRoutine = routine)
        }

        val includedProgramIds = (listOfNotNull(explicitEventItem) + routineScheduledItems).map { it.program.id }.toSet()
        val fallbackPrograms = com.bearbones.kumalift.domain.model.fallbackActiveDaysPrograms(programs, routines)
        val otherActivePrograms = fallbackPrograms.filter { program ->
            !includedProgramIds.contains(program.id) &&
                program.activeDays.contains(todayDayOfWeek)
        }.mapNotNull { program ->
            val programRoutines = routines.filter { it.programId == program.id }
            val routine = programRoutines.firstOrNull { it.scheduledDays.isEmpty() }
            if (routine != null || programRoutines.isEmpty()) {
                ScheduledProgramItem(program = program, scheduledRoutine = routine)
            } else {
                null
            }
        }

        listOfNotNull(explicitEventItem) + routineScheduledItems + otherActivePrograms
    }

    val nextScheduledItem = remember(programs, routines, todayDayOfWeek, todayScheduledPrograms) {
        if (todayScheduledPrograms.isNotEmpty()) null
        else {
            val fallbackPrograms = com.bearbones.kumalift.domain.model.fallbackActiveDaysPrograms(programs, routines)
            var found: Pair<ScheduledProgramItem, Int>? = null
            for (offset in 1..6) {
                val targetDay = ((todayDayOfWeek - 1 + offset) % 7) + 1
                val routineForDay = routines.firstOrNull { it.scheduledDays.contains(targetDay) }
                if (routineForDay != null) {
                    val prog = programs.find { it.id == routineForDay.programId }
                        ?: programs.firstOrNull()
                        ?: TrainingProgram.DEFAULT_HYPERTROPHY
                    found = ScheduledProgramItem(program = prog, scheduledRoutine = routineForDay) to offset
                    break
                }
                val progForDay = fallbackPrograms.firstOrNull { it.activeDays.contains(targetDay) }
                if (progForDay != null) {
                    val programRoutines = routines.filter { it.programId == progForDay.id }
                    val routine = programRoutines.firstOrNull { it.scheduledDays.isEmpty() }
                    if (routine != null || programRoutines.isEmpty()) {
                        found = ScheduledProgramItem(program = progForDay, scheduledRoutine = routine) to offset
                        break
                    }
                }
            }
            found
        }
    }

    val timeGreeting = when (nowDt.hour) {
        in 4..10 -> s.greetingMorning
        in 11..17 -> s.greetingAfternoon
        else -> s.greetingEvening
    }
    val athleteGreeting = settings.profile.username.ifBlank { settings.profile.name.ifBlank { s.athleteDefault } }
    val phaseText = when (settings.profile.goal) {
        TrainingGoal.HYPERTROPHY -> s.phaseHypertrophy
        TrainingGoal.STRENGTH -> s.phaseStrength
        TrainingGoal.ENDURANCE -> s.phaseEndurance
        TrainingGoal.FAT_LOSS -> s.phaseFatLoss
        TrainingGoal.GENERAL -> s.phaseGeneral
        null -> null
    }

    val nowMs = nowInstant.toEpochMilliseconds()
    val todayDateFormatted = remember(nowMs, s) {
        FitnessHistoryOrganizer.formatFullDateWithYear(
            epochMs = nowMs,
            fallback = s.todayLabel,
            s = s,
            includeDayOfWeek = true
        )
    }

    val weekSummary = remember(
        completedWorkouts,
        programs,
        routines,
        scheduledEvents,
        settings.units.firstDayOfWeek,
        settings.profile.trainingDaysPerWeek,
        nowMs,
        tz
    ) {
        WeeklyAdherenceCalculator.calculate(
            completedWorkouts = completedWorkouts,
            programs = programs,
            routines = routines,
            scheduledEvents = scheduledEvents,
            firstDayOfWeek = settings.units.firstDayOfWeek,
            fallbackDaysPerWeek = settings.profile.trainingDaysPerWeek,
            nowEpochMs = nowMs,
            timeZone = tz
        )
    }
    val weekStartDate = weekSummary.weekStartDate
    val thisWeekWorkouts = weekSummary.thisWeekWorkouts
    val thisWeekVolumeKg = remember(thisWeekWorkouts, settings.calculations, settings.profile.bodyweightKg) {
        thisWeekWorkouts.sumOf {
            VolumeCalculator.calculateWorkoutVolumeKg(it, settings.calculations, settings.profile.bodyweightKg)
        }
    }

    val isLb = settings.units.weightUnit == WeightUnit.LB
    val unitSuffix = if (isLb) s.unitLb else s.unitKg

    val weekVolDisplay = UnitConverters.toDisplayWeight(thisWeekVolumeKg, settings.units.weightUnit)
    val weekVolStatValue = remember(weekVolDisplay, language) {
        NumberFormatUtils.formatCompactVolume(weekVolDisplay.roundToLong(), language)
    }

    val targetWeeklyDays = weekSummary.targetWeeklyDays
    val weekWorkoutsCount = weekSummary.completedDaysCount
    val targetPct = weekSummary.adherencePct

    var bannerDismissedByUser by remember { mutableStateOf(false) }
    val backupReminderDays = settings.dataBackup.backupReminderDays
    val lastBackupMs = settings.dataBackup.lastBackupEpochMs
    val lastDismissedMs = settings.dataBackup.lastReminderDismissedEpochMs
    val oneWeekMs = 7L * 24 * 3600_000L

    val isBackupDue = remember(backupReminderDays, lastBackupMs, lastDismissedMs, bannerDismissedByUser, nowMs) {
        if (bannerDismissedByUser || backupReminderDays <= 0) {
            false
        } else if (lastDismissedMs != null && (nowMs - lastDismissedMs) < oneWeekMs) {
            false
        } else {
            val daysElapsed = if (lastBackupMs == null) 999L else (nowMs - lastBackupMs) / (24L * 3600_000L)
            daysElapsed >= backupReminderDays
        }
    }

    val metrics = KumaTheme.metrics
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = metrics.screenHorizontalPadding),
            contentPadding = PaddingValues(top = 12.dp, bottom = rememberKumaBottomScrollClearance(20.dp)),
            verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
        ) {
            // 1. Editorial Header: Date left, Phase right (accent), greeting 20sp secondary below
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SectionLabel(
                            text = todayDateFormatted,
                            maxLines = 2,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        if (phaseText != null) {
                            SectionLabel(
                                text = phaseText,
                                color = colors.accentText,
                                maxLines = 2
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$timeGreeting, $athleteGreeting",
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            color = colors.textSecondary
                        )
                    )
                }
            }

            // Optional backup reminder as hairline row (no card box)
            item(key = "backup_reminder_banner") {
                KumaAnimatedVisibility(visible = isBackupDue) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HairlineDivider(color = colors.accentFill.copy(alpha = 0.45f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                SectionLabel(text = s.backupReminderTitle, color = colors.accentText, maxLines = 2)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = s.backupReminderBody,
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                )
                            }
                            val (backupInteraction, backupScale) = rememberKumaPressScale(targetScale = 0.94f)
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .kumaOriginSource(KumaOriginKeys.SETTINGS, cornerRadius = 12.dp)
                                    .kumaScale(backupScale)
                                    .clickable(
                                        interactionSource = backupInteraction,
                                        indication = LocalIndication.current
                                    ) {
                                        bannerDismissedByUser = true
                                        settingsRepository.update { current ->
                                            current.copy(dataBackup = current.dataBackup.copy(lastReminderDismissedEpochMs = nowMs))
                                        }
                                        onOpenSettings()
                                    }
                                    .padding(horizontal = metrics.smallGap),
                                contentAlignment = Alignment.Center
                            ) {
                                KumaFitText(
                                    text = s.backupButton,
                                    maxLines = 1,
                                    minFontSize = 11.sp,
                                    style = MaterialTheme.typography.labelLarge.copy(color = colors.accentText)
                                )
                            }
                            val (dismissInteraction, dismissScale) = rememberKumaPressScale(targetScale = 0.90f)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .kumaScale(dismissScale)
                                    .clickable(
                                        interactionSource = dismissInteraction,
                                        indication = LocalIndication.current
                                    ) {
                                        bannerDismissedByUser = true
                                        settingsRepository.update { current ->
                                            current.copy(dataBackup = current.dataBackup.copy(lastReminderDismissedEpochMs = nowMs))
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = s.cancel,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        HairlineDivider(color = colors.border)
                    }
                }
            }

            // 2. Hero Today's Workout (Typographic editorial hero, numbered hairline exercises, 64dp CTA)
            item {
                AnimatedContent(
                    targetState = todayScheduledPrograms.isNotEmpty(),
                    transitionSpec = { KumaMotion.fadeThrough(reducedMotion) }
                ) { hasScheduledPrograms ->
                    if (hasScheduledPrograms) {
                        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            todayScheduledPrograms.forEach { item ->
                                val program = item.program
                                val routine = item.scheduledRoutine
                                val heroLabel = "${s.todaysSchedule} · ${routine?.localizedRpeTier(s) ?: s.readyToTrain}"
                                val heroMeta = routine?.let {
                                    s.routineMetaSummary(
                                        it.effectiveConfigs.size,
                                        it.estimatedDurationMinutes,
                                        program.localizedTitle(s)
                                    )
                                } ?: s.createRoutineForProgramHint(program.localizedTitle(s))

                                val heroTitle = routine?.localizedTitle(s) ?: s.noRoutinesInProgramYet
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    SectionLabel(text = heroLabel, color = colors.accentText, maxLines = 2)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = heroTitle,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        style = adaptiveHeroTitleStyle(
                                            baseStyle = KumaTheme.typography.displayHero,
                                            title = heroTitle,
                                            largeTypeScale = metrics.largeTypeScale
                                        ).copy(color = colors.textPrimary)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = heroMeta,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.textSecondary
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(18.dp))

                                    val launchAction = {
                                        trainingProgramRepository?.setActiveProgramId(program.id)
                                        if (routine != null) {
                                            workoutRepository.startWorkoutFromRoutine(
                                                routine = routine,
                                                scheduledEventId = item.scheduledEventId
                                            )
                                        } else {
                                            workoutRepository.startEmptyWorkout(s.freestyleWorkoutName)
                                        }
                                        onStartWorkout()
                                    }
                                    HeroStartButton(
                                        text = if (routine != null) s.startWorkoutButton else s.freestyleWorkoutCardTitle,
                                        onClick = {
                                            if (activeWorkout != null) {
                                                pendingStartWorkoutAction = launchAction
                                            } else {
                                                launchAction()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        val nextItem = nextScheduledItem
                        val nextOffset = nextItem?.second
                        val nextRoutine = nextItem?.first?.scheduledRoutine
                        val nextDayNumber = if (nextOffset != null) ((todayDayOfWeek - 1 + nextOffset) % 7) + 1 else null
                        val nextDayName = if (nextDayNumber != null) (s.dayNamesFull.getOrNull(nextDayNumber - 1) ?: "") else ""
                        val restMessage = if (nextRoutine != null && nextDayName.isNotBlank()) {
                            s.nextWorkoutScheduled(nextRoutine.localizedTitle(s), nextDayName)
                        } else if (programs.size == 1) {
                            s.restDayProgramMessage(programs.first().localizedTitle(s))
                        } else {
                            s.restDayAllProgramsMessage
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionLabel(text = s.trainingProgramsTitle, color = colors.accentText, maxLines = 2)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = s.restDayTitle,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                style = adaptiveHeroTitleStyle(
                                    baseStyle = KumaTheme.typography.displayHero,
                                    title = s.restDayTitle,
                                    largeTypeScale = metrics.largeTypeScale
                                ).copy(color = colors.textPrimary)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = restMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            val launchAction = {
                                workoutRepository.startEmptyWorkout(s.freestyleWorkoutName)
                                onStartFreestyle()
                            }
                            HeroStartButton(
                                text = s.freestyleWorkoutCardTitle,
                                onClick = {
                                    if (activeWorkout != null) {
                                        pendingStartWorkoutAction = launchAction
                                    } else {
                                        launchAction()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 3. Week Strip (7 blocks 48dp high, 14dp radius + sessions count right)
            if (settings.appearance.showWeeklyHorizon) {
                item {
                    val firstDay = settings.units.firstDayOfWeek
                    val dayIndices = when (firstDay) {
                        FirstDayOfWeek.MONDAY -> listOf(1, 2, 3, 4, 5, 6, 7)
                        FirstDayOfWeek.SUNDAY -> listOf(7, 1, 2, 3, 4, 5, 6)
                        FirstDayOfWeek.SATURDAY -> listOf(6, 7, 1, 2, 3, 4, 5)
                    }
                    val dayLabels = when (firstDay) {
                        FirstDayOfWeek.MONDAY -> s.daysMondayStart
                        FirstDayOfWeek.SUNDAY -> s.daysSundayStart
                        FirstDayOfWeek.SATURDAY -> s.daysSaturdayStart
                    }
                    val daysDone = dayIndices.map { dayNum ->
                        thisWeekWorkouts.any { w ->
                            val wDt = Instant.fromEpochMilliseconds(w.startTimeEpochMs)
                                .toLocalDateTime(tz)
                            (wDt.dayOfWeek.ordinal + 1) == dayNum
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = LocalIndication.current
                            ) { showScheduleModal = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionLabel(
                                text = s.thisWeekLabel,
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            SectionLabel(
                                text = s.homeSessionsTarget(weekWorkoutsCount, targetWeeklyDays),
                                color = colors.accentText,
                                maxLines = 2
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            dayIndices.forEachIndexed { idx, dayNum ->
                                val isDone = daysDone[idx]
                                val isToday = dayNum == todayDayOfWeek && !isDone
                                val slotDateStr = weekStartDate.plus(DatePeriod(days = idx)).toString()
                                val hasRoutineForDay = routines.any { it.scheduledDays.contains(dayNum) }
                                val hasProgramDay = com.bearbones.kumalift.domain.model
                                    .fallbackActiveDaysPrograms(programs, routines)
                                    .any { it.activeDays.contains(dayNum) }
                                val hasExplicitEvent = scheduledEvents.any { ev ->
                                    !ev.isCancelled && !ev.isCompleted && ev.scheduledDate == slotDateStr
                                }
                                val hasScheduledWorkout = hasRoutineForDay || hasProgramDay || hasExplicitEvent
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KumaFitText(
                                        text = dayLabels[idx],
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        minFontSize = 9.sp,
                                        style = KumaTheme.typography.sectionLabel.copy(
                                            color = if (dayNum == todayDayOfWeek) colors.accentText else colors.textSecondary
                                        )
                                    )
                                    val blockBg = animateColorAsState(
                                        targetValue = if (isDone) colors.accentFill else colors.surface,
                                        animationSpec = KumaMotion.effectsSpec(200)
                                    ).value
                                    val blockBorderColor = animateColorAsState(
                                        targetValue = if (isToday) colors.accentFill else Color.Transparent,
                                        animationSpec = KumaMotion.effectsSpec(200)
                                    ).value
                                    val dayStatusKey = when {
                                        isDone -> 0
                                        isToday && (hasScheduledWorkout || todayScheduledPrograms.isNotEmpty()) -> 1
                                        isToday -> 2
                                        !hasScheduledWorkout -> 3
                                        else -> 4
                                    }
                                    val reducedMotion = LocalKumaReducedMotion.current
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(WeekBlockShape)
                                            .background(blockBg)
                                            .border(
                                                width = if (isToday) 2.dp else 0.dp,
                                                color = blockBorderColor,
                                                shape = WeekBlockShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AnimatedContent(
                                            targetState = dayStatusKey,
                                            transitionSpec = {
                                                val effSpec = if (reducedMotion) tween<Float>(60) else tween(170, easing = KumaMotion.EaseOutQuint)
                                                fadeIn(effSpec) togetherWith fadeOut(tween(90))
                                            }
                                        ) { statusState ->
                                            when (statusState) {
                                                0 -> Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = s.completedStatus,
                                                    tint = colors.onAccentFill,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                1 -> Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = s.scheduledStatus,
                                                    tint = colors.accentText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                2 -> Icon(
                                                    imageVector = Icons.Rounded.LocalCafe,
                                                    contentDescription = s.restDayStatus,
                                                    tint = colors.accentText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                3 -> Icon(
                                                    imageVector = Icons.Rounded.LocalCafe,
                                                    contentDescription = s.restDayStatus,
                                                    tint = colors.textSecondary.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                else -> Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.accentFill.copy(alpha = 0.55f))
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

            // 4. Three-Stat Strip separated by vertical 1dp hairlines, 30sp bold numbers
            if (settings.appearance.showMonthlyGlance) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HairlineDivider()
                        val statGap = if (metrics.isCompactOrNarrower) 8.dp else 12.dp
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            BigStat(
                                value = weekVolStatValue,
                                unit = unitSuffix,
                                label = "$unitSuffix · ${s.thisWeekShortLabel}",
                                valueStyle = KumaTheme.typography.statNumber30,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = statGap)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(colors.border)
                            )
                            BigStat(
                                value = "$targetPct%",
                                label = s.weeklyGoalShortLabel,
                                valueStyle = KumaTheme.typography.statNumber30,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = statGap)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(colors.border)
                            )
                            BigStat(
                                value = "${prList.size}",
                                label = s.prRecordsStatLabel,
                                valueStyle = KumaTheme.typography.statNumber30,
                                valueColor = colors.accentText,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = statGap)
                            )
                        }
                        HairlineDivider()
                    }
                }
            }

            // 5. Muscle Recovery horizontal 8dp bars
            item {
                MuscleRecoveryCard(
                    completedWorkouts = completedWorkouts,
                    calcSettings = settings.calculations,
                    userBodyweightKg = settings.profile.bodyweightKg
                )
            }

            // 6. Three Action Rows (Daily readiness, Kuma AI, Mesocycle) - NO cards
            if (dailyReadinessRepository != null || onOpenAiChat != null || mesocycleRepository != null) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HairlineDivider()
                        if (dailyReadinessRepository != null) {
                            val currentReadiness = todayCheckIn
                            val readinessSubtitle = if (currentReadiness != null) {
                                val statusLabel = when (currentReadiness.recommendation) {
                                    ReadinessRecommendation.FULL_INTENSITY -> s.readinessScoreFullIntensity
                                    ReadinessRecommendation.MODERATE_LOAD -> s.readinessScoreModerate
                                    ReadinessRecommendation.LIGHT_RECOVERY -> s.readinessScoreLightRecovery
                                }
                                "${currentReadiness.overallPercentage}% · $statusLabel"
                            } else {
                                s.dailyReadinessCardSubtitle
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .kumaOriginSource(
                                        originKey = "home_readiness",
                                        cornerRadius = 12.dp,
                                        tintColor = colors.surface
                                    )
                            ) {
                                EditorialActionRow(
                                    title = s.dailyReadinessTitle,
                                    subtitle = readinessSubtitle,
                                    trailingActionText = if (currentReadiness != null) "${currentReadiness.overallPercentage}%" else s.checkInTodayAction,
                                    onClick = { showReadinessDialog = true }
                                )
                            }
                        }
                        if (onOpenAiChat != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .kumaOriginSource(
                                        originKey = KumaOriginKeys.AI_CHAT,
                                        cornerRadius = 12.dp,
                                        tintColor = colors.surface
                                    )
                            ) {
                                EditorialActionRow(
                                    title = s.aiTitle,
                                    subtitle = s.aiHomeCardSubtitle,
                                    trailingActionText = s.aiHomeCardAction,
                                    onClick = onOpenAiChat
                                )
                            }
                        }
                        if (mesocycleRepository != null) {
                            val block = activeMesocycle
                            val mesoSubtitle = if (block != null) {
                                val phaseLabel = when (block.phase) {
                                    MesocyclePhase.INTRODUCTORY -> s.phaseIntroductory
                                    MesocyclePhase.ACCUMULATION -> s.phaseAccumulation
                                    MesocyclePhase.PEAK_OVERLOAD -> s.phasePeakOverload
                                    MesocyclePhase.DELOAD -> s.phaseDeload
                                }
                                "${block.name} · ${s.mesocycleWeekFormat(block.currentWeek, block.totalWeeks)} · $phaseLabel"
                            } else {
                                s.noActiveMesocycle
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .kumaOriginSource(
                                        originKey = "home_mesocycle",
                                        cornerRadius = 12.dp,
                                        tintColor = colors.surface
                                    )
                            ) {
                                EditorialActionRow(
                                    title = s.mesocycleTitle,
                                    subtitle = mesoSubtitle,
                                    trailingActionText = if (block != null) s.manageMesocycleAction else s.startNewMesocycleAction,
                                    onClick = {
                                        if (block != null) {
                                            showMesocycleManageDialog = true
                                        } else {
                                            showMesocycleCreateDialog = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 7. Workout Calendar (if enabled)
            if (settings.appearance.showWorkoutCalendar) {
                item {
                    WorkoutCalendarSection(
                        completedWorkouts = completedWorkouts,
                        firstDayOfWeek = settings.units.firstDayOfWeek,
                        weightUnit = settings.units.weightUnit,
                        scheduledEvents = scheduledEvents,
                        routines = routines,
                        onScheduleRoutine = { routine, date, notes ->
                            workoutScheduleRepository?.scheduleRoutine(
                                routineId = routine.id,
                                routineTitle = routine.title,
                                splitType = routine.splitCategory,
                                scheduledDate = date,
                                notes = notes
                            )
                        },
                        onRescheduleEvent = { eventId, newDate ->
                            workoutScheduleRepository?.rescheduleEvent(eventId, newDate)
                        },
                        onUpdateEventNotes = { eventId, notes ->
                            workoutScheduleRepository?.updateEventNotes(eventId, notes)
                        },
                        onCancelEvent = { eventId ->
                            workoutScheduleRepository?.cancelEvent(eventId)
                        },
                        onRestoreEvent = { eventId ->
                            workoutScheduleRepository?.uncancelEvent(eventId)
                        },
                        onDeleteEvent = { eventId ->
                            workoutScheduleRepository?.deleteEvent(eventId)
                        },
                        onStartScheduledWorkout = { eventId, routineId ->
                            val launchAction = {
                                val routine = routineRepository?.getRoutineById(routineId)
                                    ?: routineRepository?.routines?.value?.firstOrNull { it.id == routineId }
                                if (routine != null) {
                                    workoutRepository.startWorkoutFromRoutine(routine, scheduledEventId = eventId)
                                    onStartWorkout()
                                } else {
                                    val event = workoutScheduleRepository?.events?.value?.firstOrNull { it.id == eventId }
                                    val routineByTitle = event?.let { ev ->
                                        routineRepository?.routines?.value?.firstOrNull {
                                            it.title.equals(ev.routineTitleSnapshot, ignoreCase = true)
                                        }
                                    }
                                    if (routineByTitle != null) {
                                        workoutRepository.startWorkoutFromRoutine(routineByTitle, scheduledEventId = eventId)
                                    } else {
                                        val title = event?.routineTitleSnapshot?.takeIf { it.isNotBlank() } ?: s.freestyleWorkoutName
                                        workoutRepository.startEmptyWorkout(title)
                                    }
                                    onStartWorkout()
                                }
                            }
                            if (activeWorkout != null) {
                                pendingStartWorkoutAction = launchAction
                            } else {
                                launchAction()
                            }
                        },
                        onStartRoutine = { routine ->
                            val launchAction = {
                                workoutRepository.startWorkoutFromRoutine(routine)
                                onStartWorkout()
                            }
                            if (activeWorkout != null) {
                                pendingStartWorkoutAction = launchAction
                            } else {
                                launchAction()
                            }
                        },
                        calculationSettings = settings.calculations,
                        userBodyweightKg = settings.profile.bodyweightKg,
                        language = language
                    )
                }
            }

            // 8. Recent Workouts (Hairline rows) & Freestyle Workout CTA
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (settings.appearance.showRecentWorkouts) {
                        val recentLastMonthWorkouts = remember(completedWorkouts, nowInstant) {
                            FitnessHistoryOrganizer.filterRecentWorkoutsLastMonth(completedWorkouts, nowInstant)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionLabel(
                                text = s.recentWorkoutsLabel,
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            SectionLabel(
                                text = s.recentWorkoutsMonthWindowTag,
                                color = colors.textSecondary,
                                maxLines = 2
                            )
                        }

                        AnimatedContent(
                            targetState = recentLastMonthWorkouts.isEmpty(),
                            transitionSpec = { KumaMotion.fadeThrough(reducedMotion) }
                        ) { isEmpty ->
                            if (isEmpty) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    HairlineDivider()
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            KumaEmptyStateBear(size = 76.dp)
                                            Text(
                                                text = if (completedWorkouts.isNotEmpty()) s.noRecentWorkoutsLastMonth else s.noRecentWorkouts,
                                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    HairlineDivider()
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    HairlineDivider()
                                    recentLastMonthWorkouts.take(settings.appearance.recentWorkoutsCount).forEach { workout ->
                                        val durationMin = (workout.durationSeconds / 60).coerceAtLeast(1)
                                        val wVolKg = VolumeCalculator.calculateWorkoutVolumeKg(
                                            workout,
                                            settings.calculations,
                                            settings.profile.bodyweightKg
                                        )
                                        val volDisplay = UnitConverters.toDisplayVolume(wVolKg, settings.units.weightUnit)
                                        val volText = "${NumberFormatUtils.formatIntegerWithSeparators(volDisplay, language)} $unitSuffix"
                                        val durationText = "$durationMin ${s.minAbbrev}"
                                        val prCountInWorkout = workout.exercises.sumOf { ex -> ex.sets.count { it.isPr } }

                                        HairlineRow(
                                            minHeight = 64.dp,
                                            contentPadding = PaddingValues(vertical = 12.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = workout.title,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        color = colors.textPrimary
                                                    )
                                                )
                                                Text(
                                                    text = "$volText · $durationText",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        color = colors.textSecondary,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                            }
                                            if (prCountInWorkout > 0) {
                                                Text(
                                                    text = "$prCountInWorkout ${s.prBadge}",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        color = colors.accentText,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Freestyle Workout button (still rendered even when Recent Workouts is hidden)
                    val (freestyleInteraction, freestyleScale) = rememberKumaPressScale(targetScale = 0.98f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .kumaOriginSource(
                                originKey = KumaOriginKeys.ACTIVE_LOGGER,
                                cornerRadius = 20.dp,
                                tintColor = colors.surface
                            )
                            .kumaScale(freestyleScale)
                            .clip(HeroButtonShape)
                            .background(colors.surface)
                            .clickable(
                                interactionSource = freestyleInteraction,
                                indication = LocalIndication.current
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val launchAction = {
                                    workoutRepository.startEmptyWorkout(s.freestyleWorkoutName)
                                    onStartFreestyle()
                                }
                                if (activeWorkout != null) {
                                    pendingStartWorkoutAction = launchAction
                                } else {
                                    launchAction()
                                }
                            }
                            .padding(horizontal = metrics.cardPadding, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.freestyleWorkoutCardTitle,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = colors.textPrimary
                                )
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showScheduleModal) {
            WorkoutScheduleModal(
                settingsRepository = settingsRepository,
                onDismiss = { showScheduleModal = false }
            )
        }

        if (showReadinessDialog && dailyReadinessRepository != null) {
            DailyReadinessDialog(
                initialSleep = todayCheckIn?.sleepScore ?: 4,
                initialSoreness = todayCheckIn?.sorenessScore ?: 4,
                initialEnergy = todayCheckIn?.energyScore ?: 4,
                initialStress = todayCheckIn?.stressScore ?: 4,
                initialNotes = todayCheckIn?.notes ?: "",
                originKey = "home_readiness",
                onConfirm = { sleep, soreness, energy, stress, notes ->
                    dailyReadinessRepository.recordCheckIn(sleep, soreness, energy, stress, notes)
                },
                onDismiss = { showReadinessDialog = false }
            )
        }

        if (showMesocycleCreateDialog && mesocycleRepository != null) {
            NewMesocycleDialog(
                onDismiss = { showMesocycleCreateDialog = false },
                onConfirm = { name, totalWeeks, deloadWeek ->
                    mesocycleRepository.startNewMesocycle(
                        name = name,
                        totalWeeks = totalWeeks,
                        deloadWeek = deloadWeek
                    )
                    showMesocycleCreateDialog = false
                }
            )
        }

        if (showMesocycleManageDialog && mesocycleRepository != null && activeMesocycle != null) {
            MesocycleQuickManageDialog(
                block = activeMesocycle,
                originKey = "home_mesocycle",
                onAdvanceWeek = { mesocycleRepository.advanceWeek() },
                onToggleDeload = { mesocycleRepository.toggleDeload() },
                onCompleteBlock = {
                    mesocycleRepository.completeMesocycle(activeMesocycle.id)
                    showMesocycleManageDialog = false
                },
                onDismiss = { showMesocycleManageDialog = false }
            )
        }

        pendingStartWorkoutAction?.let { launchAction ->
            KumaDeleteConfirmationDialog(
                title = s.cancelWorkoutDialogTitle,
                message = s.cancelWorkoutDialogMessage,
                confirmText = s.startWorkoutButton,
                cancelText = s.cancel,
                isDestructive = false,
                onConfirm = {
                    pendingStartWorkoutAction = null
                    launchAction()
                },
                onDismiss = { pendingStartWorkoutAction = null }
            )
        }
    }
}

private fun adaptiveHeroTitleStyle(
    baseStyle: TextStyle,
    title: String,
    largeTypeScale: Float = 1.0f
): TextStyle {
    val (sizeSp, lineSp, track) = when {
        title.length > 26 -> Triple(36f, 40f, (-0.03).em)
        title.length > 16 -> Triple(44f, 48f, (-0.03).em)
        title.length > 11 -> Triple(52f, 56f, (-0.035).em)
        else -> Triple(62f, 64f, baseStyle.letterSpacing)
    }
    return baseStyle.copy(
        fontSize = (sizeSp * largeTypeScale).sp,
        lineHeight = (lineSp * largeTypeScale).sp,
        letterSpacing = track
    )
}

@Composable
private fun HeroStartButton(
    text: String,
    onClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    val haptic = LocalHapticFeedback.current
    val (interactionSource, pressScale) = rememberKumaPressScale(targetScale = 0.98f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .kumaOriginSource(
                originKey = KumaOriginKeys.ACTIVE_LOGGER,
                cornerRadius = 20.dp,
                tintColor = colors.accentFill
            )
            .kumaScale(pressScale)
            .clip(HeroButtonShape)
            .background(colors.accentFill)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = if (metrics.isUltraCompact) 16.dp else 22.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            style = KumaTheme.typography.ctaButton.copy(color = colors.onAccentFill)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = colors.onAccentFill,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun EditorialActionRow(
    title: String,
    subtitle: String,
    trailingActionText: String,
    onClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    HairlineRow(
        minHeight = 64.dp,
        contentPadding = PaddingValues(vertical = 14.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = subtitle,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary
                )
            )
        }
        Text(
            text = trailingActionText,
            maxLines = 2,
            textAlign = TextAlign.End,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 124.dp),
            style = MaterialTheme.typography.labelLarge.copy(
                color = colors.accentText,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
private fun MesocycleQuickManageDialog(
    block: MesocycleBlock,
    originKey: Any? = null,
    onAdvanceWeek: () -> Unit,
    onToggleDeload: () -> Unit,
    onCompleteBlock: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val phaseLabel = when (block.phase) {
        MesocyclePhase.INTRODUCTORY -> s.phaseIntroductory
        MesocyclePhase.ACCUMULATION -> s.phaseAccumulation
        MesocyclePhase.PEAK_OVERLOAD -> s.phasePeakOverload
        MesocyclePhase.DELOAD -> s.phaseDeload
    }

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        originKey = originKey,
        containerColor = colors.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel(text = phaseLabel, color = colors.accentText)
                Text(
                    text = block.name,
                    style = MaterialTheme.typography.headlineSmall.copy(color = colors.textPrimary)
                )
                Text(
                    text = s.mesocycleWeekFormat(block.currentWeek, block.totalWeeks),
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                HairlineDivider()
                HairlineRow(
                    minHeight = 52.dp,
                    onClick = {
                        if (block.currentWeek < block.totalWeeks) onAdvanceWeek() else onCompleteBlock()
                    }
                ) {
                    Text(
                        text = if (block.currentWeek < block.totalWeeks) s.advanceWeekAction else s.completeMesocycleAction,
                        style = MaterialTheme.typography.labelLarge.copy(color = colors.accentText)
                    )
                }
                HairlineRow(
                    minHeight = 52.dp,
                    onClick = onToggleDeload
                ) {
                    Text(
                        text = s.toggleDeloadAction,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = if (block.isDeloadActive) colors.accentText else colors.textPrimary
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = s.close,
                    style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary)
                )
            }
        }
    )
}
