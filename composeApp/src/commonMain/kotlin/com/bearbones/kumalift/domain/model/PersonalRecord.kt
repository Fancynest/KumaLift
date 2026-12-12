package com.bearbones.kumalift.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PersonalRecord(
    val exerciseId: String,
    val exerciseName: String,
    val weightKg: Double,
    val reps: Int,
    val estimated1RmKg: Double,
    val dateAchieved: String,
    val deltaWeightKg: Double = 0.0,
    val prTier: String = "3RM PR",
    val dateAchievedEpochMs: Long = 0L,
    val sourceSetId: String? = null,
    val durationSeconds: Int? = null
) {
    val isTimedPr: Boolean
        get() = (durationSeconds ?: 0) > 0

    val isBodyweightRepsPr: Boolean
        get() = !isTimedPr && weightKg <= 0.0 && reps > 0

    companion object {
        const val TIER_MAX_HOLD = "Max Hold"
        const val TIER_LEGACY_DURATION = "Duration PR"

        fun isTimedPrTier(prTier: String): Boolean =
            prTier == TIER_MAX_HOLD || prTier == TIER_LEGACY_DURATION
    }
}
