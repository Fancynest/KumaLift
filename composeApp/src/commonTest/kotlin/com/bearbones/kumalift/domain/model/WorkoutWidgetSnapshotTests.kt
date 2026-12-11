package com.bearbones.kumalift.domain.model

import com.bearbones.kumalift.core.localization.EnStrings
import com.bearbones.kumalift.core.localization.IdStrings
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutWidgetSnapshotTests {

    private val bench = Exercise(
        id = "bench",
        name = "Barbell Bench Press",
        primaryMuscle = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL
    )

    private val squat = Exercise(
        id = "squat",
        name = "Back Squat",
        primaryMuscle = MuscleGroup.LEGS,
        equipment = Equipment.BARBELL
    )

    private fun epochMs(isoLocal: String): Long =
        LocalDateTime.parse(isoLocal).toInstant(TimeZone.UTC).toEpochMilliseconds()

    @Test
    fun idleStateRespectsFirstDayOfWeekAndScheduledRoutineAndLatestPr() {
        // Wednesday 2026-12-09
        val nowMs = epochMs("2026-12-09T14:00:00")
        val pushRoutine = RoutineBlueprint(
            id = "r_push",
            title = "Push Day A",
            splitCategory = "PPL Split",
            muscleFocus = "Chest",
            scheduledDays = listOf(1, 3, 5) // Mon, Wed (3), Fri
        )
        val mondayWorkout = Workout(
            id = "w1",
            title = "Push Day",
            startTimeEpochMs = epochMs("2026-12-07T09:00:00"),
            isFinished = true
        )
        val sundayWorkout = Workout(
            id = "w_sun",
            title = "Sunday Cardio",
            startTimeEpochMs = epochMs("2026-12-06T10:00:00"),
            isFinished = true
        )
        val olderPr = PersonalRecord(
            exerciseId = squat.id,
            exerciseName = squat.name,
            weightKg = 100.0,
            reps = 5,
            estimated1RmKg = 116.6,
            dateAchieved = "Dec 1",
            dateAchievedEpochMs = epochMs("2026-12-01T10:00:00")
        )
        val newerPr = PersonalRecord(
            exerciseId = bench.id,
            exerciseName = bench.name,
            weightKg = 82.5,
            reps = 6,
            estimated1RmKg = 99.0,
            dateAchieved = "Dec 7",
            dateAchievedEpochMs = epochMs("2026-12-07T10:00:00")
        )

        val mondaySettings = UserSettings(
            units = UnitSettings(firstDayOfWeek = FirstDayOfWeek.MONDAY, weightUnit = WeightUnit.KG),
            appearance = AppearanceSettings(language = AppLanguage.ID)
        )

        val mondaySnap = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = null,
            completedWorkouts = listOf(sundayWorkout, mondayWorkout),
            personalRecords = listOf(olderPr, newerPr),
            programs = listOf(TrainingProgram.DEFAULT_HYPERTROPHY),
            routines = listOf(pushRoutine),
            scheduledEvents = emptyList(),
            settings = mondaySettings,
            strings = IdStrings,
            nowEpochMs = nowMs,
            timeZone = TimeZone.UTC
        )

        val idle = assertIs<WorkoutWidgetSnapshot.Idle>(mondaySnap)
        assertEquals(1, idle.weeklyCompletedWorkouts)
        assertEquals(3, idle.weeklyTargetWorkouts)
        assertEquals(listOf("S", "S", "R", "K", "J", "S", "M"), idle.weeklyDays.map { it.dayLetter })
        assertTrue(idle.weeklyDays[0].isCompleted) // Monday workout done
        assertFalse(idle.weeklyDays[2].isCompleted)
        assertTrue(idle.weeklyDays[2].isToday) // Wednesday today
        assertEquals("Push Day A", idle.todayPlanTitle)
        assertEquals("r_push", idle.todayRoutineId)
        assertFalse(idle.isRestDay)
        assertEquals("Barbell Bench Press", idle.latestPrExerciseName)
        assertEquals("82,5 kg × 6", idle.latestPrDetailText)

        // With Sunday as week start, Sunday's workout is included
        val sundaySettings = mondaySettings.copy(
            units = mondaySettings.units.copy(firstDayOfWeek = FirstDayOfWeek.SUNDAY),
            appearance = mondaySettings.appearance.copy(language = AppLanguage.EN)
        )
        val sundaySnap = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = null,
            completedWorkouts = listOf(sundayWorkout, mondayWorkout),
            personalRecords = listOf(olderPr, newerPr),
            programs = listOf(TrainingProgram.DEFAULT_HYPERTROPHY),
            routines = listOf(pushRoutine),
            scheduledEvents = emptyList(),
            settings = sundaySettings,
            strings = EnStrings,
            nowEpochMs = nowMs,
            timeZone = TimeZone.UTC
        )
        val sundayIdle = assertIs<WorkoutWidgetSnapshot.Idle>(sundaySnap)
        assertEquals(2, sundayIdle.weeklyCompletedWorkouts)
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), sundayIdle.weeklyDays.map { it.dayLetter })
        assertTrue(sundayIdle.weeklyDays[0].isCompleted) // Sunday workout done
        assertTrue(sundayIdle.weeklyDays[1].isCompleted) // Monday workout done
        assertTrue(sundayIdle.weeklyDays[3].isToday) // Wednesday today
        assertEquals("82.5 kg × 6", sundayIdle.latestPrDetailText)
    }

    @Test
    fun idleStateHandlesRestDayExplicitScheduleEventAndNoPrs() {
        // Thursday 2026-12-10 (dayOfWeek = 4)
        val nowMs = epochMs("2026-12-10T10:00:00")
        val routine = RoutineBlueprint(
            id = "r_pull",
            title = "Pull Day",
            splitCategory = "PPL Split",
            muscleFocus = "Back",
            scheduledDays = listOf(1, 3, 5)
        )

        val restSnap = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = null,
            completedWorkouts = emptyList(),
            personalRecords = emptyList(),
            programs = listOf(TrainingProgram.DEFAULT_HYPERTROPHY),
            routines = listOf(routine),
            scheduledEvents = emptyList(),
            settings = UserSettings(),
            strings = EnStrings,
            nowEpochMs = nowMs,
            timeZone = TimeZone.UTC
        )
        val restIdle = assertIs<WorkoutWidgetSnapshot.Idle>(restSnap)
        assertTrue(restIdle.isRestDay)
        assertNull(restIdle.todayPlanTitle)
        assertNull(restIdle.latestPrExerciseName)
        assertNull(restIdle.latestPrDetailText)

        val plannedEvent = WorkoutScheduleEvent(
            id = "ev1",
            routineId = routine.id,
            scheduledDate = "2026-12-10",
            status = ScheduleStatus.PLANNED,
            routineTitleSnapshot = routine.title,
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs
        )
        val eventSnap = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = null,
            completedWorkouts = emptyList(),
            personalRecords = emptyList(),
            programs = listOf(TrainingProgram.DEFAULT_HYPERTROPHY),
            routines = listOf(routine),
            scheduledEvents = listOf(plannedEvent),
            settings = UserSettings(),
            strings = EnStrings,
            nowEpochMs = nowMs,
            timeZone = TimeZone.UTC
        )
        val eventIdle = assertIs<WorkoutWidgetSnapshot.Idle>(eventSnap)
        assertFalse(eventIdle.isRestDay)
        assertEquals("Pull Day", eventIdle.todayPlanTitle)
        assertEquals("ev1", eventIdle.todayScheduledEventId)
    }

    @Test
    fun activeStatePicksIncompleteExerciseComputesElapsedAndPauseDuration() {
        val startMs = epochMs("2026-12-10T08:00:00")
        val nowMs = epochMs("2026-12-10T08:30:00") // 30m wall elapsed
        val pausedDurationMs = 5 * 60_000L // 5m previous pause -> 25m active

        val workout = Workout(
            id = "active_1",
            title = "Upper Strength",
            startTimeEpochMs = startMs,
            totalPausedDurationMs = pausedDurationMs,
            exercises = listOf(
                WorkoutExercise(
                    id = "we1",
                    exercise = bench,
                    sets = listOf(
                        SetLog("s1", 1, weightKg = 80.0, reps = 5, isCompleted = true),
                        SetLog("s2", 2, weightKg = 80.0, reps = 5, isCompleted = true)
                    )
                ),
                WorkoutExercise(
                    id = "we2",
                    exercise = squat,
                    sets = listOf(
                        SetLog("s3", 1, weightKg = 100.0, reps = 5, isCompleted = true),
                        SetLog("s4", 2, weightKg = 100.0, reps = 5, isCompleted = false)
                    )
                )
            )
        )

        val snap = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = workout,
            completedWorkouts = emptyList(),
            personalRecords = emptyList(),
            programs = emptyList(),
            routines = emptyList(),
            scheduledEvents = emptyList(),
            settings = UserSettings(),
            strings = EnStrings,
            nowEpochMs = nowMs,
            timeZone = TimeZone.UTC,
            isRestTimerActive = true,
            restRemainingSeconds = 75
        )

        val active = assertIs<WorkoutWidgetSnapshot.Active>(snap)
        assertEquals("Upper Strength", active.workoutTitle)
        assertEquals("Back Squat", active.currentExerciseName)
        assertEquals(3, active.completedSets)
        assertEquals(4, active.totalSets)
        assertEquals(0.75f, active.setProgressFraction)
        assertEquals(25 * 60_000L, active.elapsedMs)
        assertFalse(active.isPaused)
        assertTrue(active.isRestTimerActive)
        assertEquals(75, active.restRemainingSeconds)

        // When currently paused at 08:20, elapsed freezes at 08:20 - 08:00 - 5m = 15m
        val pausedWorkout = workout.copy(
            isPaused = true,
            pausedAtEpochMs = epochMs("2026-12-10T08:20:00")
        )
        val pausedSnap = assertIs<WorkoutWidgetSnapshot.Active>(
            WorkoutWidgetSnapshotCalculator.calculate(
                activeWorkout = pausedWorkout,
                completedWorkouts = emptyList(),
                personalRecords = emptyList(),
                programs = emptyList(),
                routines = emptyList(),
                scheduledEvents = emptyList(),
                settings = UserSettings(),
                strings = EnStrings,
                nowEpochMs = nowMs,
                timeZone = TimeZone.UTC
            )
        )
        assertTrue(pausedSnap.isPaused)
        assertEquals(15 * 60_000L, pausedSnap.elapsedMs)
    }

    @Test
    fun activeStateHandlesAllSetsCompletedAndEmptyExerciseList() {
        val startMs = epochMs("2026-12-10T09:00:00")
        val nowMs = epochMs("2026-12-10T09:10:00")

        val allDoneWorkout = Workout(
            id = "a_done",
            title = "Quick Bench",
            startTimeEpochMs = startMs,
            exercises = listOf(
                WorkoutExercise(
                    id = "we1",
                    exercise = bench,
                    sets = listOf(SetLog("s1", 1, weightKg = 60.0, reps = 8, isCompleted = true))
                ),
                WorkoutExercise(
                    id = "we2",
                    exercise = squat,
                    sets = listOf(SetLog("s2", 1, weightKg = 90.0, reps = 8, isCompleted = true))
                )
            )
        )
        val allDone = assertIs<WorkoutWidgetSnapshot.Active>(
            WorkoutWidgetSnapshotCalculator.calculate(
                activeWorkout = allDoneWorkout,
                completedWorkouts = emptyList(),
                personalRecords = emptyList(),
                programs = emptyList(),
                routines = emptyList(),
                scheduledEvents = emptyList(),
                settings = UserSettings(),
                strings = EnStrings,
                nowEpochMs = nowMs,
                timeZone = TimeZone.UTC
            )
        )
        assertEquals("Back Squat", allDone.currentExerciseName)

        val emptyWorkout = Workout(
            id = "a_empty",
            title = "",
            startTimeEpochMs = startMs,
            exercises = emptyList()
        )
        val emptyActive = assertIs<WorkoutWidgetSnapshot.Active>(
            WorkoutWidgetSnapshotCalculator.calculate(
                activeWorkout = emptyWorkout,
                completedWorkouts = emptyList(),
                personalRecords = emptyList(),
                programs = emptyList(),
                routines = emptyList(),
                scheduledEvents = emptyList(),
                settings = UserSettings(),
                strings = EnStrings,
                nowEpochMs = nowMs,
                timeZone = TimeZone.UTC
            )
        )
        assertEquals(EnStrings.freestyleWorkoutName, emptyActive.workoutTitle)
        assertNull(emptyActive.currentExerciseName)
        assertEquals(0, emptyActive.completedSets)
        assertEquals(0, emptyActive.totalSets)
    }

    @Test
    fun appearanceSettingsDefaultsToFrostedAndDeserializesClear() {
        val defaultSettings = UserSettings()
        assertEquals(WidgetGlassStyle.FROSTED, defaultSettings.appearance.widgetGlassStyle)

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val custom = defaultSettings.copy(
            appearance = defaultSettings.appearance.copy(
                widgetGlassStyle = WidgetGlassStyle.CLEAR,
                dynamicColor = true
            )
        )
        val encoded = json.encodeToString(custom)
        val decoded = json.decodeFromString<UserSettings>(encoded)
        assertEquals(WidgetGlassStyle.CLEAR, decoded.appearance.widgetGlassStyle)
        assertTrue(decoded.appearance.dynamicColor)
    }
}
