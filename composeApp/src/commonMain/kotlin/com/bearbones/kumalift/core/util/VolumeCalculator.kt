package com.bearbones.kumalift.core.util

import com.bearbones.kumalift.domain.model.BodyweightVolumeMode
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.FirstDayOfWeek
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.WeeklyAdherenceCalculator
import com.bearbones.kumalift.domain.model.Workout
import kotlin.math.roundToInt
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

data class WeeklyVolumeBucket(
    val weekStartDate: LocalDate,
    val weekStartEpochMs: Long,
    val sessionCount: Int,
    val totalVolumeKg: Double
)

object VolumeCalculator {

    fun calculateTotalVolumeKg(
        workout: Workout,
        calcSettings: CalculationSettings = CalculationSettings(),
        userBodyweightKg: Double? = null
    ): Double {
        return calculateWorkoutVolumeKg(workout, calcSettings, userBodyweightKg)
    }

    fun isSetIncluded(setType: SetType, calcSettings: CalculationSettings): Boolean = when (setType) {
        SetType.WARMUP -> calcSettings.includeWarmupInVolume
        SetType.DROP -> calcSettings.includeDropSetsInVolume
        SetType.FAILURE -> calcSettings.includeFailureSetsInVolume
        SetType.NORMAL -> true
    }

    fun effectiveSetVolumeKg(
        equipment: Equipment,
        setWeightKg: Double,
        reps: Int?,
        calcSettings: CalculationSettings,
        userBodyweightKg: Double?
    ): Double {
        if (!setWeightKg.isFinite() || setWeightKg < 0.0 || reps == null || reps <= 0) return 0.0
        val useBodyweight = equipment == Equipment.BODYWEIGHT &&
            calcSettings.bodyweightVolumeMode == BodyweightVolumeMode.BODYWEIGHT_PLUS_ADDED &&
            userBodyweightKg != null &&
            userBodyweightKg.isFinite() &&
            userBodyweightKg > 0.0
        val effectiveWeight = if (useBodyweight) userBodyweightKg!! + setWeightKg else setWeightKg
        return effectiveWeight * reps
    }

    /**
     * Calculates volume with respect to user's calculation settings
     * (warm-up inclusion, drop set inclusion, bodyweight volume mode).
     */
    fun calculateWorkoutVolumeKg(
        workout: Workout,
        calcSettings: CalculationSettings = CalculationSettings(),
        userBodyweightKg: Double? = null
    ): Double {
        return workout.exercises.sumOf { we ->
            we.sets.filter { it.isCompleted && !it.isTimedSet }.sumOf { set ->
                if (!isSetIncluded(set.setType, calcSettings)) 0.0
                else effectiveSetVolumeKg(we.exercise.equipment, set.weightKg, set.reps, calcSettings, userBodyweightKg)
            }
        }
    }

    /**
     * Aggregates workouts into chronological calendar-week tonnage buckets aligned to [firstDayOfWeek].
     */
    fun aggregateWeeklyVolumeBuckets(
        workouts: List<Workout>,
        calcSettings: CalculationSettings = CalculationSettings(),
        userBodyweightKg: Double? = null,
        firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.MONDAY,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): List<WeeklyVolumeBucket> {
        if (workouts.isEmpty()) return emptyList()
        return workouts
            .filter { it.startTimeEpochMs > 0L }
            .groupBy { w ->
                val date = Instant.fromEpochMilliseconds(w.startTimeEpochMs).toLocalDateTime(timeZone).date
                WeeklyAdherenceCalculator.weekStartDateFor(date, firstDayOfWeek)
            }
            .entries
            .sortedBy { it.key }
            .map { (weekStart, weekWorkouts) ->
                WeeklyVolumeBucket(
                    weekStartDate = weekStart,
                    weekStartEpochMs = weekStart.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                    sessionCount = weekWorkouts.size,
                    totalVolumeKg = weekWorkouts.sumOf {
                        calculateWorkoutVolumeKg(it, calcSettings, userBodyweightKg)
                    }
                )
            }
    }

    /**
     * Calculates volume breakdown by MuscleGroup in percentage.
     */
    fun calculateMuscleDistribution(
        workout: Workout,
        calcSettings: CalculationSettings = CalculationSettings(),
        userBodyweightKg: Double? = null
    ): Map<MuscleGroup, Float> {
        val distribution = mutableMapOf<MuscleGroup, Double>()
        var grandTotal = 0.0

        for (workoutExercise in workout.exercises) {
            val volume = workoutExercise.sets.filter { it.isCompleted && !it.isTimedSet }.sumOf { set ->
                if (!isSetIncluded(set.setType, calcSettings)) 0.0
                else effectiveSetVolumeKg(workoutExercise.exercise.equipment, set.weightKg, set.reps, calcSettings, userBodyweightKg)
            }
            if (volume > 0) {
                val primary = workoutExercise.exercise.primaryMuscle
                distribution[primary] = (distribution[primary] ?: 0.0) + volume
                grandTotal += volume
            }
        }

        if (grandTotal == 0.0) return emptyMap()

        return distribution.mapValues { (_, volume) ->
            ((volume / grandTotal) * 100.0).toFloat()
        }
    }

    fun formatWeight(weightKg: Double): String {
        val safe = if (weightKg.isFinite()) weightKg else 0.0
        val rounded = ((safe * 10.0).roundToInt() / 10.0).let { if (it == 0.0) 0.0 else it }
        return if (rounded % 1.0 == 0.0) {
            "${rounded.toInt()} kg"
        } else {
            "$rounded kg"
        }
    }
}
