package com.bearbones.kumalift.qa

import com.bearbones.kumalift.core.localization.EnStrings
import com.bearbones.kumalift.core.localization.IdStrings
import com.bearbones.kumalift.core.timer.RestTimer
import com.bearbones.kumalift.core.util.OneRepMaxCalculator
import com.bearbones.kumalift.core.util.VolumeCalculator
import com.bearbones.kumalift.data.local.ExerciseDataset
import com.bearbones.kumalift.data.local.SettingsMigration
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExerciseLoggingType
import com.bearbones.kumalift.domain.model.ExperienceLevel
import com.bearbones.kumalift.domain.model.HealthSettings
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.MuscleVolumeCalculator
import com.bearbones.kumalift.domain.model.ProfileSettings
import com.bearbones.kumalift.domain.model.ProgressionAdvisor
import com.bearbones.kumalift.domain.model.RoutineExerciseConfig
import com.bearbones.kumalift.domain.model.RoutineSetConfig
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.StrengthLevelEvaluator
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.WorkoutExercise
import com.bearbones.kumalift.domain.model.WorkoutWidgetSnapshot
import com.bearbones.kumalift.domain.model.WorkoutWidgetSnapshotCalculator
import com.bearbones.kumalift.domain.model.skippedOnboardingSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.datetime.TimeZone
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Phase 1 QA regression tests reproducing confirmed KumaLift bugs.
 * Ignored during Phase 1 audit freeze; un-ignore per bug during Phase 2 fixes.
 */
class BugRegressionCommonTests {

    private fun sampleExercise(id: String = "ex_bench") = Exercise(
        id = id,
        name = "Barbell Bench Press",
        primaryMuscle = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL,
        movementType = MovementType.COMPOUND
    )

    @Test
    fun bug010_weeklyWidgetSnapshot_mustExcludeFutureWorkouts() {
        val nowMs = 1_796_964_000_000L
        val futureMs = nowMs + 14L * 86_400_000L
        val futureWorkout = Workout(
            id = "w_future",
            title = "Future Session",
            startTimeEpochMs = futureMs,
            endTimeEpochMs = futureMs + 3_600_000L,
            durationSeconds = 3600L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_1",
                    exercise = sampleExercise(),
                    sets = listOf(SetLog(id = "s1", setNumber = 1, weightKg = 80.0, reps = 8, isCompleted = true))
                )
            )
        )

        val settings = UserSettings()
        val adherence = com.bearbones.kumalift.domain.model.WeeklyAdherenceCalculator.calculate(
            completedWorkouts = listOf(futureWorkout),
            programs = emptyList(),
            routines = emptyList(),
            scheduledEvents = emptyList(),
            firstDayOfWeek = settings.units.firstDayOfWeek,
            fallbackDaysPerWeek = settings.profile.trainingDaysPerWeek,
            nowEpochMs = nowMs,
            timeZone = TimeZone.UTC
        )
        assertEquals(0, adherence.completedSessionsCount, "BUG-010: future workouts must not count in WeeklyAdherenceCalculator")

        val snapshot = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = null,
            completedWorkouts = listOf(futureWorkout),
            personalRecords = emptyList(),
            programs = emptyList(),
            routines = emptyList(),
            scheduledEvents = emptyList(),
            settings = settings,
            strings = EnStrings,
            nowEpochMs = nowMs,
            timeZone = TimeZone.UTC
        ) as WorkoutWidgetSnapshot.Idle

        assertEquals(adherence.completedSessionsCount, snapshot.weeklyCompletedWorkouts)
        assertEquals(adherence.targetWeeklyDays, snapshot.weeklyTargetWorkouts)
        assertEquals(0, snapshot.weeklyCompletedWorkouts, "BUG-010: future workouts must not inflate current week count")
        assertTrue(snapshot.weeklyDays.none { it.isCompleted }, "BUG-010: future workouts must not mark current weekday dots done")
    }

    @Test
    fun bug011_workoutTotalVolumeKg_mustMatchVolumeCalculatorSettings() {
        val ex = sampleExercise()
        val workout = Workout(
            id = "w_vol",
            title = "Mixed Sets",
            startTimeEpochMs = 1_796_900_000_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_vol",
                    exercise = ex,
                    sets = listOf(
                        SetLog(id = "s_warm", setNumber = 1, setType = SetType.WARMUP, weightKg = 60.0, reps = 10, isCompleted = true),
                        SetLog(id = "s_drop", setNumber = 2, setType = SetType.DROP, weightKg = 40.0, reps = 10, isCompleted = true)
                    )
                )
            )
        )
        val settings = CalculationSettings(includeWarmupInVolume = true, includeDropSetsInVolume = false)
        val settingsAwareVolume = VolumeCalculator.calculateWorkoutVolumeKg(workout, settings)

        assertEquals(
            settingsAwareVolume,
            workout.totalVolumeKg(settings),
            "BUG-011: Workout.totalVolumeKg(settings) must match VolumeCalculator.calculateWorkoutVolumeKg"
        )
        assertEquals(600.0, settingsAwareVolume, 0.001)

        // MuscleVolumeCalculator must respect CalculationSettings too
        val muscleStats = MuscleVolumeCalculator.calculateWeeklyVolume(
            completedWorkouts = listOf(workout),
            currentEpochMs = 1_796_900_100_000L,
            calcSettings = settings
        )
        assertEquals(1, muscleStats[MuscleGroup.CHEST]?.weeklySets)
        assertEquals(600.0, muscleStats[MuscleGroup.CHEST]?.totalVolumeKg ?: 0.0, 0.001)

        // Weekly Volume chart aggregates same-week sessions into one weekly tonnage bucket
        val sameWeekSecond = workout.copy(id = "w_vol_2", startTimeEpochMs = 1_796_900_000_000L + 86_400_000L)
        val buckets = VolumeCalculator.aggregateWeeklyVolumeBuckets(
            workouts = listOf(workout, sameWeekSecond),
            calcSettings = settings,
            timeZone = TimeZone.UTC
        )
        assertEquals(1, buckets.size)
        assertEquals(2, buckets.first().sessionCount)
        assertEquals(1200.0, buckets.first().totalVolumeKg, 0.001)
    }

    @Test
    fun bug011_setLogEstimated1Rm_mustMatchConfiguredMaxRepsThreshold() {
        val highRepSet = SetLog(id = "s_20", setNumber = 1, weightKg = 100.0, reps = 20, isCompleted = true)
        val calculator1Rm = OneRepMaxCalculator.calculate(weightKg = 100.0, reps = 20, maxReps = 10)
        assertEquals(
            calculator1Rm,
            highRepSet.estimated1RmEpley,
            "BUG-011: SetLog.estimated1RmEpley ignores maxReps threshold enforced by OneRepMaxCalculator"
        )
        assertEquals(0.0, highRepSet.estimated1RmEpley, 0.001)
    }

    @Test
    fun bug012_progressionAdvice_mustNotHardcodeKgUnitString() {
        val ex = sampleExercise()
        val prevSets = listOf(
            SetLog(id = "s1", setNumber = 1, weightKg = 60.0, reps = 10, rpe = 7.0, isCompleted = true),
            SetLog(id = "s2", setNumber = 2, weightKg = 60.0, reps = 10, rpe = 7.0, isCompleted = true)
        )
        val lbAdvice = ProgressionAdvisor.advise(
            exercise = ex,
            previousSets = prevSets,
            currentWeightKg = 60.0,
            trainingGoal = TrainingGoal.HYPERTROPHY,
            weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.LB
        )
        assertTrue(
            lbAdvice.messageEn.contains("lb", ignoreCase = true),
            "BUG-012: ProgressionAdvice must show 'lb' when WeightUnit.LB is active (${lbAdvice.messageEn})"
        )
        assertFalse(
            lbAdvice.messageEn.contains("kg", ignoreCase = true) || lbAdvice.messageId.contains("kg", ignoreCase = true),
            "BUG-012: ProgressionAdvice hardcodes metric 'kg' in LB mode (${lbAdvice.messageEn})"
        )

        // Date formatting respects AppLanguage localization
        assertEquals(
            "Hari ini",
            com.bearbones.kumalift.core.util.formatShortEpochDate(0L, language = com.bearbones.kumalift.domain.model.AppLanguage.ID)
        )
        val mayEpochMs = 1_778_587_200_000L // 2026-05-12T12:00:00Z
        assertTrue(
            com.bearbones.kumalift.core.util.formatShortEpochDate(
                mayEpochMs,
                language = com.bearbones.kumalift.domain.model.AppLanguage.ID,
                timeZone = TimeZone.UTC
            ).startsWith("Mei")
        )
    }

    @Test
    fun bug012_strengthLevelEvaluator_defaultCurrentYearMustWorkPast2026() {
        val liveBirth = StrengthLevelEvaluator.extractBirthYear(birthday = "2021-05-01")
        assertEquals(2021, liveBirth)
        val future2027Birth = StrengthLevelEvaluator.extractBirthYear(birthday = "2022-05-01", currentYear = 2027)
        assertEquals(2022, future2027Birth, "BUG-012: StrengthLevelEvaluator must support years after 2026")
        val future2036Birth = StrengthLevelEvaluator.extractBirthYear(birthday = "2031-05-01", currentYear = 2036)
        assertEquals(2031, future2036Birth, "BUG-012: StrengthLevelEvaluator regex must support 2030+ birth years")
    }

    @Test
    fun bug013_restTimerAddTime_mustRefreshHeaderDurationLabel() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val timer = RestTimer(scope)
            timer.start(seconds = 15, exerciseName = "Plank · 00:15")
            timer.addSeconds(30)
            val updated = timer.state.value
            assertEquals(45, updated.totalSeconds)
            assertEquals(
                "Plank · 00:45",
                updated.exerciseName,
                "BUG-013: Floating timer header remained frozen at '${updated.exerciseName}' after +30s extension"
            )
            // Un-suffixed exercise names remain unchanged
            val exTimer = RestTimer(scope)
            exTimer.start(seconds = 60, exerciseName = "Bench Press")
            exTimer.addSeconds(30)
            assertEquals("Bench Press", exTimer.state.value.exerciseName)
            exTimer.stop()
            timer.stop()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun bug015_deadSettingsBirthdayUnlockAndHealthSyncGuards() {
        // 1. Profile birthday edit unlock (explicitBirthYear = null when birthday changes)
        val initialYear = StrengthLevelEvaluator.extractBirthYear(
            birthday = "1998-04-12",
            explicitBirthYear = 1998
        )
        assertEquals(1998, initialYear)
        val updatedYear = StrengthLevelEvaluator.extractBirthYear(
            birthday = "2001-09-20",
            explicitBirthYear = null
        )
        assertEquals(2001, updatedYear)

        // 2. FirstDayOfWeek.SATURDAY has distinct day labels (Sat/Sun/Mon vs Sab/Min/Sen)
        val enDays = EnStrings.dayNamesShort
        val idDays = IdStrings.dayNamesShort
        assertEquals(3, listOf(enDays[0], enDays[5], enDays[6]).distinct().size)
        assertEquals(3, listOf(idDays[0], idDays[5], idDays[6]).distinct().size)

        // 3. HealthSync auto/manual guards must NOT bypass when profile metrics are null
        val disabledHealthNullMetrics = UserSettings(
            profile = ProfileSettings(bodyweightKg = null, heightCm = null),
            health = HealthSettings(healthEnabled = false, syncBodyMetrics = false, readBodyWeight = false)
        )
        assertFalse(
            com.bearbones.kumalift.features.settings.shouldAutoSyncBodyMetrics(disabledHealthNullMetrics),
            "BUG-015: null profile metrics must not bypass disabled healthEnabled toggle"
        )
        assertFalse(
            com.bearbones.kumalift.features.settings.canExecuteManualBodySync(disabledHealthNullMetrics)
        )
        val enabledHealth = disabledHealthNullMetrics.copy(
            health = HealthSettings(healthEnabled = true, syncBodyMetrics = true)
        )
        assertTrue(com.bearbones.kumalift.features.settings.shouldAutoSyncBodyMetrics(enabledHealth))

        // 4. Smart superset scrolling advances circularly to next incomplete exercise in same superset
        val ssExercises = listOf(
            WorkoutExercise(
                id = "we1",
                exercise = sampleExercise(),
                supersetGroupId = "A",
                sets = listOf(SetLog(id = "s1", setNumber = 1, weightKg = 60.0, reps = 8, isCompleted = true))
            ),
            WorkoutExercise(
                id = "we2",
                exercise = sampleExercise(),
                supersetGroupId = null,
                sets = listOf(SetLog(id = "s2", setNumber = 1, weightKg = 40.0, reps = 10, isCompleted = false))
            ),
            WorkoutExercise(
                id = "we3",
                exercise = sampleExercise(),
                supersetGroupId = "A",
                sets = listOf(SetLog(id = "s3", setNumber = 1, weightKg = 20.0, reps = 12, isCompleted = false))
            )
        )
        assertEquals(
            2,
            com.bearbones.kumalift.features.logger.findNextSupersetScrollTargetIndex(ssExercises, "we1")
        )
        assertNull(
            com.bearbones.kumalift.features.logger.findNextSupersetScrollTargetIndex(ssExercises, "we2")
        )
    }

    @Test
    fun bug016_muscleVolumeCalculator_mustExcludeFutureWorkouts() {
        val nowMs = 1_796_964_000_000L
        val futureMs = nowMs + 7L * 86_400_000L
        val futureWorkout = Workout(
            id = "w_mv_future",
            title = "Future Push",
            startTimeEpochMs = futureMs,
            endTimeEpochMs = futureMs + 1_800_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_mv",
                    exercise = sampleExercise(),
                    sets = listOf(SetLog(id = "s1", setNumber = 1, weightKg = 80.0, reps = 8, isCompleted = true))
                )
            )
        )
        val stats = MuscleVolumeCalculator.calculateWeeklyVolume(
            completedWorkouts = listOf(futureWorkout),
            currentEpochMs = nowMs
        )
        assertEquals(
            0,
            stats[MuscleGroup.CHEST]?.weeklySets ?: 0,
            "BUG-016: MuscleVolumeCalculator has no upper time bound <= currentEpochMs"
        )
        // Verify local midnight calculation helper produces bounded wait duration for midnight rollover ticker
        val waitMs = com.bearbones.kumalift.core.util.millisUntilNextLocalMidnight(
            nowInstant = kotlinx.datetime.Instant.fromEpochMilliseconds(nowMs),
            timeZone = TimeZone.UTC
        )
        assertTrue(waitMs in 1_000L..86_400_250L)
    }

    @Test
    fun bug018_heightLabelAndValidationHint_mustNotDuplicateUnits() {
        val labelCmEn = com.bearbones.kumalift.core.util.formatBodyHeightFieldLabel(
            EnStrings,
            com.bearbones.kumalift.domain.model.BodyMeasurementUnit.CM
        )
        val labelInEn = com.bearbones.kumalift.core.util.formatBodyHeightFieldLabel(
            EnStrings,
            com.bearbones.kumalift.domain.model.BodyMeasurementUnit.IN
        )
        val labelInId = com.bearbones.kumalift.core.util.formatBodyHeightFieldLabel(
            IdStrings,
            com.bearbones.kumalift.domain.model.BodyMeasurementUnit.IN
        )
        assertEquals("Height (cm)", labelCmEn)
        assertEquals("Height (in)", labelInEn)
        assertEquals("Tinggi Badan (inci)", labelInId)

        val validation = com.bearbones.kumalift.core.util.validateBodyMetricInputs(
            weightRaw = "75",
            heightRaw = "999",
            weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
            lengthUnit = com.bearbones.kumalift.domain.model.BodyMeasurementUnit.IN
        )
        assertFalse(validation.isValid)
        assertFalse(validation.weightInvalid)
        assertTrue(validation.heightInvalid)

        val errorHint = com.bearbones.kumalift.core.util.resolveBodyMetricErrorHint(
            strings = EnStrings,
            weightInvalid = validation.weightInvalid,
            heightInvalid = validation.heightInvalid,
            lengthUnit = com.bearbones.kumalift.domain.model.BodyMeasurementUnit.IN
        )
        assertEquals(EnStrings.enterValidHeightHint(isInches = true), errorHint)
        assertFalse(errorHint?.contains("weight", ignoreCase = true) == true)
    }

    @Test
    fun sortRoutinesByScheduleDay_followsWeekdayOrder() {
        val sample = listOf(
            com.bearbones.kumalift.domain.model.RoutineBlueprint(id = "r_sat", title = "Sat", splitCategory = "Legs", muscleFocus = "Legs", estimatedDurationMinutes = 60, targetRpeTier = "Heavy", scheduledDays = listOf(6)),
            com.bearbones.kumalift.domain.model.RoutineBlueprint(id = "r_unsched", title = "Free", splitCategory = "Full", muscleFocus = "Full", estimatedDurationMinutes = 45, targetRpeTier = "Moderate", scheduledDays = emptyList()),
            com.bearbones.kumalift.domain.model.RoutineBlueprint(id = "r_fri", title = "Fri", splitCategory = "Pull", muscleFocus = "Back", estimatedDurationMinutes = 60, targetRpeTier = "Heavy", scheduledDays = listOf(5)),
            com.bearbones.kumalift.domain.model.RoutineBlueprint(id = "r_mon", title = "Mon", splitCategory = "Upper", muscleFocus = "Upper", estimatedDurationMinutes = 60, targetRpeTier = "Heavy", scheduledDays = listOf(1)),
            com.bearbones.kumalift.domain.model.RoutineBlueprint(id = "r_thu", title = "Thu", splitCategory = "Push", muscleFocus = "Push", estimatedDurationMinutes = 60, targetRpeTier = "Heavy", scheduledDays = listOf(4))
        )
        assertEquals(
            listOf("r_mon", "r_thu", "r_fri", "r_sat", "r_unsched"),
            com.bearbones.kumalift.features.routines.sortRoutinesByScheduleDay(sample, com.bearbones.kumalift.domain.model.FirstDayOfWeek.MONDAY).map { it.id }
        )
        assertEquals(
            listOf("r_sat", "r_mon", "r_thu", "r_fri", "r_unsched"),
            com.bearbones.kumalift.features.routines.sortRoutinesByScheduleDay(sample, com.bearbones.kumalift.domain.model.FirstDayOfWeek.SATURDAY).map { it.id }
        )
    }

    @Test
    fun emptyProgramActiveDaysDoNotLeakWhenAnotherProgramHasScheduledRoutines() {
        val emptyDefaultProg = com.bearbones.kumalift.domain.model.TrainingProgram.DEFAULT_HYPERTROPHY // activeDays = [1, 3, 5] (Mon/Wed/Fri)
        val pplProg = com.bearbones.kumalift.domain.model.TrainingProgram(
            id = "prog_ppl",
            name = "PPL",
            activeDays = listOf(1, 4, 5)
        )
        val scheduledRoutines = listOf(
            com.bearbones.kumalift.domain.model.RoutineBlueprint(id = "r_mon", programId = "prog_ppl", title = "Upper", splitCategory = "Upper", muscleFocus = "Upper", scheduledDays = listOf(1)),
            com.bearbones.kumalift.domain.model.RoutineBlueprint(id = "r_thu", programId = "prog_ppl", title = "Push", splitCategory = "Push", muscleFocus = "Push", scheduledDays = listOf(4)),
            com.bearbones.kumalift.domain.model.RoutineBlueprint(id = "r_fri", programId = "prog_ppl", title = "Pull", splitCategory = "Pull", muscleFocus = "Pull", scheduledDays = listOf(5)),
            com.bearbones.kumalift.domain.model.RoutineBlueprint(id = "r_sat", programId = "prog_ppl", title = "Legs", splitCategory = "Legs", muscleFocus = "Legs", scheduledDays = listOf(6))
        )
        val programs = listOf(emptyDefaultProg, pplProg)
        // Must count 4 days (Mon/Thu/Fri/Sat), NOT add phantom Wed (3) from emptyDefaultProg
        assertEquals(
            4,
            com.bearbones.kumalift.domain.model.resolveWeeklyTargetDays(programs = programs, routines = scheduledRoutines, fallbackDaysPerWeek = 3)
        )
        assertTrue(com.bearbones.kumalift.domain.model.fallbackActiveDaysPrograms(programs, scheduledRoutines).isEmpty())
        assertEquals(programs, com.bearbones.kumalift.domain.model.fallbackActiveDaysPrograms(programs, emptyList()))
    }

    @Test
    fun bodyweightZeroWeightTriggersMaxRepsPrAndCoexistsWithWeightedPr() {
        val pushUp = Exercise(
            id = "ex_pushup",
            name = "Push-up",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.COMPOUND
        )
        val bench = sampleExercise(id = "ex_bench_bw_guard")
        val prRepo = com.bearbones.kumalift.data.repository.PersonalRecordRepository(
            calculationSettingsProvider = { CalculationSettings(repRangePrs = false) }
        )

        // Barbell at 0 kg must never trigger a bodyweight Max Reps PR
        assertNull(prRepo.detectAndRecordPr(bench, weightKg = 0.0, reps = 15, sourceSetId = "s_b0"))

        // First bodyweight 0 kg set establishes Max Reps PR
        val pr1 = prRepo.detectAndRecordPr(pushUp, weightKg = 0.0, reps = 15, sourceSetId = "s_p1")
        kotlin.test.assertNotNull(pr1)
        assertEquals("Max Reps PR", pr1.prTier)
        assertEquals(0.0, pr1.weightKg)
        assertEquals(15, pr1.reps)

        // Lower reps do not beat 15
        assertNull(prRepo.detectAndRecordPr(pushUp, weightKg = 0.0, reps = 12, sourceSetId = "s_p2"))

        // Higher reps beat and replace Max Reps PR
        val pr2 = prRepo.detectAndRecordPr(pushUp, weightKg = 0.0, reps = 22, sourceSetId = "s_p3")
        kotlin.test.assertNotNull(pr2)
        assertEquals(22, pr2.reps)
        assertEquals(1, prRepo.personalRecords.value.count { it.exerciseId == pushUp.id })

        // Weighted set records 1RM PR while preserving unweighted Max Reps PR
        val weightedPr = prRepo.detectAndRecordPr(pushUp, weightKg = 10.0, reps = 8, sourceSetId = "s_p4")
        kotlin.test.assertNotNull(weightedPr)
        assertEquals(2, prRepo.personalRecords.value.count { it.exerciseId == pushUp.id })
        assertTrue(prRepo.personalRecords.value.any { it.prTier == "Max Reps PR" && it.reps == 22 })
    }

    @Test
    fun isometricExercisesTrackDurationSecondsCountdownAndDurationPr() {
        val plank = Exercise(
            id = "2135",
            name = "Weighted Front Plank",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION,
            loggingType = ExerciseLoggingType.TIME
        )
        val unflaggedBuiltInBench = Exercise(
            id = "0025",
            name = "Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        val twistPlank = Exercise(
            id = "0464",
            name = "Front Plank With Twist",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION
        )
        val unflaggedCustomHang = Exercise(
            id = "custom_dead_hang",
            name = "Dead Hang",
            primaryMuscle = MuscleGroup.BACK,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION
        )
        assertTrue(plank.isIsometricTimed())
        assertFalse(unflaggedBuiltInBench.isIsometricTimed(), "Non-overridden built-ins stay REPS")
        assertFalse(twistPlank.isIsometricTimed())
        assertFalse(unflaggedCustomHang.isIsometricTimed(), "Custom exercises must not guess TIME from exercise name")

        // ProgressionAdvisor stays Baseline for timed isometric holds instead of barbell rep progression
        val advice = ProgressionAdvisor.advise(
            exercise = plank,
            previousSets = listOf(SetLog("s0", 1, weightKg = 0.0, reps = null, durationSeconds = 45, isCompleted = true)),
            currentWeightKg = 0.0,
            trainingGoal = TrainingGoal.HYPERTROPHY
        )
        assertTrue(advice is com.bearbones.kumalift.domain.model.ProgressionAdvice.Baseline)

        val prRepo = com.bearbones.kumalift.data.repository.PersonalRecordRepository(
            calculationSettingsProvider = { CalculationSettings(repRangePrs = false) }
        )
        val workoutRepo = com.bearbones.kumalift.data.repository.WorkoutRepository(prRepository = prRepo)
        workoutRepo.startEmptyWorkout("Core Day")
        workoutRepo.addExerciseToActiveWorkout(plank)
        val activeWe = workoutRepo.activeWorkout.value!!.exercises.single()
        val firstSet = activeWe.sets.first()
        assertEquals(45, firstSet.durationSeconds)
        assertNull(firstSet.reps)
        assertNull(firstSet.targetReps)
        assertTrue(firstSet.hasValidMetricInvariant)

        // Start hold count-up stopwatch -> completes set via shared completion callback + Max Hold PR
        var holdCompletionSignals = 0
        workoutRepo.startHoldCountdown(activeWe.id, firstSet.id, durationSeconds = 60)
        assertTrue(workoutRepo.holdTimerState.value.isRunning)
        assertEquals(0, workoutRepo.holdTimerState.value.elapsedSeconds)
        assertEquals(60, workoutRepo.holdTimerState.value.targetSeconds)
        workoutRepo.finishHoldCountdownEarly { completed ->
            if (completed) holdCompletionSignals++
        }
        assertEquals(1, holdCompletionSignals)
        assertFalse(workoutRepo.holdTimerState.value.isActive)

        val updatedFirst = workoutRepo.activeWorkout.value!!.exercises.single().sets.first()
        assertTrue(updatedFirst.isCompleted)
        assertTrue((updatedFirst.durationSeconds ?: 0) >= 1)
        assertNull(updatedFirst.reps)
        assertTrue(updatedFirst.hasValidMetricInvariant)
        assertTrue(updatedFirst.isPr)
        assertTrue(
            prRepo.personalRecords.value.any {
                it.exerciseId == plank.id && it.prTier == com.bearbones.kumalift.domain.model.PersonalRecord.TIER_MAX_HOLD
            }
        )

        // Longer hold set via manual duration fallback + mixed REPS+TIME superset stays consistent
        val secondSet = workoutRepo.activeWorkout.value!!.exercises.single().sets[1]
        var manualCompletionSignals = 0
        workoutRepo.updateSetDuration(activeWe.id, secondSet.id, 75)
        workoutRepo.toggleSetCompletion(activeWe.id, secondSet.id) { completed ->
            if (completed) manualCompletionSignals++
        }
        assertEquals(1, manualCompletionSignals)
        val durPr = prRepo.personalRecords.value.single {
            it.exerciseId == plank.id && it.prTier == com.bearbones.kumalift.domain.model.PersonalRecord.TIER_MAX_HOLD
        }
        assertEquals(75, durPr.durationSeconds)

        // Count-up stopwatch unit test: counts up from 0:00, chimes once at target, keeps running past target
        var fakeClockMs = 10_000L
        var targetChimes = 0
        val timerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val stopwatch = com.bearbones.kumalift.core.timer.IsometricHoldTimer(
            scope = timerScope,
            onTargetReached = { targetChimes++ },
            elapsedTimeProviderMs = { fakeClockMs }
        )
        stopwatch.start("we1", "s1", plank.name, 1, durationSeconds = 45)
        assertEquals(0, stopwatch.state.value.elapsedSeconds)
        assertFalse(stopwatch.state.value.hasReachedTarget)
        fakeClockMs += 45_000L
        assertEquals(45, stopwatch.sampleElapsedSeconds())
        assertTrue(stopwatch.state.value.hasReachedTarget)
        assertEquals(1, targetChimes)
        assertTrue(stopwatch.state.value.isRunning)
        // Continues past target without auto-stopping or re-chiming
        fakeClockMs += 30_000L
        assertEquals(75, stopwatch.sampleElapsedSeconds())
        assertEquals(1, targetChimes)
        assertTrue(stopwatch.state.value.isRunning)
        // Pause excludes idle duration before resume
        stopwatch.pause()
        fakeClockMs += 20_000L
        stopwatch.resume()
        fakeClockMs += 5_000L
        val stopped = stopwatch.stopAndReturnElapsed()
        assertEquals(80, stopped?.elapsedSeconds)
        timerScope.cancel()

        // Mixed superset (TIME + REPS) preserves independent input types and shared superset navigation
        val bench = Exercise("0025", "Bench Press", MuscleGroup.CHEST, equipment = Equipment.BARBELL)
        workoutRepo.addExerciseToActiveWorkout(bench)
        val mixedExercises = workoutRepo.activeWorkout.value!!.exercises
        val plankWe = mixedExercises[0]
        val benchWe = mixedExercises[1]
        workoutRepo.updateExerciseSupersetGroup(plankWe.id, "A")
        workoutRepo.updateExerciseSupersetGroup(benchWe.id, "A")
        val updatedMixed = workoutRepo.activeWorkout.value!!.exercises
        assertNull(updatedMixed[0].sets.first().reps)
        assertNull(updatedMixed[1].sets.first().durationSeconds)
        assertEquals(1, com.bearbones.kumalift.features.logger.findNextSupersetScrollTargetIndex(updatedMixed, updatedMixed[0].id))
        assertEquals(0, com.bearbones.kumalift.features.logger.findNextSupersetScrollTargetIndex(updatedMixed, updatedMixed[1].id))

        val snapshot = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = null,
            completedWorkouts = emptyList(),
            personalRecords = prRepo.personalRecords.value,
            programs = emptyList(),
            routines = emptyList(),
            scheduledEvents = emptyList(),
            settings = UserSettings(),
            strings = EnStrings,
            nowEpochMs = durPr.dateAchievedEpochMs
        ) as WorkoutWidgetSnapshot.Idle
        assertEquals("75 sec", snapshot.latestPrDetailText)
    }

    @Test
    fun loggingTypeModelAndNullableMetricsEnforceInvariantAndVolumeExclusion() {
        val parsed = ExerciseDataset.parseLoggingTypeOverrides(
            """{"2135":"TIME","0464":"REPS","bad":"UNKNOWN"}"""
        )
        assertEquals(ExerciseLoggingType.TIME, parsed["2135"])
        assertEquals(ExerciseLoggingType.REPS, parsed["0464"])
        assertFalse(parsed.containsKey("bad"))

        // SetLog mutual exclusivity invariant
        val validReps = SetLog("sr", 1, weightKg = 60.0, reps = 8, durationSeconds = null, isCompleted = true)
        val validTime = SetLog("st", 1, weightKg = 20.0, reps = null, durationSeconds = 45, isCompleted = true)
        val bothPopulated = SetLog("sb", 1, weightKg = 20.0, reps = 8, durationSeconds = 45, isCompleted = true)
        val bothNull = SetLog("sn", 1, weightKg = 20.0, reps = null, durationSeconds = null, isCompleted = true)
        assertTrue(validReps.hasValidMetricInvariant)
        assertTrue(validTime.hasValidMetricInvariant)
        assertFalse(bothPopulated.hasValidMetricInvariant)
        assertFalse(bothNull.hasValidMetricInvariant)

        // Volume excludes TIME sets even when loaded with external weight
        assertEquals(480.0, validReps.volume, 0.001)
        assertEquals(0.0, validTime.volume, 0.001)
        val bench = Exercise("0025", "Bench Press", MuscleGroup.CHEST, equipment = Equipment.BARBELL)
        val plank = Exercise(
            "2135",
            "Weighted Front Plank",
            MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.TIME
        )
        val mixedWorkout = Workout(
            id = "w_mix_vol",
            title = "Mix",
            startTimeEpochMs = 1_796_900_000_000L,
            endTimeEpochMs = 1_796_903_600_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise("we1", bench, sets = listOf(validReps)),
                WorkoutExercise("we2", plank, sets = listOf(validTime))
            )
        )
        assertEquals(480.0, VolumeCalculator.calculateWorkoutVolumeKg(mixedWorkout), 0.001)
        val dist = VolumeCalculator.calculateMuscleDistribution(mixedWorkout)
        assertEquals(100.0f, dist[MuscleGroup.CHEST] ?: 0f, 0.001f)
        assertNull(dist[MuscleGroup.CORE])
        val weekly = MuscleVolumeCalculator.calculateWeeklyVolume(
            completedWorkouts = listOf(mixedWorkout),
            currentEpochMs = 1_796_903_600_000L
        )
        assertEquals(480.0, weekly[MuscleGroup.CHEST]?.totalVolumeKg ?: 0.0, 0.001)
        assertEquals(0.0, weekly[MuscleGroup.CORE]?.totalVolumeKg ?: 0.0, 0.001)

        // RoutineExerciseConfig enforces nullable-pair invariant per exercise loggingType
        val timedRoutineCfg = RoutineExerciseConfig(
            exercise = plank,
            targetSets = 2,
            targetReps = 12,
            targetDurationSeconds = 60
        )
        assertTrue(timedRoutineCfg.effectiveSets.all { it.targetReps == null && it.targetDurationSeconds == 60 && it.hasValidTargetInvariant })
        val repsRoutineCfg = RoutineExerciseConfig(
            exercise = bench,
            targetSets = 2,
            targetReps = 8,
            targetDurationSeconds = 60
        )
        assertTrue(repsRoutineCfg.effectiveSets.all { it.targetReps == 8 && it.targetDurationSeconds == null && it.hasValidTargetInvariant })

        // Duration formatting & mm:ss parser used by Routine Builder TIME cells/dialogs
        assertEquals("42s", com.bearbones.kumalift.core.util.formatHoldDurationCompact(42))
        assertEquals("1:30", com.bearbones.kumalift.core.util.formatHoldDurationCompact(90))
        assertEquals(45, com.bearbones.kumalift.core.util.parseDurationInputSeconds("45"))
        assertEquals(90, com.bearbones.kumalift.core.util.parseDurationInputSeconds("1:30"))
        assertNull(com.bearbones.kumalift.core.util.parseDurationInputSeconds("1:75"))
        assertNull(com.bearbones.kumalift.core.util.parseDurationInputSeconds("0"))
        assertEquals("TIME", EnStrings.timeColumnHeader)
        assertEquals("WAKTU", IdStrings.timeColumnHeader)
    }

    @Test
    fun onboardingSkipResetsChosenFieldsToNeutralAndSurvivesJsonRoundTrip() {
        val preSelected = UserSettings().let { base ->
            base.copy(
                appearance = base.appearance.copy(language = AppLanguage.ID),
                profile = base.profile.copy(
                    goal = TrainingGoal.STRENGTH,
                    trainingDaysPerWeek = 5,
                    selectedTrainingDays = listOf(1, 2, 3, 5, 6),
                    experienceLevel = ExperienceLevel.ADVANCED,
                    hasCompletedOnboarding = false
                )
            )
        }

        val skipped = skippedOnboardingSettings(preSelected)
        assertEquals(AppLanguage.SYSTEM, skipped.appearance.language)
        assertNull(skipped.profile.goal)
        assertEquals(0, skipped.profile.trainingDaysPerWeek)
        assertEquals(emptyList(), skipped.profile.selectedTrainingDays)
        assertNull(skipped.profile.experienceLevel)
        assertTrue(skipped.profile.hasCompletedOnboarding)

        val encoded = Json { encodeDefaults = true; ignoreUnknownKeys = true }.encodeToString(skipped)
        val decoded = SettingsMigration.decodeUserSettings(encoded)
        assertEquals(AppLanguage.SYSTEM, decoded?.appearance?.language)
        assertNull(decoded?.profile?.goal)
        assertEquals(0, decoded?.profile?.trainingDaysPerWeek)
        assertEquals(emptyList(), decoded?.profile?.selectedTrainingDays)
        assertNull(decoded?.profile?.experienceLevel)
        assertTrue(decoded?.profile?.hasCompletedOnboarding == true)

        assertEquals("Not set", EnStrings.trainingDaysSubtitle(0))
        assertEquals("Belum diatur", IdStrings.trainingDaysSubtitle(0))
        assertEquals("3 d / week", EnStrings.trainingDaysSubtitle(3))
        assertEquals("3 hari / minggu", IdStrings.trainingDaysSubtitle(3))
    }

    @Test
    fun maxHoldPrDetectionMatchesRecomputeAcrossReclassificationAndExcludesTimedVolume() {
        val prRepo = com.bearbones.kumalift.data.repository.PersonalRecordRepository(
            calculationSettingsProvider = {
                com.bearbones.kumalift.domain.model.CalculationSettings(repRangePrs = false)
            }
        )
        val timedExercise = Exercise(
            id = "2135",
            name = "Weighted Front Plank",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.TIME
        )

        // Incremental Max Hold progression: unweighted 45s -> weighted 45s@20kg -> longer 60s@10kg -> shorter 50s ignored
        val pr1 = prRepo.detectAndRecordPr(
            exercise = timedExercise,
            weightKg = 0.0,
            reps = 0,
            sourceSetId = "s_hold_1",
            durationSeconds = 45
        )
        kotlin.test.assertNotNull(pr1)
        assertEquals(com.bearbones.kumalift.domain.model.PersonalRecord.TIER_MAX_HOLD, pr1.prTier)
        assertEquals(45, pr1.durationSeconds)

        val prTieHeavier = prRepo.detectAndRecordPr(
            exercise = timedExercise,
            weightKg = 20.0,
            reps = 0,
            sourceSetId = "s_hold_2",
            durationSeconds = 45
        )
        kotlin.test.assertNotNull(prTieHeavier)
        assertEquals(20.0, prTieHeavier.weightKg, 0.001)

        val prShorter = prRepo.detectAndRecordPr(
            exercise = timedExercise,
            weightKg = 30.0,
            reps = 0,
            sourceSetId = "s_hold_3",
            durationSeconds = 40
        )
        assertNull(prShorter)

        val prBestHold = prRepo.detectAndRecordPr(
            exercise = timedExercise,
            weightKg = 10.0,
            reps = 0,
            sourceSetId = "s_hold_4",
            durationSeconds = 60
        )
        kotlin.test.assertNotNull(prBestHold)
        assertEquals(60, prBestHold.durationSeconds)
        assertEquals(10.0, prBestHold.weightKg, 0.001)

        // Simulate user reclassifying this exercise back to REPS later: old timed sets remain timed, new sets are REPS.
        // Weighted Max Hold (10kg/20kg) must NOT block or corrupt new Weight PR detection on REPS sets.
        val reclassifiedExercise = timedExercise.copy(loggingType = ExerciseLoggingType.REPS, isIsometric = false)
        val repsPr = prRepo.detectAndRecordPr(
            exercise = reclassifiedExercise,
            weightKg = 5.0,
            reps = 10,
            sourceSetId = "s_reps_after_reclass"
        )
        kotlin.test.assertNotNull(repsPr)
        assertEquals(5.0, repsPr.weightKg, 0.001)
        assertEquals(10, repsPr.reps)
        assertNull(repsPr.durationSeconds)

        val incrementalPrs = prRepo.personalRecords.value.filter { it.exerciseId == timedExercise.id }
        assertEquals(2, incrementalPrs.size)

        // Now verify full recompute over the mixed TIME + REPS workout history produces the exact same PRs
        val mixedHistoryWorkout = Workout(
            id = "w_reclass_parity",
            title = "Mixed Reclassified History",
            startTimeEpochMs = 1_796_900_000_000L,
            endTimeEpochMs = 1_796_903_600_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_mixed",
                    exercise = reclassifiedExercise,
                    sets = listOf(
                        SetLog("s_hold_warmup", 1, weightKg = 25.0, reps = null, durationSeconds = 95, setType = SetType.WARMUP, isCompleted = true),
                        SetLog("s_hold_1", 2, weightKg = 0.0, reps = null, durationSeconds = 45, isCompleted = true),
                        SetLog("s_hold_2", 3, weightKg = 20.0, reps = null, durationSeconds = 45, isCompleted = true),
                        SetLog("s_hold_3", 4, weightKg = 30.0, reps = null, durationSeconds = 40, isCompleted = true),
                        SetLog("s_hold_4", 5, weightKg = 10.0, reps = null, durationSeconds = 60, isCompleted = true),
                        SetLog("s_reps_after_reclass", 6, weightKg = 5.0, reps = 10, durationSeconds = null, isCompleted = true)
                    )
                )
            )
        )
        prRepo.recomputePersonalRecordsForExercise(
            reclassifiedExercise.id,
            listOf(mixedHistoryWorkout),
            com.bearbones.kumalift.domain.model.CalculationSettings(repRangePrs = false)
        )
        val recomputedPrs = prRepo.personalRecords.value.filter { it.exerciseId == timedExercise.id }
        assertEquals(2, recomputedPrs.size)
        val recomputedHold = recomputedPrs.single { it.isTimedPr }
        assertEquals(com.bearbones.kumalift.domain.model.PersonalRecord.TIER_MAX_HOLD, recomputedHold.prTier)
        assertEquals(60, recomputedHold.durationSeconds)
        assertEquals(10.0, recomputedHold.weightKg, 0.001)
        val recomputedReps = recomputedPrs.single { !it.isTimedPr }
        assertEquals(5.0, recomputedReps.weightKg, 0.001)
        assertEquals(10, recomputedReps.reps)

        // Localization check for Max Hold label
        assertEquals("Max Hold", EnStrings.bestDurationPrLabel)
        assertEquals("Tahan Terlama", IdStrings.bestDurationPrLabel)

        // Volume audit: even with BODYWEIGHT_PLUS_ADDED + weighted holds + defensive timed set having reps != null,
        // only the REPS set contributes volume across Workout, VolumeCalculator, weekly chart buckets, and MuscleVolumeCalculator.
        val bench = Exercise("0025", "Bench Press", MuscleGroup.CHEST, equipment = Equipment.BARBELL)
        val defensiveTimedWithReps = SetLog("s_def", 1, weightKg = 40.0, reps = 12, durationSeconds = 30, isCompleted = true)
        assertEquals(0.0, defensiveTimedWithReps.volume, 0.001)
        val volumeAuditWorkout = Workout(
            id = "w_vol_audit",
            title = "Volume Audit",
            startTimeEpochMs = 1_796_900_000_000L,
            endTimeEpochMs = 1_796_903_600_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise("we_bench", bench, sets = listOf(SetLog("s_b", 1, weightKg = 80.0, reps = 5, durationSeconds = null, isCompleted = true))),
                WorkoutExercise("we_plank", timedExercise, sets = listOf(
                    SetLog("s_p1", 1, weightKg = 25.0, reps = null, durationSeconds = 60, isCompleted = true),
                    defensiveTimedWithReps
                ))
            )
        )
        val bwPlusCalc = com.bearbones.kumalift.domain.model.CalculationSettings(
            bodyweightVolumeMode = com.bearbones.kumalift.domain.model.BodyweightVolumeMode.BODYWEIGHT_PLUS_ADDED
        )
        assertEquals(400.0, volumeAuditWorkout.totalVolumeKg, 0.001)
        assertEquals(400.0, VolumeCalculator.calculateWorkoutVolumeKg(volumeAuditWorkout, bwPlusCalc, userBodyweightKg = 75.0), 0.001)
        val buckets = VolumeCalculator.aggregateWeeklyVolumeBuckets(listOf(volumeAuditWorkout), bwPlusCalc, userBodyweightKg = 75.0)
        assertEquals(1, buckets.size)
        assertEquals(400.0, buckets.single().totalVolumeKg, 0.001)
        val dist = VolumeCalculator.calculateMuscleDistribution(volumeAuditWorkout, bwPlusCalc, userBodyweightKg = 75.0)
        assertEquals(100.0f, dist[MuscleGroup.CHEST] ?: 0f, 0.001f)
        assertNull(dist[MuscleGroup.CORE])
        val weeklyMuscles = MuscleVolumeCalculator.calculateWeeklyVolume(
            completedWorkouts = listOf(volumeAuditWorkout),
            currentEpochMs = 1_796_903_600_000L
        )
        assertEquals(400.0, weeklyMuscles[MuscleGroup.CHEST]?.totalVolumeKg ?: 0.0, 0.001)
        assertEquals(0.0, weeklyMuscles[MuscleGroup.CORE]?.totalVolumeKg ?: 0.0, 0.001)
    }

    @Test
    fun customExercisePickerDefaultsReclassificationMixedSupersetAndSection6Localization() {
        // 1. Custom exercise defaults to REPS, supports explicit TIME & reclassification
        val exerciseRepo = com.bearbones.kumalift.data.repository.ExerciseRepository(initialExercises = emptyList())
        val defaultCustom = exerciseRepo.addCustomExercise(
            name = "Custom Dead Hang",
            primaryMuscle = MuscleGroup.BACK,
            equipment = Equipment.BODYWEIGHT
        )
        assertEquals(ExerciseLoggingType.REPS, defaultCustom.effectiveLoggingType())
        assertFalse(defaultCustom.isIsometric)

        val customTimed = exerciseRepo.addCustomExercise(
            name = "Copenhagen Plank",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.TIME
        )
        assertEquals(ExerciseLoggingType.TIME, customTimed.effectiveLoggingType())
        assertTrue(customTimed.isIsometric)

        // 2. End-to-end mixed TIME + REPS superset routine -> log -> PREV carry-over -> Rest callback -> Volume exclusion
        val barbellRow = Exercise("0027", "Barbell Bent Over Row", MuscleGroup.BACK, equipment = Equipment.BARBELL)
        val routine = com.bearbones.kumalift.domain.model.RoutineBlueprint(
            id = "r_mixed_superset",
            title = "Core + Back Superset",
            splitCategory = "Upper",
            muscleFocus = "BACK",
            exerciseTemplates = listOf(customTimed, barbellRow),
            exerciseConfigs = listOf(
                RoutineExerciseConfig(
                    exercise = customTimed,
                    targetSets = 2,
                    targetReps = null,
                    targetDurationSeconds = 45,
                    supersetGroupId = "ss_1",
                    setConfigs = listOf(
                        RoutineSetConfig(setNumber = 1, targetReps = null, targetDurationSeconds = 45),
                        RoutineSetConfig(setNumber = 2, targetReps = null, targetDurationSeconds = 60)
                    )
                ),
                RoutineExerciseConfig(
                    exercise = barbellRow,
                    targetSets = 1,
                    targetReps = 10,
                    targetDurationSeconds = null,
                    targetWeightKg = 60.0,
                    supersetGroupId = "ss_1"
                )
            )
        )

        val prRepo = com.bearbones.kumalift.data.repository.PersonalRecordRepository(
            calculationSettingsProvider = { CalculationSettings(repRangePrs = false) }
        )
        val workoutRepo = com.bearbones.kumalift.data.repository.WorkoutRepository(prRepository = prRepo)
        workoutRepo.startWorkoutFromRoutine(routine)

        val active1 = workoutRepo.activeWorkout.value!!
        assertEquals(2, active1.exercises.size)
        val timedWe = active1.exercises[0]
        val repsWe = active1.exercises[1]
        assertEquals("ss_1", timedWe.supersetGroupId)
        assertEquals("ss_1", repsWe.supersetGroupId)

        // Complete set 1 via manual fallback (70s) & confirm Rest callback + Max Hold PR
        var completionSignals = 0
        workoutRepo.updateSetDuration(timedWe.id, timedWe.sets[0].id, 70)
        workoutRepo.toggleSetCompletion(timedWe.id, timedWe.sets[0].id) { completed ->
            if (completed) completionSignals++
        }
        // Complete set 2 via live hold count-up stopwatch & confirm same completion callback fires
        workoutRepo.startHoldCountdown(timedWe.id, timedWe.sets[1].id, durationSeconds = 60)
        workoutRepo.finishHoldCountdownEarly { completed ->
            if (completed) completionSignals++
        }
        // Complete REPS partner in the same superset
        workoutRepo.toggleSetCompletion(repsWe.id, repsWe.sets[0].id) { completed ->
            if (completed) completionSignals++
        }
        assertEquals(3, completionSignals)

        val updatedActive = workoutRepo.activeWorkout.value!!
        val doneTimedSets = updatedActive.exercises[0].sets
        assertTrue(doneTimedSets.all { it.isCompleted && it.reps == null && it.durationSeconds != null && it.hasValidMetricInvariant })
        val doneRepsSet = updatedActive.exercises[1].sets.single()
        assertTrue(doneRepsSet.isCompleted && doneRepsSet.reps == 10 && doneRepsSet.durationSeconds == null && doneRepsSet.hasValidMetricInvariant)
        // Only the 60kg x 10 REPS set counts toward total workout volume
        assertEquals(600.0, updatedActive.totalVolumeKg, 0.001)
        assertEquals(
            70,
            prRepo.personalRecords.value.single {
                it.exerciseId == customTimed.id && it.prTier == com.bearbones.kumalift.domain.model.PersonalRecord.TIER_MAX_HOLD
            }.durationSeconds
        )

        val finishedSession1 = workoutRepo.finishWorkout()
        kotlin.test.assertNotNull(finishedSession1)

        // Session 2 from the same routine carries PREV duration from Session 1 without leaking reps
        workoutRepo.startWorkoutFromRoutine(routine)
        val nextTimedFirstSet = workoutRepo.activeWorkout.value!!.exercises[0].sets.first()
        assertNull(nextTimedFirstSet.previousReps)
        assertTrue((nextTimedFirstSet.previousDurationSeconds ?: 0) > 0)
        workoutRepo.cancelWorkout()

        // 3. Reclassify customTimed TIME -> REPS: history stays TIME while future sets become REPS
        val reclassified = exerciseRepo.updateCustomExercise(
            exerciseId = customTimed.id,
            name = customTimed.name,
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.REPS
        )
        kotlin.test.assertNotNull(reclassified)
        assertEquals(ExerciseLoggingType.REPS, reclassified.effectiveLoggingType())
        assertFalse(reclassified.isIsometric)
        // Old completed workout keeps logged durationSeconds untouched
        val preservedHistoricalSets = workoutRepo.completedWorkouts.value.single().exercises.first().sets
        assertTrue(preservedHistoricalSets.all { it.reps == null && (it.durationSeconds ?: 0) > 0 })
        // New sets added after reclassification use REPS
        workoutRepo.startEmptyWorkout("Post-Reclass")
        workoutRepo.addExerciseToActiveWorkout(reclassified)
        val newReclassSets = workoutRepo.activeWorkout.value!!.exercises.single().sets
        assertTrue(newReclassSets.isNotEmpty())
        assertTrue(newReclassSets.all { it.durationSeconds == null && (it.reps ?: 0) > 0 && it.hasValidMetricInvariant })
        workoutRepo.cancelWorkout()

        // 4. Section 6 localization checks across EN & ID (no countdown mismatch in isometric desc)
        assertEquals("TIME", EnStrings.timeColumnHeader)
        assertEquals("WAKTU", IdStrings.timeColumnHeader)
        assertEquals("Start", EnStrings.holdStartAction)
        assertEquals("Mulai", IdStrings.holdStartAction)
        assertEquals("Stop & Done (01:05)", EnStrings.holdStopDoneAction("01:05"))
        assertEquals("Stop & Selesai (01:05)", IdStrings.holdStopDoneAction("01:05"))
        assertEquals("Target: 45s", EnStrings.targetHoldLabel("45s"))
        assertEquals("Target 45 dtk", IdStrings.targetHoldLabel("45 dtk"))
        assertEquals("Max Hold", EnStrings.bestDurationPrLabel)
        assertEquals("Tahan Terlama", IdStrings.bestDurationPrLabel)
        assertEquals("How is this exercise logged?", EnStrings.trackingModeLabel)
        assertEquals("Bagaimana gerakan ini dicatat?", IdStrings.trackingModeLabel)
        assertEquals("Reps", EnStrings.trackingWeightRepsTitle)
        assertEquals("Repetisi", IdStrings.trackingWeightRepsTitle)
        assertEquals("Timed hold", EnStrings.trackingIsometricSecTitle)
        assertEquals("Tahan (Durasi)", IdStrings.trackingIsometricSecTitle)
        assertEquals("Edit Exercise", EnStrings.editExerciseTitle)
        assertEquals("Ubah Gerakan", IdStrings.editExerciseTitle)
        assertFalse(EnStrings.trackingIsometricDesc.contains("countdown", ignoreCase = true))
        assertFalse(IdStrings.trackingIsometricDesc.contains("countdown", ignoreCase = true))
    }
}
