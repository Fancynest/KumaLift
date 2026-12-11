package com.bearbones.kumalift.domain.model

import com.bearbones.kumalift.core.localization.AppStrings
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable

const val DEFAULT_PROGRAM_ID = "program_hypertrophy_default"

@Serializable
data class TrainingProgram(
    val id: String,
    val name: String,
    val description: String = "",
    val category: TrainingGoal = TrainingGoal.HYPERTROPHY,
    val targetDaysPerWeek: Int = 3,
    val activeDays: List<Int> = listOf(1, 3, 5),
    val isDefault: Boolean = false,
    val createdAtEpochMs: Long = 0,
    val presetKey: String? = null,
    val isUserRenamed: Boolean = false
) {
    companion object {
        val DEFAULT_HYPERTROPHY = TrainingProgram(
            id = DEFAULT_PROGRAM_ID,
            name = "Hypertrophy Program",
            description = "",
            category = TrainingGoal.HYPERTROPHY,
            targetDaysPerWeek = 3,
            activeDays = listOf(1, 3, 5),
            isDefault = true,
            createdAtEpochMs = 1700000000000L,
            presetKey = "program_hypertrophy",
            isUserRenamed = false
        )
    }
}

fun TrainingProgram.localizedTitle(s: AppStrings): String {
    if (isUserRenamed || presetKey == null) {
        return name.ifEmpty { s.programHypertrophy }
    }
    return when (presetKey) {
        "program_hypertrophy" -> s.programHypertrophy
        else -> name.ifEmpty { s.programHypertrophy }
    }
}

fun TrainingProgram.localizedDescription(s: AppStrings): String {
    if (isUserRenamed || presetKey == null) {
        return description
    }
    return when (presetKey) {
        "program_hypertrophy" -> s.programHypertrophyDesc
        else -> description
    }
}

internal fun fallbackActiveDaysPrograms(
    programs: List<TrainingProgram>,
    routines: List<RoutineBlueprint>
): List<TrainingProgram> =
    if (routines.any { it.scheduledDays.isNotEmpty() }) emptyList() else programs

fun resolveWeeklyTargetDays(
    programs: List<TrainingProgram>,
    routines: List<RoutineBlueprint>,
    fallbackDaysPerWeek: Int,
    explicitScheduledDaysInWeek: Collection<Int> = emptyList()
): Int {
    val routineDays = routines.flatMap { it.scheduledDays }
    val fallbackProgramDays = fallbackActiveDaysPrograms(programs, routines)
        .flatMap { it.activeDays }
    val uniqueDays = (routineDays + fallbackProgramDays + explicitScheduledDaysInWeek).toSet().size
    return (if (uniqueDays > 0) uniqueDays else fallbackDaysPerWeek).coerceAtLeast(1)
}

data class WeeklyAdherenceSummary(
    val weekStartDate: LocalDate,
    val weekEndDate: LocalDate,
    val startOfWeekMs: Long,
    val endOfWeekMs: Long,
    val thisWeekWorkouts: List<Workout>,
    val completedSessionsCount: Int,
    val completedDaysCount: Int,
    val targetWeeklyDays: Int,
    val adherencePct: Int,
    val progressFraction: Float
)

object WeeklyAdherenceCalculator {
    fun weekStartDateFor(
        date: LocalDate,
        firstDayOfWeek: FirstDayOfWeek
    ): LocalDate {
        val daysSinceWeekStart = when (firstDayOfWeek) {
            FirstDayOfWeek.MONDAY -> date.dayOfWeek.ordinal
            FirstDayOfWeek.SUNDAY -> (date.dayOfWeek.ordinal + 1) % 7
            FirstDayOfWeek.SATURDAY -> (date.dayOfWeek.ordinal + 2) % 7
        }
        return date.minus(DatePeriod(days = daysSinceWeekStart))
    }

    fun calculate(
        completedWorkouts: List<Workout>,
        programs: List<TrainingProgram>,
        routines: List<RoutineBlueprint>,
        scheduledEvents: List<WorkoutScheduleEvent> = emptyList(),
        firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.MONDAY,
        fallbackDaysPerWeek: Int = 3,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): WeeklyAdherenceSummary {
        val nowDt = Instant.fromEpochMilliseconds(nowEpochMs).toLocalDateTime(timeZone)
        val weekStartDate = weekStartDateFor(nowDt.date, firstDayOfWeek)
        val weekEndDate = weekStartDate.plus(DatePeriod(days = 7))
        val startOfWeekMs = weekStartDate.atStartOfDayIn(timeZone).toEpochMilliseconds()
        val endOfWeekMs = weekEndDate.atStartOfDayIn(timeZone).toEpochMilliseconds()

        val thisWeekWorkouts = completedWorkouts.filter {
            it.startTimeEpochMs >= startOfWeekMs && it.startTimeEpochMs < endOfWeekMs
        }
        val completedSessionsCount = thisWeekWorkouts.size
        val completedDaysCount = thisWeekWorkouts.map { w ->
            Instant.fromEpochMilliseconds(w.startTimeEpochMs).toLocalDateTime(timeZone).date
        }.distinct().size

        val explicitEventDays = scheduledEvents.mapNotNull { ev ->
            if (ev.isCancelled) null
            else runCatching { LocalDate.parse(ev.scheduledDate) }.getOrNull()
                ?.takeIf { d -> d >= weekStartDate && d < weekEndDate }
                ?.let { it.dayOfWeek.ordinal + 1 }
        }
        val targetWeeklyDays = resolveWeeklyTargetDays(
            programs = programs,
            routines = routines,
            fallbackDaysPerWeek = fallbackDaysPerWeek,
            explicitScheduledDaysInWeek = explicitEventDays
        ).coerceAtLeast(1)

        val adherencePct = minOf(100, (completedSessionsCount * 100) / targetWeeklyDays)
        val progressFraction = (completedSessionsCount.toFloat() / targetWeeklyDays.toFloat()).coerceIn(0f, 1f)

        return WeeklyAdherenceSummary(
            weekStartDate = weekStartDate,
            weekEndDate = weekEndDate,
            startOfWeekMs = startOfWeekMs,
            endOfWeekMs = endOfWeekMs,
            thisWeekWorkouts = thisWeekWorkouts,
            completedSessionsCount = completedSessionsCount,
            completedDaysCount = completedDaysCount,
            targetWeeklyDays = targetWeeklyDays,
            adherencePct = adherencePct,
            progressFraction = progressFraction
        )
    }
}

