package com.bearbones.kumalift.data.local

import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.MuscleGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExerciseDatasetTests {

    @Test
    fun testTotalExerciseCountIs1324() {
        val exercises = SeedData.defaultExercises
        assertEquals(1324, exercises.size, "Must contain exactly 1,324 exercises from exercises-dataset repo")
    }

    @Test
    fun testCategoryCountsMatchRepositoryDataset() {
        val exercises = SeedData.defaultExercises
        val byCategory = exercises.groupBy { it.primaryMuscle }

        assertEquals(163, byCategory[MuscleGroup.CHEST]?.size, "Dada count")
        assertEquals(203, byCategory[MuscleGroup.BACK]?.size, "Punggung count")
        assertEquals(286, byCategory[MuscleGroup.LEGS]?.size, "Kaki count")
        assertEquals(143, byCategory[MuscleGroup.SHOULDERS]?.size, "Bahu count")
        assertEquals(329, byCategory[MuscleGroup.ARMS]?.size, "Lengan count")
        assertEquals(169, byCategory[MuscleGroup.CORE]?.size, "Core count")
        assertEquals(29, byCategory[MuscleGroup.CARDIO]?.size, "Kardio count")
        assertEquals(2, byCategory[MuscleGroup.NECK]?.size, "Leher count")
    }

    @Test
    fun testInvertedRowHasCorrectDataAndMediaPaths() {
        val invertedRow = SeedData.defaultExercises.find { it.id == "0499" }
        assertNotNull(invertedRow, "Inverted Row (0499) must exist")
        assertEquals("Inverted Row", invertedRow.name)
        assertEquals(MuscleGroup.BACK, invertedRow.primaryMuscle)
        assertEquals("upper back", invertedRow.subMuscle)
        assertEquals("images/0499-bZGHsAZ.jpg", invertedRow.thumbnailUrl)
        assertEquals("videos/0499-bZGHsAZ.gif", invertedRow.gifUrl)
        assertEquals(Equipment.BODYWEIGHT, invertedRow.equipment)
        assertTrue(invertedRow.instructionSteps.isNotEmpty(), "Instruction steps must be present")
    }

    @Test
    fun testBarbellBenchPressHasCorrectDataAndMediaPaths() {
        val benchPress = SeedData.defaultExercises.find { it.id == "0025" }
        assertNotNull(benchPress, "Barbell Bench Press (0025) must exist")
        assertEquals("Barbell Bench Press", benchPress.name)
        assertEquals(MuscleGroup.CHEST, benchPress.primaryMuscle)
        assertEquals("pectorals", benchPress.subMuscle)
        assertEquals("images/0025-EIeI8Vf.jpg", benchPress.thumbnailUrl)
        assertEquals("videos/0025-EIeI8Vf.gif", benchPress.gifUrl)
        assertEquals(Equipment.BARBELL, benchPress.equipment)
        assertTrue(benchPress.instructionSteps.isNotEmpty(), "Instruction steps must be present")
    }

    @Test
    fun testAttributionIsIntactForEveryExercise() {
        val exercises = SeedData.defaultExercises
        for (ex in exercises) {
            assertTrue(
                ex.attribution.contains("Gym visual"),
                "Exercise ${ex.id} (${ex.name}) must have Gym visual attribution"
            )
        }
    }

    @Test
    fun testExerciseDataDictionariesParityAndNonBlankLabels() {
        val exercises = SeedData.defaultExercises
        val idStrings = com.bearbones.kumalift.core.localization.IdStrings
        val enStrings = com.bearbones.kumalift.core.localization.EnStrings

        for (ex in exercises) {
            if (ex.subMuscle.isNotBlank()) {
                val idSub = idStrings.subMuscleLabel(ex.subMuscle)
                val enSub = enStrings.subMuscleLabel(ex.subMuscle)
                assertTrue(idSub.isNotBlank(), "Id subMuscleLabel must not be blank for ${ex.subMuscle}")
                assertTrue(enSub.isNotBlank(), "En subMuscleLabel must not be blank for ${ex.subMuscle}")
            }

            if (ex.equipmentDetail.isNotBlank()) {
                val idEq = idStrings.equipmentDetailLabel(ex.equipmentDetail)
                val enEq = enStrings.equipmentDetailLabel(ex.equipmentDetail)
                assertTrue(idEq.isNotBlank(), "Id equipmentDetailLabel must not be blank for ${ex.equipmentDetail}")
                assertTrue(enEq.isNotBlank(), "En equipmentDetailLabel must not be blank for ${ex.equipmentDetail}")
            }

            if (ex.secondaryMuscleDetails.isNotBlank()) {
                val tokens = ex.secondaryMuscleDetails.split(",").map { it.trim() }.filter { it.isNotBlank() }
                for (token in tokens) {
                    val idSec = idStrings.secondaryMuscleDetailLabel(token)
                    val enSec = enStrings.secondaryMuscleDetailLabel(token)
                    assertTrue(idSec.isNotBlank(), "Id secondaryMuscleDetailLabel must not be blank for $token")
                    assertTrue(enSec.isNotBlank(), "En secondaryMuscleDetailLabel must not be blank for $token")
                }
            }
        }
    }

    @Test
    fun testExercisesIdJsonCoverageAndParity() {
        val payload = ExerciseDataset.indonesianInstructionsPayload
        assertNotNull(payload, "exercises_id.json must load successfully")
        assertEquals("machine-translated", payload.source, "Source must be recorded as machine-translated")
        assertEquals(1324, payload.exercises.size, "exercises_id.json must contain instructions for all 1,324 exercises")

        val allIds = ExerciseDataset.allExerciseIds
        for ((id, steps) in payload.exercises) {
            assertTrue(allIds.contains(id), "Every id ($id) in exercises_id.json must exist in exercises.json")
            assertTrue(steps.isNotEmpty(), "Exercise $id in exercises_id.json must have non-empty instruction steps")
            for (step in steps) {
                assertTrue(step.isNotBlank(), "Step in exercise $id must not be blank")
            }
        }
    }

    @Test
    fun testEffectiveStepsLocalization() {
        val idStrings = com.bearbones.kumalift.core.localization.IdStrings
        val enStrings = com.bearbones.kumalift.core.localization.EnStrings

        val ex = SeedData.defaultExercises.first { it.id == "0001" }
        val idSteps = ex.getEffectiveSteps(idStrings)
        val enSteps = ex.getEffectiveSteps(enStrings)

        assertTrue(idSteps.isNotEmpty(), "Indonesian steps should not be empty")
        assertTrue(enSteps.isNotEmpty(), "English steps should not be empty")
        assertTrue(idSteps.first().contains("Berbaring telentang"), "Indonesian step 1 should be in Indonesian: ${idSteps.first()}")
        assertTrue(enSteps.first().contains("Lie flat on your back"), "English step 1 should be in English: ${enSteps.first()}")
    }

    @Test
    fun testLoggingTypeOverridesJsonContainsOnlyKnownExerciseIds() {
        val allIds = ExerciseDataset.allExerciseIds
        val overrides = ExerciseDataset.loggingTypeOverrides
        val byId = ExerciseDataset.allExercises.associateBy { it.id }
        assertTrue(overrides.isNotEmpty(), "Curated overrides dataset must not be empty")
        for (id in overrides.keys) {
            assertTrue(allIds.contains(id), "Override exercise id $id must exist in exercises.json")
        }
        // Curated static holds + stretches = TIME; dynamic hold-position movements = REPS
        val curatedTimeIds = listOf("0020", "0705", "1297", "1355", "1362", "2135", "3296", "3302", "3419", "1511", "1708")
        curatedTimeIds.forEach { id ->
            assertEquals(
                com.bearbones.kumalift.domain.model.ExerciseLoggingType.TIME,
                byId.getValue(id).effectiveLoggingType(),
                "Expected $id to resolve to TIME"
            )
        }
        val dynamicRepsIds = listOf("0464", "0500", "0624", "0664", "1774", "1775", "3239", "3295", "3298", "3327", "3663", "3664", "3665", "0257", "3642")
        dynamicRepsIds.forEach { id ->
            assertEquals(
                com.bearbones.kumalift.domain.model.ExerciseLoggingType.REPS,
                byId.getValue(id).effectiveLoggingType(),
                "Expected dynamic exercise $id to remain REPS"
            )
        }
    }

    @Test
    fun testAllowsMultipleImplementsAndDefaultImplementCounts() {
        val byId = ExerciseDataset.allExercises.associateBy { it.id }

        // Scope check across full 1,324-exercise dataset: only DUMBBELL & KETTLEBELL allow 1 vs 2
        for (ex in ExerciseDataset.allExercises) {
            val expectedScope = ex.equipment == Equipment.DUMBBELL || ex.equipment == Equipment.KETTLEBELL
            assertEquals(expectedScope, ex.allowsMultipleImplements, "Scope mismatch for ${ex.id} (${ex.name})")
            if (!expectedScope) {
                assertEquals(1, ex.defaultImplementCount())
                assertEquals(1, ex.defaultImplementCount(lastUsedOverride = 2))
            }
        }

        // Bilateral & lower-body dumbbell defaults = 2 (user can always override to 1 DB per set/session)
        listOf("0289", "0405", "0410", "1459").forEach { id ->
            assertEquals(2, byId.getValue(id).defaultImplementCount(), "Expected pair default for $id")
        }
        val syntheticRdl = com.bearbones.kumalift.domain.model.Exercise(
            id = "custom_sl_rdl",
            name = "Dumbbell Single Leg RDL",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.DUMBBELL
        )
        assertEquals(2, syntheticRdl.defaultImplementCount())
        assertEquals(1, syntheticRdl.defaultImplementCount(lastUsedOverride = 1))

        // Unilateral arm & single-dumbbell defaults = 1
        listOf("0292", "1760", "0297", "0375", "0407").forEach { id ->
            assertEquals(1, byId.getValue(id).defaultImplementCount(), "Expected single default for $id")
        }
        val syntheticSuitcase = syntheticRdl.copy(id = "custom_suitcase", name = "Dumbbell Suitcase Carry")
        assertEquals(1, syntheticSuitcase.defaultImplementCount())

        // Kettlebell defaults = 1 unless explicitly double / two-arm / alternating / seesaw
        assertEquals(1, byId.getValue("0549").defaultImplementCount(), "Kettlebell Swing -> 1")
        assertEquals(1, byId.getValue("0534").defaultImplementCount(), "Kettlebell Goblet Squat -> 1")
        assertEquals(2, byId.getValue("0528").defaultImplementCount(), "Kettlebell Double Push Press -> 2")
        assertEquals(2, byId.getValue("1345").defaultImplementCount(), "Kettlebell Two Arm Row -> 2")
        assertEquals(2, byId.getValue("0534").defaultImplementCount(lastUsedOverride = 2))
    }
}
