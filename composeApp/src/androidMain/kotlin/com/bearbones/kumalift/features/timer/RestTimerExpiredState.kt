package com.bearbones.kumalift.features.timer

import android.content.Context
import android.os.SystemClock
import com.bearbones.kumalift.core.sound.PlatformSoundPlayer
import com.bearbones.kumalift.core.timer.AndroidAppProvider
import com.bearbones.kumalift.core.timer.RestTimerCoordinator
import com.bearbones.kumalift.core.timer.formatOvertime
import com.bearbones.kumalift.core.timer.formatTimerPreset
import com.bearbones.kumalift.core.timer.scheduleStandAloneMinuteTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TimerExpiredActionState {
    RINGING,
    DISMISSED,
    ADDED_ONE_MINUTE
}

data class RestTimerExpiredUiState(
    val status: TimerExpiredActionState = TimerExpiredActionState.RINGING,
    val formattedTime: String = formatOvertime(0L),
    val a11ySeconds: Long = 0L,
    val isRemainingPositive: Boolean = false,
    val timerName: String = "",
    val presetTotalSeconds: Int = 120
)

/**
 * Holds state for the lock-screen expired Rest Timer screen.
 * Computes overtime strictly as `targetElapsedMs - SystemClock.elapsedRealtime()` synchronized
 * to whole-second boundaries (never an incrementing second counter).
 */
class RestTimerExpiredStateHolder(
    private val appContext: Context,
    private val targetElapsedMs: Long,
    timerName: String,
    presetTotalSeconds: Int,
    private val scope: CoroutineScope,
    private val nowElapsedMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val onCloseScreen: () -> Unit
) {
    private val initialRemainingMs = (targetElapsedMs - nowElapsedMs()).coerceAtMost(0L)

    private val _uiState = MutableStateFlow(
        RestTimerExpiredUiState(
            status = TimerExpiredActionState.RINGING,
            formattedTime = formatOvertime(initialRemainingMs),
            a11ySeconds = (-initialRemainingMs) / 1000L,
            isRemainingPositive = false,
            timerName = timerName,
            presetTotalSeconds = presetTotalSeconds.coerceAtLeast(1)
        )
    )
    val uiState: StateFlow<RestTimerExpiredUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null
    private var settleJob: Job? = null

    init {
        AndroidAppProvider.appContext = appContext.applicationContext ?: appContext
        startSecondAlignedTicker()
    }

    private fun startSecondAlignedTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive && _uiState.value.status == TimerExpiredActionState.RINGING) {
                val now = nowElapsedMs()
                val remainingMs = (targetElapsedMs - now).coerceAtMost(0L)
                val secOver = (-remainingMs) / 1000L
                val cur = _uiState.value
                val formatted = formatOvertime(remainingMs)
                if (cur.formattedTime != formatted || cur.a11ySeconds != secOver) {
                    _uiState.value = cur.copy(
                        formattedTime = formatted,
                        a11ySeconds = secOver,
                        isRemainingPositive = false
                    )
                }
                val msIntoSec = ((-remainingMs) % 1000L).let { if (it < 0L) it + 1000L else it }
                val delayMs = (1000L - msIntoSec).coerceIn(50L, 1000L)
                delay(delayMs)
            }
        }
    }

    fun dismiss() {
        if (_uiState.value.status != TimerExpiredActionState.RINGING) return
        tickerJob?.cancel()
        PlatformSoundPlayer.cancelRestFinishedNotification()
        RestTimerCoordinator.dismiss()
        _uiState.value = _uiState.value.copy(status = TimerExpiredActionState.DISMISSED)
        scheduleAutoClose()
    }

    fun addOneMinute() {
        if (_uiState.value.status != TimerExpiredActionState.RINGING) return
        tickerJob?.cancel()
        PlatformSoundPlayer.cancelRestFinishedNotification()
        val label = _uiState.value.timerName.ifBlank { null }
        val activeTimer = RestTimerCoordinator.activeRestTimer
        if (activeTimer != null) {
            activeTimer.start(60, label)
        } else {
            scheduleStandAloneMinuteTimer(appContext, label)
        }
        _uiState.value = _uiState.value.copy(
            status = TimerExpiredActionState.ADDED_ONE_MINUTE,
            formattedTime = formatTimerPreset(60),
            a11ySeconds = 60L,
            isRemainingPositive = true
        )
        scheduleAutoClose()
    }

    private fun scheduleAutoClose() {
        settleJob?.cancel()
        settleJob = scope.launch {
            delay(700L)
            onCloseScreen()
        }
    }
}
