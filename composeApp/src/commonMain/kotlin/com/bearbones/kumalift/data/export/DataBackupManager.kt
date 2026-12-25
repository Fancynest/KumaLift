package com.bearbones.kumalift.data.export

import com.bearbones.kumalift.core.backup.BackupErrorCode
import com.bearbones.kumalift.core.backup.BackupException
import com.bearbones.kumalift.core.crypto.BackupCrypto
import com.bearbones.kumalift.core.crypto.BackupFileType
import com.bearbones.kumalift.core.crypto.BackupInspection
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.resolveAppStrings
import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.media.CustomExerciseMediaValidator
import com.bearbones.kumalift.core.media.ExerciseMediaStorage
import com.bearbones.kumalift.core.media.PlatformExerciseMediaStorage
import com.bearbones.kumalift.core.media.deleteProgressPhotoFile
import com.bearbones.kumalift.core.media.readProgressPhotoBytes
import com.bearbones.kumalift.core.media.saveProgressPhotoBytes
import com.bearbones.kumalift.core.util.VolumeCalculator
import com.bearbones.kumalift.core.util.currentEpochMillis
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import com.bearbones.kumalift.data.local.ExerciseDataset
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import com.bearbones.kumalift.data.local.SettingsMigration
import com.bearbones.kumalift.domain.model.AppLockType
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.PersonalRecord
import com.bearbones.kumalift.domain.model.ProgressPhotoEntry
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.WorkoutScheduleEvent
import com.bearbones.kumalift.domain.model.MesocycleBlock
import kotlinx.coroutines.sync.Mutex
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject

@Serializable
data class ExerciseNoteBackup(
    val exerciseId: String,
    val note: String
)

@Serializable
data class CustomExerciseMediaBackup(
    val exerciseId: String,
    val fileName: String,
    val mimeType: String,
    val base64Data: String
)

@Serializable
data class ProgressPhotoBackup(
    val entry: ProgressPhotoEntry,
    val base64Data: String
)

@Serializable
data class KumaBackupData(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long = 0L,
    val appVersion: String = "2.0.0",
    val settings: UserSettings,
    val workouts: List<Workout> = emptyList(),
    val personalRecords: List<PersonalRecord> = emptyList(),
    val customRoutines: List<RoutineBlueprint> = emptyList(),
    val customExercises: List<Exercise> = emptyList(),
    val customExerciseMedia: List<CustomExerciseMediaBackup> = emptyList(),
    val trainingPrograms: List<TrainingProgram> = emptyList(),
    val scheduledEvents: List<WorkoutScheduleEvent> = emptyList(),
    val mesocycles: List<MesocycleBlock> = emptyList(),
    val dailyReadiness: List<com.bearbones.kumalift.domain.model.DailyReadinessCheckIn> = emptyList(),
    val exerciseNotes: List<ExerciseNoteBackup> = emptyList(),
    val progressPhotos: List<ProgressPhotoBackup> = emptyList()
)

enum class ImportMode {
    MERGE,
    REPLACE
}

@Serializable
data class ImportResult(
    val success: Boolean,
    val workoutsCount: Int = 0,
    val setsCount: Int = 0,
    val prsCount: Int = 0,
    val routinesCount: Int = 0,
    val exercisesCount: Int = 0,
    val message: String = ""
)

data class StorageUsage(
    val workoutsCount: Int,
    val setsCount: Int,
    val prsCount: Int,
    val estimatedSizeBytes: Long
)

@OptIn(ExperimentalEncodingApi::class)
class DataBackupManager(
    private val databaseRepo: KumaDatabaseRepository,
    private val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    },
    private val mediaStorage: ExerciseMediaStorage = PlatformExerciseMediaStorage,
    private val soundFileExists: (String) -> Boolean = { true }
) {
    companion object {
        /** Serializes manual and background backup/restore operations to avoid concurrent snapshots or DB races. */
        val backupMutex: Mutex = Mutex()
    }

    fun createBackupPayload(
        settings: UserSettings,
        includeCustomMediaBytes: Boolean = true
    ): KumaBackupData {
        val workouts = databaseRepo.getCompletedWorkouts()
        val prs = databaseRepo.getAllPersonalRecords()
        val rawCustomExercises = databaseRepo.getAllCustomExercises()
        val mediaEntries = mutableListOf<CustomExerciseMediaBackup>()
        val customExercises = rawCustomExercises.map { ex ->
            val rawMediaPath = (ex.gifUrl ?: ex.thumbnailUrl)
                ?.trim()
                ?.takeIf { it.isNotBlank() && !CustomExerciseMediaValidator.isBuiltInAssetPath(it) }
            if (rawMediaPath == null) {
                ex
            } else if (!includeCustomMediaBytes) {
                val safeFileName = CustomExerciseMediaValidator.portableMediaFileName(rawMediaPath)
                if (safeFileName != null) {
                    ex.copy(gifUrl = safeFileName, thumbnailUrl = safeFileName)
                } else {
                    ex.copy(gifUrl = null, thumbnailUrl = null)
                }
            } else {
                val bytes = mediaStorage.readMediaBytes(rawMediaPath)
                    ?: throw BackupException(
                        BackupErrorCode.WRITE_FAILED,
                        null,
                        "Custom exercise media missing or unreadable for ${ex.id}"
                    )
                if (bytes.isEmpty()) {
                    throw BackupException(
                        BackupErrorCode.WRITE_FAILED,
                        null,
                        "Custom exercise media is empty for ${ex.id}"
                    )
                }
                val format = CustomExerciseMediaValidator.inspectFormat(bytes)
                    ?: throw BackupException(
                        BackupErrorCode.WRITE_FAILED,
                        null,
                        "Unsupported custom exercise media format for ${ex.id}"
                    )
                val safeFileName = CustomExerciseMediaValidator.portableMediaFileName(rawMediaPath)
                    ?: "${ex.id}.${format.extension}"
                mediaEntries += CustomExerciseMediaBackup(
                    exerciseId = ex.id,
                    fileName = safeFileName,
                    mimeType = format.mimeType,
                    base64Data = Base64.encode(bytes)
                )
                ex.copy(gifUrl = safeFileName, thumbnailUrl = safeFileName)
            }
        }
        val customById = customExercises.associateBy { it.id }
        val customRoutines = databaseRepo.getAllCustomRoutines { id ->
            customById[id] ?: ExerciseDataset.allExercises.find { it.id == id }
        }
        val trainingPrograms = databaseRepo.getAllTrainingPrograms()
        val scheduledEvents = databaseRepo.getAllScheduleEvents()
        val mesocycles = databaseRepo.getAllMesocycles()
        val dailyReadiness = databaseRepo.getAllDailyReadiness()
        val exerciseNotes = databaseRepo.getAllExerciseNotes().entries
            .sortedBy { it.key }
            .map { (exerciseId, note) -> ExerciseNoteBackup(exerciseId = exerciseId, note = note) }
        val sanitizedSettings = settings.copy(
            security = settings.security.copy(
                appLock = AppLockType.NONE,
                pinHash = null
            )
        )
        val progressPhotoBackups = if (includeCustomMediaBytes && settings.dataBackup.includeProgressPhotosInBackup) {
            databaseRepo.getAllProgressPhotos().mapNotNull { photo ->
                val bytes = readProgressPhotoBytes(photo.imagePath) ?: return@mapNotNull null
                ProgressPhotoBackup(
                    entry = photo.copy(imagePath = ""),
                    base64Data = Base64.encode(bytes)
                )
            }
        } else {
            emptyList()
        }
        return KumaBackupData(
            schemaVersion = 1,
            exportedAtEpochMs = currentEpochMillis(),
            appVersion = com.bearbones.kumalift.core.util.getAppVersionName(),
            settings = sanitizedSettings,
            workouts = workouts,
            personalRecords = prs,
            customRoutines = customRoutines,
            customExercises = customExercises,
            customExerciseMedia = mediaEntries,
            trainingPrograms = trainingPrograms,
            scheduledEvents = scheduledEvents,
            mesocycles = mesocycles,
            dailyReadiness = dailyReadiness,
            exerciseNotes = exerciseNotes,
            progressPhotos = progressPhotoBackups
        )
    }

    private val canonicalJsonFormat = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun computeHashFromPayload(settings: UserSettings, payload: KumaBackupData): String {
        val normalizedSettings = settings.copy(
            dataBackup = settings.dataBackup.copy(
                lastBackupEpochMs = null,
                lastReminderDismissedEpochMs = null,
                lastBackupResultSuccess = null,
                lastBackupResultError = null,
                lastBackupFileName = null,
                lastBackupContentHash = null
            )
        )
        val canonicalPayload = payload.copy(settings = normalizedSettings, exportedAtEpochMs = 0L)
        val bytes = canonicalJsonFormat.encodeToString(canonicalPayload).encodeToByteArray()
        var h1 = -3750763034362895579L // FNV-1a 64-bit offset basis
        var h2 = 0x9E3779B97F4A7C15UL
        for (b in bytes) {
            val v = b.toLong() and 0xFFL
            h1 = (h1 xor v) * 1099511628211L
            h2 = (h2 xor v.toULong()) * 0xBF58476D1CE4E5B9UL
            h2 = h2 xor (h2 shr 31)
        }
        return "${h1.toULong().toString(16)}_${h2.toString(16)}_${bytes.size}"
    }

    fun computeContentHash(settings: UserSettings): String {
        return computeHashFromPayload(settings, createBackupPayload(settings))
    }

    /**
     * Builds the backup payload once and returns its canonical hash paired with encrypted/raw bytes,
     * avoiding duplicate database reads and JSON serialization during auto-backup.
     */
    fun preparePackageAndHash(
        settings: UserSettings,
        password: String? = null,
        useKeystoreEncryption: Boolean = false
    ): Pair<String, ByteArray> {
        val payload = createBackupPayload(settings)
        val hash = computeHashFromPayload(settings, payload)
        val jsonBytes = json.encodeToString(payload).encodeToByteArray()
        val packageBytes = when {
            !password.isNullOrBlank() -> BackupCrypto.encryptWithPassword(jsonBytes, password)
            useKeystoreEncryption -> BackupCrypto.encryptWithKeystore(jsonBytes)
            else -> BackupCrypto.createUnencryptedContainer(jsonBytes)
        }
        KumaLogger.i("DataBackup", "Prepared backup package (${jsonBytes.size} JSON bytes, ${payload.workouts.size} workouts)")
        return hash to packageBytes
    }

    fun resolveLatestBackupMetadata(settings: UserSettings): UserSettings {
        val dbBackup = databaseRepo.loadUserSettings()?.dataBackup ?: return settings
        val dbMs = dbBackup.lastBackupEpochMs ?: 0L
        val memMs = settings.dataBackup.lastBackupEpochMs ?: 0L
        return if (dbMs > memMs) settings.copy(dataBackup = dbBackup) else settings
    }

    fun isHashBackedUpToday(
        settings: UserSettings,
        contentHash: String,
        nowEpochMs: Long = currentEpochMillis(),
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): Boolean {
        val backup = resolveLatestBackupMetadata(settings).dataBackup
        if (backup.lastBackupResultSuccess == false) return false
        val lastMs = backup.lastBackupEpochMs ?: return false
        val lastHash = backup.lastBackupContentHash?.takeIf { it.isNotBlank() } ?: return false
        if (lastHash != contentHash) return false
        val lastDate = Instant.fromEpochMilliseconds(lastMs).toLocalDateTime(timeZone).date
        val todayDate = Instant.fromEpochMilliseconds(nowEpochMs).toLocalDateTime(timeZone).date
        return lastDate == todayDate
    }

    fun isSameDataBackedUpToday(
        settings: UserSettings,
        nowEpochMs: Long = currentEpochMillis(),
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): Boolean {
        val effective = resolveLatestBackupMetadata(settings)
        return isHashBackedUpToday(effective, computeContentHash(effective), nowEpochMs, timeZone)
    }

    fun exportJson(settings: UserSettings): String {
        val payload = createBackupPayload(settings)
        val jsonStr = json.encodeToString(payload)
        KumaLogger.i("DataBackup", "Exported backup JSON (${jsonStr.length} chars, ${payload.workouts.size} workouts)")
        return jsonStr
    }

    private fun csvCell(raw: String): String {
        val neutralized = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        return "\"${neutralized.replace("\"", "\"\"")}\""
    }

    fun exportCsvFiles(settings: UserSettings): Map<String, String> {
        val payload = createBackupPayload(settings, includeCustomMediaBytes = false)
        val files = mutableMapOf<String, String>()

        // 1. workouts.csv
        val workoutSb = StringBuilder()
        workoutSb.append("id,title,splitType,startTimeEpochMs,endTimeEpochMs,durationSeconds,totalVolumeKg,totalSets,totalCompletedSets,avgHeartRateBpm\n")
        payload.workouts.forEach { w ->
            val wVolKg = VolumeCalculator.calculateWorkoutVolumeKg(w, settings.calculations, settings.profile.bodyweightKg)
            workoutSb.append("${csvCell(w.id)},${csvCell(w.title)},${csvCell(w.splitType)},${w.startTimeEpochMs},${w.endTimeEpochMs ?: ""},${w.durationSeconds},${wVolKg},${w.totalSets},${w.totalCompletedSets},${w.avgHeartRateBpm ?: ""}\n")
        }
        files["workouts.csv"] = workoutSb.toString()

        // 2. sets.csv
        val setsSb = StringBuilder()
        setsSb.append("workoutId,exerciseId,exerciseName,setNumber,setType,weightKg,implementCount,reps,isCompleted,rpe,durationSeconds\n")
        payload.workouts.forEach { w ->
            w.exercises.forEach { we ->
                we.sets.forEach { s ->
                    setsSb.append("${csvCell(w.id)},${csvCell(we.exercise.id)},${csvCell(we.exercise.name)},${s.setNumber},${csvCell(s.setType.name)},${s.weightKg},${s.effectiveImplementCount},${s.reps ?: ""},${s.isCompleted},${s.rpe ?: ""},${s.durationSeconds ?: ""}\n")
                }
            }
        }
        files["sets.csv"] = setsSb.toString()

        // 3. personal_records.csv
        val prSb = StringBuilder()
        prSb.append("exerciseId,exerciseName,weightKg,implementCount,reps,estimated1RmKg,dateAchieved,prTier,durationSeconds\n")
        payload.personalRecords.forEach { pr ->
            prSb.append("${csvCell(pr.exerciseId)},${csvCell(pr.exerciseName)},${pr.weightKg},${pr.implementCount.coerceIn(1, 2)},${pr.reps},${pr.estimated1RmKg},${csvCell(pr.dateAchieved)},${csvCell(pr.prTier)},${pr.durationSeconds ?: ""}\n")
        }
        files["personal_records.csv"] = prSb.toString()

        // 4. custom_routines.csv
        val routineSb = StringBuilder()
        routineSb.append("id,title,splitCategory,muscleFocus,estimatedDurationMinutes,targetRpeTier\n")
        payload.customRoutines.forEach { r ->
            routineSb.append("${csvCell(r.id)},${csvCell(r.title)},${csvCell(r.splitCategory)},${csvCell(r.muscleFocus)},${r.estimatedDurationMinutes},${csvCell(r.targetRpeTier)}\n")
        }
        files["custom_routines.csv"] = routineSb.toString()

        // 5. custom_exercises.csv
        val exSb = StringBuilder()
        exSb.append("id,name,primaryMuscle,equipment,movementType,loggingType\n")
        payload.customExercises.forEach { ex ->
            exSb.append("${csvCell(ex.id)},${csvCell(ex.name)},${csvCell(ex.primaryMuscle.name)},${csvCell(ex.equipment.name)},${csvCell(ex.movementType.name)},${csvCell(ex.loggingType.name)}\n")
        }
        files["custom_exercises.csv"] = exSb.toString()

        // 6. schedule_events.csv
        val schedSb = StringBuilder()
        schedSb.append("id,routineId,scheduledDate,status,routineTitleSnapshot,splitTypeSnapshot,notes\n")
        payload.scheduledEvents.forEach { ev ->
            schedSb.append("${csvCell(ev.id)},${csvCell(ev.routineId ?: "")},${csvCell(ev.scheduledDate)},${csvCell(ev.status.name)},${csvCell(ev.routineTitleSnapshot)},${csvCell(ev.splitTypeSnapshot ?: "")},${csvCell(ev.notes ?: "")}\n")
        }
        files["schedule_events.csv"] = schedSb.toString()

        return files
    }

    /**
     * Combines all 6 exported CSV tables into a single spreadsheet-friendly CSV document.
     */
    fun exportCombinedCsv(settings: UserSettings): String {
        val orderedNames = listOf(
            "workouts.csv",
            "sets.csv",
            "personal_records.csv",
            "custom_routines.csv",
            "custom_exercises.csv",
            "schedule_events.csv"
        )
        val csvMap = exportCsvFiles(settings)
        return orderedNames.mapNotNull { name ->
            csvMap[name]?.trimEnd()?.takeIf { it.isNotBlank() }?.let { body ->
                "# $name\n$body"
            }
        }.joinToString("\n\n")
    }

    fun exportPackage(
        settings: UserSettings,
        password: String? = null,
        useKeystoreEncryption: Boolean = false
    ): ByteArray {
        val jsonBytes = exportJson(settings).encodeToByteArray()
        return when {
            !password.isNullOrBlank() -> BackupCrypto.encryptWithPassword(jsonBytes, password)
            useKeystoreEncryption -> BackupCrypto.encryptWithKeystore(jsonBytes)
            else -> BackupCrypto.createUnencryptedContainer(jsonBytes)
        }
    }

    fun unpackBackupPayload(fileBytes: ByteArray, password: String? = null): Result<String> {
        val inspection = BackupCrypto.inspectFile(fileBytes)
        return try {
            when (inspection.type) {
                BackupFileType.PASSWORD_ENCRYPTED -> {
                    if (password.isNullOrBlank()) {
                        Result.failure(BackupException(BackupErrorCode.WRONG_PASSWORD_OR_CORRUPTED, null, "Password required to decrypt backup"))
                    } else {
                        val decrypted = BackupCrypto.decryptWithPassword(fileBytes, password)
                        Result.success(decrypted.decodeToString())
                    }
                }
                BackupFileType.KEYSTORE_ENCRYPTED -> {
                    val decrypted = BackupCrypto.decryptWithKeystore(fileBytes)
                    Result.success(decrypted.decodeToString())
                }
                BackupFileType.UNENCRYPTED_CONTAINER -> {
                    val unpacked = BackupCrypto.unpackUnencryptedContainer(fileBytes)
                    Result.success(unpacked.decodeToString())
                }
                BackupFileType.LEGACY_JSON -> {
                    Result.success(fileBytes.decodeToString())
                }
                BackupFileType.UNKNOWN -> {
                    val str = fileBytes.decodeToString().trimStart('\uFEFF')
                    if (str.trimStart().startsWith("{")) {
                        Result.success(str)
                    } else {
                        Result.failure(BackupException(BackupErrorCode.UNSUPPORTED_FORMAT, null, "Unrecognized backup file format"))
                    }
                }
            }
        } catch (e: BackupException) {
            KumaLogger.e("DataBackupManager", "Unpack failed: ${e.message}", e)
            Result.failure(e)
        } catch (e: Exception) {
            KumaLogger.e("DataBackupManager", "Unpack failed: ${e.message}", e)
            Result.failure(BackupException(BackupErrorCode.WRONG_PASSWORD_OR_CORRUPTED, e, e.message))
        }
    }

    fun importBackupPackage(
        fileBytes: ByteArray,
        mode: ImportMode,
        currentSettings: UserSettings,
        password: String? = null,
        strings: AppStrings = resolveAppStrings(currentSettings.appearance.language),
        onSettingsRestored: (UserSettings) -> Unit = {}
    ): ImportResult {
        val unpackResult = unpackBackupPayload(fileBytes, password)
        if (unpackResult.isFailure) {
            val ex = unpackResult.exceptionOrNull()
            val errorCode = (ex as? BackupException)?.errorCode ?: BackupErrorCode.INVALID_FILE
            return ImportResult(
                success = false,
                message = errorCode.localizedMessage(strings)
            )
        }
        val jsonString = unpackResult.getOrThrow()
        return importBackup(jsonString, mode, currentSettings, strings, onSettingsRestored)
    }

    fun importBackup(
        jsonString: String,
        mode: ImportMode,
        currentSettings: UserSettings,
        strings: AppStrings = resolveAppStrings(currentSettings.appearance.language),
        onSettingsRestored: (UserSettings) -> Unit = {}
    ): ImportResult {
        val cleanJson = jsonString.trimStart('\uFEFF')
        val rootObj = runCatching { json.parseToJsonElement(cleanJson) as? JsonObject }.getOrNull()
        val hasExplicitProgramsField = rootObj?.containsKey("trainingPrograms") == true
        val migratedJson = if (rootObj != null && rootObj["settings"] is JsonObject) {
            buildJsonObject {
                rootObj.forEach { (key, element) ->
                    if (key == "settings") {
                        val migratedStr = SettingsMigration.migrateJson(element.toString())
                        val migratedEl = runCatching { json.parseToJsonElement(migratedStr) }.getOrNull() ?: element
                        put(key, migratedEl)
                    } else {
                        put(key, element)
                    }
                }
            }.toString()
        } else {
            cleanJson
        }
        val backup = try {
            json.decodeFromString<KumaBackupData>(migratedJson)
        } catch (e: Exception) {
            KumaLogger.e("DataBackup", "Failed to decode backup JSON: ${e.message}", e)
            return ImportResult(
                success = false,
                message = strings.backupInvalidJson(BackupErrorCode.INVALID_FILE.localizedMessage(strings))
            )
        }

        if (backup.schemaVersion <= 0) {
            return ImportResult(
                success = false,
                message = strings.backupInvalidJson(BackupErrorCode.INVALID_FILE.localizedMessage(strings))
            )
        }
        if (backup.schemaVersion > 1) {
            KumaLogger.w("DataBackup", "Backup schema version ${backup.schemaVersion} is newer than current (1)")
            return ImportResult(
                success = false,
                message = strings.backupNewerVersion(backup.schemaVersion)
            )
        }

        fun sanitizeImportedWorkout(workout: com.bearbones.kumalift.domain.model.Workout): com.bearbones.kumalift.domain.model.Workout {
            return workout.copy(
                exercises = workout.exercises.map { we ->
                    val isTimed = we.exercise.isIsometricTimed()
                    we.copy(
                        sets = we.sets.map { s ->
                            val normImpl = if (we.exercise.allowsMultipleImplements) s.implementCount.coerceIn(1, 2) else 1
                            if (isTimed || (s.durationSeconds != null && s.durationSeconds > 0)) {
                                s.copy(
                                    implementCount = normImpl,
                                    reps = null,
                                    targetReps = null,
                                    durationSeconds = s.durationSeconds?.takeIf { it > 0 } ?: 1
                                )
                            } else {
                                s.copy(
                                    implementCount = normImpl,
                                    durationSeconds = null,
                                    targetDurationSeconds = null,
                                    reps = (s.reps ?: 0).coerceAtLeast(0)
                                )
                            }
                        }
                    )
                }
            )
        }

        val builtInIds = ExerciseDataset.allExerciseIds
        val safeCustomExercises = backup.customExercises.filter { it.id.startsWith("custom_") && it.id !in builtInIds }
        val mediaByExId = backup.customExerciseMedia.associateBy { it.exerciseId }

        fun materializeCustomExercises(
            candidates: List<Exercise>
        ): Pair<List<Exercise>, List<String>>? {
            val writtenPaths = mutableListOf<String>()
            val resolvedList = mutableListOf<Exercise>()
            for (rawEx in candidates) {
                val entry = mediaByExId[rawEx.id]
                val rawRef = (rawEx.gifUrl ?: rawEx.thumbnailUrl)
                    ?.trim()
                    ?.takeIf { it.isNotBlank() && !CustomExerciseMediaValidator.isBuiltInAssetPath(it) }
                if (entry != null) {
                    val decodedBytes = try {
                        Base64.decode(entry.base64Data)
                    } catch (_: Throwable) {
                        writtenPaths.forEach { mediaStorage.deleteMediaFile(it) }
                        return null
                    }
                    val format = CustomExerciseMediaValidator.inspectFormat(decodedBytes)
                    if (decodedBytes.isEmpty() || format == null) {
                        writtenPaths.forEach { mediaStorage.deleteMediaFile(it) }
                        return null
                    }
                    val savedPath = mediaStorage.saveMediaBytes(rawEx.id, format.extension, decodedBytes)
                    if (savedPath == null) {
                        writtenPaths.forEach { mediaStorage.deleteMediaFile(it) }
                        return null
                    }
                    writtenPaths += savedPath
                    resolvedList += rawEx.copy(gifUrl = savedPath, thumbnailUrl = savedPath)
                } else if (rawRef != null) {
                    // Metadata declared custom media without valid payload bytes
                    writtenPaths.forEach { mediaStorage.deleteMediaFile(it) }
                    return null
                } else {
                    resolvedList += rawEx.copy(gifUrl = null, thumbnailUrl = null)
                }
            }
            return resolvedList to writtenPaths
        }

        return when (mode) {
            ImportMode.REPLACE -> {
                val materialized = materializeCustomExercises(safeCustomExercises)
                    ?: return ImportResult(
                        success = false,
                        message = strings.backupErrorMediaProcessing
                    )
                val (restoredExercises, writtenMediaPaths) = materialized
                val previousMediaPaths = databaseRepo.getAllCustomExerciseMediaPaths()
                val safeSoundPath = backup.settings.notifications.customRestTimerSoundPath
                    ?.takeIf { path -> !path.contains("..") && path.contains("custom_sounds") && soundFileExists(path) }
                val safeSoundSource = if (
                    backup.settings.notifications.restTimerSoundSource == com.bearbones.kumalift.domain.model.RestTimerSoundSource.CUSTOM &&
                    safeSoundPath == null
                ) {
                    com.bearbones.kumalift.domain.model.RestTimerSoundSource.BUILTIN
                } else {
                    backup.settings.notifications.restTimerSoundSource
                }
                val restoredSettings = backup.settings.copy(
                    notifications = backup.settings.notifications.copy(
                        restTimerSoundSource = safeSoundSource,
                        customRestTimerSoundPath = safeSoundPath,
                        customRestTimerSoundName = if (safeSoundPath != null) backup.settings.notifications.customRestTimerSoundName else null
                    ),
                    security = backup.settings.security.copy(
                        appLock = currentSettings.security.appLock,
                        pinHash = currentSettings.security.pinHash
                    )
                )
                val sanitizedWorkouts = backup.workouts.map(::sanitizeImportedWorkout)
                val sanitizedPrs = backup.personalRecords.map { it.copy(implementCount = it.implementCount.coerceIn(1, 2)) }
                val currentSnapshot = runCatching { exportJson(currentSettings) }.getOrNull()
                val existingPhotos = databaseRepo.getAllProgressPhotos()
                val writtenPhotoPaths = mutableListOf<String>()
                val restoredPhotos = if (backup.progressPhotos.isNotEmpty()) {
                    backup.progressPhotos.mapNotNull { pb ->
                        val bytes = runCatching { Base64.decode(pb.base64Data) }.getOrNull() ?: return@mapNotNull null
                        val savedPath = saveProgressPhotoBytes(pb.entry.id, bytes) ?: return@mapNotNull null
                        writtenPhotoPaths += savedPath
                        pb.entry.copy(imagePath = savedPath)
                    }
                } else {
                    existingPhotos
                }
                try {
                    databaseRepo.runInTransaction {
                        if (currentSnapshot != null) {
                            databaseRepo.saveSafetySnapshot(currentSnapshot)
                        }
                        databaseRepo.wipeBackupManagedData(seedDefaultProgram = !hasExplicitProgramsField)
                        backup.trainingPrograms.forEach { databaseRepo.saveTrainingProgram(it) }
                        restoredExercises.forEach { databaseRepo.saveCustomExercise(it) }
                        backup.customRoutines.forEach { databaseRepo.saveCustomRoutine(it) }
                        sanitizedPrs.forEach { databaseRepo.savePersonalRecord(it) }
                        sanitizedWorkouts.forEach { databaseRepo.saveCompletedWorkout(it) }
                        backup.scheduledEvents.forEach { databaseRepo.insertScheduleEvent(it) }
                        backup.mesocycles.forEach { databaseRepo.insertOrReplaceMesocycle(it) }
                        backup.dailyReadiness.forEach { databaseRepo.insertOrReplaceDailyReadiness(it) }
                        backup.exerciseNotes.forEach { databaseRepo.saveExercisePinnedNote(it.exerciseId, it.note) }
                        restoredPhotos.forEach { databaseRepo.saveProgressPhoto(it) }
                        databaseRepo.saveUserSettings(restoredSettings)
                    }
                } catch (t: Throwable) {
                    writtenMediaPaths.forEach { mediaStorage.deleteMediaFile(it) }
                    writtenPhotoPaths.forEach { deleteProgressPhotoFile(it) }
                    KumaLogger.e("DataBackup", "Replace restore failed: ${t.message}", t)
                    return ImportResult(
                        success = false,
                        message = strings.backupErrorMediaProcessing
                    )
                }
                val newPathSet = writtenMediaPaths.toSet()
                previousMediaPaths.forEach { oldPath ->
                    if (oldPath !in newPathSet) {
                        mediaStorage.deleteMediaFile(oldPath)
                    }
                }
                if (backup.progressPhotos.isNotEmpty()) {
                    val newPhotoPathSet = writtenPhotoPaths.toSet()
                    existingPhotos.forEach { oldPhoto ->
                        if (oldPhoto.imagePath !in newPhotoPathSet) {
                            deleteProgressPhotoFile(oldPhoto.imagePath)
                        }
                    }
                }
                onSettingsRestored(restoredSettings)

                val totalSets = sanitizedWorkouts.sumOf { it.totalSets }
                ImportResult(
                    success = true,
                    workoutsCount = sanitizedWorkouts.size,
                    setsCount = totalSets,
                    prsCount = sanitizedPrs.size,
                    routinesCount = backup.customRoutines.size,
                    exercisesCount = restoredExercises.size,
                    message = strings.backupReplaceSuccess(restoredExercises.size, backup.customRoutines.size, sanitizedPrs.size, sanitizedWorkouts.size)
                )
            }

            ImportMode.MERGE -> {
                val existingExerciseIds = databaseRepo.getAllCustomExercises().map { it.id }.toSet()
                val newExerciseCandidates = safeCustomExercises.filter { it.id !in existingExerciseIds }
                val materialized = materializeCustomExercises(newExerciseCandidates)
                    ?: return ImportResult(
                        success = false,
                        message = strings.backupErrorMediaProcessing
                    )
                val (restoredNewExercises, writtenMediaPaths) = materialized

                var addedWorkouts = 0
                var addedSets = 0
                var addedPrs = 0
                var addedExercises = 0
                var addedRoutines = 0

                try {
                    databaseRepo.runInTransaction {
                        val existingWorkouts = databaseRepo.getCompletedWorkouts().map { it.id }.toSet()
                        backup.workouts.forEach { rawW ->
                            if (rawW.id !in existingWorkouts) {
                                val w = sanitizeImportedWorkout(rawW)
                                databaseRepo.saveCompletedWorkout(w)
                                addedWorkouts++
                                addedSets += w.totalSets
                            }
                        }

                        fun mergePrKey(pr: com.bearbones.kumalift.domain.model.PersonalRecord): String {
                            val isTimed = pr.isTimedPr || com.bearbones.kumalift.domain.model.PersonalRecord.isTimedPrTier(pr.prTier)
                            val isBw = pr.isBodyweightRepsPr || pr.prTier == "Max Reps PR"
                            val impl = pr.implementCount.coerceIn(1, 2)
                            val implSeg = if (impl > 1) "_$impl" else ""
                            return when {
                                isTimed -> "${pr.exerciseId}${if (pr.weightKg > 0.0) implSeg else ""}_max_hold"
                                isBw -> "${pr.exerciseId}_max_reps"
                                pr.prTier == "Set Vol PR" -> "${pr.exerciseId}${implSeg}_set_vol"
                                pr.prTier == "e1RM PR" -> "${pr.exerciseId}${implSeg}_e1rm"
                                else -> "${pr.exerciseId}${implSeg}_${pr.reps}"
                            }
                        }
                        val existingPrs = databaseRepo.getAllPersonalRecords()
                            .associateBy { mergePrKey(it) }
                            .toMutableMap()
                        val touchedExIds = mutableSetOf<String>()
                        backup.personalRecords.forEach { rawPr ->
                            val pr = rawPr.copy(implementCount = rawPr.implementCount.coerceIn(1, 2))
                            val isTimed = pr.isTimedPr || com.bearbones.kumalift.domain.model.PersonalRecord.isTimedPrTier(pr.prTier)
                            val isBw = pr.isBodyweightRepsPr || pr.prTier == "Max Reps PR"
                            val key = mergePrKey(pr)
                            val existing = existingPrs[key]
                            val isBetter = existing == null || when {
                                isTimed -> (pr.durationSeconds ?: 0) > (existing.durationSeconds ?: 0) ||
                                    ((pr.durationSeconds ?: 0) == (existing.durationSeconds ?: 0) && pr.weightKg > existing.weightKg)
                                isBw -> pr.reps > existing.reps
                                pr.prTier == "Set Vol PR" -> {
                                    val newVol = pr.weightKg * pr.implementCount * pr.reps
                                    val oldVol = existing.weightKg * existing.implementCount.coerceIn(1, 2) * existing.reps
                                    newVol > oldVol || (newVol == oldVol && pr.weightKg > existing.weightKg)
                                }
                                pr.prTier == "e1RM PR" ->
                                    pr.estimated1RmKg > existing.estimated1RmKg ||
                                        (pr.estimated1RmKg == existing.estimated1RmKg && pr.weightKg > existing.weightKg)
                                else -> pr.weightKg > existing.weightKg
                            }
                            if (isBetter) {
                                existingPrs[key] = pr
                                touchedExIds += pr.exerciseId
                                addedPrs++
                            }
                        }
                        touchedExIds.forEach { exId ->
                            val recordsForEx = existingPrs.values.filter { it.exerciseId == exId }
                            databaseRepo.deletePersonalRecordsForExercise(exId)
                            recordsForEx.forEach { databaseRepo.savePersonalRecord(it) }
                            databaseRepo.reconcileExerciseSetPrFlags(exId, recordsForEx.mapNotNull { it.sourceSetId }.toSet())
                        }

                        restoredNewExercises.forEach { ex ->
                            databaseRepo.saveCustomExercise(ex)
                            addedExercises++
                        }

                        val existingRoutines = databaseRepo.getAllCustomRoutines { null }.map { it.id }.toSet()
                        backup.customRoutines.forEach { r ->
                            if (r.id !in existingRoutines) {
                                databaseRepo.saveCustomRoutine(r)
                                addedRoutines++
                            }
                        }

                        val existingPrograms = databaseRepo.getAllTrainingPrograms().map { it.id }.toSet()
                        backup.trainingPrograms.forEach { prog ->
                            if (prog.id !in existingPrograms) {
                                databaseRepo.saveTrainingProgram(prog)
                            }
                        }

                        val existingEventIds = databaseRepo.getAllScheduleEvents().map { it.id }.toSet()
                        backup.scheduledEvents.forEach { ev ->
                            if (ev.id !in existingEventIds) {
                                databaseRepo.insertScheduleEvent(ev)
                            }
                        }

                        val existingMesocycleIds = databaseRepo.getAllMesocycles().map { it.id }.toSet()
                        backup.mesocycles.forEach { meso ->
                            if (meso.id !in existingMesocycleIds) {
                                databaseRepo.insertOrReplaceMesocycle(meso)
                            }
                        }

                        val existingReadinessDates = databaseRepo.getAllDailyReadiness().map { it.dateString }.toSet()
                        backup.dailyReadiness.forEach { read ->
                            if (read.dateString !in existingReadinessDates) {
                                databaseRepo.insertOrReplaceDailyReadiness(read)
                            }
                        }

                        val existingNotes = databaseRepo.getAllExerciseNotes()
                        backup.exerciseNotes.forEach { entry ->
                            if (!existingNotes.containsKey(entry.exerciseId) && entry.note.isNotBlank()) {
                                databaseRepo.saveExercisePinnedNote(entry.exerciseId, entry.note)
                            }
                        }

                        if (backup.progressPhotos.isNotEmpty()) {
                            val existingPhotoIds = databaseRepo.getAllProgressPhotos().map { it.id }.toSet()
                            backup.progressPhotos.forEach { pb ->
                                if (pb.entry.id !in existingPhotoIds) {
                                    val bytes = runCatching { Base64.decode(pb.base64Data) }.getOrNull()
                                    val savedPath = bytes?.let { saveProgressPhotoBytes(pb.entry.id, it) }
                                    if (savedPath != null) {
                                        databaseRepo.saveProgressPhoto(pb.entry.copy(imagePath = savedPath))
                                    }
                                }
                            }
                        }
                    }
                } catch (t: Throwable) {
                    writtenMediaPaths.forEach { mediaStorage.deleteMediaFile(it) }
                    KumaLogger.e("DataBackup", "Merge restore failed: ${t.message}", t)
                    return ImportResult(
                        success = false,
                        message = strings.backupErrorMediaProcessing
                    )
                }

                // Merge custom Gym Equipment Profiles by ID without overwriting current active profile
                val currentProfiles = currentSettings.equipment.resolvedProfiles()
                val existingProfileIds = currentProfiles.map { it.id }.toSet()
                val incomingProfiles = backup.settings.equipment.resolvedProfiles()
                    .filter { it.id !in existingProfileIds }
                if (incomingProfiles.isNotEmpty()) {
                    val mergedSettings = currentSettings.copy(
                        equipment = currentSettings.equipment.withProfilesUpdated(
                            updatedProfiles = currentProfiles + incomingProfiles,
                            nextActiveProfileId = currentSettings.equipment.effectiveActiveProfile().id
                        )
                    )
                    databaseRepo.saveUserSettings(mergedSettings)
                    onSettingsRestored(mergedSettings)
                }

                ImportResult(
                    success = true,
                    workoutsCount = addedWorkouts,
                    setsCount = addedSets,
                    prsCount = addedPrs,
                    routinesCount = addedRoutines,
                    exercisesCount = addedExercises,
                    message = strings.backupMergeSuccess(addedExercises, addedRoutines, addedPrs, addedWorkouts)
                )
            }
        }
    }

    fun restoreSafetySnapshot(
        currentSettings: UserSettings,
        strings: AppStrings = resolveAppStrings(currentSettings.appearance.language),
        onSettingsRestored: (UserSettings) -> Unit = {}
    ): ImportResult {
        val snapshotJson = databaseRepo.getLatestSafetySnapshot()
            ?: return ImportResult(
                false,
                message = strings.noSnapshotAvailable
            )
        return importBackup(snapshotJson, ImportMode.REPLACE, currentSettings, strings, onSettingsRestored)
    }

    fun getStorageUsage(currentSettings: UserSettings): StorageUsage {
        val workouts = databaseRepo.getCompletedWorkouts()
        val setsCount = workouts.sumOf { it.totalSets }
        val prsCount = databaseRepo.getAllPersonalRecords().size
        val estimatedBytes = runCatching { exportJson(currentSettings).encodeToByteArray().size.toLong() }
            .getOrElse {
                (workouts.size * 512L) + (databaseRepo.getAllCustomExercises().size * 256L)
            }

        return StorageUsage(
            workoutsCount = workouts.size,
            setsCount = setsCount,
            prsCount = prsCount,
            estimatedSizeBytes = estimatedBytes
        )
    }
}
