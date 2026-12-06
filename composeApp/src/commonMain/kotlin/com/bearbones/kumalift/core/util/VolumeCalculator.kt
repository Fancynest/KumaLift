package com.bearbones.kumalift.core.util

import com.bearbones.kumalift.domain.model.BodyweightVolumeMode
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.Workout
import kotlin.math.roundToInt

object VolumeCalculator {

    fun calculateTotalVolumeKg(workout: Workout): Double {
        return workout.totalVolumeKg
    }

    private fun effectiveSetVolumeKg(
        equipment: Equipment,
        setWeightKg: Double,
        reps: Int,
        calcSettings: CalculationSettings,
        userBodyweightKg: Double?
    ): Double {
        if (!setWeightKg.isFinite() || setWeightKg < 0.0 || reps <= 0) return 0.0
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
            we.sets.filter { it.isCompleted }.sumOf { set ->
                val included = when (set.setType) {
                    SetType.WARMUP -> calcSettings.includeWarmupInVolume
                    SetType.DROP -> calcSettings.includeDropSetsInVolume
                    SetType.FAILURE -> calcSettings.includeFailureSetsInVolume
                    SetType.NORMAL -> true
                }
                if (!included) 0.0 else effectiveSetVolumeKg(we.exercise.equipment, set.weightKg, set.reps, calcSettings, userBodyweightKg)
            }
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
            val volume = workoutExercise.sets.filter { it.isCompleted }.sumOf { set ->
                val included = when (set.setType) {
                    SetType.WARMUP -> calcSettings.includeWarmupInVolume
                    SetType.DROP -> calcSettings.includeDropSetsInVolume
                    SetType.FAILURE -> calcSettings.includeFailureSetsInVolume
                    SetType.NORMAL -> true
                }
                if (!included) 0.0 else effectiveSetVolumeKg(workoutExercise.exercise.equipment, set.weightKg, set.reps, calcSettings, userBodyweightKg)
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
