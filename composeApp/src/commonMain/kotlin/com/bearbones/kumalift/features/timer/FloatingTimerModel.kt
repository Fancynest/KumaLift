package com.bearbones.kumalift.features.timer

import com.bearbones.kumalift.app.Overlay
import com.bearbones.kumalift.app.Tab

enum class FloatingTimerActivity(val defaultSeconds: Int) {
    REST(90),
    PLANK(60),
    STRETCHING(120),
    HIIT(45),
    CARDIO(180),
    CUSTOM(60)
}

enum class FloatingTimerVisualMode {
    COLLAPSED,
    SETUP,
    ACTIVE
}

/**
 * Floating Timer is shown strictly on root Beranda (`HOME`) and Latihan (`ROUTINES`) tabs.
 * Running timer state lives in [com.bearbones.kumalift.core.timer.RestTimerCoordinator] and is
 * unaffected when navigating away.
 */
fun isFloatingTimerAllowedLocation(
    selectedTab: Tab,
    currentOverlay: Overlay?,
    isRoutinesSubViewOpen: Boolean,
    isLibrarySubViewOpen: Boolean
): Boolean {
    return currentOverlay == null &&
        !isRoutinesSubViewOpen &&
        !isLibrarySubViewOpen &&
        (selectedTab == Tab.HOME || selectedTab == Tab.ROUTINES)
}

fun formatFloatingTimerClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    val mm = mins.toString().padStart(2, '0')
    val ss = secs.toString().padStart(2, '0')
    return if (hours > 0) "$hours:$mm:$ss" else "$mm:$ss"
}

/**
 * Builds a contextual name pairing selected activity and configured duration
 * (e.g. `"Plank · 01:00"` or `"Dead Hang · 00:45"`).
 */
fun buildContextualTimerName(
    activity: FloatingTimerActivity,
    activityLabel: String,
    customLabel: String,
    durationSeconds: Int,
    fallbackLabel: String
): String {
    val safeSeconds = durationSeconds.coerceAtLeast(1)
    val baseName = if (activity == FloatingTimerActivity.CUSTOM) {
        customLabel.trim().ifBlank { fallbackLabel.trim() }
    } else {
        activityLabel.trim().ifBlank { fallbackLabel.trim() }
    }
    return "$baseName · ${formatFloatingTimerClock(safeSeconds)}"
}

/**
 * Formats an already-running [com.bearbones.kumalift.core.timer.RestTimerState.exerciseName]
 * into a contextual display title (`"<Activity/Exercise> · MM:SS"`).
 */
fun resolveFloatingTimerContextTitle(
    rawExerciseName: String?,
    totalSeconds: Int,
    defaultActivityLabel: String
): String {
    val trimmed = rawExerciseName?.trim().orEmpty()
    val formattedTotal = formatFloatingTimerClock(totalSeconds.coerceAtLeast(1))
    return when {
        trimmed.isBlank() -> "$defaultActivityLabel · $formattedTotal"
        trimmed.contains(" · ") -> trimmed
        else -> "$trimmed · $formattedTotal"
    }
}
