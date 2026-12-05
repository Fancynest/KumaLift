package com.bearbones.kumalift.core.notification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.NotificationSettings

actual class WorkoutReminderManager {
    actual fun syncSettings(settings: NotificationSettings, language: AppLanguage) {}
    actual fun hasNotificationPermission(): Boolean = true
    actual fun openNotificationSettings() {}
    actual fun hasFullScreenIntentPermission(): Boolean = true
    actual fun openFullScreenIntentSettings() {}
    actual fun hasExactAlarmPermission(): Boolean = true
    actual fun openExactAlarmSettings() {}
}

@Composable
actual fun rememberWorkoutReminderManager(): WorkoutReminderManager {
    return remember { WorkoutReminderManager() }
}

@Composable
actual fun rememberNotificationPermissionLauncher(onResult: (Boolean) -> Unit): () -> Unit {
    return { onResult(true) }
}
