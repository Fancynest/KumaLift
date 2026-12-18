package com.bearbones.kumalift.domain.model

import com.bearbones.kumalift.data.local.SettingsMigration
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.features.library.LibraryFilterState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EquipmentProfileTests {

    @Test
    fun testBoundedSolverSolvesGreedyTrapWhenFiveKgPlateMissing() {
        val trapInventory = listOf(
            PlateItem(25.0, enabled = false, maxPairs = 0),
            PlateItem(20.0, enabled = true, maxPairs = 1),
            PlateItem(15.0, enabled = true, maxPairs = 1),
            PlateItem(10.0, enabled = true, maxPairs = 1),
            PlateItem(5.0, enabled = false, maxPairs = 0),
            PlateItem(2.5, enabled = true, maxPairs = 1)
        )

        // Target 70 kg on 20 kg bar = 25 kg per side.
        // Naive greedy takes 20 + 2.5 = 22.5 (65 kg); bounded DFS must choose 15 + 10 = 25 (70 kg exact).
        val result = PlateCalculator.calculateWithInventory(
            targetWeight = 70.0,
            barWeight = 20.0,
            plateInventory = trapInventory,
            setsOfHandles = 1
        )

        assertTrue(result.isExactMatch)
        assertEquals(70.0, result.totalCalculatedWeightKg, 0.001)
        assertEquals(25.0, result.weightPerSideKg, 0.001)
        assertEquals(listOf(15.0, 10.0), result.platesPerSide.map { it.weightKg })
        assertTrue(result.platesPerSide.all { it.countPerSide == 1 })
    }

    @Test
    fun testBoundedSolverSplitsPairsAcrossTwoAdjustableDumbbells() {
        // 1 pair of 10s (cannot load both DBs simultaneously), 2 pairs of 5s & 2.5s (1/side on each DB)
        val homeInventory = listOf(
            PlateItem(10.0, enabled = true, maxPairs = 1),
            PlateItem(5.0, enabled = true, maxPairs = 2),
            PlateItem(2.5, enabled = true, maxPairs = 2),
            PlateItem(1.25, enabled = true, maxPairs = 2)
        )

        val twoDbResult = PlateCalculator.calculateWithInventory(
            targetWeight = 17.0, // 2 kg handle + 15 kg plates = 7.5 kg/side/DB
            barWeight = 2.0,
            plateInventory = homeInventory,
            setsOfHandles = 2
        )

        assertTrue(twoDbResult.isExactMatch)
        assertEquals(17.0, twoDbResult.totalCalculatedWeightKg, 0.001)
        assertEquals(listOf(5.0, 2.5), twoDbResult.platesPerSide.map { it.weightKg })
        assertEquals(listOf(1, 1), twoDbResult.platesPerSide.map { it.countPerSide })

        // Loading 22 kg on 2 DBs is capped because we lack 2 pairs of 10 kg; loading 1 DB works exact!
        val twoDbHeavy = PlateCalculator.calculateWithInventory(
            targetWeight = 22.0,
            barWeight = 2.0,
            plateInventory = homeInventory,
            setsOfHandles = 2
        )
        assertFalse(twoDbHeavy.isExactMatch)
        assertTrue(twoDbHeavy.isCappedByStock)
        assertEquals(19.5, twoDbHeavy.maxAchievableWeightKg ?: 0.0, 0.001)

        val oneDbHeavy = PlateCalculator.calculateWithInventory(
            targetWeight = 22.0,
            barWeight = 2.0,
            plateInventory = homeInventory,
            setsOfHandles = 1
        )
        assertTrue(oneDbHeavy.isExactMatch)
        assertEquals(listOf(10.0), oneDbHeavy.platesPerSide.map { it.weightKg })
    }

    @Test
    fun testLegacyEquipmentJsonMigrationAndProfileRoundTrip() {
        val legacyJson = """
            {
                "equipment": {
                    "defaultBarId": "women",
                    "platesKg": [
                        {"weight": 20.0, "enabled": true},
                        {"weight": 10.0, "enabled": false}
                    ]
                }
            }
        """.trimIndent()

        val decoded = SettingsMigration.decodeUserSettings(legacyJson)
        assertNotNull(decoded)
        assertEquals("women", decoded.equipment.defaultBarId)
        assertNull(decoded.equipment.platesKg.first().maxPairs)
        val effective = decoded.equipment.effectiveActiveProfile()
        assertEquals("women", effective.defaultBarId)
        assertEquals(2, effective.dumbbellCount)
        assertEquals(DumbbellStyle.FIXED, effective.dumbbellStyle)

        val repo = SettingsRepository(decoded)
        val customProfile = GymEquipmentProfile(
            id = "home_1",
            name = "Home Garage",
            availableEquipment = setOf(Equipment.DUMBBELL, Equipment.BODYWEIGHT),
            dumbbellStyle = DumbbellStyle.LOADABLE,
            dumbbellHandleKg = 2.5,
            dumbbellCount = 1,
            platesKg = GymEquipmentProfile.defaultMetricPlates(mapOf(10.0 to 1, 5.0 to 2))
        )
        repo.addAndActivateEquipmentProfile(customProfile)
        assertEquals("home_1", repo.settings.value.equipment.activeProfileId)
        assertEquals(2, repo.settings.value.equipment.resolvedProfiles().size)

        repo.renameEquipmentProfile("home_1", "Basement Gym")
        assertEquals("Basement Gym", repo.settings.value.equipment.effectiveActiveProfile().name)

        // Cannot delete last remaining profile
        repo.deleteEquipmentProfile("home_1")
        assertEquals(1, repo.settings.value.equipment.resolvedProfiles().size)
        val remainingId = repo.settings.value.equipment.effectiveActiveProfile().id
        repo.deleteEquipmentProfile(remainingId)
        assertEquals(1, repo.settings.value.equipment.resolvedProfiles().size)
    }

    @Test
    fun testSingleDumbbellProfileCapsDefaultImplementCountAndFiltersLibraryAndSmartGym() {
        val dbBench = Exercise(
            id = "ex_db_bench",
            name = "Dumbbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "mid_chest",
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.COMPOUND
        )
        val singleArmDbPress = Exercise(
            id = "ex_sa_db_press",
            name = "Single-Arm Dumbbell Floor Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "mid_chest",
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.COMPOUND
        )
        val cableFly = Exercise(
            id = "ex_cable_fly",
            name = "Cable Chest Fly",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.CABLE,
            movementType = MovementType.ISOLATION
        )
        val pushUp = Exercise(
            id = "ex_pushup",
            name = "Push-Up",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.COMPOUND
        )

        var settings = UserSettings(
            equipment = EquipmentSettings().withProfilesUpdated(
                listOf(
                    GymEquipmentProfile(
                        id = "one_db_home",
                        name = "1 DB Travel",
                        availableEquipment = setOf(Equipment.DUMBBELL, Equipment.BODYWEIGHT),
                        dumbbellStyle = DumbbellStyle.LOADABLE,
                        dumbbellCount = 1
                    )
                ),
                nextActiveProfileId = "one_db_home"
            )
        )

        val workoutRepo = WorkoutRepository(
            prRepository = PersonalRecordRepository(),
            loggingSettingsProvider = { settings.logging },
            equipmentSettingsProvider = { settings.equipment }
        )

        workoutRepo.startEmptyWorkout("Hotel Pump")
        workoutRepo.addExerciseToActiveWorkout(dbBench)
        val loggedSets = workoutRepo.activeWorkout.value!!.exercises.first().sets
        assertTrue(loggedSets.isNotEmpty())
        assertTrue(loggedSets.all { it.implementCount == 1 })

        // Library My Gym filter excludes Cable when Cable is not owned
        val filter = LibraryFilterState(initialOnlyMyGym = true)
        val ownedPool = settings.equipment.effectiveActiveProfile().availableEquipment
        assertTrue(filter.matches(dbBench, ownedPool))
        assertTrue(filter.matches(pushUp, ownedPool))
        assertFalse(filter.matches(cableFly, ownedPool))

        // Smart Gym alternative advisor excludes Cable when constrained to active profile
        val alternatives = SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = dbBench,
            allExercises = listOf(dbBench, singleArmDbPress, cableFly, pushUp),
            allowedEquipment = ownedPool
        )
        assertTrue(alternatives.any { it.exercise.id == "ex_sa_db_press" })
        assertTrue(alternatives.any { it.exercise.id == "ex_pushup" })
        assertFalse(alternatives.any { it.exercise.id == "ex_cable_fly" })
    }

    @Test
    fun testPlateCalculatorBelowBarNotExactAndImperialMicroloads() {
        val belowBar = PlateCalculator.calculateWithInventory(
            targetWeight = 15.0,
            barWeight = 20.0,
            plateInventory = GymEquipmentProfile.defaultMetricPlates(),
            setsOfHandles = 1
        )
        assertFalse(belowBar.isExactMatch)
        assertTrue(belowBar.platesPerSide.isEmpty())
        assertEquals(20.0, belowBar.totalCalculatedWeightKg, 0.001)

        val defaultLb = EquipmentSettings().platesLb
        assertTrue(defaultLb.any { kotlin.math.abs(it.weight - 1.25) < 0.001 })

        val oddFractionalLb = PlateCalculator.calculateWithInventory(
            targetWeight = 136.3,
            barWeight = 45.0,
            plateInventory = defaultLb,
            setsOfHandles = 1
        )
        assertFalse(oddFractionalLb.isExactMatch)
    }

    @Test
    fun testOneDbProfileClampsRoutineStartAndAddSet() {
        val dbCurl = Exercise(
            id = "ex_db_curl_clamp",
            name = "Dumbbell Curl",
            primaryMuscle = MuscleGroup.ARMS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.ISOLATION
        )
        val settings = UserSettings(
            equipment = EquipmentSettings().withProfilesUpdated(
                listOf(
                    GymEquipmentProfile(
                        id = "single_db",
                        name = "Single DB",
                        availableEquipment = setOf(Equipment.DUMBBELL),
                        dumbbellStyle = DumbbellStyle.LOADABLE,
                        dumbbellCount = 1
                    )
                ),
                nextActiveProfileId = "single_db"
            )
        )
        val routine = RoutineBlueprint(
            id = "rt_clamp",
            title = "Arm Day",
            splitCategory = "Split",
            muscleFocus = "ARMS",
            exerciseConfigs = listOf(
                RoutineExerciseConfig(
                    exercise = dbCurl,
                    targetSets = 1,
                    targetReps = 10,
                    targetWeightKg = 12.5,
                    targetImplementCount = 2,
                    setConfigs = listOf(
                        RoutineSetConfig(
                            setNumber = 1,
                            targetReps = 10,
                            targetWeightKg = 12.5,
                            targetImplementCount = 2
                        )
                    )
                )
            )
        )
        val repo = WorkoutRepository(
            prRepository = PersonalRecordRepository(),
            loggingSettingsProvider = { settings.logging },
            equipmentSettingsProvider = { settings.equipment }
        )
        repo.startWorkoutFromRoutine(routine)
        val activeEx = repo.activeWorkout.value!!.exercises.single()
        assertEquals(1, activeEx.sets.single().implementCount)

        repo.addSetToExercise(activeEx.id)
        val afterAdd = repo.activeWorkout.value!!.exercises.single()
        assertEquals(2, afterAdd.sets.size)
        assertTrue(afterAdd.sets.all { it.implementCount == 1 })
    }

    @Test
    fun testQrCompactRoundTripPreservesPerSetImplementCount() {
        val dbRow = Exercise(
            id = "ex_db_row_qr",
            name = "Dumbbell Row",
            primaryMuscle = MuscleGroup.BACK,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.COMPOUND
        )
        val routine = RoutineBlueprint(
            id = "rt_qr_impl",
            title = "Row Split",
            splitCategory = "Pull",
            muscleFocus = "BACK",
            exerciseConfigs = listOf(
                RoutineExerciseConfig(
                    exercise = dbRow,
                    targetSets = 2,
                    targetReps = 10,
                    targetWeightKg = 20.0,
                    targetImplementCount = 2,
                    setConfigs = listOf(
                        RoutineSetConfig(1, 10, 20.0, targetImplementCount = 2),
                        RoutineSetConfig(2, 10, 20.0, targetImplementCount = 1)
                    )
                )
            )
        )
        val pkg = WorkoutPlanShareCodec.fromRoutine(
            routine = routine,
            strings = com.bearbones.kumalift.core.localization.EnStrings,
            profile = ProfileSettings()
        )
        val qr = WorkoutPlanShareCodec.encodeQrCompactPlanCode(pkg)
        val decoded = WorkoutPlanShareCodec.decodePlanInput(qr)
        assertNotNull(decoded)
        val decodedSets = decoded.routines.single().exercises.single().setConfigs
        assertEquals(2, decodedSets[0].targetImplementCount)
        assertEquals(1, decodedSets[1].targetImplementCount)
    }

    @Test
    fun testOnboardingStarterExerciseIdsExistInDataset() {
        val byId = com.bearbones.kumalift.data.local.ExerciseDataset.allExercises.associateBy { it.id }
        val starterIds = listOf(
            "0025", "0047", "0091", "0334", "0201",
            "0652", "0818", "0027", "0380", "0294",
            "0043", "0032", "0085"
        )
        starterIds.forEach { id ->
            assertNotNull(byId[id], "Missing starter exercise id $id in ExerciseDataset")
        }
    }

    @Test
    fun testCustomPlateBarHandleAndNearestVsStockCapped() {
        val customProfile = GymEquipmentProfile(
            id = "custom_home",
            name = "Home Workout",
            availableEquipment = setOf(Equipment.DUMBBELL, Equipment.BARBELL, Equipment.BODYWEIGHT),
            dumbbellStyle = DumbbellStyle.LOADABLE,
            dumbbellHandleKg = 1.5,
            dumbbellCount = 1,
            bars = listOf(BarEquipment("b_custom", "12 kg", 12.0)),
            defaultBarId = "b_custom",
            platesKg = listOf(
                PlateItem(2.5, enabled = true, maxPairs = 4),
                PlateItem(1.5, enabled = true, maxPairs = 2),
                PlateItem(1.25, enabled = true, maxPairs = 4),
                PlateItem(0.5, enabled = true, maxPairs = 4)
            )
        )
        // Custom 1.5 kg plate solves 4.5 kg on 1.5 kg DB handle exactly: 1.5 + 2*(1.5)
        val exactDb = PlateCalculator.calculateWithInventory(
            targetWeight = 4.5,
            barWeight = customProfile.handleWeight(WeightUnit.KG),
            plateInventory = customProfile.platesKg,
            setsOfHandles = 1
        )
        assertTrue(exactDb.isExactMatch)
        assertEquals(listOf(1.5), exactDb.platesPerSide.map { it.weightKg })

        // Unreachable fractional target within stock ceiling is NOT capped by stock
        val nonExactWithinStock = PlateCalculator.calculateWithInventory(
            targetWeight = 12.8,
            barWeight = 1.5,
            plateInventory = listOf(
                PlateItem(2.5, enabled = true, maxPairs = 4),
                PlateItem(1.25, enabled = true, maxPairs = 4),
                PlateItem(0.5, enabled = true, maxPairs = 4)
            ),
            setsOfHandles = 1
        )
        assertFalse(nonExactWithinStock.isExactMatch)
        assertFalse(nonExactWithinStock.isCappedByStock)
        assertEquals(12.5, nonExactWithinStock.totalCalculatedWeightKg, 0.001)
        assertEquals(35.5, nonExactWithinStock.maxAchievableWeightKg!!, 0.001)

        // Over-stock target flags isCappedByStock == true
        val overStock = PlateCalculator.calculateWithInventory(
            targetWeight = 50.0,
            barWeight = 1.5,
            plateInventory = listOf(
                PlateItem(2.5, enabled = true, maxPairs = 4),
                PlateItem(1.25, enabled = true, maxPairs = 4),
                PlateItem(0.5, enabled = true, maxPairs = 4)
            ),
            setsOfHandles = 1
        )
        assertFalse(overStock.isExactMatch)
        assertTrue(overStock.isCappedByStock)
        assertEquals(35.5, overStock.totalCalculatedWeightKg, 0.001)
    }

    @Test
    fun testGramPrecisionSeparatedStocksAndSecondHandle() {
        val profile = GymEquipmentProfile(
            id = "gram_test",
            name = "Home",
            availableEquipment = setOf(Equipment.BARBELL, Equipment.DUMBBELL),
            dumbbellStyle = DumbbellStyle.LOADABLE,
            dumbbellCount = 2,
            dumbbellHandleKg = 0.236,
            dumbbellHandle2Kg = 1.5,
            platesKg = listOf(PlateItem(20.0, enabled = true, maxPairs = 2)),
            dumbbellPlatesKg = listOf(PlateItem(1.5, enabled = true, maxPairs = 4))
        )

        // 1. 1-gram precision handle (236g) is not clamped to 0.25 or rounded
        assertEquals(0.236, profile.handleWeight(WeightUnit.KG), 0.0001)
        assertEquals(1.5, profile.effectiveHandleWeight(WeightUnit.KG, stickIndex = 1), 0.0001)
        assertTrue(profile.hasDistinctSecondHandle(WeightUnit.KG))

        val dbSol = PlateCalculator.calculateWithInventory(
            targetWeight = 3.236,
            barWeight = profile.effectiveHandleWeight(WeightUnit.KG, stickIndex = 0),
            plateInventory = profile.platesForEquipment(WeightUnit.KG, isDumbbell = true),
            setsOfHandles = 1
        )
        assertTrue(dbSol.isExactMatch)
        assertEquals(3.236, dbSol.totalCalculatedWeightKg, 0.0001)
        assertEquals(listOf(1.5), dbSol.platesPerSide.map { it.weightKg })

        // 2. Barbell and Dumbbell plate stocks are separated
        assertEquals(listOf(20.0), profile.platesForEquipment(WeightUnit.KG, isDumbbell = false).map { it.weight })
        assertEquals(listOf(1.5), profile.platesForEquipment(WeightUnit.KG, isDumbbell = true).map { it.weight })
    }
}
