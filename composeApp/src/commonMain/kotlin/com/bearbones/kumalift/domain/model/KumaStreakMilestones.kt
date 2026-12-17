package com.bearbones.kumalift.domain.model

import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.formatPrImplementSuffix
import com.bearbones.kumalift.core.util.NumberFormatUtils
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

object KumaStreakMilestones {
    val THRESHOLDS: List<Int> = listOf(7, 30, 60, 100)

    fun computeConsecutiveDayStreak(
        workouts: List<Workout>,
        referenceDate: LocalDate,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): Int {
        if (workouts.isEmpty()) return 0
        val activeDates = workouts
            .map { w ->
                val epoch = w.endTimeEpochMs ?: w.startTimeEpochMs
                Instant.fromEpochMilliseconds(epoch).toLocalDateTime(timeZone).date
            }
            .toSet()

        val yesterday = referenceDate.minus(DatePeriod(days = 1))
        var cursor = when {
            referenceDate in activeDates -> referenceDate
            yesterday in activeDates -> yesterday
            else -> return 0
        }

        var streak = 0
        while (cursor in activeDates) {
            streak++
            cursor = cursor.minus(DatePeriod(days = 1))
        }
        return streak
    }

    fun detectNewStreakMilestone(
        previousWorkouts: List<Workout>,
        finishedWorkout: Workout,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): Int? {
        val finishedEpoch = finishedWorkout.endTimeEpochMs ?: finishedWorkout.startTimeEpochMs
        val referenceDate = Instant.fromEpochMilliseconds(finishedEpoch).toLocalDateTime(timeZone).date
        val previousStreak = computeConsecutiveDayStreak(
            workouts = previousWorkouts,
            referenceDate = referenceDate,
            timeZone = timeZone
        )
        val newStreak = computeConsecutiveDayStreak(
            workouts = previousWorkouts + finishedWorkout,
            referenceDate = referenceDate,
            timeZone = timeZone
        )
        return THRESHOLDS.lastOrNull { threshold ->
            previousStreak < threshold && newStreak >= threshold
        }
    }

    fun formatPrCelebrationDetail(
        set: SetLog,
        exercise: Exercise,
        strings: AppStrings,
        weightUnit: WeightUnit,
        language: AppLanguage
    ): String {
        val durSec = set.durationSeconds
        val implSuffix = formatPrImplementSuffix(
            equipment = exercise.equipment,
            implementCount = set.implementCount,
            strings = strings,
            fallbackExerciseName = exercise.name
        )
        return when {
            exercise.isIsometricTimed() || (durSec != null && durSec > 0) -> {
                val base = strings.celebrationPrDurationDetail(durSec ?: 0)
                if (set.weightKg > 0.0) {
                    val weightText = NumberFormatUtils.formatWeight(set.weightKg, weightUnit, language)
                    "$base ($weightText$implSuffix)"
                } else {
                    base
                }
            }

            set.weightKg <= 0.0 -> {
                strings.celebrationPrBodyweightDetail(set.reps ?: 0)
            }

            else -> {
                val weightText = NumberFormatUtils.formatWeight(set.weightKg, weightUnit, language)
                val base = strings.celebrationPrWeightedDetail(weightText, set.reps ?: 0)
                if (implSuffix.isNotEmpty()) "$base$implSuffix" else base
            }
        }
    }
}
