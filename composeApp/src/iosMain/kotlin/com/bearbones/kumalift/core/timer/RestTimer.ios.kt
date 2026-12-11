package com.bearbones.kumalift.core.timer

import com.bearbones.kumalift.core.localization.resolveAppStrings
import com.bearbones.kumalift.core.sound.PlatformSoundPlayer
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.SoundProfile
import platform.Foundation.NSProcessInfo
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

private const val IOS_REST_TIMER_REQUEST_ID = "kumalift_rest_timer_done"
private var lastScheduledExerciseName: String? = null

private fun scheduleIosRestNotification(targetEndEpochMs: Long, exerciseName: String?) {
    val settings = RestTimerCoordinator.userSettingsProvider?.invoke()
    if (settings != null && (!settings.notifications.restTimerAlert || settings.notifications.soundProfile == SoundProfile.SILENT)) {
        cancelIosRestNotification()
        return
    }
    val delaySec = ((targetEndEpochMs - currentEpochMillis()) / 1000.0).coerceAtLeast(1.0)
    val center = UNUserNotificationCenter.currentNotificationCenter()
    center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { _, _ -> }
    center.removePendingNotificationRequestsWithIdentifiers(listOf(IOS_REST_TIMER_REQUEST_ID))

    val strings = resolveAppStrings(settings?.appearance?.language ?: AppLanguage.SYSTEM)
    val content = UNMutableNotificationContent().apply {
        setTitle(strings.restTimerNotificationTitle)
        setBody(
            if (!exerciseName.isNullOrBlank()) "$exerciseName · ${strings.restTimerNotificationText}"
            else strings.restTimerNotificationText
        )
        if (settings?.notifications?.soundProfile != SoundProfile.SILENT_VIBRATE) {
            setSound(UNNotificationSound.defaultSound())
        }
    }
    val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(delaySec, repeats = false)
    val request = UNNotificationRequest.requestWithIdentifier(IOS_REST_TIMER_REQUEST_ID, content, trigger)
    center.addNotificationRequest(request, withCompletionHandler = null)
}

private fun cancelIosRestNotification() {
    val center = UNUserNotificationCenter.currentNotificationCenter()
    center.removePendingNotificationRequestsWithIdentifiers(listOf(IOS_REST_TIMER_REQUEST_ID))
}

actual fun monotonicElapsedRealtimeMs(): Long =
    (NSProcessInfo.processInfo.systemUptime * 1000.0).toLong()

actual fun readPersistedRestTimer(): PersistedRestTimerSnapshot? = null

actual fun playTimerCompletionFeedback() {
    PlatformSoundPlayer.playSystemDefaultSound(100)
    PlatformSoundPlayer.playHaptic()
}

actual fun playTimerTickFeedback(secondsRemaining: Int) {
    if (secondsRemaining <= 3) {
        PlatformSoundPlayer.playHaptic()
    }
}

actual fun notifyRestTimerStarted(targetEndEpochMs: Long, totalSeconds: Int, exerciseName: String?) {
    lastScheduledExerciseName = exerciseName
    scheduleIosRestNotification(targetEndEpochMs, exerciseName)
}

actual fun notifyRestTimerPaused(remainingSeconds: Int, exerciseName: String?) {
    cancelIosRestNotification()
}

actual fun notifyRestTimerUpdated(targetEndEpochMs: Long, remainingSeconds: Int, exerciseName: String?) {
    if (exerciseName != null) {
        lastScheduledExerciseName = exerciseName
    }
    scheduleIosRestNotification(targetEndEpochMs, lastScheduledExerciseName)
}

actual fun notifyRestTimerCompleted(exerciseName: String?, targetEndEpochMs: Long) {
    cancelIosRestNotification()
}

actual fun notifyRestTimerStopped() {
    cancelIosRestNotification()
}
