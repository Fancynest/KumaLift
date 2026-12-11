package com.bearbones.kumalift.core.timer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat

/**
 * Lightweight foreground service active only while a rest timer is actively counting down.
 * Reuses NOTIF_ID_ONGOING so Doze and OEM background limits do not freeze timer completion.
 */
class RestTimerForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        AndroidAppProvider.appContext = applicationContext
        when (intent?.action) {
            ACTION_STOP -> {
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                var targetEndEpochMs = intent?.getLongExtra(EXTRA_TARGET_END_MS, 0L) ?: 0L
                var exerciseName = intent?.getStringExtra(EXTRA_EXERCISE_NAME)
                if (intent == null || targetEndEpochMs <= 0L) {
                    val persisted = readPersistedRestTimer()
                    if (persisted != null && persisted.pausedRemainingSeconds == null) {
                        targetEndEpochMs = persisted.targetEndEpochMs
                        exerciseName = persisted.exerciseName
                    }
                }
                val isStillFuture = targetEndEpochMs > System.currentTimeMillis()
                val safeEndMs = if (isStillFuture) targetEndEpochMs else (System.currentTimeMillis() + 1_000L)
                val notification = buildOngoingRestTimerNotification(this, safeEndMs, exerciseName)
                if (notification != null) {
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            startForeground(
                                NOTIF_ID_REST_TIMER_ONGOING,
                                notification,
                                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                            )
                        } else {
                            startForeground(NOTIF_ID_REST_TIMER_ONGOING, notification)
                        }
                    } catch (_: Throwable) {
                        stopSelf()
                        return START_NOT_STICKY
                    }
                }
                if (!isStillFuture || notification == null) {
                    stopForegroundCompat()
                    stopSelf()
                    return START_NOT_STICKY
                }
                return START_REDELIVER_INTENT
            }
        }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun stopForegroundCompat() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                stopForeground(true)
            }
        } catch (_: Throwable) {}
    }

    companion object {
        private const val ACTION_START = "com.bearbones.kumalift.ACTION_FGS_REST_START"
        private const val ACTION_STOP = "com.bearbones.kumalift.ACTION_FGS_REST_STOP"
        private const val EXTRA_TARGET_END_MS = "extra_target_end_ms"
        private const val EXTRA_EXERCISE_NAME = "extra_exercise_name"

        fun startOrUpdate(context: Context, targetEndEpochMs: Long, exerciseName: String?): Boolean {
            return try {
                val intent = Intent(context, RestTimerForegroundService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_TARGET_END_MS, targetEndEpochMs)
                    putExtra(EXTRA_EXERCISE_NAME, exerciseName)
                }
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, RestTimerForegroundService::class.java))
            } catch (_: Throwable) {}
        }
    }
}
