package com.bearbones.kumalift.core.localization

import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.formatEpochToDateString
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NumberAndDateLocalizationTests {

    @Test
    fun testIndonesianDecimalCommaAndEnglishDecimalDot() {
        val value = 62.5

        // Indonesian uses comma
        val idFormatted = NumberFormatUtils.formatDecimal(value, AppLanguage.ID, decimals = 1)
        assertEquals("62,5", idFormatted)

        // English uses dot
        val enFormatted = NumberFormatUtils.formatDecimal(value, AppLanguage.EN, decimals = 1)
        assertEquals("62.5", enFormatted)
    }

    @Test
    fun testWeightFormattingPerLanguage() {
        val weight = 72.5

        val idWeight = NumberFormatUtils.formatWeight(weight, WeightUnit.KG, AppLanguage.ID)
        assertEquals("72,5 kg", idWeight)

        val enWeight = NumberFormatUtils.formatWeight(weight, WeightUnit.KG, AppLanguage.EN)
        assertEquals("72.5 kg", enWeight)

        val enLb = NumberFormatUtils.formatWeight(100.0, WeightUnit.LB, AppLanguage.EN)
        assertEquals("220.5 lb", enLb)
    }

    @Test
    fun testIntegerWithSeparatorsPerLanguage() {
        val volume = 2064L
        val largeVolume = 1245000L

        assertEquals("2,064", NumberFormatUtils.formatIntegerWithSeparators(volume, AppLanguage.EN))
        assertEquals("2.064", NumberFormatUtils.formatIntegerWithSeparators(volume, AppLanguage.ID))

        assertEquals("1,245,000", NumberFormatUtils.formatIntegerWithSeparators(largeVolume, AppLanguage.EN))
        assertEquals("1.245.000", NumberFormatUtils.formatIntegerWithSeparators(largeVolume, AppLanguage.ID))
    }

    @Test
    fun testDecimalInputParsingAcceptsBothCommaAndDot() {
        val parsedDot = NumberFormatUtils.parseDecimalInput("62.5")
        assertEquals(62.5, parsedDot!!, 0.0001)

        val parsedComma = NumberFormatUtils.parseDecimalInput("62,5")
        assertEquals(62.5, parsedComma!!, 0.0001)

        val parsedWithSpaces = NumberFormatUtils.parseDecimalInput("  80,25  ")
        assertEquals(80.25, parsedWithSpaces!!, 0.0001)

        val invalid = NumberFormatUtils.parseDecimalInput("abc")
        assertNull(invalid)
    }

    @Test
    fun testDateFormattingPerLanguage() {
        // Fixed epoch: 1700000000000L = 2023-11-14T22:13:20Z (approx)
        val epoch = 1700000000000L

        val idDate = formatEpochToDateString(epoch, AppLanguage.ID)
        // Indonesian uses dd/MM/yyyy
        assertTrue("Indonesian date should contain '/' separators: $idDate", idDate.contains("/"))

        val enDate = formatEpochToDateString(epoch, AppLanguage.EN)
        // English uses yyyy-MM-dd
        assertTrue("English date should contain '-' separators: $enDate", enDate.contains("-"))
    }

    @Test
    fun testWorkoutShareStatsSystemDateUsesResolvedLocale() {
        val epochUtc = 1764288000000L // 2025-11-28 UTC
        val tzUtc = kotlinx.datetime.TimeZone.UTC
        val enSystem = com.bearbones.kumalift.domain.share.WorkoutShareStatsBuilder.formatWorkoutDate(
            epochMs = epochUtc,
            pref = com.bearbones.kumalift.domain.model.DateFormatPreference.SYSTEM,
            language = AppLanguage.EN,
            timeZone = tzUtc
        )
        val idSystem = com.bearbones.kumalift.domain.share.WorkoutShareStatsBuilder.formatWorkoutDate(
            epochMs = epochUtc,
            pref = com.bearbones.kumalift.domain.model.DateFormatPreference.SYSTEM,
            language = AppLanguage.ID,
            timeZone = tzUtc
        )
        assertEquals("11/28/2025", enSystem)
        assertEquals("28/11/2025", idSystem)
    }
}
