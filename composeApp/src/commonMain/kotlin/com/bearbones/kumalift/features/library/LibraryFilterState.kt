package com.bearbones.kumalift.features.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.bearbones.kumalift.core.localization.EnStrings
import com.bearbones.kumalift.core.localization.IdStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup

/**
 * Single source of truth for all exercise catalog filters (Requirement 9.A).
 *
 * Implements:
 * - Single state holder for query, muscle, equipment, and movement type.
 * - Robust Saver compatible with enums and nullable enums (Requirement 9.D).
 * - Safe fallback for unrecognized or deprecated enum strings to prevent crashes.
 */
class LibraryFilterState(
    initialSearchQuery: String = "",
    initialMuscle: MuscleGroup? = null,
    initialEquipment: Equipment? = null,
    initialMovementType: MovementType? = null,
    initialOnlyCustom: Boolean = false,
    initialOnlyMyGym: Boolean = false
) {
    var searchQuery: String by mutableStateOf(initialSearchQuery)
    var selectedMuscle: MuscleGroup? by mutableStateOf(initialMuscle)
    var selectedEquipment: Equipment? by mutableStateOf(initialEquipment)
    var selectedMovementType: MovementType? by mutableStateOf(initialMovementType)
    var onlyCustom: Boolean by mutableStateOf(initialOnlyCustom)
    var onlyMyGym: Boolean by mutableStateOf(initialOnlyMyGym)

    val isActive: Boolean
        get() = searchQuery.isNotBlank() ||
            selectedMuscle != null ||
            selectedEquipment != null ||
            selectedMovementType != null ||
            onlyCustom ||
            onlyMyGym

    fun reset() {
        searchQuery = ""
        selectedMuscle = null
        selectedEquipment = null
        selectedMovementType = null
        onlyCustom = false
        onlyMyGym = false
    }

    fun matches(
        exercise: Exercise,
        availableEquipment: Set<Equipment>? = null
    ): Boolean {
        val query = searchQuery.trim()
        val matchesQuery = query.isBlank() ||
            exercise.name.contains(query, ignoreCase = true) ||
            exercise.primaryMuscle.label(EnStrings).contains(query, ignoreCase = true) ||
            exercise.primaryMuscle.label(IdStrings).contains(query, ignoreCase = true) ||
            exercise.primaryMuscle.name.contains(query, ignoreCase = true) ||
            exercise.subMuscle.contains(query, ignoreCase = true) ||
            exercise.secondaryMuscleDetails.contains(query, ignoreCase = true) ||
            exercise.equipment.label(EnStrings).contains(query, ignoreCase = true) ||
            exercise.equipment.label(IdStrings).contains(query, ignoreCase = true) ||
            exercise.equipmentDetail.contains(query, ignoreCase = true) ||
            exercise.equipment.code.contains(query, ignoreCase = true) ||
            exercise.description.contains(query, ignoreCase = true) ||
            exercise.movementType.label(EnStrings).contains(query, ignoreCase = true) ||
            exercise.movementType.label(IdStrings).contains(query, ignoreCase = true)

        val matchesMuscle = selectedMuscle == null || exercise.primaryMuscle == selectedMuscle
        val matchesEquipment = selectedEquipment == null || exercise.equipment == selectedEquipment
        val matchesMovementType = selectedMovementType == null || exercise.movementType == selectedMovementType
        val matchesCustom = !onlyCustom || exercise.isCustomExercise
        val matchesMyGym = !onlyMyGym || availableEquipment == null || exercise.equipment in availableEquipment

        return matchesQuery && matchesMuscle && matchesEquipment && matchesMovementType && matchesCustom && matchesMyGym
    }

    companion object {
        val Saver: Saver<LibraryFilterState, Any> = listSaver(
            save = { state ->
                buildList {
                    add(state.searchQuery)
                    add(state.selectedMuscle?.name)
                    add(state.selectedEquipment?.name)
                    add(state.selectedMovementType?.name)
                    if (state.onlyCustom || state.onlyMyGym) {
                        add(state.onlyCustom.toString())
                        if (state.onlyMyGym) add("true")
                    }
                }
            },
            restore = { list ->
                val query = list.getOrNull(0) as? String ?: ""
                val muscleName = list.getOrNull(1) as? String
                val equipmentName = list.getOrNull(2) as? String
                val movementTypeName = list.getOrNull(3) as? String
                val onlyCustomVal = (list.getOrNull(4) as? String)?.toBooleanStrictOrNull() ?: false
                val onlyMyGymVal = (list.getOrNull(5) as? String)?.toBooleanStrictOrNull() ?: false

                // Requirement 9.D: Safely restore enums by name, guarding against missing/deprecated entries
                val muscle = muscleName?.let { name ->
                    runCatching { MuscleGroup.valueOf(name) }.getOrNull()
                }
                val equipment = equipmentName?.let { name ->
                    runCatching { Equipment.valueOf(name) }.getOrNull()
                }
                val movementType = movementTypeName?.let { name ->
                    runCatching { MovementType.valueOf(name) }.getOrNull()
                }

                LibraryFilterState(
                    initialSearchQuery = query,
                    initialMuscle = muscle,
                    initialEquipment = equipment,
                    initialMovementType = movementType,
                    initialOnlyCustom = onlyCustomVal,
                    initialOnlyMyGym = onlyMyGymVal
                )
            }
        )
    }
}

/**
 * Creates and remembers a [LibraryFilterState] with process-recreation survival via [rememberSaveable].
 */
@Composable
fun rememberLibraryFilterState(): LibraryFilterState {
    return rememberSaveable(saver = LibraryFilterState.Saver) {
        LibraryFilterState()
    }
}
