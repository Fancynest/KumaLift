package com.bearbones.kumalift

import com.bearbones.kumalift.core.util.IdGenerator
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.DateFormatPreference
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.OneRepMaxFormula
import com.bearbones.kumalift.domain.model.PlateCalculator
import com.bearbones.kumalift.domain.model.PlateItem
import com.bearbones.kumalift.domain.model.PrMetricType
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.WorkoutExercise
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutLogicTests {

    @Test
    fun testDuplicateExerciseInWorkoutCanBeToggledIndependently() {
        val prRepo = PersonalRecordRepository()
        val workoutRepo = WorkoutRepository(prRepository = prRepo)

        val benchExercise = Exercise(
            id = "ex_bench_flat",
            name = "Barbell Flat Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )

        // Start workout and add bench press TWICE (e.g. main strength work + burnout sets at the end)
        workoutRepo.startEmptyWorkout("Push Day")
        workoutRepo.addExerciseToActiveWorkout(benchExercise)
        workoutRepo.addExerciseToActiveWorkout(benchExercise)

        val active = workoutRepo.activeWorkout.value!!
        assertEquals(2, active.exercises.size)

        val firstInstance = active.exercises[0]
        val secondInstance = active.exercises[1]

        // Verified unique instance IDs
        assertNotEquals(firstInstance.id, secondInstance.id)
        assertEquals(benchExercise.id, firstInstance.exercise.id)
        assertEquals(benchExercise.id, secondInstance.exercise.id)

        val setFirst = firstInstance.sets[0]
        val setSecond = secondInstance.sets[0]
        assertNotEquals(setFirst.id, setSecond.id)

        // 1. Toggle set on the FIRST instance
        workoutRepo.toggleSetCompletion(
            exerciseId = firstInstance.id,
            setId = setFirst.id
        ) {}

        val updatedWorkout1 = workoutRepo.activeWorkout.value!!
        assertTrue(updatedWorkout1.exercises[0].sets[0].isCompleted, "First exercise set 1 should be completed")
        assertFalse(updatedWorkout1.exercises[1].sets[0].isCompleted, "Second exercise set 1 must remain uncompleted")

        // 2. Update weight on the SECOND instance
        workoutRepo.updateSet(
            exerciseId = secondInstance.id,
            setId = setSecond.id,
            weightKg = 60.0,
            reps = 15
        )

        val updatedWorkout2 = workoutRepo.activeWorkout.value!!
        assertEquals(benchExercise.currentPrWeightKg?.let { it * 0.7 } ?: 20.0, updatedWorkout2.exercises[0].sets[0].weightKg)
        assertEquals(60.0, updatedWorkout2.exercises[1].sets[0].weightKg)
        assertEquals(15, updatedWorkout2.exercises[1].sets[0].reps)

        // 3. Toggle set on the SECOND instance
        workoutRepo.toggleSetCompletion(
            exerciseId = secondInstance.id,
            setId = setSecond.id
        ) {}

        val updatedWorkout3 = workoutRepo.activeWorkout.value!!
        assertTrue(updatedWorkout3.exercises[0].sets[0].isCompleted)
        assertTrue(updatedWorkout3.exercises[1].sets[0].isCompleted)
    }

    @Test
    fun testUniqueIdGeneration() {
        val id1 = IdGenerator.workoutId("freestyle")
        val id2 = IdGenerator.workoutId("freestyle")
        assertNotEquals(id1, id2)

        val setId1 = IdGenerator.setId("ex_1", 1)
        val setId2 = IdGenerator.setId("ex_1", 1)
        assertNotEquals(setId1, setId2)

        val exId1 = IdGenerator.customExerciseId("My Pushup")
        val exId2 = IdGenerator.customExerciseId("My Pushup")
        assertNotEquals(exId1, exId2)
    }

    @Test
    fun testPrDetectionMetricsAndRepRangeAndDateFormat() {
        var currentDateFormat = DateFormatPreference.DMY
        var currentCalcSettings = CalculationSettings(
            oneRepMaxFormula = OneRepMaxFormula.EPLEY,
            maxRepsForEstimate = 10,
            prMetrics = setOf(PrMetricType.WEIGHT, PrMetricType.E1RM),
            repRangePrs = true
        )

        val prRepo = PersonalRecordRepository(
            calculationSettingsProvider = { currentCalcSettings },
            dateFormatProvider = { currentDateFormat }
        )

        val exercise = Exercise(
            id = "ex_squat",
            name = "Barbell Squat",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND,
            currentPrWeightKg = 90.0
        )

        // 1. Warmup and Drop sets should never trigger a PR
        val warmupPr = prRepo.detectAndRecordPr(
            exercise = exercise,
            weightKg = 100.0,
            reps = 5,
            sourceSetId = "s_warmup",
            setType = SetType.WARMUP
        )
        assertNull(warmupPr, "Warmup sets must not be PRs")

        val dropPr = prRepo.detectAndRecordPr(
            exercise = exercise,
            weightKg = 100.0,
            reps = 5,
            sourceSetId = "s_drop",
            setType = SetType.DROP
        )
        assertNull(dropPr, "Drop sets must not be PRs")

        // 2. Normal set beats baseline (90kg) and triggers a PR with DMY date format and 5RM tier
        val firstPr = prRepo.detectAndRecordPr(
            exercise = exercise,
            weightKg = 100.0,
            reps = 5,
            sourceSetId = "s_1",
            setType = SetType.NORMAL
        )
        assertNotNull(firstPr)
        assertEquals(100.0, firstPr.weightKg)
        assertEquals(5, firstPr.reps)
        assertEquals("5RM PR", firstPr.prTier)
        assertTrue(firstPr.dateAchieved.contains("/"), "Date should be formatted as DD/MM/YYYY: ${firstPr.dateAchieved}")

        // 3. Lower weight set with fewer reps should not trigger a PR
        val lowerSet = prRepo.detectAndRecordPr(
            exercise = exercise,
            weightKg = 90.0,
            reps = 3,
            sourceSetId = "s_2",
            setType = SetType.NORMAL
        )
        assertNull(lowerSet)

        // 4. Rep-range coexistence: 90 kg x 10 is lower weight than 100 kg, but it is a NEW 10RM PR
        val tenRmPr = prRepo.detectAndRecordPr(
            exercise = exercise,
            weightKg = 90.0,
            reps = 10,
            sourceSetId = "s_3",
            setType = SetType.NORMAL
        )
        assertNotNull(tenRmPr, "90kg x 10 reps should qualify as a 10RM PR")
        assertEquals(10, tenRmPr.reps)
        assertEquals("10RM PR", tenRmPr.prTier)

        // Verify that BOTH the 5RM PR and 10RM PR coexist in personalRecords
        val prList = prRepo.personalRecords.value.filter { it.exerciseId == exercise.id }
        assertEquals(2, prList.size, "Both 5RM and 10RM records must coexist")
        assertTrue(prList.any { it.reps == 5 && it.weightKg == 100.0 })
        assertTrue(prList.any { it.reps == 10 && it.weightKg == 90.0 })

        // 5. Test Revoking PR when source set is unchecked: 10RM PR is removed, 5RM PR remains
        prRepo.revokePrBySetId("s_3")
        assertNull(prRepo.personalRecords.value.find { it.sourceSetId == "s_3" })
        assertNotNull(prRepo.personalRecords.value.find { it.reps == 5 })

        // 6. Test YMD Date format with WEIGHT metric
        currentDateFormat = DateFormatPreference.YMD
        currentCalcSettings = currentCalcSettings.copy(prMetrics = setOf(PrMetricType.WEIGHT, PrMetricType.E1RM))
        val ymdPr = prRepo.detectAndRecordPr(
            exercise = exercise,
            weightKg = 120.0,
            reps = 1,
            sourceSetId = "s_4",
            setType = SetType.NORMAL
        )
        assertNotNull(ymdPr)
        assertEquals("1RM PR", ymdPr.prTier)
        assertTrue(ymdPr.dateAchieved.contains("-"), "Date should be formatted as YYYY-MM-DD: ${ymdPr.dateAchieved}")
    }

    @Test
    fun testUncheckingSetRestoresPreviousPrFromHistory() {
        val calcSettings = CalculationSettings(
            repRangePrs = true,
            prMetrics = setOf(PrMetricType.WEIGHT, PrMetricType.E1RM)
        )
        val prRepo = PersonalRecordRepository(
            calculationSettingsProvider = { calcSettings }
        )
        val workoutRepo = WorkoutRepository(
            prRepository = prRepo,
            calculationSettingsProvider = { calcSettings }
        )

        val exercise = Exercise(
            id = "ex_bench",
            name = "Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND,
            currentPrWeightKg = 80.0
        )

        // 1. Establish an earlier completed workout in history with 100 kg x 5 reps
        val pastWorkout = Workout(
            id = "w_past",
            title = "Past Push",
            startTimeEpochMs = 1000L,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_past",
                    exercise = exercise,
                    sets = listOf(
                        SetLog(
                            id = "s_past_1",
                            setNumber = 1,
                            weightKg = 100.0,
                            reps = 5,
                            isCompleted = true,
                            setType = SetType.NORMAL
                        )
                    )
                )
            ),
            isFinished = true
        )
        workoutRepo.setCompletedWorkoutsForTesting(listOf(pastWorkout))
        prRepo.recomputePersonalRecords(listOf(pastWorkout), calcSettings)

        // Ensure 100kg is the active PR
        val recordBefore = prRepo.personalRecords.value.find { it.exerciseId == exercise.id }
        assertNotNull(recordBefore)
        assertEquals(100.0, recordBefore.weightKg)

        // 2. In active workout, user logs 110 kg x 5 reps (triggers new PR)
        workoutRepo.startEmptyWorkout("Active Push")
        workoutRepo.addExerciseToActiveWorkout(exercise)
        val activeWe = workoutRepo.activeWorkout.value!!.exercises[0]
        val activeSetId = activeWe.sets[0].id

        workoutRepo.updateSet(activeWe.id, activeSetId, weightKg = 110.0, reps = 5)
        workoutRepo.toggleSetCompletion(activeWe.id, activeSetId) {}

        // New PR of 110kg is active
        val recordAfter = prRepo.personalRecords.value.find { it.exerciseId == exercise.id }
        assertNotNull(recordAfter)
        assertEquals(110.0, recordAfter.weightKg)

        // 3. User un-checks the 110 kg set (cancelling completion)
        workoutRepo.toggleSetCompletion(activeWe.id, activeSetId) {}

        // 4. VERIFY: The previous 100kg record from past workout is fully restored!
        val recordRestored = prRepo.personalRecords.value.find { it.exerciseId == exercise.id }
        assertNotNull(recordRestored, "Previous PR must be restored from history, not left empty")
        assertEquals(100.0, recordRestored.weightKg, "Restored PR weight should be 100kg from past session")
    }

    @Test
    fun testCancelWorkoutRestoresPreviousPrFromHistory() {
        val calcSettings = CalculationSettings()
        val prRepo = PersonalRecordRepository(calculationSettingsProvider = { calcSettings })
        val workoutRepo = WorkoutRepository(
            prRepository = prRepo,
            calculationSettingsProvider = { calcSettings }
        )
        val bench = Exercise(
            id = "ex_bench_cancel",
            name = "Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        val pastWorkout = Workout(
            id = "w_past_cancel",
            title = "Past Push",
            startTimeEpochMs = 1000L,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_past_cancel",
                    exercise = bench,
                    sets = listOf(
                        SetLog(
                            id = "s_past_cancel_1",
                            setNumber = 1,
                            weightKg = 100.0,
                            reps = 5,
                            isCompleted = true,
                            setType = SetType.NORMAL
                        )
                    )
                )
            ),
            isFinished = true
        )
        workoutRepo.setCompletedWorkoutsForTesting(listOf(pastWorkout))
        prRepo.recomputePersonalRecords(listOf(pastWorkout), calcSettings)

        workoutRepo.startEmptyWorkout("Active Cancel")
        workoutRepo.addExerciseToActiveWorkout(bench)
        val we = workoutRepo.activeWorkout.value!!.exercises.first()
        val setId = we.sets.first().id
        workoutRepo.updateSet(we.id, setId, weightKg = 120.0, reps = 5)
        workoutRepo.toggleSetCompletion(we.id, setId) {}
        assertEquals(120.0, prRepo.personalRecords.value.find { it.exerciseId == bench.id }?.weightKg)

        workoutRepo.cancelWorkout()
        assertNull(workoutRepo.activeWorkout.value)
        val restored = prRepo.personalRecords.value.find { it.exerciseId == bench.id }
        assertNotNull(restored)
        assertEquals(100.0, restored.weightKg)
    }

    @Test
    fun testUpdateSetWeightDropSetTypeWarmupRevokesPrAndFinishClearsPausedState() {
        val prRepo = PersonalRecordRepository()
        val workoutRepo = WorkoutRepository(prRepository = prRepo)
        val bench = Exercise(
            id = "ex_bench_rev",
            name = "Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        workoutRepo.startEmptyWorkout("Active Revoke")
        workoutRepo.addExerciseToActiveWorkout(bench)
        val we = workoutRepo.activeWorkout.value!!.exercises.first()
        val setId = we.sets.first().id

        // Record PR then drop weight -> revoked
        workoutRepo.updateSet(we.id, setId, weightKg = 110.0, reps = 5)
        workoutRepo.toggleSetCompletion(we.id, setId) {}
        assertEquals(110.0, prRepo.personalRecords.value.find { it.exerciseId == bench.id }?.weightKg)

        workoutRepo.updateSet(we.id, setId, weightKg = 0.0, reps = 5)
        assertNull(prRepo.personalRecords.value.find { it.exerciseId == bench.id })
        assertFalse(workoutRepo.activeWorkout.value!!.exercises.first().sets.first().isPr)

        // Restore PR then mark as WARMUP -> revoked
        workoutRepo.updateSet(we.id, setId, weightKg = 110.0, reps = 5)
        assertEquals(110.0, prRepo.personalRecords.value.find { it.exerciseId == bench.id }?.weightKg)
        workoutRepo.updateSetType(we.id, setId, SetType.WARMUP)
        assertNull(prRepo.personalRecords.value.find { it.exerciseId == bench.id })
        assertFalse(workoutRepo.activeWorkout.value!!.exercises.first().sets.first().isPr)

        // Pausing then finishing must clear isPaused, and a second finish call returns null
        workoutRepo.pauseWorkout()
        val finished = workoutRepo.finishWorkout(sessionRpe = 8.0)
        assertNotNull(finished)
        assertFalse(finished.isPaused)
        assertNull(finished.pausedAtEpochMs)
        assertNull(workoutRepo.finishWorkout())
    }

    @Test
    fun testStartingNewWorkoutCancelsPreviousActiveSessionAndRevokesSessionPrs() {
        val prRepo = PersonalRecordRepository()
        val workoutRepo = WorkoutRepository(prRepository = prRepo)
        val squat = Exercise(
            id = "ex_squat_overwrite",
            name = "Barbell Squat",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        workoutRepo.startEmptyWorkout("First Unfinished")
        workoutRepo.addExerciseToActiveWorkout(squat)
        val we1 = workoutRepo.activeWorkout.value!!.exercises.first()
        val s1 = we1.sets.first()
        workoutRepo.updateSet(we1.id, s1.id, weightKg = 200.0, reps = 3)
        workoutRepo.toggleSetCompletion(we1.id, s1.id) {}
        assertEquals(200.0, prRepo.personalRecords.value.find { it.exerciseId == squat.id }?.weightKg)

        // Starting another workout must revoke discarded active-session PRs
        workoutRepo.startEmptyWorkout("Replacement Session")
        assertNull(prRepo.personalRecords.value.find { it.exerciseId == squat.id })

        // Same when replacing via startWorkoutFromRoutine
        val we2Id = workoutRepo.activeWorkout.value?.let {
            workoutRepo.addExerciseToActiveWorkout(squat)
            val addedWe = workoutRepo.activeWorkout.value!!.exercises.first()
            val addedSet = addedWe.sets.first()
            workoutRepo.updateSet(addedWe.id, addedSet.id, weightKg = 190.0, reps = 3)
            workoutRepo.toggleSetCompletion(addedWe.id, addedSet.id) {}
            addedWe.id
        }
        assertNotNull(we2Id)
        assertEquals(190.0, prRepo.personalRecords.value.find { it.exerciseId == squat.id }?.weightKg)

        val routine = RoutineBlueprint(
            id = "rt_replace_check",
            title = "Leg Routine",
            splitCategory = "Legs",
            muscleFocus = "Quads",
            estimatedDurationMinutes = 45,
            exerciseTemplates = listOf(squat)
        )
        workoutRepo.startWorkoutFromRoutine(routine)
        assertNull(prRepo.personalRecords.value.find { it.exerciseId == squat.id })
    }

    @Test
    fun testFinishWorkoutAggregatesCompletedSetHeartRateBpm() {
        val prRepo = PersonalRecordRepository()
        val workoutRepo = WorkoutRepository(prRepository = prRepo)
        val row = Exercise(
            id = "ex_row_hr",
            name = "Barbell Row",
            primaryMuscle = MuscleGroup.BACK,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        workoutRepo.startEmptyWorkout("HR Aggregate")
        workoutRepo.addExerciseToActiveWorkout(row)
        val we = workoutRepo.activeWorkout.value!!.exercises.first()
        val set1 = we.sets[0]
        val set2 = we.sets[1]
        workoutRepo.toggleSetCompletion(we.id, set1.id, currentHeartRateBpm = 140) {}
        workoutRepo.toggleSetCompletion(we.id, set2.id, currentHeartRateBpm = 160) {}

        val finished = workoutRepo.finishWorkout()
        assertNotNull(finished)
        assertEquals(150, finished.avgHeartRateBpm)
        assertEquals(160, finished.peakHeartRateBpm)
    }

    @Test
    fun testPlateCalculatorSupportsImperialPlatesInventory() {
        val calc = PlateCalculator.calculateWithInventory(
            targetWeight = 225.0,
            barWeight = 45.0,
            plateInventory = listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5).map { PlateItem(it, enabled = true) }
        )
        assertTrue(calc.isExactMatch)
        assertEquals(90.0, calc.weightPerSideKg, 0.001)
        assertEquals(1, calc.platesPerSide.size)
        assertEquals(45.0, calc.platesPerSide.first().weightKg)
        assertEquals(2, calc.platesPerSide.first().countPerSide)
    }

    @Test
    fun testVolumeCalculatorBodyweightPlusAddedAcrossSetTypesAndNonFiniteGuards() {
        val pullUp = Exercise(
            id = "ex_pullup_vol",
            name = "Weighted Pull Up",
            primaryMuscle = MuscleGroup.BACK,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.COMPOUND
        )
        val workout = Workout(
            id = "w_bw_vol",
            title = "Pull",
            startTimeEpochMs = 1700000000000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_pu",
                    exercise = pullUp,
                    sets = listOf(
                        SetLog("s1", 1, SetType.NORMAL, weightKg = 10.0, reps = 5, isCompleted = true),
                        SetLog("s2", 2, SetType.FAILURE, weightKg = 5.0, reps = 5, isCompleted = true),
                        SetLog("s3", 3, SetType.DROP, weightKg = 0.0, reps = 5, isCompleted = true),
                        SetLog("s4", 4, SetType.NORMAL, weightKg = Double.NaN, reps = 5, isCompleted = true)
                    )
                )
            )
        )
        val calcSettings = CalculationSettings(
            bodyweightVolumeMode = com.bearbones.kumalift.domain.model.BodyweightVolumeMode.BODYWEIGHT_PLUS_ADDED,
            includeDropSetsInVolume = true
        )
        // Expected: (70+10)*5 + (70+5)*5 + (70+0)*5 + NaN(0) = 400 + 375 + 350 = 1125
        val volKg = com.bearbones.kumalift.core.util.VolumeCalculator.calculateWorkoutVolumeKg(
            workout = workout,
            calcSettings = calcSettings,
            userBodyweightKg = 70.0
        )
        assertEquals(1125.0, volKg, 0.001)
    }

    @Test
    fun testRepRangePrMonotonicityAndSetVolumeMetricAcrossLiveAndRecompute() {
        val bench = Exercise(
            id = "ex_bench_pr_sync",
            name = "Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        // 1. Rep-range monotonicity in recompute: 90kg x 10 blocks 85kg x 5 from being 5RM PR
        val repRangeSettings = CalculationSettings(
            repRangePrs = true,
            prMetrics = setOf(com.bearbones.kumalift.domain.model.PrMetricType.WEIGHT)
        )
        val prRepoMono = PersonalRecordRepository(calculationSettingsProvider = { repRangeSettings })
        val w1 = Workout(
            id = "w_m1",
            title = "Day 1",
            startTimeEpochMs = 1700000000000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise("we_1", bench, sets = listOf(SetLog("s1", 1, SetType.NORMAL, 90.0, 10, isCompleted = true)))
            )
        )
        val w2 = Workout(
            id = "w_m2",
            title = "Day 2",
            startTimeEpochMs = 1700100000000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise("we_2", bench, sets = listOf(SetLog("s2", 1, SetType.NORMAL, 85.0, 5, isCompleted = true)))
            )
        )
        prRepoMono.recomputePersonalRecords(listOf(w1, w2), repRangeSettings)
        val monoPrs = prRepoMono.personalRecords.value.filter { it.exerciseId == bench.id }
        assertEquals(1, monoPrs.size)
        assertEquals(90.0, monoPrs.first().weightKg)

        // 2. Single-best mode preserves maxWeight when e1RM PR occurs at lower weight
        val singleSettings = CalculationSettings(
            repRangePrs = false,
            prMetrics = setOf(
                com.bearbones.kumalift.domain.model.PrMetricType.WEIGHT,
                com.bearbones.kumalift.domain.model.PrMetricType.E1RM
            )
        )
        val prRepoSingle = PersonalRecordRepository(calculationSettingsProvider = { singleSettings })
        assertNotNull(prRepoSingle.detectAndRecordPr(bench, 100.0, 1, "s_heavy"))
        val e1rmPr = prRepoSingle.detectAndRecordPr(bench, 90.0, 8, "s_rep")
        assertNotNull(e1rmPr)
        assertEquals("e1RM PR", e1rmPr.prTier)
        val storedSingle = prRepoSingle.personalRecords.value.single()
        assertEquals(100.0, storedSingle.weightKg)
        assertTrue(storedSingle.estimated1RmKg > 110.0)

        // 3. SET_VOLUME PR metric works in both detect and recompute
        val setVolSettings = CalculationSettings(
            repRangePrs = false,
            prMetrics = setOf(com.bearbones.kumalift.domain.model.PrMetricType.SET_VOLUME)
        )
        val prRepoVol = PersonalRecordRepository(calculationSettingsProvider = { setVolSettings })
        assertNotNull(prRepoVol.detectAndRecordPr(bench, 100.0, 3, "sv1"))
        val higherVolPr = prRepoVol.detectAndRecordPr(bench, 70.0, 10, "sv2") // 700 > 300
        assertNotNull(higherVolPr)
        assertEquals("Set Vol PR", higherVolPr.prTier)
    }

    @Test
    fun testUnitConvertersLengthRoundtripAndVolumeRounding() {
        val cm = 180.0
        val inches = com.bearbones.kumalift.core.util.UnitConverters.toDisplayLength(
            cm,
            com.bearbones.kumalift.domain.model.BodyMeasurementUnit.IN
        )
        assertEquals(70.866, inches, 0.01)
        assertEquals(
            cm,
            com.bearbones.kumalift.core.util.UnitConverters.toStorageLengthCm(
                inches,
                com.bearbones.kumalift.domain.model.BodyMeasurementUnit.IN
            ),
            0.001
        )
        assertEquals(2205L, com.bearbones.kumalift.core.util.UnitConverters.toDisplayVolume(1000.0, com.bearbones.kumalift.domain.model.WeightUnit.LB))
    }

    @Test
    fun testFinishWorkoutWithRequireCompletedSetsBlocksEmptyAndUncheckedSessions() {
        val prRepo = PersonalRecordRepository()
        val workoutRepo = WorkoutRepository(prRepository = prRepo)
        val bench = Exercise(
            id = "ex_empty_guard",
            name = "Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )

        // 1. Freestyle workout with 0 exercises cannot finish when completed sets are required
        workoutRepo.startEmptyWorkout("Freestyle Workout")
        assertNull(workoutRepo.finishWorkout(requireCompletedSets = true))
        assertNotNull(workoutRepo.activeWorkout.value)
        assertTrue(workoutRepo.completedWorkouts.value.isEmpty())

        // 2. Exercise added but 0 checked sets is also blocked without discarding entered work
        workoutRepo.addExerciseToActiveWorkout(bench)
        val we = workoutRepo.activeWorkout.value!!.exercises.single()
        assertNull(workoutRepo.finishWorkout(requireCompletedSets = true))
        assertNotNull(workoutRepo.activeWorkout.value)
        assertTrue(workoutRepo.completedWorkouts.value.isEmpty())

        // 3. Completing >= 1 set allows finishing cleanly
        workoutRepo.toggleSetCompletion(we.id, we.sets.first().id) {}
        val finished = workoutRepo.finishWorkout(requireCompletedSets = true)
        assertNotNull(finished)
        assertNull(workoutRepo.activeWorkout.value)
        assertEquals(1, workoutRepo.completedWorkouts.value.size)
        assertEquals(1, finished.totalCompletedSets)
    }

    @Test
    fun testWarmupSetsUsePreviousWarmupOrNullInsteadOfWorkingSetPrev() {
        val workoutRepo = WorkoutRepository(prRepository = PersonalRecordRepository())
        val curl = Exercise(
            id = "ex_hammer_prev",
            name = "Dumbbell Hammer Curl",
            primaryMuscle = MuscleGroup.ARMS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.ISOLATION
        )

        // Session 1: Only working set (12.8 kg x 16), no warmup set completed
        workoutRepo.startEmptyWorkout("Session 1")
        workoutRepo.addExerciseToActiveWorkout(curl)
        val we1 = workoutRepo.activeWorkout.value!!.exercises.single()
        val s1 = we1.sets.first()
        workoutRepo.updateSet(we1.id, s1.id, weightKg = 12.8, reps = 16)
        workoutRepo.toggleSetCompletion(we1.id, s1.id) {}
        assertNotNull(workoutRepo.finishWorkout())

        val routine = com.bearbones.kumalift.domain.model.RoutineBlueprint(
            id = "r_prev_warmup",
            title = "Arms",
            splitCategory = "Upper",
            muscleFocus = "Arms",
            exerciseConfigs = listOf(
                com.bearbones.kumalift.domain.model.RoutineExerciseConfig(
                    exercise = curl,
                    setConfigs = listOf(
                        com.bearbones.kumalift.domain.model.RoutineSetConfig(setNumber = 1, setType = SetType.WARMUP, targetWeightKg = 10.9, targetReps = 12),
                        com.bearbones.kumalift.domain.model.RoutineSetConfig(setNumber = 2, setType = SetType.NORMAL, targetWeightKg = 12.8, targetReps = 16)
                    )
                )
            )
        )

        // Session 2: Warmup PREV must be null (never 12.8 x 16), while Normal PREV is 12.8 x 16
        workoutRepo.startWorkoutFromRoutine(routine)
        val we2 = workoutRepo.activeWorkout.value!!.exercises.single()
        assertNull(we2.sets[0].previousWeightKg)
        assertNull(we2.sets[0].previousReps)
        assertEquals(12.8, we2.sets[1].previousWeightKg)
        assertEquals(16, we2.sets[1].previousReps)

        // Complete warmup 10.9 x 12 and working set in Session 2
        workoutRepo.toggleSetCompletion(we2.id, we2.sets[0].id) {}
        workoutRepo.toggleSetCompletion(we2.id, we2.sets[1].id) {}
        assertNotNull(workoutRepo.finishWorkout())

        // Session 3: Warmup PREV now shows 10.9 x 12 from Session 2 warmup
        workoutRepo.startWorkoutFromRoutine(routine)
        val we3 = workoutRepo.activeWorkout.value!!.exercises.single()
        assertEquals(10.9, we3.sets[0].previousWeightKg)
        assertEquals(12, we3.sets[0].previousReps)
        assertEquals(12.8, we3.sets[1].previousWeightKg)
        assertEquals(16, we3.sets[1].previousReps)
    }
}
