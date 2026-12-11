package com.bearbones.kumalift.core.util

import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.BodyMeasurementUnit
import com.bearbones.kumalift.domain.model.WeightUnit
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object UnitConverters {

    const val KG_TO_LB_FACTOR = 2.20462262185
    const val CM_TO_IN_FACTOR = 0.3937007874

    fun kgToLb(kg: Double): Double = kg * KG_TO_LB_FACTOR

    fun lbToKg(lb: Double): Double = lb / KG_TO_LB_FACTOR

    fun cmToIn(cm: Double): Double = cm * CM_TO_IN_FACTOR

    fun inToCm(inches: Double): Double = inches / CM_TO_IN_FACTOR

    fun toDisplayLength(cm: Double, unit: BodyMeasurementUnit): Double {
        if (!cm.isFinite()) return 0.0
        return when (unit) {
            BodyMeasurementUnit.CM -> cm
            BodyMeasurementUnit.IN -> cmToIn(cm)
        }
    }

    fun toStorageLengthCm(displayLength: Double, unit: BodyMeasurementUnit): Double {
        if (!displayLength.isFinite()) return 0.0
        return when (unit) {
            BodyMeasurementUnit.CM -> displayLength
            BodyMeasurementUnit.IN -> inToCm(displayLength)
        }
    }

    fun toDisplayVolume(rawVolumeKg: Double, unit: WeightUnit): Long {
        if (!rawVolumeKg.isFinite()) return 0L
        val disp = when (unit) {
            WeightUnit.KG -> rawVolumeKg
            WeightUnit.LB -> kgToLb(rawVolumeKg)
        }
        return disp.roundToLong()
    }

    fun cmToFtIn(cm: Double): Pair<Int, Int> {
        if (!cm.isFinite() || cm <= 0.0) return Pair(0, 0)
        val totalInches = cmToIn(cm).roundToInt()
        val feet = totalInches / 12
        val inches = totalInches % 12
        return Pair(feet, inches)
    }

    fun toDisplayWeight(weightKg: Double, unit: WeightUnit): Double {
        if (!weightKg.isFinite()) return 0.0
        return when (unit) {
            WeightUnit.KG -> weightKg
            WeightUnit.LB -> (kgToLb(weightKg) * 10.0).roundToInt() / 10.0
        }
    }

    fun toStorageWeightKg(displayWeight: Double, unit: WeightUnit): Double {
        return when (unit) {
            WeightUnit.KG -> displayWeight
            WeightUnit.LB -> lbToKg(displayWeight)
        }
    }

    fun formatWeight(weightKg: Double, unit: WeightUnit, language: AppLanguage = AppLanguage.EN): String {
        return NumberFormatUtils.formatWeight(weightKg, unit, language)
    }
}

data class BodyMetricValidationResult(
    val bodyweightKg: Double?,
    val heightCm: Double?,
    val weightInvalid: Boolean,
    val heightInvalid: Boolean
) {
    val isValid: Boolean get() = !weightInvalid && !heightInvalid
}

fun validateBodyMetricInputs(
    weightRaw: String,
    heightRaw: String,
    weightUnit: WeightUnit,
    lengthUnit: BodyMeasurementUnit
): BodyMetricValidationResult {
    val trimmedW = weightRaw.trim()
    val parsedBwKg = if (trimmedW.isEmpty()) {
        null
    } else {
        NumberFormatUtils.parseDecimalInput(trimmedW)
            ?.takeIf { it.isFinite() && it > 0.0 && it <= 1000.0 }
            ?.let { UnitConverters.toStorageWeightKg(it, weightUnit) }
    }
    val trimmedH = heightRaw.trim()
    val parsedHtCm = if (trimmedH.isEmpty()) {
        null
    } else {
        NumberFormatUtils.parseDecimalInput(trimmedH)
            ?.takeIf { it.isFinite() }
            ?.let { UnitConverters.toStorageLengthCm(it, lengthUnit) }
            ?.takeIf { it in 50.0..280.0 }
    }
    return BodyMetricValidationResult(
        bodyweightKg = parsedBwKg,
        heightCm = parsedHtCm,
        weightInvalid = trimmedW.isNotEmpty() && parsedBwKg == null,
        heightInvalid = trimmedH.isNotEmpty() && parsedHtCm == null
    )
}

fun formatBodyHeightFieldLabel(strings: AppStrings, unit: BodyMeasurementUnit): String {
    val unitStr = if (unit == BodyMeasurementUnit.IN) strings.sizeUnitIn else strings.sizeUnitCm
    return "${strings.bodyHeightMeasureLabel} ($unitStr)"
}

fun resolveBodyMetricErrorHint(
    strings: AppStrings,
    weightInvalid: Boolean,
    heightInvalid: Boolean,
    lengthUnit: BodyMeasurementUnit
): String? = when {
    weightInvalid && heightInvalid ->
        "${strings.enterValidWeightHint} · ${strings.enterValidHeightHint(lengthUnit == BodyMeasurementUnit.IN)}"
    heightInvalid -> strings.enterValidHeightHint(lengthUnit == BodyMeasurementUnit.IN)
    weightInvalid -> strings.enterValidWeightHint
    else -> null
}
