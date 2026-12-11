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
    val reps: Int = 0,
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
        get() = (durationSeconds ?: 0) > 0 || (targetDurationSeconds ?: 0) > 0
    val estimated1RmEpley: Double
        get() = estimated1RmEpley()

    fun estimated1RmEpley(maxReps: Int = 10): Double =
        com.bearbones.kumalift.core.util.OneRepMaxCalculator.calculate(
            weightKg = weightKg,
            reps = reps,
            formula = OneRepMaxFormula.EPLEY,
            maxReps = maxReps
        )

    val volume: Double
        get() = if (isCompleted) weightKg * reps else 0.0
}
