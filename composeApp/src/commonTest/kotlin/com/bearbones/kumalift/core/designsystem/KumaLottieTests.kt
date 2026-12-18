package com.bearbones.kumalift.core.designsystem

import com.bearbones.kumalift.core.localization.EnStrings
import com.bearbones.kumalift.core.localization.IdStrings
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExerciseLoggingType
import com.bearbones.kumalift.domain.model.KumaStreakMilestones
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.Workout
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KumaLottieTests {

    @Test
    fun assetCatalogPathsAreDistinctAndFollowConvention() {
        val entries = KumaLottieAsset.entries
        assertEquals(15, entries.size)
        assertEquals(entries.size, entries.map { it.assetPath }.toSet().size)
        entries.forEach { asset ->
            assertTrue(asset.assetPath.startsWith("lottie/kuma_"), "Unexpected prefix for ${asset.assetPath}")
            assertTrue(asset.assetPath.endsWith(".json"), "Expected .json extension for ${asset.assetPath}")
        }
    }

    @Test
    fun loopingAndRestProgressSemanticsMatchSpec() {
        val looping = setOf(
            KumaLottieAsset.LOADING,
            KumaLottieAsset.REST_BREATH,
            KumaLottieAsset.AI_THINKING
        )
        KumaLottieAsset.entries.forEach { asset ->
            if (asset in looping) {
                assertTrue(asset.defaultLoop, "${asset.name} must loop by default")
                assertEquals(0f, asset.restProgress)
            } else {
                assertFalse(asset.defaultLoop, "${asset.name} must not loop by default")
            }
        }
        assertEquals(1f, KumaLottieAsset.CHECKMARK.restProgress)
        assertEquals(1f, KumaLottieAsset.ONBOARDING_LANGUAGE.restProgress)
        assertEquals(1f, KumaLottieAsset.ONBOARDING_GOAL.restProgress)
        assertEquals(1f, KumaLottieAsset.ONBOARDING_DAYS.restProgress)
        assertEquals(1f, KumaLottieAsset.ONBOARDING_LEVEL.restProgress)
        assertEquals(1f, KumaLottieAsset.WORKOUT_COMPLETE.restProgress)
        assertEquals(1f, KumaLottieAsset.AI_HERO.restProgress)
        assertEquals(1f, KumaLottieAsset.PHOTOS_EMPTY.restProgress)
        assertEquals(1f, KumaLottieAsset.SYNC_DONE.restProgress)
    }

    @Test
    fun completionTriggerOnlyPlaysOnUncheckedToCheckedTransitions() {
        val preCompleted = KumaCompletionTriggerState(initial = true)
        assertEquals(0, preCompleted.sync(true), "Initial pre-completed bind must settle without replaying")
        assertEquals(0, preCompleted.sync(false), "Unchecking must not trigger completion play")
        assertEquals(1, preCompleted.sync(true), "Checking after unchecking must trigger completion play")
        assertEquals(1, preCompleted.sync(true), "Repeated checked recomposition must not increment playCount")
        assertEquals(1, preCompleted.sync(false))
        assertEquals(2, preCompleted.sync(true))

        val fresh = KumaCompletionTriggerState(initial = false)
        assertEquals(0, fresh.sync(false))
        assertEquals(1, fresh.sync(true))
    }

    @Test
    fun celebrationControllerQueuesPrAndStreakEventsWithoutDuplicates() {
        val controller = KumaCelebrationController()
        assertNull(controller.currentEvent)

        controller.showPersonalRecord("Bench Press", "80.0 kg × 8 reps")
        // Duplicate exact PR while queued should not double-enqueue.
        controller.showPersonalRecord("Bench Press", "80.0 kg × 8 reps")
        controller.showStreakMilestone(7)
        // Duplicate streak threshold already in queue should not double-enqueue.
        controller.showStreakMilestone(7)

        val first = assertIs<KumaCelebrationEvent.PersonalRecord>(controller.currentEvent)
        assertEquals("Bench Press", first.exerciseName)
        assertEquals(KumaLottieAsset.PR_BURST, first.asset)

        controller.dismissCurrent()
        val second = assertIs<KumaCelebrationEvent.StreakMilestone>(controller.currentEvent)
        assertEquals(7, second.days)
        assertEquals(KumaLottieAsset.STREAK_PAWS, second.asset)

        controller.dismissCurrent()
        assertNull(controller.currentEvent)
    }

    @Test
    fun streakMilestonesFireExactlyAtThresholdCrossings() {
        val tz = TimeZone.UTC
        val dayEnd = LocalDate(2026, 12, 16)
        fun workoutOn(date: LocalDate, idx: Int): Workout {
            val epochMs = date.atTime(LocalTime(18, 0)).toInstant(tz).toEpochMilliseconds()
            return Workout(
                id = "w-$date-$idx",
                title = "Session $idx",
                startTimeEpochMs = epochMs,
                endTimeEpochMs = epochMs + 1800_000L,
                isFinished = true
            )
        }

        val thresholds = listOf(7, 30, 60, 100)
        for (target in thresholds) {
            val history = (1 until target).map { offset ->
                workoutOn(dayEnd.minus(DatePeriod(days = offset)), offset)
            }
            val todayWorkout = workoutOn(dayEnd, target)
            assertEquals(
                target,
                KumaStreakMilestones.detectNewStreakMilestone(history, todayWorkout, tz),
                "Expected milestone trigger on day $target"
            )

            // Same-day extra workout after crossing must not re-fire the same milestone.
            val sameDaySecond = workoutOn(dayEnd, target + 1)
            assertNull(
                KumaStreakMilestones.detectNewStreakMilestone(history + todayWorkout, sameDaySecond, tz),
                "Same-day second workout must not re-fire milestone $target"
            )
        }

        // Gap day breaks streak cleanly.
        val brokenHistory = listOf(2, 3, 4, 5, 6, 7).map { offset ->
            workoutOn(dayEnd.minus(DatePeriod(days = offset)), offset)
        }
        assertNull(KumaStreakMilestones.detectNewStreakMilestone(brokenHistory, workoutOn(dayEnd, 99), tz))
    }

    @Test
    fun formatPrCelebrationDetailCoversWeightedBodyweightDumbbellAndTimedSets() {
        val bench = Exercise(id = "bb", name = "Bench Press", primaryMuscle = MuscleGroup.CHEST, equipment = Equipment.BARBELL)
        val benchSet = SetLog(id = "s1", setNumber = 1, weightKg = 80.0, reps = 8, isCompleted = true, isPr = true)
        assertEquals(
            "80.0 kg × 8 reps",
            KumaStreakMilestones.formatPrCelebrationDetail(benchSet, bench, EnStrings, WeightUnit.KG, AppLanguage.EN)
        )

        val crunch = Exercise(id = "bw", name = "Crunch", primaryMuscle = MuscleGroup.CORE, equipment = Equipment.BODYWEIGHT)
        val bwSet = SetLog(id = "s2", setNumber = 1, weightKg = 0.0, reps = 20, isCompleted = true, isPr = true)
        assertEquals(
            "20 rep",
            KumaStreakMilestones.formatPrCelebrationDetail(bwSet, crunch, IdStrings, WeightUnit.KG, AppLanguage.ID)
        )

        val plank = Exercise(
            id = "pl",
            name = "Plank",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            loggingType = ExerciseLoggingType.TIME,
            isIsometric = true
        )
        val plankSet = SetLog(id = "s3", setNumber = 1, weightKg = 0.0, reps = null, durationSeconds = 65, isCompleted = true, isPr = true)
        assertEquals(
            "Max Hold · 65s",
            KumaStreakMilestones.formatPrCelebrationDetail(plankSet, plank, EnStrings, WeightUnit.KG, AppLanguage.EN)
        )
    }

    @Test
    fun restTimerBreathingGlowOnlyRunsWhileVisibleActiveAndIncomplete() {
        assertTrue(shouldPlayRestTimerBreathingGlow(isVisible = true, isRunning = true, isCompleted = false))
        assertFalse(shouldPlayRestTimerBreathingGlow(isVisible = false, isRunning = true, isCompleted = false))
        assertFalse(shouldPlayRestTimerBreathingGlow(isVisible = true, isRunning = false, isCompleted = false))
        assertFalse(shouldPlayRestTimerBreathingGlow(isVisible = true, isRunning = true, isCompleted = true))
        assertFalse(shouldPlayRestTimerBreathingGlow(isVisible = false, isRunning = false, isCompleted = true))
    }
}
