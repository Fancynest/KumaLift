package com.bearbones.kumalift.features.timer

import com.bearbones.kumalift.app.Overlay
import com.bearbones.kumalift.app.Tab
import com.bearbones.kumalift.core.localization.EnStrings
import com.bearbones.kumalift.core.localization.IdStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FloatingTimerModelTests {

    @Test
    fun floatingTimerOnlyAppearsOnHomeAndRoutinesRootTabs() {
        assertTrue(
            isFloatingTimerAllowedLocation(
                selectedTab = Tab.HOME,
                currentOverlay = null,
                isRoutinesSubViewOpen = false,
                isLibrarySubViewOpen = false
            )
        )
        assertTrue(
            isFloatingTimerAllowedLocation(
                selectedTab = Tab.ROUTINES,
                currentOverlay = null,
                isRoutinesSubViewOpen = false,
                isLibrarySubViewOpen = false
            )
        )

        // Hidden on Gerakan, Progres, Profil
        listOf(Tab.LIBRARY, Tab.PROGRESS, Tab.ME).forEach { forbiddenTab ->
            assertFalse(
                isFloatingTimerAllowedLocation(
                    selectedTab = forbiddenTab,
                    currentOverlay = null,
                    isRoutinesSubViewOpen = false,
                    isLibrarySubViewOpen = false
                )
            )
        }

        // Hidden when any fullscreen overlay or nested sub-view is active
        assertFalse(
            isFloatingTimerAllowedLocation(
                selectedTab = Tab.ROUTINES,
                currentOverlay = null,
                isRoutinesSubViewOpen = true,
                isLibrarySubViewOpen = false
            )
        )
        listOf(
            Overlay.ActiveLogger,
            Overlay.Summary,
            Overlay.Settings,
            Overlay.AiChat,
            Overlay.ProgressPhotos
        ).forEach { overlay ->
            assertFalse(
                isFloatingTimerAllowedLocation(
                    selectedTab = Tab.HOME,
                    currentOverlay = overlay,
                    isRoutinesSubViewOpen = false,
                    isLibrarySubViewOpen = false
                )
            )
        }
    }

    @Test
    fun contextualNameReflectsSelectedActivityAndConfiguredDuration() {
        val plankLabel = buildContextualTimerName(
            activity = FloatingTimerActivity.PLANK,
            activityLabel = IdStrings.floatingTimerActivityPlank,
            customLabel = "",
            durationSeconds = 60,
            fallbackLabel = IdStrings.floatingTimerActivityRest
        )
        assertEquals("Plank · 01:00", plankLabel)

        val customLabel = buildContextualTimerName(
            activity = FloatingTimerActivity.CUSTOM,
            activityLabel = IdStrings.floatingTimerActivityCustom,
            customLabel = "Dead Hang",
            durationSeconds = 45,
            fallbackLabel = IdStrings.floatingTimerActivityRest
        )
        assertEquals("Dead Hang · 00:45", customLabel)

        val blankCustomFallsBackToContext = buildContextualTimerName(
            activity = FloatingTimerActivity.CUSTOM,
            activityLabel = EnStrings.floatingTimerActivityCustom,
            customLabel = "   ",
            durationSeconds = 90,
            fallbackLabel = EnStrings.floatingTimerActivityRest
        )
        assertEquals("Rest · 01:30", blankCustomFallsBackToContext)
        assertFalse(blankCustomFallsBackToContext.contains("Timer Mandiri", ignoreCase = true))

        val idStretching = buildContextualTimerName(
            activity = FloatingTimerActivity.STRETCHING,
            activityLabel = IdStrings.floatingTimerActivityStretching,
            customLabel = "",
            durationSeconds = 120,
            fallbackLabel = IdStrings.floatingTimerActivityRest
        )
        assertEquals("Peregangan · 02:00", idStretching)

        val idCardio = buildContextualTimerName(
            activity = FloatingTimerActivity.CARDIO,
            activityLabel = IdStrings.floatingTimerActivityCardio,
            customLabel = "",
            durationSeconds = 180,
            fallbackLabel = IdStrings.floatingTimerActivityRest
        )
        assertEquals("Kardio · 03:00", idCardio)
    }

    @Test
    fun localizedStringsExcludeRemovedLegacyCopy() {
        listOf(EnStrings, IdStrings).forEach { strings ->
            val allFloatingLabels = listOf(
                strings.floatingTimerTriggerLabel,
                strings.floatingTimerStartAction,
                strings.floatingTimerActivityRest,
                strings.floatingTimerActivityPlank,
                strings.floatingTimerActivityStretching,
                strings.floatingTimerActivityHiit,
                strings.floatingTimerActivityCardio,
                strings.floatingTimerActivityCustom,
                strings.floatingTimerCustomPlaceholder
            )
            allFloatingLabels.forEach { text ->
                assertFalse(text.contains("Timer Mandiri", ignoreCase = true))
                assertFalse(text.contains("Suara Alarm", ignoreCase = true))
                assertFalse(text.contains("Loop Aktif", ignoreCase = true))
            }
        }
    }

    @Test
    fun activeDisplayContextPreservesActivityAndAddsDurationWhenMissing() {
        assertEquals(
            "Plank · 01:00",
            resolveFloatingTimerContextTitle("Plank · 01:00", 60, "Istirahat")
        )
        assertEquals(
            "Bench Press · 01:30",
            resolveFloatingTimerContextTitle("Bench Press", 90, "Rest")
        )
        assertEquals(
            "Istirahat · 00:02",
            resolveFloatingTimerContextTitle(null, 2, "Istirahat")
        )
    }
}
