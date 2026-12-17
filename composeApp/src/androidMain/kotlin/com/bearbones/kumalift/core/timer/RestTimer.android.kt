package com.bearbones.kumalift.core.timer

import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.bearbones.kumalift.MainActivity
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.resolveAppStrings
import com.bearbones.kumalift.core.notification.NotificationRequestCodes
import com.bearbones.kumalift.core.notification.PlatformNotificationChannels
import com.bearbones.kumalift.core.sound.AppForegroundTracker
import com.bearbones.kumalift.core.sound.PlatformSoundPlayer
import com.bearbones.kumalift.core.sound.SoundEvent
import com.bearbones.kumalift.core.sound.SoundManager
import com.bearbones.kumalift.core.timer.RestTimerNotificationReceiver.Companion.ACTION_REST_TIMER_ADD_15
import com.bearbones.kumalift.core.timer.RestTimerNotificationReceiver.Companion.ACTION_REST_TIMER_ADD_30
import com.bearbones.kumalift.core.timer.RestTimerNotificationReceiver.Companion.ACTION_REST_TIMER_ADD_60
import com.bearbones.kumalift.core.timer.RestTimerNotificationReceiver.Companion.ACTION_REST_TIMER_EXPIRED
import com.bearbones.kumalift.core.timer.RestTimerNotificationReceiver.Companion.ACTION_REST_TIMER_PAUSE
import com.bearbones.kumalift.core.timer.RestTimerNotificationReceiver.Companion.ACTION_REST_TIMER_RESUME
import com.bearbones.kumalift.core.timer.RestTimerNotificationReceiver.Companion.ACTION_REST_TIMER_SKIP
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.features.timer.RestTimerExpiredActivity

object AndroidAppProvider {
    @Volatile
    var appContext: Context? = null
}

internal const val NOTIF_ID_REST_TIMER_ONGOING = 2002
private const val NOTIF_ID_ALERT = 2003
private const val NOTIF_ID_SMARTBAND_MIRROR = 2004
private const val PREF_REST_TIMER_END_MS = "pending_rest_timer_end_ms"
private const val PREF_REST_TIMER_ELAPSED_MS = "pending_rest_timer_elapsed_ms"
private const val PREF_REST_TIMER_TOTAL_SEC = "pending_rest_timer_total_sec"
private const val PREF_REST_TIMER_PAUSED_SEC = "pending_rest_timer_paused_sec"
private const val PREF_REST_TIMER_BOOT_COUNT = "pending_rest_timer_boot_count"
private const val PREF_REST_TIMER_EXERCISE = "pending_rest_timer_exercise"

private val timerPrefsLock = Any()
private var lastOngoingExerciseName: String? = null
private var lastTotalSeconds: Int = 90
private var lastTargetElapsedMs: Long = 0L
private val alertDedupLock = Any()
private var lastAlertTargetEndMs: Long = -1L

actual fun monotonicElapsedRealtimeMs(): Long =
    if (AndroidAppProvider.appContext == null) {
        System.nanoTime() / 1_000_000L
    } else {
        try {
            SystemClock.elapsedRealtime()
        } catch (_: Throwable) {
            System.nanoTime() / 1_000_000L
        }
    }

private fun currentBootCount(context: Context): Int {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            android.provider.Settings.Global.getInt(
                context.contentResolver,
                android.provider.Settings.Global.BOOT_COUNT,
                -1
            )
        } else {
            -1
        }
    } catch (_: Throwable) {
        -1
    }
}

actual fun readPersistedRestTimer(): PersistedRestTimerSnapshot? {
    val context = AndroidAppProvider.appContext ?: return null
    return synchronized(timerPrefsLock) {
        try {
            val prefs = context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
            val totalSec = prefs.getInt(PREF_REST_TIMER_TOTAL_SEC, 90).coerceAtLeast(1)
            val exercise = prefs.getString(PREF_REST_TIMER_EXERCISE, null)
            val pausedSec = prefs.getInt(PREF_REST_TIMER_PAUSED_SEC, -1)
            if (pausedSec >= 0) {
                return@synchronized PersistedRestTimerSnapshot(
                    targetEndEpochMs = 0L,
                    targetEndElapsedMs = 0L,
                    totalSeconds = totalSec,
                    pausedRemainingSeconds = pausedSec,
                    exerciseName = exercise
                )
            }
            val endMs = prefs.getLong(PREF_REST_TIMER_END_MS, 0L)
            if (endMs <= 0L) return@synchronized null
            val savedBootCount = prefs.getInt(PREF_REST_TIMER_BOOT_COUNT, -1)
            val bootNow = currentBootCount(context)
            val sameBoot = savedBootCount >= 0 && bootNow >= 0 && savedBootCount == bootNow
            val elapsedMs = if (sameBoot) prefs.getLong(PREF_REST_TIMER_ELAPSED_MS, 0L) else 0L
            lastTotalSeconds = totalSec
            if (elapsedMs > 0L) {
                lastTargetElapsedMs = elapsedMs
            }
            lastOngoingExerciseName = exercise
            PersistedRestTimerSnapshot(
                targetEndEpochMs = endMs,
                targetEndElapsedMs = elapsedMs,
                totalSeconds = totalSec,
                pausedRemainingSeconds = null,
                exerciseName = exercise
            )
        } catch (_: Throwable) {
            null
        }
    }
}

private fun getStrings(context: Context): AppStrings {
    val prefs = context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
    val langStr = prefs.getString("language_code", null)
    val appLanguage = try {
        if (langStr != null) AppLanguage.valueOf(langStr) else AppLanguage.SYSTEM
    } catch (_: Exception) {
        AppLanguage.SYSTEM
    }
    return resolveAppStrings(appLanguage)
}

private fun getUserSettings(): UserSettings {
    RestTimerCoordinator.userSettingsProvider?.invoke()?.let { return it }
    val context = AndroidAppProvider.appContext
    if (context != null) {
        try {
            val loaded = com.bearbones.kumalift.data.local.AndroidDatabaseProvider
                .getRepository(context)
                .loadUserSettings()
            if (loaded != null) {
                RestTimerCoordinator.userSettingsProvider = { loaded }
                return loaded
            }
        } catch (_: Throwable) {}
    }
    return UserSettings()
}

private fun restActionPendingIntent(context: Context, requestCode: Int, action: String): PendingIntent =
    PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, RestTimerNotificationReceiver::class.java).apply { this.action = action },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

private fun restTimerAlarmPendingIntent(context: Context): PendingIntent {
    return PendingIntent.getBroadcast(
        context,
        NotificationRequestCodes.REST_TIMER_EXPIRED_ALARM,
        Intent(context, RestTimerNotificationReceiver::class.java).apply {
            action = ACTION_REST_TIMER_EXPIRED
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun scheduleRestTimerAlarm(context: Context, targetEndEpochMs: Long) {
    if (targetEndEpochMs <= System.currentTimeMillis()) return
    try {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = restTimerAlarmPendingIntent(context)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (!canExact) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetEndEpochMs, pi)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetEndEpochMs, pi)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetEndEpochMs, pi)
            }
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, targetEndEpochMs, pi)
        }
    } catch (_: Throwable) {}
}

private fun cancelRestTimerAlarm(context: Context) {
    try {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(restTimerAlarmPendingIntent(context))
    } catch (_: Throwable) {}
}

private fun persistPendingRestTimer(
    context: Context,
    targetEndEpochMs: Long,
    targetElapsedMs: Long,
    totalSeconds: Int,
    exerciseName: String?
) {
    synchronized(timerPrefsLock) {
        try {
            context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
                .edit()
                .putLong(PREF_REST_TIMER_END_MS, targetEndEpochMs)
                .putLong(PREF_REST_TIMER_ELAPSED_MS, targetElapsedMs)
                .putInt(PREF_REST_TIMER_TOTAL_SEC, totalSeconds)
                .putInt(PREF_REST_TIMER_PAUSED_SEC, -1)
                .putInt(PREF_REST_TIMER_BOOT_COUNT, currentBootCount(context))
                .putString(PREF_REST_TIMER_EXERCISE, exerciseName)
                .apply()
        } catch (_: Throwable) {}
    }
}

private fun persistPausedRestTimer(
    context: Context,
    remainingSeconds: Int,
    totalSeconds: Int,
    exerciseName: String?
) {
    synchronized(timerPrefsLock) {
        try {
            context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
                .edit()
                .remove(PREF_REST_TIMER_END_MS)
                .remove(PREF_REST_TIMER_ELAPSED_MS)
                .putInt(PREF_REST_TIMER_TOTAL_SEC, totalSeconds.coerceAtLeast(1))
                .putInt(PREF_REST_TIMER_PAUSED_SEC, remainingSeconds.coerceAtLeast(0))
                .remove(PREF_REST_TIMER_BOOT_COUNT)
                .putString(PREF_REST_TIMER_EXERCISE, exerciseName)
                .apply()
        } catch (_: Throwable) {}
    }
}

private fun clearPendingRestTimerUnlocked(context: Context) {
    try {
        context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
            .edit()
            .remove(PREF_REST_TIMER_END_MS)
            .remove(PREF_REST_TIMER_ELAPSED_MS)
            .remove(PREF_REST_TIMER_TOTAL_SEC)
            .remove(PREF_REST_TIMER_PAUSED_SEC)
            .remove(PREF_REST_TIMER_BOOT_COUNT)
            .remove(PREF_REST_TIMER_EXERCISE)
            .apply()
    } catch (_: Throwable) {}
}

private fun clearPendingRestTimer(context: Context) {
    synchronized(timerPrefsLock) {
        clearPendingRestTimerUnlocked(context)
    }
}

internal fun consumePendingRestTimer(context: Context): Pair<Long, String?>? {
    return synchronized(timerPrefsLock) {
        try {
            val prefs = context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
            if (prefs.getInt(PREF_REST_TIMER_PAUSED_SEC, -1) >= 0) {
                return@synchronized null
            }
            val endMs = prefs.getLong(PREF_REST_TIMER_END_MS, 0L)
            if (endMs <= 0L) return@synchronized null
            val elapsedMs = prefs.getLong(PREF_REST_TIMER_ELAPSED_MS, 0L)
            val totalSec = prefs.getInt(PREF_REST_TIMER_TOTAL_SEC, 90)
            val exercise = prefs.getString(PREF_REST_TIMER_EXERCISE, null)
            if (elapsedMs > 0L) lastTargetElapsedMs = elapsedMs
            if (totalSec > 0) lastTotalSeconds = totalSec
            clearPendingRestTimerUnlocked(context)
            endMs to exercise
        } catch (_: Throwable) {
            null
        }
    }
}

internal fun scheduleStandAloneMinuteTimer(context: Context, exerciseName: String?) {
    val appCtx = context.applicationContext ?: context
    AndroidAppProvider.appContext = appCtx
    val nowEpoch = System.currentTimeMillis()
    notifyRestTimerStarted(nowEpoch + 60_000L, 60, exerciseName)
}

private fun postSmartbandRestMirrorIfEnabled(
    context: Context,
    settings: UserSettings,
    remainingSeconds: Int,
    exerciseName: String?
) {
    if (!settings.smartwatch.companionEnabled || !settings.smartwatch.liveTimerSync || remainingSeconds <= 0) {
        cancelSmartbandRestMirror(context)
        return
    }
    try {
        val prefs = context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
        val langStr = prefs.getString("language_code", null)
        val appLanguage = runCatching {
            if (langStr != null) AppLanguage.valueOf(langStr) else AppLanguage.SYSTEM
        }.getOrDefault(AppLanguage.SYSTEM)
        PlatformNotificationChannels.ensureChannels(context, appLanguage)
        val strings = getStrings(context)
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        val timeStr = "${if (mins < 10) "0$mins" else "$mins"}:${if (secs < 10) "0$secs" else "$secs"}"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val appIconRes = context.applicationInfo.icon.let { if (it != 0) it else android.R.drawable.ic_dialog_info }
        val contentIntent = PendingIntent.getActivity(
            context,
            NotificationRequestCodes.SMARTBAND_MIRROR_CONTENT,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, PlatformNotificationChannels.CHANNEL_SMARTBAND_MIRROR)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        builder.setSmallIcon(appIconRes)
            .setContentTitle(strings.smartbandRestMirrorTitle(exerciseName, timeStr))
            .setContentText(strings.smartbandRestMirrorBody)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setLocalOnly(false)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis() + remainingSeconds * 1000L)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
        manager.notify(NOTIF_ID_SMARTBAND_MIRROR, builder.build())
    } catch (_: Throwable) {}
}

private fun cancelSmartbandRestMirror(context: Context) {
    try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIF_ID_SMARTBAND_MIRROR)
    } catch (_: Throwable) {}
}

internal fun shouldShowOngoingRestNotification(settings: UserSettings): Boolean =
    settings.notifications.ongoingWorkout

internal fun shouldPostRestCompletionAlert(settings: UserSettings): Boolean =
    settings.notifications.restTimerAlert

private fun cancelOngoingRestNotificationOnly(context: Context) {
    RestTimerForegroundService.stop(context)
    try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIF_ID_REST_TIMER_ONGOING)
    } catch (_: Throwable) {}
}

actual fun notifyRestTimerStarted(targetEndEpochMs: Long, totalSeconds: Int, exerciseName: String?) {
    val context = AndroidAppProvider.appContext ?: return
    lastOngoingExerciseName = exerciseName
    lastTotalSeconds = totalSeconds.coerceAtLeast(1)
    val deltaMs = (targetEndEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
    lastTargetElapsedMs = SystemClock.elapsedRealtime() + deltaMs
    synchronized(alertDedupLock) {
        if (lastAlertTargetEndMs == targetEndEpochMs) {
            lastAlertTargetEndMs = -1L
        }
    }
    PlatformSoundPlayer.cancelRestFinishedNotification()
    persistPendingRestTimer(context, targetEndEpochMs, lastTargetElapsedMs, lastTotalSeconds, exerciseName)
    scheduleRestTimerAlarm(context, targetEndEpochMs)

    val settings = getUserSettings()
    if (shouldShowOngoingRestNotification(settings)) {
        if (!RestTimerForegroundService.startOrUpdate(context, targetEndEpochMs, exerciseName)) {
            updateOngoingNotification(context, targetEndEpochMs, exerciseName)
        }
    } else {
        cancelOngoingRestNotificationOnly(context)
    }
    val initialSeconds = ((deltaMs + 999L) / 1000L).toInt()
    postSmartbandRestMirrorIfEnabled(context, settings, initialSeconds, exerciseName)
    com.bearbones.kumalift.core.widget.KumaWidgetNotifier.notifyWidgetDataChanged()
}

actual fun notifyRestTimerUpdated(targetEndEpochMs: Long, remainingSeconds: Int, exerciseName: String?) {
    val context = AndroidAppProvider.appContext ?: return
    if (exerciseName != null) {
        lastOngoingExerciseName = exerciseName
    }
    lastTotalSeconds = maxOf(lastTotalSeconds, remainingSeconds.coerceAtLeast(1))
    val deltaMs = (targetEndEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
    lastTargetElapsedMs = SystemClock.elapsedRealtime() + deltaMs
    synchronized(alertDedupLock) {
        lastAlertTargetEndMs = -1L
    }
    persistPendingRestTimer(context, targetEndEpochMs, lastTargetElapsedMs, lastTotalSeconds, lastOngoingExerciseName)
    scheduleRestTimerAlarm(context, targetEndEpochMs)
    val settings = getUserSettings()
    if (shouldShowOngoingRestNotification(settings)) {
        if (!RestTimerForegroundService.startOrUpdate(context, targetEndEpochMs, lastOngoingExerciseName)) {
            updateOngoingNotification(context, targetEndEpochMs, lastOngoingExerciseName)
        }
    } else {
        cancelOngoingRestNotificationOnly(context)
    }
    postSmartbandRestMirrorIfEnabled(context, settings, remainingSeconds, lastOngoingExerciseName)
    com.bearbones.kumalift.core.widget.KumaWidgetNotifier.notifyWidgetDataChanged()
}

actual fun notifyRestTimerStopped() {
    val context = AndroidAppProvider.appContext ?: return
    lastTargetElapsedMs = 0L
    clearPendingRestTimer(context)
    cancelRestTimerAlarm(context)
    RestTimerForegroundService.stop(context, detachNotification = true)
    cancelSmartbandRestMirror(context)
    try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIF_ID_REST_TIMER_ONGOING)
        manager?.cancel(NOTIF_ID_ALERT)
    } catch (_: Throwable) {}
    PlatformSoundPlayer.cancelRestFinishedNotification()
    com.bearbones.kumalift.core.widget.KumaWidgetNotifier.notifyWidgetDataChanged()
}

actual fun notifyRestTimerPaused(remainingSeconds: Int, exerciseName: String?) {
    val context = AndroidAppProvider.appContext ?: return
    lastOngoingExerciseName = exerciseName
    lastTargetElapsedMs = 0L
    persistPausedRestTimer(context, remainingSeconds, lastTotalSeconds, exerciseName)
    cancelRestTimerAlarm(context)
    RestTimerForegroundService.stop(context, detachNotification = true)
    cancelSmartbandRestMirror(context)
    val settings = getUserSettings()
    if (!shouldShowOngoingRestNotification(settings)) {
        cancelOngoingRestNotificationOnly(context)
        com.bearbones.kumalift.core.widget.KumaWidgetNotifier.notifyWidgetDataChanged()
        return
    }

    try {
        val strings = getStrings(context)
        val prefs = context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
        val langStr = prefs.getString("language_code", null)
        val appLanguage = try {
            if (langStr != null) AppLanguage.valueOf(langStr) else AppLanguage.SYSTEM
        } catch (_: Exception) {
            AppLanguage.SYSTEM
        }
        PlatformNotificationChannels.ensureChannels(context, appLanguage)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val appIconRes = context.applicationInfo.icon.let { if (it != 0) it else android.R.drawable.ic_dialog_info }

        val contentIntent = PendingIntent.getActivity(
            context,
            NotificationRequestCodes.REST_TIMER_CONTENT,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resumeIntent = PendingIntent.getBroadcast(
            context,
            NotificationRequestCodes.REST_TIMER_RESUME,
            Intent(context, RestTimerNotificationReceiver::class.java).apply {
                action = ACTION_REST_TIMER_RESUME
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val skipIntent = PendingIntent.getBroadcast(
            context,
            NotificationRequestCodes.REST_TIMER_SKIP,
            Intent(context, RestTimerNotificationReceiver::class.java).apply {
                action = ACTION_REST_TIMER_SKIP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val absSec = kotlin.math.abs(remainingSeconds)
        val mins = absSec / 60
        val secs = absSec % 60
        val formattedTime = "${if (remainingSeconds < 0) "-" else ""}${if (mins < 10) "0$mins" else "$mins"}:${if (secs < 10) "0$secs" else "$secs"}"

        val title = if (!exerciseName.isNullOrBlank()) "${strings.pause} · $exerciseName" else "${strings.pause} · ${strings.restTimerChannelName}"
        val text = "${strings.pause} · $formattedTime"

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, PlatformNotificationChannels.CHANNEL_REST_TIMER_ONGOING)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }

        builder.setSmallIcon(appIconRes)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setUsesChronometer(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH) {
            val resumeAction = Notification.Action.Builder(
                null,
                strings.play,
                resumeIntent
            ).build()

            val skipAction = Notification.Action.Builder(
                null,
                strings.restTimerActionSkip,
                skipIntent
            ).build()

            builder.addAction(resumeAction)
            builder.addAction(skipAction)
        }

        manager.notify(NOTIF_ID_REST_TIMER_ONGOING, builder.build())
    } catch (_: Throwable) {
        // Fallback gracefully
    }
    com.bearbones.kumalift.core.widget.KumaWidgetNotifier.notifyWidgetDataChanged()
}

actual fun notifyRestTimerCompleted(exerciseName: String?, targetEndEpochMs: Long) {
    val context = AndroidAppProvider.appContext ?: return
    clearPendingRestTimer(context)
    cancelRestTimerAlarm(context)
    cancelSmartbandRestMirror(context)

    val alreadyAlerted = synchronized(alertDedupLock) {
        if (targetEndEpochMs > 0L && lastAlertTargetEndMs == targetEndEpochMs) {
            true
        } else {
            lastAlertTargetEndMs = targetEndEpochMs
            false
        }
    }
    if (alreadyAlerted) {
        RestTimerForegroundService.stop(context)
        com.bearbones.kumalift.core.widget.KumaWidgetNotifier.notifyWidgetDataChanged()
        return
    }

    val settings = getUserSettings()
    if (!shouldPostRestCompletionAlert(settings)) {
        RestTimerForegroundService.stop(context)
        cancelOngoingRestNotificationOnly(context)
        PlatformSoundPlayer.cancelRestFinishedNotification()
        com.bearbones.kumalift.core.widget.KumaWidgetNotifier.notifyWidgetDataChanged()
        return
    }

    val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
    val wakeLock = try {
        pm?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "kumalift:rest_timer_sound")?.apply {
            setReferenceCounted(false)
            acquire(3_500L)
        }
    } catch (_: Throwable) {
        null
    }

    val isForegroundAndInteractive =
        AppForegroundTracker.isForeground && PlatformSoundPlayer.isScreenInteractive()
    val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    val isLockedOrScreenOff = (keyguardManager?.isKeyguardLocked == true) || !PlatformSoundPlayer.isScreenInteractive()
    val soundEnabled = settings.notifications.restTimerAlert &&
        settings.notifications.soundProfile == com.bearbones.kumalift.domain.model.SoundProfile.KUMA &&
        settings.notifications.soundVolume > 0
    val vibrateEnabled = settings.notifications.restTimerAlert &&
        settings.notifications.soundProfile != com.bearbones.kumalift.domain.model.SoundProfile.SILENT
    val playedDirectBackgroundAlarm = !isForegroundAndInteractive && soundEnabled

    if (isLockedOrScreenOff && settings.notifications.restTimerAlert && (soundEnabled || vibrateEnabled)) {
        // Locked / screen-off alarm rings continuously until user taps Matikan or +1 menit
        try {
            com.bearbones.kumalift.core.sound.KumaSoundPlayer.startRestTimerRingingLoop(
                context = context,
                volumePercent = settings.notifications.soundVolume,
                source = settings.notifications.restTimerSoundSource,
                customPath = settings.notifications.customRestTimerSoundPath,
                playSound = soundEnabled,
                vibrate = vibrateEnabled
            )
        } catch (_: Throwable) {}
    } else if (playedDirectBackgroundAlarm) {
        // Unlocked in another app: chime immediately while FGS/WakeLock keeps audio alive
        try {
            com.bearbones.kumalift.core.sound.KumaSoundPlayer.playRestTimerSound(
                context = context,
                volumePercent = settings.notifications.soundVolume,
                source = settings.notifications.restTimerSoundSource,
                customPath = settings.notifications.customRestTimerSoundPath,
                loop = true
            )
        } catch (_: Throwable) {}
    }

    try {
        val strings = getStrings(context)
        val prefs = context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
        val langStr = prefs.getString("language_code", null)
        val appLanguage = try {
            if (langStr != null) AppLanguage.valueOf(langStr) else AppLanguage.SYSTEM
        } catch (_: Exception) {
            AppLanguage.SYSTEM
        }
        PlatformNotificationChannels.ensureChannels(context, appLanguage)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val appIconRes = context.applicationInfo.icon.let { if (it != 0) it else android.R.drawable.ic_dialog_info }

        val contentIntent = PendingIntent.getActivity(
            context,
            NotificationRequestCodes.REST_TIMER_CONTENT,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resolvedTargetElapsedMs = lastTargetElapsedMs.takeIf { it > 0L }
            ?: (SystemClock.elapsedRealtime() + (targetEndEpochMs - System.currentTimeMillis()).coerceAtMost(0L))

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            NotificationRequestCodes.REST_TIMER_EXPIRED_FSI,
            Intent(context, RestTimerExpiredActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(RestTimerExpiredActivity.EXTRA_TARGET_ELAPSED_MS, resolvedTargetElapsedMs)
                putExtra(RestTimerExpiredActivity.EXTRA_PRESET_TOTAL_SEC, lastTotalSeconds)
                putExtra(RestTimerExpiredActivity.EXTRA_EXERCISE_NAME, exerciseName ?: "")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val add60Intent = restActionPendingIntent(context, NotificationRequestCodes.REST_TIMER_ADD_60, ACTION_REST_TIMER_ADD_60)
        val dismissIntent = restActionPendingIntent(context, NotificationRequestCodes.REST_TIMER_DISMISS, RestTimerNotificationReceiver.ACTION_REST_TIMER_DISMISS)

        val title = strings.restTimerNotificationTitle
        val text = if (!exerciseName.isNullOrBlank()) {
            "$exerciseName · ${strings.restTimerNotificationText}"
        } else {
            strings.restTimerNotificationText
        }

        val mirrorWristFinish = settings.smartwatch.companionEnabled && settings.smartwatch.hapticAlertsOnWatch
        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (isForegroundAndInteractive && mirrorWristFinish && settings.notifications.restTimerAlert) {
                PlatformNotificationChannels.CHANNEL_SMARTBAND_ALERT
            } else if (isForegroundAndInteractive || !settings.notifications.restTimerAlert) {
                PlatformNotificationChannels.CHANNEL_REST_TIMER_ALERT_SILENT
            } else if (playedDirectBackgroundAlarm || isLockedOrScreenOff) {
                // Sound already handled cleanly by KumaSoundPlayer USAGE_ALARM (avoid double audio)
                if (vibrateEnabled) {
                    PlatformNotificationChannels.CHANNEL_REST_TIMER_ALERT_VIBRATE
                } else {
                    PlatformNotificationChannels.CHANNEL_REST_TIMER_ALERT_SILENT
                }
            } else {
                when (settings.notifications.soundProfile) {
                    com.bearbones.kumalift.domain.model.SoundProfile.KUMA ->
                        if (settings.notifications.soundVolume > 0) {
                            PlatformNotificationChannels.CHANNEL_REST_TIMER_ALERT_KUMA
                        } else {
                            PlatformNotificationChannels.CHANNEL_REST_TIMER_ALERT_VIBRATE
                        }
                    com.bearbones.kumalift.domain.model.SoundProfile.SILENT_VIBRATE ->
                        PlatformNotificationChannels.CHANNEL_REST_TIMER_ALERT_VIBRATE
                    com.bearbones.kumalift.domain.model.SoundProfile.SILENT ->
                        PlatformNotificationChannels.CHANNEL_REST_TIMER_ALERT_SILENT
                }
            }
        } else {
            PlatformNotificationChannels.CHANNEL_REST_TIMER_ALERT_SILENT
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }

        builder.setSmallIcon(appIconRes)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(if (isLockedOrScreenOff && settings.notifications.restTimerAlert) fullScreenPendingIntent else contentIntent)
            .setOngoing(isLockedOrScreenOff && settings.notifications.restTimerAlert)
            .setAutoCancel(!(isLockedOrScreenOff && settings.notifications.restTimerAlert))
            .setOnlyAlertOnce(isForegroundAndInteractive && !mirrorWristFinish)
            .setLocalOnly(false)
            .setShowWhen(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setUsesChronometer(false)
            .setWhen(targetEndEpochMs)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            builder.setCategory(Notification.CATEGORY_ALARM)
        }

        if (isLockedOrScreenOff && settings.notifications.restTimerAlert) {
            val canFsi = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                manager.canUseFullScreenIntent()
            if (canFsi) {
                builder.setFullScreenIntent(fullScreenPendingIntent, true)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH) {
            val dismissAction = Notification.Action.Builder(
                null,
                strings.timerDismissAction,
                dismissIntent
            ).build()

            val addOneMinAction = Notification.Action.Builder(
                null,
                strings.timerAddOneMinuteAction,
                add60Intent
            ).build()

            builder.addAction(dismissAction)
            builder.addAction(addOneMinAction)
        }

        manager.cancel(NOTIF_ID_REST_TIMER_ONGOING)
        manager.notify(NOTIF_ID_ALERT, builder.build())
    } catch (_: Throwable) {
        // Fallback gracefully
    } finally {
        RestTimerForegroundService.stop(context)
        // wakeLock was acquired with 3_500ms timeout so brief background audio finishes cleanly
        wakeLock?.let { /* timed acquire(3_500L) auto-releases */ }
    }
    com.bearbones.kumalift.core.widget.KumaWidgetNotifier.notifyWidgetDataChanged()
}

private fun updateOngoingNotification(context: Context, targetEndEpochMs: Long, exerciseName: String?) {
    val notification = buildOngoingRestTimerNotification(context, targetEndEpochMs, exerciseName) ?: return
    try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.notify(NOTIF_ID_REST_TIMER_ONGOING, notification)
    } catch (_: Throwable) {}
}

internal fun buildOngoingRestTimerNotification(
    context: Context,
    targetEndEpochMs: Long,
    exerciseName: String?
): Notification? {
    try {
        val prefs = context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
        val langStr = prefs.getString("language_code", null)
        val appLanguage = try {
            if (langStr != null) AppLanguage.valueOf(langStr) else AppLanguage.SYSTEM
        } catch (_: Exception) {
            AppLanguage.SYSTEM
        }
        PlatformNotificationChannels.ensureChannels(context, appLanguage)

        val appIconRes = context.applicationInfo.icon.let { if (it != 0) it else android.R.drawable.ic_dialog_info }
        val contentIntent = PendingIntent.getActivity(
            context,
            NotificationRequestCodes.REST_TIMER_CONTENT,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val pauseIntent = restActionPendingIntent(context, NotificationRequestCodes.REST_TIMER_PAUSE, ACTION_REST_TIMER_PAUSE)
        val add30Intent = restActionPendingIntent(context, NotificationRequestCodes.REST_TIMER_ADD_30, ACTION_REST_TIMER_ADD_30)
        val skipIntent = restActionPendingIntent(context, NotificationRequestCodes.REST_TIMER_SKIP, ACTION_REST_TIMER_SKIP)

        val strings = getStrings(context)
        val title = if (!exerciseName.isNullOrBlank()) "${strings.restTimerRestingSubtitle} · $exerciseName" else strings.restTimerChannelName
        val subtitle = strings.restTimerRestingSubtitle

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, PlatformNotificationChannels.CHANNEL_REST_TIMER_ONGOING)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }

        builder.setSmallIcon(appIconRes)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setUsesChronometer(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            builder.setCategory(Notification.CATEGORY_PROGRESS)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            builder.setChronometerCountDown(true)
        }
        builder.setWhen(targetEndEpochMs)

        // Add action buttons
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH) {
            val pauseAction = Notification.Action.Builder(
                null,
                strings.pause,
                pauseIntent
            ).build()

            val addAction = Notification.Action.Builder(
                null,
                strings.restTimerActionAdd30,
                add30Intent
            ).build()

            val skipAction = Notification.Action.Builder(
                null,
                strings.restTimerActionSkip,
                skipIntent
            ).build()

            builder.addAction(pauseAction)
            builder.addAction(addAction)
            builder.addAction(skipAction)
        }

        return builder.build()
    } catch (_: Throwable) {
        // Fallback gracefully
        return null
    }
}

actual fun playTimerTickFeedback(secondsRemaining: Int) {
    val settings = getUserSettings()
    SoundManager.trigger(SoundEvent.TICK, settings, secondsRemaining)
}

actual fun playTimerCompletionFeedback() {
    val settings = getUserSettings()
    SoundManager.trigger(SoundEvent.REST_END, settings)
}
