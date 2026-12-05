package com.bearbones.kumalift.core.timer

import com.bearbones.kumalift.core.util.currentEpochMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RestTimerTests {

    @Test
    fun testRepeatedDismissIsIdempotentAndClearsActiveTimer() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val timer = RestTimer(scope)
            timer.start(seconds = 90, exerciseName = "Bench Press")
            assertEquals(TimerStatus.RUNNING, timer.state.value.status)
            assertTrue(timer.state.value.isVisible)
            assertEquals(timer, RestTimerCoordinator.activeRestTimer)

            // Simulate repeated rapid taps on X button during exit transition
            timer.dismiss()
            timer.dismiss()
            timer.dismiss()

            assertEquals(TimerStatus.DISMISSED, timer.state.value.status)
            assertFalse(timer.state.value.isVisible)
            assertNull(RestTimerCoordinator.activeRestTimer)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun testPauseResumeAndAlarmExpirationSingleTransition() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val timer = RestTimer(scope)
            timer.start(seconds = 0, exerciseName = "Squat")
            assertEquals(TimerStatus.RUNNING, timer.state.value.status)

            // Wait until targetEndEpochMs is <= currentEpochMillis() if needed (0s -> immediate)
            assertTrue(currentEpochMillis() >= timer.targetEndEpochMs)

            // Multiple alarm expirations must safely transition RUNNING -> COMPLETED only once
            timer.onAlarmExpired()
            timer.onAlarmExpired()
            assertEquals(TimerStatus.COMPLETED, timer.state.value.status)
            assertEquals(0, timer.state.value.remainingSeconds)

            timer.dismiss()
            assertEquals(TimerStatus.DISMISSED, timer.state.value.status)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun testFormatOvertimeBoundaries() {
        // Boundary 0 and sub-second expired -> true minus U+2212
        assertEquals("−00:00", formatOvertime(0L))
        assertEquals("−00:00", formatOvertime(-999L))
        assertEquals("−00:01", formatOvertime(-1_000L))

        // 59 -> 60 seconds roll-over (overtime and remaining)
        assertEquals("−00:59", formatOvertime(-59_000L))
        assertEquals("−01:00", formatOvertime(-60_000L))
        assertEquals("00:59", formatOvertime(59_000L))
        assertEquals("01:00", formatOvertime(60_000L))

        // 1 hour+ boundary
        assertEquals("−1:00:00", formatOvertime(-3_600_000L))
        assertEquals("−1:02:03", formatOvertime(-3_723_000L))
        assertEquals("1:02:03", formatOvertime(3_723_000L))

        // Preset helper
        assertEquals("02:00", formatTimerPreset(120))
        assertEquals("1:02:03", formatTimerPreset(3723))
    }
}
