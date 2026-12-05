package com.bearbones.kumalift.core.notification

import androidx.compose.runtime.Composable
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.NotificationSettings

expect class WorkoutReminderManager {
    fun syncSettings(settings: NotificationSettings, language: AppLanguage = AppLanguage.SYSTEM)
    fun hasNotificationPermission(): Boolean
    fun openNotificationSettings()
    fun hasFullScreenIntentPermission(): Boolean
    fun openFullScreenIntentSettings()
    fun hasExactAlarmPermission(): Boolean
    fun openExactAlarmSettings()
}

@Composable
expect fun rememberWorkoutReminderManager(): WorkoutReminderManager

@Composable
expect fun rememberNotificationPermissionLauncher(onResult: (Boolean) -> Unit): () -> Unit
