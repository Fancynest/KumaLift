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

fun formatEpochToDateString(epochMs: Long, language: AppLanguage = AppLanguage.SYSTEM): String {
    val instant = Instant.fromEpochMilliseconds(epochMs)
    val tz = TimeZone.currentSystemDefault()
    val ldt = instant.toLocalDateTime(tz)
    val hour = ldt.hour.toString().padStart(2, '0')
    val minute = ldt.minute.toString().padStart(2, '0')
    val day = ldt.dayOfMonth.toString().padStart(2, '0')
    val month = ldt.monthNumber.toString().padStart(2, '0')
    val year = ldt.year
    val followsEnglish = resolveIsEnglish(language)
    return if (followsEnglish) {
        "$year-$month-$day $hour:$minute"
    } else {
        "$day/$month/$year $hour:$minute"
    }
}

fun millisUntilNextLocalMidnight(
    nowInstant: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Long {
    val tomorrow = nowInstant.toLocalDateTime(timeZone).date.plus(1, DateTimeUnit.DAY)
    val nextMidnightMs = tomorrow.atStartOfDayIn(timeZone).toEpochMilliseconds()
    return (nextMidnightMs - nowInstant.toEpochMilliseconds() + 250L).coerceIn(1_000L, 86_400_250L)
}
