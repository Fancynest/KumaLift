package com.bearbones.kumalift.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class SetType(val shortCode: String) {
    WARMUP("W"),
    NORMAL(""),
    DROP("D"),
    FAILURE("F")
}

@Serializable
data class SetLog(
    val id: String,
    val setNumber: Int,
    val setType: SetType = SetType.NORMAL,
    val weightKg: Double = 0.0,
    val reps: Int? = null,
    val rpe: Double? = null,
    val isCompleted: Boolean = false,
    val previousWeightKg: Double? = null,
    val previousReps: Int? = null,
    val targetWeightKg: Double? = null,
    val targetReps: Int? = null,
    val heartRateBpm: Int? = null,
    val isPr: Boolean = false,
    val restTimerSeconds: Int? = null,
    val durationSeconds: Int? = null,
    val targetDurationSeconds: Int? = null,
    val previousDurationSeconds: Int? = null
) {
    val isTimedSet: Boolean
        get() = durationSeconds != null || targetDurationSeconds != null

    /** Enforces that reps and durationSeconds are mutually exclusive metrics on a set. */
    val hasValidMetricInvariant: Boolean
        get() = (reps != null) xor (durationSeconds != null)

    val estimated1RmEpley: Double
        get() = estimated1RmEpley()

    fun estimated1RmEpley(maxReps: Int = 10): Double {
        val repCount = reps ?: return 0.0
        return com.bearbones.kumalift.core.util.OneRepMaxCalculator.calculate(
            weightKg = weightKg,
            reps = repCount,
            formula = OneRepMaxFormula.EPLEY,
            maxReps = maxReps
        )
    }

    val volume: Double
        get() {
            if (!isCompleted || isTimedSet) return 0.0
            val repCount = reps ?: return 0.0
            return if (repCount > 0) weightKg * repCount else 0.0
        }
}
