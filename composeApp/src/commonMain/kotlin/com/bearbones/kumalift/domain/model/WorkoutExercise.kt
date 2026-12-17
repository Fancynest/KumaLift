package com.bearbones.kumalift.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class WorkoutExercise(
    val id: String,
    val exercise: Exercise,
    val sets: List<SetLog> = emptyList(),
    val notes: String = "",
    val restTimerSeconds: Int = 90,
    val supersetGroupId: String? = null,
    val isDeferred: Boolean = false,
    val replacedFromExercise: Exercise? = null,
    val replacedFromSets: List<SetLog>? = null
) {
    val completedSetsCount: Int
        get() = sets.count { it.isCompleted }

    val totalSetsCount: Int
        get() = sets.size

    val totalVolumeKg: Double
        get() = sets
            .filter { it.isCompleted && !it.isTimedSet && it.setType != SetType.WARMUP }
            .sumOf {
                com.bearbones.kumalift.core.util.VolumeCalculator.effectiveSetVolumeKg(
                    set = it,
                    equipment = exercise.equipment,
                    calcSettings = CalculationSettings(),
                    userBodyweightKg = null
                )
            }

    val topSet: SetLog?
        get() = sets.filter { it.isCompleted && it.setType != SetType.WARMUP }
            .maxWithOrNull(compareBy({ it.weightKg }, { it.implementCount }, { it.durationSeconds ?: 0 }, { it.reps ?: 0 }))
}
