package com.bearbones.kumalift.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class MuscleGroup {
    CHEST,
    BACK,
    LEGS,
    SHOULDERS,
    ARMS,
    CORE,
    CARDIO,
    NECK,
    FULL_BODY;
}

@Serializable
enum class Equipment(val code: String) {
    BARBELL("BB"),
    DUMBBELL("DB"),
    CABLE("CB"),
    BODYWEIGHT("BW"),
    MACHINE("MC"),
    SMITH_MACHINE("SM"),
    BAND("BD"),
    KETTLEBELL("KB"),
    OTHER("OT");
}

@Serializable
enum class MovementType {
    COMPOUND,
    ISOLATION;
}

@Serializable
enum class ExperienceLevel {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED;
}

@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val primaryMuscle: MuscleGroup,
    val subMuscle: String = "",
    val secondaryMuscles: List<MuscleGroup> = emptyList(),
    val secondaryMuscleDetails: String = "",
    val equipment: Equipment,
    val equipmentDetail: String = "",
    val movementType: MovementType = MovementType.COMPOUND,
    val level: ExperienceLevel = ExperienceLevel.BEGINNER,
    val instructions: String = "",
    val instructionSteps: List<String> = emptyList(),
    val defaultIncrementKg: Double = 2.5,
    val currentPrWeightKg: Double? = null,
    val currentPrReps: Int? = null,
    val lastLoggedDate: String? = null,
    val gifUrl: String? = null,
    val thumbnailUrl: String? = null,
    val attribution: String = "© Gym visual",
    val pinnedNote: String = "",
    val isIsometric: Boolean = false
) {
    /**
     * Returns true for static isometric hold exercises tracked by seconds (`SEC`) instead of reps.
     */
    fun isIsometricTimed(): Boolean = resolveIsometricFlag(id, name, isIsometric)

    companion object {
        val ISOMETRIC_BUILTIN_IDS: Set<String> = setOf(
            "0020", // Balance Board
            "0705", // Side Bridge V. 2
            "1297", // Isometric Chest Squeeze
            "1362", // Sphinx
            "2135", // Weighted Front Plank
            "3296", // Front Lever
            "3297", // Back Lever
            "3298", // Straddle Planche
            "3299", // Full Planche
            "3300", // Lean Planche
            "3301", // Frog Planche
            "3303", // Flag
            "3314", // Straddle Maltese
            "3315", // Full Maltese
            "3419", // L-sit On Floor
            "3544", // Bodyweight Incline Side Plank
            "3665"  // Power Point Plank
        )

        private val ISOMETRIC_NAME_REGEX = Regex(
            """(?i)\b(plank|wall\s*sit|dead\s*hang|l-?sit|hollow(\s+body)?\s+hold|isometric|hold)\b"""
        )
        private val DYNAMIC_HOLD_EXCLUSION_REGEX = Regex(
            """(?i)\b(twist|tap|lift|raise|push-?up|adduction|abduction|fly|wipers|reps|clean|press|curl|row|stretch|pulldown)\b"""
        )

        fun looksLikeIsometricHoldName(name: String): Boolean {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return false
            if (trimmed.startsWith("Lever ", ignoreCase = true)) return false
            return ISOMETRIC_NAME_REGEX.containsMatchIn(trimmed) &&
                !DYNAMIC_HOLD_EXCLUSION_REGEX.containsMatchIn(trimmed)
        }

        fun resolveIsometricFlag(
            exerciseId: String,
            exerciseName: String,
            persistedFlag: Boolean = false
        ): Boolean {
            if (persistedFlag) return true
            if (exerciseId in ISOMETRIC_BUILTIN_IDS) return true
            // Auto-detect isometric hold names for custom or uncataloged exercises without overriding curated built-in reps exercises
            return (exerciseId.startsWith("custom_") || exerciseId.isBlank()) &&
                looksLikeIsometricHoldName(exerciseName)
        }
    }
    fun getEffectiveSteps(
        s: com.bearbones.kumalift.core.localization.AppStrings? = null,
        defaultSteps: List<String> = emptyList()
    ): List<String> {
        if (s != null) {
            val localized = com.bearbones.kumalift.data.local.ExerciseDataset.getLocalizedSteps(id, s)
            if (!localized.isNullOrEmpty()) return localized
        }
        if (instructionSteps.isNotEmpty()) return instructionSteps
        if (instructions.isBlank()) {
            if (defaultSteps.isNotEmpty()) return defaultSteps
            if (s != null) {
                return listOf(s.defaultStep1, s.defaultStep2, s.defaultStep3, s.defaultStep4)
            }
            return listOf(
                "Posisikan tubuh dengan stabil dan nyaman.",
                "Lakukan gerakan secara terkontrol dengan menjaga postur yang benar.",
                "Rasakan kontraksi otot target pada puncak gerakan.",
                "Kembali perlahan ke posisi awal sambil mengatur pernapasan."
            )
        }
        val lines = instructions.split("\n").map { it.trim().removePrefix("-").trim() }.filter { it.isNotBlank() }
        if (lines.size > 1) return lines
        val sentences = instructions.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotBlank() }
        return if (sentences.isNotEmpty()) sentences else listOf(instructions)
    }
}
