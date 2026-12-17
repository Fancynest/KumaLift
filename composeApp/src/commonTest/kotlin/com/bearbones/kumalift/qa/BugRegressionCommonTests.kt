package com.bearbones.kumalift.qa

import com.bearbones.kumalift.core.localization.EnStrings
import kotlinx.datetime.toInstant
import com.bearbones.kumalift.core.localization.IdStrings
import com.bearbones.kumalift.core.localization.localizedEquipmentDetail
import com.bearbones.kumalift.core.localization.localizedMuscleSubtitle
import com.bearbones.kumalift.core.localization.localizedSecondaryMuscles
import com.bearbones.kumalift.core.localization.routineRestBadgeLabel
import com.bearbones.kumalift.core.timer.RestTimer
import com.bearbones.kumalift.core.util.OneRepMaxCalculator
import com.bearbones.kumalift.core.util.VolumeCalculator
import com.bearbones.kumalift.data.local.ExerciseDataset
import com.bearbones.kumalift.data.local.SeedData
import com.bearbones.kumalift.data.local.SettingsMigration
import com.bearbones.kumalift.data.repository.DailyReadinessRepository
import com.bearbones.kumalift.data.repository.ExerciseRepository
import com.bearbones.kumalift.data.repository.MesocycleRepository
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.RoutineRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.TrainingProgramRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.data.repository.WorkoutScheduleRepository
import com.bearbones.kumalift.domain.ai.AiActionType
import com.bearbones.kumalift.domain.ai.AiOperationKind
import com.bearbones.kumalift.domain.ai.AiProposedOperation
import com.bearbones.kumalift.domain.ai.KumaAiToolSessionState
import com.bearbones.kumalift.domain.model.ProgressionAdvice
import com.bearbones.kumalift.domain.model.RoutineBlueprint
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
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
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

        assertEquals(adherence.completedDaysCount, snapshot.weeklyCompletedWorkouts)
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

    @Test
    fun step3ImplementCountTogglePersistenceAndPrevFormattingTest() {
        val dbSingleLegRdl = Exercise(
            id = "ex_db_sl_rdl",
            name = "Dumbbell Single Leg RDL",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.COMPOUND
        )
        val dbOneArmRow = Exercise(
            id = "ex_db_row",
            name = "Dumbbell One Arm Row",
            primaryMuscle = MuscleGroup.BACK,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.COMPOUND
        )
        val dbBenchPress = Exercise(
            id = "ex_db_bench",
            name = "Dumbbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.COMPOUND
        )
        val kbSwing = Exercise(
            id = "ex_kb_swing",
            name = "Kettlebell Swing",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.KETTLEBELL,
            movementType = MovementType.COMPOUND
        )
        val kbDoublePress = Exercise(
            id = "ex_kb_double",
            name = "Kettlebell Double Push Press",
            primaryMuscle = MuscleGroup.SHOULDERS,
            equipment = Equipment.KETTLEBELL,
            movementType = MovementType.COMPOUND
        )
        val barbellBench = sampleExercise()

        var loggingSettings = com.bearbones.kumalift.domain.model.LoggingSettings()
        val prRepo = com.bearbones.kumalift.data.repository.PersonalRecordRepository(
            calculationSettingsProvider = { CalculationSettings(repRangePrs = false) }
        )
        val workoutRepo = com.bearbones.kumalift.data.repository.WorkoutRepository(
            prRepository = prRepo,
            loggingSettingsProvider = { loggingSettings },
            onUpdateExerciseImplementCount = { exId, count ->
                loggingSettings = loggingSettings.copy(
                    implementCountOverrides = loggingSettings.implementCountOverrides + (exId to count)
                )
            }
        )

        workoutRepo.startEmptyWorkout("Implement Check")
        workoutRepo.addExerciseToActiveWorkout(dbSingleLegRdl)
        workoutRepo.addExerciseToActiveWorkout(dbOneArmRow)
        workoutRepo.addExerciseToActiveWorkout(kbSwing)
        workoutRepo.addExerciseToActiveWorkout(kbDoublePress)
        workoutRepo.addExerciseToActiveWorkout(barbellBench)

        val active1 = workoutRepo.activeWorkout.value!!
        assertEquals(2, active1.exercises[0].sets.first().implementCount)
        assertEquals(1, active1.exercises[1].sets.first().implementCount)
        assertEquals(1, active1.exercises[2].sets.first().implementCount)
        assertEquals(2, active1.exercises[3].sets.first().implementCount)
        assertEquals(1, active1.exercises[4].sets.first().implementCount)
        assertFalse(barbellBench.allowsMultipleImplements)

        // Attempting to toggle non-multi-implement equipment stays 1 and records no override
        val barbellWe = active1.exercises[4]
        workoutRepo.updateSetImplementCount(barbellWe.id, barbellWe.sets.first().id, 2)
        assertEquals(1, workoutRepo.activeWorkout.value!!.exercises[4].sets.first().implementCount)
        assertFalse(loggingSettings.implementCountOverrides.containsKey(barbellBench.id))

        // Toggle Dumbbell Single Leg RDL to 1 DB and log 12.8 kg x 12
        val rdlWe = active1.exercises[0]
        val rdlSet1 = rdlWe.sets.first()
        workoutRepo.updateSetImplementCount(rdlWe.id, rdlSet1.id, 1)
        workoutRepo.updateSet(rdlWe.id, rdlSet1.id, weightKg = 12.8, reps = 12)
        workoutRepo.toggleSetCompletion(rdlWe.id, rdlSet1.id) {}

        assertEquals(1, loggingSettings.implementCountOverrides[dbSingleLegRdl.id])

        // Adding a set or warmup sets for that exercise inherits the overridden 1 DB
        workoutRepo.addSetToExercise(rdlWe.id)
        workoutRepo.addWarmupSetsToExercise(rdlWe.id)
        val rdlSetsAfterAdd = workoutRepo.activeWorkout.value!!.exercises[0].sets
        assertTrue(rdlSetsAfterAdd.any { it.setType == SetType.WARMUP && it.implementCount == 1 })
        assertTrue(rdlSetsAfterAdd.all { it.implementCount == 1 })

        // Override is per-exercise only: another dumbbell exercise still defaults to 2;
        // completing set 1 with 2 DB then toggling set 2 to 1 DB preserves completed set 1 while updating set 2+
        workoutRepo.addExerciseToActiveWorkout(dbBenchPress)
        val benchWe = workoutRepo.activeWorkout.value!!.exercises.last()
        assertEquals(2, benchWe.sets.first().implementCount)
        workoutRepo.updateSet(benchWe.id, benchWe.sets[0].id, weightKg = 20.0, reps = 10)
        workoutRepo.toggleSetCompletion(benchWe.id, benchWe.sets[0].id) {}
        workoutRepo.updateSetImplementCount(benchWe.id, benchWe.sets[1].id, 1)
        val benchSetsUpdated = workoutRepo.activeWorkout.value!!.exercises.last().sets
        assertEquals(2, benchSetsUpdated[0].implementCount)
        assertEquals(1, benchSetsUpdated[1].implementCount)
        assertEquals(1, benchSetsUpdated[2].implementCount)

        kotlin.test.assertNotNull(workoutRepo.finishWorkout())

        // Fresh WorkoutRepository (app restart simulation with saved Settings + completed workout)
        val session2Repo = com.bearbones.kumalift.data.repository.WorkoutRepository(
            prRepository = prRepo,
            loggingSettingsProvider = { loggingSettings },
            onUpdateExerciseImplementCount = { exId, count ->
                loggingSettings = loggingSettings.copy(
                    implementCountOverrides = loggingSettings.implementCountOverrides + (exId to count)
                )
            }
        )
        session2Repo.setCompletedWorkoutsForTesting(workoutRepo.completedWorkouts.value)
        session2Repo.startEmptyWorkout("Session 2")
        session2Repo.addExerciseToActiveWorkout(dbSingleLegRdl)
        val session2FirstSet = session2Repo.activeWorkout.value!!.exercises.single().sets.first()
        assertEquals(1, session2FirstSet.implementCount)
        assertEquals(1, session2FirstSet.previousImplementCount)

        // PREV formatting surfaces implement count when it differs from current selection or built-in default
        val prevMismatchWithCurrent = com.bearbones.kumalift.features.logger.formatPreviousSetDisplay(
            previousWeightKg = 12.8,
            previousReps = 12,
            previousDurationSeconds = null,
            previousImplementCount = 1,
            currentImplementCount = 2,
            exercise = dbSingleLegRdl,
            weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
            language = AppLanguage.EN,
            strings = EnStrings
        )
        assertEquals("12.80 × 12\n(1 DB)", prevMismatchWithCurrent)

        // Also stays explicit when matching non-default 1 DB (since built-in default is 2 DB)
        val prevNonDefault = com.bearbones.kumalift.features.logger.formatPreviousSetDisplay(
            previousWeightKg = 12.8,
            previousReps = 12,
            previousDurationSeconds = null,
            previousImplementCount = 1,
            currentImplementCount = 1,
            exercise = dbSingleLegRdl,
            weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
            language = AppLanguage.EN,
            strings = EnStrings
        )
        assertEquals("12.80 × 12\n(1 DB)", prevNonDefault)

        // Clean when previous matches current AND built-in default
        val prevStandardDefault = com.bearbones.kumalift.features.logger.formatPreviousSetDisplay(
            previousWeightKg = 12.8,
            previousReps = 12,
            previousDurationSeconds = null,
            previousImplementCount = 2,
            currentImplementCount = 2,
            exercise = dbSingleLegRdl,
            weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
            language = AppLanguage.EN,
            strings = EnStrings
        )
        assertEquals("12.80 × 12", prevStandardDefault)

        assertEquals("1 DB", EnStrings.implementCountChip(1, isKettlebell = false))
        assertEquals("2 KB", IdStrings.implementCountChip(2, isKettlebell = true))
        session2Repo.cancelWorkout()
    }

    @Test
    fun step4VolumeAndTotalLoadAuditAcrossAllSitesTest() {
        val dbSingleLegRdl = Exercise(
            id = "ex_db_sl_rdl_v4",
            name = "Dumbbell Single Leg RDL",
            primaryMuscle = MuscleGroup.LEGS,
            secondaryMuscles = listOf(MuscleGroup.BACK),
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.COMPOUND
        )
        val barbellBench = Exercise(
            id = "ex_bb_bench_v4",
            name = "Barbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        val pullUpBw = Exercise(
            id = "ex_bw_pullup_v4",
            name = "Pull-Up",
            primaryMuscle = MuscleGroup.BACK,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.COMPOUND
        )

        val setOneDb = SetLog(
            id = "s_1db",
            setNumber = 1,
            setType = SetType.NORMAL,
            weightKg = 12.8,
            reps = 10,
            isCompleted = true,
            implementCount = 1
        )
        val setTwoDb = setOneDb.copy(id = "s_2db", setNumber = 2, implementCount = 2)
        // Guard check: even if implementCount = 2 somehow lands on non-multi-implement equipment, volume stays 1x
        val barbellGuardSet = SetLog(
            id = "s_bb_guard",
            setNumber = 1,
            setType = SetType.NORMAL,
            weightKg = 60.0,
            reps = 5,
            isCompleted = true,
            implementCount = 2
        )
        val bwAddedGuardSet = SetLog(
            id = "s_bw_guard",
            setNumber = 1,
            setType = SetType.NORMAL,
            weightKg = 10.0,
            reps = 5,
            isCompleted = true,
            implementCount = 2
        )

        assertEquals(12.8, setOneDb.totalLoadKg, 0.001)
        assertEquals(128.0, setOneDb.volume, 0.001)
        assertEquals(25.6, setTwoDb.totalLoadKg, 0.001)
        assertEquals(256.0, setTwoDb.volume, 0.001)

        val calcBodyweight = CalculationSettings(
            bodyweightVolumeMode = com.bearbones.kumalift.domain.model.BodyweightVolumeMode.BODYWEIGHT_PLUS_ADDED,
            prMetrics = setOf(com.bearbones.kumalift.domain.model.PrMetricType.WEIGHT, com.bearbones.kumalift.domain.model.PrMetricType.SET_VOLUME),
            repRangePrs = false
        )
        assertEquals(1, VolumeCalculator.effectiveImplementCount(Equipment.BARBELL, 2))
        assertEquals(2, VolumeCalculator.effectiveImplementCount(Equipment.DUMBBELL, 2))
        assertEquals(25.6, VolumeCalculator.effectiveSetLoadKg(Equipment.DUMBBELL, 12.8, 2), 0.001)
        assertEquals(60.0, VolumeCalculator.effectiveSetLoadKg(Equipment.BARBELL, 60.0, 2), 0.001)
        // Bodyweight + added load: (70 + 10) * 1 * 5 = 400.0 (never doubled by stray implementCount = 2)
        assertEquals(400.0, VolumeCalculator.effectiveSetVolumeKg(bwAddedGuardSet, Equipment.BODYWEIGHT, calcBodyweight, userBodyweightKg = 70.0), 0.001)

        val day1Ms = 1_796_900_000_000L
        val day2Ms = day1Ms + 86_400_000L
        val w1Db = Workout(
            id = "w_1db",
            title = "Session 1 DB",
            startTimeEpochMs = day1Ms,
            endTimeEpochMs = day1Ms + 1_800_000L,
            durationSeconds = 1800L,
            isFinished = true,
            exercises = listOf(WorkoutExercise(id = "we_1db", exercise = dbSingleLegRdl, sets = listOf(setOneDb)))
        )
        val w2Db = Workout(
            id = "w_2db",
            title = "Session 2 DB",
            startTimeEpochMs = day2Ms,
            endTimeEpochMs = day2Ms + 1_800_000L,
            durationSeconds = 1800L,
            isFinished = true,
            exercises = listOf(WorkoutExercise(id = "we_2db", exercise = dbSingleLegRdl, sets = listOf(setTwoDb)))
        )
        val wMixed = Workout(
            id = "w_mixed",
            title = "Mixed Session",
            startTimeEpochMs = day2Ms,
            endTimeEpochMs = day2Ms + 1_800_000L,
            durationSeconds = 1800L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(id = "we_db", exercise = dbSingleLegRdl, sets = listOf(setTwoDb)),
                WorkoutExercise(id = "we_bb", exercise = barbellBench, sets = listOf(barbellGuardSet)),
                WorkoutExercise(id = "we_bw", exercise = pullUpBw, sets = listOf(bwAddedGuardSet))
            )
        )

        // Workout & WorkoutExercise properties match VolumeCalculator exactly
        assertEquals(128.0, w1Db.totalVolumeKg, 0.001)
        assertEquals(256.0, w2Db.totalVolumeKg, 0.001)
        assertEquals(256.0, w2Db.totalVolumeKg(calcBodyweight), 0.001)
        assertEquals(256.0, VolumeCalculator.calculateTotalVolumeKg(w2Db, calcBodyweight), 0.001)
        // Mixed: 256 (2 DB) + 300 (BB guarded 1x) + 400 (BW 70+10 * 5) = 956.0
        assertEquals(956.0, VolumeCalculator.calculateWorkoutVolumeKg(wMixed, calcBodyweight, userBodyweightKg = 70.0), 0.001)

        // Weekly buckets
        val buckets1Db = VolumeCalculator.aggregateWeeklyVolumeBuckets(listOf(w1Db), timeZone = TimeZone.UTC)
        val buckets2Db = VolumeCalculator.aggregateWeeklyVolumeBuckets(listOf(w2Db), timeZone = TimeZone.UTC)
        assertEquals(128.0, buckets1Db.single().totalVolumeKg, 0.001)
        assertEquals(256.0, buckets2Db.single().totalVolumeKg, 0.001)

        // Muscle distribution reflects 2x implement count (256 legs vs 300 chest)
        val mixedDist = VolumeCalculator.calculateMuscleDistribution(
            workout = Workout(
                id = "w_dist",
                title = "Dist",
                startTimeEpochMs = day2Ms,
                isFinished = true,
                exercises = listOf(
                    WorkoutExercise("we_d1", dbSingleLegRdl, listOf(setTwoDb)),
                    WorkoutExercise("we_b1", barbellBench, listOf(barbellGuardSet))
                )
            )
        )
        assertEquals((256.0 / 556.0 * 100.0).toFloat(), mixedDist[MuscleGroup.LEGS] ?: 0f, 0.01f)
        assertEquals((300.0 / 556.0 * 100.0).toFloat(), mixedDist[MuscleGroup.CHEST] ?: 0f, 0.01f)

        // MuscleVolumeCalculator (Home recovery + Progress muscle stats): 1 DB vs 2 DB doubles primary & secondary
        val mvEvalMs = day2Ms + 2_000_000L
        val mv1Db = MuscleVolumeCalculator.calculateWeeklyVolume(listOf(w1Db), currentEpochMs = mvEvalMs)
        val mv2Db = MuscleVolumeCalculator.calculateWeeklyVolume(listOf(w2Db), currentEpochMs = mvEvalMs)
        assertEquals(128.0, mv1Db[MuscleGroup.LEGS]?.totalVolumeKg ?: 0.0, 0.001)
        assertEquals(256.0, mv2Db[MuscleGroup.LEGS]?.totalVolumeKg ?: 0.0, 0.001)
        assertEquals(64.0, mv1Db[MuscleGroup.BACK]?.totalVolumeKg ?: 0.0, 0.001)
        assertEquals(128.0, mv2Db[MuscleGroup.BACK]?.totalVolumeKg ?: 0.0, 0.001)

        // WorkoutCalendarLogic monthly stats
        val monthStats = com.bearbones.kumalift.features.calendar.WorkoutCalendarLogic.calculateMonthlyStats(
            year = 2026,
            month = 12,
            workoutsByDate = mapOf(
                kotlinx.datetime.LocalDate(2026, 12, 10) to listOf(w1Db),
                kotlinx.datetime.LocalDate(2026, 12, 11) to listOf(w2Db)
            )
        )
        assertEquals(384.0, monthStats.totalVolumeKg, 0.001)

        // FitnessHistoryOrganizer monthly grouping
        val monthlyGroups = com.bearbones.kumalift.domain.model.FitnessHistoryOrganizer.groupWorkoutsByMonth(
            workouts = listOf(w1Db, w2Db),
            timeZone = TimeZone.UTC
        )
        assertEquals(384.0, monthlyGroups.single().totalVolumeKg, 0.001)

        // WorkoutShareStatsBuilder
        val share2Db = com.bearbones.kumalift.domain.share.WorkoutShareStatsBuilder.build(
            workout = w2Db,
            completedWorkouts = listOf(w1Db, w2Db),
            settings = UserSettings(),
            s = EnStrings,
            timeZone = TimeZone.UTC
        )
        val shareVolStat = share2Db.candidates.first {
            it.id == com.bearbones.kumalift.domain.share.WorkoutShareStatId.VOLUME.storageKey
        }
        assertEquals("256", shareVolStat.value)

        // SET_VOLUME PR detection + recompute + ExerciseDetailPrMetrics agree on 2 DB = 256 (vs 150 initial 2-DB & 128 1-DB)
        val prRepo = com.bearbones.kumalift.data.repository.PersonalRecordRepository(
            calculationSettingsProvider = { calcBodyweight }
        )
        val initialTwoDbPr = prRepo.detectAndRecordPr(
            exercise = dbSingleLegRdl,
            weightKg = 15.0,
            reps = 5,
            sourceSetId = "s_2db_init",
            implementCount = 2
        )
        kotlin.test.assertNotNull(initialTwoDbPr)
        val setVolTwoDbPr = prRepo.detectAndRecordPr(
            exercise = dbSingleLegRdl,
            weightKg = 12.8,
            reps = 10,
            sourceSetId = "s_2db",
            implementCount = 2
        )
        kotlin.test.assertNotNull(setVolTwoDbPr)
        assertEquals(2, setVolTwoDbPr.implementCount)
        assertEquals("Set Vol PR", setVolTwoDbPr.prTier)

        prRepo.recomputePersonalRecordsForExercise(dbSingleLegRdl.id, listOf(w1Db, w2Db), calcBodyweight)
        val recomputedBest = prRepo.personalRecords.value.filter { it.exerciseId == dbSingleLegRdl.id }
        val detailMetrics = com.bearbones.kumalift.features.library.resolveExerciseDetailPrMetrics(
            exercise = dbSingleLegRdl,
            livePrs = recomputedBest,
            formula = com.bearbones.kumalift.domain.model.OneRepMaxFormula.EPLEY,
            maxRepsForEstimate = 10
        )
        assertEquals(256.0, detailMetrics.bestSetVolumeKg ?: 0.0, 0.001)

        // Derived total caption "(Total: 25.6 kg)" shown only for multi-implement sets with count > 1
        assertEquals(
            "(Total: 25.6 kg)",
            com.bearbones.kumalift.features.logger.formatDerivedTotalLoadCaption(
                equipment = Equipment.DUMBBELL,
                perImplementWeightKg = 12.8,
                implementCount = 2,
                weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
                language = AppLanguage.EN,
                strings = EnStrings
            )
        )
        assertEquals(
            "(Total beban: 25,6 kg)",
            com.bearbones.kumalift.features.logger.formatDerivedTotalLoadCaption(
                equipment = Equipment.DUMBBELL,
                perImplementWeightKg = 12.8,
                implementCount = 2,
                weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
                language = AppLanguage.ID,
                strings = IdStrings
            )
        )
        assertNull(
            com.bearbones.kumalift.features.logger.formatDerivedTotalLoadCaption(
                equipment = Equipment.DUMBBELL,
                perImplementWeightKg = 12.8,
                implementCount = 1,
                weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
                language = AppLanguage.EN,
                strings = EnStrings
            )
        )
        assertNull(
            com.bearbones.kumalift.features.logger.formatDerivedTotalLoadCaption(
                equipment = Equipment.BARBELL,
                perImplementWeightKg = 60.0,
                implementCount = 2,
                weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
                language = AppLanguage.EN,
                strings = EnStrings
            )
        )
    }

    @Test
    fun step5SeparateImplementPrTrackingAndDisplayTest() {
        val dbRdl = Exercise(
            id = "ex_db_rdl_pr",
            name = "Dumbbell Single Leg RDL",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.COMPOUND
        )
        val bbSquat = sampleExercise("ex_bb_squat_pr").copy(name = "Barbell Back Squat")

        for (repRangeMode in listOf(false, true)) {
            val calcSettings = CalculationSettings(repRangePrs = repRangeMode)
            val prRepo = com.bearbones.kumalift.data.repository.PersonalRecordRepository(
                calculationSettingsProvider = { calcSettings }
            )
            val workoutRepo = com.bearbones.kumalift.data.repository.WorkoutRepository(prRepository = prRepo)

            // Session 1: 15.9 kg x 8 (1 DB) -> establishes 1 DB PR
            workoutRepo.startEmptyWorkout("Session 1 DB")
            workoutRepo.addExerciseToActiveWorkout(dbRdl)
            val we1 = workoutRepo.activeWorkout.value!!.exercises.single()
            workoutRepo.updateSetImplementCount(we1.id, we1.sets.first().id, 1)
            workoutRepo.updateSet(we1.id, we1.sets.first().id, weightKg = 15.9, reps = 8)
            workoutRepo.toggleSetCompletion(we1.id, we1.sets.first().id) {}
            assertEquals(1, prRepo.personalRecords.value.count { it.exerciseId == dbRdl.id })
            assertEquals(1, prRepo.personalRecords.value.single { it.exerciseId == dbRdl.id }.implementCount)
            kotlin.test.assertNotNull(workoutRepo.finishWorkout())

            // Session 2: same 15.9 kg x 8 but with 2 DB -> creates a SEPARATE 2 DB PR without overwriting 1 DB
            workoutRepo.startEmptyWorkout("Session 2 DB")
            workoutRepo.addExerciseToActiveWorkout(dbRdl)
            val we2 = workoutRepo.activeWorkout.value!!.exercises.single()
            workoutRepo.updateSetImplementCount(we2.id, we2.sets.first().id, 2)
            workoutRepo.updateSet(we2.id, we2.sets.first().id, weightKg = 15.9, reps = 8)
            workoutRepo.toggleSetCompletion(we2.id, we2.sets.first().id) {}
            assertTrue(workoutRepo.activeWorkout.value!!.exercises.single().sets.first().isPr)
            kotlin.test.assertNotNull(workoutRepo.finishWorkout())

            val livePrs = prRepo.personalRecords.value.filter { it.exerciseId == dbRdl.id }
            assertEquals(2, livePrs.size, "Expected separate 1 DB and 2 DB PR lines (repRangePrs=$repRangeMode)")
            assertEquals(setOf(1, 2), livePrs.map { it.implementCount }.toSet())
            assertTrue(livePrs.all { kotlin.math.abs(it.weightKg - 15.9) < 0.001 && it.reps == 8 })

            // Parity check: full recompute & sanitizeInitialPrs preserve both 1 DB and 2 DB PR lines
            val liveSnapshot = livePrs.sortedBy { it.implementCount }
            prRepo.recomputePersonalRecordsForExercise(dbRdl.id, workoutRepo.completedWorkouts.value, calcSettings)
            val recomputed = prRepo.personalRecords.value.filter { it.exerciseId == dbRdl.id }.sortedBy { it.implementCount }
            assertEquals(liveSnapshot.size, recomputed.size)
            assertEquals(listOf(1, 2), recomputed.map { it.implementCount })
            assertEquals(liveSnapshot.map { it.sourceSetId }, recomputed.map { it.sourceSetId })

            val sanitized = com.bearbones.kumalift.data.repository.PersonalRecordRepository.sanitizeInitialPrs(
                prs = recomputed,
                calcSettings = calcSettings,
                databaseRepo = null
            )
            assertEquals(2, sanitized.size)

            // Organize & Display surfaces distinguish 1 DB vs 2 DB clearly
            val organized = com.bearbones.kumalift.domain.model.FitnessHistoryOrganizer.organizePersonalRecords(recomputed)
            assertEquals(1, organized.size)
            assertEquals(2, organized.single().weightGroups.single().records.size)

            val detailMetrics = com.bearbones.kumalift.features.library.resolveExerciseDetailPrMetrics(
                exercise = dbRdl,
                livePrs = recomputed,
                formula = com.bearbones.kumalift.domain.model.OneRepMaxFormula.EPLEY,
                maxRepsForEstimate = 10
            )
            val detailWeightDisplay = com.bearbones.kumalift.features.library.formatHeaviestWeightMetricDisplay(
                exercise = dbRdl,
                prMetrics = detailMetrics,
                weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
                language = AppLanguage.EN,
                strings = EnStrings
            )
            assertEquals("15.9 kg (1 DB) · 15.9 kg (2 DB)", detailWeightDisplay)
        }

        // Barbell never displays or tracks implement-count PR suffixes
        assertEquals(
            " (1 DB)",
            com.bearbones.kumalift.core.localization.formatPrImplementSuffix(Equipment.DUMBBELL, 1, EnStrings)
        )
        assertEquals(
            " (2 DB)",
            com.bearbones.kumalift.core.localization.formatPrImplementSuffix(Equipment.DUMBBELL, 2, EnStrings)
        )
        assertEquals(
            " (2 KB)",
            com.bearbones.kumalift.core.localization.formatPrImplementSuffix(Equipment.KETTLEBELL, 2, EnStrings)
        )
        assertEquals(
            "",
            com.bearbones.kumalift.core.localization.formatPrImplementSuffix(bbSquat.equipment, 2, EnStrings)
        )

        // Share card & Widget snapshot surface PR implement count cleanly
        val twoDbPrSet = SetLog(
            id = "s_pr_2db",
            setNumber = 1,
            weightKg = 15.9,
            reps = 8,
            isCompleted = true,
            isPr = true,
            implementCount = 2
        )
        val workout2Db = Workout(
            id = "w_pr_share",
            title = "Leg Day",
            startTimeEpochMs = 1_796_900_000_000L,
            endTimeEpochMs = 1_796_901_800_000L,
            durationSeconds = 1800L,
            isFinished = true,
            exercises = listOf(WorkoutExercise("we_share", dbRdl, listOf(twoDbPrSet)))
        )
        val shareData = com.bearbones.kumalift.domain.share.WorkoutShareStatsBuilder.build(
            workout = workout2Db,
            completedWorkouts = listOf(workout2Db),
            settings = UserSettings(),
            s = EnStrings,
            timeZone = TimeZone.UTC
        )
        val prHighlight = shareData.candidates.first {
            it.id == com.bearbones.kumalift.domain.share.WorkoutShareStatId.PR_HIGHLIGHTS.storageKey
        }.value
        assertTrue(prHighlight.contains("15.9kg (2 DB) × 8"), "Expected (2 DB) in share PR highlight: $prHighlight")

        val dbPr = com.bearbones.kumalift.domain.model.PersonalRecord(
            exerciseId = dbRdl.id,
            exerciseName = dbRdl.name,
            weightKg = 15.9,
            reps = 8,
            estimated1RmKg = 20.1,
            dateAchieved = "11/12/2026",
            prTier = "1RM PR",
            dateAchievedEpochMs = 1_796_900_000_000L,
            implementCount = 2
        )
        val widgetSnap = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = null,
            completedWorkouts = listOf(workout2Db),
            personalRecords = listOf(dbPr),
            programs = emptyList(),
            routines = emptyList(),
            scheduledEvents = emptyList(),
            settings = UserSettings(),
            strings = EnStrings,
            nowEpochMs = 1_796_905_000_000L,
            timeZone = TimeZone.UTC,
            exerciseEquipmentLookup = { id -> if (id == dbRdl.id) Equipment.DUMBBELL else Equipment.BARBELL }
        ) as WorkoutWidgetSnapshot.Idle
        assertEquals("15.9 kg (2 DB) × 8", widgetSnap.latestPrDetailText)
    }

    @Test
    fun phase5AuditRegressions_shareRoundtripDatePrefIdStringsAndTimedPrExclusion() {
        // 1. WorkoutPlanShareCodec preserves TIME loggingType + targetImplementCount and decodes legacy v1 plans
        val plank = Exercise(
            id = "ex_plank_share",
            name = "Front Plank",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION,
            loggingType = ExerciseLoggingType.TIME
        )
        val dbCurl = Exercise(
            id = "ex_db_curl_share",
            name = "Dumbbell Curl",
            primaryMuscle = MuscleGroup.ARMS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.ISOLATION
        )
        val routine = com.bearbones.kumalift.domain.model.RoutineBlueprint(
            id = "r_share_test",
            title = "Core & Arms",
            splitCategory = "Custom",
            muscleFocus = "Core · Arms",
            exerciseConfigs = listOf(
                RoutineExerciseConfig(
                    exercise = plank,
                    targetSets = 1,
                    targetReps = null,
                    targetDurationSeconds = 75,
                    setConfigs = listOf(RoutineSetConfig(setNumber = 1, targetReps = null, targetDurationSeconds = 75))
                ),
                RoutineExerciseConfig(
                    exercise = dbCurl,
                    targetSets = 1,
                    targetReps = 12,
                    targetWeightKg = 10.0,
                    targetImplementCount = 2,
                    setConfigs = listOf(RoutineSetConfig(setNumber = 1, targetReps = 12, targetWeightKg = 10.0, targetImplementCount = 2))
                )
            )
        )
        val pkg = com.bearbones.kumalift.domain.model.WorkoutPlanShareCodec.fromRoutine(
            routine = routine,
            strings = EnStrings,
            profile = ProfileSettings()
        )
        val encoded = com.bearbones.kumalift.domain.model.WorkoutPlanShareCodec.encodePlanCode(pkg)
        val decoded = com.bearbones.kumalift.domain.model.WorkoutPlanShareCodec.decodePlanInput(encoded)
        kotlin.test.assertNotNull(decoded)
        assertEquals(ExerciseLoggingType.TIME, decoded.routines.single().exercises[0].loggingType)
        assertNull(decoded.routines.single().exercises[0].targetReps)
        assertEquals(75, decoded.routines.single().exercises[0].targetDurationSeconds)
        assertEquals(2, decoded.routines.single().exercises[1].targetImplementCount)

        // 2. TimeUtils.formatEpochToDateString honors DateFormatPreference
        val epochMs = 1_767_272_400_000L // 2026-01-01 ~13:00 UTC (date order differs DMY vs MDY vs YMD)
        val dmy = com.bearbones.kumalift.core.util.formatEpochToDateString(
            epochMs = epochMs,
            language = AppLanguage.EN,
            pref = com.bearbones.kumalift.domain.model.DateFormatPreference.DMY
        )
        val mdy = com.bearbones.kumalift.core.util.formatEpochToDateString(
            epochMs = epochMs,
            language = AppLanguage.EN,
            pref = com.bearbones.kumalift.domain.model.DateFormatPreference.MDY
        )
        val ymd = com.bearbones.kumalift.core.util.formatEpochToDateString(
            epochMs = epochMs,
            language = AppLanguage.EN,
            pref = com.bearbones.kumalift.domain.model.DateFormatPreference.YMD
        )
        assertTrue(dmy.contains("/") && ymd.contains("-"))
        assertTrue(dmy != ymd && mdy.contains("/"))

        // 3. IdStrings.howToLogDialogBody handles localized equipment detail names cleanly
        assertTrue(IdStrings.howToLogDialogBody("EZ Barbel").contains("barbel", ignoreCase = true))
        assertTrue(IdStrings.howToLogDialogBody("Dumbel").contains("dumbel", ignoreCase = true))
        assertTrue(IdStrings.howToLogDialogBody("Kabel").contains("kabel", ignoreCase = true))
        assertTrue(IdStrings.howToLogDialogBody("Ketelbel").contains("kettlebell", ignoreCase = true))

        // 4. FitnessHistoryOrganizer & ExerciseDetailScreen exclude timed PRs from e1RM/weight rankings
        val mixedPrs = listOf(
            com.bearbones.kumalift.domain.model.PersonalRecord(
                exerciseId = plank.id,
                exerciseName = plank.name,
                weightKg = 10.0,
                reps = 0,
                estimated1RmKg = 10.0,
                durationSeconds = 90,
                prTier = com.bearbones.kumalift.domain.model.PersonalRecord.TIER_MAX_HOLD,
                dateAchieved = "11/12/2026",
                dateAchievedEpochMs = 1_796_900_000_000L
            )
        )
        val organized = com.bearbones.kumalift.domain.model.FitnessHistoryOrganizer.organizePersonalRecords(mixedPrs)
        assertEquals(0.0, organized.single().bestOneRmKg)
        assertEquals(0.0, organized.single().bestWeightKg)

        val detailTimedMetrics = com.bearbones.kumalift.features.library.resolveExerciseDetailPrMetrics(
            exercise = plank,
            livePrs = mixedPrs,
            formula = com.bearbones.kumalift.domain.model.OneRepMaxFormula.EPLEY,
            maxRepsForEstimate = 10
        )
        assertNull(detailTimedMetrics.heaviestWeightKg)
        assertNull(detailTimedMetrics.estimated1RmKg)
        assertEquals(90, detailTimedMetrics.bestDurationSeconds)
    }

    @Test
    fun remainingAudit_exerciseDetailChart_healthSyncFeedback_andAvatarCropMath() {
        // 1. ExerciseDetailScreen chart builder handles empty, weighted DB, and TIME hold exclusion
        val dbCurl = Exercise(
            id = "ex_db_curl_chart",
            name = "Dumbbell Curl",
            primaryMuscle = MuscleGroup.ARMS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.ISOLATION
        )
        val plank = Exercise(
            id = "ex_plank_chart",
            name = "Front Plank",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION,
            loggingType = ExerciseLoggingType.TIME
        )

        val emptySeries = com.bearbones.kumalift.features.library.buildExerciseDetailChartSeries(
            exercise = dbCurl,
            completedWorkouts = emptyList(),
            metric = com.bearbones.kumalift.features.library.MetricSwitcherType.HEAVIEST_WEIGHT,
            strings = EnStrings
        )
        assertTrue(emptySeries.bars.isEmpty())
        assertEquals(0.0, emptySeries.averageDisplay)

        val workout = Workout(
            id = "w_chart_1",
            title = "Arms",
            startTimeEpochMs = 1_796_900_000_000L,
            endTimeEpochMs = 1_796_903_600_000L,
            durationSeconds = 3600L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_db_1",
                    exercise = dbCurl,
                    sets = listOf(
                        SetLog(
                            id = "s_db_1",
                            setNumber = 1,
                            weightKg = 10.0,
                            reps = 10,
                            isCompleted = true,
                            implementCount = 2
                        )
                    )
                ),
                WorkoutExercise(
                    id = "we_plank_1",
                    exercise = plank,
                    sets = listOf(
                        SetLog(
                            id = "s_plank_1",
                            setNumber = 1,
                            weightKg = 0.0,
                            reps = null,
                            durationSeconds = 65,
                            isCompleted = true
                        )
                    )
                )
            )
        )

        val dbHeavySeries = com.bearbones.kumalift.features.library.buildExerciseDetailChartSeries(
            exercise = dbCurl,
            completedWorkouts = listOf(workout),
            metric = com.bearbones.kumalift.features.library.MetricSwitcherType.HEAVIEST_WEIGHT,
            weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
            language = AppLanguage.EN,
            dateFormat = com.bearbones.kumalift.domain.model.DateFormatPreference.DMY,
            strings = EnStrings
        )
        assertEquals(1, dbHeavySeries.bars.size)
        assertEquals(10.0, dbHeavySeries.bars.single().valueDisplay)
        assertTrue(dbHeavySeries.bars.single().detailSummary.contains("2 DB"))
        assertTrue(dbHeavySeries.bars.single().detailSummary.contains("10 reps"))

        val dbVolSeries = com.bearbones.kumalift.features.library.buildExerciseDetailChartSeries(
            exercise = dbCurl,
            completedWorkouts = listOf(workout),
            metric = com.bearbones.kumalift.features.library.MetricSwitcherType.BEST_SET_VOLUME,
            strings = EnStrings
        )
        // 10.0 kg x 2 DB x 10 reps = 200.0 kg
        assertEquals(200.0, dbVolSeries.bars.single().valueDisplay)

        val plankHoldSeries = com.bearbones.kumalift.features.library.buildExerciseDetailChartSeries(
            exercise = plank,
            completedWorkouts = listOf(workout),
            metric = com.bearbones.kumalift.features.library.MetricSwitcherType.HOLD_DURATION,
            strings = EnStrings
        )
        assertEquals(1, plankHoldSeries.bars.size)
        assertEquals(65.0, plankHoldSeries.bars.single().valueDisplay)
        assertEquals(EnStrings.secondsShort(65), plankHoldSeries.bars.single().compactValueLabel)

        val plankVolExcluded = com.bearbones.kumalift.features.library.buildExerciseDetailChartSeries(
            exercise = plank,
            completedWorkouts = listOf(workout),
            metric = com.bearbones.kumalift.features.library.MetricSwitcherType.BEST_SET_VOLUME,
            strings = EnStrings
        )
        assertTrue(plankVolExcluded.bars.isEmpty(), "TIME sets must not be coerced into reps volume")

        // 2. Manual Health Connect sync returns explicit blocked hint when disabled
        val disabledMsg = com.bearbones.kumalift.features.settings.resolveManualBodySyncBlockedMessage(
            settings = UserSettings(health = HealthSettings(healthEnabled = false, syncBodyMetrics = false)),
            disabledHint = EnStrings.healthSyncDisabledHint
        )
        assertEquals(EnStrings.healthSyncDisabledHint, disabledMsg)
        val allowedMsg = com.bearbones.kumalift.features.settings.resolveManualBodySyncBlockedMessage(
            settings = UserSettings(health = HealthSettings(healthEnabled = true, syncBodyMetrics = true)),
            disabledHint = EnStrings.healthSyncDisabledHint
        )
        assertNull(allowedMsg)

        // 3. computeAvatarCropRect accurately maps pan/zoom & clamps to image bounds
        val centeredRect = com.bearbones.kumalift.core.media.computeAvatarCropRect(
            imageWidth = 2000,
            imageHeight = 1000,
            viewportPx = 200f,
            scale = 1f,
            offsetX = 0f,
            offsetY = 0f
        )
        assertEquals(com.bearbones.kumalift.core.media.AvatarCropRect(left = 500, top = 0, size = 1000), centeredRect)

        val pannedZoomRect = com.bearbones.kumalift.core.media.computeAvatarCropRect(
            imageWidth = 2000,
            imageHeight = 1000,
            viewportPx = 200f,
            scale = 2f,
            offsetX = 100f,
            offsetY = 0f
        )
        assertEquals(com.bearbones.kumalift.core.media.AvatarCropRect(left = 500, top = 250, size = 500), pannedZoomRect)

        val clampedRect = com.bearbones.kumalift.core.media.computeAvatarCropRect(
            imageWidth = 1200,
            imageHeight = 900,
            viewportPx = 200f,
            scale = 3f,
            offsetX = -9999f,
            offsetY = 9999f
        )
        assertTrue(clampedRect.left in 0..(1200 - clampedRect.size))
        assertTrue(clampedRect.top in 0..(900 - clampedRect.size))
        assertEquals(300, clampedRect.size)

        // 4. AppStrings dateFormat labels provide distinct localized options
        assertEquals("Auto", EnStrings.dateFormatAutoLabel)
        assertEquals("Otomatis", IdStrings.dateFormatAutoLabel)
        assertEquals("DD/MM", EnStrings.dateFormatDmyLabel)
        assertEquals("Tgl/Bln", IdStrings.dateFormatDmyLabel)
    }

    @Test
    fun dynamicRoutineRestBadgeLabel_distinguishesUniformAndCustomPerSetRest() {
        val plank = Exercise(
            id = "ex_plank_rest_badge",
            name = "Plank",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION,
            loggingType = ExerciseLoggingType.TIME
        )
        fun badgeFor(setRests: List<Int?>, defaultRest: Int = 90): Pair<String, String> {
            val config = RoutineExerciseConfig(
                exercise = plank,
                targetSets = setRests.size.coerceAtLeast(1),
                restTimerSeconds = defaultRest,
                setConfigs = setRests.mapIndexed { idx, sec ->
                    RoutineSetConfig(
                        setNumber = idx + 1,
                        targetReps = null,
                        targetDurationSeconds = 45,
                        restTimerSeconds = sec
                    )
                }
            )
            val resolved = config.resolveUniformRestSeconds()
            return EnStrings.routineRestBadgeLabel(resolved) to IdStrings.routineRestBadgeLabel(resolved)
        }

        // Validation scenarios (even when exercise-level default restTimerSeconds differs at 90s / 30s)
        assertEquals("30s Rest" to "Rehat 30 dtk", badgeFor(listOf(30, 30, 30), defaultRest = 90))
        assertEquals("45s Rest" to "Rehat 45 dtk", badgeFor(listOf(45, 45, 45), defaultRest = 30))
        assertEquals("Custom Rest" to "Rehat Kustom", badgeFor(listOf(30, 45, 60), defaultRest = 30))
        assertEquals("Custom Rest" to "Rehat Kustom", badgeFor(listOf(60, 30, 60), defaultRest = 60))
        assertEquals("90s Rest" to "Rehat 90 dtk", badgeFor(listOf(90, 90, 90), defaultRest = 90))

        // Partial null inherits exercise default restTimerSeconds cleanly
        assertEquals("30s Rest" to "Rehat 30 dtk", badgeFor(listOf(30, null, 30), defaultRest = 30))
        assertEquals("Custom Rest" to "Rehat Kustom", badgeFor(listOf(45, null, 45), defaultRest = 30))
    }

    @Test
    fun personalExerciseLibrary_customStepsMediaValidatorAndFilter_coverScenariosAtoE() {
        val repo = ExerciseRepository(initialExercises = SeedData.defaultExercises)

        // Scenario A: Custom exercise with GIF path, custom equipment, custom muscles, description, and steps
        val created = repo.addCustomExercise(
            name = "Landmine Z-Press",
            primaryMuscle = MuscleGroup.FULL_BODY,
            equipment = Equipment.OTHER,
            secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.ARMS),
            movementType = MovementType.COMPOUND,
            loggingType = ExerciseLoggingType.REPS,
            subMuscle = "Anterior Delts",
            secondaryMuscleDetails = "Forearms",
            equipmentDetail = "Landmine Sleeve",
            description = "Seated torso-braced overhead press on landmine arc.",
            instructionSteps = listOf("Sit tall with legs extended", "Press barbell overhead cleanly"),
            mediaPath = "/data/user/0/com.bearbones.kumalift/files/custom_exercise_media/ex_zpress.gif"
        )
        assertTrue(created.isCustomExercise)
        assertTrue(created.hasLocalCustomMedia)
        assertTrue(created.hasAnimatedCustomMedia())
        assertEquals(listOf("Sit tall with legs extended", "Press barbell overhead cleanly"), created.getEffectiveSteps(EnStrings))
        assertEquals("Anterior Delts", created.localizedMuscleSubtitle(EnStrings))
        assertEquals("Landmine Sleeve", created.localizedEquipmentDetail(EnStrings))
        assertEquals("Core, Arms, Forearms", created.localizedSecondaryMuscles(EnStrings))

        // Scenario B & C: Custom exercise without media & without instructions shows empty steps (no fake dataset boilerplate)
        val minimalCustom = repo.addCustomExercise(
            name = "Minimal Custom Squat",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.BODYWEIGHT
        )
        assertFalse(minimalCustom.hasLocalCustomMedia)
        assertTrue(minimalCustom.getEffectiveSteps(EnStrings).isEmpty(), "Custom exercise without instructions must return empty list")
        assertTrue(minimalCustom.getEffectiveSteps(IdStrings).isEmpty())

        // Scenario D: Update custom exercise updates fields cleanly while keeping custom identity
        val edited = repo.updateCustomExercise(
            exerciseId = created.id,
            name = "Half-Kneeling Landmine Press",
            primaryMuscle = MuscleGroup.SHOULDERS,
            equipment = Equipment.OTHER,
            secondaryMuscles = listOf(MuscleGroup.CORE),
            movementType = MovementType.COMPOUND,
            loggingType = ExerciseLoggingType.REPS,
            subMuscle = "Upper Traps",
            secondaryMuscleDetails = "Serratus",
            equipmentDetail = "T-Bar Landmine",
            description = "Kneeling press variation.",
            instructionSteps = listOf("Kneel on pad", "Drive upward cleanly"),
            mediaPath = "/data/user/0/com.bearbones.kumalift/files/custom_exercise_media/ex_kneeling.png"
        )
        assertNotNull(edited)
        assertFalse(edited.hasAnimatedCustomMedia())
        assertTrue(edited.hasLocalCustomMedia)
        assertEquals("Half-Kneeling Landmine Press", repo.getExerciseById(created.id)?.name)

        // Scenario E: Built-in exercise retains dataset steps and cannot be deleted
        val bench = repo.getExerciseById("0025")
        assertNotNull(bench)
        assertFalse(bench.isCustomExercise)
        assertTrue(bench.getEffectiveSteps(EnStrings).isNotEmpty())
        assertNull(repo.deleteCustomExercise("0025"))
        assertNotNull(repo.getExerciseById("0025"))

        // Custom exercise CAN be deleted cleanly while leaving built-in exercises intact
        assertNotNull(repo.deleteCustomExercise(minimalCustom.id))
        assertNull(repo.getExerciseById(minimalCustom.id))

        // LibraryFilterState matches custom metadata and onlyCustom toggle
        val filterState = com.bearbones.kumalift.features.library.LibraryFilterState(
            initialSearchQuery = "T-Bar Landmine",
            initialOnlyCustom = true
        )
        assertTrue(filterState.matches(edited))
        assertFalse(filterState.matches(bench))

        // Magic-byte validation for supported formats
        val gifHeader = "GIF89a".encodeToByteArray() + byteArrayOf(1, 0, 1, 0)
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00)
        val jpgHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val webpHeader = "RIFF1234WEBP".encodeToByteArray()
        assertEquals("image/gif", com.bearbones.kumalift.core.media.CustomExerciseMediaValidator.inspectFormat(gifHeader)?.mimeType)
        assertEquals("image/png", com.bearbones.kumalift.core.media.CustomExerciseMediaValidator.inspectFormat(pngHeader)?.mimeType)
        assertEquals("image/jpeg", com.bearbones.kumalift.core.media.CustomExerciseMediaValidator.inspectFormat(jpgHeader)?.mimeType)
        assertEquals("image/webp", com.bearbones.kumalift.core.media.CustomExerciseMediaValidator.inspectFormat(webpHeader)?.mimeType)
        assertNull(com.bearbones.kumalift.core.media.CustomExerciseMediaValidator.inspectFormat("PLAIN_TEXT_INVALID".encodeToByteArray()))
    }

    @Test
    fun auditRegression_prReconciliationSupersededFlagsAndRefreshMetadata() {
        val prRepo = PersonalRecordRepository()
        val workoutRepo = WorkoutRepository(prRepository = prRepo)
        val squat = Exercise(
            id = "ex_audit_squat",
            name = "Audit Squat",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )

        // Session 1 establishes 100kg x 5 PR on completedWorkout set 1
        workoutRepo.startEmptyWorkout("Audit Session 1")
        workoutRepo.addExerciseToActiveWorkout(squat)
        val we1 = workoutRepo.activeWorkout.value!!.exercises.single()
        val set1Id = we1.sets.first().id
        workoutRepo.updateSet(we1.id, set1Id, 100.0, 5)
        workoutRepo.toggleSetCompletion(we1.id, set1Id) {}
        assertTrue(workoutRepo.activeWorkout.value!!.exercises.single().sets.first().isPr)
        val w1 = workoutRepo.finishWorkout()!!
        assertTrue(w1.exercises.single().sets.first().isPr)

        // Session 2 logs 120kg x 5 -> supersedes Session 1 PR; old completedWorkouts set MUST lose isPr = false
        workoutRepo.startEmptyWorkout("Audit Session 2")
        workoutRepo.addExerciseToActiveWorkout(squat)
        val we2 = workoutRepo.activeWorkout.value!!.exercises.single()
        val set2Id = we2.sets.first().id
        workoutRepo.updateSet(we2.id, set2Id, 120.0, 5)
        workoutRepo.toggleSetCompletion(we2.id, set2Id) {}
        assertTrue(workoutRepo.activeWorkout.value!!.exercises.single().sets.first().isPr)
        assertFalse(
            workoutRepo.completedWorkouts.value.single().exercises.single().sets.first().isPr,
            "Superseded historical PR set must immediately lose isPr=true in memory"
        )

        // refreshActiveExerciseMetadata converts uncompleted REPS exercise to TIME sets cleanly
        val customReps = Exercise(
            id = "custom_switch_mode",
            name = "Custom Hold",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION,
            loggingType = ExerciseLoggingType.REPS
        )
        workoutRepo.addExerciseToActiveWorkout(customReps)
        workoutRepo.refreshActiveExerciseMetadata(customReps.copy(loggingType = ExerciseLoggingType.TIME, isIsometric = true))
        val refreshedWe = workoutRepo.activeWorkout.value!!.exercises.first { it.exercise.id == customReps.id }
        assertEquals(ExerciseLoggingType.TIME, refreshedWe.exercise.effectiveLoggingType())
        assertTrue(refreshedWe.sets.all { it.reps == null && (it.durationSeconds ?: 0) > 0 })
        workoutRepo.cancelWorkout()
    }

    @Test
    fun auditRegression_progressionHighRepsRestTimerPausedZeroAndAiGuardrails() {
        // 1. ProgressionAdvisor never outputs inverted "15-10" range when minReps > upperRep
        val bench = Exercise(
            id = "0025",
            name = "Barbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        val highRepsSets = listOf(
            SetLog(id = "s_hr1", setNumber = 1, weightKg = 60.0, reps = 15, isCompleted = true),
            SetLog(id = "s_hr2", setNumber = 2, weightKg = 60.0, reps = 15, isCompleted = true)
        )
        val advice = ProgressionAdvisor.advise(
            exercise = bench,
            previousSets = highRepsSets,
            currentWeightKg = 60.0,
            trainingGoal = TrainingGoal.HYPERTROPHY
        )
        assertTrue(advice is ProgressionAdvice.IncreaseWeight)
        assertFalse(advice.details.contains("15-10"), "Advice must not show inverted range: ${advice.details}")

        // 2. RestTimer paused countdown reduced via addSeconds <= 0 transitions cleanly to COMPLETED
        val rtScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val rt = RestTimer(rtScope)
        rt.start(30, "Bench")
        rt.pause()
        rt.addSeconds(-30)
        assertEquals(com.bearbones.kumalift.core.timer.TimerStatus.COMPLETED, rt.state.value.status)
        assertEquals(0, rt.state.value.remainingSeconds)
        rt.dismiss()

        // 3. RestTimerCoordinator preserves overtime epoch on recovery
        val recoveryTimer = com.bearbones.kumalift.core.timer.RestTimerCoordinator.rehydrateFromSnapshot(
            snapshot = com.bearbones.kumalift.core.timer.PersistedRestTimerSnapshot(
                targetEndEpochMs = 1_000_000L,
                targetEndElapsedMs = 500_000L,
                totalSeconds = 60,
                pausedRemainingSeconds = null,
                exerciseName = "Squat"
            ),
            nowEpochMs = 1_012_000L,
            nowElapsedMs = 512_000L,
            resyncPlatform = false
        )
        assertEquals(com.bearbones.kumalift.core.timer.TimerStatus.COMPLETED, recoveryTimer.state.value.status)
        assertEquals(1_000_000L, recoveryTimer.targetEndEpochMs)
        recoveryTimer.dismiss()
        rtScope.cancel()

        // 4. AiWebUrlValidator blocks non-HTTPS / private IPs for chat image loader guard
        assertNull(com.bearbones.kumalift.core.ai.AiWebUrlValidator.validateExternalWebUrl("https://example.com/diagram.png"))
        assertNotNull(com.bearbones.kumalift.core.ai.AiWebUrlValidator.validateExternalWebUrl("http://example.com/diagram.png"))
        assertNotNull(com.bearbones.kumalift.core.ai.AiWebUrlValidator.validateExternalWebUrl("https://127.0.0.1/internal.png"))

        // 5. KumaAiToolExecutor confirmation gating & staged custom exercise preview in update/active-add
        val exRepo = ExerciseRepository()
        val rtRepo = RoutineRepository()
        val progRepo = TrainingProgramRepository()
        val schedRepo = WorkoutScheduleRepository()
        val mesoRepo = MesocycleRepository()
        val readyRepo = DailyReadinessRepository()
        val prRepo2 = PersonalRecordRepository()
        val wRepo = WorkoutRepository(prRepository = prRepo2)
        val sRepo = SettingsRepository()
        val executor = com.bearbones.kumalift.domain.ai.KumaAiToolExecutor(
            exRepo, rtRepo, progRepo, schedRepo, mesoRepo, readyRepo, prRepo2, wRepo, sRepo, null
        )

        val prefOp = AiProposedOperation(
            id = "op_pref",
            actionType = AiActionType.UPDATE_AI_PREFERENCES,
            operationKind = AiOperationKind.UPDATE,
            title = "Prefs",
            payloadJson = "{}"
        )
        assertTrue(executor.requiresExplicitConfirmation(listOf(prefOp)))

        val startOp = AiProposedOperation(
            id = "op_start",
            actionType = AiActionType.START_WORKOUT_SESSION,
            operationKind = AiOperationKind.ADD,
            title = "Start",
            payloadJson = "{}"
        )
        assertFalse(executor.requiresExplicitConfirmation(listOf(startOp)))
        wRepo.startEmptyWorkout("Active")
        assertTrue(executor.requiresExplicitConfirmation(listOf(startOp)))

        val existingRoutine = RoutineBlueprint(
            id = "rt_ai_upd",
            title = "Pull",
            splitCategory = "Pull",
            muscleFocus = "BACK",
            exerciseConfigs = listOf(RoutineExerciseConfig(exRepo.exercises.value.first(), targetSets = 3, targetReps = 8))
        )
        rtRepo.addRoutine(existingRoutine)
        val session = KumaAiToolSessionState()
        val stageExRes = executor.executeCall(
            com.bearbones.kumalift.domain.ai.GeminiFunctionCall(
                "stage_create_exercise",
                kotlinx.serialization.json.buildJsonObject {
                    put("name", kotlinx.serialization.json.JsonPrimitive("Staged Row"))
                    put("primaryMuscle", kotlinx.serialization.json.JsonPrimitive("BACK"))
                    put("equipment", kotlinx.serialization.json.JsonPrimitive("DUMBBELL"))
                }
            ),
            session,
            EnStrings
        )
        val pendingExId = session.stagedOperations.last().id
        executor.executeCall(
            com.bearbones.kumalift.domain.ai.GeminiFunctionCall(
                "stage_update_routine",
                kotlinx.serialization.json.buildJsonObject {
                    put("routineId", kotlinx.serialization.json.JsonPrimitive("rt_ai_upd"))
                    put(
                        "exercises",
                        kotlinx.serialization.json.buildJsonArray {
                            add(kotlinx.serialization.json.buildJsonObject {
                                put("exerciseId", kotlinx.serialization.json.JsonPrimitive(pendingExId))
                                put("targetSets", kotlinx.serialization.json.JsonPrimitive(3))
                                put("targetReps", kotlinx.serialization.json.JsonPrimitive(10))
                            })
                        }
                    )
                }
            ),
            session,
            EnStrings
        )
        assertEquals(
            "Staged Row",
            session.stagedOperations.last().previewDetail?.updatedExercises?.single()?.name
        )
        executor.executeCall(
            com.bearbones.kumalift.domain.ai.GeminiFunctionCall(
                "stage_add_exercise_to_active_workout",
                kotlinx.serialization.json.buildJsonObject {
                    put("exerciseId", kotlinx.serialization.json.JsonPrimitive(pendingExId))
                }
            ),
            session,
            EnStrings
        )
        assertEquals("Staged Row", session.stagedOperations.last().title)
        wRepo.cancelWorkout()
    }

    @Test
    fun remainingIssuesGroup1And2_shareMetadataAdherenceVolumeFormattingAndPrBodyweight() {
        // 1. ProgramShareBuilder formats TIME exercises in sec (not reps) and preserves full custom exercise metadata on share round-trip
        val richCustom = Exercise(
            id = "custom_dragon_hold",
            name = "Dragon Flag Hold",
            primaryMuscle = MuscleGroup.CORE,
            subMuscle = "Lower Abs",
            secondaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.LEGS),
            secondaryMuscleDetails = "Hip Flexors",
            equipment = Equipment.DUMBBELL,
            equipmentDetail = "Bench + Single DB",
            movementType = MovementType.COMPOUND,
            description = "Controlled isometric body lever hold",
            instructionSteps = listOf("Grip bench behind head", "Lower body straight and hold"),
            loggingType = ExerciseLoggingType.TIME,
            isIsometric = true
        )
        val routine = RoutineBlueprint(
            id = "rt_hold_share",
            programId = "prog_hold",
            title = "Core Day",
            splitCategory = "Custom",
            muscleFocus = "Core",
            exerciseConfigs = listOf(
                RoutineExerciseConfig(
                    exercise = richCustom,
                    targetSets = 3,
                    targetReps = null,
                    targetDurationSeconds = 40,
                    targetImplementCount = 2
                )
            )
        )
        val renderData = com.bearbones.kumalift.domain.share.ProgramShareBuilder.build(
            programTitle = "Core Program",
            routines = listOf(routine),
            scope = com.bearbones.kumalift.domain.share.ProgramShareScope.WHOLE_PROGRAM,
            selectedRoutineId = null,
            selectedExerciseKeys = emptySet(),
            showTargets = false,
            weightUnit = com.bearbones.kumalift.domain.model.WeightUnit.KG,
            language = AppLanguage.EN,
            s = EnStrings
        )
        val shareRow = renderData.columns.single().exercises.single()
        assertFalse(shareRow.setsRepsLabel.contains("reps", ignoreCase = true), "TIME share label must not emit 'reps'")
        assertTrue(shareRow.setsRepsLabel.contains("sec"), "TIME share label must emit sec duration: ${shareRow.setsRepsLabel}")

        val sharedPkg = com.bearbones.kumalift.domain.share.ProgramShareBuilder.buildScopedPlanPackage(
            programTitle = "Core Program",
            routines = listOf(routine),
            scope = com.bearbones.kumalift.domain.share.ProgramShareScope.WHOLE_PROGRAM,
            selectedRoutineId = null,
            selectedExerciseKeys = emptySet(),
            creatorTag = "tester",
            s = EnStrings
        )
        val encodedLink = com.bearbones.kumalift.domain.model.WorkoutPlanShareCodec.encodeDeepLink(sharedPkg)
        val decodedPkg = com.bearbones.kumalift.domain.model.WorkoutPlanShareCodec.decodePlanInput(encodedLink)!!
        val targetExRepo = com.bearbones.kumalift.data.repository.ExerciseRepository(emptyList())
        val targetRtRepo = RoutineRepository(initialRoutines = emptyList())
        val targetProgRepo = com.bearbones.kumalift.data.repository.TrainingProgramRepository()
        com.bearbones.kumalift.domain.model.WorkoutPlanShareImporter.importAsPersonalCopy(
            pkg = decodedPkg,
            exerciseRepository = targetExRepo,
            routineRepository = targetRtRepo,
            trainingProgramRepository = targetProgRepo,
            settingsRepository = SettingsRepository()
        )
        val importedEx = targetExRepo.exercises.value.single()
        assertEquals(ExerciseLoggingType.TIME, importedEx.loggingType)
        assertEquals(listOf(MuscleGroup.BACK, MuscleGroup.LEGS), importedEx.secondaryMuscles)
        assertEquals("Lower Abs", importedEx.subMuscle)
        assertEquals("Bench + Single DB", importedEx.equipmentDetail)
        assertEquals("Controlled isometric body lever hold", importedEx.description)
        assertEquals(listOf("Grip bench behind head", "Lower body straight and hold"), importedEx.instructionSteps)
        assertEquals(2, targetRtRepo.routines.value.single().effectiveConfigs.single().targetImplementCount)

        // 2. Shared compact volume formatter enforces 10_000L threshold and locale-aware separator
        assertEquals("2.450", com.bearbones.kumalift.core.util.NumberFormatUtils.formatCompactVolume(2450L, AppLanguage.ID))
        assertEquals("2,450", com.bearbones.kumalift.core.util.NumberFormatUtils.formatCompactVolume(2450L, AppLanguage.EN))
        assertEquals("12,5k", com.bearbones.kumalift.core.util.NumberFormatUtils.formatCompactVolume(12500L, AppLanguage.ID))
        assertEquals("12.5k", com.bearbones.kumalift.core.util.NumberFormatUtils.formatCompactVolume(12500L, AppLanguage.EN))

        // 3. Weekly adherence & Widget count unique training days (2 sessions same Monday == 1 day / 3 target == 33%)
        val mondayMorning = kotlinx.datetime.LocalDateTime.parse("2026-12-07T08:00:00").toInstant(TimeZone.UTC).toEpochMilliseconds()
        val mondayEvening = kotlinx.datetime.LocalDateTime.parse("2026-12-07T18:00:00").toInstant(TimeZone.UTC).toEpochMilliseconds()
        val wednesdayNow = kotlinx.datetime.LocalDateTime.parse("2026-12-09T12:00:00").toInstant(TimeZone.UTC).toEpochMilliseconds()
        val wMon1 = Workout(id = "w_m1", title = "AM", startTimeEpochMs = mondayMorning, isFinished = true)
        val wMon2 = Workout(id = "w_m2", title = "PM", startTimeEpochMs = mondayEvening, isFinished = true)
        val adherence = com.bearbones.kumalift.domain.model.WeeklyAdherenceCalculator.calculate(
            completedWorkouts = listOf(wMon1, wMon2),
            programs = emptyList(),
            routines = emptyList(),
            scheduledEvents = emptyList(),
            firstDayOfWeek = com.bearbones.kumalift.domain.model.FirstDayOfWeek.MONDAY,
            fallbackDaysPerWeek = 3,
            nowEpochMs = wednesdayNow,
            timeZone = TimeZone.UTC
        )
        assertEquals(2, adherence.completedSessionsCount)
        assertEquals(1, adherence.completedDaysCount)
        assertEquals(33, adherence.adherencePct)
        val widgetSnap = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = null,
            completedWorkouts = listOf(wMon1, wMon2),
            personalRecords = emptyList(),
            programs = emptyList(),
            routines = emptyList(),
            scheduledEvents = emptyList(),
            settings = UserSettings(),
            strings = EnStrings,
            nowEpochMs = wednesdayNow,
            timeZone = TimeZone.UTC
        ) as WorkoutWidgetSnapshot.Idle
        assertEquals(1, widgetSnap.weeklyCompletedWorkouts)

        // 4. MuscleVolumeCalculator & MuscleRecoveryTracker bucket by startTimeEpochMs consistently
        val oldStart = wednesdayNow - (8 * 86_400_000L) // Started 8 days ago (outside 7-day & 72h windows)
        val insideEnd = wednesdayNow - 1000L // Unusually late endTimeEpochMs must not pull old workout into recent bucket
        val oldMidnightWorkout = Workout(
            id = "w_old_start",
            title = "Old Start",
            startTimeEpochMs = oldStart,
            endTimeEpochMs = insideEnd,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_old",
                    exercise = richCustom.copy(loggingType = ExerciseLoggingType.REPS, isIsometric = false),
                    sets = listOf(SetLog("s_old", 1, weightKg = 20.0, reps = 10, isCompleted = true))
                )
            )
        )
        val volMap = com.bearbones.kumalift.domain.model.MuscleVolumeCalculator.calculateWeeklyVolume(
            completedWorkouts = listOf(oldMidnightWorkout),
            currentEpochMs = wednesdayNow
        )
        assertEquals(0, volMap[MuscleGroup.CORE]?.weeklySets ?: 0)
        val recList = com.bearbones.kumalift.domain.model.MuscleRecoveryTracker.calculateRecovery(
            completedWorkouts = listOf(oldMidnightWorkout),
            currentEpochMs = wednesdayNow
        )
        assertEquals(0, recList.first { it.muscleGroup == MuscleGroup.CORE }.setsLast72h)

        // 5. PersonalRecordRepository includes user bodyweight in Set Vol PR only when BODYWEIGHT_PLUS_ADDED is enabled
        val pullUp = Exercise(
            id = "ex_weighted_pullup",
            name = "Pull Up",
            primaryMuscle = MuscleGroup.BACK,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.COMPOUND
        )
        val bwSettings = CalculationSettings(
            repRangePrs = false,
            bodyweightVolumeMode = com.bearbones.kumalift.domain.model.BodyweightVolumeMode.BODYWEIGHT_PLUS_ADDED,
            prMetrics = setOf(com.bearbones.kumalift.domain.model.PrMetricType.SET_VOLUME)
        )
        val prRepoBw = com.bearbones.kumalift.data.repository.PersonalRecordRepository(
            calculationSettingsProvider = { bwSettings },
            bodyweightKgProvider = { 70.0 }
        )
        // Set 1: +20kg x 5 -> effective load = 90kg -> Set Vol = 450kg
        val pr1 = prRepoBw.detectAndRecordPr(pullUp, weightKg = 20.0, reps = 5, sourceSetId = "s_pu_1")
        assertNotNull(pr1)
        // Set 2: +10kg x 7 -> external only = 70 (< 100), but BW+added = 80*7 = 560 (> 450) -> new Set Vol PR
        val pr2 = prRepoBw.detectAndRecordPr(pullUp, weightKg = 10.0, reps = 7, sourceSetId = "s_pu_2")
        assertNotNull(pr2)
        assertEquals("Set Vol PR", pr2.prTier)
        assertEquals("s_pu_2", pr2.sourceSetId)
    }

    @Test
    fun auditProtocol2026ConfirmedBugRegressions() {
        // 1. ExerciseRepository.updateCustomExercise rejects non-custom built-in IDs
        val exRepo = ExerciseRepository()
        val builtInFirst = exRepo.exercises.value.first { !it.id.startsWith("custom_") }
        val rejectedUpdate = exRepo.updateCustomExercise(
            exerciseId = builtInFirst.id,
            name = "Tampered BuiltIn",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL
        )
        assertNull(rejectedUpdate)
        assertEquals(builtInFirst.name, exRepo.getExerciseById(builtInFirst.id)?.name)

        // 2. Single-best PR mode preserves higher Set Vol PR when weight PR is later beaten (matches recompute)
        val bench = sampleExercise("ex_set_vol_parity")
        val calcSettings = CalculationSettings(
            repRangePrs = false,
            prMetrics = setOf(
                com.bearbones.kumalift.domain.model.PrMetricType.WEIGHT,
                com.bearbones.kumalift.domain.model.PrMetricType.E1RM,
                com.bearbones.kumalift.domain.model.PrMetricType.SET_VOLUME
            )
        )
        val prRepo = PersonalRecordRepository(calculationSettingsProvider = { calcSettings })
        val workoutRepo = WorkoutRepository(prRepository = prRepo)
        workoutRepo.startEmptyWorkout("Set Vol Parity")
        workoutRepo.addExerciseToActiveWorkout(bench)
        val weBench = workoutRepo.activeWorkout.value!!.exercises.single()
        workoutRepo.addSetToExercise(weBench.id)
        val sets = workoutRepo.activeWorkout.value!!.exercises.single().sets
        // Set 1: 80 x 10 -> vol = 800 ("1RM PR")
        workoutRepo.updateSet(weBench.id, sets[0].id, weightKg = 80.0, reps = 10)
        workoutRepo.toggleSetCompletion(weBench.id, sets[0].id) {}
        // Set 2: 100 x 1 -> vol = 100 ("1RM PR", Set 1 must remain as "Set Vol PR")
        workoutRepo.updateSet(weBench.id, sets[1].id, weightKg = 100.0, reps = 1)
        workoutRepo.toggleSetCompletion(weBench.id, sets[1].id) {}

        val incrementalPrs = prRepo.personalRecords.value.filter { it.exerciseId == bench.id }
        assertTrue(incrementalPrs.any { it.prTier == "1RM PR" && it.sourceSetId == sets[1].id })
        assertTrue(incrementalPrs.any { it.prTier == "Set Vol PR" && it.sourceSetId == sets[0].id })

        workoutRepo.finishWorkout()
        val liveSourceIds = prRepo.personalRecords.value.filter { it.exerciseId == bench.id }.map { it.sourceSetId }.toSet()
        prRepo.recomputePersonalRecordsForExercise(bench.id, workoutRepo.completedWorkouts.value, calcSettings)
        val recomputedSourceIds = prRepo.personalRecords.value.filter { it.exerciseId == bench.id }.map { it.sourceSetId }.toSet()
        assertEquals(liveSourceIds, recomputedSourceIds)

        // 3. replaceExerciseInActiveWorkout resets swapped set completion/weight & revokes old PR without minting fake PR
        val curl = sampleExercise("ex_curl_swap").copy(name = "Barbell Curl", primaryMuscle = MuscleGroup.ARMS)
        workoutRepo.startEmptyWorkout("Swap Guard")
        workoutRepo.addExerciseToActiveWorkout(bench)
        val weSwap = workoutRepo.activeWorkout.value!!.exercises.single()
        val sSwap = weSwap.sets.first()
        workoutRepo.updateSet(weSwap.id, sSwap.id, weightKg = 120.0, reps = 5)
        workoutRepo.toggleSetCompletion(weSwap.id, sSwap.id) {}
        assertTrue(prRepo.personalRecords.value.any { it.exerciseId == bench.id && it.sourceSetId == sSwap.id })

        workoutRepo.replaceExerciseInActiveWorkout(weSwap.id, curl)
        val swappedWe = workoutRepo.activeWorkout.value!!.exercises.single()
        assertEquals(curl.id, swappedWe.exercise.id)
        assertTrue(swappedWe.sets.all { !it.isCompleted && !it.isPr && it.weightKg == 0.0 })
        assertFalse(prRepo.personalRecords.value.any { it.exerciseId == curl.id })
        assertFalse(prRepo.personalRecords.value.any { it.sourceSetId == sSwap.id })

        // 4. KumaAiToolExecutor preserves TIME hold targets & 2-DB implementCount and rejects extreme weights
        val timedCustom = exRepo.addCustomExercise(
            name = "L-Sit Custom",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.TIME
        )
        val dbEx = exRepo.addCustomExercise(
            name = "Dumbbell Curl Test",
            primaryMuscle = MuscleGroup.ARMS,
            equipment = Equipment.DUMBBELL
        )
        val rtRepo = RoutineRepository()
        val progRepo = TrainingProgramRepository()
        val schedRepo = WorkoutScheduleRepository()
        val mesoRepo = MesocycleRepository()
        val readyRepo = DailyReadinessRepository()
        val sRepo = SettingsRepository(UserSettings())
        val executor = com.bearbones.kumalift.domain.ai.KumaAiToolExecutor(
            exRepo, rtRepo, progRepo, schedRepo, mesoRepo, readyRepo, prRepo, workoutRepo, sRepo, null
        )
        val aiSession = KumaAiToolSessionState()
        val createArgs = buildJsonObject {
            put("title", "AI Isometric + DB Routine")
            put("exercises", buildJsonArray {
                add(buildJsonObject {
                    put("exerciseId", timedCustom.id)
                    put("targetSets", 3)
                    put("targetDurationSeconds", 55)
                    put("targetWeightKg", 99999.0)
                })
                add(buildJsonObject {
                    put("exerciseId", dbEx.id)
                    put("targetSets", 3)
                    put("targetReps", 12)
                    put("targetWeightKg", 15.0)
                    put("targetImplementCount", 2)
                })
            })
        }
        executor.executeCall(
            com.bearbones.kumalift.domain.ai.GeminiFunctionCall("stage_create_routine", createArgs),
            aiSession,
            EnStrings
        )
        val proposal = com.bearbones.kumalift.domain.ai.AiActionProposal(
            id = "prop_audit_ai",
            summary = "Create AI routine",
            operations = aiSession.stagedOperations.toList()
        )
        val commitRes = executor.commitProposalWithSummary(proposal, "th_1", EnStrings, "Create AI routine")
        assertTrue(commitRes.success, commitRes.detail)
        val savedRoutine = rtRepo.routines.value.single { it.title == "AI Isometric + DB Routine" }
        val timedCfg = savedRoutine.effectiveConfigs.single { it.exercise.id == timedCustom.id }
        assertNull(timedCfg.targetReps)
        assertEquals(55, timedCfg.targetDurationSeconds)
        assertNull(timedCfg.targetWeightKg)
        val dbCfg = savedRoutine.effectiveConfigs.single { it.exercise.id == dbEx.id }
        assertEquals(2, dbCfg.targetImplementCount)
        assertEquals(15.0, dbCfg.targetWeightKg)

        // 5. KumaAiToolExecutor show_exercise_visuals keeps custom local media paths free of android_asset prefix
        val customWithLocalMedia = exRepo.updateCustomExercise(
            exerciseId = timedCustom.id,
            name = timedCustom.name,
            primaryMuscle = timedCustom.primaryMuscle,
            equipment = timedCustom.equipment,
            loggingType = ExerciseLoggingType.TIME,
            mediaPath = "/data/user/0/com.bearbones.kumalift/files/custom_exercise_media/ex_thumb.jpg"
        )!!
        val visualsSession = KumaAiToolSessionState()
        val visualsArgs = buildJsonObject {
            put("exerciseIds", buildJsonArray { add(kotlinx.serialization.json.JsonPrimitive(customWithLocalMedia.id)) })
        }
        executor.executeCall(
            com.bearbones.kumalift.domain.ai.GeminiFunctionCall("show_exercise_visuals", visualsArgs),
            visualsSession,
            EnStrings
        )
        assertTrue(visualsSession.assistantImages.contains(customWithLocalMedia.thumbnailUrl))
        assertFalse(visualsSession.assistantImages.any { it.contains("file:///android_asset/") })
    }
}
