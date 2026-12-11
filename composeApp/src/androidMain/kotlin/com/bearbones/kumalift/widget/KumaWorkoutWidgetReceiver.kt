package com.bearbones.kumalift.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bearbones.kumalift.core.logging.KumaLogger
import java.util.Calendar
import java.util.concurrent.TimeUnit

class KumaWorkoutWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = KumaWorkoutWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        KumaWidgetMidnightWorker.scheduleNextMidnightRefresh(context, forceWhenEnabling = true)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        KumaWidgetMidnightWorker.cancel(context)
    }
}

object KumaWidgetUpdateHelper {
    suspend fun refreshAll(context: Context) {
        try {
            val appCtx = context.applicationContext ?: context
            val ids = GlanceAppWidgetManager(appCtx).getGlanceIds(KumaWorkoutWidget::class.java)
            if (ids.isEmpty()) return
            KumaWorkoutWidget().updateAll(appCtx)
        } catch (t: Throwable) {
            KumaLogger.w("KumaWidgetUpdateHelper", "Failed to update home screen widgets: ${t.message}")
        }
    }
}

class KumaWidgetMidnightWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        KumaWidgetUpdateHelper.refreshAll(applicationContext)
        scheduleNextMidnightRefresh(applicationContext)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "kuma_widget_midnight_refresh"

        fun shouldScheduleMidnightWidgetRefresh(
            activeWidgetCount: Int,
            forceWhenEnabling: Boolean = false
        ): Boolean = forceWhenEnabling || activeWidgetCount > 0

        fun scheduleNextMidnightRefresh(context: Context, forceWhenEnabling: Boolean = false) {
            try {
                val appCtx = context.applicationContext ?: context
                val activeCount = runCatching {
                    AppWidgetManager.getInstance(appCtx)
                        .getAppWidgetIds(ComponentName(appCtx, KumaWorkoutWidgetReceiver::class.java))
                        .size
                }.getOrDefault(0)
                if (!shouldScheduleMidnightWidgetRefresh(activeCount, forceWhenEnabling)) {
                    cancel(appCtx)
                    return
                }
                val now = Calendar.getInstance()
                val nextMidnight = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 1)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val delayMs = (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
                val request = OneTimeWorkRequestBuilder<KumaWidgetMidnightWorker>()
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .build()
                WorkManager.getInstance(appCtx).enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            } catch (t: Throwable) {
                KumaLogger.w("KumaWidgetMidnightWorker", "Failed to schedule midnight refresh: ${t.message}")
            }
        }

        fun cancel(context: Context) {
            runCatching {
                WorkManager.getInstance(context.applicationContext ?: context).cancelUniqueWork(UNIQUE_WORK_NAME)
            }
        }
    }
}
