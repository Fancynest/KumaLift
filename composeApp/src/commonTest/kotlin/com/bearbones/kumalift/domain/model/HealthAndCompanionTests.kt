package com.bearbones.kumalift.domain.model

import com.bearbones.kumalift.core.bluetooth.BleHeartRateManager
import com.bearbones.kumalift.core.health.HealthSyncManager
import com.bearbones.kumalift.core.smartwatch.SmartwatchCompanionManager
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HealthAndCompanionTests {

    @Test
    fun testCalorieEstimationFormula() {
        // 60 minutes, 80kg bodyweight, 4.5 MET
        // 4.5 * 80 * 1.0 = 360.0 kcal
        val cal60 = WorkoutHealthRecord.estimateCalories(durationMinutes = 60.0, bodyWeightKg = 80.0)
        assertEquals(360.0, cal60)

        // 30 minutes, 70kg bodyweight, 4.5 MET
        // 4.5 * 70 * 0.5 = 157.5 kcal
        val cal30 = WorkoutHealthRecord.estimateCalories(durationMinutes = 30.0, bodyWeightKg = 70.0)
        assertEquals(157.5, cal30)

        // 0 or negative duration returns 0
        assertEquals(0.0, WorkoutHealthRecord.estimateCalories(0.0))
        assertEquals(0.0, WorkoutHealthRecord.estimateCalories(-15.0))
    }

    @Test
    fun testHealthSyncManagerContract() = runBlocking {
        assertNotNull(HealthSyncManager.platformType)
        val initialStatus = HealthSyncManager.getStatus()
        assertNotNull(initialStatus)

        val record = WorkoutHealthRecord(
            workoutId = "w_test_123",
            title = "Chest & Triceps",
            startTimeEpochMs = 1700000000000L,
            endTimeEpochMs = 1700003600000L,
            activeDurationSeconds = 3600L,
            estimatedCaloriesBurned = 350.0,
            totalTonnageKg = 4200.0,
            totalSetsCompleted = 16
        )

        val result = HealthSyncManager.syncWorkout(record)
        assertTrue(result.isSuccess)
        assertTrue(result.syncDetails.isNotEmpty())
    }

    @Test
    fun testSmartwatchCompanionLifecycle() {
        assertNotNull(SmartwatchCompanionManager.deviceType)

        // Initial connection state
        SmartwatchCompanionManager.disconnect()
        assertEquals(SmartwatchConnectionStatus.DISCONNECTED, SmartwatchCompanionManager.connectionStatus.value)

        // Connect
        SmartwatchCompanionManager.connect()
        assertEquals(SmartwatchConnectionStatus.CONNECTED, SmartwatchCompanionManager.connectionStatus.value)

        // Payload snapshot validation
        val payload = SmartwatchWorkoutPayload(
            workoutId = "w_123",
            workoutTitle = "Leg Day",
            currentExerciseName = "Barbell Back Squat",
            currentSetNumber = 3,
            totalSetsForExercise = 4,
            targetWeightKg = 100.0,
            targetReps = 8,
            isRestTimerActive = true,
            restSecondsRemaining = 45,
            elapsedWorkoutSeconds = 1200L
        )
        SmartwatchCompanionManager.sendActiveWorkoutUpdate(payload)
        SmartwatchCompanionManager.sendRestTimerTick(45)
        SmartwatchCompanionManager.sendHapticPulse()

        // Event listener dispatch
        var receivedEvent: SmartwatchSyncEvent? = null
        SmartwatchCompanionManager.registerEventListener { event ->
            receivedEvent = event
        }

        val testEvent = SmartwatchSyncEvent(
            action = SmartwatchSyncEvent.ACTION_COMPLETE_SET,
            timestampEpochMs = 1700000000000L,
            heartRateBpm = 142
        )
        SmartwatchCompanionManager.dispatchIncomingEvent(testEvent)
        assertEquals(testEvent, receivedEvent)

        SmartwatchCompanionManager.unregisterEventListener()
        SmartwatchCompanionManager.disconnect()
        assertEquals(SmartwatchConnectionStatus.DISCONNECTED, SmartwatchCompanionManager.connectionStatus.value)
    }

    @Test
    fun testSmartwatchSettingsDefaults() {
        val settings = SmartwatchSettings()
        assertTrue(settings.liveTimerSync)
        assertTrue(settings.hapticAlertsOnWatch)
        assertTrue(settings.autoConnectOnWorkoutStart)
    }

    @Test
    fun testBleHeartRateManagerLifecycle() {
        BleHeartRateManager.disconnect()
        assertNull(BleHeartRateManager.connectedDevice.value)
        assertNull(BleHeartRateManager.currentHeartRateBpm.value)

        BleHeartRateManager.startScan()
        assertTrue(BleHeartRateManager.isScanning.value)
        assertTrue(BleHeartRateManager.discoveredDevices.value.isNotEmpty())

        val target = BleHeartRateManager.discoveredDevices.value.first()
        BleHeartRateManager.connect(target)
        assertFalse(BleHeartRateManager.isScanning.value)
        assertEquals(target, BleHeartRateManager.connectedDevice.value)
        assertNotNull(BleHeartRateManager.currentHeartRateBpm.value)

        BleHeartRateManager.disconnect()
        assertNull(BleHeartRateManager.connectedDevice.value)
        assertNull(BleHeartRateManager.currentHeartRateBpm.value)
    }

    @Test
    fun testEstimateCaloriesRoundsCleanlyAndGuardsInvalidInput() {
        // 4.5 MET * 75.0 kg * (50 / 60) h = 281.25 -> rounds cleanly to 1 decimal place (281.3)
        assertEquals(281.3, WorkoutHealthRecord.estimateCalories(durationMinutes = 50.0, bodyWeightKg = 75.0))
        assertEquals(0.0, WorkoutHealthRecord.estimateCalories(durationMinutes = Double.NaN, bodyWeightKg = 75.0))
        assertEquals(0.0, WorkoutHealthRecord.estimateCalories(durationMinutes = 30.0, bodyWeightKg = Double.POSITIVE_INFINITY))
        assertEquals(0.0, WorkoutHealthRecord.estimateCalories(durationMinutes = 30.0, intensityMet = -2.0))
    }

    @Test
    fun testStrengthLevelEvaluatorAndBirthYearParsing() {
        val bench = Exercise(
            id = "ex_bench",
            name = "Barbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND,
            currentPrWeightKg = 90.0,
            currentPrReps = 5
        )
        // Incomplete profile: 1/3 (only sex set)
        val partial = StrengthLevelEvaluator.evaluate(
            exercise = bench,
            profile = ProfileSettings(sex = AthleteSex.MALE)
        )
        assertEquals(1, partial.completedFieldsCount)
        assertNull(partial.tier)

        // Complete male 75kg profile with birthday string containing year -> 3/3 + Intermediate/Advanced tier
        val complete = StrengthLevelEvaluator.evaluate(
            exercise = bench,
            profile = ProfileSettings(
                sex = AthleteSex.MALE,
                birthday = "15 January 1999",
                bodyweightKg = 75.0
            )
        )
        assertEquals(3, complete.completedFieldsCount)
        assertEquals(1999, StrengthLevelEvaluator.extractBirthYear("15 January 1999"))
        assertNotNull(complete.tier)
        assertTrue(complete.bodyweightRatio!! > 1.0)

        // Complete profile with 0 PR -> 3/3 complete, tier remains null cleanly
        val noPr = StrengthLevelEvaluator.evaluate(
            exercise = bench.copy(currentPrWeightKg = null, currentPrReps = null),
            profile = ProfileSettings(
                sex = AthleteSex.FEMALE,
                birthYear = 2001,
                bodyweightKg = 55.0
            )
        )
        assertEquals(3, noPr.completedFieldsCount)
        assertNull(noPr.tier)
    }
}
