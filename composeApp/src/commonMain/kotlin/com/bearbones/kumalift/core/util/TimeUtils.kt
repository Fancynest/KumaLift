package com.bearbones.kumalift.core.util

import com.bearbones.kumalift.core.localization.resolveAppStrings
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.DateFormatPreference
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

fun currentEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()

fun formatShortEpochDate(
    epochMs: Long,
    pref: DateFormatPreference = DateFormatPreference.SYSTEM,
    language: AppLanguage = AppLanguage.SYSTEM,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): String {
    val strings = resolveAppStrings(language)
    if (epochMs <= 0L) return strings.todayShortLabel
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(timeZone)
    return when (pref) {
        DateFormatPreference.DMY -> "${dt.dayOfMonth.toString().padStart(2, '0')}/${dt.monthNumber.toString().padStart(2, '0')}/${dt.year}"
        DateFormatPreference.MDY -> "${dt.monthNumber.toString().padStart(2, '0')}/${dt.dayOfMonth.toString().padStart(2, '0')}/${dt.year}"
        DateFormatPreference.YMD -> "${dt.year}-${dt.monthNumber.toString().padStart(2, '0')}-${dt.dayOfMonth.toString().padStart(2, '0')}"
        DateFormatPreference.SYSTEM -> {
            val month = strings.monthNamesFull.getOrElse(dt.monthNumber - 1) { "" }.take(3)
            if (month.isNotBlank()) "$month ${dt.dayOfMonth}" else "${dt.dayOfMonth}/${dt.monthNumber}"
        }
    }
}

fun formatEpochToDateString(
    epochMs: Long,
    language: AppLanguage = AppLanguage.SYSTEM,
    pref: DateFormatPreference = DateFormatPreference.SYSTEM
): String {
    val instant = Instant.fromEpochMilliseconds(epochMs)
    val tz = TimeZone.currentSystemDefault()
    val ldt = instant.toLocalDateTime(tz)
    val hour = ldt.hour.toString().padStart(2, '0')
    val minute = ldt.minute.toString().padStart(2, '0')
    val day = ldt.dayOfMonth.toString().padStart(2, '0')
    val month = ldt.monthNumber.toString().padStart(2, '0')
    val year = ldt.year
    val followsEnglish = resolveIsEnglish(language)
    val datePart = when (pref) {
        DateFormatPreference.DMY -> "$day/$month/$year"
        DateFormatPreference.MDY -> "$month/$day/$year"
        DateFormatPreference.YMD -> "$year-$month-$day"
        DateFormatPreference.SYSTEM -> if (followsEnglish) "$year-$month-$day" else "$day/$month/$year"
    }
    return "$datePart $hour:$minute"
}

fun millisUntilNextLocalMidnight(
    nowInstant: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Long {
    val tomorrow = nowInstant.toLocalDateTime(timeZone).date.plus(1, DateTimeUnit.DAY)
    val nextMidnightMs = tomorrow.atStartOfDayIn(timeZone).toEpochMilliseconds()
    return (nextMidnightMs - nowInstant.toEpochMilliseconds() + 250L).coerceIn(1_000L, 86_400_250L)
}

/**
 * Formats an exercise hold duration concisely for cells and badges (`42s` under 1 min, `m:ss` for >= 60s).
 */
fun formatHoldDurationCompact(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return if (safe < 60) "${safe}s" else "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
}

/**
 * Parses either plain seconds (`"45"`, `"90"`) or `m:ss` (`"1:30"`) into total seconds in 1..3600.
 */
fun parseDurationInputSeconds(raw: String): Int? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    if (':' in trimmed) {
        val parts = trimmed.split(':')
        if (parts.size != 2) return null
        val mins = parts[0].toIntOrNull() ?: return null
        val secs = parts[1].toIntOrNull() ?: return null
        if (mins < 0 || secs !in 0..59) return null
        return (mins * 60 + secs).takeIf { it in 1..3600 }
    }
    return trimmed.toIntOrNull()?.takeIf { it in 1..3600 }
}
