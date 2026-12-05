package com.bearbones.kumalift.core.timer

private const val TRUE_MINUS = '\u2212'

/**
 * Formats timer delta `remainingMs = target - now`.
 *
 * When `remainingMs <= 0`, prefixes with Unicode minus (U+2212) and counts elapsed overtime
 * upward: `−00:00`, `−00:01`, ..., `−1:02:03`.
 * When `remainingMs > 0`, formats remaining time: `01:00`, `1:02:03`.
 */
fun formatOvertime(remainingMs: Long): String {
    val isExpiredOrZero = remainingMs <= 0L
    val totalSeconds = if (isExpiredOrZero) {
        (-remainingMs) / 1000L
    } else {
        (remainingMs + 999L) / 1000L
    }
    val formatted = formatWholeSeconds(totalSeconds)
    return if (isExpiredOrZero) "$TRUE_MINUS$formatted" else formatted
}

fun formatTimerPreset(totalSeconds: Int): String =
    formatWholeSeconds(totalSeconds.coerceAtLeast(0).toLong())

private fun formatWholeSeconds(totalSeconds: Long): String {
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val minStr = minutes.toString().padStart(2, '0')
    val secStr = seconds.toString().padStart(2, '0')
    return if (hours > 0L) "$hours:$minStr:$secStr" else "$minStr:$secStr"
}
