package com.bearbones.kumalift.domain.model

import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class StrengthTier {
    BEGINNER,
    NOVICE,
    INTERMEDIATE,
    ADVANCED,
    ELITE
}

data class StrengthLevelAssessment(
    val completedFieldsCount: Int,
    val hasSex: Boolean,
    val hasAge: Boolean,
    val hasWeight: Boolean,
    val tier: StrengthTier?,
    val estimatedOneRepMaxKg: Double?,
    val bodyweightRatio: Double?
) {
    val isProfileComplete: Boolean get() = completedFieldsCount == 3
}

object StrengthLevelEvaluator {
    private val BIRTH_YEAR_REGEX = Regex("""\b(19\d{2}|20\d{2})\b""")

    fun currentSystemYear(): Int =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year

    fun extractBirthYear(
        birthday: String?,
        explicitBirthYear: Int? = null,
        currentYear: Int = currentSystemYear()
    ): Int? {
        if (explicitBirthYear != null && explicitBirthYear in 1910..(currentYear - 5)) {
            return explicitBirthYear
        }
        val raw = birthday?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val match = BIRTH_YEAR_REGEX.find(raw) ?: return null
        val parsed = match.groupValues[1].toIntOrNull() ?: return null
        return parsed.takeIf { it in 1910..(currentYear - 5) }
    }

    fun evaluate(
        exercise: Exercise,
        profile: ProfileSettings?,
        bestOneRepMaxKgOverride: Double? = null,
        currentYear: Int = currentSystemYear()
    ): StrengthLevelAssessment {
        val hasSex = profile != null && profile.sex != AthleteSex.UNSPECIFIED
        val resolvedBirthYear = extractBirthYear(profile?.birthday, profile?.birthYear, currentYear)
        val hasAge = resolvedBirthYear != null || !profile?.birthday.isNullOrBlank()
        val bwKg = profile?.bodyweightKg?.takeIf { it.isFinite() && it > 0.0 }
        val hasWeight = bwKg != null
        val completedCount = listOf(hasSex, hasAge, hasWeight).count { it }

        val fallback1RmKg = exercise.currentPrWeightKg?.takeIf { it.isFinite() && it > 0.0 }?.let { prWeight ->
            val reps = (exercise.currentPrReps ?: 1).coerceAtLeast(1)
            com.bearbones.kumalift.core.util.OneRepMaxCalculator.calculate(
                weightKg = prWeight,
                reps = reps
            )
        }
        val best1RmKg = (bestOneRepMaxKgOverride ?: fallback1RmKg ?: 0.0)
            .takeIf { it.isFinite() && it > 0.0 }

        if (completedCount < 3 || bwKg == null || best1RmKg == null) {
            return StrengthLevelAssessment(
                completedFieldsCount = completedCount,
                hasSex = hasSex,
                hasAge = hasAge,
                hasWeight = hasWeight,
                tier = null,
                estimatedOneRepMaxKg = best1RmKg,
                bodyweightRatio = if (bwKg != null && best1RmKg != null) best1RmKg / bwKg else null
            )
        }

        val rawRatio = best1RmKg / bwKg
        val equipmentScale = when (exercise.equipment) {
            Equipment.BARBELL, Equipment.SMITH_MACHINE -> 1.0
            Equipment.MACHINE, Equipment.CABLE -> 0.82
            Equipment.DUMBBELL, Equipment.KETTLEBELL, Equipment.BODYWEIGHT -> 0.55
            Equipment.BAND, Equipment.OTHER -> 0.45
        }
        val movementScale = if (exercise.movementType == MovementType.ISOLATION) 0.65 else 1.0
        val sexScale = if (profile?.sex == AthleteSex.FEMALE) 0.68 else 1.0
        val ageYears = resolvedBirthYear?.let { (currentYear - it).coerceIn(13, 95) }
        val ageScale = if (ageYears != null && ageYears > 40) {
            (1.0 - (ageYears - 40) * 0.005).coerceAtLeast(0.72)
        } else {
            1.0
        }

        val normalizedScore = rawRatio / (equipmentScale * movementScale * sexScale * ageScale)
        val tier = when {
            normalizedScore < 0.55 -> StrengthTier.BEGINNER
            normalizedScore < 0.90 -> StrengthTier.NOVICE
            normalizedScore < 1.35 -> StrengthTier.INTERMEDIATE
            normalizedScore < 1.85 -> StrengthTier.ADVANCED
            else -> StrengthTier.ELITE
        }

        return StrengthLevelAssessment(
            completedFieldsCount = 3,
            hasSex = true,
            hasAge = true,
            hasWeight = true,
            tier = tier,
            estimatedOneRepMaxKg = best1RmKg,
            bodyweightRatio = rawRatio
        )
    }
}
