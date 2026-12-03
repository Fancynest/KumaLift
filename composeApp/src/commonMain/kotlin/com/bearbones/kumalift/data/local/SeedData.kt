package com.bearbones.kumalift.data.local

import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.PersonalRecord

object SeedData {
    val defaultExercises: List<Exercise> = ExerciseDataset.allExercises

    val personalRecords: List<PersonalRecord> = emptyList()
}
