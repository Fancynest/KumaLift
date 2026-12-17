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

    /** True only for free-weight implements plausibly used singly or as a pair (DB / KB). */
    val allowsMultipleImplements: Boolean
        get() = this == DUMBBELL || this == KETTLEBELL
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
enum class ExerciseLoggingType {
    REPS,
    TIME;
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
    val description: String = "",
    val instructionSteps: List<String> = emptyList(),
    val defaultIncrementKg: Double = 2.5,
    val currentPrWeightKg: Double? = null,
    val currentPrReps: Int? = null,
    val lastLoggedDate: String? = null,
    val gifUrl: String? = null,
    val thumbnailUrl: String? = null,
    val attribution: String = "© Gym visual",
    val pinnedNote: String = "",
    val loggingType: ExerciseLoggingType = ExerciseLoggingType.REPS,
    val isIsometric: Boolean = false
) {
    /**
     * Resolves the effective logging mode from explicit model/persisted configuration
     * or the curated dataset override file (never by runtime name guessing).
     */
    fun effectiveLoggingType(): ExerciseLoggingType = resolveLoggingType(
        exerciseId = id,
        declaredType = loggingType,
        legacyIsIsometric = isIsometric
    )

    /**
     * Returns true for exercises tracked by hold duration ([ExerciseLoggingType.TIME]) instead of reps.
     */
    fun isIsometricTimed(): Boolean = effectiveLoggingType() == ExerciseLoggingType.TIME

    /**
     * True for user-created exercises in the Personal Exercise Library.
     */
    val isCustomExercise: Boolean
        get() = id.startsWith("custom_")

    /**
     * True when the exercise references a user-uploaded custom local image/GIF file rather than a built-in dataset asset.
     */
    val hasLocalCustomMedia: Boolean
        get() {
            val candidate = (gifUrl ?: thumbnailUrl)?.trim().orEmpty()
            if (candidate.isBlank()) return false
            return !candidate.startsWith("videos/") &&
                !candidate.startsWith("images/") &&
                !candidate.startsWith("anim/") &&
                !candidate.startsWith("gifs/")
        }

    fun hasAnimatedCustomMedia(): Boolean {
        val candidate = (gifUrl ?: thumbnailUrl)?.trim()?.lowercase().orEmpty()
        return hasLocalCustomMedia && candidate.endsWith(".gif")
    }

    /**
     * True when the exercise allows switching between 1 or 2 implements per set (DB / KB).
     */
    val allowsMultipleImplements: Boolean
        get() = equipment.allowsMultipleImplements

    /**
     * Resolves pre-fill implement count (1 or 2) from active gym profile limit, explicit per-exercise override,
     * or sensible default.
     * Exercises with [allowsMultipleImplements] == false always resolve to 1.
     * When [profileMaxImplementCount] == 1 (single dumbbell / single kettlebell gym profile), defaults to 1.
     */
    fun defaultImplementCount(
        lastUsedOverride: Int? = null,
        profileMaxImplementCount: Int? = null
    ): Int {
        if (!allowsMultipleImplements) return 1
        val cap = profileMaxImplementCount?.coerceIn(1, 2) ?: 2
        if (cap == 1) return 1
        lastUsedOverride?.let { return it.coerceIn(1, 2) }
        return resolveDefaultImplementCount(name = name, equipment = equipment)
    }

    companion object {
        // ponytail: name heuristic for initial pre-fill; per-exercise user override wins and future equipment-profile counts can plug in here.
        private val SINGLE_DUMBBELL_MARKERS = listOf(
            "one arm",
            "one-arm",
            "single arm",
            "single-arm",
            "one hand",
            "one-hand",
            "single hand",
            "single-hand",
            "single extension",
            "concentration curl",
            "goblet",
            "suitcase",
            "pullover",
            "side bend",
            "wood chop",
            "woodchop",
            "turkish get up",
            "contralateral",
            "on a dumbbell"
        )

        private val DUAL_KETTLEBELL_MARKERS = listOf(
            "double",
            "two arm",
            "two-arm",
            "seesaw",
            "alternating"
        )

        fun resolveDefaultImplementCount(name: String, equipment: Equipment): Int {
            if (!equipment.allowsMultipleImplements) return 1
            val normalized = name.trim().lowercase()
            return when (equipment) {
                Equipment.DUMBBELL -> {
                    if (SINGLE_DUMBBELL_MARKERS.any { normalized.contains(it) }) 1 else 2
                }
                Equipment.KETTLEBELL -> {
                    if (DUAL_KETTLEBELL_MARKERS.any { normalized.contains(it) }) 2 else 1
                }
                else -> 1
            }
        }

        fun resolveLoggingType(
            exerciseId: String,
            declaredType: ExerciseLoggingType = ExerciseLoggingType.REPS,
            legacyIsIsometric: Boolean = false
        ): ExerciseLoggingType {
            if (declaredType == ExerciseLoggingType.TIME || legacyIsIsometric) {
                return ExerciseLoggingType.TIME
            }
            return com.bearbones.kumalift.data.local.ExerciseDataset.getLoggingTypeOverride(exerciseId)
        }
    }
    fun getEffectiveSteps(
        s: com.bearbones.kumalift.core.localization.AppStrings? = null,
        defaultSteps: List<String> = emptyList()
    ): List<String> {
        if (isCustomExercise) {
            if (instructionSteps.isNotEmpty()) return instructionSteps
            if (instructions.isNotBlank()) {
                val lines = instructions.split("\n").map { it.trim().removePrefix("-").trim() }.filter { it.isNotBlank() }
                if (lines.size > 1) return lines
                val sentences = instructions.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotBlank() }
                return if (sentences.isNotEmpty()) sentences else listOf(instructions.trim())
            }
            return emptyList()
        }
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
