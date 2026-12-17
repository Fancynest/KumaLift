package com.bearbones.kumalift.core.localization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.bearbones.kumalift.domain.model.BackupFrequency
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExperienceLevel
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.TrainingGoal

fun TrainingGoal.label(s: AppStrings): String = when (this) {
    TrainingGoal.HYPERTROPHY -> s.programHypertrophy
    TrainingGoal.STRENGTH -> s.programStrength
    TrainingGoal.ENDURANCE -> s.programEndurance
    TrainingGoal.FAT_LOSS -> s.programFatLoss
    TrainingGoal.GENERAL -> s.programGeneral
}

val TrainingGoal.label: String
    @Composable
    @ReadOnlyComposable
    get() = label(LocalStrings.current)

fun MuscleGroup.label(s: AppStrings): String = when (this) {
    MuscleGroup.CHEST -> s.muscleChest
    MuscleGroup.BACK -> s.muscleBack
    MuscleGroup.LEGS -> s.muscleLegs
    MuscleGroup.SHOULDERS -> s.muscleShoulders
    MuscleGroup.ARMS -> s.muscleArms
    MuscleGroup.CORE -> s.muscleCore
    MuscleGroup.CARDIO -> s.muscleCardio
    MuscleGroup.NECK -> s.muscleNeck
    MuscleGroup.FULL_BODY -> s.muscleFullBody
}

val MuscleGroup.label: String
    @Composable
    @ReadOnlyComposable
    get() = label(LocalStrings.current)

fun Equipment.label(s: AppStrings): String = when (this) {
    Equipment.BARBELL -> s.equipBarbell
    Equipment.DUMBBELL -> s.equipDumbbell
    Equipment.CABLE -> s.equipCable
    Equipment.BODYWEIGHT -> s.equipBodyweight
    Equipment.MACHINE -> s.equipMachine
    Equipment.SMITH_MACHINE -> s.equipSmithMachine
    Equipment.BAND -> s.equipBand
    Equipment.KETTLEBELL -> s.equipKettlebell
    Equipment.OTHER -> s.equipOther
}

val Equipment.label: String
    @Composable
    @ReadOnlyComposable
    get() = label(LocalStrings.current)

fun MovementType.label(s: AppStrings): String = when (this) {
    MovementType.COMPOUND -> s.movementCompound
    MovementType.ISOLATION -> s.movementIsolation
}

val MovementType.label: String
    @Composable
    @ReadOnlyComposable
    get() = label(LocalStrings.current)

fun ExperienceLevel.label(s: AppStrings): String = when (this) {
    ExperienceLevel.BEGINNER -> s.levelBeginner
    ExperienceLevel.INTERMEDIATE -> s.levelIntermediate
    ExperienceLevel.ADVANCED -> s.levelAdvanced
}

val ExperienceLevel.label: String
    @Composable
    @ReadOnlyComposable
    get() = label(LocalStrings.current)

fun Exercise.localizedMuscleSubtitle(s: AppStrings): String {
    val primary = primaryMuscle.label(s)
    if (subMuscle.isBlank()) return primary
    val sub = s.subMuscleLabel(subMuscle)
    if (isCustomExercise && primaryMuscle == MuscleGroup.FULL_BODY) {
        return sub
    }
    return if (!sub.equals(primary, ignoreCase = true)) "$primary · $sub" else primary
}

val Exercise.localizedMuscleSubtitle: String
    @Composable
    @ReadOnlyComposable
    get() = localizedMuscleSubtitle(LocalStrings.current)

fun Exercise.localizedEquipmentDetail(s: AppStrings): String {
    if (equipmentDetail.isNotBlank()) {
        return s.equipmentDetailLabel(equipmentDetail)
    }
    return equipment.label(s)
}

val Exercise.localizedEquipmentDetail: String
    @Composable
    @ReadOnlyComposable
    get() = localizedEquipmentDetail(LocalStrings.current)

fun Exercise.localizedSecondaryMuscles(s: AppStrings): String {
    if (isCustomExercise) {
        val combined = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        secondaryMuscles.forEach { m ->
            val label = m.label(s)
            if (seen.add(label.lowercase())) combined += label
        }
        if (secondaryMuscleDetails.isNotBlank()) {
            secondaryMuscleDetails.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { detail ->
                    val label = s.secondaryMuscleDetailLabel(detail)
                    if (seen.add(label.lowercase())) combined += label
                }
        }
        return if (combined.isNotEmpty()) combined.joinToString(", ") else s.stabilizerMusclesDefault
    }
    if (secondaryMuscleDetails.isNotBlank()) {
        return secondaryMuscleDetails.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(", ") { s.secondaryMuscleDetailLabel(it) }
    }
    if (secondaryMuscles.isNotEmpty()) {
        return secondaryMuscles.joinToString(", ") { it.label(s) }
    }
    return s.stabilizerMusclesDefault
}

val Exercise.localizedSecondaryMuscles: String
    @Composable
    @ReadOnlyComposable
    get() = localizedSecondaryMuscles(LocalStrings.current)

fun SetType.label(s: AppStrings): String = when (this) {
    SetType.WARMUP -> s.setTypeWarmup
    SetType.NORMAL -> s.setTypeNormal
    SetType.DROP -> s.setTypeDrop
    SetType.FAILURE -> s.setTypeFailure
}

val SetType.label: String
    @Composable
    @ReadOnlyComposable
    get() = label(LocalStrings.current)

fun BackupFrequency.label(s: AppStrings): String = when (this) {
    BackupFrequency.DAILY -> s.backupFrequencyDaily
    BackupFrequency.WEEKLY -> s.backupFrequencyWeekly
    BackupFrequency.MONTHLY -> s.backupFrequencyMonthly
}

val BackupFrequency.label: String
    @Composable
    @ReadOnlyComposable
    get() = label(LocalStrings.current)

/**
 * Returns the localized implement tag (`"1 DB"`, `"2 KB"`, etc.) when the exercise supports
 * multiple implements, or `null` for non-multi-implement equipment.
 */
fun formatPrImplementTag(
    equipment: Equipment?,
    implementCount: Int,
    strings: AppStrings,
    fallbackExerciseName: String = ""
): String? {
    val safeImpl = implementCount.coerceIn(1, 2)
    val resolvedEquipment = equipment ?: if (safeImpl > 1) {
        if (fallbackExerciseName.contains("kettlebell", ignoreCase = true)) {
            Equipment.KETTLEBELL
        } else {
            Equipment.DUMBBELL
        }
    } else {
        null
    }
    if (resolvedEquipment?.allowsMultipleImplements != true) return null
    return strings.implementCountChip(safeImpl, resolvedEquipment == Equipment.KETTLEBELL)
}

fun formatPrImplementSuffix(
    equipment: Equipment?,
    implementCount: Int,
    strings: AppStrings,
    fallbackExerciseName: String = ""
): String {
    val tag = formatPrImplementTag(equipment, implementCount, strings, fallbackExerciseName) ?: return ""
    return " ($tag)"
}
