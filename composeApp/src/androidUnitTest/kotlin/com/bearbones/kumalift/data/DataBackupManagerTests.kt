package com.bearbones.kumalift.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.data.export.DataBackupManager
import com.bearbones.kumalift.data.export.ImportMode
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import com.bearbones.kumalift.database.KumaDatabase
import com.bearbones.kumalift.domain.ai.AiChatMessage
import com.bearbones.kumalift.domain.ai.AiChatRole
import com.bearbones.kumalift.domain.ai.AiChatThread
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.AppTheme
import com.bearbones.kumalift.domain.model.AppearanceSettings
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.PersonalRecord
import com.bearbones.kumalift.domain.model.ProfileSettings
import com.bearbones.kumalift.domain.model.ProgressPhotoEntry
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.UnitSettings
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.WorkoutExercise
import com.bearbones.kumalift.domain.model.WorkoutScheduleEvent
import com.bearbones.kumalift.domain.model.ScheduleStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DataBackupManagerTests {

    private lateinit var database: KumaDatabase
    private lateinit var repository: KumaDatabaseRepository
    private lateinit var backupManager: DataBackupManager

    @BeforeTest
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KumaDatabase.Schema.create(driver)
        database = KumaDatabase(driver)
        repository = KumaDatabaseRepository(database)
        backupManager = DataBackupManager(repository)
    }

    @Test
    fun testExportJsonAndRoundTripReplace() {
        val customExercise = Exercise(
            id = "custom_1",
            name = "Incline Deficit Push-Up",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.COMPOUND
        )
        repository.saveCustomExercise(customExercise)

        val pr = PersonalRecord(
            exerciseId = "custom_1",
            exerciseName = "Incline Deficit Push-Up",
            weightKg = 40.0,
            reps = 12,
            estimated1RmKg = 56.0,
            dateAchieved = "2026-11-14",
            prTier = "12RM PR"
        )
        repository.savePersonalRecord(pr)

        val workout = Workout(
            id = "w_test_roundtrip",
            title = "Chest Hypertrophy",
            splitType = "Push",
            startTimeEpochMs = 1731550000000L,
            endTimeEpochMs = 1731553600000L,
            durationSeconds = 3600,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_1",
                    exercise = customExercise,
                    sets = listOf(
                        SetLog(
                            id = "s_1",
                            setNumber = 1,
                            setType = SetType.NORMAL,
                            weightKg = 40.0,
                            reps = 12,
                            isCompleted = true
                        )
                    )
                )
            )
        )
        repository.saveCompletedWorkout(workout)

        val routine = RoutineBlueprint(
            id = "rt_custom_1",
            title = "Chest & Shoulders Blast",
            splitCategory = "Push",
            muscleFocus = "Chest · Delts",
            estimatedDurationMinutes = 45,
            targetRpeTier = "RPE 8.5",
            exerciseTemplates = listOf(customExercise)
        )
        repository.saveCustomRoutine(routine)

        val settings = UserSettings(
            profile = ProfileSettings(name = "Kuma Athlete", username = "kuma_pro"),
            units = UnitSettings(weightUnit = WeightUnit.LB),
            appearance = AppearanceSettings(theme = AppTheme.DARK, language = AppLanguage.EN)
        )
        repository.saveUserSettings(settings)

        // 1. Export JSON
        val exportedJson = backupManager.exportJson(settings)
        assertTrue(exportedJson.contains("\"schemaVersion\": 1"))
        assertTrue(exportedJson.contains("Incline Deficit Push-Up"))
        assertTrue(exportedJson.contains("w_test_roundtrip"))
        assertTrue(exportedJson.contains("kuma_pro"))

        // 2. Wipe DB
        repository.wipeAllUserData()
        assertEquals(0, repository.getCompletedWorkouts().size)
        assertEquals(0, repository.getAllPersonalRecords().size)
        assertEquals(0, repository.getAllCustomExercises().size)

        // 3. Restore with REPLACE
        var restoredSettings: UserSettings? = null
        val result = backupManager.importBackup(
            jsonString = exportedJson,
            mode = ImportMode.REPLACE,
            currentSettings = UserSettings(),
            onSettingsRestored = { restoredSettings = it }
        )

        assertTrue(result.success)
        assertEquals(1, result.workoutsCount)
        assertEquals(1, result.setsCount)
        assertEquals(1, result.prsCount)
        assertEquals(1, result.exercisesCount)
        assertEquals(1, result.routinesCount)

        // Verify data in DB matches original
        val restoredWorkouts = repository.getCompletedWorkouts()
        assertEquals(1, restoredWorkouts.size)
        assertEquals("w_test_roundtrip", restoredWorkouts.first().id)
        assertEquals(1, restoredWorkouts.first().exercises.size)
        assertEquals(40.0, restoredWorkouts.first().exercises.first().sets.first().weightKg)

        val restoredPrs = repository.getAllPersonalRecords()
        assertEquals(1, restoredPrs.size)
        assertEquals(40.0, restoredPrs.first().weightKg)

        assertNotNull(restoredSettings)
        assertEquals("Kuma Athlete", restoredSettings?.profile?.name)
        assertEquals(WeightUnit.LB, restoredSettings?.units?.weightUnit)

        // 4. Verify safety snapshot was automatically preserved
        val snapshot = repository.getLatestSafetySnapshot()
        assertNotNull(snapshot)
    }

    @Test
    fun testMergeImportDoesNotDuplicateWorkouts() {
        val customExercise = Exercise(
            id = "ex_db_1",
            name = "Dumbbell Curl",
            primaryMuscle = MuscleGroup.ARMS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.ISOLATION
        )
        repository.saveCustomExercise(customExercise)

        val workout1 = Workout(
            id = "w_existing",
            title = "Arm Day",
            startTimeEpochMs = 1731550000000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_arm",
                    exercise = customExercise,
                    sets = listOf(SetLog(id = "s_arm", setNumber = 1, weightKg = 16.0, reps = 10, isCompleted = true))
                )
            )
        )
        repository.saveCompletedWorkout(workout1)

        val workout2 = Workout(
            id = "w_new",
            title = "Leg Day",
            startTimeEpochMs = 1731553600000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_leg",
                    exercise = customExercise,
                    sets = listOf(SetLog(id = "s_leg", setNumber = 1, weightKg = 80.0, reps = 5, isCompleted = true))
                )
            )
        )

        val backupData = backupManager.createBackupPayload(UserSettings()).copy(
            workouts = listOf(workout1, workout2)
        )
        val backupJson = kotlinx.serialization.json.Json.encodeToString(com.bearbones.kumalift.data.export.KumaBackupData.serializer(), backupData)

        val result = backupManager.importBackup(backupJson, ImportMode.MERGE, UserSettings())

        assertTrue(result.success)
        assertEquals(1, result.workoutsCount) // Only workout2 was newly added

        val allWorkouts = repository.getCompletedWorkouts()
        assertEquals(2, allWorkouts.size)
    }

    @Test
    fun testExportCsvGeneration() {
        val settings = UserSettings()
        val csvMap = backupManager.exportCsvFiles(settings)

        assertTrue(csvMap.containsKey("workouts.csv"))
        assertTrue(csvMap.containsKey("sets.csv"))
        assertTrue(csvMap.containsKey("personal_records.csv"))
        assertTrue(csvMap.containsKey("custom_routines.csv"))
        assertTrue(csvMap.containsKey("custom_exercises.csv"))

        assertTrue(csvMap["workouts.csv"]!!.startsWith("id,title,splitType"))
        assertTrue(csvMap["sets.csv"]!!.startsWith("workoutId,exerciseId"))
    }

    @Test
    fun testImportMessagesFollowActiveLanguage() {
        // 1. Missing safety snapshot message (on fresh DB)
        val snapEn = backupManager.restoreSafetySnapshot(UserSettings(), strings = com.bearbones.kumalift.core.localization.EnStrings)
        val snapId = backupManager.restoreSafetySnapshot(UserSettings(), strings = com.bearbones.kumalift.core.localization.IdStrings)
        assertEquals(com.bearbones.kumalift.core.localization.EnStrings.noSnapshotAvailable, snapEn.message)
        assertEquals(com.bearbones.kumalift.core.localization.IdStrings.noSnapshotAvailable, snapId.message)

        // 2. Invalid JSON messages
        val errEn = backupManager.importBackup("not-json", ImportMode.MERGE, UserSettings(), strings = com.bearbones.kumalift.core.localization.EnStrings)
        val errId = backupManager.importBackup("not-json", ImportMode.MERGE, UserSettings(), strings = com.bearbones.kumalift.core.localization.IdStrings)
        assertTrue(errEn.message.startsWith("Invalid or corrupted JSON format"))
        assertTrue(errId.message.startsWith("Format JSON tidak valid atau rusak"))

        // 3. Successful REPLACE messages
        val payload = backupManager.createBackupPayload(UserSettings())
        val jsonStr = kotlinx.serialization.json.Json.encodeToString(com.bearbones.kumalift.data.export.KumaBackupData.serializer(), payload)
        val resEn = backupManager.importBackup(jsonStr, ImportMode.REPLACE, UserSettings(), strings = com.bearbones.kumalift.core.localization.EnStrings)
        val resId = backupManager.importBackup(jsonStr, ImportMode.REPLACE, UserSettings(), strings = com.bearbones.kumalift.core.localization.IdStrings)
        assertTrue(resEn.message.startsWith("Successfully replaced"))
        assertTrue(resId.message.startsWith("Berhasil memulihkan (Timpa)"))

        // 4. Successful MERGE messages
        val mergeEn = backupManager.importBackup(jsonStr, ImportMode.MERGE, UserSettings(), strings = com.bearbones.kumalift.core.localization.EnStrings)
        val mergeId = backupManager.importBackup(jsonStr, ImportMode.MERGE, UserSettings(), strings = com.bearbones.kumalift.core.localization.IdStrings)
        assertTrue(mergeEn.message.startsWith("Successfully merged"))
        assertTrue(mergeId.message.startsWith("Berhasil menggabungkan"))
    }

    @Test
    fun testAutoBackupSettingsModelAndPersistence() {
        val initial = repository.loadUserSettings() ?: UserSettings()
        val customBackupSettings = initial.dataBackup.copy(
            autoBackupEnabled = true,
            autoBackupFrequency = com.bearbones.kumalift.domain.model.BackupFrequency.DAILY,
            autoBackupFolderUri = "content://com.android.externalstorage.documents/tree/primary%3ABackups",
            autoBackupFolderName = "Backups",
            autoBackupKeepLast = 10,
            lastBackupEpochMs = 1731553600000L,
            lastBackupResultSuccess = true,
            lastBackupResultError = null,
            lastBackupFileName = "KumaLift-backup-20261114-1200.kumalift"
        )
        val updated = initial.copy(dataBackup = customBackupSettings)
        repository.saveUserSettings(updated)

        val loaded = repository.loadUserSettings()
        assertNotNull(loaded)
        assertTrue(loaded.dataBackup.autoBackupEnabled)
        assertEquals(com.bearbones.kumalift.domain.model.BackupFrequency.DAILY, loaded.dataBackup.autoBackupFrequency)
        assertEquals("content://com.android.externalstorage.documents/tree/primary%3ABackups", loaded.dataBackup.autoBackupFolderUri)
        assertEquals("Backups", loaded.dataBackup.autoBackupFolderName)
        assertEquals(10, loaded.dataBackup.autoBackupKeepLast)
        assertEquals(1731553600000L, loaded.dataBackup.lastBackupEpochMs)
        assertEquals(true, loaded.dataBackup.lastBackupResultSuccess)
        assertEquals(null, loaded.dataBackup.lastBackupResultError)
        assertEquals("KumaLift-backup-20261114-1200.kumalift", loaded.dataBackup.lastBackupFileName)
    }

    @Test
    fun testAutoBackupPruningSimulation() {
        val keepLast = 3
        val mockFiles = listOf(
            "KumaLift-backup-20261110-1000.kumalift",
            "KumaLift-backup-20261111-1000.kumalift",
            "KumaLift-backup-20261112-1000.kumalift",
            "KumaLift-backup-20261113-1000.kumalift",
            "KumaLift-backup-20261114-1000.kumalift"
        )
        val sorted = mockFiles
            .filter { it.startsWith("KumaLift-backup-") && it.endsWith(".kumalift") }
            .sortedDescending()

        val retained = sorted.take(keepLast)
        val pruned = sorted.drop(keepLast)

        assertEquals(3, retained.size)
        assertEquals("KumaLift-backup-20261114-1000.kumalift", retained[0])
        assertEquals("KumaLift-backup-20261113-1000.kumalift", retained[1])
        assertEquals("KumaLift-backup-20261112-1000.kumalift", retained[2])

        assertEquals(2, pruned.size)
        assertTrue(pruned.contains("KumaLift-backup-20261111-1000.kumalift"))
        assertTrue(pruned.contains("KumaLift-backup-20261110-1000.kumalift"))
    }

    @Test
    fun testEncryptedPackageExportAndImportRoundTrip() {
        val exercise = Exercise(
            id = "custom_enc_1",
            name = "Encrypted Romanian Deadlift",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        repository.saveCustomExercise(exercise)

        val settings = UserSettings()
        val password = "UltraSafePassword#2026"
        val encryptedPackage = backupManager.exportPackage(settings, password)

        // Wipe DB before restore
        repository.wipeAllUserData()
        assertTrue(repository.getAllCustomExercises().isEmpty())

        // Restore with correct password
        val result = backupManager.importBackupPackage(
            fileBytes = encryptedPackage,
            mode = ImportMode.REPLACE,
            currentSettings = settings,
            password = password
        )

        assertTrue(result.success, "Expected successful restore but got: ${result.message}")
        val restoredExercises = repository.getAllCustomExercises()
        assertEquals(1, restoredExercises.size)
        assertEquals("Encrypted Romanian Deadlift", restoredExercises[0].name)
    }

    @Test
    fun testEncryptedPackageWrongPasswordFails() {
        val settings = UserSettings()
        val password = "CorrectPassword123"
        val encryptedPackage = backupManager.exportPackage(settings, password)

        val result = backupManager.importBackupPackage(
            fileBytes = encryptedPackage,
            mode = ImportMode.REPLACE,
            currentSettings = settings,
            password = "WrongPassword999"
        )

        assertFalse(result.success)
        assertTrue(
            result.message.contains("Incorrect password or corrupted backup file") ||
            result.message.contains("Password required"),
            "Expected failure message but got: ${result.message}"
        )
    }

    @Test
    fun testScheduleEventsRoundTripReplace() {
        val event = WorkoutScheduleEvent(
            id = "sched_test_1",
            routineId = "rt_1",
            scheduledDate = "2026-11-28",
            status = ScheduleStatus.PLANNED,
            routineTitleSnapshot = "Leg Hypertrophy",
            splitTypeSnapshot = "Legs",
            notes = "Target 100kg squats",
            createdAtEpochMs = 1732000000000L,
            updatedAtEpochMs = 1732000000000L
        )
        repository.insertScheduleEvent(event)

        val settings = UserSettings()
        val jsonStr = backupManager.exportJson(settings)

        // Wipe data
        repository.wipeAllUserData()
        assertEquals(0, repository.getAllScheduleEvents().size)

        // Restore via replace
        val result = backupManager.importBackup(jsonStr, ImportMode.REPLACE, settings)
        assertTrue(result.success, "Replace import should succeed: ${result.message}")

        val restoredEvents = repository.getAllScheduleEvents()
        assertEquals(1, restoredEvents.size)
        val restored = restoredEvents[0]
        assertEquals("sched_test_1", restored.id)
        assertEquals("rt_1", restored.routineId)
        assertEquals("2026-11-28", restored.scheduledDate)
        assertEquals(ScheduleStatus.PLANNED, restored.status)
        assertEquals("Leg Hypertrophy", restored.routineTitleSnapshot)
        assertEquals("Target 100kg squats", restored.notes)
    }

    @Test
    fun testScheduleEventsRoundTripMerge() {
        val existingEvent = WorkoutScheduleEvent(
            id = "sched_existing",
            routineId = "rt_existing",
            scheduledDate = "2026-11-27",
            status = ScheduleStatus.COMPLETED,
            routineTitleSnapshot = "Chest Day",
            createdAtEpochMs = 1731900000000L,
            updatedAtEpochMs = 1731900000000L
        )
        repository.insertScheduleEvent(existingEvent)

        val newEvent = WorkoutScheduleEvent(
            id = "sched_imported",
            routineId = "rt_new",
            scheduledDate = "2026-11-29",
            status = ScheduleStatus.PLANNED,
            routineTitleSnapshot = "Back & Biceps",
            createdAtEpochMs = 1732100000000L,
            updatedAtEpochMs = 1732100000000L
        )

        val settings = UserSettings()
        val backupData = com.bearbones.kumalift.data.export.KumaBackupData(
            schemaVersion = 1,
            exportedAtEpochMs = 1732100000000L,
            settings = settings,
            scheduledEvents = listOf(existingEvent, newEvent)
        )
        val jsonStr = kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(
            com.bearbones.kumalift.data.export.KumaBackupData.serializer(),
            backupData
        )

        val result = backupManager.importBackup(jsonStr, ImportMode.MERGE, settings)
        assertTrue(result.success, "Merge import should succeed: ${result.message}")

        val allEvents = repository.getAllScheduleEvents()
        assertEquals(2, allEvents.size)
        assertTrue(allEvents.any { it.id == "sched_existing" })
        assertTrue(allEvents.any { it.id == "sched_imported" })
    }

    @Test
    fun testLegacyBackupWithoutScheduledEventsImportsCleanly() {
        val settings = UserSettings()
        // Legacy JSON without "scheduledEvents" field
        val legacyJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1730000000000,
              "appVersion": "1.9.0",
              "settings": ${kotlinx.serialization.json.Json.encodeToString(UserSettings.serializer(), settings)},
              "workouts": [],
              "personalRecords": [],
              "customRoutines": [],
              "customExercises": [],
              "trainingPrograms": []
            }
        """.trimIndent()

        val result = backupManager.importBackup(legacyJson, ImportMode.REPLACE, settings)
        assertTrue(result.success, "Legacy backup without scheduledEvents field must import without error")
        val events = repository.getAllScheduleEvents()
        assertEquals(0, events.size)
    }

    @Test
    fun testDuplicateBackupGuardBlocksSameDayUnchangedAndAllowsAnyChangeOrNewDay() {
        val baseSettings = UserSettings()
        val initialHash = backupManager.computeContentHash(baseSettings)
        val todayNoonMs = 1764244800000L // fixed UTC timestamp

        val afterTodayBackup = baseSettings.copy(
            dataBackup = baseSettings.dataBackup.copy(
                lastBackupEpochMs = todayNoonMs,
                lastBackupResultSuccess = true,
                lastBackupFileName = "KumaLift-backup-test.kumalift",
                lastBackupContentHash = initialHash
            )
        )

        // Same day + unchanged data (ignoring transient lastBackupEpochMs/FileName) => duplicate detected!
        assertTrue(
            backupManager.isSameDataBackedUpToday(
                settings = afterTodayBackup,
                nowEpochMs = todayNoonMs + 3_600_000L, // +1 hour same day
                timeZone = kotlinx.datetime.TimeZone.UTC
            )
        )

        // Different day (+24 hours) with identical data => NOT duplicate, new daily backup allowed!
        assertEquals(
            false,
            backupManager.isSameDataBackedUpToday(
                settings = afterTodayBackup,
                nowEpochMs = todayNoonMs + 86_400_000L,
                timeZone = kotlinx.datetime.TimeZone.UTC
            )
        )

        // Tiny change in settings (e.g. bodyweight updated by 0.1 kg) => NOT duplicate!
        val tinySettingChange = afterTodayBackup.copy(
            profile = afterTodayBackup.profile.copy(bodyweightKg = 72.5)
        )
        assertEquals(
            false,
            backupManager.isSameDataBackedUpToday(
                settings = tinySettingChange,
                nowEpochMs = todayNoonMs + 3_600_000L,
                timeZone = kotlinx.datetime.TimeZone.UTC
            )
        )

        // Tiny change in DB data (e.g. 1 new schedule event added) => NOT duplicate!
        repository.insertScheduleEvent(
            WorkoutScheduleEvent(
                id = "sched_tiny_change",
                routineId = "rt_1",
                scheduledDate = "2026-11-28",
                status = ScheduleStatus.PLANNED,
                routineTitleSnapshot = "Push Day",
                createdAtEpochMs = todayNoonMs,
                updatedAtEpochMs = todayNoonMs
            )
        )
        assertEquals(
            false,
            backupManager.isSameDataBackedUpToday(
                settings = afterTodayBackup,
                nowEpochMs = todayNoonMs + 3_600_000L,
                timeZone = kotlinx.datetime.TimeZone.UTC
            )
        )
    }

    @Test
    fun testMergePreservesDistinctRepPrsReadinessAndRejectsInvalidSchemaVersion() {
        val settings = UserSettings()
        val readinessRepo = com.bearbones.kumalift.data.repository.DailyReadinessRepository(repository)
        val existingCheckIn = readinessRepo.recordCheckIn(
            sleep = 5,
            soreness = 5,
            energy = 5,
            stress = 5,
            notes = "existing note",
            dateString = "2026-11-28"
        )
        val existingPr = PersonalRecord(
            exerciseId = "ex_squat_merge",
            exerciseName = "Squat",
            weightKg = 140.0,
            reps = 1,
            estimated1RmKg = 140.0,
            dateAchieved = "Nov 27"
        )
        repository.savePersonalRecord(existingPr)

        // Invalid schemaVersion <= 0 must be rejected cleanly
        val invalidSchema = """{"schemaVersion":0,"exportedAtEpochMs":1,"settings":${kotlinx.serialization.json.Json.encodeToString(UserSettings.serializer(), settings)}}"""
        val badRes = backupManager.importBackup(invalidSchema, ImportMode.REPLACE, settings)
        assertFalse(badRes.success)

        // Merge with BOM, 5RM PR on same exercise, and conflicting readiness date
        val incomingPr = existingPr.copy(weightKg = 120.0, reps = 5, estimated1RmKg = 140.0)
        val (incomingPct, incomingRec) = com.bearbones.kumalift.domain.model.DailyReadinessCheckIn.calculate(1, 1, 1, 1)
        val incomingReadiness = com.bearbones.kumalift.domain.model.DailyReadinessCheckIn(
            id = "r_incoming",
            dateString = "2026-11-28",
            sleepScore = 1,
            sorenessScore = 1,
            energyScore = 1,
            stressScore = 1,
            overallPercentage = incomingPct,
            recommendation = incomingRec,
            notes = "should not overwrite",
            createdAtEpochMs = 1L
        )
        val mergeJson = "\uFEFF" + """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1730000000000,
              "appVersion": "1.0.0",
              "settings": ${kotlinx.serialization.json.Json.encodeToString(UserSettings.serializer(), settings)},
              "workouts": [],
              "personalRecords": [${kotlinx.serialization.json.Json.encodeToString(PersonalRecord.serializer(), incomingPr)}],
              "customRoutines": [],
              "customExercises": [],
              "trainingPrograms": [],
              "dailyReadiness": [${kotlinx.serialization.json.Json.encodeToString(com.bearbones.kumalift.domain.model.DailyReadinessCheckIn.serializer(), incomingReadiness)}]
            }
        """.trimIndent()
        val mergeRes = backupManager.importBackup(mergeJson, ImportMode.MERGE, settings)
        assertTrue(mergeRes.success, mergeRes.message)
        val mergedPrs = repository.getAllPersonalRecords().filter { it.exerciseId == "ex_squat_merge" }
        assertEquals(2, mergedPrs.size)
        val checkInAfter = repository.getAllDailyReadiness().first { it.dateString == "2026-11-28" }
        assertEquals(existingCheckIn.id, checkInAfter.id)
        assertEquals("existing note", checkInAfter.notes)
    }

    @Test
    fun testCsvExportEscapesQuotesAndFormulaPrefixes() {
        val maliciousWorkout = Workout(
            id = "w_csv_sec",
            title = """=CMD|"calc",A1""",
            startTimeEpochMs = 1730000000000L,
            durationSeconds = 600L,
            notes = """+SUM(1,2) "quoted"""",
            exercises = listOf(
                WorkoutExercise(
                    id = "we_csv",
                    exercise = Exercise(
                        id = "ex_csv",
                        name = "-Bench \"Press\"",
                        primaryMuscle = MuscleGroup.CHEST,
                        equipment = Equipment.BARBELL
                    ),
                    sets = listOf(
                        SetLog(id = "s_csv", setNumber = 1, weightKg = 60.0, reps = 8, isCompleted = true)
                    )
                )
            ),
            isFinished = true
        )
        repository.saveCompletedWorkout(maliciousWorkout)
        repository.insertScheduleEvent(
            WorkoutScheduleEvent(
                id = "sched_csv_sec",
                routineId = "rt_csv",
                scheduledDate = "2026-11-28",
                status = ScheduleStatus.PLANNED,
                routineTitleSnapshot = "@IMPORTXML(A1)",
                notes = "+SUM(1,2) \"quoted\"",
                createdAtEpochMs = 1730000000000L,
                updatedAtEpochMs = 1730000000000L
            )
        )
        val csvFiles = backupManager.exportCsvFiles(UserSettings())
        val workoutsCsv = csvFiles["workouts.csv"].orEmpty()
        val setsCsv = csvFiles["sets.csv"].orEmpty()
        val schedCsv = csvFiles["schedule_events.csv"].orEmpty()
        assertTrue(workoutsCsv.contains("\"'=CMD|\"\"calc\"\",A1\""), "Expected formula-neutralized escaped title in:\n$workoutsCsv")
        assertTrue(setsCsv.contains("\"'-Bench \"\"Press\"\"\""), "Expected escaped exercise name in:\n$setsCsv")
        assertTrue(schedCsv.contains("\"'@IMPORTXML(A1)\""), "Expected escaped snapshot in:\n$schedCsv")
        assertTrue(schedCsv.contains("\"'+SUM(1,2) \"\"quoted\"\"\""), "Expected escaped notes in:\n$schedCsv")
    }

    @Test
    fun testReplaceImportPreservesLocalAiChatsAndProgressPhotos() {
        val settings = UserSettings()
        repository.saveCustomExercise(
            Exercise(
                id = "custom_old_ex",
                name = "Old Custom Lift",
                primaryMuscle = MuscleGroup.BACK,
                equipment = Equipment.DUMBBELL,
                movementType = MovementType.COMPOUND
            )
        )
        val backupJson = backupManager.exportJson(settings)

        // Add local-only data excluded from backup JSON
        repository.saveAiChatThread(
            AiChatThread(
                id = "thread_local_keep",
                title = "Shoulder rehab advice",
                contextSummary = "Keep pressing lighter",
                messageCount = 1,
                createdAtEpochMs = 1732000000000L,
                updatedAtEpochMs = 1732000000000L
            )
        )
        repository.saveAiChatMessage(
            AiChatMessage(
                id = "msg_local_keep",
                role = AiChatRole.USER,
                text = "Should I pause bench press?",
                threadId = "thread_local_keep",
                createdAtEpochMs = 1732000001000L
            )
        )
        repository.saveProgressPhoto(
            ProgressPhotoEntry(
                id = "photo_local_keep",
                imagePath = "/tmp/progress_1.jpg",
                capturedDateEpochMs = 1732000000000L,
                note = "Week 4 check-in"
            )
        )

        // Mutate backup-managed data then restore via ImportMode.REPLACE
        repository.saveCustomExercise(
            Exercise(
                id = "custom_after_ex",
                name = "Temp After Lift",
                primaryMuscle = MuscleGroup.LEGS,
                equipment = Equipment.BARBELL,
                movementType = MovementType.COMPOUND
            )
        )
        val result = backupManager.importBackup(backupJson, ImportMode.REPLACE, settings)
        assertTrue(result.success, "Replace restore should succeed: ${result.message}")

        // Backup-managed data restored cleanly
        val exercises = repository.getAllCustomExercises().map { it.id }
        assertEquals(listOf("custom_old_ex"), exercises)

        // Local-only AI threads/messages and progress photos must survive REPLACE import
        assertEquals(1, repository.getAllAiChatThreads().size)
        assertEquals("thread_local_keep", repository.getAllAiChatThreads().first().id)
        assertEquals(1, repository.getAiChatMessages("thread_local_keep").size)
        assertEquals(1, repository.getAllProgressPhotos().size)
        assertEquals("photo_local_keep", repository.getAllProgressPhotos().first().id)
    }

    @Test
    fun testSetIsPrPersistsAndExerciseNotesSurviveReplaceAndWipeClearsSafetySnapshot() {
        val settings = UserSettings()
        val bench = Exercise(
            id = "ex_bench_note_test",
            name = "Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        repository.saveCompletedWorkout(
            Workout(
                id = "w_pr_persist",
                title = "Chest",
                splitType = "Push",
                startTimeEpochMs = 1732000000000L,
                endTimeEpochMs = 1732003600000L,
                durationSeconds = 3600L,
                isFinished = true,
                exercises = listOf(
                    WorkoutExercise(
                        id = "we_pr_1",
                        exercise = bench,
                        sets = listOf(
                            SetLog(id = "set_pr_yes", setNumber = 1, weightKg = 100.0, reps = 5, isCompleted = true, isPr = true),
                            SetLog(id = "set_pr_no", setNumber = 2, weightKg = 90.0, reps = 5, isCompleted = true, isPr = false)
                        )
                    )
                )
            )
        )
        repository.saveExercisePinnedNote("ex_bench_note_test", "Pinch shoulder blades")

        val loadedWorkouts = repository.getCompletedWorkouts()
        val sets = loadedWorkouts.first { it.id == "w_pr_persist" }.exercises.first().sets
        assertTrue(sets.first { it.id == "set_pr_yes" }.isPr)
        assertFalse(sets.first { it.id == "set_pr_no" }.isPr)

        val backupJson = backupManager.exportJson(settings)
        repository.saveExercisePinnedNote("ex_bench_note_test", "Temporary override")
        val restoreRes = backupManager.importBackup(backupJson, ImportMode.REPLACE, settings)
        assertTrue(restoreRes.success)
        assertEquals("Pinch shoulder blades", repository.getAllExerciseNotes()["ex_bench_note_test"])
        assertNotNull(repository.getLatestSafetySnapshot())

        repository.wipeAllUserData()
        assertEquals(null, repository.getLatestSafetySnapshot())
    }

    @Test
    fun testImportBackupMigratesLegacySettingsAndPreservesExplicitPrograms() {
        val legacySettingsBackup = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1732000000000,
              "appVersion": "2.0.0",
              "settings": {
                "notifications": {
                  "restTimerSound": "BEEP",
                  "restTimerVibrate": false
                },
                "logging": {
                  "inlineTimer": true
                }
              }
            }
        """.trimIndent()

        var restoredSettings: UserSettings? = null
        val legacyRes = backupManager.importBackup(
            jsonString = legacySettingsBackup,
            mode = ImportMode.REPLACE,
            currentSettings = UserSettings(),
            onSettingsRestored = { restoredSettings = it }
        )
        assertTrue(legacyRes.success, "Legacy settings backup should import cleanly: ${legacyRes.message}")
        assertNotNull(restoredSettings)
        assertTrue(
            repository.getAllTrainingPrograms().any { it.id == com.bearbones.kumalift.domain.model.DEFAULT_PROGRAM_ID },
            "Backups omitting trainingPrograms should retain default hypertrophy program"
        )

        val explicitEmptyProgramsBackup = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1732000100000,
              "appVersion": "2.0.0",
              "settings": {},
              "trainingPrograms": [
                {
                  "id": "prog_custom_only",
                  "name": "Custom Strength Block"
                }
              ]
            }
        """.trimIndent()

        val customRes = backupManager.importBackup(
            jsonString = explicitEmptyProgramsBackup,
            mode = ImportMode.REPLACE,
            currentSettings = UserSettings()
        )
        assertTrue(customRes.success, "Explicit trainingPrograms backup should succeed: ${customRes.message}")
        val restoredProgramIds = repository.getAllTrainingPrograms().map { it.id }
        assertEquals(listOf("prog_custom_only"), restoredProgramIds)
    }

    @Test
    fun testCsvExportRecalculatesVolumeAndOmitsFakeZerosForNulls() {
        val workout = Workout(
            id = "w_csv_math",
            title = "CSV Null Test",
            splitType = "Full Body",
            startTimeEpochMs = 1732000000000L,
            endTimeEpochMs = null,
            durationSeconds = 1800L,
            avgHeartRateBpm = null,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_csv",
                    exercise = Exercise(
                        id = "ex_csv_pu",
                        name = "Pull Up",
                        primaryMuscle = MuscleGroup.BACK,
                        equipment = Equipment.BODYWEIGHT,
                        movementType = MovementType.COMPOUND
                    ),
                    sets = listOf(
                        SetLog("s_csv_1", 1, SetType.NORMAL, weightKg = 10.0, reps = 10, isCompleted = true, rpe = null)
                    )
                )
            )
        )
        repository.saveCompletedWorkout(workout)

        val settings = UserSettings(
            profile = ProfileSettings(bodyweightKg = 70.0),
            calculations = com.bearbones.kumalift.domain.model.CalculationSettings(
                bodyweightVolumeMode = com.bearbones.kumalift.domain.model.BodyweightVolumeMode.BODYWEIGHT_PLUS_ADDED
            )
        )
        val csv = backupManager.exportCsvFiles(settings)
        val workoutsRow = csv["workouts.csv"]!!.lines().first { it.contains("w_csv_math") }
        val setsRow = csv["sets.csv"]!!.lines().first { it.contains("w_csv_math") }

        assertTrue(workoutsRow.contains(",800.0,"), "Expected bodyweight-adjusted volume 800.0 in: $workoutsRow")
        assertTrue(workoutsRow.endsWith(","), "Expected empty trailing cell for null avgHeartRateBpm in: $workoutsRow")
        assertTrue(!workoutsRow.contains(",0,"), "Must never emit fake 0 for nullable numeric cells in: $workoutsRow")
        assertTrue(setsRow.endsWith(","), "Expected empty trailing cell for null rpe in: $setsRow")
    }

    @Test
    fun testScenarioF_personalExerciseLibraryMediaAndAnimatedGifBackupRestoreRoundTrip() {
        val tempRoot = java.nio.file.Files.createTempDirectory("kuma_ex_media_backup_test").toFile()
        try {
            val mediaDir = java.io.File(tempRoot, "custom_exercise_media").apply { mkdirs() }
            val testStorage = object : com.bearbones.kumalift.core.media.ExerciseMediaStorage {
                override fun isManagedCustomMediaPath(path: String?): Boolean =
                    !path.isNullOrBlank() && path.startsWith(mediaDir.absolutePath)

                override fun readMediaBytes(path: String): ByteArray? {
                    val f = java.io.File(path)
                    return if (f.isFile) f.readBytes() else null
                }

                override fun saveMediaBytes(exerciseId: String, extension: String, bytes: ByteArray): String {
                    val out = java.io.File(mediaDir, "${exerciseId}_${System.nanoTime()}.$extension")
                    out.writeBytes(bytes)
                    return out.absolutePath
                }

                override fun deleteMediaFile(path: String?): Boolean {
                    if (path.isNullOrBlank()) return false
                    return java.io.File(path).delete()
                }

                override fun listManagedMediaPaths(): Set<String> =
                    mediaDir.listFiles()?.filter { it.isFile }?.map { it.absolutePath }?.toSet().orEmpty()
            }

            val mgr = DataBackupManager(repository, mediaStorage = testStorage)

            // Minimal valid animated GIF89a (2 frames) and valid PNG bytes
            val animatedGifBytes = "GIF89a".encodeToByteArray() + byteArrayOf(
                0x02, 0x00, 0x02, 0x00, 0x80.toByte(), 0x00, 0x00,
                0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x00, 0x00, 0x00,
                0x21, 0xFF.toByte(), 0x0B,
                0x4E, 0x45, 0x54, 0x53, 0x43, 0x41, 0x50, 0x45, 0x32, 0x2E, 0x30,
                0x03, 0x01, 0x00, 0x00, 0x00,
                0x21, 0xF9.toByte(), 0x04, 0x00, 0x0A, 0x00, 0x00, 0x00,
                0x2C, 0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x02, 0x02, 0x44, 0x01, 0x00,
                0x21, 0xF9.toByte(), 0x04, 0x00, 0x0A, 0x00, 0x00, 0x00,
                0x2C, 0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x02, 0x02, 0x44, 0x01, 0x00,
                0x3B
            )
            val pngBytes = byteArrayOf(
                0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
            )

            val gifPath = testStorage.saveMediaBytes("custom_gif_plank", "gif", animatedGifBytes)
            val pngPath = testStorage.saveMediaBytes("custom_png_sled", "png", pngBytes)

            val gifCustom = Exercise(
                id = "custom_gif_plank",
                name = "RKC Plank",
                primaryMuscle = MuscleGroup.CORE,
                subMuscle = "Deep Core",
                secondaryMuscles = listOf(MuscleGroup.ARMS),
                secondaryMuscleDetails = "Glutes, Lats",
                equipment = Equipment.BODYWEIGHT,
                movementType = MovementType.ISOLATION,
                description = "Maximum full-body tension plank.",
                instructionSteps = listOf("Brace hard", "Tuck pelvis"),
                gifUrl = gifPath,
                thumbnailUrl = gifPath,
                loggingType = com.bearbones.kumalift.domain.model.ExerciseLoggingType.TIME,
                isIsometric = true
            )
            val pngCustom = Exercise(
                id = "custom_png_sled",
                name = "Backward Sled Push",
                primaryMuscle = MuscleGroup.FULL_BODY,
                subMuscle = "Quadriceps",
                equipment = Equipment.OTHER,
                equipmentDetail = "Drive Sled",
                movementType = MovementType.COMPOUND,
                description = "Knee rehab sled push.",
                instructionSteps = listOf("Lean back", "Drive through toes"),
                gifUrl = pngPath,
                thumbnailUrl = pngPath
            )
            repository.saveCustomExercise(gifCustom)
            repository.saveCustomExercise(pngCustom)
            repository.saveCustomRoutine(
                RoutineBlueprint(
                    id = "rt_custom_media_check",
                    title = "Media Routine",
                    splitCategory = "Full Body",
                    muscleFocus = "Core",
                    exerciseConfigs = listOf(
                        com.bearbones.kumalift.domain.model.RoutineExerciseConfig(
                            exercise = gifCustom,
                            targetSets = 3,
                            targetReps = null,
                            targetDurationSeconds = 40
                        )
                    )
                )
            )

            // Export encrypted .kumalift package
            val encryptedPkg = mgr.exportPackage(UserSettings(), password = "StrongMediaBackup!1")

            // Verify fail-closed: missing physical media file makes backup throw instead of succeeding silently
            assertTrue(java.io.File(pngPath).delete())
            var backupFailedOnMissingMedia = false
            try {
                mgr.exportPackage(UserSettings(), password = "StrongMediaBackup!1")
            } catch (_: com.bearbones.kumalift.core.backup.BackupException) {
                backupFailedOnMissingMedia = true
            }
            assertTrue(backupFailedOnMissingMedia, "Backup MUST fail loudly if custom media file cannot be read")

            // Wipe DB & wipe local media directory (simulating clean fresh device)
            repository.wipeAllUserData()
            mediaDir.listFiles()?.forEach { it.delete() }
            assertEquals(0, repository.getAllCustomExercises().size)
            assertEquals(0, testStorage.listManagedMediaPaths().size)

            // Restore encrypted backup on clean state
            val restoreRes = mgr.importBackupPackage(
                fileBytes = encryptedPkg,
                mode = ImportMode.REPLACE,
                currentSettings = UserSettings(),
                password = "StrongMediaBackup!1"
            )
            assertTrue(restoreRes.success, "Restore failed: ${restoreRes.message}")
            assertEquals(2, restoreRes.exercisesCount)

            val restoredMap = repository.getAllCustomExercises().associateBy { it.id }
            val restoredGifEx = restoredMap["custom_gif_plank"]
            val restoredPngEx = restoredMap["custom_png_sled"]
            assertNotNull(restoredGifEx)
            assertNotNull(restoredPngEx)

            assertEquals("Maximum full-body tension plank.", restoredGifEx.description)
            assertEquals(listOf("Brace hard", "Tuck pelvis"), restoredGifEx.instructionSteps)
            assertEquals(com.bearbones.kumalift.domain.model.ExerciseLoggingType.TIME, restoredGifEx.effectiveLoggingType())
            assertEquals("Drive Sled", restoredPngEx.equipmentDetail)
            assertEquals("Quadriceps", restoredPngEx.subMuscle)

            // Verify GIF bytes are intact & animated header preserved verbatim
            val restoredGifBytes = testStorage.readMediaBytes(restoredGifEx.gifUrl!!)
            val restoredPngBytes = testStorage.readMediaBytes(restoredPngEx.gifUrl!!)
            assertNotNull(restoredGifBytes)
            assertNotNull(restoredPngBytes)
            assertTrue(animatedGifBytes.contentEquals(restoredGifBytes), "Animated GIF bytes must match verbatim after restore")
            assertTrue(pngBytes.contentEquals(restoredPngBytes), "PNG image bytes must match verbatim after restore")
            assertEquals("GIF89a", restoredGifBytes.decodeToString(0, 6))

            // Verify routine resolves restored custom exercise with its new local media path & no built-in duplication
            val restoredRoutine = repository.getAllCustomRoutines { id ->
                restoredMap[id] ?: com.bearbones.kumalift.data.local.ExerciseDataset.allExercises.find { it.id == id }
            }.single { it.id == "rt_custom_media_check" }
            assertEquals(restoredGifEx.gifUrl, restoredRoutine.effectiveConfigs.single().exercise.gifUrl)
            assertTrue(restoredMap.keys.none { it in com.bearbones.kumalift.data.local.ExerciseDataset.allExerciseIds })
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
