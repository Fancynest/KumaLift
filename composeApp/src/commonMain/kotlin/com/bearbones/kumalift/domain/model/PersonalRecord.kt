package com.bearbones.kumalift.domain.model

import kotlinx.serialization.Serializable

/**
 * Personal record for an exercise measured in per-implement [weightKg] (matches barbell & single-hand
 * dumbbell conventions). For multi-implement equipment (`DUMBBELL`, `KETTLEBELL`), PRs are tracked
 * separately per [implementCount] (`1` vs `2`) so hitting e.g. `15.9 kg (1 DB)` and
 * `15.9 kg (2 DB)` are preserved as distinct PR lines and never silently conflate or overwrite.
 */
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
    val durationSeconds: Int? = null,
    val implementCount: Int = 1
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
