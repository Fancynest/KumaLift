package com.bearbones.kumalift.data.repository

import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.health.HealthSyncManager
import com.bearbones.kumalift.core.smartwatch.SmartwatchCompanionManager
import com.bearbones.kumalift.domain.model.WorkoutHealthRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.bearbones.kumalift.core.util.IdGenerator
import com.bearbones.kumalift.core.util.OneRepMaxCalculator
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import com.bearbones.kumalift.data.local.SeedData
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.DateFormatPreference
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.EquipmentSettings
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExerciseLoggingType
import com.bearbones.kumalift.domain.model.LoggingSettings
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.PersonalRecord
import com.bearbones.kumalift.domain.model.PrMetricType
import com.bearbones.kumalift.domain.model.PrefillSource
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.ScheduleStatus
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.WorkoutExercise
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ExerciseRepository(
    initialExercises: List<Exercise> = SeedData.defaultExercises,
    private val databaseRepo: KumaDatabaseRepository? = null,
    private val onSaveCustom: ((List<Exercise>) -> Unit)? = null
) {
    private val baseExercises = initialExercises.filterNot { it.id.startsWith("custom_") }
    private val _exercises = MutableStateFlow(applyPersistedNotes(initialExercises))
    val exercises: StateFlow<List<Exercise>> = _exercises.asStateFlow()

    private fun applyPersistedNotes(list: List<Exercise>): List<Exercise> {
        val db = databaseRepo ?: return list
        val notes = db.getAllExerciseNotes()
        if (notes.isEmpty()) return list
        return list.map { ex ->
            val saved = notes[ex.id]
            if (saved != null) ex.copy(pinnedNote = saved) else ex
        }
    }

    fun reloadFromDatabase() {
        val db = databaseRepo ?: return
        val custom = db.getAllCustomExercises()
        _exercises.value = applyPersistedNotes(custom + baseExercises)
    }

    fun getExerciseById(id: String): Exercise? {
        return _exercises.value.find { it.id == id }
    }

    fun searchExercises(
        query: String = "",
        muscleGroup: MuscleGroup? = null,
        equipment: Equipment? = null
    ): List<Exercise> {
        val cleanQuery = query.trim().lowercase()
        val queryTokens = cleanQuery.split(Regex("[\\s\\-_]+")).filter { it.isNotBlank() }
        return _exercises.value.filter { exercise ->
            val nameLower = exercise.name.lowercase()
            val equipLower = exercise.equipment.name.lowercase().replace('_', ' ')
            val equipDetailLower = exercise.equipmentDetail.lowercase()
            val subMuscleLower = exercise.subMuscle.lowercase()
            val secDetailsLower = exercise.secondaryMuscleDetails.lowercase()
            val descLower = exercise.description.lowercase()
            val matchesQuery = cleanQuery.isBlank() ||
                nameLower.contains(cleanQuery) ||
                subMuscleLower.contains(cleanQuery) ||
                secDetailsLower.contains(cleanQuery) ||
                descLower.contains(cleanQuery) ||
                (queryTokens.isNotEmpty() && queryTokens.all { token ->
                    nameLower.contains(token) ||
                        equipLower.contains(token) ||
                        equipDetailLower.contains(token) ||
                        subMuscleLower.contains(token) ||
                        secDetailsLower.contains(token)
                })
            val matchesMuscle = muscleGroup == null || muscleGroup == MuscleGroup.FULL_BODY ||
                    exercise.primaryMuscle == muscleGroup || exercise.secondaryMuscles.contains(muscleGroup)
            val matchesEquipment = equipment == null || exercise.equipment == equipment
            matchesQuery && matchesMuscle && matchesEquipment
        }
    }

    fun addCustomExercise(
        name: String,
        primaryMuscle: MuscleGroup,
        equipment: Equipment,
        secondaryMuscles: List<MuscleGroup> = emptyList(),
        movementType: MovementType = MovementType.COMPOUND,
        isIsometric: Boolean = false,
        loggingType: ExerciseLoggingType = if (isIsometric) ExerciseLoggingType.TIME else ExerciseLoggingType.REPS,
        subMuscle: String = "",
        secondaryMuscleDetails: String = "",
        equipmentDetail: String = "",
        description: String = "",
        instructionSteps: List<String> = emptyList(),
        mediaPath: String? = null
    ): Exercise {
        val cleanId = IdGenerator.customExerciseId(name)
        val isTime = loggingType == ExerciseLoggingType.TIME
        val cleanMedia = mediaPath?.trim()?.takeIf { it.isNotBlank() }
        val newEx = Exercise(
            id = cleanId,
            name = name.trim(),
            primaryMuscle = primaryMuscle,
            subMuscle = subMuscle.trim(),
            secondaryMuscles = secondaryMuscles,
            secondaryMuscleDetails = secondaryMuscleDetails.trim(),
            equipment = equipment,
            equipmentDetail = equipmentDetail.trim(),
            movementType = movementType,
            description = description.trim(),
            instructionSteps = instructionSteps.map { it.trim() }.filter { it.isNotBlank() },
            defaultIncrementKg = 2.5,
            gifUrl = cleanMedia,
            thumbnailUrl = cleanMedia,
            loggingType = loggingType,
            isIsometric = isTime
        )
        // Prepend to top of list so the user immediately sees the new exercise in the catalog
        _exercises.update { current ->
            listOf(newEx) + current
        }

        // T5: Side effects run strictly outside StateFlow.update
        val customOnly = _exercises.value.filter { it.id.startsWith("custom_") }
        databaseRepo?.saveCustomExercise(newEx)
        onSaveCustom?.invoke(customOnly)
        return newEx
    }

    /**
     * Updates a custom exercise definition without rewriting already-logged set history.
     */
    fun updateCustomExercise(
        exerciseId: String,
        name: String,
        primaryMuscle: MuscleGroup,
        equipment: Equipment,
        secondaryMuscles: List<MuscleGroup> = emptyList(),
        movementType: MovementType = MovementType.COMPOUND,
        loggingType: ExerciseLoggingType = ExerciseLoggingType.REPS,
        subMuscle: String = "",
        secondaryMuscleDetails: String = "",
        equipmentDetail: String = "",
        description: String = "",
        instructionSteps: List<String> = emptyList(),
        mediaPath: String? = null
    ): Exercise? {
        if (!exerciseId.startsWith("custom_")) return null
        val existing = _exercises.value.find { it.id == exerciseId } ?: return null
        val isTime = loggingType == ExerciseLoggingType.TIME
        val cleanMedia = mediaPath?.trim()?.takeIf { it.isNotBlank() }
        val updated = existing.copy(
            name = name.trim().ifBlank { existing.name },
            primaryMuscle = primaryMuscle,
            subMuscle = subMuscle.trim(),
            secondaryMuscles = secondaryMuscles,
            secondaryMuscleDetails = secondaryMuscleDetails.trim(),
            equipment = equipment,
            equipmentDetail = equipmentDetail.trim(),
            movementType = movementType,
            description = description.trim(),
            instructionSteps = instructionSteps.map { it.trim() }.filter { it.isNotBlank() },
            gifUrl = cleanMedia,
            thumbnailUrl = cleanMedia,
            loggingType = loggingType,
            isIsometric = isTime
        )
        _exercises.update { list ->
            list.map { ex -> if (ex.id == exerciseId) updated else ex }
        }
        val customOnly = _exercises.value.filter { it.id.startsWith("custom_") }
        databaseRepo?.saveCustomExercise(updated)
        onSaveCustom?.invoke(customOnly)
        return updated
    }

    /**
     * Deletes a user-created custom exercise from the Personal Exercise Library.
     * Built-in dataset exercises cannot be deleted.
     */
    fun deleteCustomExercise(exerciseId: String): Exercise? {
        if (!exerciseId.startsWith("custom_")) return null
        val existing = _exercises.value.find { it.id == exerciseId } ?: return null
        _exercises.update { list -> list.filterNot { it.id == exerciseId } }
        databaseRepo?.deleteCustomExercise(exerciseId)
        com.bearbones.kumalift.core.media.PlatformExerciseMediaStorage.deleteMediaFile(existing.gifUrl)
        onSaveCustom?.invoke(_exercises.value.filter { it.id.startsWith("custom_") })
        return existing
    }

    fun updatePinnedNote(exerciseId: String, note: String) {
        _exercises.update { list ->
            list.map { ex ->
                if (ex.id == exerciseId) ex.copy(pinnedNote = note) else ex
            }
        }
        databaseRepo?.saveExercisePinnedNote(exerciseId, note)
        val updated = _exercises.value.find { it.id == exerciseId }
        if (updated != null && updated.id.startsWith("custom_")) {
            databaseRepo?.saveCustomExercise(updated)
            onSaveCustom?.invoke(_exercises.value.filter { it.id.startsWith("custom_") })
        }
    }
}

class RoutineRepository(
    initialRoutines: List<RoutineBlueprint> = emptyList(),
    private val databaseRepo: KumaDatabaseRepository? = null,
    private val onSave: ((List<RoutineBlueprint>) -> Unit)? = null
) {
    private val _routines = MutableStateFlow(initialRoutines)
    val routines: StateFlow<List<RoutineBlueprint>> = _routines.asStateFlow()

    fun reloadFromDatabase(exerciseLookup: (String) -> Exercise?) {
        val db = databaseRepo ?: return
        val loaded = db.getAllCustomRoutines(exerciseLookup)
            .filterNot { it.id.startsWith("rt_") }
        _routines.value = loaded
    }

    fun getRoutineById(id: String): RoutineBlueprint? {
        return _routines.value.find { it.id == id }
    }

    fun addRoutine(routine: RoutineBlueprint) {
        val routineWithId = if (routine.id.isBlank()) {
            routine.copy(id = IdGenerator.routineId(routine.title))
        } else routine

        _routines.update { current ->
            listOf(routineWithId) + current
        }

        // T5: Side effects run strictly outside StateFlow.update
        databaseRepo?.saveCustomRoutine(routineWithId)
        onSave?.invoke(_routines.value)
    }

    fun updateRoutine(routine: RoutineBlueprint) {
        _routines.update { current ->
            current.map { if (it.id == routine.id) routine else it }
        }
        databaseRepo?.saveCustomRoutine(routine)
        onSave?.invoke(_routines.value)
    }

    fun deleteRoutine(routineId: String) {
        _routines.update { current ->
            current.filterNot { it.id == routineId }
        }

        // T5: Side effects run strictly outside StateFlow.update
        databaseRepo?.deleteCustomRoutine(routineId)
        onSave?.invoke(_routines.value)
    }

    fun deleteRoutinesForProgram(programId: String) {
        _routines.update { current ->
            current.filterNot { it.programId == programId }
        }
        databaseRepo?.deleteCustomRoutinesForProgram(programId)
        onSave?.invoke(_routines.value)
    }

    fun getRoutinesForProgram(programId: String): List<RoutineBlueprint> {
        return _routines.value.filter { it.programId == programId }
    }
}

class PersonalRecordRepository(
    initialPrs: List<PersonalRecord> = emptyList(),
    private val databaseRepo: KumaDatabaseRepository? = null,
    private val calculationSettingsProvider: () -> CalculationSettings = { CalculationSettings() },
    private val dateFormatProvider: () -> DateFormatPreference = { DateFormatPreference.SYSTEM },
    private val languageProvider: () -> com.bearbones.kumalift.domain.model.AppLanguage = {
        com.bearbones.kumalift.domain.model.AppLanguage.SYSTEM
    },
    private val bodyweightKgProvider: () -> Double? = { null }
) {
    private val _prs = MutableStateFlow(
        sanitizeInitialPrs(initialPrs, calculationSettingsProvider(), databaseRepo)
    )
    val personalRecords: StateFlow<List<PersonalRecord>> = _prs.asStateFlow()

    fun reloadFromDatabase() {
        val db = databaseRepo ?: return
        _prs.value = sanitizeInitialPrs(
            db.getAllPersonalRecords(dateFormatProvider(), languageProvider()),
            calculationSettingsProvider(),
            db
        )
    }

    companion object {
        fun sanitizeInitialPrs(
            prs: List<PersonalRecord>,
            calcSettings: CalculationSettings,
            databaseRepo: KumaDatabaseRepository?
        ): List<PersonalRecord> {
            if (calcSettings.repRangePrs) return prs
            val grouped = prs.groupBy { it.exerciseId }
            val sanitized = mutableListOf<PersonalRecord>()
            for ((exerciseId, list) in grouped) {
                val timedBestList = list
                    .filter { it.isTimedPr || PersonalRecord.isTimedPrTier(it.prTier) }
                    .groupBy { if (it.weightKg > 0.0) it.implementCount.coerceIn(1, 2) else 1 }
                    .values
                    .mapNotNull { bucket ->
                        bucket.maxWithOrNull(compareBy<PersonalRecord>({ it.durationSeconds ?: 0 }, { it.weightKg }))
                    }
                val bwBest = list.filter { it.isBodyweightRepsPr || it.prTier == "Max Reps PR" }
                    .maxByOrNull { it.reps }
                val weightedBestList = list
                    .filterNot {
                        it.isTimedPr || PersonalRecord.isTimedPrTier(it.prTier) || it.isBodyweightRepsPr || it.prTier == "Max Reps PR"
                    }
                    .groupBy { it.implementCount.coerceIn(1, 2) }
                    .values
                    .flatMap { bucket ->
                        val maxE1 = bucket.maxOf { it.estimated1RmKg }
                        val weightBest = bucket.maxWithOrNull(compareBy({ it.weightKg }, { it.reps }))
                            ?.let { wb -> if (maxE1 > wb.estimated1RmKg) wb.copy(estimated1RmKg = maxE1) else wb }
                        val setVolBest = bucket.filter { it.prTier == "Set Vol PR" }
                            .maxByOrNull { it.weightKg * it.implementCount.coerceIn(1, 2) * it.reps }
                        listOfNotNull(weightBest, setVolBest).distinct()
                    }
                val kept = (weightedBestList + listOfNotNull(bwBest) + timedBestList).distinct()
                sanitized.addAll(kept)
                if (kept.size != list.size) {
                    databaseRepo?.deletePersonalRecordsForExercise(exerciseId)
                    kept.forEach { databaseRepo?.savePersonalRecord(it) }
                }
            }
            return sanitized
        }
    }

    fun detectAndRecordPr(
        exercise: Exercise,
        weightKg: Double,
        reps: Int?,
        sourceSetId: String? = null,
        setType: SetType = SetType.NORMAL,
        durationSeconds: Int? = null,
        implementCount: Int = 1
    ): PersonalRecord? {
        // Exclude WARMUP and DROP sets from PR eligibility per spec
        if (setType == SetType.WARMUP || setType == SetType.DROP) return null
        if (!weightKg.isFinite() || weightKg < 0.0) return null

        val calcSettings = calculationSettingsProvider()
        val exercisePrs = _prs.value.filter { it.exerciseId == exercise.id }
        val effectiveImpl = com.bearbones.kumalift.core.util.VolumeCalculator.effectiveImplementCount(
            equipment = exercise.equipment,
            implementCount = implementCount
        )

        // 1. Timed / Isometric Hold PR ("Max Hold")
        if (durationSeconds != null && durationSeconds > 0) {
            val timedBucket = if (weightKg > 0.0) effectiveImpl else 1
            val bestTimed = exercisePrs
                .filter {
                    (it.isTimedPr || PersonalRecord.isTimedPrTier(it.prTier)) &&
                        (if (it.weightKg > 0.0) it.implementCount.coerceIn(1, 2) else 1) == timedBucket
                }
                .maxWithOrNull(compareBy<PersonalRecord>({ it.durationSeconds ?: 0 }, { it.weightKg }))
            val isDurationPr = bestTimed == null ||
                durationSeconds > (bestTimed.durationSeconds ?: 0) ||
                (durationSeconds == (bestTimed.durationSeconds ?: 0) && weightKg > bestTimed.weightKg)
            if (!isDurationPr) return null

            val now = currentEpochMillis()
            val newPr = PersonalRecord(
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                weightKg = weightKg,
                reps = 0,
                estimated1RmKg = 0.0,
                dateAchieved = formatDateEpoch(now, dateFormatProvider()),
                deltaWeightKg = 0.0,
                prTier = PersonalRecord.TIER_MAX_HOLD,
                dateAchievedEpochMs = now,
                sourceSetId = sourceSetId,
                durationSeconds = durationSeconds,
                implementCount = timedBucket
            )
            _prs.update { list ->
                list.filterNot {
                    it.exerciseId == exercise.id &&
                        (it.isTimedPr || PersonalRecord.isTimedPrTier(it.prTier)) &&
                        (if (it.weightKg > 0.0) it.implementCount.coerceIn(1, 2) else 1) == timedBucket
                } + newPr
            }
            if (bestTimed != null && bestTimed.sourceSetId != null) {
                databaseRepo?.deletePersonalRecordBySourceSet(bestTimed.sourceSetId)
            }
            databaseRepo?.savePersonalRecord(newPr)
            KumaLogger.i("PersonalRecord", "New Max Hold PR detected for ${exercise.name}: ${durationSeconds}s (${weightKg}kg)")
            return newPr
        }

        if (reps == null || reps <= 0) return null

        // 2. Bodyweight (0 kg added load) Max Reps PR
        if (weightKg == 0.0) {
            if (exercise.equipment != Equipment.BODYWEIGHT) return null
            val existingMaxRepsPr = exercisePrs
                .filter { it.isBodyweightRepsPr || it.prTier == "Max Reps PR" }
                .maxByOrNull { it.reps }
            val currentMaxBwReps = maxOf(
                existingMaxRepsPr?.reps ?: 0,
                if (exercise.currentPrWeightKg == 0.0) (exercise.currentPrReps ?: 0) else 0
            )
            if (reps <= currentMaxBwReps) return null

            val now = currentEpochMillis()
            val newPr = PersonalRecord(
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                weightKg = 0.0,
                reps = reps,
                estimated1RmKg = 0.0,
                dateAchieved = formatDateEpoch(now, dateFormatProvider()),
                deltaWeightKg = 0.0,
                prTier = "Max Reps PR",
                dateAchievedEpochMs = now,
                sourceSetId = sourceSetId
            )
            _prs.update { list ->
                list.filterNot { it.exerciseId == exercise.id && (it.isBodyweightRepsPr || it.prTier == "Max Reps PR") } + newPr
            }
            if (existingMaxRepsPr != null && existingMaxRepsPr.sourceSetId != null) {
                databaseRepo?.deletePersonalRecordBySourceSet(existingMaxRepsPr.sourceSetId)
            }
            databaseRepo?.savePersonalRecord(newPr)
            KumaLogger.i("PersonalRecord", "New Max Reps PR detected for ${exercise.name}: 0kg x $reps")
            return newPr
        }

        val e1rm = OneRepMaxCalculator.calculate(
            weightKg = weightKg,
            reps = reps,
            formula = calcSettings.oneRepMaxFormula,
            maxReps = calcSettings.maxRepsForEstimate
        )
        val setVolume = com.bearbones.kumalift.core.util.VolumeCalculator.effectiveSetVolumeKg(
            equipment = exercise.equipment,
            setWeightKg = weightKg,
            reps = reps,
            calcSettings = calcSettings,
            userBodyweightKg = bodyweightKgProvider(),
            implementCount = effectiveImpl
        )

        val hasWeightMetric = calcSettings.prMetrics.contains(PrMetricType.WEIGHT)
        val hasE1rmMetric = calcSettings.prMetrics.contains(PrMetricType.E1RM)
        val hasSetVolumeMetric = calcSettings.prMetrics.contains(PrMetricType.SET_VOLUME)

        val repsPrs = exercisePrs.filter {
            !it.isTimedPr && !PersonalRecord.isTimedPrTier(it.prTier) && !it.isBodyweightRepsPr && it.prTier != "Max Reps PR" &&
                it.implementCount.coerceIn(1, 2) == effectiveImpl
        }
        val staticBaselineWeight = if (effectiveImpl == 1) exercise.currentPrWeightKg?.takeIf { it > 0.0 } else null
        val staticBaselineReps = (exercise.currentPrReps ?: 1).coerceAtLeast(1)
        val currentMaxWeight = maxOf(repsPrs.maxOfOrNull { it.weightKg } ?: 0.0, staticBaselineWeight ?: 0.0)

        val baselineE1rm = if (staticBaselineWeight != null) {
            OneRepMaxCalculator.calculate(
                weightKg = staticBaselineWeight,
                reps = exercise.currentPrReps ?: reps,
                formula = calcSettings.oneRepMaxFormula,
                maxReps = calcSettings.maxRepsForEstimate
            )
        } else 0.0

        val currentMaxE1rm = maxOf(repsPrs.maxOfOrNull { it.estimated1RmKg } ?: 0.0, baselineE1rm)
        val currentMaxSetVolume = maxOf(
            repsPrs.maxOfOrNull {
                com.bearbones.kumalift.core.util.VolumeCalculator.effectiveSetVolumeKg(
                    equipment = exercise.equipment,
                    setWeightKg = it.weightKg,
                    reps = it.reps,
                    calcSettings = calcSettings,
                    userBodyweightKg = bodyweightKgProvider(),
                    implementCount = it.implementCount
                )
            } ?: 0.0,
            if (staticBaselineWeight != null) {
                staticBaselineWeight * staticBaselineReps
            } else 0.0
        )
        val currentRepMax = maxOf(
            repsPrs.filter { it.reps >= reps }.maxOfOrNull { it.weightKg } ?: 0.0,
            if (staticBaselineWeight != null && staticBaselineReps >= reps) staticBaselineWeight else 0.0
        )

        val hasAnyRecord = currentMaxWeight > 0.0 || currentMaxE1rm > 0.0 || currentMaxSetVolume > 0.0

        // Check each metric independently (no else-if short circuiting e1rm)
        val isWeightPr = hasWeightMetric && (weightKg > currentMaxWeight)
        val isE1rmPr = hasE1rmMetric && e1rm > 0.0 && (e1rm > currentMaxE1rm)
        val isSetVolumePr = hasSetVolumeMetric && setVolume > 0.0 && (setVolume > currentMaxSetVolume)
        val isRepRangePr = calcSettings.repRangePrs && (weightKg > currentRepMax)

        val canEstablishInitial = hasWeightMetric || (hasE1rmMetric && e1rm > 0.0) || (hasSetVolumeMetric && setVolume > 0.0) || calcSettings.repRangePrs
        val isPr = if (!hasAnyRecord) {
            canEstablishInitial // Initial completed normal set establishes the initial PR when eligible
        } else {
            isWeightPr || isE1rmPr || isSetVolumePr || isRepRangePr
        }

        if (isPr) {
            val delta = when {
                !hasAnyRecord -> 0.0
                isWeightPr -> (weightKg - currentMaxWeight).coerceAtLeast(0.0)
                isRepRangePr && currentRepMax > 0.0 -> (weightKg - currentRepMax).coerceAtLeast(0.0)
                else -> 0.0
            }
            val now = currentEpochMillis()
            val tier = when {
                calcSettings.repRangePrs && reps > 1 -> "${reps}RM PR"
                isWeightPr -> "1RM PR"
                isE1rmPr -> "e1RM PR"
                isSetVolumePr -> "Set Vol PR"
                else -> "e1RM PR"
            }
            val newPr = PersonalRecord(
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                weightKg = weightKg,
                reps = reps,
                estimated1RmKg = e1rm,
                dateAchieved = formatDateEpoch(now, dateFormatProvider()),
                deltaWeightKg = delta,
                prTier = tier,
                dateAchievedEpochMs = now,
                sourceSetId = sourceSetId,
                implementCount = effectiveImpl
            )

            val storedPr = if (calcSettings.repRangePrs) {
                newPr
            } else {
                val existingWeightPr = if (hasWeightMetric) {
                    repsPrs.filter { it.prTier != "Set Vol PR" }.maxByOrNull { it.weightKg }
                } else null
                when {
                    isWeightPr -> newPr.copy(
                        prTier = "1RM PR",
                        estimated1RmKg = maxOf(currentMaxE1rm, e1rm)
                    )
                    hasWeightMetric && existingWeightPr != null && existingWeightPr.weightKg > weightKg ->
                        existingWeightPr.copy(
                            prTier = "1RM PR",
                            estimated1RmKg = maxOf(existingWeightPr.estimated1RmKg, currentMaxE1rm, e1rm)
                        )
                    else -> newPr.copy(estimated1RmKg = maxOf(currentMaxE1rm, e1rm))
                }
            }

            val singleBestList = if (!calcSettings.repRangePrs) {
                val existingSetVolPr = repsPrs.firstOrNull { it.prTier == "Set Vol PR" }
                    ?: repsPrs.maxByOrNull {
                        com.bearbones.kumalift.core.util.VolumeCalculator.effectiveSetVolumeKg(
                            equipment = exercise.equipment,
                            setWeightKg = it.weightKg,
                            reps = it.reps,
                            calcSettings = calcSettings,
                            userBodyweightKg = bodyweightKgProvider(),
                            implementCount = it.implementCount
                        )
                    }?.copy(prTier = "Set Vol PR")
                val setVolPr = when {
                    !hasSetVolumeMetric -> null
                    isSetVolumePr -> newPr.copy(prTier = "Set Vol PR")
                    else -> existingSetVolPr
                }
                buildList {
                    add(storedPr)
                    if (setVolPr != null && setVolPr.sourceSetId != storedPr.sourceSetId) {
                        add(setVolPr)
                    }
                }
            } else emptyList()

            _prs.update { list ->
                if (calcSettings.repRangePrs) {
                    list.filterNot {
                        it.exerciseId == exercise.id &&
                            it.reps == reps &&
                            it.implementCount.coerceIn(1, 2) == effectiveImpl &&
                            !it.isBodyweightRepsPr && !it.isTimedPr && !PersonalRecord.isTimedPrTier(it.prTier)
                    } + storedPr
                } else {
                    val preservedOtherPrs = list.filter {
                        it.exerciseId == exercise.id && (
                            it.isBodyweightRepsPr ||
                                it.isTimedPr ||
                                PersonalRecord.isTimedPrTier(it.prTier) ||
                                it.implementCount.coerceIn(1, 2) != effectiveImpl
                            )
                    }
                    list.filterNot { it.exerciseId == exercise.id } + preservedOtherPrs + singleBestList
                }
            }

            // T5: Side effects run strictly outside StateFlow.update
            databaseRepo?.runInTransaction {
                val updatedForExercise = _prs.value.filter { it.exerciseId == exercise.id }
                databaseRepo.deletePersonalRecordsForExercise(exercise.id)
                updatedForExercise.forEach { databaseRepo.savePersonalRecord(it) }
            }
            KumaLogger.i("PersonalRecord", "New PR detected for ${exercise.name}: ${weightKg}kg x $reps ($tier)")
            return newPr
        }
        return null
    }

    fun recomputePersonalRecordsForExercise(
        exerciseId: String,
        allWorkouts: List<Workout>,
        calcSettings: CalculationSettings
    ) {
        val hasWeightMetric = calcSettings.prMetrics.contains(PrMetricType.WEIGHT)
        val hasE1rmMetric = calcSettings.prMetrics.contains(PrMetricType.E1RM)
        val hasSetVolumeMetric = calcSettings.prMetrics.contains(PrMetricType.SET_VOLUME)
        val sortedWorkouts = allWorkouts.sortedBy { it.startTimeEpochMs }

        val baselineExercise = sortedWorkouts.asSequence()
            .flatMap { it.exercises.asSequence() }
            .firstOrNull { it.exercise.id == exerciseId }
            ?.exercise
        val baselineWeight = baselineExercise?.currentPrWeightKg?.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
        val baselineReps = (baselineExercise?.currentPrReps ?: 1).coerceAtLeast(1)
        val baselineE1rm = if (baselineWeight > 0.0) {
            OneRepMaxCalculator.calculate(
                weightKg = baselineWeight,
                reps = baselineReps,
                formula = calcSettings.oneRepMaxFormula,
                maxReps = calcSettings.maxRepsForEstimate
            )
        } else 0.0
        val baselineSetVolume = if (baselineWeight > 0.0) baselineWeight * baselineReps else 0.0

        class WeightedPrBucketState(
            initialWeight: Double = 0.0,
            initialE1rm: Double = 0.0,
            initialSetVolume: Double = 0.0
        ) {
            val repMap = mutableMapOf<Int, PersonalRecord>()
            var bestWeightPr: PersonalRecord? = null
            var bestE1rmPr: PersonalRecord? = null
            var bestSetVolPr: PersonalRecord? = null
            var maxWeight = initialWeight
            var maxE1rm = initialE1rm
            var maxSetVolume = initialSetVolume
        }

        val weightedBuckets = mutableMapOf<Int, WeightedPrBucketState>()
        if (baselineWeight > 0.0) {
            weightedBuckets[1] = WeightedPrBucketState(baselineWeight, baselineE1rm, baselineSetVolume)
        }
        var bestMaxRepsPr: PersonalRecord? = null
        var maxBwReps = if (baselineExercise?.currentPrWeightKg == 0.0) (baselineExercise.currentPrReps ?: 0) else 0
        val timedByBucket = mutableMapOf<Int, PersonalRecord>()
        val maxDurationSecByBucket = mutableMapOf<Int, Int>()
        val maxDurationWeightByBucket = mutableMapOf<Int, Double>()

        for (workout in sortedWorkouts) {
            for (we in workout.exercises.filter { it.exercise.id == exerciseId }) {
                for (set in we.sets.filter { it.isCompleted }) {
                    if (set.setType == SetType.WARMUP || set.setType == SetType.DROP) continue
                    if (!set.weightKg.isFinite() || set.weightKg < 0.0) continue

                    val effectiveImpl = com.bearbones.kumalift.core.util.VolumeCalculator.effectiveImplementCount(
                        equipment = we.exercise.equipment,
                        implementCount = set.implementCount
                    )
                    val durSec = set.durationSeconds
                    if (durSec != null && durSec > 0) {
                        val timedBucket = if (set.weightKg > 0.0) effectiveImpl else 1
                        val curDur = maxDurationSecByBucket[timedBucket] ?: 0
                        val curW = maxDurationWeightByBucket[timedBucket] ?: -1.0
                        if (durSec > curDur || (durSec == curDur && set.weightKg > curW)) {
                            maxDurationSecByBucket[timedBucket] = durSec
                            maxDurationWeightByBucket[timedBucket] = set.weightKg
                            timedByBucket[timedBucket] = PersonalRecord(
                                exerciseId = exerciseId,
                                exerciseName = we.exercise.name,
                                weightKg = set.weightKg,
                                reps = 0,
                                estimated1RmKg = 0.0,
                                dateAchieved = formatDateEpoch(workout.startTimeEpochMs, dateFormatProvider()),
                                deltaWeightKg = 0.0,
                                prTier = PersonalRecord.TIER_MAX_HOLD,
                                dateAchievedEpochMs = workout.startTimeEpochMs,
                                sourceSetId = set.id,
                                durationSeconds = durSec,
                                implementCount = timedBucket
                            )
                        }
                        continue
                    }

                    val setReps = set.reps ?: continue
                    if (setReps <= 0) continue

                    if (set.weightKg == 0.0) {
                        if (we.exercise.equipment == Equipment.BODYWEIGHT && setReps > maxBwReps) {
                            maxBwReps = setReps
                            bestMaxRepsPr = PersonalRecord(
                                exerciseId = exerciseId,
                                exerciseName = we.exercise.name,
                                weightKg = 0.0,
                                reps = setReps,
                                estimated1RmKg = 0.0,
                                dateAchieved = formatDateEpoch(workout.startTimeEpochMs, dateFormatProvider()),
                                deltaWeightKg = 0.0,
                                prTier = "Max Reps PR",
                                dateAchievedEpochMs = workout.startTimeEpochMs,
                                sourceSetId = set.id
                            )
                        }
                        continue
                    }

                    val state = weightedBuckets.getOrPut(effectiveImpl) {
                        if (effectiveImpl == 1 && baselineWeight > 0.0) {
                            WeightedPrBucketState(baselineWeight, baselineE1rm, baselineSetVolume)
                        } else {
                            WeightedPrBucketState()
                        }
                    }
                    val e1rm = OneRepMaxCalculator.calculate(
                        weightKg = set.weightKg,
                        reps = setReps,
                        formula = calcSettings.oneRepMaxFormula,
                        maxReps = calcSettings.maxRepsForEstimate
                    )
                    val setVolume = com.bearbones.kumalift.core.util.VolumeCalculator.effectiveSetVolumeKg(
                        set = set,
                        equipment = we.exercise.equipment,
                        calcSettings = calcSettings,
                        userBodyweightKg = bodyweightKgProvider()
                    )

                    val isWeightPr = hasWeightMetric && (set.weightKg > state.maxWeight)
                    val isE1rmPr = hasE1rmMetric && e1rm > 0.0 && (e1rm > state.maxE1rm)
                    val isSetVolumePr = hasSetVolumeMetric && setVolume > 0.0 && (setVolume > state.maxSetVolume)
                    val repHistoryWeight = state.repMap.filterKeys { it >= setReps }.values.maxOfOrNull { it.weightKg } ?: 0.0
                    val prevRepWeight = maxOf(
                        repHistoryWeight,
                        if (effectiveImpl == 1 && baselineWeight > 0.0 && baselineReps >= setReps) baselineWeight else 0.0
                    )
                    val isRepRangePr = calcSettings.repRangePrs && (set.weightKg > prevRepWeight)

                    val basePr = PersonalRecord(
                        exerciseId = exerciseId,
                        exerciseName = we.exercise.name,
                        weightKg = set.weightKg,
                        reps = setReps,
                        estimated1RmKg = e1rm,
                        dateAchieved = formatDateEpoch(workout.startTimeEpochMs, dateFormatProvider()),
                        deltaWeightKg = 0.0,
                        prTier = "1RM PR",
                        dateAchievedEpochMs = workout.startTimeEpochMs,
                        sourceSetId = set.id,
                        implementCount = effectiveImpl
                    )

                    if (isWeightPr) {
                        val weightDelta = if (state.maxWeight > 0.0) (set.weightKg - state.maxWeight).coerceAtLeast(0.0) else 0.0
                        state.maxWeight = set.weightKg
                        state.bestWeightPr = basePr.copy(
                            deltaWeightKg = weightDelta,
                            prTier = if (calcSettings.repRangePrs && setReps > 1) "${setReps}RM PR" else "1RM PR"
                        )
                    }
                    if (isE1rmPr) {
                        state.maxE1rm = e1rm
                        state.bestE1rmPr = basePr.copy(prTier = "e1RM PR")
                    }
                    if (isSetVolumePr) {
                        state.maxSetVolume = setVolume
                        state.bestSetVolPr = basePr.copy(prTier = "Set Vol PR")
                    }
                    if (calcSettings.repRangePrs && isRepRangePr) {
                        val repDelta = if (prevRepWeight > 0.0) (set.weightKg - prevRepWeight).coerceAtLeast(0.0) else 0.0
                        val repTier = when {
                            setReps > 1 -> "${setReps}RM PR"
                            hasWeightMetric -> "1RM PR"
                            hasE1rmMetric -> "e1RM PR"
                            else -> "Set Vol PR"
                        }
                        state.repMap[setReps] = basePr.copy(deltaWeightKg = repDelta, prTier = repTier)
                    }
                }
            }
        }

        val restoredPrs = buildList {
            for (implKey in weightedBuckets.keys.sorted()) {
                val state = weightedBuckets[implKey] ?: continue
                if (calcSettings.repRangePrs) {
                    addAll(state.repMap.values)
                    val repSourceIds = state.repMap.values.mapNotNull { it.sourceSetId }.toSet()
                    val e1rmPr = state.bestE1rmPr
                    if (hasE1rmMetric && e1rmPr != null && e1rmPr.sourceSetId !in repSourceIds) {
                        add(e1rmPr)
                    }
                    val setVolPr = state.bestSetVolPr
                    if (hasSetVolumeMetric &&
                        setVolPr != null &&
                        setVolPr.sourceSetId !in repSourceIds &&
                        setVolPr.sourceSetId != e1rmPr?.sourceSetId
                    ) {
                        add(setVolPr)
                    }
                } else {
                    val overallBest = when {
                        state.bestWeightPr != null ->
                            state.bestWeightPr!!.copy(
                                prTier = "1RM PR",
                                estimated1RmKg = maxOf(state.bestWeightPr!!.estimated1RmKg, state.maxE1rm)
                            )
                        else -> state.bestE1rmPr ?: state.bestSetVolPr
                    }
                    if (overallBest != null) add(overallBest)
                    val setVolPr = state.bestSetVolPr
                    if (hasSetVolumeMetric && setVolPr != null && setVolPr.sourceSetId != overallBest?.sourceSetId) {
                        add(setVolPr)
                    }
                }
            }
            if (bestMaxRepsPr != null) add(bestMaxRepsPr)
            addAll(timedByBucket.entries.sortedBy { it.key }.map { it.value })
        }

        _prs.update { list ->
            list.filterNot { it.exerciseId == exerciseId } + restoredPrs
        }
        databaseRepo?.let { db ->
            db.runInTransaction {
                db.deletePersonalRecordsForExercise(exerciseId)
                restoredPrs.forEach { db.savePersonalRecord(it) }
                db.reconcileExerciseSetPrFlags(exerciseId, restoredPrs.mapNotNull { it.sourceSetId }.toSet())
            }
        }
    }

    fun recomputePersonalRecords(
        allWorkouts: List<Workout>,
        calcSettings: CalculationSettings
    ) {
        val allExerciseIds = (
            allWorkouts.flatMap { it.exercises.map { we -> we.exercise.id } } +
                _prs.value.map { it.exerciseId }
            ).distinct()
        for (exId in allExerciseIds) {
            recomputePersonalRecordsForExercise(exId, allWorkouts, calcSettings)
        }
    }

    fun revokePrBySetId(
        sourceSetId: String,
        exerciseId: String? = null,
        allWorkouts: List<Workout> = emptyList()
    ) {
        val affected = _prs.value.find { it.sourceSetId == sourceSetId }
        val targetExerciseId = exerciseId ?: affected?.exerciseId
        if (affected != null) {
            _prs.update { list -> list.filterNot { it.sourceSetId == sourceSetId } }
            databaseRepo?.deletePersonalRecordBySourceSet(sourceSetId)
        }
        if (targetExerciseId != null && allWorkouts.isNotEmpty()) {
            recomputePersonalRecordsForExercise(targetExerciseId, allWorkouts, calculationSettingsProvider())
        }
    }

    private fun formatDateEpoch(epochMs: Long, pref: DateFormatPreference = DateFormatPreference.SYSTEM): String =
        com.bearbones.kumalift.core.util.formatShortEpochDate(epochMs, pref, languageProvider())
}

class WorkoutRepository(
    private val prRepository: PersonalRecordRepository,
    private val databaseRepo: KumaDatabaseRepository? = null,
    private val scheduleRepository: WorkoutScheduleRepository? = null,
    private val mesocycleRepository: MesocycleRepository? = null,
    private val calculationSettingsProvider: () -> CalculationSettings = { CalculationSettings() },
    private val loggingSettingsProvider: () -> LoggingSettings = { LoggingSettings() },
    private val staleWorkoutHours: Int = 24,
    private val staleWorkoutHoursProvider: (() -> Int)? = null,
    private val healthSettingsProvider: () -> com.bearbones.kumalift.domain.model.HealthSettings = {
        com.bearbones.kumalift.domain.model.HealthSettings()
    },
    private val smartwatchSettingsProvider: () -> com.bearbones.kumalift.domain.model.SmartwatchSettings = {
        com.bearbones.kumalift.domain.model.SmartwatchSettings()
    },
    private val bodyweightKgProvider: () -> Double? = { null },
    private val onUpdateExerciseImplementCount: ((String, Int) -> Unit)? = null,
    private val equipmentSettingsProvider: () -> EquipmentSettings = { EquipmentSettings() }
) {
    private val inMemoryImplementOverrides = mutableMapOf<String, Int>()

    private fun resolvedStaleWorkoutHours(): Int =
        (staleWorkoutHoursProvider?.invoke() ?: staleWorkoutHours).coerceAtLeast(1)

    private fun resolveProfileImplementCap(exercise: Exercise): Int =
        if (!exercise.allowsMultipleImplements) {
            1
        } else {
            equipmentSettingsProvider().effectiveActiveProfile().maxImplementCountFor(exercise.equipment).coerceIn(1, 2)
        }

    private fun clampImplementCountForProfile(exercise: Exercise, requestedCount: Int): Int =
        requestedCount.coerceIn(1, resolveProfileImplementCap(exercise))

    private fun resolveDefaultImplementCountForExercise(exercise: Exercise): Int {
        if (!exercise.allowsMultipleImplements) return 1
        val profileMaxCount = resolveProfileImplementCap(exercise)
        val saved = inMemoryImplementOverrides[exercise.id]
            ?: loggingSettingsProvider().implementCountOverrides[exercise.id]
        return exercise.defaultImplementCount(
            lastUsedOverride = saved,
            profileMaxImplementCount = profileMaxCount
        )
    }

    private fun rememberExerciseImplementCount(exercise: Exercise, implementCount: Int): Int {
        if (!exercise.allowsMultipleImplements) return 1
        val normalized = clampImplementCountForProfile(exercise, implementCount)
        inMemoryImplementOverrides[exercise.id] = normalized
        onUpdateExerciseImplementCount?.invoke(exercise.id, normalized)
        return normalized
    }
    private val _activeWorkout = MutableStateFlow<Workout?>(null)
    val activeWorkout: StateFlow<Workout?> = _activeWorkout.asStateFlow()

    private val _completedWorkouts = MutableStateFlow<List<Workout>>(emptyList())
    val completedWorkouts: StateFlow<List<Workout>> = _completedWorkouts.asStateFlow()

    fun setCompletedWorkoutsForTesting(workouts: List<Workout>) {
        _completedWorkouts.value = workouts
    }

    private val repoScope = CoroutineScope(Dispatchers.Default)

    private val holdTimer = com.bearbones.kumalift.core.timer.IsometricHoldTimer(
        scope = repoScope,
        onTargetReached = {
            val settings = com.bearbones.kumalift.core.timer.RestTimerCoordinator.userSettingsProvider?.invoke()
            if (settings != null) {
                com.bearbones.kumalift.core.sound.SoundManager.trigger(
                    com.bearbones.kumalift.core.sound.SoundEvent.TICK,
                    settings,
                    secondsRemaining = null
                )
            }
        }
    )
    val holdTimerState: StateFlow<com.bearbones.kumalift.core.timer.HoldCountdownState> = holdTimer.state

    fun startHoldCountdown(exerciseId: String, setId: String, durationSeconds: Int? = null) {
        val workout = _activeWorkout.value ?: return
        val we = workout.exercises.find { it.id == exerciseId || it.exercise.id == exerciseId } ?: return
        val set = we.sets.find { it.id == setId } ?: return
        val sec = (durationSeconds ?: set.targetDurationSeconds ?: set.previousDurationSeconds ?: set.durationSeconds ?: 45).coerceIn(1, 3600)
        holdTimer.start(we.id, set.id, we.exercise.name, set.setNumber, sec)
    }

    fun pauseHoldCountdown() {
        holdTimer.pause()
    }

    fun resumeHoldCountdown() {
        holdTimer.resume()
    }

    fun cancelHoldCountdown() {
        holdTimer.cancel()
    }

    fun finishHoldCountdownEarly(
        currentHeartRateBpm: Int? = null,
        onCompleted: (Boolean) -> Unit = {}
    ): Pair<String, String>? {
        val stopped = holdTimer.stopAndReturnElapsed() ?: return null
        setSetCompletionState(
            exerciseId = stopped.workoutExerciseId,
            setId = stopped.setId,
            completedOverride = true,
            durationOverrideSec = stopped.elapsedSeconds.coerceIn(1, 3600),
            currentHeartRateBpm = currentHeartRateBpm,
            onCompleted = onCompleted
        )
        return stopped.workoutExerciseId to stopped.setId
    }

    init {
        // T1: Restore completed workouts from local database
        val savedCompleted = databaseRepo?.getCompletedWorkouts() ?: emptyList()
        _completedWorkouts.value = savedCompleted

        // T1: Restore active unfinished workout if valid and not stale
        val restoredActive = databaseRepo?.loadActiveWorkout(resolvedStaleWorkoutHours())
        _activeWorkout.value = restoredActive

        // Clean any orphaned PRs left behind by an expired active workout
        if (databaseRepo != null && restoredActive == null) {
            val validSetIds = savedCompleted.flatMap { w ->
                w.exercises.flatMap { we -> we.sets.map { it.id } }
            }.toSet()
            if (prRepository.personalRecords.value.any { it.sourceSetId != null && it.sourceSetId !in validSetIds }) {
                recomputeDerivedStats()
            }
        }

        // Smartwatch Companion Event Listener
        SmartwatchCompanionManager.registerEventListener { event ->
            handleSmartwatchEvent(event)
        }

        repoScope.launch {
            _activeWorkout.collect { workout ->
                if (workout != null) {
                    syncActiveWorkoutToSmartwatch(workout)
                }
            }
        }
    }

    fun reloadFromDatabase() {
        val db = databaseRepo ?: return
        holdTimer.cancel()
        com.bearbones.kumalift.core.timer.RestTimerCoordinator.dismiss()
        _completedWorkouts.value = db.getCompletedWorkouts()
        _activeWorkout.value = db.loadActiveWorkout(resolvedStaleWorkoutHours())
    }

    private fun findTargetExercise(
        exercises: List<WorkoutExercise>,
        workoutExerciseId: String
    ): WorkoutExercise? =
        exercises.find { it.id == workoutExerciseId }
            ?: exercises.find { it.exercise.id == workoutExerciseId }

    private fun prioritizeActiveExercises(exercises: List<WorkoutExercise>): List<WorkoutExercise> =
        exercises.filterNot { it.isDeferred } + exercises.filter { it.isDeferred }

    private fun handleSmartwatchEvent(event: com.bearbones.kumalift.domain.model.SmartwatchSyncEvent) {
        when (event.action) {
            com.bearbones.kumalift.domain.model.SmartwatchSyncEvent.ACTION_COMPLETE_SET -> {
                val current = _activeWorkout.value ?: return
                for (exercise in prioritizeActiveExercises(current.exercises)) {
                    val nextSet = exercise.sets.firstOrNull { !it.isCompleted }
                    if (nextSet != null) {
                        toggleSetCompletion(
                            exerciseId = exercise.id,
                            setId = nextSet.id,
                            currentHeartRateBpm = event.heartRateBpm
                        ) { /* completed */ }
                        break
                    }
                }
            }
            com.bearbones.kumalift.domain.model.SmartwatchSyncEvent.ACTION_SKIP_REST -> {
                com.bearbones.kumalift.core.timer.RestTimerCoordinator.skip()
            }
            com.bearbones.kumalift.domain.model.SmartwatchSyncEvent.ACTION_ADD_REST_30S -> {
                com.bearbones.kumalift.core.timer.RestTimerCoordinator.addSeconds(30)
            }
            com.bearbones.kumalift.domain.model.SmartwatchSyncEvent.ACTION_PAUSE_WORKOUT -> {
                com.bearbones.kumalift.core.timer.RestTimerCoordinator.pause()
            }
            com.bearbones.kumalift.domain.model.SmartwatchSyncEvent.ACTION_RESUME_WORKOUT -> {
                com.bearbones.kumalift.core.timer.RestTimerCoordinator.resume()
            }
        }
    }

    private fun syncActiveWorkoutToSmartwatch(workout: Workout) {
        if (!smartwatchSettingsProvider().companionEnabled) return
        val prioritized = prioritizeActiveExercises(workout.exercises)
        val currentExercise = prioritized.firstOrNull { we -> we.sets.any { !it.isCompleted } }
            ?: prioritized.lastOrNull() ?: return
        val currentSetIndex = currentExercise.sets.indexOfFirst { !it.isCompleted }.takeIf { it >= 0 }
            ?: (currentExercise.sets.size - 1).coerceAtLeast(0)
        val currentSet = currentExercise.sets.getOrNull(currentSetIndex)

        val referenceNow = if (workout.isPaused && workout.pausedAtEpochMs != null) {
            workout.pausedAtEpochMs
        } else {
            currentEpochMillis()
        }
        val elapsedSec = ((referenceNow - workout.startTimeEpochMs - workout.totalPausedDurationMs) / 1000L)
            .coerceAtLeast(0L)

        val payload = com.bearbones.kumalift.domain.model.SmartwatchWorkoutPayload(
            workoutId = workout.id,
            workoutTitle = workout.title,
            currentExerciseName = currentExercise.exercise.name,
            currentSetNumber = currentSetIndex + 1,
            totalSetsForExercise = currentExercise.sets.size,
            targetWeightKg = currentSet?.weightKg ?: 0.0,
            targetReps = currentSet?.targetReps ?: currentSet?.reps ?: 0,
            isRestTimerActive = com.bearbones.kumalift.core.timer.RestTimerCoordinator.activeRestTimer?.state?.value?.isRunning == true,
            restSecondsRemaining = com.bearbones.kumalift.core.timer.RestTimerCoordinator.activeRestTimer?.state?.value?.remainingSeconds ?: 0,
            elapsedWorkoutSeconds = elapsedSec
        )
        SmartwatchCompanionManager.sendActiveWorkoutUpdate(payload)
    }

    fun refreshActiveExerciseMetadata(updatedExercise: Exercise) {
        val current = _activeWorkout.value ?: return
        if (current.exercises.none { it.exercise.id == updatedExercise.id }) return
        _activeWorkout.update { active ->
            active?.copy(
                exercises = active.exercises.map { we ->
                    if (we.exercise.id == updatedExercise.id) {
                        val hasCompleted = we.sets.any { it.isCompleted }
                        val preservedLogging = if (hasCompleted) we.exercise.loggingType else updatedExercise.effectiveLoggingType()
                        val preservedIsIso = if (hasCompleted) we.exercise.isIsometric else updatedExercise.isIsometricTimed()
                        val targetIsTimed = !hasCompleted && updatedExercise.isIsometricTimed()
                        val migratedSets = if (!hasCompleted && we.exercise.isIsometricTimed() != targetIsTimed) {
                            we.sets.map { s ->
                                if (targetIsTimed) {
                                    s.copy(
                                        reps = null,
                                        targetReps = null,
                                        previousReps = null,
                                        durationSeconds = s.durationSeconds?.takeIf { it > 0 } ?: 45,
                                        targetDurationSeconds = s.targetDurationSeconds?.takeIf { it > 0 } ?: 45
                                    )
                                } else {
                                    s.copy(
                                        reps = s.reps?.takeIf { it > 0 } ?: 10,
                                        targetReps = s.targetReps?.takeIf { it > 0 } ?: 10,
                                        durationSeconds = null,
                                        targetDurationSeconds = null,
                                        previousDurationSeconds = null
                                    )
                                }
                            }
                        } else {
                            we.sets
                        }
                        we.copy(
                            exercise = updatedExercise.copy(
                                loggingType = preservedLogging,
                                isIsometric = preservedIsIso
                            ),
                            sets = migratedSets
                        )
                    } else {
                        we
                    }
                }
            )
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun startWorkoutFromRoutine(
        routine: RoutineBlueprint,
        prefillSource: PrefillSource = loggingSettingsProvider().prefillSource,
        scheduledEventId: String? = null
    ) {
        if (_activeWorkout.value != null) {
            cancelWorkout()
        }
        val now = currentEpochMillis()
        val isDeload = mesocycleRepository?.isDeloadActive() == true
        val configs = routine.effectiveConfigs
        val workoutExercises = configs.mapIndexed { index, config ->
            val exercise = config.exercise
            val previousSet = findPreviousSet(exercise.id, prefillSource)
            // Bodyweight default is 0 added weight, barbell/dumbbell default from target, previous, or starting weight
            val isBodyweight = exercise.equipment == Equipment.BODYWEIGHT
            val isTimed = exercise.isIsometricTimed()
            val defaultWeight = config.targetWeightKg
                ?: previousSet?.weightKg
                ?: (if (isBodyweight || isTimed) 0.0 else (exercise.currentPrWeightKg?.let { it * 0.75 } ?: 20.0))
            val defaultReps = if (isTimed) null else ((config.targetReps?.takeIf { it > 0 }) ?: previousSet?.reps ?: 8)
            val defaultDurationSec = if (isTimed) {
                config.targetDurationSeconds ?: previousSet?.durationSeconds ?: 45
            } else null

            val baseSets = config.effectiveSets
            val effectiveSetsList = if (isDeload && baseSets.size > 1) {
                val warmups = baseSets.filter { it.setType == SetType.WARMUP }
                val working = baseSets.filter { it.setType != SetType.WARMUP }
                if (working.isNotEmpty()) {
                    warmups + working.take(maxOf(1, (working.size * 0.6).roundToInt()))
                } else {
                    baseSets.take(maxOf(1, (baseSets.size * 0.6).roundToInt()))
                }
            } else {
                baseSets
            }

            val previousWarmupSets = findPreviousWarmupSets(exercise.id, prefillSource)
            var warmupIdx = 0
            val sets = effectiveSetsList.mapIndexed { setIndex, setConfig ->
                val targetWeight = setConfig.targetWeightKg ?: defaultWeight
                val targetReps = if (isTimed) null else (setConfig.targetReps?.takeIf { it > 0 } ?: defaultReps)
                val targetDur = if (isTimed) (setConfig.targetDurationSeconds ?: defaultDurationSec) else null
                val isWarmup = setConfig.setType == SetType.WARMUP
                val refPrevSet = if (isWarmup) previousWarmupSets.getOrNull(warmupIdx++) else previousSet
                val prevWeight = setConfig.previousWeightKg ?: refPrevSet?.weightKg
                val prevReps = if (isTimed) null else (setConfig.previousReps ?: refPrevSet?.reps)
                val prevDur = if (isTimed) (setConfig.previousDurationSeconds ?: refPrevSet?.durationSeconds) else null
                val resolvedImpl = when {
                    !exercise.allowsMultipleImplements -> 1
                    config.setConfigs.isNotEmpty() -> clampImplementCountForProfile(exercise, setConfig.targetImplementCount)
                    routine.presetKey != null -> resolveDefaultImplementCountForExercise(exercise)
                    else -> clampImplementCountForProfile(exercise, config.targetImplementCount)
                }
                val prevImpl = if (exercise.allowsMultipleImplements) {
                    setConfig.previousImplementCount ?: refPrevSet?.implementCount
                } else null
                SetLog(
                    id = IdGenerator.setId(exercise.id, setIndex + 1),
                    setNumber = setIndex + 1,
                    setType = setConfig.setType,
                    weightKg = targetWeight,
                    reps = targetReps,
                    rpe = setConfig.targetRpe,
                    isCompleted = false,
                    targetWeightKg = targetWeight,
                    targetReps = targetReps,
                    previousWeightKg = prevWeight,
                    previousReps = prevReps,
                    restTimerSeconds = setConfig.restTimerSeconds,
                    durationSeconds = targetDur,
                    targetDurationSeconds = targetDur,
                    previousDurationSeconds = prevDur,
                    implementCount = resolvedImpl,
                    previousImplementCount = prevImpl
                )
            }
            WorkoutExercise(
                id = IdGenerator.workoutExerciseId(exercise.id),
                exercise = exercise,
                sets = sets,
                restTimerSeconds = config.restTimerSeconds,
                supersetGroupId = config.supersetGroupId
            )
        }

        val newWorkout = Workout(
            id = IdGenerator.workoutId(routine.id),
            title = if (isDeload) "${routine.title} [Deload]" else routine.title,
            splitType = routine.splitCategory,
            startTimeEpochMs = now,
            exercises = workoutExercises,
            isFinished = false,
            scheduledEventId = scheduledEventId
        )

        _activeWorkout.value = newWorkout
        com.bearbones.kumalift.core.timer.RestTimerCoordinator.dismiss()
        databaseRepo?.saveActiveWorkout(newWorkout)
        val watchCfg = smartwatchSettingsProvider()
        if (watchCfg.companionEnabled && watchCfg.autoConnectOnWorkoutStart) {
            SmartwatchCompanionManager.connect()
        }
        KumaLogger.i("WorkoutRepository", "Started workout from routine '${routine.title}' with ${workoutExercises.size} exercises")
    }

    fun startEmptyWorkout(title: String = "Freestyle Workout") {
        if (_activeWorkout.value != null) {
            cancelWorkout()
        }
        val now = currentEpochMillis()
        val newWorkout = Workout(
            id = IdGenerator.workoutId("freestyle"),
            title = title,
            splitType = "Freestyle",
            startTimeEpochMs = now,
            exercises = emptyList(),
            isFinished = false
        )
        _activeWorkout.value = newWorkout
        com.bearbones.kumalift.core.timer.RestTimerCoordinator.dismiss()
        databaseRepo?.saveActiveWorkout(newWorkout)
        val watchCfg = smartwatchSettingsProvider()
        if (watchCfg.companionEnabled && watchCfg.autoConnectOnWorkoutStart) {
            SmartwatchCompanionManager.connect()
        }
        KumaLogger.i("WorkoutRepository", "Started freestyle workout: $title")
    }

    fun toggleSetCompletion(
        exerciseId: String,
        setId: String,
        currentHeartRateBpm: Int? = null,
        onCompleted: (Boolean) -> Unit
    ) {
        setSetCompletionState(
            exerciseId = exerciseId,
            setId = setId,
            completedOverride = null,
            durationOverrideSec = null,
            currentHeartRateBpm = currentHeartRateBpm,
            onCompleted = onCompleted
        )
    }

    private fun setSetCompletionState(
        exerciseId: String,
        setId: String,
        completedOverride: Boolean? = null,
        durationOverrideSec: Int? = null,
        currentHeartRateBpm: Int? = null,
        onCompleted: (Boolean) -> Unit
    ) {
        var completedSet: SetLog? = null
        var exerciseForPr: Exercise? = null
        var isNowCompleted = false

        _activeWorkout.update { currentWorkout ->
            completedSet = null
            exerciseForPr = null
            isNowCompleted = false
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val updatedSets = we.sets.map { set ->
                        if (set.id == setId) {
                            val newCompletion = completedOverride ?: !set.isCompleted
                            isNowCompleted = newCompletion
                            val isTimed = durationOverrideSec != null || we.exercise.isIsometricTimed()
                            val updatedSet = if (newCompletion) {
                                if (isTimed) {
                                    set.copy(
                                        isCompleted = true,
                                        reps = null,
                                        durationSeconds = durationOverrideSec ?: set.durationSeconds ?: set.targetDurationSeconds ?: 45,
                                        heartRateBpm = currentHeartRateBpm ?: set.heartRateBpm
                                    )
                                } else {
                                    set.copy(
                                        isCompleted = true,
                                        reps = set.reps ?: set.targetReps ?: 0,
                                        durationSeconds = null,
                                        heartRateBpm = currentHeartRateBpm ?: set.heartRateBpm
                                    )
                                }
                            } else {
                                set.copy(
                                    isCompleted = false,
                                    heartRateBpm = null
                                )
                            }
                            if (newCompletion) {
                                completedSet = updatedSet
                                exerciseForPr = we.exercise
                            }
                            updatedSet
                        } else set
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }

        if (holdTimer.state.value.setId == setId) {
            holdTimer.cancel()
        }

        // T5: Side effects run strictly outside update lambda
        val updatedWorkout = _activeWorkout.value ?: return
        databaseRepo?.saveActiveWorkout(updatedWorkout)

        if (isNowCompleted && exerciseForPr != null && completedSet != null) {
            val pr = prRepository.detectAndRecordPr(
                exercise = exerciseForPr!!,
                weightKg = completedSet!!.weightKg,
                reps = completedSet!!.reps,
                sourceSetId = completedSet!!.id,
                setType = completedSet!!.setType,
                durationSeconds = completedSet!!.durationSeconds,
                implementCount = completedSet!!.implementCount
            )
            if (pr != null) {
                syncActiveExercisePrs(exerciseForPr!!.id, recompute = false)
                databaseRepo?.saveActiveWorkout(_activeWorkout.value)
            }
        } else if (!isNowCompleted) {
            // T7: Un-toggling revokes PR generated by this set and promotes next-best set cleanly
            val targetExercise = _activeWorkout.value?.exercises?.find { we -> we.sets.any { it.id == setId } }?.exercise
            if (targetExercise != null) {
                syncActiveExercisePrs(targetExercise.id)
            } else {
                prRepository.revokePrBySetId(sourceSetId = setId)
                _activeWorkout.update { w ->
                    w?.copy(
                        exercises = w.exercises.map { we ->
                            we.copy(
                                sets = we.sets.map { s ->
                                    if (s.id == setId) s.copy(isPr = false) else s
                                }
                            )
                        }
                    )
                }
            }
            databaseRepo?.saveActiveWorkout(_activeWorkout.value)
        }

        onCompleted(isNowCompleted)
    }

    private fun syncActiveExercisePrs(exerciseId: String, recompute: Boolean = true) {
        if (recompute) {
            val allHistory = _completedWorkouts.value + listOfNotNull(_activeWorkout.value)
            prRepository.recomputePersonalRecordsForExercise(exerciseId, allHistory, calculationSettingsProvider())
        }
        val activePrSetIds = prRepository.personalRecords.value
            .filter { it.exerciseId == exerciseId }
            .mapNotNull { it.sourceSetId }
            .toSet()
        if (!recompute) {
            databaseRepo?.reconcileExerciseSetPrFlags(exerciseId, activePrSetIds)
        }
        _activeWorkout.update { cur ->
            cur?.copy(
                exercises = cur.exercises.map { we ->
                    if (we.exercise.id == exerciseId) {
                        we.copy(sets = we.sets.map { s -> s.copy(isPr = s.id in activePrSetIds) })
                    } else we
                }
            )
        }
        _completedWorkouts.update { workouts ->
            var anyChanged = false
            val mapped = workouts.map { w ->
                var workoutChanged = false
                val updatedExercises = w.exercises.map { we ->
                    if (we.exercise.id == exerciseId) {
                        var exChanged = false
                        val updatedSets = we.sets.map { s ->
                            val shouldBePr = s.id in activePrSetIds
                            if (s.isPr != shouldBePr) {
                                exChanged = true
                                s.copy(isPr = shouldBePr)
                            } else s
                        }
                        if (exChanged) {
                            workoutChanged = true
                            we.copy(sets = updatedSets)
                        } else we
                    } else we
                }
                if (workoutChanged) {
                    anyChanged = true
                    w.copy(exercises = updatedExercises)
                } else w
            }
            if (anyChanged) mapped else workouts
        }
    }

    fun updateSet(exerciseId: String, setId: String, weightKg: Double, reps: Int?) {
        var touchedExerciseId: String? = null
        var touchedCompletedSet = false
        _activeWorkout.update { currentWorkout ->
            touchedExerciseId = null
            touchedCompletedSet = false
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val isTimed = we.exercise.isIsometricTimed()
                    val updatedSets = we.sets.map { set ->
                        if (set.id == setId) {
                            if (set.isCompleted) {
                                touchedExerciseId = we.exercise.id
                                touchedCompletedSet = true
                            }
                            if (isTimed) {
                                set.copy(weightKg = weightKg, reps = null)
                            } else {
                                set.copy(weightKg = weightKg, reps = reps ?: set.reps ?: 0, durationSeconds = null)
                            }
                        } else set
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        val active = _activeWorkout.value ?: return
        if (touchedCompletedSet && touchedExerciseId != null) {
            syncActiveExercisePrs(touchedExerciseId!!)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value ?: active)
    }

    fun updateSetImplementCount(exerciseId: String, setId: String, implementCount: Int) {
        var targetExercise: Exercise? = null
        var normalizedCount = 1
        var touchedCompletedSet = false
        _activeWorkout.update { currentWorkout ->
            targetExercise = null
            touchedCompletedSet = false
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val allowed = we.exercise.allowsMultipleImplements
                    normalizedCount = if (allowed) implementCount.coerceIn(1, 2) else 1
                    targetExercise = we.exercise
                    val targetIdx = we.sets.indexOfFirst { it.id == setId }
                    val updatedSets = we.sets.mapIndexed { idx, set ->
                        val shouldUpdate = idx == targetIdx || (targetIdx >= 0 && idx > targetIdx && !set.isCompleted)
                        if (shouldUpdate) {
                            if (set.isCompleted) touchedCompletedSet = true
                            set.copy(implementCount = normalizedCount)
                        } else set
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        targetExercise?.let { ex ->
            if (ex.allowsMultipleImplements) {
                rememberExerciseImplementCount(ex, normalizedCount)
            }
            if (touchedCompletedSet) {
                syncActiveExercisePrs(ex.id)
            }
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun updateSetDuration(exerciseId: String, setId: String, durationSeconds: Int) {
        var touchedExerciseId: String? = null
        var touchedCompletedSet = false
        val safeDuration = durationSeconds.coerceIn(1, 3600)
        _activeWorkout.update { currentWorkout ->
            touchedExerciseId = null
            touchedCompletedSet = false
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val updatedSets = we.sets.map { set ->
                        if (set.id == setId) {
                            if (set.isCompleted) {
                                touchedExerciseId = we.exercise.id
                                touchedCompletedSet = true
                            }
                            set.copy(durationSeconds = safeDuration, reps = null)
                        } else set
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        val active = _activeWorkout.value ?: return
        if (touchedCompletedSet && touchedExerciseId != null) {
            syncActiveExercisePrs(touchedExerciseId!!)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value ?: active)
    }

    fun updateSetType(exerciseId: String, setId: String, setType: SetType) {
        var touchedExerciseId: String? = null
        var touchedCompletedSet = false
        _activeWorkout.update { currentWorkout ->
            touchedExerciseId = null
            touchedCompletedSet = false
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val updatedSets = we.sets.map { set ->
                        if (set.id == setId) {
                            if (set.isCompleted) {
                                touchedExerciseId = we.exercise.id
                                touchedCompletedSet = true
                            }
                            set.copy(setType = setType)
                        } else set
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        val active = _activeWorkout.value ?: return
        if (touchedCompletedSet && touchedExerciseId != null) {
            syncActiveExercisePrs(touchedExerciseId!!)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value ?: active)
    }

    fun updateSetRpe(exerciseId: String, setId: String, rpe: Double?) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val updatedSets = we.sets.map { set ->
                        if (set.id == setId) set.copy(rpe = rpe) else set
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun updateSetPrevious(
        exerciseId: String,
        setId: String,
        previousWeightKg: Double?,
        previousReps: Int?,
        previousDurationSeconds: Int? = null
    ) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val updatedSets = we.sets.map { set ->
                        if (set.id == setId) {
                            set.copy(
                                previousWeightKg = previousWeightKg,
                                previousReps = previousReps,
                                previousDurationSeconds = previousDurationSeconds
                            )
                        } else set
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun updateExerciseRestTimer(exerciseId: String, restTimerSeconds: Int) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    we.copy(restTimerSeconds = restTimerSeconds)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun updateSetRestTimer(exerciseId: String, setId: String, restTimerSeconds: Int?) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val updatedSets = we.sets.map { set ->
                        if (set.id == setId) set.copy(restTimerSeconds = restTimerSeconds) else set
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun updateAllSetsRestTimers(exerciseId: String, exerciseRestSeconds: Int, setTimers: Map<String, Int?>) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val updatedSets = we.sets.map { set ->
                        val specific = setTimers[set.id]
                        set.copy(restTimerSeconds = specific)
                    }
                    we.copy(restTimerSeconds = exerciseRestSeconds, sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun addSetToExercise(exerciseId: String) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val lastSet = we.sets.lastOrNull()
                    val isTimed = we.exercise.isIsometricTimed()
                    val newSetNum = we.sets.size + 1
                    val newDur = if (isTimed) (lastSet?.durationSeconds ?: lastSet?.targetDurationSeconds ?: 45) else null
                    val inheritedImpl = if (we.exercise.allowsMultipleImplements) {
                        clampImplementCountForProfile(
                            we.exercise,
                            lastSet?.implementCount ?: resolveDefaultImplementCountForExercise(we.exercise)
                        )
                    } else 1
                    val newSet = SetLog(
                        id = IdGenerator.setId(we.exercise.id, newSetNum),
                        setNumber = newSetNum,
                        setType = SetType.NORMAL,
                        weightKg = lastSet?.weightKg ?: (if (we.exercise.equipment == Equipment.BODYWEIGHT || isTimed) 0.0 else 20.0),
                        reps = if (isTimed) null else (lastSet?.reps ?: 10),
                        isCompleted = false,
                        previousWeightKg = lastSet?.weightKg,
                        previousReps = if (isTimed) null else lastSet?.reps,
                        restTimerSeconds = lastSet?.restTimerSeconds ?: we.restTimerSeconds,
                        durationSeconds = newDur,
                        targetDurationSeconds = newDur,
                        previousDurationSeconds = if (isTimed) lastSet?.durationSeconds else null,
                        implementCount = inheritedImpl,
                        previousImplementCount = if (we.exercise.allowsMultipleImplements) lastSet?.implementCount else null
                    )
                    we.copy(sets = we.sets + newSet)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun removeSetFromExercise(exerciseId: String, setId: String) {
        val targetExercise = _activeWorkout.value?.exercises?.find { we -> we.id == exerciseId || we.exercise.id == exerciseId }?.exercise
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val remainingSets = we.sets.filterNot { it.id == setId }
                        .mapIndexed { idx, s -> s.copy(setNumber = idx + 1) }
                    we.copy(sets = remainingSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        if (holdTimer.state.value.setId == setId) {
            holdTimer.cancel()
        }
        if (targetExercise != null) {
            syncActiveExercisePrs(targetExercise.id)
        } else {
            prRepository.revokePrBySetId(sourceSetId = setId)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
        KumaLogger.i("WorkoutRepository", "Removed set $setId from exercise $exerciseId")
    }

    fun addExerciseToActiveWorkout(exercise: Exercise) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val isBodyweight = exercise.equipment == Equipment.BODYWEIGHT
            val isTimed = exercise.isIsometricTimed()
            val logSettings = loggingSettingsProvider()
            val previousSet = findPreviousSet(exercise.id, logSettings.prefillSource)
            val defaultWeight = previousSet?.weightKg
                ?: if (isBodyweight || isTimed) 0.0 else (exercise.currentPrWeightKg?.let { it * 0.7 } ?: 20.0)
            val defaultReps = if (isTimed) null else (previousSet?.reps ?: 10)
            val defaultDur = if (isTimed) (previousSet?.durationSeconds ?: 45) else null

            val count = maxOf(1, minOf(logSettings.defaultSetCount, 10))
            val defaultImpl = resolveDefaultImplementCountForExercise(exercise)
            val prevImpl = if (exercise.allowsMultipleImplements) previousSet?.implementCount else null
            val sets = (1..count).map { setIndex ->
                SetLog(
                    id = IdGenerator.setId(exercise.id, setIndex),
                    setNumber = setIndex,
                    setType = SetType.NORMAL,
                    weightKg = defaultWeight,
                    reps = defaultReps,
                    isCompleted = false,
                    targetWeightKg = defaultWeight,
                    targetReps = defaultReps,
                    previousWeightKg = previousSet?.weightKg,
                    previousReps = if (isTimed) null else previousSet?.reps,
                    durationSeconds = defaultDur,
                    targetDurationSeconds = defaultDur,
                    previousDurationSeconds = if (isTimed) previousSet?.durationSeconds else null,
                    implementCount = defaultImpl,
                    previousImplementCount = prevImpl
                )
            }
            val defaultRestSec = if (logSettings.restTimerSeparateByType) {
                if (exercise.movementType == MovementType.COMPOUND) logSettings.restTimerCompoundSec
                else logSettings.restTimerIsolationSec
            } else {
                logSettings.restTimerDefaultSec
            }.coerceAtLeast(1)
            val newWe = WorkoutExercise(
                id = IdGenerator.workoutExerciseId(exercise.id),
                exercise = exercise,
                sets = sets,
                restTimerSeconds = defaultRestSec
            )
            val insertIdx = currentWorkout.exercises.indexOfFirst { it.isDeferred }
                .takeIf { it >= 0 }
                ?: currentWorkout.exercises.size
            val updatedList = currentWorkout.exercises.toMutableList().apply {
                add(insertIdx, newWe)
            }
            currentWorkout.copy(exercises = updatedList)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun recomputeDerivedStats() {
        val calcSettings = calculationSettingsProvider()
        val allHistory = _completedWorkouts.value + listOfNotNull(_activeWorkout.value)
        prRepository.recomputePersonalRecords(allHistory, calcSettings)
        val prSetIds = prRepository.personalRecords.value.mapNotNull { it.sourceSetId }.toSet()
        _completedWorkouts.update { workouts ->
            workouts.map { w ->
                w.copy(
                    exercises = w.exercises.map { we ->
                        we.copy(sets = we.sets.map { s -> s.copy(isPr = s.id in prSetIds) })
                    }
                )
            }
        }
        _activeWorkout.update { active ->
            active?.copy(
                exercises = active.exercises.map { we ->
                    we.copy(sets = we.sets.map { s -> s.copy(isPr = s.id in prSetIds) })
                }
            )
        }
    }

    fun removeExerciseFromActiveWorkout(workoutExerciseId: String) {
        val exerciseToRemove = _activeWorkout.value?.exercises?.let { findTargetExercise(it, workoutExerciseId) }
        val targetId = exerciseToRemove?.id
        val targetExerciseId = exerciseToRemove?.exercise?.id
        val setIds = exerciseToRemove?.sets?.map { it.id } ?: emptyList()
        if (holdTimer.state.value.setId in setIds) {
            holdTimer.cancel()
        }
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            currentWorkout.copy(
                exercises = if (targetId != null) {
                    currentWorkout.exercises.filterNot { it.id == targetId }
                } else {
                    currentWorkout.exercises
                }
            )
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
        setIds.forEach { setId ->
            prRepository.revokePrBySetId(setId)
        }
        if (targetExerciseId != null) {
            syncActiveExercisePrs(targetExerciseId)
        }
        KumaLogger.i("WorkoutRepository", "Removed exercise $workoutExerciseId from active workout")
    }

    private fun buildReplacementSets(
        existingSets: List<SetLog>,
        newExercise: Exercise,
        preferredImplementCount: Int? = null,
        populatePreviousFromHistory: Boolean = false
    ): List<SetLog> {
        val targetIsTimed = newExercise.isIsometricTimed()
        val defaultImpl = if (newExercise.allowsMultipleImplements && preferredImplementCount != null) {
            clampImplementCountForProfile(newExercise, preferredImplementCount)
        } else {
            resolveDefaultImplementCountForExercise(newExercise)
        }
        val previousSet = if (populatePreviousFromHistory) {
            findPreviousSet(newExercise.id, loggingSettingsProvider().prefillSource)
        } else null
        val prevWeight = previousSet?.weightKg
        val prevReps = if (targetIsTimed) null else previousSet?.reps
        val prevDur = if (targetIsTimed) previousSet?.durationSeconds else null
        val prevImpl = if (newExercise.allowsMultipleImplements) previousSet?.implementCount else null

        return existingSets.map { s ->
            if (targetIsTimed) {
                val nextDur = s.targetDurationSeconds?.takeIf { it > 0 } ?: 45
                s.copy(
                    isCompleted = false,
                    isPr = false,
                    weightKg = 0.0,
                    targetWeightKg = 0.0,
                    rpe = null,
                    heartRateBpm = null,
                    implementCount = defaultImpl,
                    reps = null,
                    targetReps = null,
                    previousWeightKg = prevWeight,
                    previousReps = null,
                    previousDurationSeconds = prevDur,
                    previousImplementCount = prevImpl,
                    durationSeconds = nextDur,
                    targetDurationSeconds = nextDur
                )
            } else {
                val nextReps = s.targetReps?.takeIf { it > 0 } ?: 10
                s.copy(
                    isCompleted = false,
                    isPr = false,
                    weightKg = 0.0,
                    targetWeightKg = 0.0,
                    rpe = null,
                    heartRateBpm = null,
                    implementCount = defaultImpl,
                    reps = nextReps,
                    targetReps = nextReps,
                    previousWeightKg = prevWeight,
                    previousReps = prevReps,
                    previousImplementCount = prevImpl,
                    durationSeconds = null,
                    targetDurationSeconds = null,
                    previousDurationSeconds = null
                )
            }
        }
    }

    fun replaceExerciseInActiveWorkout(workoutExerciseId: String, newExercise: Exercise) {
        val targetWe = _activeWorkout.value?.exercises?.let { findTargetExercise(it, workoutExerciseId) }
        val targetId = targetWe?.id ?: workoutExerciseId
        val oldExerciseId = targetWe?.exercise?.id
        val oldSetIds = targetWe?.sets?.map { it.id }.orEmpty()

        if (holdTimer.state.value.workoutExerciseId == targetWe?.id) {
            holdTimer.cancel()
        }
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val updatedExercises = currentWorkout.exercises.map { we ->
                if (we.id == targetId) {
                    we.copy(
                        exercise = newExercise,
                        sets = buildReplacementSets(we.sets, newExercise),
                        isDeferred = false,
                        replacedFromExercise = null,
                        replacedFromSets = null
                    )
                } else {
                    we
                }
            }
            currentWorkout.copy(exercises = prioritizeActiveExercises(updatedExercises))
        }

        if (oldSetIds.isNotEmpty() || oldExerciseId != null) {
            oldSetIds.forEach { setId -> prRepository.revokePrBySetId(setId) }
            if (oldExerciseId != null) {
                syncActiveExercisePrs(oldExerciseId)
            }
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
        KumaLogger.i("WorkoutRepository", "Replaced exercise $workoutExerciseId with ${newExercise.name}")
    }

    fun deferExerciseInActiveWorkout(workoutExerciseId: String) {
        val targetWe = _activeWorkout.value?.exercises?.let { findTargetExercise(it, workoutExerciseId) } ?: return

        if (holdTimer.state.value.workoutExerciseId == targetWe.id) {
            holdTimer.cancel()
        }
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val target = currentWorkout.exercises.find { it.id == targetWe.id } ?: return@update currentWorkout
            val others = currentWorkout.exercises.filterNot { it.id == targetWe.id }
            currentWorkout.copy(exercises = others + target.copy(isDeferred = true))
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
        KumaLogger.i("WorkoutRepository", "Deferred exercise ${targetWe.exercise.name} for active session")
    }

    fun resumeDeferredExerciseInActiveWorkout(workoutExerciseId: String) {
        val targetWe = _activeWorkout.value?.exercises?.let { findTargetExercise(it, workoutExerciseId) } ?: return

        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val target = currentWorkout.exercises.find { it.id == targetWe.id } ?: return@update currentWorkout
            val resumed = target.copy(isDeferred = false)
            val withoutTarget = currentWorkout.exercises.filterNot { it.id == targetWe.id }.toMutableList()
            val insertIdx = withoutTarget.indexOfFirst { !it.isDeferred && it.sets.any { s -> !s.isCompleted } }
                .takeIf { it >= 0 }
                ?: withoutTarget.indexOfFirst { it.isDeferred }
                    .takeIf { it >= 0 }
                ?: withoutTarget.size
            withoutTarget.add(insertIdx, resumed)
            currentWorkout.copy(exercises = withoutTarget)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
        KumaLogger.i("WorkoutRepository", "Resumed deferred exercise ${targetWe.exercise.name}")
    }

    fun swapExerciseWithNextInActiveWorkout(workoutExerciseId: String): Boolean {
        var swapped = false
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val target = findTargetExercise(currentWorkout.exercises, workoutExerciseId)
                ?.takeIf { !it.isDeferred }
                ?: return@update currentWorkout
            val list = currentWorkout.exercises.toMutableList()
            val targetIdx = list.indexOfFirst { it.id == target.id }
            if (targetIdx < 0) return@update currentWorkout
            val nextIdx = ((targetIdx + 1) until list.size).firstOrNull { !list[it].isDeferred }
                ?: return@update currentWorkout
            val temp = list[targetIdx]
            list[targetIdx] = list[nextIdx]
            list[nextIdx] = temp
            swapped = true
            currentWorkout.copy(exercises = list)
        }
        if (swapped) {
            databaseRepo?.saveActiveWorkout(_activeWorkout.value)
            KumaLogger.i("WorkoutRepository", "Swapped exercise $workoutExerciseId with next active exercise")
        }
        return swapped
    }

    fun replaceExerciseForSession(
        workoutExerciseId: String,
        newExercise: Exercise,
        preferredImplementCount: Int? = null
    ) {
        val targetWe = _activeWorkout.value?.exercises?.let { findTargetExercise(it, workoutExerciseId) } ?: return
        if (targetWe.replacedFromExercise?.id == newExercise.id) {
            undoSessionReplacement(targetWe.id)
            return
        }
        val oldExerciseId = targetWe.exercise.id
        val oldSetIds = targetWe.sets.map { it.id }

        if (holdTimer.state.value.workoutExerciseId == targetWe.id) {
            holdTimer.cancel()
        }
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val existing = currentWorkout.exercises.find { it.id == targetWe.id } ?: return@update currentWorkout
            val origExercise = existing.replacedFromExercise ?: existing.exercise
            val origSets = existing.replacedFromSets ?: existing.sets
            val replaced = existing.copy(
                exercise = newExercise,
                sets = buildReplacementSets(
                    existingSets = existing.sets,
                    newExercise = newExercise,
                    preferredImplementCount = preferredImplementCount,
                    populatePreviousFromHistory = true
                ),
                isDeferred = false,
                replacedFromExercise = origExercise,
                replacedFromSets = origSets
            )
            val reordered = if (existing.isDeferred) {
                val withoutTarget = currentWorkout.exercises.filterNot { it.id == targetWe.id }.toMutableList()
                val insertIdx = withoutTarget.indexOfFirst { it.isDeferred }
                    .takeIf { it >= 0 }
                    ?: withoutTarget.size
                withoutTarget.add(insertIdx, replaced)
                withoutTarget
            } else {
                currentWorkout.exercises.map { if (it.id == targetWe.id) replaced else it }
            }
            currentWorkout.copy(exercises = reordered)
        }

        if (oldSetIds.isNotEmpty()) {
            oldSetIds.forEach { setId -> prRepository.revokePrBySetId(setId) }
        }
        syncActiveExercisePrs(oldExerciseId)
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
        KumaLogger.i("WorkoutRepository", "Session-replaced ${targetWe.exercise.name} with ${newExercise.name}")
    }

    fun undoSessionReplacement(workoutExerciseId: String) {
        val targetWe = _activeWorkout.value?.exercises?.let { findTargetExercise(it, workoutExerciseId) } ?: return
        val originalExercise = targetWe.replacedFromExercise ?: return
        val currentExerciseId = targetWe.exercise.id
        val currentSetIds = targetWe.sets.map { it.id }

        if (holdTimer.state.value.workoutExerciseId == targetWe.id) {
            holdTimer.cancel()
        }
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val updatedExercises = currentWorkout.exercises.map { we ->
                if (we.id == targetWe.id) {
                    val restoredSets = (we.replacedFromSets ?: we.sets).map { it.copy(isPr = false) }
                    we.copy(
                        exercise = originalExercise,
                        sets = restoredSets,
                        isDeferred = false,
                        replacedFromExercise = null,
                        replacedFromSets = null
                    )
                } else {
                    we
                }
            }
            currentWorkout.copy(exercises = prioritizeActiveExercises(updatedExercises))
        }

        currentSetIds.forEach { setId -> prRepository.revokePrBySetId(setId) }
        syncActiveExercisePrs(currentExerciseId)
        syncActiveExercisePrs(originalExercise.id)
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
        KumaLogger.i("WorkoutRepository", "Undid session replacement back to ${originalExercise.name}")
    }

    fun updateExerciseNotes(workoutExerciseId: String, notes: String) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            currentWorkout.copy(
                exercises = currentWorkout.exercises.map { we ->
                    if (we.id == workoutExerciseId || we.exercise.id == workoutExerciseId) {
                        we.copy(notes = notes)
                    } else we
                }
            )
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun addWarmupSetsToExercise(exerciseId: String) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    if (we.exercise.isIsometricTimed()) return@map we
                    val workingWeight = we.sets
                        .firstOrNull { it.setType != SetType.WARMUP && it.weightKg > 0.0 }?.weightKg
                        ?: we.exercise.currentPrWeightKg?.takeIf { it > 0.0 } ?: 60.0
                    val inheritedImpl = if (we.exercise.allowsMultipleImplements) {
                        we.sets.firstOrNull { it.setType != SetType.WARMUP }?.implementCount
                            ?: resolveDefaultImplementCountForExercise(we.exercise)
                    } else 1
                    val warmupSets = com.bearbones.kumalift.domain.model.WarmupSetCalculator.generateWarmupSetsForExercise(
                        exercise = we.exercise,
                        workingWeightKg = workingWeight,
                        implementCount = inheritedImpl
                    )
                    val existingNonWarmup = we.sets.filterNot { it.setType == SetType.WARMUP }
                    val combined = (warmupSets + existingNonWarmup).mapIndexed { idx, s ->
                        s.copy(setNumber = idx + 1)
                    }
                    we.copy(sets = combined)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun updateExerciseSupersetGroup(exerciseId: String, supersetGroupId: String?) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) we.copy(supersetGroupId = supersetGroupId) else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    fun applyProgressionToExercise(exerciseId: String, newWeightKg: Double, targetReps: Int? = null) {
        _activeWorkout.update { currentWorkout ->
            if (currentWorkout == null) return@update null
            val hasDirectMatch = currentWorkout.exercises.any { it.id == exerciseId }
            val updatedExercises = currentWorkout.exercises.map { we ->
                val isMatch = if (hasDirectMatch) we.id == exerciseId else (we.id == exerciseId || we.exercise.id == exerciseId)
                if (isMatch) {
                    val updatedSets = we.sets.map { s ->
                        if (s.setType != SetType.WARMUP && !we.exercise.isIsometricTimed()) {
                            s.copy(
                                weightKg = newWeightKg,
                                targetWeightKg = newWeightKg,
                                reps = if (!s.isCompleted && targetReps != null && targetReps > 0) targetReps else s.reps,
                                targetReps = targetReps ?: s.targetReps
                            )
                        } else s
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            currentWorkout.copy(exercises = updatedExercises)
        }
        databaseRepo?.saveActiveWorkout(_activeWorkout.value)
    }

    /**
     * Retrieves the most recent completed working sets for an exercise across past workouts,
     * allowing the progressive overload advisor to analyze historical performance.
     */
    fun getPreviousCompletedSetsForExercise(exerciseId: String): List<SetLog> {
        val workouts = _completedWorkouts.value
        val targetWorkout = workouts
            .sortedByDescending { it.endTimeEpochMs ?: it.startTimeEpochMs }
            .firstOrNull { w ->
                w.exercises.any { we ->
                    (we.exercise.id == exerciseId || we.id == exerciseId) &&
                            we.sets.any { s -> s.isCompleted && s.setType != SetType.WARMUP }
                }
            } ?: return emptyList()

        return targetWorkout.exercises
            .firstOrNull { we ->
                (we.exercise.id == exerciseId || we.id == exerciseId) &&
                    we.sets.any { s -> s.isCompleted && s.setType != SetType.WARMUP }
            }
            ?.sets
            ?.filter { it.isCompleted }
            ?: emptyList()
    }

    fun pauseWorkout() {
        var changed: Workout? = null
        val now = currentEpochMillis()
        _activeWorkout.update { current ->
            changed = null
            if (current == null || current.isPaused) return@update current
            current.copy(isPaused = true, pausedAtEpochMs = now).also { changed = it }
        }
        val updated = changed ?: return
        if (holdTimer.state.value.isRunning) {
            holdTimer.pause()
        }
        databaseRepo?.saveActiveWorkout(updated)
        KumaLogger.i("WorkoutRepository", "Paused workout '${updated.title}' (${updated.id})")
    }

    fun resumeWorkout() {
        var changed: Workout? = null
        val now = currentEpochMillis()
        _activeWorkout.update { current ->
            changed = null
            if (current == null || !current.isPaused) return@update current
            val pausedDuration = if (current.pausedAtEpochMs != null) now - current.pausedAtEpochMs else 0L
            current.copy(
                isPaused = false,
                pausedAtEpochMs = null,
                totalPausedDurationMs = current.totalPausedDurationMs + maxOf(0L, pausedDuration)
            ).also { changed = it }
        }
        val updated = changed ?: return
        if (holdTimer.state.value.isPaused) {
            holdTimer.resume()
        }
        databaseRepo?.saveActiveWorkout(updated)
        KumaLogger.i("WorkoutRepository", "Resumed workout '${updated.title}' (${updated.id})")
    }

    fun finishWorkout(
        sessionRpe: Double = 8.5,
        avgHeartRateBpm: Int? = null,
        peakHeartRateBpm: Int? = null,
        activeCaloriesKcal: Double? = null,
        requireCompletedSets: Boolean = false
    ): Workout? {
        var current: Workout
        while (true) {
            val cur = _activeWorkout.value ?: return null
            if (requireCompletedSets && cur.totalCompletedSets == 0) {
                return null
            }
            if (_activeWorkout.compareAndSet(cur, null)) {
                current = cur
                break
            }
        }
        val now = currentEpochMillis()
        val durationSec = if (current.startTimeEpochMs > 0L) {
            val finalNow = if (current.isPaused && current.pausedAtEpochMs != null) current.pausedAtEpochMs else now
            maxOf(1L, (finalNow - current.startTimeEpochMs - current.totalPausedDurationMs) / 1000L)
        } else current.durationSeconds

        val setHrs = current.exercises
            .flatMap { it.sets }
            .filter { it.isCompleted }
            .mapNotNull { it.heartRateBpm }
            .filter { it > 0 }
        val resolvedAvgHr = avgHeartRateBpm ?: setHrs.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
        val resolvedPeakHr = peakHeartRateBpm ?: setHrs.maxOrNull()

        val finished = current.copy(
            exercises = current.exercises.map {
                it.copy(
                    isDeferred = false,
                    replacedFromExercise = null,
                    replacedFromSets = null
                )
            },
            isFinished = true,
            isPaused = false,
            pausedAtEpochMs = null,
            sessionRpe = sessionRpe,
            endTimeEpochMs = now,
            durationSeconds = durationSec,
            avgHeartRateBpm = resolvedAvgHr,
            peakHeartRateBpm = resolvedPeakHr,
            activeCaloriesKcal = activeCaloriesKcal
        )

        _completedWorkouts.update { listOf(finished) + it }
        holdTimer.cancel()
        com.bearbones.kumalift.core.timer.RestTimerCoordinator.dismiss()

        // T1: Persist to database and clear active state atomically
        databaseRepo?.runInTransaction {
            databaseRepo.saveCompletedWorkout(finished)
            databaseRepo.clearActiveWorkout()
            finished.scheduledEventId?.let { eventId ->
                databaseRepo.updateScheduleEventStatus(
                    id = eventId,
                    status = ScheduleStatus.COMPLETED,
                    linkedWorkoutId = finished.id
                )
            }
        }
        finished.scheduledEventId?.let { eventId ->
            scheduleRepository?.completeEvent(eventId, finished.id)
        }

        val totalVolumeKg = com.bearbones.kumalift.core.util.VolumeCalculator.calculateWorkoutVolumeKg(
            workout = finished,
            calcSettings = calculationSettingsProvider(),
            userBodyweightKg = bodyweightKgProvider()
        )
        KumaLogger.i("WorkoutRepository", "Finished workout '${finished.title}' (${finished.id}) - duration ${durationSec}s, volume ${totalVolumeKg}kg, sets ${finished.totalCompletedSets}")

        val healthCfg = healthSettingsProvider()
        if (healthCfg.healthEnabled && healthCfg.writeWorkouts) {
            val userBodyweightKg = bodyweightKgProvider()?.takeIf { it.isFinite() && it > 0.0 } ?: 70.0
            val estCalories = activeCaloriesKcal ?: WorkoutHealthRecord.estimateCalories(
                durationMinutes = durationSec / 60.0,
                bodyWeightKg = userBodyweightKg
            )
            val healthRecord = WorkoutHealthRecord(
                workoutId = finished.id,
                title = finished.title,
                startTimeEpochMs = finished.startTimeEpochMs,
                endTimeEpochMs = now,
                activeDurationSeconds = durationSec,
                estimatedCaloriesBurned = estCalories,
                totalTonnageKg = totalVolumeKg,
                totalSetsCompleted = finished.totalCompletedSets
            )
            repoScope.launch {
                try {
                    HealthSyncManager.syncWorkout(healthRecord)
                } catch (_: Exception) {}
            }
        }
        val watchCfg = smartwatchSettingsProvider()
        if (watchCfg.companionEnabled) {
            if (watchCfg.hapticAlertsOnWatch) {
                SmartwatchCompanionManager.sendHapticPulse()
            }
            SmartwatchCompanionManager.disconnect()
        }

        return finished
    }

    fun cancelWorkout() {
        var active: Workout?
        while (true) {
            val cur = _activeWorkout.value
            if (cur == null) {
                active = null
                break
            }
            if (_activeWorkout.compareAndSet(cur, null)) {
                active = cur
                break
            }
        }
        if (active != null) {
            val activeSetIds = active.exercises.flatMap { it.sets }.map { it.id }
            for (setId in activeSetIds) {
                prRepository.revokePrBySetId(setId)
            }
            val affectedExerciseIds = active.exercises.map { it.exercise.id }.distinct()
            for (exId in affectedExerciseIds) {
                syncActiveExercisePrs(exId)
            }
        }
        holdTimer.cancel()
        com.bearbones.kumalift.core.timer.RestTimerCoordinator.dismiss()
        databaseRepo?.clearActiveWorkout()
        if (smartwatchSettingsProvider().companionEnabled) {
            SmartwatchCompanionManager.disconnect()
        }
    }

    private fun findPreviousWarmupSets(exerciseId: String, prefillSource: PrefillSource): List<SetLog> {
        if (prefillSource == PrefillSource.NONE) return emptyList()
        val workouts = _completedWorkouts.value.sortedByDescending { it.endTimeEpochMs ?: it.startTimeEpochMs }
        for (w in workouts) {
            val warmups = w.exercises
                .filter { it.exercise.id == exerciseId }
                .flatMap { it.sets }
                .filter { it.isCompleted && it.setType == SetType.WARMUP }
            if (warmups.isNotEmpty()) return warmups
        }
        return emptyList()
    }

    private fun findPreviousSet(exerciseId: String, prefillSource: PrefillSource): SetLog? {
        if (prefillSource == PrefillSource.NONE) return null
        val workouts = _completedWorkouts.value.sortedByDescending { it.endTimeEpochMs ?: it.startTimeEpochMs }
        val sets = workouts.flatMap { w ->
            w.exercises.filter { it.exercise.id == exerciseId }.flatMap { it.sets.filter { s -> s.isCompleted } }
        }
        val workingSets = sets.filter { it.setType != SetType.WARMUP && it.setType != SetType.DROP }
        val candidates = workingSets.ifEmpty { sets }

        return when (prefillSource) {
            PrefillSource.BEST_SET -> candidates.maxWithOrNull(
                compareBy<SetLog>({ it.weightKg }, { it.durationSeconds ?: 0 }, { it.reps ?: 0 })
            )
            PrefillSource.LAST_SESSION -> candidates.firstOrNull()
            PrefillSource.NONE -> null
        }
    }
}
