package com.bearbones.kumalift.widget

import android.content.Context
import android.os.Build
import androidx.annotation.ColorInt
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.ui.graphics.toArgb
import com.bearbones.kumalift.core.designsystem.DarkColors
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.resolveAppStrings
import com.bearbones.kumalift.core.timer.RestTimerCoordinator
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.data.local.AndroidDatabaseProvider
import com.bearbones.kumalift.data.local.SeedData
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.WidgetGlassStyle
import com.bearbones.kumalift.domain.model.WorkoutWidgetSnapshot
import com.bearbones.kumalift.domain.model.WorkoutWidgetSnapshotCalculator

data class KumaWidgetPalette(
    @ColorInt val surfaceTintArgb: Int,
    @ColorInt val accentArgb: Int,
    @ColorInt val onAccentArgb: Int,
    @ColorInt val textPrimaryArgb: Int,
    @ColorInt val textSecondaryArgb: Int,
    @ColorInt val accentTextArgb: Int,
    @ColorInt val goldArgb: Int,
    val isDark: Boolean,
    val isHighContrast: Boolean,
    val glassStyle: WidgetGlassStyle,
    val backdrop: android.graphics.Bitmap? = null,
    val backdropKey: Int = 0
)

data class KumaWidgetUiState(
    val snapshot: WorkoutWidgetSnapshot,
    val strings: AppStrings,
    val palette: KumaWidgetPalette
)

object KumaWidgetDataLoader {

    fun load(context: Context): KumaWidgetUiState {
        val db = AndroidDatabaseProvider.getRepository(context)
        val settings = db.loadUserSettings() ?: UserSettings()
        val strings = resolveAppStrings(settings.appearance.language)

        val customExercises = db.getAllCustomExercises()
        val customIds = customExercises.map { it.id }.toSet()
        val allExercises = SeedData.defaultExercises.filterNot { customIds.contains(it.id) } + customExercises
        val exerciseById = allExercises.associateBy { it.id }

        val routines = db.getAllCustomRoutines { id -> exerciseById[id] }
        val programs = db.getAllTrainingPrograms().ifEmpty { listOf(TrainingProgram.DEFAULT_HYPERTROPHY) }
        val scheduledEvents = db.getAllScheduleEvents()
        val completedWorkouts = db.getCompletedWorkouts()
        val activeWorkout = db.loadActiveWorkout(settings.logging.staleWorkoutHours)
        val personalRecords = db.getAllPersonalRecords()

        val timerState = RestTimerCoordinator.rehydrateIfNeeded().state.value
        val isRestActive = timerState.isRunning
        val restRemaining = timerState.remainingSeconds

        val snapshot = WorkoutWidgetSnapshotCalculator.calculate(
            activeWorkout = activeWorkout,
            completedWorkouts = completedWorkouts,
            personalRecords = personalRecords,
            programs = programs,
            routines = routines,
            scheduledEvents = scheduledEvents,
            settings = settings,
            strings = strings,
            nowEpochMs = currentEpochMillis(),
            isRestTimerActive = isRestActive,
            restRemainingSeconds = restRemaining,
            exerciseEquipmentLookup = { id -> exerciseById[id]?.equipment }
        )

        val palette = resolvePalette(context, settings)
        return KumaWidgetUiState(
            snapshot = snapshot,
            strings = strings,
            palette = palette
        )
    }

    private fun resolvePalette(context: Context, settings: UserSettings): KumaWidgetPalette {
        var wallpaperKey = 0
        // Home Screen widget surfaces & text always remain Dark Glass regardless of app light/dark theme.
        // Action button & highlight accent follows the user's Dynamic Color toggle on Android 12+.
        var colors: KumaColors = DarkColors
        if (settings.appearance.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            colors = colors.withDynamicScheme(dynamicDarkColorScheme(context))
        }
        if (settings.appearance.highContrast) {
            colors = colors.toHighContrast()
        }
        return KumaWidgetPalette(
            surfaceTintArgb = colors.canvas.toArgb(),
            accentArgb = colors.accentFill.toArgb(),
            onAccentArgb = colors.onAccentFill.toArgb(),
            textPrimaryArgb = DarkColors.textPrimary.toArgb(),
            textSecondaryArgb = DarkColors.textPrimary.copy(alpha = 0.80f).toArgb(),
            accentTextArgb = colors.accentText.toArgb(),
            goldArgb = colors.gold.toArgb(),
            isDark = true,
            isHighContrast = settings.appearance.highContrast,
            glassStyle = settings.appearance.widgetGlassStyle,
            backdrop = KumaWidgetWallpaper.load(context)?.also { wallpaperKey = it.key }?.bitmap,
            backdropKey = wallpaperKey
        )
    }
}
