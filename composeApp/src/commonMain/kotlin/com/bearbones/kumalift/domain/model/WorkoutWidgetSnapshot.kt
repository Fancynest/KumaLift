package com.bearbones.kumalift.domain.model

import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.formatPrImplementSuffix
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class TodayWidgetPlan(
    val routine: RoutineBlueprint?,
    val scheduledEventId: String?,
    val displayTitle: String?
)

data class WidgetDayStatus(
    val dayLetter: String,
    val isCompleted: Boolean,
    val isToday: Boolean
)

sealed interface WorkoutWidgetSnapshot {
    data class Idle(
        val weeklyCompletedWorkouts: Int,
        val weeklyTargetWorkouts: Int,
        val weeklyProgressFraction: Float,
        val weeklyDays: List<WidgetDayStatus>,
        val todayPlanTitle: String?,
        val todayRoutineId: String?,
        val todayScheduledEventId: String?,
        val isRestDay: Boolean,
        val latestPrExerciseName: String?,
        val latestPrDetailText: String?
    ) : WorkoutWidgetSnapshot

    data class Active(
        val workoutId: String,
        val workoutTitle: String,
        val currentExerciseName: String?,
        val completedSets: Int,
        val totalSets: Int,
        val setProgressFraction: Float,
        val elapsedMs: Long,
        val isPaused: Boolean,
        val isRestTimerActive: Boolean,
        val restRemainingSeconds: Int
    ) : WorkoutWidgetSnapshot
}

object WorkoutWidgetSnapshotCalculator {

    fun resolveTodayPlan(
        programs: List<TrainingProgram>,
        routines: List<RoutineBlueprint>,
        scheduledEvents: List<WorkoutScheduleEvent>,
        strings: AppStrings,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): TodayWidgetPlan {
        val nowDt = Instant.fromEpochMilliseconds(nowEpochMs).toLocalDateTime(timeZone)
        val todayIso = nowDt.date.toString()
        val plannedEvent = scheduledEvents.firstOrNull { ev ->
            ev.isPlanned && ev.scheduledDate == todayIso
        }
        if (plannedEvent != null) {
            val matchedRoutine = plannedEvent.routineId?.let { rid ->
                routines.firstOrNull { it.id == rid }
            } ?: routines.firstOrNull {
                it.localizedTitle(strings).equals(plannedEvent.routineTitleSnapshot, ignoreCase = true) ||
                    it.title.equals(plannedEvent.routineTitleSnapshot, ignoreCase = true)
            }
            val title = matchedRoutine?.localizedTitle(strings)
                ?: plannedEvent.routineTitleSnapshot.takeIf { it.isNotBlank() }
            return TodayWidgetPlan(
                routine = matchedRoutine,
                scheduledEventId = plannedEvent.id,
                displayTitle = title
            )
        }

        val todayDayOfWeek = nowDt.dayOfWeek.ordinal + 1
        val scheduledRoutine = routines.firstOrNull { it.scheduledDays.contains(todayDayOfWeek) }
        if (scheduledRoutine != null) {
            return TodayWidgetPlan(
                routine = scheduledRoutine,
                scheduledEventId = null,
                displayTitle = scheduledRoutine.localizedTitle(strings)
            )
        }

        val matchingProgram = fallbackActiveDaysPrograms(programs, routines)
            .firstOrNull { it.activeDays.contains(todayDayOfWeek) }
        if (matchingProgram != null) {
            val programRoutines = routines.filter { it.programId == matchingProgram.id }
            val fallbackRoutine = programRoutines.firstOrNull { it.scheduledDays.isEmpty() }
            if (fallbackRoutine != null || programRoutines.isEmpty()) {
                return TodayWidgetPlan(
                    routine = fallbackRoutine,
                    scheduledEventId = null,
                    displayTitle = fallbackRoutine?.localizedTitle(strings)
                        ?: matchingProgram.localizedTitle(strings)
                )
            }
        }

        return TodayWidgetPlan(routine = null, scheduledEventId = null, displayTitle = null)
    }

    fun calculate(
        activeWorkout: Workout?,
        completedWorkouts: List<Workout>,
        personalRecords: List<PersonalRecord>,
        programs: List<TrainingProgram>,
        routines: List<RoutineBlueprint>,
        scheduledEvents: List<WorkoutScheduleEvent>,
        settings: UserSettings,
        strings: AppStrings,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        isRestTimerActive: Boolean = false,
        restRemainingSeconds: Int = 0,
        exerciseEquipmentLookup: (String) -> Equipment? = { null }
    ): WorkoutWidgetSnapshot {
        if (activeWorkout != null) {
            val prioritizedExercises = activeWorkout.exercises.filterNot { it.isDeferred } +
                activeWorkout.exercises.filter { it.isDeferred }
            val currentExercise = prioritizedExercises.firstOrNull { ex ->
                ex.sets.any { !it.isCompleted }
            } ?: prioritizedExercises.lastOrNull()
            val completedSets = activeWorkout.totalCompletedSets
            val totalSets = activeWorkout.totalSets
            val referenceNow = if (activeWorkout.isPaused && activeWorkout.pausedAtEpochMs != null) {
                activeWorkout.pausedAtEpochMs
            } else {
                nowEpochMs
            }
            val elapsedMs = if (activeWorkout.startTimeEpochMs > 0L) {
                maxOf(0L, referenceNow - activeWorkout.startTimeEpochMs - activeWorkout.totalPausedDurationMs)
            } else {
                maxOf(0L, activeWorkout.durationSeconds * 1000L)
            }
            return WorkoutWidgetSnapshot.Active(
                workoutId = activeWorkout.id,
                workoutTitle = activeWorkout.title.ifBlank { strings.freestyleWorkoutName },
                currentExerciseName = currentExercise?.exercise?.name,
                completedSets = completedSets,
                totalSets = totalSets,
                setProgressFraction = if (totalSets > 0) (completedSets.toFloat() / totalSets).coerceIn(0f, 1f) else 0f,
                elapsedMs = elapsedMs,
                isPaused = activeWorkout.isPaused,
                isRestTimerActive = isRestTimerActive && restRemainingSeconds > 0,
                restRemainingSeconds = restRemainingSeconds.coerceAtLeast(0)
            )
        }

        val nowDt = Instant.fromEpochMilliseconds(nowEpochMs).toLocalDateTime(timeZone)
        val weekSummary = WeeklyAdherenceCalculator.calculate(
            completedWorkouts = completedWorkouts,
            programs = programs,
            routines = routines,
            scheduledEvents = scheduledEvents,
            firstDayOfWeek = settings.units.firstDayOfWeek,
            fallbackDaysPerWeek = settings.profile.trainingDaysPerWeek,
            nowEpochMs = nowEpochMs,
            timeZone = timeZone
        )
        val thisWeekWorkouts = weekSummary.thisWeekWorkouts
        val thisWeekCompleted = weekSummary.completedDaysCount
        val targetWeeklyDays = weekSummary.targetWeeklyDays
        val dayIndices = when (settings.units.firstDayOfWeek) {
            FirstDayOfWeek.MONDAY -> listOf(1, 2, 3, 4, 5, 6, 7)
            FirstDayOfWeek.SUNDAY -> listOf(7, 1, 2, 3, 4, 5, 6)
            FirstDayOfWeek.SATURDAY -> listOf(6, 7, 1, 2, 3, 4, 5)
        }
        val dayLabels = when (settings.units.firstDayOfWeek) {
            FirstDayOfWeek.MONDAY -> strings.daysMondayStart
            FirstDayOfWeek.SUNDAY -> strings.daysSundayStart
            FirstDayOfWeek.SATURDAY -> strings.daysSaturdayStart
        }
        val todayDayOfWeek = nowDt.dayOfWeek.ordinal + 1
        val weeklyDays = dayIndices.mapIndexed { idx, dayNum ->
            val done = thisWeekWorkouts.any { w ->
                val wDt = Instant.fromEpochMilliseconds(w.startTimeEpochMs).toLocalDateTime(timeZone)
                (wDt.dayOfWeek.ordinal + 1) == dayNum
            }
            WidgetDayStatus(
                dayLetter = dayLabels.getOrElse(idx) { "" },
                isCompleted = done,
                isToday = dayNum == todayDayOfWeek
            )
        }

        val todayPlan = resolveTodayPlan(
            programs = programs,
            routines = routines,
            scheduledEvents = scheduledEvents,
            strings = strings,
            nowEpochMs = nowEpochMs,
            timeZone = timeZone
        )

        val latestPr = personalRecords
            .filter { it.weightKg > 0.0 || it.reps > 0 || (it.durationSeconds ?: 0) > 0 }
            .maxWithOrNull(
                compareBy<PersonalRecord>(
                    { it.dateAchievedEpochMs },
                    { it.estimated1RmKg },
                    { it.durationSeconds ?: 0 },
                    { it.reps }
                )
            )

        val weightUnit = settings.units.weightUnit
        val language = settings.appearance.language
        val unitLabel = if (weightUnit == WeightUnit.LB) strings.unitLb else strings.unitKg
        val prDetail = latestPr?.let { pr ->
            val implSuffix = formatPrImplementSuffix(
                equipment = exerciseEquipmentLookup(pr.exerciseId),
                implementCount = pr.implementCount,
                strings = strings,
                fallbackExerciseName = pr.exerciseName
            )
            if (pr.isTimedPr) {
                val durText = strings.secondsShort(pr.durationSeconds ?: 0)
                if (pr.weightKg > 0.0) {
                    val displayWeight = UnitConverters.toDisplayWeight(pr.weightKg, weightUnit)
                    val formattedWeight = NumberFormatUtils.formatDecimal(
                        value = displayWeight,
                        language = language,
                        decimals = 1,
                        trimTrailingZeros = true
                    )
                    "$formattedWeight $unitLabel$implSuffix · $durText"
                } else durText
            } else if (pr.weightKg > 0.0) {
                val displayWeight = UnitConverters.toDisplayWeight(pr.weightKg, weightUnit)
                val formattedWeight = NumberFormatUtils.formatDecimal(
                    value = displayWeight,
                    language = language,
                    decimals = 1,
                    trimTrailingZeros = true
                )
                if (pr.reps > 0) "$formattedWeight $unitLabel$implSuffix × ${pr.reps}" else "$formattedWeight $unitLabel$implSuffix"
            } else {
                "${pr.reps} ${strings.repsAbbrev}"
            }
        }

        return WorkoutWidgetSnapshot.Idle(
            weeklyCompletedWorkouts = thisWeekCompleted,
            weeklyTargetWorkouts = targetWeeklyDays,
            weeklyProgressFraction = (thisWeekCompleted.toFloat() / targetWeeklyDays).coerceIn(0f, 1f),
            weeklyDays = weeklyDays,
            todayPlanTitle = todayPlan.displayTitle,
            todayRoutineId = todayPlan.routine?.id,
            todayScheduledEventId = todayPlan.scheduledEventId,
            isRestDay = todayPlan.displayTitle == null,
            latestPrExerciseName = latestPr?.exerciseName,
            latestPrDetailText = prDetail
        )
    }
}
