package com.bearbones.kumalift.core.timer

import com.bearbones.kumalift.core.smartwatch.SmartwatchCompanionManager
import com.bearbones.kumalift.core.util.currentEpochMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile
import kotlin.math.abs

enum class TimerStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    DISMISSED
}

data class RestTimerState(
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 90,
    val status: TimerStatus = TimerStatus.IDLE,
    val exerciseName: String? = null
) {
    val isRunning: Boolean get() = status == TimerStatus.RUNNING
    val isPaused: Boolean get() = status == TimerStatus.PAUSED
    val isFinished: Boolean get() = status == TimerStatus.COMPLETED
    val isVisible: Boolean get() = status == TimerStatus.RUNNING || status == TimerStatus.PAUSED || status == TimerStatus.COMPLETED

    val progressFraction: Float
        get() = if (status == TimerStatus.COMPLETED) {
            1f
        } else if (totalSeconds > 0) {
            (totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()
        } else 0f

    val formattedTime: String
        get() {
            val absSec = abs(remainingSeconds)
            val mins = absSec / 60
            val secs = absSec % 60
            val minsStr = if (mins < 10) "0$mins" else "$mins"
            val secsStr = if (secs < 10) "0$secs" else "$secs"
            return if (remainingSeconds < 0) "-$minsStr:$secsStr" else "$minsStr:$secsStr"
        }
}

data class PersistedRestTimerSnapshot(
    val targetEndEpochMs: Long,
    val targetEndElapsedMs: Long,
    val totalSeconds: Int,
    val pausedRemainingSeconds: Int? = null,
    val exerciseName: String? = null
)

object RestTimerCoordinator {
    private val coordinatorScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sharedTimer: RestTimer by lazy { RestTimer(coordinatorScope) }
    private val rehydrateLock = Any()

    @Volatile
    private var rehydrateAttempted = false

    @Volatile
    var activeRestTimer: RestTimer? = null
    var userSettingsProvider: (() -> com.bearbones.kumalift.domain.model.UserSettings)? = null

    fun getOrCreateTimer(): RestTimer {
        return activeRestTimer ?: sharedTimer
    }

    /**
     * Rehydrates a persisted rest timer once after process startup so killed background
     * timers resume cleanly instead of leaving orphan system alarms armed.
     */
    fun rehydrateIfNeeded(): RestTimer {
        return synchronized(rehydrateLock) {
            val current = activeRestTimer ?: sharedTimer
            if (!rehydrateAttempted) {
                rehydrateAttempted = true
                val snapshot = readPersistedRestTimer()
                if (snapshot != null && current.state.value.status == TimerStatus.IDLE) {
                    rehydrateFromSnapshot(snapshot)
                }
            }
            activeRestTimer ?: sharedTimer
        }
    }

    internal fun markPersistedTimerHandled() {
        synchronized(rehydrateLock) {
            rehydrateAttempted = true
        }
    }

    fun rehydrateFromSnapshot(
        snapshot: PersistedRestTimerSnapshot,
        nowEpochMs: Long = currentEpochMillis(),
        nowElapsedMs: Long = monotonicElapsedRealtimeMs(),
        resyncPlatform: Boolean = true
    ): RestTimer {
        val timer = activeRestTimer ?: sharedTimer
        val paused = snapshot.pausedRemainingSeconds
        if (paused != null) {
            timer.restorePaused(
                remainingSeconds = paused,
                totalSeconds = snapshot.totalSeconds,
                exerciseName = snapshot.exerciseName,
                resyncPlatform = resyncPlatform
            )
            return timer
        }
        val remainingMs = if (snapshot.targetEndElapsedMs > 0L) {
            snapshot.targetEndElapsedMs - nowElapsedMs
        } else {
            snapshot.targetEndEpochMs - nowEpochMs
        }
        when {
            remainingMs > 0L -> {
                timer.restoreRunning(
                    remainingMs = remainingMs,
                    totalSeconds = snapshot.totalSeconds,
                    exerciseName = snapshot.exerciseName,
                    nowEpochMs = nowEpochMs,
                    nowElapsedMs = nowElapsedMs,
                    resyncPlatform = resyncPlatform
                )
            }
            remainingMs >= -300_000L -> {
                timer.markCompletedFromRecovery(
                    totalSeconds = snapshot.totalSeconds,
                    exerciseName = snapshot.exerciseName,
                    nowEpochMs = nowEpochMs,
                    nowElapsedMs = nowElapsedMs,
                    targetEndEpochMs = snapshot.targetEndEpochMs,
                    targetEndElapsedMs = snapshot.targetEndElapsedMs.takeIf { it > 0L } ?: nowElapsedMs
                )
                if (resyncPlatform) {
                    notifyRestTimerCompleted(snapshot.exerciseName, snapshot.targetEndEpochMs)
                }
            }
            else -> {
                if (resyncPlatform) {
                    notifyRestTimerStopped()
                }
            }
        }
        return timer
    }

    fun addSeconds(seconds: Int) {
        (activeRestTimer ?: rehydrateIfNeeded()).addSeconds(seconds)
    }

    fun pause() {
        (activeRestTimer ?: rehydrateIfNeeded()).pause()
    }

    fun resume() {
        (activeRestTimer ?: rehydrateIfNeeded()).resume()
    }

    fun skip() {
        (activeRestTimer ?: rehydrateIfNeeded()).stop()
    }

    fun dismiss() {
        (activeRestTimer ?: rehydrateIfNeeded()).dismiss()
    }

    fun onAlarmExpired() {
        (activeRestTimer ?: rehydrateIfNeeded()).onAlarmExpired()
    }
}

expect fun monotonicElapsedRealtimeMs(): Long
expect fun readPersistedRestTimer(): PersistedRestTimerSnapshot?
expect fun playTimerCompletionFeedback()
expect fun playTimerTickFeedback(secondsRemaining: Int)
expect fun notifyRestTimerStarted(targetEndEpochMs: Long, totalSeconds: Int, exerciseName: String?)
expect fun notifyRestTimerPaused(remainingSeconds: Int, exerciseName: String?)
expect fun notifyRestTimerUpdated(
    targetEndEpochMs: Long,
    remainingSeconds: Int,
    exerciseName: String? = null
)
expect fun notifyRestTimerCompleted(exerciseName: String?, targetEndEpochMs: Long = currentEpochMillis())
expect fun notifyRestTimerStopped()

class RestTimer(private val scope: CoroutineScope) {

    private val _state = MutableStateFlow(RestTimerState(status = TimerStatus.IDLE))
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    @Volatile
    private var countdownJob: Job? = null
    @Volatile
    private var runGeneration: Long = 0L
    private var lastTickedSecond: Int = -1
    @Volatile
    var targetEndEpochMs: Long = 0L
        private set
    @Volatile
    private var targetEndElapsedMs: Long = 0L

    fun start(seconds: Int = 90, exerciseName: String? = null) {
        val safeSeconds = seconds.coerceAtLeast(0)
        startInternal(safeSeconds, exerciseName, safeSeconds)
    }

    private fun startInternal(seconds: Int, exerciseName: String?, totalSeconds: Int) {
        countdownJob?.cancel()
        val gen = ++runGeneration
        lastTickedSecond = -1
        val nowEpoch = currentEpochMillis()
        val nowElapsed = monotonicElapsedRealtimeMs()
        val durationMs = seconds * 1000L
        val endEpochMs = nowEpoch + durationMs
        val endElapsedMs = nowElapsed + durationMs
        targetEndEpochMs = endEpochMs
        targetEndElapsedMs = endElapsedMs
        _state.value = RestTimerState(
            totalSeconds = totalSeconds,
            remainingSeconds = seconds,
            status = TimerStatus.RUNNING,
            exerciseName = exerciseName
        )

        RestTimerCoordinator.activeRestTimer = this
        RestTimerCoordinator.markPersistedTimerHandled()
        notifyRestTimerStarted(endEpochMs, totalSeconds, exerciseName)
        launchCountdownLoop(gen)
    }

    internal fun restoreRunning(
        remainingMs: Long,
        totalSeconds: Int,
        exerciseName: String?,
        nowEpochMs: Long,
        nowElapsedMs: Long,
        resyncPlatform: Boolean
    ) {
        countdownJob?.cancel()
        val gen = ++runGeneration
        lastTickedSecond = -1
        val safeRemainingMs = remainingMs.coerceAtLeast(1L)
        val remSec = ((safeRemainingMs + 999L) / 1000L).toInt()
        val safeTotal = maxOf(totalSeconds.coerceAtLeast(1), remSec)
        val endEpochMs = nowEpochMs + safeRemainingMs
        val endElapsedMs = nowElapsedMs + safeRemainingMs
        targetEndEpochMs = endEpochMs
        targetEndElapsedMs = endElapsedMs
        _state.value = RestTimerState(
            totalSeconds = safeTotal,
            remainingSeconds = remSec,
            status = TimerStatus.RUNNING,
            exerciseName = exerciseName
        )
        RestTimerCoordinator.activeRestTimer = this
        if (resyncPlatform) {
            notifyRestTimerStarted(endEpochMs, safeTotal, exerciseName)
        }
        launchCountdownLoop(gen)
    }

    internal fun restorePaused(
        remainingSeconds: Int,
        totalSeconds: Int,
        exerciseName: String?,
        resyncPlatform: Boolean
    ) {
        countdownJob?.cancel()
        ++runGeneration
        lastTickedSecond = -1
        val safeRemaining = remainingSeconds.coerceAtLeast(0)
        val safeTotal = maxOf(totalSeconds.coerceAtLeast(1), safeRemaining)
        targetEndEpochMs = 0L
        targetEndElapsedMs = 0L
        _state.value = RestTimerState(
            totalSeconds = safeTotal,
            remainingSeconds = safeRemaining,
            status = TimerStatus.PAUSED,
            exerciseName = exerciseName
        )
        RestTimerCoordinator.activeRestTimer = this
        if (resyncPlatform) {
            notifyRestTimerPaused(safeRemaining, exerciseName)
        }
    }

    internal fun markCompletedFromRecovery(
        totalSeconds: Int,
        exerciseName: String?,
        nowEpochMs: Long,
        nowElapsedMs: Long,
        targetEndEpochMs: Long = nowEpochMs,
        targetEndElapsedMs: Long = nowElapsedMs
    ) {
        countdownJob?.cancel()
        val gen = ++runGeneration
        lastTickedSecond = -1
        val safeTotal = totalSeconds.coerceAtLeast(1)
        this.targetEndEpochMs = targetEndEpochMs
        this.targetEndElapsedMs = targetEndElapsedMs
        _state.value = RestTimerState(
            totalSeconds = safeTotal,
            remainingSeconds = 0,
            status = TimerStatus.COMPLETED,
            exerciseName = exerciseName
        )
        RestTimerCoordinator.activeRestTimer = this
        launchCountdownLoop(gen)
    }

    private fun launchCountdownLoop(gen: Long) {
        countdownJob = scope.launch(Dispatchers.Default) {
            while (isActive && gen == runGeneration) {
                delay(250)
                if (!isActive || gen != runGeneration) break
                val current = _state.value
                if (current.status != TimerStatus.RUNNING && current.status != TimerStatus.COMPLETED) break
                val diffMs = targetEndElapsedMs - monotonicElapsedRealtimeMs()
                val remaining = (if (diffMs >= 0L) (diffMs + 999L) / 1000L else diffMs / 1000L).toInt()
                if (current.status == TimerStatus.RUNNING && remaining <= 0) {
                    completeFromRunningIfNeeded(gen)
                } else if (remaining != current.remainingSeconds && gen == runGeneration) {
                    _state.compareAndSet(current, current.copy(remainingSeconds = remaining))
                    if (remaining >= 0) {
                        val watchCfg = RestTimerCoordinator.userSettingsProvider?.invoke()?.smartwatch
                        if (watchCfg == null || (watchCfg.companionEnabled && watchCfg.liveTimerSync)) {
                            SmartwatchCompanionManager.sendRestTimerTick(remaining)
                        }
                    }
                    if (current.status == TimerStatus.RUNNING && remaining in 1..3 && remaining != lastTickedSecond) {
                        lastTickedSecond = remaining
                        playTimerTickFeedback(remaining)
                    }
                }
            }
        }
    }

    private fun completeFromRunningIfNeeded(expectedGen: Long): Boolean {
        if (expectedGen != runGeneration) return false
        var transitioned = false
        var exerciseName: String? = null
        while (true) {
            if (expectedGen != runGeneration) return false
            val cur = _state.value
            if (cur.status != TimerStatus.RUNNING) break
            val next = cur.copy(remainingSeconds = 0, status = TimerStatus.COMPLETED)
            if (_state.compareAndSet(cur, next)) {
                transitioned = true
                exerciseName = cur.exerciseName
                break
            }
        }
        if (transitioned) {
            playTimerCompletionFeedback()
            val watchCfg = RestTimerCoordinator.userSettingsProvider?.invoke()?.smartwatch
            if (watchCfg == null || (watchCfg.companionEnabled && watchCfg.hapticAlertsOnWatch)) {
                SmartwatchCompanionManager.sendHapticPulse()
            }
            notifyRestTimerCompleted(exerciseName, targetEndEpochMs)
        }
        return transitioned
    }

    fun onAlarmExpired() {
        val cur = _state.value
        val expired = monotonicElapsedRealtimeMs() >= targetEndElapsedMs || currentEpochMillis() >= targetEndEpochMs
        if (cur.status == TimerStatus.RUNNING && expired) {
            val gen = runGeneration
            if (completeFromRunningIfNeeded(gen) && countdownJob?.isActive != true) {
                launchCountdownLoop(gen)
            }
        }
    }

    fun pause() {
        while (true) {
            val cur = _state.value
            if (cur.status != TimerStatus.RUNNING) return
            if (_state.compareAndSet(cur, cur.copy(status = TimerStatus.PAUSED))) {
                runGeneration++
                countdownJob?.cancel()
                countdownJob = null
                targetEndEpochMs = 0L
                targetEndElapsedMs = 0L
                notifyRestTimerPaused(cur.remainingSeconds, cur.exerciseName)
                return
            }
        }
    }

    fun resume() {
        val cur = _state.value
        if (cur.status == TimerStatus.PAUSED) {
            val remaining = cur.remainingSeconds
            if (remaining > 0) {
                startInternal(remaining, cur.exerciseName, maxOf(cur.totalSeconds, remaining))
            } else {
                val gen = ++runGeneration
                targetEndEpochMs = currentEpochMillis()
                targetEndElapsedMs = monotonicElapsedRealtimeMs()
                if (_state.compareAndSet(cur, cur.copy(remainingSeconds = 0, status = TimerStatus.COMPLETED))) {
                    playTimerCompletionFeedback()
                    val watchCfg = RestTimerCoordinator.userSettingsProvider?.invoke()?.smartwatch
                    if (watchCfg == null || (watchCfg.companionEnabled && watchCfg.hapticAlertsOnWatch)) {
                        SmartwatchCompanionManager.sendHapticPulse()
                    }
                }
                notifyRestTimerCompleted(cur.exerciseName, targetEndEpochMs)
                launchCountdownLoop(gen)
            }
        }
    }

    fun addSeconds(seconds: Int) {
        while (true) {
            val current = _state.value
            if (current.status == TimerStatus.IDLE || current.status == TimerStatus.DISMISSED) return
            if (current.status == TimerStatus.COMPLETED) {
                if (seconds > 0) {
                    start(seconds, rebuildTimerContextLabel(current.exerciseName, seconds))
                }
                return
            }
            val newRemaining = (current.remainingSeconds + seconds).coerceAtLeast(0)
            val newTotal = (current.totalSeconds + seconds).coerceAtLeast(newRemaining)
            val newExerciseName = rebuildTimerContextLabel(current.exerciseName, newTotal)
            val nowEpoch = currentEpochMillis()
            val nowElapsed = monotonicElapsedRealtimeMs()
            if (newRemaining <= 0 && (current.status == TimerStatus.RUNNING || current.status == TimerStatus.PAUSED)) {
                if (current.status == TimerStatus.RUNNING) {
                    if (_state.compareAndSet(current, current.copy(totalSeconds = newTotal, exerciseName = newExerciseName))) {
                        targetEndEpochMs = nowEpoch
                        targetEndElapsedMs = nowElapsed
                        lastTickedSecond = -1
                        completeFromRunningIfNeeded(runGeneration)
                        return
                    }
                } else {
                    if (_state.compareAndSet(current, current.copy(totalSeconds = newTotal, remainingSeconds = 0, exerciseName = newExerciseName))) {
                        resume()
                        return
                    }
                }
            } else {
                val updated = current.copy(
                    totalSeconds = newTotal,
                    remainingSeconds = newRemaining,
                    exerciseName = newExerciseName
                )
                if (_state.compareAndSet(current, updated)) {
                    targetEndEpochMs = if (newRemaining <= 0) nowEpoch else targetEndEpochMs + seconds * 1000L
                    targetEndElapsedMs = if (newRemaining <= 0) nowElapsed else targetEndElapsedMs + seconds * 1000L
                    lastTickedSecond = -1
                    if (current.status == TimerStatus.RUNNING) {
                        notifyRestTimerUpdated(targetEndEpochMs, newRemaining, newExerciseName)
                    } else if (current.status == TimerStatus.PAUSED) {
                        notifyRestTimerPaused(newRemaining, newExerciseName)
                    }
                    return
                }
            }
        }
    }

    private fun rebuildTimerContextLabel(exerciseName: String?, newTotalSeconds: Int): String? {
        if (exerciseName.isNullOrBlank()) return exerciseName
        val sepIdx = exerciseName.lastIndexOf(" · ")
        if (sepIdx < 0) return exerciseName
        val suffix = exerciseName.substring(sepIdx + 3).trim()
        val isClockSuffix = suffix.matches(Regex("""^\d{1,2}:\d{2}(:\d{2})?$"""))
        if (!isClockSuffix) return exerciseName
        val safe = newTotalSeconds.coerceAtLeast(1)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        val mm = mins.toString().padStart(2, '0')
        val ss = secs.toString().padStart(2, '0')
        val clockStr = if (hours > 0) "$hours:$mm:$ss" else "$mm:$ss"
        return "${exerciseName.substring(0, sepIdx)} · $clockStr"
    }

    fun stop() = halt(TimerStatus.IDLE)

    fun dismiss() = halt(TimerStatus.DISMISSED)

    private fun halt(targetStatus: TimerStatus) {
        runGeneration++
        countdownJob?.cancel()
        countdownJob = null
        lastTickedSecond = -1
        _state.value = _state.value.copy(status = targetStatus)
        notifyRestTimerStopped()
        if (RestTimerCoordinator.activeRestTimer === this) {
            RestTimerCoordinator.activeRestTimer = null
        }
    }
}

data class HoldCountdownState(
    val workoutExerciseId: String = "",
    val setId: String = "",
    val exerciseName: String = "",
    val setNumber: Int = 1,
    val targetSeconds: Int = 45,
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false
) {
    val totalSeconds: Int get() = targetSeconds
    val remainingSeconds: Int get() = (targetSeconds - elapsedSeconds).coerceAtLeast(0)
    val isActive: Boolean get() = setId.isNotBlank() && (isRunning || isPaused)
    val hasReachedTarget: Boolean get() = targetSeconds > 0 && elapsedSeconds >= targetSeconds
}

/**
 * Monotonic count-up stopwatch for timed hold exercises (counts up past target without auto-stopping).
 */
class IsometricHoldTimer(
    private val scope: CoroutineScope,
    private val onTargetReached: (targetSeconds: Int) -> Unit = {},
    private val elapsedTimeProviderMs: () -> Long = { monotonicElapsedRealtimeMs() }
) {
    private val _state = MutableStateFlow(HoldCountdownState())
    val state: StateFlow<HoldCountdownState> = _state.asStateFlow()

    @Volatile
    private var job: Job? = null
    @Volatile
    private var generation: Long = 0L
    @Volatile
    private var accumulatedMs: Long = 0L
    @Volatile
    private var runStartElapsedMs: Long = 0L
    private var hasChimedTarget: Boolean = false

    fun start(
        workoutExerciseId: String,
        setId: String,
        exerciseName: String,
        setNumber: Int,
        durationSeconds: Int
    ) {
        val safeTarget = durationSeconds.coerceIn(1, 3600)
        accumulatedMs = 0L
        hasChimedTarget = false
        startInternal(workoutExerciseId, setId, exerciseName, setNumber, safeTarget, elapsedSeconds = 0)
    }

    private fun startInternal(
        workoutExerciseId: String,
        setId: String,
        exerciseName: String,
        setNumber: Int,
        targetSeconds: Int,
        elapsedSeconds: Int
    ) {
        job?.cancel()
        val gen = ++generation
        runStartElapsedMs = elapsedTimeProviderMs()
        _state.value = HoldCountdownState(
            workoutExerciseId = workoutExerciseId,
            setId = setId,
            exerciseName = exerciseName,
            setNumber = setNumber,
            targetSeconds = targetSeconds,
            elapsedSeconds = elapsedSeconds,
            isRunning = true,
            isPaused = false
        )
        job = scope.launch(Dispatchers.Default) {
            while (isActive && gen == generation) {
                delay(200)
                if (!isActive || gen != generation) break
                sampleElapsedSeconds()
            }
        }
    }

    internal fun sampleElapsedSeconds(): Int {
        val cur = _state.value
        if (!cur.isRunning) return cur.elapsedSeconds
        val totalMs = accumulatedMs + (elapsedTimeProviderMs() - runStartElapsedMs).coerceAtLeast(0L)
        val nextElapsed = (totalMs / 1000L).toInt().coerceIn(0, 86400)
        if (nextElapsed != cur.elapsedSeconds) {
            _state.compareAndSet(cur, cur.copy(elapsedSeconds = nextElapsed))
            if (cur.targetSeconds > 0 && nextElapsed >= cur.targetSeconds && !hasChimedTarget) {
                hasChimedTarget = true
                onTargetReached(cur.targetSeconds)
            }
        }
        return nextElapsed
    }

    fun pause() {
        val cur = _state.value
        if (!cur.isRunning) return
        generation++
        job?.cancel()
        job = null
        accumulatedMs += (elapsedTimeProviderMs() - runStartElapsedMs).coerceAtLeast(0L)
        val elapsed = (accumulatedMs / 1000L).toInt().coerceIn(0, 86400)
        _state.compareAndSet(cur, cur.copy(elapsedSeconds = elapsed, isRunning = false, isPaused = true))
    }

    fun resume() {
        val cur = _state.value
        if (!cur.isPaused || cur.setId.isBlank()) return
        startInternal(
            cur.workoutExerciseId,
            cur.setId,
            cur.exerciseName,
            cur.setNumber,
            cur.targetSeconds,
            cur.elapsedSeconds
        )
    }

    fun stopAndReturnElapsed(): HoldCountdownState? {
        val cur = _state.value
        if (!cur.isActive) return null
        val totalMs = if (cur.isRunning) {
            accumulatedMs + (elapsedTimeProviderMs() - runStartElapsedMs).coerceAtLeast(0L)
        } else {
            accumulatedMs
        }
        val recordedSeconds = (totalMs / 1000L).toInt().coerceIn(1, 3600)
        val snapshot = cur.copy(elapsedSeconds = recordedSeconds, isRunning = false, isPaused = false)
        cancel()
        return snapshot
    }

    fun cancel() {
        generation++
        job?.cancel()
        job = null
        accumulatedMs = 0L
        runStartElapsedMs = 0L
        hasChimedTarget = false
        _state.value = HoldCountdownState()
    }
}
