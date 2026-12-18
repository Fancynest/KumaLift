package com.bearbones.kumalift.domain.model

import com.bearbones.kumalift.core.util.OneRepMaxCalculator
import com.bearbones.kumalift.core.util.UnitConverters
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
sealed class ProgressionAdvice {
    abstract val messageId: String
    abstract val messageEn: String
    abstract val suggestedWeightKg: Double?
    abstract val targetReps: Int?
    abstract val previousE1RmKg: Double?
    abstract val projectedE1RmKg: Double?

    @Serializable
    data class IncreaseWeight(
        val deltaKg: Double,
        override val suggestedWeightKg: Double,
        override val targetReps: Int,
        val details: String,
        val detailsId: String = details,
        override val previousE1RmKg: Double? = null,
        override val projectedE1RmKg: Double? = null,
        override val messageId: String = "Siap naik beban! Tambah +$deltaKg kg (target repetisi tercapai di sesi sebelumnya)",
        override val messageEn: String = "Progression ready! Add +$deltaKg kg (target reps reached in previous session)"
    ) : ProgressionAdvice()

    @Serializable
    data class IncreaseReps(
        override val targetReps: Int,
        override val suggestedWeightKg: Double,
        val details: String,
        val detailsId: String = details,
        override val previousE1RmKg: Double? = null,
        override val projectedE1RmKg: Double? = null,
        override val messageId: String = "Pertahankan beban $suggestedWeightKg kg, fokus tambah repetisi (target: $targetReps rep)",
        override val messageEn: String = "Maintain $suggestedWeightKg kg, aim for target $targetReps reps"
    ) : ProgressionAdvice()

    @Serializable
    data class MaintainOrConsolidate(
        override val suggestedWeightKg: Double,
        override val targetReps: Int? = null,
        val details: String,
        val detailsId: String = details,
        override val previousE1RmKg: Double? = null,
        override val projectedE1RmKg: Double? = null,
        override val messageId: String = "Konsolidasi beban $suggestedWeightKg kg. Prioritaskan teknik dan kontrol gerakan",
        override val messageEn: String = "Consolidate at $suggestedWeightKg kg. Prioritize form and tempo control"
    ) : ProgressionAdvice()

    @Serializable
    data class Deload(
        override val suggestedWeightKg: Double,
        override val targetReps: Int? = null,
        val details: String,
        val detailsId: String = details,
        override val previousE1RmKg: Double? = null,
        override val projectedE1RmKg: Double? = null,
        override val messageId: String = "Saran deload: kurangi beban ke $suggestedWeightKg kg untuk memulihkan kelelahan sistemik",
        override val messageEn: String = "Deload recommended: reduce load to $suggestedWeightKg kg to recover systemic fatigue"
    ) : ProgressionAdvice()

    @Serializable
    data class Baseline(
        override val suggestedWeightKg: Double,
        override val targetReps: Int? = null,
        override val previousE1RmKg: Double? = null,
        override val projectedE1RmKg: Double? = null,
        override val messageId: String = "Sesi awal. Catat repetisi dan beban untuk membangun baseline progresi",
        override val messageEn: String = "Initial session. Log sets to build your progressive overload baseline"
    ) : ProgressionAdvice()
}

object ProgressionAdvisor {

    private fun formatUnitWeight(weightKg: Double, weightUnit: WeightUnit): String {
        val disp = UnitConverters.toDisplayWeight(weightKg, weightUnit)
        val rounded = ((disp * 100.0).roundToInt() / 100.0)
        val text = if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
        val unitLabel = if (weightUnit == WeightUnit.LB) "lb" else "kg"
        return "$text $unitLabel"
    }

    /**
     * Analyzes performance of previous session and provides actionable progressive overload advice,
     * incorporating RPE auto-regulation and estimated 1RM projections.
     */
    fun advise(
        exercise: Exercise,
        previousSets: List<SetLog>,
        currentWeightKg: Double,
        trainingGoal: TrainingGoal = TrainingGoal.HYPERTROPHY,
        oneRmFormula: OneRepMaxFormula = OneRepMaxFormula.EPLEY,
        maxRepsForEstimate: Int? = null,
        weightUnit: WeightUnit = WeightUnit.KG,
        experienceLevel: ExperienceLevel = ExperienceLevel.INTERMEDIATE
    ): ProgressionAdvice {
        val completedRepsSets = previousSets.filter {
            it.isCompleted && it.setType != SetType.WARMUP && !it.isTimedSet && (it.reps ?: 0) > 0
        }
        if (exercise.isIsometricTimed() || completedRepsSets.isEmpty()) {
            val nonBodyweightFloor = if (experienceLevel == ExperienceLevel.BEGINNER) 10.0 else 20.0
            val minBaseline = if (exercise.equipment == Equipment.BODYWEIGHT || exercise.isIsometricTimed()) 0.0 else nonBodyweightFloor
            val baselineFloor = if (exercise.isIsometricTimed()) 0.0 else minBaseline
            return ProgressionAdvice.Baseline(suggestedWeightKg = currentWeightKg.coerceAtLeast(baselineFloor))
        }

        val repRange = when (trainingGoal) {
            TrainingGoal.STRENGTH -> if (exercise.movementType == MovementType.COMPOUND) 3..5 else 6..8
            TrainingGoal.HYPERTROPHY -> if (exercise.movementType == MovementType.COMPOUND) 6..10 else 8..12
            TrainingGoal.ENDURANCE -> if (exercise.movementType == MovementType.COMPOUND) 12..15 else 15..20
            TrainingGoal.FAT_LOSS, TrainingGoal.GENERAL -> if (exercise.movementType == MovementType.COMPOUND) 8..12 else 10..15
        }
        val lowerRep = repRange.first
        val upperRep = repRange.last

        val minReps = completedRepsSets.minOf { it.reps ?: 0 }
        val avgReps = completedRepsSets.mapNotNull { it.reps }.average()
        val lastWeight = completedRepsSets.maxOfOrNull { it.weightKg }?.takeIf { it > 0.0 } ?: currentWeightKg

        // RPE tracking & auto-regulation
        val rpeLoggedSets = completedRepsSets.mapNotNull { it.rpe }
        val avgRpe = if (rpeLoggedSets.isNotEmpty()) rpeLoggedSets.average() else null

        val maxRepsForE1Rm = maxRepsForEstimate ?: maxOf(10, upperRep)

        // 1RM calculations
        val bestPreviousSet = completedRepsSets.maxByOrNull {
            OneRepMaxCalculator.calculate(it.weightKg, it.reps ?: 0, oneRmFormula, maxReps = maxRepsForE1Rm)
        }
        val previousE1Rm = bestPreviousSet?.let { best ->
            val bestReps = best.reps ?: 0
            if (best.weightKg > 0.0 && bestReps > 0) {
                val raw = OneRepMaxCalculator.calculate(
                    best.weightKg,
                    bestReps,
                    oneRmFormula,
                    maxReps = maxRepsForE1Rm
                )
                if (raw.isFinite() && raw > 0.0) (raw * 10.0).roundToInt() / 10.0 else null
            } else null
        }

        // Standard increments based on movement & muscle
        val baseIncrement = when {
            exercise.movementType == MovementType.COMPOUND &&
                    (exercise.primaryMuscle == MuscleGroup.LEGS || exercise.primaryMuscle == MuscleGroup.BACK) -> 5.0
            exercise.movementType == MovementType.COMPOUND -> 2.5
            else -> exercise.defaultIncrementKg.takeIf { it > 0.0 } ?: 1.25
        }

        // Case 1: Excessive fatigue / failure with high RPE -> Recommend Deload or Load Reduction
        val deloadRpeThreshold = if (experienceLevel == ExperienceLevel.ADVANCED) 9.5 else 9.8
        if (avgRpe != null && avgRpe >= deloadRpeThreshold && minReps < lowerRep) {
            val deloadWeight = (((lastWeight * 0.90) * 2.0).roundToInt() / 2.0).coerceAtLeast(0.0)
            val deloadDisp = formatUnitWeight(deloadWeight, weightUnit)
            return ProgressionAdvice.Deload(
                suggestedWeightKg = deloadWeight,
                targetReps = lowerRep,
                details = "High fatigue (RPE ${((avgRpe * 10).roundToInt() / 10.0)}, min $minReps reps). -10% load recommended",
                detailsId = "Kelelahan tinggi (RPE ${((avgRpe * 10).roundToInt() / 10.0)}, min $minReps rep). Rekomendasi -10% beban",
                previousE1RmKg = previousE1Rm,
                projectedE1RmKg = OneRepMaxCalculator.calculateEstimated1Rm(deloadWeight, lowerRep, oneRmFormula, maxReps = maxRepsForE1Rm),
                messageId = "Saran deload: kurangi beban ke $deloadDisp untuk memulihkan kelelahan sistemik",
                messageEn = "Deload recommended: reduce load to $deloadDisp to recover systemic fatigue"
            )
        }

        // Case 2: Target Rep Upper Limit Reached -> Ready for Weight Increase (Double Progression milestone!)
        if (minReps >= upperRep || avgReps >= upperRep) {
            val easyRpeCeiling = when (experienceLevel) {
                ExperienceLevel.BEGINNER, ExperienceLevel.INTERMEDIATE -> 7.0
                ExperienceLevel.ADVANCED -> 6.0
            }
            val deltaKg = if (avgRpe != null && avgRpe <= easyRpeCeiling && exercise.movementType == MovementType.COMPOUND) {
                baseIncrement * 1.5
            } else {
                baseIncrement
            }
            val newWeight = lastWeight + deltaKg
            val projectedE1Rm = OneRepMaxCalculator.calculateEstimated1Rm(newWeight, lowerRep, oneRmFormula, maxReps = maxRepsForE1Rm)
            val deltaDisp = formatUnitWeight(deltaKg, weightUnit)
            val lastDisp = formatUnitWeight(lastWeight, weightUnit)
            val rpeNote = if (avgRpe != null) " (RPE ${((avgRpe * 10).roundToInt() / 10.0)})" else ""
            val hitRangeEn = if (minReps >= upperRep) {
                if (minReps == upperRep) "$upperRep reps" else "$minReps+ reps (target $upperRep)"
            } else {
                "$minReps-$upperRep reps"
            }
            val hitRangeId = if (minReps >= upperRep) {
                if (minReps == upperRep) "$upperRep rep" else "$minReps+ rep (target $upperRep)"
            } else {
                "$minReps-$upperRep rep"
            }
            return ProgressionAdvice.IncreaseWeight(
                deltaKg = deltaKg,
                suggestedWeightKg = newWeight,
                targetReps = lowerRep,
                details = "Hit $hitRangeEn at $lastDisp$rpeNote",
                detailsId = "Tercapai $hitRangeId pada $lastDisp$rpeNote",
                previousE1RmKg = previousE1Rm,
                projectedE1RmKg = projectedE1Rm,
                messageId = "Siap naik beban! Tambah +$deltaDisp (target repetisi tercapai di sesi sebelumnya)",
                messageEn = "Progression ready! Add +$deltaDisp (target reps reached in previous session)"
            )
        }

        // Case 3: Inside Target Rep Range -> Progress Reps
        val lastDisp = formatUnitWeight(lastWeight, weightUnit)
        if (minReps >= lowerRep) {
            if (avgRpe != null && avgRpe >= 9.5) {
                return ProgressionAdvice.MaintainOrConsolidate(
                    suggestedWeightKg = lastWeight,
                    targetReps = minReps,
                    details = "Working in range ($minReps reps) at near-limit RPE ${((avgRpe * 10).roundToInt() / 10.0)}. Consolidate form before adding reps",
                    detailsId = "Masuk rentang ($minReps rep) dengan RPE batas ${((avgRpe * 10).roundToInt() / 10.0)}. Konsolidasi teknik sebelum tambah rep",
                    previousE1RmKg = previousE1Rm,
                    projectedE1RmKg = previousE1Rm,
                    messageId = "Konsolidasi beban $lastDisp. Prioritaskan teknik dan kontrol gerakan",
                    messageEn = "Consolidate at $lastDisp. Prioritize form and tempo control"
                )
            }

            val nextTargetRep = (avgReps + 1.0).roundToInt().coerceIn(lowerRep, upperRep)
            val projectedRaw = OneRepMaxCalculator.calculate(
                lastWeight,
                nextTargetRep,
                oneRmFormula,
                maxReps = maxRepsForE1Rm
            )
            val projectedE1Rm = if (projectedRaw.isFinite() && projectedRaw > 0.0) {
                val rounded = (projectedRaw * 10.0).roundToInt() / 10.0
                if (previousE1Rm != null) maxOf(rounded, previousE1Rm) else rounded
            } else {
                previousE1Rm
            }
            return ProgressionAdvice.IncreaseReps(
                targetReps = nextTargetRep,
                suggestedWeightKg = lastWeight,
                details = "Averaged ${((avgReps * 10).roundToInt() / 10.0)} reps. Next step: target $nextTargetRep reps before increasing weight",
                detailsId = "Rata-rata ${((avgReps * 10).roundToInt() / 10.0)} rep. Target berikutnya: $nextTargetRep rep sebelum menaikkan beban",
                previousE1RmKg = previousE1Rm,
                projectedE1RmKg = projectedE1Rm,
                messageId = "Pertahankan beban $lastDisp, fokus tambah repetisi (target: $nextTargetRep rep)",
                messageEn = "Maintain $lastDisp, aim for target $nextTargetRep reps"
            )
        }

        // Case 4: Below lower rep target
        return ProgressionAdvice.MaintainOrConsolidate(
            suggestedWeightKg = lastWeight,
            targetReps = lowerRep,
            details = "Completed $minReps reps (target: $lowerRep-$upperRep). Maintain load, focus on execution",
            detailsId = "Selesai $minReps rep (target: $lowerRep-$upperRep). Pertahankan beban, fokus pada eksekusi",
            previousE1RmKg = previousE1Rm,
            projectedE1RmKg = previousE1Rm,
            messageId = "Konsolidasi beban $lastDisp. Prioritaskan teknik dan kontrol gerakan",
            messageEn = "Consolidate at $lastDisp. Prioritize form and tempo control"
        )
    }
}
