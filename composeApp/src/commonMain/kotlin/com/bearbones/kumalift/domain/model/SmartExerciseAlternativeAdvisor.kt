package com.bearbones.kumalift.domain.model

object SmartExerciseAlternativeAdvisor {

    data class ScoredAlternative(
        val exercise: Exercise,
        val score: Int,
        val matchReasonCode: String // "same_pattern", "same_muscle", "secondary_support"
    )

    /**
     * Finds biomechanically viable alternatives for [targetExercise] from [allExercises],
     * optionally filtered by desired [equipmentFilter] or [singleDumbbellOnly].
     */
    fun findAlternatives(
        targetExercise: Exercise,
        allExercises: List<Exercise>,
        equipmentFilter: Equipment? = null,
        limit: Int = 10,
        singleDumbbellOnly: Boolean = false,
        preferDifferentEquipment: Boolean = false,
        matchLoggingType: Boolean = true,
        allowedEquipment: Set<Equipment>? = null
    ): List<ScoredAlternative> {
        val candidates = allExercises.filter { it.id != targetExercise.id }
        val targetIsTimed = targetExercise.isIsometricTimed()

        return candidates
            .filter { candidate ->
                val matchesEquipmentPool = allowedEquipment == null || candidate.equipment in allowedEquipment
                val matchesSpecificFilter = when {
                    singleDumbbellOnly -> candidate.equipment == Equipment.DUMBBELL
                    equipmentFilter != null -> candidate.equipment == equipmentFilter
                    else -> true
                }
                matchesEquipmentPool && matchesSpecificFilter
            }
            .map { candidate ->
                var score = 0
                var reason = "secondary_support"

                // 1. Primary Muscle match (+50)
                if (candidate.primaryMuscle == targetExercise.primaryMuscle) {
                    score += 50
                    reason = "same_muscle"

                    // Sub-muscle match (+20)
                    if (targetExercise.subMuscle.isNotBlank() &&
                        candidate.subMuscle.equals(targetExercise.subMuscle, ignoreCase = true)
                    ) {
                        score += 20
                    }

                    // 2. Movement Type match (Compound vs Isolation: +25)
                    if (candidate.movementType == targetExercise.movementType) {
                        score += 25
                        reason = "same_pattern"
                    }
                } else if (candidate.secondaryMuscles.contains(targetExercise.primaryMuscle)) {
                    score += 25
                } else if (targetExercise.secondaryMuscles.contains(candidate.primaryMuscle)) {
                    score += 20
                }

                // Apply equipment and logging bonuses only when the candidate shares muscle/pattern relevance
                val hasBiomechOverlap = score >= 20
                if (hasBiomechOverlap) {
                    if (candidate.equipment != targetExercise.equipment) {
                        score += if (preferDifferentEquipment && equipmentFilter == null && !singleDumbbellOnly) 15 else 5
                    }

                    // 1 DB filter ranks unilateral / single-dumbbell defaults first without pulling unrelated muscles
                    if (singleDumbbellOnly && candidate.defaultImplementCount() == 1) {
                        score += 25
                    }
                }

                // Match REPS vs TIME logging mode in both directions
                if (matchLoggingType) {
                    val candidateIsTimed = candidate.isIsometricTimed()
                    if (targetIsTimed != candidateIsTimed) {
                        score -= 35
                    } else if (targetIsTimed && hasBiomechOverlap) {
                        score += 30
                    }
                }

                ScoredAlternative(candidate, score, reason)
            }
            .filter { it.score >= 20 }
            .sortedWith(compareByDescending<ScoredAlternative> { it.score }.thenBy { it.exercise.name })
            .take(limit)
    }

    /**
     * Searches the exercise library for manual session-only replacement picks.
     */
    fun searchManualAlternatives(
        targetExercise: Exercise,
        allExercises: List<Exercise>,
        query: String,
        equipmentFilter: Equipment? = null,
        singleDumbbellOnly: Boolean = false,
        limit: Int = 30,
        localizedMuscleLabel: (MuscleGroup) -> String = { it.name },
        localizedEquipmentLabel: (Equipment) -> String = { it.name },
        allowedEquipment: Set<Equipment>? = null
    ): List<Exercise> {
        val trimmedQuery = query.trim().lowercase()
        val targetIsTimed = targetExercise.isIsometricTimed()

        return allExercises
            .asSequence()
            .filter { it.id != targetExercise.id }
            .filter { candidate ->
                val matchesEquipmentPool = allowedEquipment == null || candidate.equipment in allowedEquipment
                val matchesSpecificFilter = when {
                    singleDumbbellOnly -> candidate.equipment == Equipment.DUMBBELL
                    equipmentFilter != null -> candidate.equipment == equipmentFilter
                    else -> true
                }
                matchesEquipmentPool && matchesSpecificFilter
            }
            .filter { candidate ->
                if (trimmedQuery.isEmpty()) return@filter true
                candidate.name.contains(trimmedQuery, ignoreCase = true) ||
                    candidate.subMuscle.contains(trimmedQuery, ignoreCase = true) ||
                    candidate.primaryMuscle.name.contains(trimmedQuery, ignoreCase = true) ||
                    localizedMuscleLabel(candidate.primaryMuscle).contains(trimmedQuery, ignoreCase = true) ||
                    candidate.secondaryMuscleDetails.contains(trimmedQuery, ignoreCase = true) ||
                    candidate.equipment.name.contains(trimmedQuery, ignoreCase = true) ||
                    localizedEquipmentLabel(candidate.equipment).contains(trimmedQuery, ignoreCase = true) ||
                    candidate.equipmentDetail.contains(trimmedQuery, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<Exercise> { it.primaryMuscle == targetExercise.primaryMuscle }
                    .thenByDescending { singleDumbbellOnly && it.defaultImplementCount() == 1 }
                    .thenByDescending { it.isIsometricTimed() == targetIsTimed }
                    .thenBy { it.name.lowercase() }
            )
            .take(limit)
            .toList()
    }
}
