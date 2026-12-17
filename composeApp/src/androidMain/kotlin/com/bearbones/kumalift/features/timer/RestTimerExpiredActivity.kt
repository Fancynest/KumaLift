package com.bearbones.kumalift.features.timer

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.resolveAppStrings
import com.bearbones.kumalift.core.sound.PlatformSoundPlayer
import com.bearbones.kumalift.core.timer.AndroidAppProvider
import com.bearbones.kumalift.core.timer.RestTimerCoordinator
import com.bearbones.kumalift.data.local.AndroidDatabaseProvider
import com.bearbones.kumalift.domain.model.AppLanguage
import java.lang.ref.WeakReference

/**
 * Full-screen lock-screen Activity shown via full-screen intent notification when a rest timer expires.
 */
class RestTimerExpiredActivity : ComponentActivity() {

    private var stateHolder: RestTimerExpiredStateHolder? = null
    private var isRestartingForNewIntent = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidAppProvider.appContext = applicationContext
        currentActivityRef = WeakReference(this)

        configureLockScreenWindow()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val nowElapsed = SystemClock.elapsedRealtime()
        val targetElapsedMs = intent?.getLongExtra(EXTRA_TARGET_ELAPSED_MS, nowElapsed) ?: nowElapsed
        val presetTotalSeconds = intent?.getIntExtra(EXTRA_PRESET_TOTAL_SEC, 90) ?: 90
        val exerciseName = intent?.getStringExtra(EXTRA_EXERCISE_NAME).orEmpty()

        val (appStrings, inAppReduceMotion) = resolveActivityUiPreferences()
        val holder = RestTimerExpiredStateHolder(
            appContext = applicationContext,
            targetElapsedMs = targetElapsedMs,
            timerName = exerciseName.ifBlank { appStrings.restTimerChannelName },
            presetTotalSeconds = presetTotalSeconds,
            scope = lifecycleScope,
            onCloseScreen = { finish() }
        )
        stateHolder = holder

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    holder.dismiss()
                }
            }
        )

        val reducedMotion = inAppReduceMotion || isReducedMotionEnabled()

        setContent {
            val uiState by holder.uiState.collectAsState()
            CompositionLocalProvider(LocalStrings provides appStrings) {
                RestTimerExpiredScreen(
                    uiState = uiState,
                    reducedMotion = reducedMotion,
                    onDismiss = { holder.dismiss() },
                    onAddOneMinute = { holder.addOneMinute() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isRestartingForNewIntent = true
        recreate()
    }

    override fun onDestroy() {
        if (currentActivityRef?.get() === this) {
            currentActivityRef = null
        }
        if (!isChangingConfigurations && !isRestartingForNewIntent) {
            PlatformSoundPlayer.cancelRestFinishedNotification()
        }
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.setBackgroundDrawableResource(android.R.color.black)
    }

    private fun isReducedMotionEnabled(): Boolean {
        return try {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Throwable) {
            false
        }
    }

    private fun resolveActivityUiPreferences() = try {
        val loaded = RestTimerCoordinator.userSettingsProvider?.invoke()
            ?: AndroidDatabaseProvider.getRepository(applicationContext).loadUserSettings()
        resolveAppStrings(loaded?.appearance?.language ?: AppLanguage.SYSTEM) to
            (loaded?.appearance?.reduceMotion == true)
    } catch (_: Throwable) {
        resolveAppStrings(AppLanguage.SYSTEM) to false
    }

    companion object {
        const val EXTRA_TARGET_ELAPSED_MS = "extra_target_elapsed_ms"
        const val EXTRA_PRESET_TOTAL_SEC = "extra_preset_total_sec"
        const val EXTRA_EXERCISE_NAME = "extra_exercise_name"

        @Volatile
        private var currentActivityRef: WeakReference<RestTimerExpiredActivity>? = null

        fun finishIfOpen() {
            val activity = currentActivityRef?.get() ?: return
            activity.runOnUiThread {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    activity.finish()
                }
            }
        }
    }
}
