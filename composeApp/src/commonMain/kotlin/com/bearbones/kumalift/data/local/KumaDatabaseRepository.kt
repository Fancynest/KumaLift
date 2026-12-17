package com.bearbones.kumalift.data.local

import com.bearbones.kumalift.core.ai.deleteAiChatImageFile
import com.bearbones.kumalift.core.media.PlatformExerciseMediaStorage
import com.bearbones.kumalift.core.media.deleteProgressPhotoFile
import com.bearbones.kumalift.core.util.IdGenerator
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.core.widget.KumaWidgetNotifier
import com.bearbones.kumalift.database.KumaDatabase
import com.bearbones.kumalift.domain.ai.AiActionProposal
import com.bearbones.kumalift.domain.ai.AiActionRiskLevel
import com.bearbones.kumalift.domain.ai.AiAuditLogEntry
import com.bearbones.kumalift.domain.ai.AiChatMessage
import com.bearbones.kumalift.domain.ai.AiChatRole
import com.bearbones.kumalift.domain.ai.AiChatThread
import com.bearbones.kumalift.domain.ai.AiMemoryCategory
import com.bearbones.kumalift.domain.ai.AiMemoryEntry
import com.bearbones.kumalift.domain.ai.AiNutritionCardData
import com.bearbones.kumalift.domain.ai.AiTaskExecutionSummary
import com.bearbones.kumalift.domain.ai.AiTaskStatus
import com.bearbones.kumalift.domain.ai.AiTaskStepState
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExerciseLoggingType
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.PersonalRecord
import com.bearbones.kumalift.domain.model.ProgressPhotoEntry
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.RoutineExerciseConfig
import com.bearbones.kumalift.domain.model.RoutineSetConfig
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.WorkoutExercise
import com.bearbones.kumalift.domain.model.WorkoutScheduleEvent
import com.bearbones.kumalift.domain.model.ScheduleStatus
import com.bearbones.kumalift.domain.model.MesocycleBlock
import com.bearbones.kumalift.domain.model.MesocycleStatus
import com.bearbones.kumalift.domain.model.DailyReadinessCheckIn
import com.bearbones.kumalift.domain.model.ReadinessRecommendation
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class KumaDatabaseRepository(
    private val database: KumaDatabase
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        prettyPrint = false
    }

    private val queries = database.kumaDatabaseQueries

    private fun notifyWidgets() {
        KumaWidgetNotifier.notifyWidgetDataChanged()
    }

    fun runInTransaction(block: () -> Unit) {
        database.transaction {
            block()
        }
    }

    // ==========================================
    // WORKOUTS
    // ==========================================

    fun getCompletedWorkouts(): List<Workout> {
        val workoutRows = queries.selectAllCompletedWorkouts().executeAsList()
        if (workoutRows.isEmpty()) return emptyList()
        val prSourceSetIds = queries.selectAllPrs().executeAsList().mapNotNull { it.sourceSetId }.toSet()
        val exercisesByWorkoutId = queries.selectAllCompletedWorkoutExercises()
            .executeAsList()
            .groupBy { it.workoutId }
        val setsByWorkoutExerciseId = queries.selectAllCompletedSets()
            .executeAsList()
            .groupBy { it.workoutExerciseId }

        return workoutRows.map { wRow ->
            val weRows = exercisesByWorkoutId[wRow.id].orEmpty()
            val exercises = weRows.map { weRow ->
                val setRows = setsByWorkoutExerciseId[weRow.id].orEmpty()
                val sets = setRows.map { sRow ->
                    SetLog(
                        id = sRow.id,
                        setNumber = sRow.setNumber.toInt(),
                        setType = try { SetType.valueOf(sRow.setType) } catch (_: Exception) { SetType.NORMAL },
                        weightKg = sRow.weightKg,
                        reps = sRow.reps?.toInt(),
                        rpe = sRow.rpe,
                        isCompleted = sRow.isCompleted == 1L,
                        isPr = sRow.isPr == 1L || prSourceSetIds.contains(sRow.id),
                        targetWeightKg = sRow.targetWeightKg,
                        targetReps = sRow.targetReps?.toInt(),
                        previousWeightKg = sRow.previousWeightKg,
                        previousReps = sRow.previousReps?.toInt(),
                        heartRateBpm = sRow.heartRateBpm?.toInt(),
                        restTimerSeconds = sRow.restTimerSeconds?.toInt(),
                        durationSeconds = sRow.durationSeconds?.toInt(),
                        targetDurationSeconds = sRow.targetDurationSeconds?.toInt(),
                        previousDurationSeconds = sRow.previousDurationSeconds?.toInt(),
                        implementCount = sRow.implementCount.toInt().coerceAtLeast(1),
                        previousImplementCount = sRow.previousImplementCount?.toInt()
                    )
                }

                val primaryMuscle = try { MuscleGroup.valueOf(weRow.primaryMuscle) } catch (_: Exception) { MuscleGroup.CHEST }
                val equipment = try { Equipment.valueOf(weRow.equipment) } catch (_: Exception) { Equipment.BARBELL }
                val movementType = try { MovementType.valueOf(weRow.movementType) } catch (_: Exception) { MovementType.COMPOUND }
                val loggingType = runCatching { ExerciseLoggingType.valueOf(weRow.loggingType.uppercase()) }.getOrNull()
                    ?: if (weRow.isIsometric == 1L) ExerciseLoggingType.TIME else ExerciseLoggingType.REPS

                val secMuscles = if (weRow.secondaryMuscles.isNotBlank()) {
                    weRow.secondaryMuscles.split(",").mapNotNull { token ->
                        try { MuscleGroup.valueOf(token.trim()) } catch (_: Exception) { null }
                    }.distinct()
                } else {
                    emptyList()
                }

                val (extractedSsId, cleanNote) = extractSupersetGroup(weRow.pinnedNote)
                val resolvedSupersetId = weRow.supersetGroupId?.takeIf { it.isNotBlank() } ?: extractedSsId
                val resolvedNotes = weRow.notes.ifBlank { cleanNote }
                val exModel = Exercise(
                    id = weRow.exerciseId,
                    name = weRow.exerciseName,
                    primaryMuscle = primaryMuscle,
                    subMuscle = weRow.subMuscle,
                    secondaryMuscles = secMuscles,
                    equipment = equipment,
                    equipmentDetail = weRow.equipmentDetail,
                    movementType = movementType,
                    pinnedNote = cleanNote,
                    loggingType = loggingType,
                    isIsometric = weRow.isIsometric == 1L
                )

                WorkoutExercise(
                    id = weRow.id,
                    exercise = exModel,
                    sets = sets,
                    notes = resolvedNotes,
                    restTimerSeconds = weRow.restTimerSeconds.toInt().coerceAtLeast(5),
                    supersetGroupId = resolvedSupersetId
                )
            }

            Workout(
                id = wRow.id,
                title = wRow.title,
                splitType = wRow.splitType,
                startTimeEpochMs = wRow.startTimeEpochMs,
                endTimeEpochMs = wRow.endTimeEpochMs,
                durationSeconds = wRow.durationSeconds,
                exercises = exercises,
                sessionRpe = wRow.sessionRpe,
                notes = wRow.notes ?: "",
                isFinished = wRow.isFinished == 1L,
                avgHeartRateBpm = wRow.avgHeartRateBpm?.toInt(),
                peakHeartRateBpm = wRow.peakHeartRateBpm?.toInt(),
                activeCaloriesKcal = wRow.activeCaloriesKcal
            )
        }
    }

    fun saveCompletedWorkout(workout: Workout) {
        val endMs = workout.endTimeEpochMs ?: currentEpochMillis()
        database.transaction {
            queries.insertWorkout(
                id = workout.id,
                title = workout.title,
                splitType = workout.splitType,
                startTimeEpochMs = workout.startTimeEpochMs,
                endTimeEpochMs = endMs,
                durationSeconds = workout.durationSeconds,
                sessionRpe = workout.sessionRpe,
                notes = workout.notes,
                isFinished = 1L,
                avgHeartRateBpm = workout.avgHeartRateBpm?.toLong(),
                peakHeartRateBpm = workout.peakHeartRateBpm?.toLong(),
                activeCaloriesKcal = workout.activeCaloriesKcal
            )
            queries.updateWorkoutById(
                title = workout.title,
                splitType = workout.splitType,
                startTimeEpochMs = workout.startTimeEpochMs,
                endTimeEpochMs = endMs,
                durationSeconds = workout.durationSeconds,
                sessionRpe = workout.sessionRpe,
                notes = workout.notes,
                isFinished = 1L,
                avgHeartRateBpm = workout.avgHeartRateBpm?.toLong(),
                peakHeartRateBpm = workout.peakHeartRateBpm?.toLong(),
                activeCaloriesKcal = workout.activeCaloriesKcal,
                id = workout.id
            )

            // Remove existing associations if updating
            queries.deleteSetsByWorkoutId(workout.id)
            queries.deleteWorkoutExercisesByWorkoutId(workout.id)

            workout.exercises.forEachIndexed { orderIndex, we ->
                val effectiveType = we.exercise.effectiveLoggingType()
                queries.insertWorkoutExercise(
                    id = we.id,
                    workoutId = workout.id,
                    exerciseId = we.exercise.id,
                    exerciseName = we.exercise.name,
                    primaryMuscle = we.exercise.primaryMuscle.name,
                    equipment = we.exercise.equipment.name,
                    movementType = we.exercise.movementType.name,
                    orderIndex = orderIndex.toLong(),
                    pinnedNote = formatNoteWithSuperset(we.notes.ifBlank { we.exercise.pinnedNote }, we.supersetGroupId),
                    isIsometric = if (effectiveType == ExerciseLoggingType.TIME) 1L else 0L,
                    loggingType = effectiveType.name,
                    secondaryMuscles = we.exercise.secondaryMuscles.joinToString(",") { it.name },
                    subMuscle = we.exercise.subMuscle.trim(),
                    equipmentDetail = we.exercise.equipmentDetail.trim(),
                    restTimerSeconds = we.restTimerSeconds.coerceAtLeast(5).toLong(),
                    supersetGroupId = we.supersetGroupId,
                    notes = we.notes
                )

                we.sets.forEach { set ->
                    queries.insertSet(
                        id = set.id,
                        workoutExerciseId = we.id,
                        workoutId = workout.id,
                        setNumber = set.setNumber.toLong(),
                        setType = set.setType.name,
                        weightKg = set.weightKg,
                        reps = set.reps?.toLong(),
                        isCompleted = if (set.isCompleted) 1L else 0L,
                        rpe = set.rpe,
                        rir = null,
                        targetWeightKg = set.targetWeightKg,
                        targetReps = set.targetReps?.toLong(),
                        previousWeightKg = set.previousWeightKg,
                        previousReps = set.previousReps?.toLong(),
                        heartRateBpm = set.heartRateBpm?.toLong(),
                        completedAtEpochMs = if (set.isCompleted) currentEpochMillis() else null,
                        isPr = if (set.isPr) 1L else 0L,
                        durationSeconds = set.durationSeconds?.toLong(),
                        implementCount = set.implementCount.coerceAtLeast(1).toLong(),
                        restTimerSeconds = set.restTimerSeconds?.toLong(),
                        targetDurationSeconds = set.targetDurationSeconds?.toLong(),
                        previousDurationSeconds = set.previousDurationSeconds?.toLong(),
                        previousImplementCount = set.previousImplementCount?.toLong()
                    )
                }
            }
        }
        notifyWidgets()
    }

    fun deleteWorkout(workoutId: String) {
        val now = currentEpochMillis()
        database.transaction {
            queries.clearScheduleLinkedWorkoutRef(now, workoutId)
            queries.deleteSetsByWorkoutId(workoutId)
            queries.deleteWorkoutExercisesByWorkoutId(workoutId)
            queries.deleteWorkout(workoutId)
        }
        notifyWidgets()
    }

    // ==========================================
    // ACTIVE WORKOUT PERSISTENCE
    // ==========================================

    fun saveActiveWorkout(workout: Workout?) {
        if (workout == null) {
            queries.clearActiveWorkout()
        } else {
            val jsonStr = json.encodeToString(workout)
            queries.insertActiveWorkout(jsonStr, currentEpochMillis())
        }
        notifyWidgets()
    }

    fun loadActiveWorkout(staleWorkoutHours: Int): Workout? {
        val row = queries.selectActiveWorkout().executeAsOneOrNull() ?: return null
        val now = currentEpochMillis()
        val maxAgeMs = staleWorkoutHours * 3600000L
        if (now - row.lastUpdatedEpochMs > maxAgeMs) {
            queries.clearActiveWorkout()
            return null
        }
        return try {
            json.decodeFromString<Workout>(row.workoutJson)
        } catch (_: Exception) {
            queries.clearActiveWorkout()
            null
        }
    }

    fun clearActiveWorkout() {
        queries.clearActiveWorkout()
        notifyWidgets()
    }

    // ==========================================
    // PERSONAL RECORDS
    // ==========================================

    fun getAllPersonalRecords(
        dateFormat: com.bearbones.kumalift.domain.model.DateFormatPreference =
            com.bearbones.kumalift.domain.model.DateFormatPreference.SYSTEM,
        language: com.bearbones.kumalift.domain.model.AppLanguage =
            com.bearbones.kumalift.domain.model.AppLanguage.SYSTEM
    ): List<PersonalRecord> {
        return queries.selectAllPrs().executeAsList().map { row ->
            PersonalRecord(
                exerciseId = row.exerciseId,
                exerciseName = row.exerciseName,
                weightKg = row.weightKg,
                reps = row.reps.toInt(),
                estimated1RmKg = row.estimated1RmKg,
                dateAchieved = com.bearbones.kumalift.core.util.formatShortEpochDate(row.dateAchievedEpochMs, dateFormat, language),
                deltaWeightKg = row.deltaWeightKg,
                prTier = row.prTier,
                dateAchievedEpochMs = row.dateAchievedEpochMs,
                sourceSetId = row.sourceSetId,
                durationSeconds = row.durationSeconds?.toInt(),
                implementCount = row.implementCount.toInt().coerceAtLeast(1)
            )
        }
    }

    fun savePersonalRecord(pr: PersonalRecord) {
        val timestamp = if (pr.dateAchievedEpochMs > 0L) pr.dateAchievedEpochMs else currentEpochMillis()
        val isTimed = pr.isTimedPr || com.bearbones.kumalift.domain.model.PersonalRecord.isTimedPrTier(pr.prTier)
        val tierSlug = pr.prTier.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "pr" }
        val impl = pr.implementCount.coerceIn(1, 2)
        val implSeg = if (impl > 1) "_$impl" else ""
        val prId = when {
            isTimed -> "pr_${pr.exerciseId}${if (pr.weightKg > 0.0) implSeg else ""}_max_hold"
            pr.prTier == "Max Reps PR" || pr.prTier == "Set Vol PR" || pr.prTier == "e1RM PR" ->
                "pr_${pr.exerciseId}${implSeg}_$tierSlug"
            else -> "pr_${pr.exerciseId}${implSeg}_${pr.reps}_$tierSlug"
        }
        val normalizedTier = if (isTimed) {
            com.bearbones.kumalift.domain.model.PersonalRecord.TIER_MAX_HOLD
        } else {
            pr.prTier
        }
        database.transaction {
            if (isTimed) {
                queries.deletePr("pr_${pr.exerciseId}_duration_pr")
            }
            queries.insertPr(
                id = prId,
                exerciseId = pr.exerciseId,
                exerciseName = pr.exerciseName,
                weightKg = pr.weightKg,
                reps = pr.reps.toLong(),
                estimated1RmKg = pr.estimated1RmKg,
                dateAchievedEpochMs = timestamp,
                deltaWeightKg = pr.deltaWeightKg,
                prTier = normalizedTier,
                sourceSetId = pr.sourceSetId,
                durationSeconds = pr.durationSeconds?.toLong(),
                implementCount = pr.implementCount.coerceAtLeast(1).toLong()
            )
        }
        notifyWidgets()
    }

    fun reconcileExerciseSetPrFlags(exerciseId: String, prSetIds: Set<String>) {
        database.transaction {
            queries.clearSetsIsPrForExercise(exerciseId)
            prSetIds.forEach { setId ->
                queries.markSetAsPrById(setId)
            }
        }
        notifyWidgets()
    }

    fun deletePersonalRecordBySourceSet(sourceSetId: String) {
        queries.deletePrBySourceSet(sourceSetId)
        notifyWidgets()
    }

    fun deletePersonalRecordsForExercise(exerciseId: String) {
        queries.deletePrsByExerciseId(exerciseId)
        notifyWidgets()
    }

    private fun formatDateEpoch(epochMs: Long): String =
        com.bearbones.kumalift.core.util.formatShortEpochDate(epochMs)

    // ==========================================
    // CUSTOM EXERCISES
    // ==========================================

    fun getAllCustomExercises(): List<Exercise> {
        return queries.selectAllCustomExercises().executeAsList().map { row ->
            val pm = try { MuscleGroup.valueOf(row.primaryMuscle) } catch (_: Exception) { MuscleGroup.CHEST }
            val eq = try { Equipment.valueOf(row.equipment) } catch (_: Exception) { Equipment.BARBELL }
            val mt = try { MovementType.valueOf(row.movementType) } catch (_: Exception) { MovementType.COMPOUND }

            val secMuscles = if (row.secondaryMuscles.isNotBlank()) {
                row.secondaryMuscles.split(",").mapNotNull { name ->
                    try { MuscleGroup.valueOf(name.trim()) } catch (_: Exception) { null }
                }
            } else emptyList()

            val steps = try {
                if (row.instructionStepsJson.isNotBlank() && row.instructionStepsJson != "[]") {
                    json.decodeFromString<List<String>>(row.instructionStepsJson)
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                } else emptyList()
            } catch (_: Exception) {
                emptyList()
            }

            val mediaPath = row.customMediaPath?.trim()?.takeIf { it.isNotBlank() }

            Exercise(
                id = row.id,
                name = row.name,
                primaryMuscle = pm,
                subMuscle = row.customMuscleLabel,
                secondaryMuscles = secMuscles,
                secondaryMuscleDetails = row.customSecondaryMuscles,
                equipment = eq,
                equipmentDetail = row.customEquipmentLabel,
                movementType = mt,
                description = row.description,
                instructionSteps = steps,
                defaultIncrementKg = row.defaultIncrementKg,
                gifUrl = mediaPath,
                thumbnailUrl = mediaPath,
                pinnedNote = row.pinnedNote ?: "",
                loggingType = runCatching { ExerciseLoggingType.valueOf(row.loggingType.uppercase()) }.getOrNull()
                    ?: if (row.isIsometric == 1L) ExerciseLoggingType.TIME else ExerciseLoggingType.REPS,
                isIsometric = row.isIsometric == 1L
            )
        }
    }

    fun getAllCustomExerciseMediaPaths(): Set<String> {
        return queries.selectAllCustomExercises()
            .executeAsList()
            .mapNotNull { it.customMediaPath?.trim()?.takeIf { p -> p.isNotBlank() } }
            .toSet()
    }

    fun saveCustomExercise(exercise: Exercise) {
        val effectiveType = exercise.effectiveLoggingType()
        val preservedCreatedAt = queries.selectAllCustomExercises()
            .executeAsList()
            .firstOrNull { it.id == exercise.id }
            ?.createdAtEpochMs
            ?: currentEpochMillis()
        val cleanSteps = exercise.instructionSteps.map { it.trim() }.filter { it.isNotBlank() }
        val mediaPath = (exercise.gifUrl ?: exercise.thumbnailUrl)
            ?.trim()
            ?.takeIf { it.isNotBlank() && !com.bearbones.kumalift.core.media.CustomExerciseMediaValidator.isBuiltInAssetPath(it) }
        queries.insertCustomExercise(
            id = exercise.id,
            name = exercise.name,
            primaryMuscle = exercise.primaryMuscle.name,
            secondaryMuscles = exercise.secondaryMuscles.joinToString(",") { it.name },
            equipment = exercise.equipment.name,
            movementType = exercise.movementType.name,
            defaultIncrementKg = exercise.defaultIncrementKg,
            pinnedNote = exercise.pinnedNote,
            createdAtEpochMs = preservedCreatedAt,
            isIsometric = if (effectiveType == ExerciseLoggingType.TIME) 1L else 0L,
            loggingType = effectiveType.name,
            description = exercise.description.trim(),
            customMuscleLabel = exercise.subMuscle.trim(),
            customSecondaryMuscles = exercise.secondaryMuscleDetails.trim(),
            customEquipmentLabel = exercise.equipmentDetail.trim(),
            instructionStepsJson = json.encodeToString(cleanSteps),
            customMediaPath = mediaPath,
            customMediaIsAnimated = if (exercise.hasAnimatedCustomMedia()) 1L else 0L
        )
    }

    fun deleteCustomExercise(id: String) {
        database.transaction {
            queries.deleteRoutineExercisesByExerciseId(id)
            queries.deleteExerciseNote(id)
            queries.deleteCustomExercise(id)
        }
    }

    fun getAllExerciseNotes(): Map<String, String> {
        return queries.selectAllExerciseNotes().executeAsList().associate { it.exerciseId to it.pinnedNote }
    }

    fun saveExercisePinnedNote(exerciseId: String, note: String) {
        if (note.isBlank()) {
            queries.deleteExerciseNote(exerciseId)
        } else {
            queries.insertOrReplaceExerciseNote(exerciseId, note, currentEpochMillis())
        }
    }

    // ==========================================
    // ROUTINES
    // ==========================================

    fun getAllCustomRoutines(exerciseLookup: (String) -> Exercise?): List<RoutineBlueprint> {
        val routineRows = queries.selectAllRoutines().executeAsList()
        if (routineRows.isEmpty()) return emptyList()
        val exercisesByRoutineId = queries.selectAllRoutineExercises()
            .executeAsList()
            .groupBy { it.routineId }
        return routineRows.map { rRow ->
            mapRoutineRow(rRow, exercisesByRoutineId[rRow.id].orEmpty(), exerciseLookup)
        }
    }

    fun getRoutinesForProgram(programId: String, exerciseLookup: (String) -> Exercise?): List<RoutineBlueprint> {
        val routineRows = queries.selectRoutinesByProgram(programId).executeAsList()
        return routineRows.map { rRow ->
            val reRows = queries.selectRoutineExercises(rRow.id).executeAsList()
            mapRoutineRow(rRow, reRows, exerciseLookup)
        }
    }

    private fun mapRoutineRow(
        rRow: com.bearbones.kumalift.database.Routines,
        reRows: List<com.bearbones.kumalift.database.Routine_exercises>,
        exerciseLookup: (String) -> Exercise?
    ): RoutineBlueprint {
        val configs = reRows.mapNotNull { reRow ->
            val ex = exerciseLookup(reRow.exerciseId) ?: return@mapNotNull null
            val ssId = if (reRow.id.contains("__SS_")) reRow.id.substringAfter("__SS_") else null
            val sets: List<RoutineSetConfig> = try {
                if (reRow.setConfigsJson.isNotBlank()) {
                    json.decodeFromString(reRow.setConfigsJson)
                } else emptyList()
            } catch (_: Exception) {
                emptyList()
            }
            RoutineExerciseConfig(
                exercise = ex,
                targetSets = reRow.targetSets.toInt(),
                targetReps = reRow.targetReps?.toInt(),
                targetWeightKg = reRow.targetWeightKg,
                restTimerSeconds = reRow.restTimerSeconds.toInt(),
                supersetGroupId = ssId,
                setConfigs = sets,
                targetDurationSeconds = reRow.targetDurationSeconds?.toInt(),
                targetImplementCount = reRow.targetImplementCount.toInt().coerceAtLeast(1)
            )
        }
        val exercises = configs.map { it.exercise }
        val scheduledDays = rRow.scheduledDays.split(",").mapNotNull { it.trim().toIntOrNull() }

        return RoutineBlueprint(
            id = rRow.id,
            programId = rRow.programId,
            title = rRow.title,
            splitCategory = rRow.splitCategory,
            muscleFocus = rRow.muscleFocus,
            estimatedDurationMinutes = rRow.estimatedDurationMinutes.toInt(),
            targetRpeTier = rRow.targetRpeTier,
            exerciseTemplates = exercises,
            exerciseConfigs = configs,
            plannedSetsPerExercise = rRow.plannedSetsPerExercise.toInt(),
            scheduledDays = scheduledDays,
            presetKey = rRow.presetKey,
            isUserRenamed = rRow.isUserRenamed == 1L,
            sharedByCreator = rRow.sharedByCreator,
            sharedSourceTitle = rRow.sharedSourceTitle
        )
    }

    fun saveCustomRoutine(routine: RoutineBlueprint) {
        val scheduledDaysCsv = routine.scheduledDays.joinToString(",")
        val renamedFlag = if (routine.isUserRenamed) 1L else 0L
        database.transaction {
            queries.insertRoutine(
                id = routine.id,
                programId = routine.programId,
                title = routine.title,
                splitCategory = routine.splitCategory,
                muscleFocus = routine.muscleFocus,
                estimatedDurationMinutes = routine.estimatedDurationMinutes.toLong(),
                targetRpeTier = routine.targetRpeTier,
                plannedSetsPerExercise = routine.plannedSetsPerExercise.toLong(),
                isCustom = 1L,
                createdAtEpochMs = currentEpochMillis(),
                scheduledDays = scheduledDaysCsv,
                presetKey = routine.presetKey,
                isUserRenamed = renamedFlag,
                sharedByCreator = routine.sharedByCreator,
                sharedSourceTitle = routine.sharedSourceTitle
            )
            queries.updateRoutineById(
                programId = routine.programId,
                title = routine.title,
                splitCategory = routine.splitCategory,
                muscleFocus = routine.muscleFocus,
                estimatedDurationMinutes = routine.estimatedDurationMinutes.toLong(),
                targetRpeTier = routine.targetRpeTier,
                plannedSetsPerExercise = routine.plannedSetsPerExercise.toLong(),
                isCustom = 1L,
                scheduledDays = scheduledDaysCsv,
                presetKey = routine.presetKey,
                isUserRenamed = renamedFlag,
                sharedByCreator = routine.sharedByCreator,
                sharedSourceTitle = routine.sharedSourceTitle,
                id = routine.id
            )

            val configs = routine.effectiveConfigs
            queries.deleteRoutineExercises(routine.id)
            configs.forEachIndexed { orderIndex, cfg ->
                val ssSuffix = if (cfg.supersetGroupId != null) "__SS_${cfg.supersetGroupId}" else ""
                val setsJson = try {
                    json.encodeToString(cfg.effectiveSets)
                } catch (_: Exception) {
                    ""
                }
                val isTimed = cfg.exercise.effectiveLoggingType() == ExerciseLoggingType.TIME
                queries.insertRoutineExercise(
                    id = "${routine.id}_${cfg.exercise.id}_${orderIndex}$ssSuffix",
                    routineId = routine.id,
                    exerciseId = cfg.exercise.id,
                    orderIndex = orderIndex.toLong(),
                    targetSets = cfg.effectiveSets.size.toLong(),
                    targetReps = if (isTimed) null else (cfg.targetReps ?: 8).toLong(),
                    targetWeightKg = cfg.targetWeightKg,
                    restTimerSeconds = cfg.restTimerSeconds.toLong(),
                    setConfigsJson = setsJson,
                    targetDurationSeconds = if (isTimed) (cfg.targetDurationSeconds ?: 45).toLong() else null,
                    targetImplementCount = cfg.targetImplementCount.coerceAtLeast(1).toLong()
                )
            }
        }
        notifyWidgets()
    }

    private fun formatNoteWithSuperset(note: String, supersetGroupId: String?): String {
        val clean = extractSupersetGroup(note).second
        return if (supersetGroupId != null) {
            "[SS:$supersetGroupId] $clean".trim()
        } else {
            clean
        }
    }

    private fun extractSupersetGroup(rawNote: String?): Pair<String?, String> {
        if (rawNote == null) return null to ""
        val regex = Regex("^\\[SS:([a-zA-Z0-9_-]+)\\]\\s*(.*)", RegexOption.DOT_MATCHES_ALL)
        val match = regex.find(rawNote)
        return if (match != null) {
            match.groupValues[1] to match.groupValues[2]
        } else {
            null to rawNote
        }
    }

    fun deleteCustomRoutine(id: String) {
        val now = currentEpochMillis()
        database.transaction {
            queries.clearScheduleRoutineRef(now, id)
            queries.deleteRoutineExercises(id)
            queries.deleteRoutine(id)
        }
        notifyWidgets()
    }

    fun deleteCustomRoutinesForProgram(programId: String) {
        val now = currentEpochMillis()
        database.transaction {
            val routinesInProgram = queries.selectRoutinesByProgram(programId).executeAsList()
            routinesInProgram.forEach { r ->
                queries.clearScheduleRoutineRef(now, r.id)
                queries.deleteRoutineExercises(r.id)
            }
            queries.deleteRoutinesByProgram(programId)
        }
        notifyWidgets()
    }

    // ==========================================
    // TRAINING PROGRAMS
    // ==========================================

    private fun parseActiveDays(raw: String): List<Int> {
        val days = raw.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.distinct().sorted()
        return days.ifEmpty { listOf(1, 3, 5) }
    }

    private fun formatActiveDays(days: List<Int>): String {
        return days.filter { it in 1..7 }.distinct().sorted().joinToString(",")
    }

    fun getAllTrainingPrograms(): List<TrainingProgram> {
        val rows = queries.selectAllTrainingPrograms().executeAsList()
        return rows.map { row ->
            val goal = try {
                TrainingGoal.valueOf(row.category)
            } catch (_: Exception) {
                TrainingGoal.HYPERTROPHY
            }
            TrainingProgram(
                id = row.id,
                name = row.name,
                description = row.description,
                category = goal,
                targetDaysPerWeek = row.targetDaysPerWeek.toInt(),
                activeDays = parseActiveDays(row.activeDays),
                isDefault = row.isDefault == 1L,
                createdAtEpochMs = row.createdAtEpochMs,
                presetKey = row.presetKey,
                isUserRenamed = row.isUserRenamed == 1L
            )
        }
    }

    fun saveTrainingProgram(program: TrainingProgram) {
        queries.insertTrainingProgram(
            id = program.id,
            name = program.name,
            description = program.description,
            category = program.category.name,
            targetDaysPerWeek = program.targetDaysPerWeek.toLong(),
            activeDays = formatActiveDays(program.activeDays),
            isDefault = if (program.isDefault) 1L else 0L,
            createdAtEpochMs = if (program.createdAtEpochMs > 0L) program.createdAtEpochMs else currentEpochMillis(),
            presetKey = program.presetKey,
            isUserRenamed = if (program.isUserRenamed) 1L else 0L
        )
        notifyWidgets()
    }

    fun deleteTrainingProgram(id: String) {
        database.transaction {
            deleteCustomRoutinesForProgram(id)
            queries.deleteTrainingProgram(id)
        }
        notifyWidgets()
    }

    fun clearAllTrainingPrograms() {
        queries.clearAllTrainingPrograms()
        notifyWidgets()
    }

    // ==========================================
    // USER SETTINGS
    // ==========================================

    fun loadUserSettings(): UserSettings? {
        val row = queries.selectUserSettings().executeAsOneOrNull() ?: return null
        return try {
            val migrated = SettingsMigration.migrateJson(row.settingsJson)
            json.decodeFromString<UserSettings>(migrated)
        } catch (_: Exception) {
            null
        }
    }

    fun saveUserSettings(settings: UserSettings) {
        val jsonStr = json.encodeToString(settings)
        queries.insertUserSettings(jsonStr, settings.settingsVersion.toLong(), currentEpochMillis())
        notifyWidgets()
    }

    // ==========================================
    // BACKUP, SAFETY SNAPSHOT & DANGER ZONE
    // ==========================================

    fun saveSafetySnapshot(payloadJson: String) {
        val id = IdGenerator.nextId("snap")
        queries.insertSafetySnapshot(id, currentEpochMillis(), payloadJson)
    }

    fun getLatestSafetySnapshot(): String? {
        return queries.selectLatestSafetySnapshot().executeAsOneOrNull()
    }

    /**
     * Clears only the workout/routine/settings data managed by JSON backups so ImportMode.REPLACE
     * never destroys local-only AI chat transcripts or private progress photos.
     */
    fun wipeBackupManagedData(seedDefaultProgram: Boolean = true) {
        database.transaction {
            queries.clearAllSets()
            queries.clearAllWorkoutExercises()
            queries.clearAllWorkouts()
            queries.clearAllPersonalRecords()
            queries.clearAllRoutineExercises()
            queries.clearAllRoutines()
            queries.clearAllCustomExercises()
            queries.clearAllExerciseNotes()
            queries.clearAllBodyweightLog()
            queries.clearActiveWorkout()
            queries.clearAllTrainingPrograms()
            queries.clearAllWorkoutScheduleEvents()
            queries.clearAllMesocycles()
            queries.clearAllDailyReadiness()
            if (seedDefaultProgram) {
                saveTrainingProgram(TrainingProgram.DEFAULT_HYPERTROPHY)
            }
        }
        notifyWidgets()
    }

    fun wipeAllUserData() {
        val aiImagePaths = queries.selectAllAiChatMessages()
            .executeAsList()
            .flatMap { it.toDomain().effectiveImagePaths }
            .distinct()
        val progressPhotoPaths = queries.selectAllProgressPhotos()
            .executeAsList()
            .map { it.imagePath }
            .distinct()
        val customExerciseMediaPaths = getAllCustomExerciseMediaPaths()
        database.transaction {
            queries.clearAllSets()
            queries.clearAllWorkoutExercises()
            queries.clearAllWorkouts()
            queries.clearAllPersonalRecords()
            queries.clearAllRoutineExercises()
            queries.clearAllRoutines()
            queries.clearAllCustomExercises()
            queries.clearAllExerciseNotes()
            queries.clearAllBodyweightLog()
            queries.clearActiveWorkout()
            queries.clearAllTrainingPrograms()
            queries.clearAllWorkoutScheduleEvents()
            queries.clearAllMesocycles()
            queries.clearAllDailyReadiness()
            queries.clearAllAiChatMessages()
            queries.clearAllAiChatThreads()
            queries.clearAllAiMemories()
            queries.clearAllAiTaskRuns()
            queries.clearAllAiAuditLogs()
            queries.clearAllProgressPhotos()
            queries.clearAllSafetySnapshots()
            saveTrainingProgram(TrainingProgram.DEFAULT_HYPERTROPHY)
        }
        aiImagePaths.forEach { deleteAiChatImageFile(it) }
        progressPhotoPaths.forEach { deleteProgressPhotoFile(it) }
        customExerciseMediaPaths.forEach { PlatformExerciseMediaStorage.deleteMediaFile(it) }
        notifyWidgets()
    }

    fun clearWorkoutHistoryOnly() {
        val now = currentEpochMillis()
        database.transaction {
            queries.clearAllScheduleLinkedWorkoutRefs(now)
            queries.clearAllSets()
            queries.clearAllWorkoutExercises()
            queries.clearAllWorkouts()
            queries.clearAllPersonalRecords()
            queries.clearActiveWorkout()
        }
        notifyWidgets()
    }

    // ==========================================
    // WORKOUT SCHEDULE EVENTS
    // ==========================================

    fun getAllScheduleEvents(): List<WorkoutScheduleEvent> {
        return queries.selectAllScheduleEvents().executeAsList().map { it.toDomain() }
    }

    fun getScheduleEventById(id: String): WorkoutScheduleEvent? {
        return queries.selectScheduleEventById(id).executeAsOneOrNull()?.toDomain()
    }

    fun insertScheduleEvent(event: WorkoutScheduleEvent) {
        val validLinkedWorkoutId = event.linkedWorkoutId?.takeIf {
            queries.selectWorkoutById(it).executeAsOneOrNull() != null
        }
        queries.insertScheduleEvent(
            id = event.id,
            routineId = event.routineId,
            scheduledDate = event.scheduledDate,
            status = event.status.name,
            linkedWorkoutId = validLinkedWorkoutId,
            routineTitleSnapshot = event.routineTitleSnapshot,
            splitTypeSnapshot = event.splitTypeSnapshot,
            notes = event.notes,
            createdAtEpochMs = event.createdAtEpochMs,
            updatedAtEpochMs = event.updatedAtEpochMs
        )
        notifyWidgets()
    }

    fun updateScheduleEventDate(id: String, newDate: String, updatedAtEpochMs: Long = currentEpochMillis()) {
        queries.updateScheduleEventDate(
            scheduledDate = newDate,
            updatedAtEpochMs = updatedAtEpochMs,
            id = id
        )
        notifyWidgets()
    }

    fun updateScheduleEventNotes(id: String, notes: String?, updatedAtEpochMs: Long = currentEpochMillis()) {
        queries.updateScheduleEventNotes(
            notes = notes,
            updatedAtEpochMs = updatedAtEpochMs,
            id = id
        )
    }

    fun updateScheduleEventStatus(
        id: String,
        status: ScheduleStatus,
        linkedWorkoutId: String? = null,
        updatedAtEpochMs: Long = currentEpochMillis()
    ) {
        val validLinkedWorkoutId = linkedWorkoutId?.takeIf {
            queries.selectWorkoutById(it).executeAsOneOrNull() != null
        }
        queries.updateScheduleEventStatus(
            status = status.name,
            linkedWorkoutId = validLinkedWorkoutId,
            updatedAtEpochMs = updatedAtEpochMs,
            id = id
        )
        notifyWidgets()
    }

    fun deleteScheduleEvent(id: String) {
        queries.deleteScheduleEvent(id)
        notifyWidgets()
    }

    fun clearAllWorkoutScheduleEvents() {
        queries.clearAllWorkoutScheduleEvents()
        notifyWidgets()
    }

    private fun com.bearbones.kumalift.database.Workout_schedule_events.toDomain(): WorkoutScheduleEvent {
        return WorkoutScheduleEvent(
            id = id,
            routineId = routineId,
            scheduledDate = scheduledDate,
            status = try { ScheduleStatus.valueOf(status) } catch (_: Exception) { ScheduleStatus.PLANNED },
            linkedWorkoutId = linkedWorkoutId,
            routineTitleSnapshot = routineTitleSnapshot,
            splitTypeSnapshot = splitTypeSnapshot,
            notes = notes,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs
        )
    }

    // ==========================================
    // MESOCYCLES
    // ==========================================

    fun getAllMesocycles(): List<MesocycleBlock> {
        return queries.selectAllMesocycles().executeAsList().map { it.toDomain() }
    }

    fun insertOrReplaceMesocycle(block: MesocycleBlock) {
        queries.insertOrReplaceMesocycle(
            id = block.id,
            name = block.name,
            programId = block.programId,
            totalWeeks = block.totalWeeks.toLong(),
            currentWeek = block.currentWeek.toLong(),
            deloadWeek = block.deloadWeek.toLong(),
            isDeloadActive = if (block.isDeloadActive) 1L else 0L,
            startDateEpochMs = block.startDateEpochMs,
            endDateEpochMs = block.endDateEpochMs,
            status = block.status.name,
            notes = block.notes,
            createdAtEpochMs = if (block.createdAtEpochMs > 0L) block.createdAtEpochMs else currentEpochMillis()
        )
    }

    fun updateMesocycleWeek(id: String, currentWeek: Int, isDeloadActive: Boolean) {
        queries.updateMesocycleWeek(
            currentWeek = currentWeek.toLong(),
            isDeloadActive = if (isDeloadActive) 1L else 0L,
            id = id
        )
    }

    fun updateMesocycleStatus(id: String, status: MesocycleStatus, endDateEpochMs: Long?) {
        queries.updateMesocycleStatus(
            status = status.name,
            endDateEpochMs = endDateEpochMs,
            id = id
        )
    }

    fun deleteMesocycle(id: String) {
        queries.deleteMesocycle(id)
    }

    fun clearAllMesocycles() {
        queries.clearAllMesocycles()
    }

    fun getAllDailyReadiness(): List<DailyReadinessCheckIn> {
        return queries.selectAllReadinessCheckIns().executeAsList().map { it.toDomain() }
    }

    fun insertOrReplaceDailyReadiness(checkIn: DailyReadinessCheckIn) {
        queries.insertOrReplaceReadiness(
            id = checkIn.id,
            dateString = checkIn.dateString,
            sleepScore = checkIn.sleepScore.toLong(),
            sorenessScore = checkIn.sorenessScore.toLong(),
            energyScore = checkIn.energyScore.toLong(),
            stressScore = checkIn.stressScore.toLong(),
            overallPercentage = checkIn.overallPercentage.toLong(),
            recommendation = checkIn.recommendation.name,
            notes = checkIn.notes,
            createdAtEpochMs = if (checkIn.createdAtEpochMs > 0L) checkIn.createdAtEpochMs else currentEpochMillis()
        )
    }

    fun deleteDailyReadinessById(id: String) {
        queries.deleteReadinessById(id)
    }

    fun clearAllDailyReadiness() {
        queries.clearAllDailyReadiness()
    }

    private fun com.bearbones.kumalift.database.Daily_readiness.toDomain(): DailyReadinessCheckIn {
        return DailyReadinessCheckIn(
            id = id,
            dateString = dateString,
            sleepScore = sleepScore.toInt(),
            sorenessScore = sorenessScore.toInt(),
            energyScore = energyScore.toInt(),
            stressScore = stressScore.toInt(),
            overallPercentage = overallPercentage.toInt(),
            recommendation = try { ReadinessRecommendation.valueOf(recommendation) } catch (_: Exception) { ReadinessRecommendation.MODERATE_LOAD },
            notes = notes,
            createdAtEpochMs = createdAtEpochMs
        )
    }

    private fun com.bearbones.kumalift.database.Mesocycles.toDomain(): MesocycleBlock {
        return MesocycleBlock(
            id = id,
            name = name,
            programId = programId,
            totalWeeks = totalWeeks.toInt(),
            currentWeek = currentWeek.toInt(),
            deloadWeek = deloadWeek.toInt(),
            isDeloadActive = isDeloadActive == 1L,
            startDateEpochMs = startDateEpochMs,
            endDateEpochMs = endDateEpochMs,
            status = try { MesocycleStatus.valueOf(status) } catch (_: Exception) { MesocycleStatus.ACTIVE },
            notes = notes,
            createdAtEpochMs = createdAtEpochMs
        )
    }

    // ==========================================
    // KUMA AI CHAT THREADS & MESSAGES
    // ==========================================

    private fun com.bearbones.kumalift.database.Ai_chat_messages.toDomain(): AiChatMessage {
        val steps = try {
            json.decodeFromString<List<String>>(stepLogsJson)
        } catch (_: Exception) {
            emptyList()
        }
        val decodedImages = try {
            json.decodeFromString<List<String>>(imagePathsJson)
        } catch (_: Exception) {
            emptyList()
        }.ifEmpty { listOfNotNull(imagePath) }
        val proposal = rowProposal(proposalJson)
        val nutrition = nutritionJson?.takeIf { it.isNotBlank() }?.let { raw ->
            try { json.decodeFromString<AiNutritionCardData>(raw) } catch (_: Exception) { null }
        }
        val taskExec = taskExecutionJson?.takeIf { it.isNotBlank() }?.let { raw ->
            try { json.decodeFromString<AiTaskExecutionSummary>(raw) } catch (_: Exception) { null }
        }
        return AiChatMessage(
            id = id,
            role = try { AiChatRole.valueOf(role) } catch (_: Exception) { AiChatRole.ASSISTANT },
            text = messageText,
            threadId = threadId,
            imagePath = decodedImages.firstOrNull() ?: imagePath,
            imagePaths = decodedImages,
            stepLogs = steps,
            proposal = proposal,
            nutritionCard = nutrition,
            taskExecution = taskExec,
            isError = isError == 1L,
            createdAtEpochMs = createdAtEpochMs
        )
    }

    private fun rowProposal(raw: String?): AiActionProposal? =
        raw?.takeIf { it.isNotBlank() }?.let {
            try { json.decodeFromString<AiActionProposal>(it) } catch (_: Exception) { null }
        }

    fun getAllAiChatThreads(): List<AiChatThread> {
        val threads = queries.selectAllAiChatThreads().executeAsList().map { row ->
            AiChatThread(
                id = row.id,
                title = row.title,
                contextSummary = row.contextSummary,
                messageCount = row.messageCount.toInt(),
                createdAtEpochMs = row.createdAtEpochMs,
                updatedAtEpochMs = row.updatedAtEpochMs
            )
        }.toMutableList()

        // Backfill legacy pre-thread messages automatically on upgrade so existing chat history isn't lost
        val knownIds = threads.mapTo(mutableSetOf()) { it.id }
        val orphansByThread = getAllAiChatMessages()
            .filter { it.threadId !in knownIds && it.threadId != ACTIVE_AI_THREAD_STATE_ID }
            .groupBy { it.threadId }
        if (orphansByThread.isNotEmpty()) {
            orphansByThread.forEach { (tid, msgs) ->
                val firstUserText = msgs.firstOrNull { it.role == AiChatRole.USER && it.text.isNotBlank() }?.text
                val synthesized = AiChatThread(
                    id = tid,
                    title = (firstUserText ?: "Kuma AI").trim().take(48),
                    contextSummary = msgs.filter { !it.isError && it.text.isNotBlank() }
                        .takeLast(4)
                        .joinToString(" | ") { "${it.role.name.lowercase()}: ${it.text.trim().take(60)}" }
                        .take(240),
                    messageCount = msgs.size,
                    createdAtEpochMs = msgs.minOfOrNull { it.createdAtEpochMs } ?: currentEpochMillis(),
                    updatedAtEpochMs = msgs.maxOfOrNull { it.createdAtEpochMs } ?: currentEpochMillis()
                )
                saveAiChatThread(synthesized)
                threads.add(synthesized)
            }
            threads.sortByDescending { it.updatedAtEpochMs }
        }
        return threads
    }

    fun saveAiChatThread(thread: AiChatThread) {
        if (thread.id == ACTIVE_AI_THREAD_STATE_ID) return
        val now = currentEpochMillis()
        queries.insertOrReplaceAiChatThread(
            id = thread.id,
            title = thread.title.take(80),
            contextSummary = thread.contextSummary.take(280),
            messageCount = thread.messageCount.toLong(),
            createdAtEpochMs = if (thread.createdAtEpochMs > 0L) thread.createdAtEpochMs else now,
            updatedAtEpochMs = if (thread.updatedAtEpochMs > 0L) thread.updatedAtEpochMs else now
        )
    }

    fun getSavedActiveAiThreadId(): String? {
        return queries.selectAiActiveThreadState().executeAsOneOrNull()?.takeIf { it.isNotBlank() }
    }

    fun setSavedActiveAiThreadId(threadId: String?) {
        queries.insertOrReplaceAiChatThread(
            id = ACTIVE_AI_THREAD_STATE_ID,
            title = ACTIVE_AI_THREAD_STATE_ID,
            contextSummary = threadId?.takeIf { it.isNotBlank() && it != ACTIVE_AI_THREAD_STATE_ID }.orEmpty(),
            messageCount = 0L,
            createdAtEpochMs = 0L,
            updatedAtEpochMs = 0L
        )
    }

    fun deleteAiChatMessagesByIds(messageIds: List<String>) {
        if (messageIds.isEmpty()) return
        val idSet = messageIds.toSet()
        val candidatePaths = queries.selectAllAiChatMessages()
            .executeAsList()
            .filter { it.id in idSet }
            .flatMap { it.toDomain().effectiveImagePaths }
            .distinct()
        database.transaction {
            messageIds.forEach { id ->
                queries.deleteAiChatMessage(id)
            }
        }
        deleteUnreferencedAiImages(candidatePaths)
    }

    fun deleteAiChatThread(threadId: String) {
        val candidatePaths = queries.selectAiChatMessagesByThread(threadId)
            .executeAsList()
            .flatMap { it.toDomain().effectiveImagePaths }
            .distinct()
        database.transaction {
            queries.deleteAiChatMessagesByThread(threadId)
            queries.deleteAiChatThread(threadId)
        }
        deleteUnreferencedAiImages(candidatePaths)
    }

    private fun deleteUnreferencedAiImages(candidatePaths: List<String>) {
        if (candidatePaths.isEmpty()) return
        val activePaths = queries.selectAllAiChatMessages()
            .executeAsList()
            .flatMap { it.toDomain().effectiveImagePaths }
            .toSet()
        candidatePaths.forEach { path ->
            if (path !in activePaths) {
                deleteAiChatImageFile(path)
            }
        }
    }

    fun getAiChatMessages(threadId: String): List<AiChatMessage> {
        return queries.selectAiChatMessagesByThread(threadId).executeAsList().map { it.toDomain() }
    }

    fun getAllAiChatMessages(): List<AiChatMessage> {
        return queries.selectAllAiChatMessages().executeAsList().map { it.toDomain() }
    }

    fun searchAiChatMessages(query: String, limit: Int = 12): List<AiChatMessage> {
        val clean = query.trim().replace("%", "").replace("_", "")
        if (clean.isBlank()) return emptyList()
        return queries.searchAiChatMessages("%$clean%", limit.toLong()).executeAsList().map { it.toDomain() }
    }

    fun saveAiChatMessage(message: AiChatMessage) {
        val normalizedImages = message.effectiveImagePaths
        queries.insertOrReplaceAiChatMessage(
            id = message.id,
            threadId = message.threadId,
            role = message.role.name,
            messageText = message.text,
            imagePath = normalizedImages.firstOrNull(),
            imagePathsJson = json.encodeToString(normalizedImages),
            stepLogsJson = json.encodeToString(message.stepLogs),
            proposalJson = message.proposal?.let { json.encodeToString(it) },
            nutritionJson = message.nutritionCard?.let { json.encodeToString(it) },
            taskExecutionJson = message.taskExecution?.let { json.encodeToString(it) },
            isError = if (message.isError) 1L else 0L,
            createdAtEpochMs = if (message.createdAtEpochMs > 0L) message.createdAtEpochMs else currentEpochMillis()
        )
    }

    fun pruneAiChatStorage(maxThreads: Int = 35, maxMessagesPerThread: Int = 80) {
        val threads = queries.selectAllAiChatThreads().executeAsList()
        if (threads.size > maxThreads) {
            threads.drop(maxThreads).forEach { stale ->
                deleteAiChatThread(stale.id)
            }
        }
        val prunedImages = mutableListOf<String>()
        threads.take(maxThreads).forEach { t ->
            val msgs = queries.selectAiChatMessagesByThread(t.id).executeAsList()
            if (msgs.size > maxMessagesPerThread) {
                val excess = msgs.size - maxMessagesPerThread
                val trimmed = msgs.take(excess)
                prunedImages.addAll(trimmed.flatMap { it.toDomain().effectiveImagePaths })
                database.transaction {
                    trimmed.forEach { old ->
                        queries.deleteAiChatMessage(old.id)
                    }
                }
            }
        }
        deleteUnreferencedAiImages(prunedImages.distinct())
    }

    fun clearAllAiChatMessages() {
        val imagePaths = queries.selectAllAiChatMessages()
            .executeAsList()
            .flatMap { it.toDomain().effectiveImagePaths }
            .distinct()
        database.transaction {
            queries.clearAllAiChatMessages()
            queries.clearAllAiChatThreads()
        }
        imagePaths.forEach { deleteAiChatImageFile(it) }
    }

    // ==========================================
    // KUMA AI LONG-TERM MEMORY, TASK RUNS & AUDIT LOGS
    // ==========================================

    private fun com.bearbones.kumalift.database.Ai_long_term_memories.toDomain(): AiMemoryEntry =
        AiMemoryEntry(
            id = id,
            category = try { AiMemoryCategory.valueOf(category) } catch (_: Exception) { AiMemoryCategory.FACT },
            content = content,
            keywords = keywords,
            importance = importance.toInt().coerceIn(1, 5),
            isActive = isActive == 1L,
            hitCount = hitCount.toInt(),
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs
        )

    fun getActiveAiMemories(limit: Int = 20): List<AiMemoryEntry> {
        return queries.selectActiveAiMemories(limit.toLong()).executeAsList().map { it.toDomain() }
    }

    fun searchAiMemories(query: String, limit: Int = 12): List<AiMemoryEntry> {
        val clean = query.trim().replace("%", "").replace("_", "")
        if (clean.isBlank()) return getActiveAiMemories(limit)
        val pattern = "%$clean%"
        return queries.searchAiMemories(pattern, pattern, limit.toLong()).executeAsList().map { it.toDomain() }
    }

    fun saveAiMemory(entry: AiMemoryEntry) {
        val now = currentEpochMillis()
        queries.insertOrReplaceAiMemory(
            id = entry.id.ifBlank { IdGenerator.nextId("aimem") },
            category = entry.category.name,
            content = entry.content.trim().take(500),
            keywords = entry.keywords.trim().take(160),
            importance = entry.importance.coerceIn(1, 5).toLong(),
            isActive = if (entry.isActive) 1L else 0L,
            hitCount = entry.hitCount.toLong(),
            createdAtEpochMs = if (entry.createdAtEpochMs > 0L) entry.createdAtEpochMs else now,
            updatedAtEpochMs = if (entry.updatedAtEpochMs > 0L) entry.updatedAtEpochMs else now
        )
    }

    fun bumpAiMemoryHit(id: String) {
        queries.bumpAiMemoryHit(currentEpochMillis(), id)
    }

    fun deactivateAiMemory(id: String) {
        queries.deactivateAiMemory(currentEpochMillis(), id)
    }

    fun clearAllAiMemories() {
        queries.clearAllAiMemories()
    }

    fun saveAiTaskRun(threadId: String, summary: AiTaskExecutionSummary, createdAtMs: Long = currentEpochMillis()) {
        val now = currentEpochMillis()
        queries.insertOrReplaceAiTaskRun(
            id = summary.taskId,
            threadId = threadId,
            goal = summary.goal.take(240),
            status = summary.status.name,
            stepsJson = json.encodeToString(summary.steps),
            createdAtEpochMs = createdAtMs,
            updatedAtEpochMs = now
        )
    }

    fun getRecentAiTaskRuns(limit: Int = 10): List<AiTaskExecutionSummary> {
        return queries.selectRecentAiTaskRuns(limit.toLong()).executeAsList().map { row ->
            val steps = try {
                json.decodeFromString<List<AiTaskStepState>>(row.stepsJson)
            } catch (_: Exception) {
                emptyList()
            }
            val parsedStatus = try { AiTaskStatus.valueOf(row.status) } catch (_: Exception) { AiTaskStatus.PENDING }
            AiTaskExecutionSummary(
                taskId = row.id,
                goal = row.goal,
                status = parsedStatus,
                steps = steps,
                verifiedCount = steps.count { it.status == AiTaskStatus.COMPLETED },
                failedCount = steps.count { it.status == AiTaskStatus.FAILED }
            )
        }
    }

    fun saveAiAuditLog(entry: AiAuditLogEntry) {
        val now = if (entry.createdAtEpochMs > 0L) entry.createdAtEpochMs else currentEpochMillis()
        queries.insertAiAuditLog(
            id = entry.id.ifBlank { IdGenerator.nextId("aiaudit") },
            threadId = entry.threadId,
            actionName = entry.actionName,
            riskLevel = entry.riskLevel.name,
            outcome = entry.outcome,
            detail = entry.detail.take(400),
            createdAtEpochMs = now
        )
    }

    fun getRecentAiAuditLogs(limit: Int = 25): List<AiAuditLogEntry> {
        return queries.selectRecentAiAuditLogs(limit.toLong()).executeAsList().map { row ->
            AiAuditLogEntry(
                id = row.id,
                threadId = row.threadId,
                actionName = row.actionName,
                riskLevel = try { AiActionRiskLevel.valueOf(row.riskLevel) } catch (_: Exception) { AiActionRiskLevel.SAFE_WRITE },
                outcome = row.outcome,
                detail = row.detail,
                createdAtEpochMs = row.createdAtEpochMs
            )
        }
    }

    // ==========================================
    // PROGRESS PHOTOS (Private Local Timeline)
    // ==========================================

    fun getAllProgressPhotos(): List<ProgressPhotoEntry> {
        return queries.selectAllProgressPhotos().executeAsList().map { row ->
            ProgressPhotoEntry(
                id = row.id,
                imagePath = row.imagePath,
                capturedDateEpochMs = row.capturedDateEpochMs,
                bodyweightKg = row.bodyweightKg,
                waistCm = row.waistCm,
                chestCm = row.chestCm,
                armsCm = row.armsCm,
                note = row.note,
                isPrivate = row.isPrivate == 1L,
                createdAtEpochMs = row.createdAtEpochMs
            )
        }
    }

    fun saveProgressPhoto(entry: ProgressPhotoEntry) {
        queries.insertOrReplaceProgressPhoto(
            id = entry.id,
            imagePath = entry.imagePath,
            capturedDateEpochMs = entry.capturedDateEpochMs,
            bodyweightKg = entry.bodyweightKg,
            waistCm = entry.waistCm,
            chestCm = entry.chestCm,
            armsCm = entry.armsCm,
            note = entry.note,
            isPrivate = if (entry.isPrivate) 1L else 0L,
            createdAtEpochMs = entry.createdAtEpochMs
        )
    }

    fun deleteProgressPhoto(id: String) {
        queries.deleteProgressPhoto(id)
    }

    companion object {
        private const val ACTIVE_AI_THREAD_STATE_ID = "__kuma_ai_active_state__"
    }
}
