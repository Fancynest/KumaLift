package com.bearbones.kumalift.features.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.KumaBadge
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.VolumeCalculator
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.FirstDayOfWeek
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.WorkoutScheduleEvent
import com.bearbones.kumalift.domain.model.localizedTitle
import kotlin.math.roundToInt
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutCalendarSection(
    completedWorkouts: List<Workout>,
    firstDayOfWeek: FirstDayOfWeek,
    weightUnit: WeightUnit,
    scheduledEvents: List<WorkoutScheduleEvent> = emptyList(),
    routines: List<RoutineBlueprint> = emptyList(),
    onScheduleRoutine: ((routine: RoutineBlueprint, date: LocalDate, notes: String?) -> Unit)? = null,
    onRescheduleEvent: ((eventId: String, newDate: LocalDate) -> Unit)? = null,
    onUpdateEventNotes: ((eventId: String, notes: String?) -> Unit)? = null,
    onCancelEvent: ((eventId: String) -> Unit)? = null,
    onRestoreEvent: ((eventId: String) -> Unit)? = null,
    onDeleteEvent: ((eventId: String) -> Unit)? = null,
    onStartScheduledWorkout: ((eventId: String, routineId: String) -> Unit)? = null,
    onStartRoutine: ((routine: RoutineBlueprint) -> Unit)? = null,
    calculationSettings: CalculationSettings = CalculationSettings(),
    userBodyweightKg: Double? = null,
    language: AppLanguage = AppLanguage.SYSTEM,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current

    val (nowInstant, timeZone) = com.bearbones.kumalift.core.designsystem.rememberLiveClockState()
    val today = remember(nowInstant, timeZone) {
        nowInstant.toLocalDateTime(timeZone).date
    }

    var displayedYear by rememberSaveable { mutableIntStateOf(today.year) }
    var displayedMonth by rememberSaveable { mutableIntStateOf(today.monthNumber) }
    var selectedDate by rememberSaveable(
        stateSaver = androidx.compose.runtime.saveable.Saver(
            save = { it.toEpochDays() },
            restore = { LocalDate.fromEpochDays(it) }
        )
    ) { mutableStateOf(today) }

    var showScheduleDialog by remember { mutableStateOf(false) }
    var editingScheduleEvent by remember { mutableStateOf<WorkoutScheduleEvent?>(null) }

    val workoutsByDate = remember(completedWorkouts, timeZone) {
        WorkoutCalendarLogic.groupWorkoutsByLocalDate(completedWorkouts, timeZone)
    }

    val scheduledByDate = remember(scheduledEvents) {
        WorkoutCalendarLogic.groupScheduleEventsByLocalDate(scheduledEvents)
    }

    val routinesByDayOfWeek = remember(routines) {
        val map = mutableMapOf<Int, MutableList<RoutineBlueprint>>()
        for (r in routines) {
            for (day in r.scheduledDays) {
                map.getOrPut(day) { mutableListOf() }.add(r)
            }
        }
        map
    }

    val weeks = remember(
        displayedYear, displayedMonth, firstDayOfWeek, today, selectedDate,
        workoutsByDate, scheduledByDate, routinesByDayOfWeek
    ) {
        WorkoutCalendarLogic.buildMonthGrid(
            year = displayedYear,
            month = displayedMonth,
            firstDayOfWeek = firstDayOfWeek,
            today = today,
            selectedDate = selectedDate,
            workoutsByDate = workoutsByDate,
            scheduledEventsByDate = scheduledByDate,
            routinesByDayOfWeek = routinesByDayOfWeek
        )
    }

    val monthlyStats = remember(displayedYear, displayedMonth, workoutsByDate, calculationSettings, userBodyweightKg) {
        WorkoutCalendarLogic.calculateMonthlyStats(
            displayedYear,
            displayedMonth,
            workoutsByDate,
            calcSettings = calculationSettings,
            userBodyweightKg = userBodyweightKg
        )
    }

    val dayHeaders = remember(firstDayOfWeek, s) {
        when (firstDayOfWeek) {
            FirstDayOfWeek.MONDAY -> s.daysMondayStart
            FirstDayOfWeek.SUNDAY -> s.daysSundayStart
            FirstDayOfWeek.SATURDAY -> s.daysSaturdayStart
        }
    }

    val monthName = s.monthNamesFull.getOrElse(displayedMonth - 1) { "" }
    val isViewingCurrentMonth = (displayedYear == today.year && displayedMonth == today.monthNumber)
    val isSelectedToday = (selectedDate == today)

    val isLb = weightUnit == WeightUnit.LB
    val unitSuffix = if (isLb) s.unitLb else s.unitKg
    val volMultiplier = UnitConverters.kgToLb(1.0).let { if (isLb) it else 1.0 }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        HairlineDivider()
        Column(
            modifier = Modifier.padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Calendar Title and Month Navigation Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = colors.accentText,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = s.workoutCalendarTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                }

                KumaAnimatedVisibility(visible = !isViewingCurrentMonth || !isSelectedToday) {
                    val (todayInteraction, todayScale) = rememberKumaPressScale(targetScale = 0.94f)
                    Box(
                        modifier = Modifier
                            .kumaScale(todayScale)
                            .heightIn(min = 48.dp)
                            .widthIn(min = 48.dp)
                            .clickable(
                                interactionSource = todayInteraction,
                                indication = null
                            ) {
                                displayedYear = today.year
                                displayedMonth = today.monthNumber
                                selectedDate = today
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(colors.accentFill.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.todayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentText,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Month Selector Bar (< Month Year >)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceVariant)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val (prevY, prevM) = WorkoutCalendarLogic.previousMonth(displayedYear, displayedMonth)
                        displayedYear = prevY
                        displayedMonth = prevM
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = s.prevMonth,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = "$monthName $displayedYear",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )

                IconButton(
                    onClick = {
                        val (nextY, nextM) = WorkoutCalendarLogic.nextMonth(displayedYear, displayedMonth)
                        displayedYear = nextY
                        displayedMonth = nextM
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = s.nextMonth,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 2. Weekday Column Headers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayHeaders.forEach { header ->
                    KumaFitText(
                        text = header.take(3),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        minFontSize = 7.sp,
                        allowTighterTracking = true,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    )
                }
            }

            // 3. Month Day Grid (7 columns)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        week.forEach { cell ->
                            CalendarDayCell(
                                cell = cell,
                                onClick = {
                                    selectedDate = cell.date
                                    if (cell.date.monthNumber != displayedMonth) {
                                        displayedYear = cell.date.year
                                        displayedMonth = cell.date.monthNumber
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Legend
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.recoveryFresh)
                    )
                    Text(
                        text = s.completedStatus,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.accentText)
                    )
                    Text(
                        text = s.scheduledStatus,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .border(1.dp, colors.accentText, CircleShape)
                    )
                    Text(
                        text = s.todayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 4. Monthly Statistics Strip
            MonthlyStatisticsCard(
                stats = monthlyStats,
                isLb = isLb,
                unitSuffix = unitSuffix,
                volMultiplier = volMultiplier,
                language = language,
                strings = s
            )

            // 5. Selected Date Details
            val selectedWorkouts = workoutsByDate[selectedDate] ?: emptyList()
            val selectedEvents = scheduledByDate[selectedDate] ?: emptyList()
            val selectedDayOfWeekIso = selectedDate.dayOfWeek.ordinal + 1
            val selectedRecurringRoutines = routinesByDayOfWeek[selectedDayOfWeekIso] ?: emptyList()

            val reducedMotion = LocalKumaReducedMotion.current
            AnimatedContent(
                targetState = selectedDate,
                transitionSpec = {
                    val spec = if (reducedMotion) tween<Float>(90) else tween(180, easing = KumaMotion.EaseOutQuint)
                    fadeIn(spec) togetherWith fadeOut(tween(110))
                }
            ) { animDate ->
                SelectedDayDetailCard(
                    date = animDate,
                    workouts = selectedWorkouts,
                    scheduledEvents = selectedEvents,
                    recurringRoutines = selectedRecurringRoutines,
                    today = today,
                    isToday = (animDate == today),
                    isLb = isLb,
                    unitSuffix = unitSuffix,
                    timeZone = timeZone,
                    strings = s,
                    calculationSettings = calculationSettings,
                    userBodyweightKg = userBodyweightKg,
                    onScheduleClick = {
                        editingScheduleEvent = null
                        showScheduleDialog = true
                    },
                    onEditEvent = { event ->
                        editingScheduleEvent = event
                        showScheduleDialog = true
                    },
                    onStartScheduledWorkout = onStartScheduledWorkout,
                    onStartRoutine = onStartRoutine
                )
            }
        }
        HairlineDivider()
    }

    if (showScheduleDialog) {
        WorkoutScheduleDialog(
            initialDate = selectedDate,
            existingEvent = editingScheduleEvent,
            availableRoutines = routines,
            onDismiss = {
                showScheduleDialog = false
                editingScheduleEvent = null
            },
            onSaveSchedule = { routine, targetDate, notes ->
                onScheduleRoutine?.invoke(routine, targetDate, notes)
            },
            onReschedule = { eventId, newDate ->
                onRescheduleEvent?.invoke(eventId, newDate)
            },
            onUpdateNotes = { eventId, notes ->
                onUpdateEventNotes?.invoke(eventId, notes)
            },
            onCancelSchedule = { eventId ->
                onCancelEvent?.invoke(eventId)
            },
            onRestoreSchedule = { eventId ->
                onRestoreEvent?.invoke(eventId)
            },
            onDeleteSchedule = { eventId ->
                onDeleteEvent?.invoke(eventId)
            }
        )
    }
}

@Composable
private fun CalendarDayCell(
    cell: CalendarDayCellData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    val (cellInteraction, cellScale) = rememberKumaPressScale(targetScale = 0.90f)

    val backgroundColor = animateColorAsState(
        targetValue = if (cell.isSelected) colors.accentFill else Color.Transparent,
        animationSpec = KumaMotion.effectsSpec(170)
    ).value

    val contentColor = animateColorAsState(
        targetValue = when {
            cell.isSelected -> colors.onAccentFill
            !cell.isCurrentMonth -> colors.textSecondary.copy(alpha = 0.35f)
            cell.isToday -> colors.accentText
            else -> colors.textPrimary
        },
        animationSpec = KumaMotion.effectsSpec(170)
    ).value

    val borderColor = animateColorAsState(
        targetValue = if (!cell.isSelected && cell.isToday) colors.accentText else Color.Transparent,
        animationSpec = KumaMotion.effectsSpec(170)
    ).value

    Box(
        modifier = modifier
            .padding(2.dp)
            .kumaScale(cellScale)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .clickable(
                interactionSource = cellInteraction,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KumaFitText(
                text = "${cell.date.dayOfMonth}",
                maxLines = 1,
                minFontSize = 9.sp,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (cell.isSelected || cell.isToday) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                    color = contentColor
                )
            )

            // Indicators
            Row(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (cell.hasCompletedWorkout) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (cell.isSelected) colors.onAccentFill else colors.recoveryFresh)
                    )
                }
                if (cell.hasScheduledWorkout || cell.hasRecurringRoutine) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (cell.isSelected) colors.onAccentFill else colors.accentText)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyStatisticsCard(
    stats: MonthlyWorkoutStats,
    isLb: Boolean,
    unitSuffix: String,
    volMultiplier: Double,
    language: AppLanguage,
    strings: AppStrings
) {
    val colors = LocalKumaColors.current

    val totalVolDisplay = UnitConverters.toDisplayVolume(
        stats.totalVolumeKg,
        if (isLb) WeightUnit.LB else WeightUnit.KG
    )
    val totalVolFormatted = "${NumberFormatUtils.formatCompactVolume(totalVolDisplay, language)} $unitSuffix"

    val totalMin = stats.totalDurationSeconds / 60
    val totalHours = totalMin / 60
    val remMin = totalMin % 60
    val durationFormatted = if (totalHours > 0) "${totalHours}${strings.hourAbbrev} ${remMin}${strings.minAbbrev}" else "${totalMin}${strings.minAbbrev}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatItem(
            value = "${stats.uniqueWorkoutDays}",
            label = strings.workoutDaysLabel.uppercase(),
            modifier = Modifier.weight(1f)
        )
        StatItem(
            value = "${stats.totalSessions}",
            label = strings.totalSessionsLabel.uppercase(),
            modifier = Modifier.weight(1f)
        )
        StatItem(
            value = durationFormatted,
            label = strings.totalDurationLabel.uppercase(),
            modifier = Modifier.weight(1f)
        )
        StatItem(
            value = totalVolFormatted,
            label = strings.totalVolumeLabel.uppercase(),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        KumaFitText(
            text = value,
            maxLines = 1,
            minFontSize = 9.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = colors.accentText
            )
        )
        KumaFitText(
            text = label,
            maxLines = 2,
            minFontSize = 7.5.sp,
            preventMidWordBreak = true,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                letterSpacing = 0.sp,
                color = colors.textSecondary
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedDayDetailCard(
    date: LocalDate,
    workouts: List<Workout>,
    scheduledEvents: List<WorkoutScheduleEvent>,
    recurringRoutines: List<RoutineBlueprint> = emptyList(),
    today: LocalDate,
    isToday: Boolean,
    isLb: Boolean,
    unitSuffix: String,
    timeZone: TimeZone,
    strings: AppStrings,
    calculationSettings: CalculationSettings = CalculationSettings(),
    userBodyweightKg: Double? = null,
    onScheduleClick: () -> Unit,
    onEditEvent: (WorkoutScheduleEvent) -> Unit,
    onStartScheduledWorkout: ((eventId: String, routineId: String) -> Unit)?,
    onStartRoutine: ((routine: RoutineBlueprint) -> Unit)? = null
) {
    val colors = LocalKumaColors.current

    val dayOfWeekName = strings.dayNamesFull.getOrElse(date.dayOfWeek.ordinal) { "" }
    val monthName = strings.monthNamesFull.getOrElse(date.monthNumber - 1) { "" }
    val dateHeader = if (date.year == today.year) {
        "$dayOfWeekName, ${date.dayOfMonth} $monthName"
    } else {
        "$dayOfWeekName, ${date.dayOfMonth} $monthName ${date.year}"
    }

    val completedEventIds = workouts.mapNotNull { it.scheduledEventId }.toSet()
    val completedTitlesLower = workouts.map { it.title.trim().lowercase() }.toSet()

    val visibleScheduledEvents = scheduledEvents.filterNot { event ->
        val titleMatches = event.routineTitleSnapshot.trim().lowercase() in completedTitlesLower
        val eventIdMatches = event.id in completedEventIds
        (event.isCompleted || event.isPlanned) && (eventIdMatches || titleMatches)
    }

    val visibleRecurringRoutines = if (visibleScheduledEvents.none { it.isPlanned }) {
        recurringRoutines.filterNot { routine ->
            routine.title.trim().lowercase() in completedTitlesLower ||
                routine.localizedTitle(strings).trim().lowercase() in completedTitlesLower
        }
    } else {
        emptyList()
    }

    val isEmpty = workouts.isEmpty() && visibleScheduledEvents.isEmpty() && visibleRecurringRoutines.isEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Date Header + Today chip + Add Schedule action
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = dateHeader,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (isToday) {
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(colors.accentTint)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        KumaFitText(
                            text = strings.todayLabel,
                            maxLines = 1,
                            minFontSize = 8.sp,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentTextOnTint,
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp)
                    .clickable(onClick = onScheduleClick),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 148.dp)
                        .clip(PillShape)
                        .background(colors.accentTint)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = colors.accentTextOnTint,
                        modifier = Modifier.size(12.dp)
                    )
                    KumaFitText(
                        text = strings.addScheduleWorkout,
                        maxLines = 1,
                        minFontSize = 8.sp,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.accentTextOnTint,
                            fontSize = 10.sp
                        )
                    )
                }
            }
        }

        // Scheduled Events for this date
        if (visibleScheduledEvents.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                visibleScheduledEvents.forEach { event ->
                    val statusColor = when {
                        event.isCompleted -> colors.recoveryFresh
                        event.isCancelled -> colors.textSecondary
                        else -> colors.accentText
                    }
                    val statusText = when {
                        event.isCompleted -> strings.completedStatus
                        event.isCancelled -> strings.cancelledStatus
                        else -> strings.scheduledStatus
                    }

                    val canStartScheduledEvent = event.isPlanned && event.routineId != null && onStartScheduledWorkout != null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .clickable(enabled = canStartScheduledEvent) {
                                if (canStartScheduledEvent) {
                                    onStartScheduledWorkout?.invoke(event.id, event.routineId!!)
                                }
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = event.routineTitleSnapshot,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (event.isCancelled) colors.textSecondary else colors.textPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            FlowRow(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                event.splitTypeSnapshot?.let {
                                    KumaBadge(text = com.bearbones.kumalift.domain.model.localizeSplitCategory(it, strings))
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .background(statusColor.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                event.notes?.let { note ->
                                    Text(
                                        text = "· $note",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.textSecondary,
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (event.isPlanned && event.routineId != null && onStartScheduledWorkout != null) {
                                IconButton(
                                    onClick = { onStartScheduledWorkout(event.id, event.routineId) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = strings.startScheduledWorkout,
                                        tint = colors.accentChart,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onEditEvent(event) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = strings.rescheduleWorkout,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recurring Routines for this day of the week (hidden once matching workout is completed)
        if (visibleRecurringRoutines.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                visibleRecurringRoutines.forEach { routine ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .clickable(enabled = onStartRoutine != null) {
                                onStartRoutine?.invoke(routine)
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = routine.localizedTitle(strings),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            FlowRow(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                routine.splitCategory.takeIf { it.isNotBlank() }?.let {
                                    KumaBadge(text = com.bearbones.kumalift.domain.model.localizeSplitCategory(it, strings))
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .background(colors.accentTint)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = strings.scheduledStatus,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.accentTextOnTint,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                val exerciseCount = routine.effectiveConfigs.size
                                Text(
                                    text = "· ${strings.routineSubtitle(exerciseCount, routine.estimatedDurationMinutes)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (onStartRoutine != null) {
                            IconButton(
                                onClick = { onStartRoutine(routine) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = strings.startScheduledWorkout,
                                    tint = colors.accentChart,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Empty state / Rest Day
        if (isEmpty) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = strings.restDayTitle,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                            fontSize = 10.sp
                        )
                    )
                }
                Text(
                    text = strings.noActivityOnDate,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colors.textSecondary
                    )
                )
            }
        } else if (workouts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                workouts.forEach { w ->
                    val startDt = Instant.fromEpochMilliseconds(w.startTimeEpochMs).toLocalDateTime(timeZone)
                    val hour = startDt.hour.toString().padStart(2, '0')
                    val min = startDt.minute.toString().padStart(2, '0')
                    val startTimeFormatted = "$hour:$min"

                    val durMin = w.durationSeconds / 60
                    val rawVolKg = com.bearbones.kumalift.core.util.VolumeCalculator.calculateWorkoutVolumeKg(
                        workout = w,
                        calcSettings = calculationSettings,
                        userBodyweightKg = userBodyweightKg
                    )
                    val volDisplay = UnitConverters.toDisplayVolume(
                        rawVolKg,
                        if (isLb) WeightUnit.LB else WeightUnit.KG
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = w.title,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                )
                                KumaBadge(text = com.bearbones.kumalift.domain.model.localizeSplitCategory(w.splitType, strings))
                            }

                            Text(
                                text = "$startTimeFormatted · ${durMin} ${strings.minAbbrev} · $volDisplay $unitSuffix · ${w.totalCompletedSets} ${strings.setsAbbrev}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.textSecondary
                                )
                            )

                            if (w.exercises.isNotEmpty()) {
                                Text(
                                    text = w.exercises.joinToString(", ") { it.exercise.name },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.textSecondary.copy(alpha = 0.8f),
                                        fontSize = 10.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = strings.completedStatus,
                            tint = colors.recoveryFresh,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
