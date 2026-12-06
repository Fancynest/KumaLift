package com.bearbones.kumalift.data

import com.bearbones.kumalift.core.localization.EnStrings
import com.bearbones.kumalift.core.localization.IdStrings
import com.bearbones.kumalift.data.repository.RoutineRepository
import com.bearbones.kumalift.data.repository.TrainingProgramRepository
import com.bearbones.kumalift.domain.model.DEFAULT_PROGRAM_ID
import com.bearbones.kumalift.domain.model.RpeTier
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.localizedDescription
import com.bearbones.kumalift.domain.model.localizedMuscleFocus
import com.bearbones.kumalift.domain.model.localizedRpeTier
import com.bearbones.kumalift.domain.model.localizedSplitCategory
import com.bearbones.kumalift.domain.model.localizedTitle
import com.bearbones.kumalift.domain.model.resolveWeeklyTargetDays
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrainingProgramTests {

    @Test
    fun defaultTrainingProgramIsHypertrophy() {
        val repo = TrainingProgramRepository()
        assertEquals(1, repo.programs.value.size)
        val defaultProg = repo.programs.value.first()
        assertEquals(DEFAULT_PROGRAM_ID, defaultProg.id)
        assertEquals("Hypertrophy Program", defaultProg.name)
        assertEquals(TrainingGoal.HYPERTROPHY, defaultProg.category)
        assertEquals(3, defaultProg.targetDaysPerWeek)
        assertEquals(listOf(1, 3, 5), defaultProg.activeDays)
        assertTrue(defaultProg.isDefault)
        assertEquals(DEFAULT_PROGRAM_ID, repo.activeProgramId.value)
    }

    @Test
    fun createMultipleProgramsMaintainsDistinctEntities() {
        val repo = TrainingProgramRepository()

        val fatLoss = repo.createProgram(
            name = "Fat Loss Program",
            description = "High intensity and caloric burn",
            category = TrainingGoal.FAT_LOSS,
            activeDays = listOf(2, 4)
        )

        val strength = repo.createProgram(
            name = "Strength Program",
            description = "Focus on 1RM and compound lifts",
            category = TrainingGoal.STRENGTH,
            activeDays = listOf(1, 3, 5)
        )

        assertEquals(3, repo.programs.value.size)
        assertTrue(repo.programs.value.any { it.name == "Hypertrophy Program" })
        assertTrue(repo.programs.value.any { it.name == "Fat Loss Program" })
        assertTrue(repo.programs.value.any { it.name == "Strength Program" })

        assertEquals(2, fatLoss.targetDaysPerWeek)
        assertEquals(listOf(2, 4), fatLoss.activeDays)
        assertEquals(3, strength.targetDaysPerWeek)
        assertEquals(listOf(1, 3, 5), strength.activeDays)
    }

    @Test
    fun programActiveDaysClampedToMaximumThreeDays() {
        val repo = TrainingProgramRepository()

        // Attempt to pass 5 active days
        val programWithExcessDays = repo.createProgram(
            name = "Overloaded Program",
            category = TrainingGoal.GENERAL,
            activeDays = listOf(1, 2, 3, 4, 5)
        )

        // Must strictly clamp to max 3 days
        assertEquals(3, programWithExcessDays.activeDays.size)
        assertEquals(3, programWithExcessDays.targetDaysPerWeek)
        assertEquals(listOf(1, 2, 3), programWithExcessDays.activeDays)

        // Update program with 4 days
        repo.updateProgram(programWithExcessDays.copy(activeDays = listOf(2, 4, 6, 7)))
        val updated = repo.programs.value.find { it.id == programWithExcessDays.id }!!
        assertEquals(3, updated.activeDays.size)
        assertEquals(3, updated.targetDaysPerWeek)
        assertEquals(listOf(2, 4, 6), updated.activeDays)
    }

    @Test
    fun independentWorkoutRoutinesAreIsolatedPerProgram() {
        val programRepo = TrainingProgramRepository()
        val routineRepo = RoutineRepository()

        val hypertrophy = programRepo.activeProgram
        val strength = programRepo.createProgram(
            name = "Strength Program",
            category = TrainingGoal.STRENGTH,
            targetDaysPerWeek = 3
        )

        // Add 2 routines to Hypertrophy
        val pushDay = RoutineBlueprint(
            id = "r_push",
            programId = hypertrophy.id,
            title = "Push Day",
            splitCategory = "PPL Split",
            muscleFocus = "Chest, Shoulders, Triceps"
        )
        val pullDay = RoutineBlueprint(
            id = "r_pull",
            programId = hypertrophy.id,
            title = "Pull Day",
            splitCategory = "PPL Split",
            muscleFocus = "Back, Biceps"
        )
        routineRepo.addRoutine(pushDay)
        routineRepo.addRoutine(pullDay)

        // Add 1 routine to Strength
        val benchDay = RoutineBlueprint(
            id = "r_bench",
            programId = strength.id,
            title = "Heavy Bench Day",
            splitCategory = "Strength Split",
            muscleFocus = "Chest"
        )
        routineRepo.addRoutine(benchDay)

        // Verify Hypertrophy routines
        val hypRoutines = routineRepo.getRoutinesForProgram(hypertrophy.id)
        assertEquals(2, hypRoutines.size)
        assertTrue(hypRoutines.any { it.title == "Push Day" })
        assertTrue(hypRoutines.any { it.title == "Pull Day" })
        assertFalse(hypRoutines.any { it.title == "Heavy Bench Day" })

        // Verify Strength routines
        val strRoutines = routineRepo.getRoutinesForProgram(strength.id)
        assertEquals(1, strRoutines.size)
        assertEquals("Heavy Bench Day", strRoutines.first().title)
    }

    @Test
    fun switchingActiveProgramUpdatesActiveState() {
        val repo = TrainingProgramRepository()
        var updatedId: String? = null
        val repoWithListener = TrainingProgramRepository(
            onActiveProgramChanged = { updatedId = it }
        )

        val newProg = repoWithListener.createProgram(
            name = "Endurance Program",
            category = TrainingGoal.ENDURANCE,
            targetDaysPerWeek = 4
        )

        repoWithListener.setActiveProgramId(newProg.id)
        assertEquals(newProg.id, repoWithListener.activeProgramId.value)
        assertEquals(newProg.id, repoWithListener.activeProgram.id)
        assertEquals(newProg.id, updatedId)
    }

    @Test
    fun deletingProgramDeletesAssociatedRoutines() {
        val programRepo = TrainingProgramRepository()
        val routineRepo = RoutineRepository()

        val fatLoss = programRepo.createProgram(
            name = "Fat Loss Program",
            category = TrainingGoal.FAT_LOSS,
            targetDaysPerWeek = 5
        )

        routineRepo.addRoutine(
            RoutineBlueprint(
                id = "r_fl1",
                programId = fatLoss.id,
                title = "Cardio Circuit",
                splitCategory = "Full Body",
                muscleFocus = "Full Body"
            )
        )

        assertEquals(1, routineRepo.getRoutinesForProgram(fatLoss.id).size)

        // Delete program
        val success = programRepo.deleteProgram(fatLoss.id, routineRepo)
        assertTrue(success)

        // Program removed
        assertEquals(1, programRepo.programs.value.size)
        assertFalse(programRepo.programs.value.any { it.id == fatLoss.id })

        // Associated routines deleted
        assertEquals(0, routineRepo.getRoutinesForProgram(fatLoss.id).size)
    }

    @Test
    fun cannotDeleteOnlyRemainingProgram() {
        val repo = TrainingProgramRepository()
        assertEquals(1, repo.programs.value.size)

        val success = repo.deleteProgram(repo.programs.value.first().id)
        assertFalse(success)
        assertEquals(1, repo.programs.value.size)
    }

    @Test
    fun deletingActiveProgramSwitchesToRemainingProgram() {
        val repo = TrainingProgramRepository()
        val p2 = repo.createProgram(name = "Program 2")
        repo.setActiveProgramId(p2.id)
        assertEquals(p2.id, repo.activeProgramId.value)

        val success = repo.deleteProgram(p2.id)
        assertTrue(success)
        assertEquals(DEFAULT_PROGRAM_ID, repo.activeProgramId.value)
    }

    @Test
    fun routineBlueprintDefaultProgramIdIsHypertrophyDefault() {
        val legacyRoutine = RoutineBlueprint(
            id = "r_legacy",
            title = "Legacy Push",
            splitCategory = "PPL",
            muscleFocus = "Chest"
        )
        assertEquals(DEFAULT_PROGRAM_ID, legacyRoutine.programId)
    }

    @Test
    fun programsCanShareSameActiveDaySchedule() {
        val repo = TrainingProgramRepository()
        // Default Hypertrophy is Mon (1), Wed (3), Fri (5)

        val fatLoss = repo.createProgram(
            name = "Fat Loss Program",
            category = TrainingGoal.FAT_LOSS,
            activeDays = listOf(1, 2, 4) // Mon, Tue, Thu
        )

        val strength = repo.createProgram(
            name = "Strength Program",
            category = TrainingGoal.STRENGTH,
            activeDays = listOf(1, 3, 6) // Mon, Wed, Sat
        )

        val allPrograms = repo.programs.value

        // Monday (1) should match Hypertrophy, Fat Loss, and Strength (3 programs)
        val mondayPrograms = allPrograms.filter { it.activeDays.contains(1) }
        assertEquals(3, mondayPrograms.size)
        assertTrue(mondayPrograms.any { it.name == "Hypertrophy Program" })
        assertTrue(mondayPrograms.any { it.name == "Fat Loss Program" })
        assertTrue(mondayPrograms.any { it.name == "Strength Program" })

        // Tuesday (2) should only match Fat Loss (1 program)
        val tuesdayPrograms = allPrograms.filter { it.activeDays.contains(2) }
        assertEquals(1, tuesdayPrograms.size)
        assertEquals("Fat Loss Program", tuesdayPrograms.first().name)

        // Wednesday (3) should match Hypertrophy and Strength (2 programs)
        val wednesdayPrograms = allPrograms.filter { it.activeDays.contains(3) }
        assertEquals(2, wednesdayPrograms.size)
        assertTrue(wednesdayPrograms.any { it.name == "Hypertrophy Program" })
        assertTrue(wednesdayPrograms.any { it.name == "Strength Program" })

        // Sunday (7) has no programs scheduled (Rest Day / Empty State)
        val sundayPrograms = allPrograms.filter { it.activeDays.contains(7) }
        assertTrue(sundayPrograms.isEmpty())
    }

    @Test
    fun routinesWithScheduledDaysAreMatchedForHomeSchedule() {
        val programRepo = TrainingProgramRepository()
        val routineRepo = RoutineRepository()

        val hypertrophy = programRepo.activeProgram
        val pushDay = RoutineBlueprint(
            id = "r_push",
            programId = hypertrophy.id,
            title = "Push Day",
            splitCategory = "PPL Split",
            muscleFocus = "Chest",
            scheduledDays = listOf(1, 4) // Monday and Thursday
        )
        val pullDay = RoutineBlueprint(
            id = "r_pull",
            programId = hypertrophy.id,
            title = "Pull Day",
            splitCategory = "PPL Split",
            muscleFocus = "Back",
            scheduledDays = listOf(3) // Wednesday
        )
        routineRepo.addRoutine(pushDay)
        routineRepo.addRoutine(pullDay)

        val fatLoss = programRepo.createProgram(name = "Fat Loss Program")
        val fullBody = RoutineBlueprint(
            id = "r_full",
            programId = fatLoss.id,
            title = "Full Body Circuit",
            splitCategory = "Full Body",
            muscleFocus = "Full Body",
            scheduledDays = listOf(1) // Monday
        )
        routineRepo.addRoutine(fullBody)

        val allRoutines = routineRepo.routines.value

        // Monday (1): pushDay and fullBody match (2 routines across 2 programs)
        val mondayRoutines = allRoutines.filter { it.scheduledDays.contains(1) }
        assertEquals(2, mondayRoutines.size)
        assertTrue(mondayRoutines.any { it.title == "Push Day" })
        assertTrue(mondayRoutines.any { it.title == "Full Body Circuit" })

        // Wednesday (3): only pullDay matches
        val wednesdayRoutines = allRoutines.filter { it.scheduledDays.contains(3) }
        assertEquals(1, wednesdayRoutines.size)
        assertEquals("Pull Day", wednesdayRoutines.first().title)

        // Sunday (7): no routines scheduled (Rest Day)
        val sundayRoutines = allRoutines.filter { it.scheduledDays.contains(7) }
        assertTrue(sundayRoutines.isEmpty())
    }

    @Test
    fun testPresetProgramLocalizationDynamic() {
        val program = TrainingProgram.DEFAULT_HYPERTROPHY
        assertEquals("Hypertrophy Program", program.localizedTitle(EnStrings))
        assertEquals("Program Hipertrofi", program.localizedTitle(IdStrings))
        assertEquals("Focused on muscle hypertrophy and progressive overload.", program.localizedDescription(EnStrings))
        assertEquals("Fokus pada hipertrofi otot dan beban bertahap (progressive overload).", program.localizedDescription(IdStrings))

        // When user renames it, custom name should be respected
        val renamed = program.copy(name = "My Custom Mass", isUserRenamed = true)
        assertEquals("My Custom Mass", renamed.localizedTitle(EnStrings))
        assertEquals("My Custom Mass", renamed.localizedTitle(IdStrings))
    }

    @Test
    fun testPresetRoutineLocalizationDynamic() {
        val pushRoutine = RoutineBlueprint(
            id = "starter_push",
            title = "Push Day",
            splitCategory = "PPL Split",
            muscleFocus = "focus_push",
            targetRpeTier = "heavy",
            presetKey = "starter_push",
            isUserRenamed = false
        )

        assertEquals(EnStrings.routinePushDayTitle, pushRoutine.localizedTitle(EnStrings))
        assertEquals(IdStrings.routinePushDayTitle, pushRoutine.localizedTitle(IdStrings))

        assertEquals(EnStrings.muscleFocusPush, pushRoutine.localizedMuscleFocus(EnStrings))
        assertEquals(IdStrings.muscleFocusPush, pushRoutine.localizedMuscleFocus(IdStrings))

        assertEquals("Heavy, RPE 8–9", pushRoutine.localizedRpeTier(EnStrings))
        assertEquals("Berat, RPE 8–9", pushRoutine.localizedRpeTier(IdStrings))

        // User custom renamed routine
        val userCustom = pushRoutine.copy(title = "Heavy Push Monday", isUserRenamed = true)
        assertEquals("Heavy Push Monday", userCustom.localizedTitle(EnStrings))
        assertEquals("Heavy Push Monday", userCustom.localizedTitle(IdStrings))
    }

    @Test
    fun testRpeTierEnumAndLabelParity() {
        assertEquals(RpeTier.LIGHT, RpeTier.fromValue("light"))
        assertEquals(RpeTier.LIGHT, RpeTier.fromValue("Light, RPE 6–7"))
        assertEquals(RpeTier.LIGHT, RpeTier.fromValue("Ringan, RPE 6–7"))

        assertEquals(RpeTier.MODERATE, RpeTier.fromValue("moderate"))
        assertEquals(RpeTier.MODERATE, RpeTier.fromValue("Moderate, RPE 7–8"))
        assertEquals(RpeTier.MODERATE, RpeTier.fromValue("Sedang, RPE 7–8"))

        assertEquals(RpeTier.HEAVY, RpeTier.fromValue("heavy"))
        assertEquals(RpeTier.HEAVY, RpeTier.fromValue("Heavy, RPE 8–9"))
        assertEquals(RpeTier.HEAVY, RpeTier.fromValue("Berat, RPE 8–9"))

        assertEquals(RpeTier.MAXIMAL, RpeTier.fromValue("maximal"))
        assertEquals(RpeTier.MAXIMAL, RpeTier.fromValue("Maximal, RPE 9–10"))
        assertEquals(RpeTier.MAXIMAL, RpeTier.fromValue("Maksimal, RPE 9–10"))
    }

    @Test
    fun testLocalizedMuscleFocusResolvesCodesAndLegacyStrings() {
        val legacyIndoRoutine = RoutineBlueprint(
            id = "test_legacy",
            title = "Test",
            splitCategory = "PPL Split",
            muscleFocus = "Dada · Bahu · Triceps"
        )
        // Should resolve cleanly to English when viewed in English!
        assertEquals(EnStrings.muscleFocusPush, legacyIndoRoutine.localizedMuscleFocus(EnStrings))
        // And Indonesian in Indonesian
        assertEquals(IdStrings.muscleFocusPush, legacyIndoRoutine.localizedMuscleFocus(IdStrings))
    }

    @Test
    fun testRoutineScheduledForSaturdayDoesNotMatchWednesday() {
        val saturdayRoutine = RoutineBlueprint(
            id = "legs_core",
            programId = TrainingProgram.DEFAULT_HYPERTROPHY.id,
            title = "Legs & Core",
            splitCategory = "Legs",
            muscleFocus = "Quads, Hamstrings",
            scheduledDays = listOf(6) // Saturday
        )
        val wednesdayDayOfWeek = 3 // Wednesday

        // Check explicit match
        val routinesScheduledWednesday = listOf(saturdayRoutine).filter { it.scheduledDays.contains(wednesdayDayOfWeek) }
        assertTrue(routinesScheduledWednesday.isEmpty())

        // Ensure unscheduled fallback does NOT pick saturdayRoutine on Wednesday
        val programRoutines = listOf(saturdayRoutine).filter { it.programId == TrainingProgram.DEFAULT_HYPERTROPHY.id }
        val fallbackRoutine = programRoutines.firstOrNull { it.scheduledDays.isEmpty() }
        assertNull(fallbackRoutine)
    }

    @Test
    fun testWeeklyTargetDaysPreferRoutineScheduleOverProgramDefaultActiveDays() {
        val defaultProgram = TrainingProgram.DEFAULT_HYPERTROPHY // default activeDays = [1, 3, 5] (3 days)
        val fourDayRoutines = listOf(
            RoutineBlueprint(
                id = "r_mon",
                programId = defaultProgram.id,
                title = "Upper",
                splitCategory = "Split",
                muscleFocus = "Upper",
                scheduledDays = listOf(1)
            ),
            RoutineBlueprint(
                id = "r_thu",
                programId = defaultProgram.id,
                title = "Lower",
                splitCategory = "Split",
                muscleFocus = "Lower",
                scheduledDays = listOf(4)
            ),
            RoutineBlueprint(
                id = "r_fri_sat",
                programId = defaultProgram.id,
                title = "Push/Pull",
                splitCategory = "Split",
                muscleFocus = "Push",
                scheduledDays = listOf(5, 6)
            )
        )
        val target = resolveWeeklyTargetDays(
            programs = listOf(defaultProgram),
            routines = fourDayRoutines,
            fallbackDaysPerWeek = 3
        )
        assertEquals(4, target)
        assertEquals(75, (3 * 100) / target)
    }
}
