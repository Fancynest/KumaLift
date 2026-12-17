package com.bearbones.kumalift.domain.model

import com.bearbones.kumalift.core.localization.IdStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SmartExerciseAlternativeAdvisorTests {

    private val barbellBench = Exercise(
        id = "ex_bb_bench",
        name = "Barbell Bench Press",
        primaryMuscle = MuscleGroup.CHEST,
        subMuscle = "mid_chest",
        secondaryMuscles = listOf(MuscleGroup.ARMS, MuscleGroup.SHOULDERS),
        movementType = MovementType.COMPOUND,
        equipment = Equipment.BARBELL
    )

    private val dumbbellBench = Exercise(
        id = "ex_db_bench",
        name = "Dumbbell Bench Press",
        primaryMuscle = MuscleGroup.CHEST,
        subMuscle = "mid_chest",
        secondaryMuscles = listOf(MuscleGroup.ARMS, MuscleGroup.SHOULDERS),
        movementType = MovementType.COMPOUND,
        equipment = Equipment.DUMBBELL
    )

    private val machineChestPress = Exercise(
        id = "ex_machine_chest",
        name = "Machine Chest Press",
        primaryMuscle = MuscleGroup.CHEST,
        subMuscle = "mid_chest",
        secondaryMuscles = listOf(MuscleGroup.ARMS),
        movementType = MovementType.COMPOUND,
        equipment = Equipment.MACHINE
    )

    private val cableChestFly = Exercise(
        id = "ex_cable_fly",
        name = "Cable Chest Fly",
        primaryMuscle = MuscleGroup.CHEST,
        subMuscle = "mid_chest",
        secondaryMuscles = emptyList(),
        movementType = MovementType.ISOLATION,
        equipment = Equipment.CABLE
    )

    private val overheadPress = Exercise(
        id = "ex_ohp",
        name = "Overhead Press",
        primaryMuscle = MuscleGroup.SHOULDERS,
        subMuscle = "front_delts",
        secondaryMuscles = listOf(MuscleGroup.ARMS),
        movementType = MovementType.COMPOUND,
        equipment = Equipment.BARBELL
    )

    private val barbellSquat = Exercise(
        id = "ex_squat",
        name = "Barbell Squat",
        primaryMuscle = MuscleGroup.LEGS,
        movementType = MovementType.COMPOUND,
        equipment = Equipment.BARBELL
    )

    private val dataset = listOf(
        barbellBench,
        dumbbellBench,
        machineChestPress,
        cableChestFly,
        overheadPress,
        barbellSquat
    )

    @Test
    fun testSmartAlternativesRanking() {
        val alternatives = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = barbellBench,
            allExercises = dataset
        )

        assertTrue(alternatives.isNotEmpty())
        // Top alternatives must be compound chest movements (Dumbbell Bench / Machine Chest Press)
        val topIds = alternatives.take(2).map { it.exercise.id }
        assertTrue(topIds.contains("ex_db_bench"))
        assertTrue(topIds.contains("ex_machine_chest"))

        val dbBenchAlternative = alternatives.first { it.exercise.id == "ex_db_bench" }
        assertEquals("same_pattern", dbBenchAlternative.matchReasonCode)
        assertTrue(dbBenchAlternative.score >= 80)

        // Cable fly should be included as same muscle, but ranked lower due to isolation
        val flyAlternative = alternatives.find { it.exercise.id == "ex_cable_fly" }
        assertNotNull(flyAlternative)
        assertEquals("same_muscle", flyAlternative.matchReasonCode)
        assertTrue(flyAlternative.score < dbBenchAlternative.score)

        // Unrelated squat should not be returned as an alternative
        assertTrue(alternatives.none { it.exercise.id == "ex_squat" })
    }

    @Test
    fun testEquipmentFilter() {
        val dumbellOnly = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = barbellBench,
            allExercises = dataset,
            equipmentFilter = Equipment.DUMBBELL
        )

        assertEquals(1, dumbellOnly.size)
        assertEquals("ex_db_bench", dumbellOnly.first().exercise.id)

        val cableOnly = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = barbellBench,
            allExercises = dataset,
            equipmentFilter = Equipment.CABLE
        )

        assertEquals(1, cableOnly.size)
        assertEquals("ex_cable_fly", cableOnly.first().exercise.id)
    }

    @Test
    fun testRepositoryReplaceExerciseInActiveWorkout() {
        val prRepo = PersonalRecordRepository()
        val workoutRepo = WorkoutRepository(prRepository = prRepo)

        workoutRepo.startEmptyWorkout("Morning Lift")
        workoutRepo.addExerciseToActiveWorkout(barbellBench)

        val initialWorkout = workoutRepo.activeWorkout.value
        assertNotNull(initialWorkout)
        val initialExercise = initialWorkout.exercises.first()
        assertEquals("ex_bb_bench", initialExercise.exercise.id)

        // Swap to Dumbbell Bench Press
        workoutRepo.replaceExerciseInActiveWorkout(initialExercise.id, dumbbellBench)

        val updatedWorkout = workoutRepo.activeWorkout.value
        assertNotNull(updatedWorkout)
        assertEquals(1, updatedWorkout.exercises.size)
        assertEquals("ex_db_bench", updatedWorkout.exercises.first().exercise.id)
        assertEquals("Dumbbell Bench Press", updatedWorkout.exercises.first().exercise.name)
    }

    @Test
    fun testSingleDumbbellFilterAndPreferDifferentEquipmentAndTimedMatch() {
        val singleArmDbPress = Exercise(
            id = "ex_single_arm_db_press",
            name = "Single-Arm Dumbbell Floor Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "mid_chest",
            movementType = MovementType.COMPOUND,
            equipment = Equipment.DUMBBELL
        )
        val pausedBarbellBench = Exercise(
            id = "ex_bb_paused_bench",
            name = "Paused Barbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "mid_chest",
            movementType = MovementType.COMPOUND,
            equipment = Equipment.BARBELL
        )
        val frontPlank = Exercise(
            id = "ex_plank",
            name = "Front Plank",
            primaryMuscle = MuscleGroup.CORE,
            movementType = MovementType.ISOLATION,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.TIME
        )
        val hollowHold = Exercise(
            id = "ex_hollow_hold",
            name = "Hollow Body Hold",
            primaryMuscle = MuscleGroup.CORE,
            movementType = MovementType.ISOLATION,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.TIME
        )
        val crunches = Exercise(
            id = "ex_crunch",
            name = "Bodyweight Crunch",
            primaryMuscle = MuscleGroup.CORE,
            movementType = MovementType.ISOLATION,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.REPS
        )

        val extended = dataset + listOf(singleArmDbPress, pausedBarbellBench, frontPlank, hollowHold, crunches)

        val oneDbResults = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = barbellBench,
            allExercises = extended,
            singleDumbbellOnly = true
        )
        assertTrue(oneDbResults.isNotEmpty())
        assertTrue(oneDbResults.all { it.exercise.equipment == Equipment.DUMBBELL })
        assertEquals("ex_single_arm_db_press", oneDbResults.first().exercise.id)

        val diffEquipResults = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = barbellBench,
            allExercises = extended,
            preferDifferentEquipment = true
        )
        val machineIdx = diffEquipResults.indexOfFirst { it.exercise.id == "ex_machine_chest" }
        val pausedBbIdx = diffEquipResults.indexOfFirst { it.exercise.id == "ex_bb_paused_bench" }
        assertTrue(machineIdx >= 0 && pausedBbIdx >= 0 && machineIdx < pausedBbIdx)

        val plankAlts = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = frontPlank,
            allExercises = extended,
            matchLoggingType = true
        )
        assertTrue(plankAlts.isNotEmpty())
        assertEquals("ex_hollow_hold", plankAlts.first().exercise.id)
    }

    @Test
    fun testSearchManualAlternativesExcludesTargetAndMatchesQuery() {
        val matches = SmartExerciseAlternativeAdvisor.searchManualAlternatives(
            targetExercise = barbellBench,
            allExercises = dataset,
            query = "fly",
            equipmentFilter = Equipment.CABLE
        )
        assertEquals(listOf("ex_cable_fly"), matches.map { it.id })

        val excludedSelf = SmartExerciseAlternativeAdvisor.searchManualAlternatives(
            targetExercise = barbellBench,
            allExercises = dataset,
            query = "Barbell Bench Press"
        )
        assertTrue(excludedSelf.none { it.id == barbellBench.id })
    }

    @Test
    fun testRepositorySmartGymSessionOperationsAndFinishCleanup() {
        val prRepo = PersonalRecordRepository()
        val workoutRepo = WorkoutRepository(prRepository = prRepo)

        workoutRepo.startEmptyWorkout("Push Day A")
        workoutRepo.addExerciseToActiveWorkout(barbellBench)
        workoutRepo.addExerciseToActiveWorkout(machineChestPress)
        workoutRepo.addExerciseToActiveWorkout(cableChestFly)

        val initial = workoutRepo.activeWorkout.value!!
        val benchWeId = initial.exercises[0].id
        val machineWeId = initial.exercises[1].id
        val flyWeId = initial.exercises[2].id

        // 1. Defer bench -> moves to end and marks isDeferred
        workoutRepo.deferExerciseInActiveWorkout(benchWeId)
        val afterDefer = workoutRepo.activeWorkout.value!!
        assertEquals(listOf(machineWeId, flyWeId, benchWeId), afterDefer.exercises.map { it.id })
        assertTrue(afterDefer.exercises.last().isDeferred)

        // 2. Swap machine with next non-deferred (fly)
        val swapped = workoutRepo.swapExerciseWithNextInActiveWorkout(machineWeId)
        assertTrue(swapped)
        val afterSwap = workoutRepo.activeWorkout.value!!
        assertEquals(listOf(flyWeId, machineWeId, benchWeId), afterSwap.exercises.map { it.id })

        // Swap on last non-deferred (machine) returns false
        val cannotSwapLast = workoutRepo.swapExerciseWithNextInActiveWorkout(machineWeId)
        assertEquals(false, cannotSwapLast)

        // 3. Resume deferred bench -> clears isDeferred & places before incomplete active exercises
        workoutRepo.resumeDeferredExerciseInActiveWorkout(benchWeId)
        val afterResume = workoutRepo.activeWorkout.value!!
        assertEquals(false, afterResume.exercises.first { it.id == benchWeId }.isDeferred)
        assertEquals(benchWeId, afterResume.exercises.first().id)

        // 4. Session replace bench -> dumbbellBench with 1 DB preference, then undo
        workoutRepo.replaceExerciseForSession(benchWeId, dumbbellBench, preferredImplementCount = 1)
        val afterReplace = workoutRepo.activeWorkout.value!!.exercises.first { it.id == benchWeId }
        assertEquals("ex_db_bench", afterReplace.exercise.id)
        assertEquals("ex_bb_bench", afterReplace.replacedFromExercise?.id)
        assertEquals(1, afterReplace.sets.first().implementCount)

        workoutRepo.undoSessionReplacement(benchWeId)
        val afterUndo = workoutRepo.activeWorkout.value!!.exercises.first { it.id == benchWeId }
        assertEquals("ex_bb_bench", afterUndo.exercise.id)
        assertEquals(null, afterUndo.replacedFromExercise)
        assertEquals(null, afterUndo.replacedFromSets)

        // 5. Complete a set on replaced exercise and verify finishWorkout strips transient fields
        workoutRepo.replaceExerciseForSession(benchWeId, dumbbellBench, preferredImplementCount = 1)
        val replacedBench = workoutRepo.activeWorkout.value!!.exercises.first { it.id == benchWeId }
        workoutRepo.updateSet(benchWeId, replacedBench.sets.first().id, 20.0, 10)
        workoutRepo.toggleSetCompletion(benchWeId, replacedBench.sets.first().id) {}

        val finished = workoutRepo.finishWorkout(requireCompletedSets = true)
        assertNotNull(finished)
        assertTrue(finished.exercises.none { it.isDeferred || it.replacedFromExercise != null || it.replacedFromSets != null })
    }

    @Test
    fun testSmartGymEdgeCases_1DbZeroOverlapRepsTimedManualLocaleQueueSelfLoopAndStaleClear() {
        // 1. 1 DB filter must NOT promote unrelated 0-muscle-overlap calf exercise; REPS must NOT prioritize TIME hold
        val calfRaise1Db = Exercise(
            id = "ex_calf_1db",
            name = "Single-Leg Dumbbell Calf Raise",
            primaryMuscle = MuscleGroup.LEGS,
            movementType = MovementType.ISOLATION,
            equipment = Equipment.DUMBBELL
        )
        val frontPlank = Exercise(
            id = "ex_plank_timed",
            name = "Front Plank",
            primaryMuscle = MuscleGroup.CORE,
            movementType = MovementType.ISOLATION,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.TIME
        )
        val coreCrunch = Exercise(
            id = "ex_core_crunch",
            name = "Weighted Crunch",
            primaryMuscle = MuscleGroup.CORE,
            movementType = MovementType.ISOLATION,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.REPS
        )
        val abWheel = Exercise(
            id = "ex_ab_wheel",
            name = "Ab Wheel Rollout",
            primaryMuscle = MuscleGroup.CORE,
            movementType = MovementType.COMPOUND,
            equipment = Equipment.OTHER,
            loggingType = ExerciseLoggingType.REPS
        )

        val oneDbChest = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = barbellBench,
            allExercises = dataset + calfRaise1Db,
            singleDumbbellOnly = true
        )
        assertFalse(oneDbChest.any { it.exercise.id == calfRaise1Db.id })

        val repsAltsUnmatched = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = abWheel,
            allExercises = listOf(abWheel, frontPlank, coreCrunch),
            matchLoggingType = false
        )
        val plankUnmatchedScore = repsAltsUnmatched.single { it.exercise.id == frontPlank.id }.score

        val repsAlts = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = abWheel,
            allExercises = listOf(abWheel, frontPlank, coreCrunch),
            matchLoggingType = true
        )
        assertTrue(repsAlts.isNotEmpty())
        assertEquals(coreCrunch.id, repsAlts.first().exercise.id)
        val plankMatched = repsAlts.single { it.exercise.id == frontPlank.id }
        assertEquals(plankUnmatchedScore - 35, plankMatched.score)

        // 2. Manual search matches localized Indonesian muscle & equipment labels
        val idMuscleMatches = SmartExerciseAlternativeAdvisor.searchManualAlternatives(
            targetExercise = overheadPress,
            allExercises = dataset + frontPlank,
            query = "dada",
            localizedMuscleLabel = { it.label(IdStrings) },
            localizedEquipmentLabel = { it.label(IdStrings) }
        )
        assertTrue(idMuscleMatches.any { it.id == barbellBench.id })

        // 3. Repository invariants: addExercise inserts before deferred; widget snapshot ignores deferred;
        // A -> B -> A restores A; permanent replace clears replacedFrom; HR/RPE cleared on swap
        val prRepo = PersonalRecordRepository()
        val settingsRepo = SettingsRepository(UserSettings())
        val workoutRepo = WorkoutRepository(
            prRepository = prRepo,
            loggingSettingsProvider = { settingsRepo.settings.value.logging }
        )

        workoutRepo.startEmptyWorkout("Queue & Undo Check")
        workoutRepo.addExerciseToActiveWorkout(barbellBench)
        workoutRepo.addExerciseToActiveWorkout(dumbbellBench)
        val initList = workoutRepo.activeWorkout.value!!.exercises
        val benchWeId = initList[0].id
        val dbWeId = initList[1].id

        // Simulate HR/RPE logged on bench set before swapping A -> B -> A
        val firstBenchSet = initList[0].sets.first()
        workoutRepo.updateSetRpe(benchWeId, firstBenchSet.id, 8.5)
        workoutRepo.toggleSetCompletion(benchWeId, firstBenchSet.id, currentHeartRateBpm = 148) {}

        // Defer bench -> addExercise must insert BEFORE deferred bench
        workoutRepo.deferExerciseInActiveWorkout(benchWeId)
        workoutRepo.addExerciseToActiveWorkout(machineChestPress)
        val afterAddWhileDeferred = workoutRepo.activeWorkout.value!!
        assertEquals(listOf(dbWeId, afterAddWhileDeferred.exercises[1].id, benchWeId), afterAddWhileDeferred.exercises.map { it.id })
        assertTrue(afterAddWhileDeferred.exercises.last().isDeferred)

        val widgetSnap = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = afterAddWhileDeferred,
            completedWorkouts = emptyList(),
            personalRecords = emptyList(),
            programs = emptyList(),
            routines = emptyList(),
            scheduledEvents = emptyList(),
            settings = settingsRepo.settings.value,
            strings = IdStrings,
            nowEpochMs = 1_000L
        )
        assertTrue(widgetSnap is WorkoutWidgetSnapshot.Active)
        assertEquals(dumbbellBench.name, (widgetSnap as WorkoutWidgetSnapshot.Active).currentExerciseName)

        // Swap A (barbellBench, already completed set1 with HR=148 & RPE=8.5) -> B (cableChestFly)
        workoutRepo.replaceExerciseForSession(benchWeId, cableChestFly)
        val swappedToB = workoutRepo.activeWorkout.value!!.exercises.first { it.id == benchWeId }
        assertEquals(cableChestFly.id, swappedToB.exercise.id)
        assertFalse(swappedToB.isDeferred)
        // Must clear HR/RPE & reset completed
        assertTrue(swappedToB.sets.all { !it.isCompleted && it.heartRateBpm == null && it.rpe == null && it.weightKg == 0.0 })

        // Self-replacement B -> A acts as undoSessionReplacement rather than self-replacing A
        workoutRepo.replaceExerciseForSession(benchWeId, barbellBench)
        val restoredA = workoutRepo.activeWorkout.value!!.exercises.first { it.id == benchWeId }
        assertEquals(barbellBench.id, restoredA.exercise.id)
        assertNull(restoredA.replacedFromExercise)
        assertTrue(restoredA.sets.first().isCompleted)
        assertEquals(148, restoredA.sets.first().heartRateBpm)

        // Session swap A -> B, then permanent replace B -> machineChestPress clears session replacement banner
        workoutRepo.replaceExerciseForSession(benchWeId, cableChestFly)
        workoutRepo.replaceExerciseInActiveWorkout(benchWeId, machineChestPress)
        val permReplaced = workoutRepo.activeWorkout.value!!.exercises.first { it.id == benchWeId }
        assertEquals(machineChestPress.id, permReplaced.exercise.id)
        assertNull(permReplaced.replacedFromExercise)
        assertNull(permReplaced.replacedFromSets)
    }
}
