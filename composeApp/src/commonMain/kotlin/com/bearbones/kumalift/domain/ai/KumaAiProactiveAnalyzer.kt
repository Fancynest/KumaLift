package com.bearbones.kumalift.domain.ai

import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.domain.model.DailyReadinessCheckIn
import com.bearbones.kumalift.domain.model.MesocycleBlock
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.ScheduleStatus
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.WorkoutScheduleEvent
import com.bearbones.kumalift.domain.model.localizedTitle
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Computes concise, context-grounded proactive next-step recommendations
 * strictly from real app state and user preferences (without unsolicited background writes).
 */
object KumaAiProactiveAnalyzer {

    fun analyze(
        strings: AppStrings,
        settings: UserSettings,
        activeWorkout: Workout?,
        completedWorkouts: List<Workout>,
        routines: List<RoutineBlueprint>,
        programs: List<TrainingProgram>,
        scheduleEvents: List<WorkoutScheduleEvent>,
        activeMesocycle: MesocycleBlock?,
        todayReadiness: DailyReadinessCheckIn?,
        threads: List<AiChatThread>,
        nowDt: LocalDateTime
    ): List<AiProactiveSuggestion> {
        if (!settings.ai.proactiveSuggestionsEnabled) return emptyList()

        val suggestions = mutableListOf<AiProactiveSuggestion>()
        val todayIso = nowDt.date.toString()
        val isoDay = nowDt.dayOfWeek.ordinal + 1
        val tz = TimeZone.currentSystemDefault()

        val workedOutToday = completedWorkouts.any { w ->
            Instant.fromEpochMilliseconds(w.startTimeEpochMs).toLocalDateTime(tz).date.toString() == todayIso
        }

        if (activeMesocycle != null &&
            activeMesocycle.currentWeek >= activeMesocycle.deloadWeek &&
            !activeMesocycle.isDeloadActive
        ) {
            suggestions.add(
                AiProactiveSuggestion(
                    id = "proactive_deload",
                    title = strings.aiProactiveDeloadTitle(activeMesocycle.name, activeMesocycle.currentWeek),
                    subtitle = strings.aiProactiveDeloadSubtitle,
                    promptText = strings.aiProactiveDeloadPrompt,
                    priority = 100
                )
            )
        }

        if (activeWorkout == null && !workedOutToday) {
            val todayPlannedTitle = scheduleEvents
                .firstOrNull { it.scheduledDate == todayIso && it.status == ScheduleStatus.PLANNED }
                ?.routineTitleSnapshot
                ?: routines.firstOrNull { it.scheduledDays.contains(isoDay) }?.localizedTitle(strings)
                ?: programs.firstOrNull { it.id == settings.profile.activeProgramId && it.activeDays.contains(isoDay) }
                    ?.let { prog -> routines.firstOrNull { it.programId == prog.id }?.localizedTitle(strings) }

            if (!todayPlannedTitle.isNullOrBlank()) {
                suggestions.add(
                    AiProactiveSuggestion(
                        id = "proactive_today_workout",
                        title = strings.aiProactiveScheduledTodayTitle(todayPlannedTitle),
                        subtitle = strings.aiProactiveScheduledTodaySubtitle,
                        promptText = strings.aiProactiveScheduledTodayPrompt(todayPlannedTitle),
                        priority = 90
                    )
                )
            }
        }

        if (todayReadiness == null && !workedOutToday) {
            suggestions.add(
                AiProactiveSuggestion(
                    id = "proactive_readiness",
                    title = strings.aiProactiveReadinessTitle,
                    subtitle = strings.aiProactiveReadinessSubtitle,
                    promptText = strings.aiProactiveReadinessPrompt,
                    priority = 75
                )
            )
        }

        val recentThread = threads.firstOrNull { it.messageCount > 0 && it.title.isNotBlank() }
        if (recentThread != null) {
            suggestions.add(
                AiProactiveSuggestion(
                    id = "proactive_continue_thread",
                    title = strings.aiProactiveContinueThreadTitle(recentThread.title),
                    subtitle = strings.aiProactiveContinueThreadSubtitle,
                    promptText = strings.aiProactiveContinueThreadPrompt(recentThread.title),
                    priority = 60
                )
            )
        }

        return suggestions.sortedByDescending { it.priority }.take(3)
    }
}
