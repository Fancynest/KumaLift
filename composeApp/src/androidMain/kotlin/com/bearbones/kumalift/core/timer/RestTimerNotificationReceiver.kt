package com.bearbones.kumalift.core.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager

import com.bearbones.kumalift.core.sound.PlatformSoundPlayer
import com.bearbones.kumalift.features.timer.RestTimerExpiredActivity

class RestTimerNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext ?: context
        AndroidAppProvider.appContext = appCtx
        when (intent.action) {
            ACTION_REST_TIMER_ADD_15 -> {
                RestTimerCoordinator.addSeconds(15)
            }
            ACTION_REST_TIMER_ADD_30 -> {
                RestTimerCoordinator.addSeconds(30)
            }
            ACTION_REST_TIMER_ADD_60 -> {
                PlatformSoundPlayer.cancelRestFinishedNotification()
                RestTimerExpiredActivity.finishIfOpen()
                val active = RestTimerCoordinator.activeRestTimer
                if (active != null) {
                    active.start(60, active.state.value.exerciseName)
                } else {
                    scheduleStandAloneMinuteTimer(appCtx, null)
                }
            }
            ACTION_REST_TIMER_PAUSE -> {
                RestTimerCoordinator.pause()
            }
            ACTION_REST_TIMER_RESUME -> {
                RestTimerCoordinator.resume()
            }
            ACTION_REST_TIMER_SKIP -> {
                PlatformSoundPlayer.cancelRestFinishedNotification()
                RestTimerExpiredActivity.finishIfOpen()
                if (RestTimerCoordinator.activeRestTimer != null) {
                    RestTimerCoordinator.skip()
                } else {
                    notifyRestTimerStopped()
                }
            }
            ACTION_REST_TIMER_DISMISS -> {
                PlatformSoundPlayer.cancelRestFinishedNotification()
                RestTimerExpiredActivity.finishIfOpen()
                if (RestTimerCoordinator.activeRestTimer != null) {
                    RestTimerCoordinator.dismiss()
                } else {
                    notifyRestTimerStopped()
                }
            }
            ACTION_REST_TIMER_EXPIRED -> {
                val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val wakeLock = try {
                    pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kumalift:rest_timer_alarm")?.apply {
                        setReferenceCounted(false)
                        acquire(5_000L)
                    }
                } catch (_: Throwable) {
                    null
                }
                try {
                    val active = RestTimerCoordinator.activeRestTimer
                    if (active != null) {
                        RestTimerCoordinator.onAlarmExpired()
                    } else {
                        // Cold-restarted process: trigger notification + background alarm directly from persisted state
                        val pending = consumePendingRestTimer(appCtx)
                        if (pending != null) {
                            notifyRestTimerCompleted(pending.second, pending.first)
                        }
                    }
                } finally {
                    try {
                        if (wakeLock?.isHeld == true) wakeLock.release()
                    } catch (_: Throwable) {}
                }
            }
        }
    }

    companion object {
        const val ACTION_REST_TIMER_ADD_15 = "com.bearbones.kumalift.ACTION_REST_TIMER_ADD_15"
        const val ACTION_REST_TIMER_ADD_30 = "com.bearbones.kumalift.ACTION_REST_TIMER_ADD_30"
        const val ACTION_REST_TIMER_ADD_60 = "com.bearbones.kumalift.ACTION_REST_TIMER_ADD_60"
        const val ACTION_REST_TIMER_PAUSE = "com.bearbones.kumalift.ACTION_REST_TIMER_PAUSE"
        const val ACTION_REST_TIMER_RESUME = "com.bearbones.kumalift.ACTION_REST_TIMER_RESUME"
        const val ACTION_REST_TIMER_SKIP = "com.bearbones.kumalift.ACTION_REST_TIMER_SKIP"
        const val ACTION_REST_TIMER_DISMISS = "com.bearbones.kumalift.ACTION_REST_TIMER_DISMISS"
        const val ACTION_REST_TIMER_EXPIRED = "com.bearbones.kumalift.ACTION_REST_TIMER_EXPIRED"
    }
}
