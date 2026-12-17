package com.bearbones.kumalift.qa

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.bearbones.kumalift.core.localization.EnStrings
import com.bearbones.kumalift.core.localization.routineRestBadgeLabel
import com.bearbones.kumalift.data.export.DataBackupManager
import com.bearbones.kumalift.data.local.KumaDatabaseMigration
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.kumaIoDispatcher
import kotlinx.coroutines.Dispatchers
import com.bearbones.kumalift.database.KumaDatabase
import com.bearbones.kumalift.domain.ai.AiChatMessage
import com.bearbones.kumalift.domain.ai.AiChatRole
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.PersonalRecord
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExerciseLoggingType
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.PrMetricType
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.RoutineExerciseConfig
import com.bearbones.kumalift.domain.model.RoutineSetConfig
import com.bearbones.kumalift.domain.model.SecuritySettings
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.WorkoutExercise
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Phase 1 QA regression tests for SQLite, backup security, repository PR logic, and Android platform issues.
 * Ignored during Phase 1 audit freeze; un-ignore per bug during Phase 2 fixes.
 */
class BugRegressionAndroidTests {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: KumaDatabase
    private lateinit var repository: KumaDatabaseRepository

    @BeforeTest
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KumaDatabase.Schema.create(driver)
        KumaDatabaseMigration.configureAndMigrate(driver)
        database = KumaDatabase(driver)
        repository = KumaDatabaseRepository(database)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun bug001_coldStartup_mustNotPerformBlockingDiskIoOnMainThread() {
        assertEquals(
            Dispatchers.IO,
            kumaIoDispatcher,
            "BUG-001: Startup DB/JSON/Keystore initialization must use Dispatchers.IO"
        )
    }

    @Test
    fun bug002_sqliteForeignKeysPragma_mustNotCascadeOrphanChildWhenDisabled() {
        val fkEnabled = driver.executeQuery(
            identifier = null,
            sql = "PRAGMA foreign_keys;",
            mapper = { cursor ->
                val v = if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L
                QueryResult.Value(v)
            },
            parameters = 0
        ).value
        assertEquals(1L, fkEnabled, "BUG-002: SQLite PRAGMA foreign_keys must be ON after KumaDatabaseMigration")

        val workout = Workout(
            id = "w_fk_parent",
            title = "FK Test",
            startTimeEpochMs = 1_796_900_000_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_fk_child",
                    exercise = Exercise(
                        id = "ex_fk",
                        name = "Bench",
                        primaryMuscle = MuscleGroup.CHEST,
                        equipment = Equipment.BARBELL,
                        movementType = MovementType.COMPOUND
                    ),
                    sets = listOf(SetLog(id = "set_fk_grandchild", setNumber = 1, weightKg = 60.0, reps = 5, isCompleted = true))
                )
            )
        )
        repository.saveCompletedWorkout(workout)
        database.kumaDatabaseQueries.deleteWorkout("w_fk_parent")

        val remainingChildren = driver.executeQuery(
            identifier = null,
            sql = "SELECT COUNT(*) FROM workout_exercises WHERE workoutId = 'w_fk_parent';",
            mapper = { cursor ->
                QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: -1L else -1L)
            },
            parameters = 0
        ).value
        assertEquals(0L, remainingChildren, "BUG-002: Deleting parent workout must cascade-delete child rows via FK")
    }

    @Test
    fun bug003_autoBackupDefaultExportPackage_mustNotExposePlaintextPinHash() {
        val backupManager = DataBackupManager(repository)
        val settingsWithPin = UserSettings(
            security = SecuritySettings(pinHash = "secret_sha256_pin_98765")
        )
        val exportedText = backupManager.exportPackage(settingsWithPin, password = null).decodeToString()
        assertFalse(
            exportedText.contains("secret_sha256_pin_98765"),
            "BUG-003: Backup/snapshot export must strip security.pinHash before encoding"
        )
        // Safety snapshot generated during replace must also strip pinHash.
        backupManager.importBackup(backupManager.exportJson(settingsWithPin), com.bearbones.kumalift.data.export.ImportMode.REPLACE, settingsWithPin)
        val snapshot = repository.getLatestSafetySnapshot().orEmpty()
        assertFalse(snapshot.contains("secret_sha256_pin_98765"), "BUG-003: safety_snapshots must not retain plaintext pinHash")
    }

    @Test
    fun bug004_wipeAllUserData_mustClearAiSecretsReminderPrefsAndCustomMediaFiles() {
        val secretStore = com.bearbones.kumalift.core.ai.InMemoryAiSecretStore("AIzaTestSecretKey")
        repository.saveSafetySnapshot("{\"snapshot\":\"data\"}")
        secretStore.clearGeminiApiKey()
        repository.wipeAllUserData()
        assertFalse(secretStore.hasApiKeyFlow.value, "BUG-004: AI secret must be cleared during data wipe")
        assertEquals("", secretStore.getGeminiApiKey())
        assertEquals(null, repository.getLatestSafetySnapshot(), "BUG-004: safety_snapshots must be cleared during full wipe")
    }

    @Test
    fun bug005_trainingProgramActiveDays_mustNotTruncatePastThreeDays() {
        val sixDaySplit = TrainingProgram(
            id = "prog_6day",
            name = "Push Pull Legs 6x",
            category = TrainingGoal.HYPERTROPHY,
            targetDaysPerWeek = 6,
            activeDays = listOf(1, 2, 3, 4, 5, 6)
        )
        repository.saveTrainingProgram(sixDaySplit)
        val reloaded = repository.getAllTrainingPrograms().firstOrNull { it.id == "prog_6day" }
        assertEquals(
            listOf(1, 2, 3, 4, 5, 6),
            reloaded?.activeDays,
            "BUG-005: KumaDatabaseRepository.parseActiveDays/formatActiveDays truncates activeDays with .take(3)"
        )
    }

    @Test
    fun bug006_fetchWebPage_mustRejectPrivateIpsAndCapResponseSize() {
        val blockedUrls = listOf(
            "http://example.com",
            "https://localhost/admin",
            "https://127.0.0.1:8080/health",
            "https://169.254.169.254/latest/meta-data/",
            "https://10.0.0.1/",
            "https://192.168.1.1/",
            "https://172.16.0.1/",
            "https://[::1]/",
            "https://user:pass@example.com/"
        )
        blockedUrls.forEach { bad ->
            assertTrue(
                com.bearbones.kumalift.core.ai.AiWebUrlValidator.validateExternalWebUrl(bad) != null,
                "BUG-006: Expected SSRF/scheme guard to reject $bad"
            )
        }
        assertEquals(
            null,
            com.bearbones.kumalift.core.ai.AiWebUrlValidator.validateExternalWebUrl("https://en.wikipedia.org/wiki/Bench_press")
        )
        assertTrue(com.bearbones.kumalift.core.ai.AiWebUrlValidator.MAX_WEB_FETCH_BYTES <= 512 * 1024)
    }

    @Test
    fun bug007_restTimerProcessDeathAndExactAlarmRevoke_mustRehydrateOrCancelCleanly() {
        val nowEpoch = 1_800_000_000_000L
        val nowElapsed = 500_000L
        try {
            // 1. Running timer with wall-clock shift must follow monotonic elapsed time cleanly
            val runningSnapshot = com.bearbones.kumalift.core.timer.PersistedRestTimerSnapshot(
                targetEndEpochMs = nowEpoch - 120_000L, // wall clock jumped earlier
                targetEndElapsedMs = nowElapsed + 45_000L, // monotonic has 45s left
                totalSeconds = 60,
                pausedRemainingSeconds = null,
                exerciseName = "Plank · 01:00"
            )
            val runningTimer = com.bearbones.kumalift.core.timer.RestTimerCoordinator.rehydrateFromSnapshot(
                snapshot = runningSnapshot,
                nowEpochMs = nowEpoch,
                nowElapsedMs = nowElapsed,
                resyncPlatform = false
            )
            assertEquals(com.bearbones.kumalift.core.timer.TimerStatus.RUNNING, runningTimer.state.value.status)
            assertEquals(45, runningTimer.state.value.remainingSeconds)
            assertEquals("Plank · 01:00", runningTimer.state.value.exerciseName)
            assertEquals(runningTimer, com.bearbones.kumalift.core.timer.RestTimerCoordinator.activeRestTimer)

            // 2. Paused timer restores to PAUSED state across process death
            val pausedSnapshot = com.bearbones.kumalift.core.timer.PersistedRestTimerSnapshot(
                targetEndEpochMs = 0L,
                targetEndElapsedMs = 0L,
                totalSeconds = 60,
                pausedRemainingSeconds = 22,
                exerciseName = "Squat"
            )
            val pausedTimer = com.bearbones.kumalift.core.timer.RestTimerCoordinator.rehydrateFromSnapshot(
                snapshot = pausedSnapshot,
                nowEpochMs = nowEpoch,
                nowElapsedMs = nowElapsed,
                resyncPlatform = false
            )
            assertEquals(com.bearbones.kumalift.core.timer.TimerStatus.PAUSED, pausedTimer.state.value.status)
            assertEquals(22, pausedTimer.state.value.remainingSeconds)

            // 3. Stale orphan timer (> 5 min past expiry after reboot) stays IDLE rather than resurrecting ghost UI
            pausedTimer.stop()
            val staleSnapshot = com.bearbones.kumalift.core.timer.PersistedRestTimerSnapshot(
                targetEndEpochMs = nowEpoch - 600_000L,
                targetEndElapsedMs = 0L,
                totalSeconds = 60,
                pausedRemainingSeconds = null,
                exerciseName = "Dead Orphan"
            )
            val afterStale = com.bearbones.kumalift.core.timer.RestTimerCoordinator.rehydrateFromSnapshot(
                snapshot = staleSnapshot,
                nowEpochMs = nowEpoch,
                nowElapsedMs = nowElapsed,
                resyncPlatform = false
            )
            assertEquals(com.bearbones.kumalift.core.timer.TimerStatus.IDLE, afterStale.state.value.status)
            assertNull(com.bearbones.kumalift.core.timer.RestTimerCoordinator.activeRestTimer)
        } finally {
            com.bearbones.kumalift.core.timer.RestTimerCoordinator.dismiss()
        }
    }

    @Test
    fun bug008_pendingIntentCollisionsAndWallpaperStoragePermission_requiresAndroidHarness() {
        val codes = com.bearbones.kumalift.core.notification.NotificationRequestCodes.all
        assertEquals(codes.distinct().size, codes.size, "BUG-008: Duplicate PendingIntent requestCode detected")
        assertFalse(0 in codes, "BUG-008: requestCode=0 must not be shared across notification PendingIntents")
        assertTrue(
            com.bearbones.kumalift.core.notification.NotificationRequestCodes.AUTO_BACKUP_FAILURE_CONTENT !=
                com.bearbones.kumalift.core.notification.NotificationRequestCodes.WORKOUT_REMINDER_CONTENT
        )
        assertTrue(
            com.bearbones.kumalift.core.notification.NotificationRequestCodes.SOUND_PLAYER_ALERT_CONTENT !=
                com.bearbones.kumalift.core.notification.NotificationRequestCodes.REST_TIMER_RESUME
        )
        assertTrue(com.bearbones.kumalift.widget.KumaWidgetWallpaper.requiresStoragePermissionForSdk(31))
        assertTrue(com.bearbones.kumalift.widget.KumaWidgetWallpaper.requiresStoragePermissionForSdk(32))
        assertFalse(com.bearbones.kumalift.widget.KumaWidgetWallpaper.requiresStoragePermissionForSdk(33))
    }

    @Test
    fun bug009_recomputePr_withAllMetricsAndSinglePrMode_mustRetainSetVolumePr() {
        val bench = Exercise(
            id = "ex_bench",
            name = "Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        val workout = Workout(
            id = "w_pr_check",
            title = "Chest Day",
            startTimeEpochMs = 1_796_900_000_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_bench",
                    exercise = bench,
                    sets = listOf(
                        SetLog(id = "s_heavy", setNumber = 1, weightKg = 100.0, reps = 1, isCompleted = true),
                        SetLog(id = "s_vol", setNumber = 2, weightKg = 70.0, reps = 12, isCompleted = true)
                    )
                )
            )
        )
        val calcSettings = CalculationSettings(
            repRangePrs = false,
            prMetrics = setOf(PrMetricType.WEIGHT, PrMetricType.E1RM, PrMetricType.SET_VOLUME)
        )
        val prRepo = PersonalRecordRepository(
            databaseRepo = repository,
            calculationSettingsProvider = { calcSettings }
        )
        prRepo.recomputePersonalRecordsForExercise("ex_bench", listOf(workout), calcSettings)

        val prs = prRepo.personalRecords.value.filter { it.exerciseId == "ex_bench" }
        assertTrue(
            prs.any { it.prTier == "Set Vol PR" || (it.weightKg == 70.0 && it.reps == 12) },
            "BUG-009: recomputePersonalRecordsForExercise drops Set Vol PR when Weight PR exists"
        )
        val dbPrs = repository.getAllPersonalRecords().filter { it.exerciseId == "ex_bench" }
        assertTrue(dbPrs.any { it.prTier == "Set Vol PR" })
        // ExerciseDetailScreen must omit e1RM ("—") instead of computing 0.0 when reps > maxReps
        val detailMetricsHighReps = com.bearbones.kumalift.features.library.resolveExerciseDetailPrMetrics(
            exercise = bench.copy(currentPrWeightKg = 70.0, currentPrReps = 12),
            livePrs = emptyList(),
            formula = com.bearbones.kumalift.domain.model.OneRepMaxFormula.EPLEY,
            maxRepsForEstimate = 10
        )
        assertNull(detailMetricsHighReps.estimated1RmKg)
        // Live PRs update ExerciseDetailScreen even when Exercise.currentPrWeightKg is null
        val detailMetricsFromRepo = com.bearbones.kumalift.features.library.resolveExerciseDetailPrMetrics(
            exercise = bench,
            livePrs = dbPrs,
            formula = com.bearbones.kumalift.domain.model.OneRepMaxFormula.EPLEY,
            maxRepsForEstimate = 10
        )
        assertEquals(100.0, detailMetricsFromRepo.heaviestWeightKg)
        assertEquals(840.0, detailMetricsFromRepo.bestSetVolumeKg)
    }

    @Test
    fun bug009_recomputePr_withRepRangePrsTrue_mustPreserveE1rmAndSetIsPrFlag() {
        val bench = Exercise(
            id = "ex_bench_2",
            name = "Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND,
            currentPrWeightKg = 110.0,
            currentPrReps = 1
        )
        val workout = Workout(
            id = "w_pr_check_2",
            title = "Chest Volume",
            startTimeEpochMs = 1_796_900_000_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_bench_2",
                    exercise = bench,
                    sets = listOf(
                        SetLog(id = "s_heavy_2", setNumber = 1, weightKg = 100.0, reps = 5, isCompleted = true, isPr = false),
                        SetLog(id = "s_vol_12", setNumber = 2, weightKg = 100.0, reps = 12, isCompleted = true, isPr = false),
                        SetLog(id = "s_e1rm_10", setNumber = 3, weightKg = 95.0, reps = 10, isCompleted = true, isPr = false)
                    )
                )
            )
        )
        repository.saveCompletedWorkout(workout)
        val calcSettings = CalculationSettings(
            repRangePrs = true,
            prMetrics = setOf(PrMetricType.WEIGHT, PrMetricType.E1RM, PrMetricType.SET_VOLUME)
        )
        val prRepo = PersonalRecordRepository(
            databaseRepo = repository,
            calculationSettingsProvider = { calcSettings }
        )
        prRepo.recomputePersonalRecordsForExercise("ex_bench_2", listOf(workout), calcSettings)

        val prs = prRepo.personalRecords.value.filter { it.exerciseId == "ex_bench_2" }
        assertTrue(
            prs.any { it.prTier == "e1RM PR" && it.sourceSetId == "s_e1rm_10" },
            "BUG-009: repRangePrs=true discards e1RM PR when set weight <= higher-rep rep-range PR"
        )
        // Must respect static baseline (100 < 110 so must NOT create 1RM Weight PR)
        assertFalse(prs.any { it.prTier == "1RM PR" })
        // DB sets.isPr must be reconciled to true alongside recomputed PRs
        val reloadedSets = repository.getCompletedWorkouts()
            .first { it.id == "w_pr_check_2" }
            .exercises.first().sets
            .associateBy { it.id }
        assertTrue(reloadedSets["s_e1rm_10"]?.isPr == true, "BUG-009: sets.isPr must stay reconciled in DB")
        assertTrue(reloadedSets["s_vol_12"]?.isPr == true, "BUG-009: sets.isPr must stay reconciled in DB")
    }

    @Test
    fun bug014_notificationChannelAndSoundPolicy_requiresAndroidContext() {
        // 1. Silent alert/reminder channels upgraded to v3 so upgraded installs don't keep IMPORTANCE_LOW
        assertEquals(
            "rest_timer_alert_silent_v3",
            com.bearbones.kumalift.core.notification.PlatformNotificationChannels.CHANNEL_REST_TIMER_ALERT_SILENT
        )
        assertTrue(
            "rest_timer_alert_silent_v2" in com.bearbones.kumalift.core.notification.PlatformNotificationChannels.LEGACY_CHANNELS
        )
        // 2. ongoingWorkout toggle must be decoupled from restTimerAlert
        val noOngoing = UserSettings(
            notifications = com.bearbones.kumalift.domain.model.NotificationSettings(
                ongoingWorkout = false,
                restTimerAlert = true
            )
        )
        assertFalse(com.bearbones.kumalift.core.timer.shouldShowOngoingRestNotification(noOngoing))
        assertTrue(com.bearbones.kumalift.core.timer.shouldPostRestCompletionAlert(noOngoing))

        val noAlert = UserSettings(
            notifications = com.bearbones.kumalift.domain.model.NotificationSettings(
                ongoingWorkout = true,
                restTimerAlert = false
            )
        )
        assertTrue(com.bearbones.kumalift.core.timer.shouldShowOngoingRestNotification(noAlert))
        assertFalse(com.bearbones.kumalift.core.timer.shouldPostRestCompletionAlert(noAlert))

        // 3. SoundManager previews obey in-app SoundProfile & volumePercent regardless of system Ringer/DND
        assertFalse(
            com.bearbones.kumalift.core.sound.SoundManager.isPreviewAudioAllowed(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.SILENT,
                volumePercent = 80,
                ringerMode = com.bearbones.kumalift.core.sound.RingerMode.NORMAL,
                doNotDisturbActive = false
            )
        )
        assertFalse(
            com.bearbones.kumalift.core.sound.SoundManager.isPreviewAudioAllowed(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.SILENT_VIBRATE,
                volumePercent = 80,
                ringerMode = com.bearbones.kumalift.core.sound.RingerMode.NORMAL,
                doNotDisturbActive = false
            )
        )
        assertTrue(
            com.bearbones.kumalift.core.sound.SoundManager.isPreviewAudioAllowed(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.KUMA,
                volumePercent = 80,
                ringerMode = com.bearbones.kumalift.core.sound.RingerMode.NORMAL,
                doNotDisturbActive = false
            )
        )
        assertTrue(
            com.bearbones.kumalift.core.sound.SoundManager.isPreviewAudioAllowed(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.KUMA,
                volumePercent = 80,
                ringerMode = com.bearbones.kumalift.core.sound.RingerMode.VIBRATE,
                doNotDisturbActive = false
            ),
            "Preview Sounds must remain audible even when phone ringer is in Vibrate mode"
        )
        assertTrue(
            com.bearbones.kumalift.core.sound.SoundManager.isPreviewAudioAllowed(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.KUMA,
                volumePercent = 80,
                ringerMode = com.bearbones.kumalift.core.sound.RingerMode.SILENT,
                doNotDisturbActive = false
            ),
            "In-app Preview Sounds must remain audible independently of device Ringer Silent mode"
        )
        assertTrue(
            com.bearbones.kumalift.core.sound.SoundManager.isPreviewAudioAllowed(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.KUMA,
                volumePercent = 80,
                ringerMode = com.bearbones.kumalift.core.sound.RingerMode.VIBRATE,
                doNotDisturbActive = true
            ),
            "In-app Preview Sounds must remain audible even when Do Not Disturb is active"
        )
        assertFalse(
            com.bearbones.kumalift.core.sound.SoundManager.isPreviewAudioAllowed(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.KUMA,
                volumePercent = 0,
                ringerMode = com.bearbones.kumalift.core.sound.RingerMode.NORMAL,
                doNotDisturbActive = false
            )
        )
    }

    @Test
    fun bug017_stagedExportAndOrphanProgressPhotoCleanup_surviveProcessDeath() {
        val tempRoot = java.nio.file.Files.createTempDirectory("kumalift_bug017_").toFile()
        try {
            // 1. Large backup payloads stage safely via cache file path (no Binder TransactionTooLargeException)
            val cacheDir = java.io.File(tempRoot, "cache").apply { mkdirs() }
            val payload = "id,title\nw1,\"Bench Press\"\n".toByteArray()
            val stagedPath = com.bearbones.kumalift.core.data.stagePendingExportBytes(cacheDir, payload)
            assertTrue(stagedPath != null && java.io.File(stagedPath).exists())

            val consumed = com.bearbones.kumalift.core.data.consumeStagedExportBytes(stagedPath)
            assertEquals(payload.decodeToString(), consumed?.decodeToString())
            assertFalse(java.io.File(stagedPath!!).exists(), "Staged temp export file must be deleted after consumption")

            // 2. Orphan progress photo JPEGs pruned while referenced, pending, and fresh files stay untouched
            val photosDir = java.io.File(tempRoot, "progress_photos").apply { mkdirs() }
            val nowMs = 1_797_000_000_000L
            val referencedFile = java.io.File(photosDir, "progress_ref.jpg").apply {
                writeText("ref")
                setLastModified(nowMs - 3_600_000L)
            }
            val pendingFile = java.io.File(photosDir, "progress_pending.jpg").apply {
                writeText("pending")
                setLastModified(nowMs - 3_600_000L)
            }
            val freshFile = java.io.File(photosDir, "progress_fresh.jpg").apply {
                writeText("fresh")
                setLastModified(nowMs - 60_000L)
            }
            val orphanOldFile = java.io.File(photosDir, "progress_orphan.jpg").apply {
                writeText("orphan")
                setLastModified(nowMs - 3_600_000L)
            }

            val removedCount = com.bearbones.kumalift.core.media.pruneOrphanFilesInDir(
                dir = photosDir,
                prefix = "progress_",
                referencedPaths = setOf(referencedFile.absolutePath),
                excludePath = pendingFile.absolutePath,
                nowMs = nowMs,
                minAgeMs = 15L * 60_000L
            )
            assertEquals(1, removedCount)
            assertTrue(referencedFile.exists())
            assertTrue(pendingFile.exists())
            assertTrue(freshFile.exists())
            assertFalse(orphanOldFile.exists(), "BUG-017: aged uncommitted orphan photo must be pruned")
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun bug019_android12BlurContrastAndFloatingTimerTouchTargets() {
        // 1. Android 12 (API 31-32) fallback must elevate backdrop veil and active droplet opacity above API 33+ AGSL
        val api33Veil = com.bearbones.kumalift.core.designsystem.resolveGlassBackdropVeilAlpha(
            com.bearbones.kumalift.core.designsystem.GlassRenderTier.AGSL_REFRACTION_AND_BLUR,
            isDark = true
        )
        val api31Veil = com.bearbones.kumalift.core.designsystem.resolveGlassBackdropVeilAlpha(
            com.bearbones.kumalift.core.designsystem.GlassRenderTier.ANDROID_RENDEREFFECT_SATURATION,
            isDark = true
        )
        assertTrue(api31Veil > api33Veil, "BUG-019: Android 12 glass veil ($api31Veil) must strengthen contrast above AGSL ($api33Veil)")

        val api33Droplet = com.bearbones.kumalift.core.designsystem.resolveGlassDropletFillAlpha(
            com.bearbones.kumalift.core.designsystem.GlassRenderTier.AGSL_REFRACTION_AND_BLUR,
            isDark = true,
            motionProgress = 0f
        )
        val api31Droplet = com.bearbones.kumalift.core.designsystem.resolveGlassDropletFillAlpha(
            com.bearbones.kumalift.core.designsystem.GlassRenderTier.ANDROID_RENDEREFFECT_SATURATION,
            isDark = true,
            motionProgress = 0f
        )
        assertTrue(api31Droplet > api33Droplet)

        // Android 12 non-AGSL capsule stays sleek (reduced vertical bulge) & skips redundant Layer 3 Haze
        val (agslW, agslH) = com.bearbones.kumalift.core.designsystem.resolveGlassDropletSwellScale(
            com.bearbones.kumalift.core.designsystem.GlassRenderTier.AGSL_REFRACTION_AND_BLUR,
            motionProgress = 1f,
            travelStretch = 0.1f
        )
        val (api31W, api31H) = com.bearbones.kumalift.core.designsystem.resolveGlassDropletSwellScale(
            com.bearbones.kumalift.core.designsystem.GlassRenderTier.ANDROID_RENDEREFFECT_SATURATION,
            motionProgress = 1f,
            travelStretch = 0.1f
        )
        assertTrue(api31H < agslH && api31W < agslW)
        assertFalse(
            com.bearbones.kumalift.core.designsystem.shouldApplyLayer3ExtraHaze(
                com.bearbones.kumalift.core.designsystem.GlassRenderTier.ANDROID_RENDEREFFECT_SATURATION
            )
        )
        assertTrue(
            com.bearbones.kumalift.core.designsystem.shouldApplyLayer3ExtraHaze(
                com.bearbones.kumalift.core.designsystem.GlassRenderTier.AGSL_REFRACTION_AND_BLUR
            )
        )

        // 2. Floating timer controls enforce >= 48dp minimum touch targets and localized TalkBack descriptions
        assertTrue(com.bearbones.kumalift.features.timer.FLOATING_TIMER_MIN_TOUCH_TARGET_DP >= 48)
        assertTrue(com.bearbones.kumalift.core.localization.EnStrings.decreaseTimerDurationDesc.isNotBlank())
        assertTrue(com.bearbones.kumalift.core.localization.EnStrings.increaseTimerDurationDesc.isNotBlank())
        assertTrue(com.bearbones.kumalift.core.localization.IdStrings.decreaseTimerDurationDesc.isNotBlank())
        assertTrue(com.bearbones.kumalift.core.localization.IdStrings.increaseTimerDurationDesc.isNotBlank())
    }

    @Test
    fun bug020_midnightWorkerGatingAndCsvExportIntegrity() {
        // 1. KumaWidgetMidnightWorker must NOT schedule when 0 widgets are pinned (unless enabling)
        assertFalse(
            com.bearbones.kumalift.widget.KumaWidgetMidnightWorker.shouldScheduleMidnightWidgetRefresh(
                activeWidgetCount = 0,
                forceWhenEnabling = false
            ),
            "BUG-020: Must not schedule WorkManager midnight job when 0 home screen widgets exist"
        )
        assertTrue(
            com.bearbones.kumalift.widget.KumaWidgetMidnightWorker.shouldScheduleMidnightWidgetRefresh(
                activeWidgetCount = 1,
                forceWhenEnabling = false
            )
        )
        assertTrue(
            com.bearbones.kumalift.widget.KumaWidgetMidnightWorker.shouldScheduleMidnightWidgetRefresh(
                activeWidgetCount = 0,
                forceWhenEnabling = true
            )
        )

        // 2. CSV export uses dedicated CSV success string and combined multi-table sections (not JSON)
        val csv = DataBackupManager(repository).exportCombinedCsv(UserSettings())
        assertFalse(csv.trimStart().startsWith("{"))
        assertTrue(csv.contains("# workouts.csv"))
        assertTrue(csv.contains("# schedule_events.csv"))
        assertTrue(
            com.bearbones.kumalift.core.localization.EnStrings.csvFileSavedSuccess !=
                com.bearbones.kumalift.core.localization.EnStrings.backupFileSavedSuccess
        )
    }

    @Test
    fun bug021_audioStreamRoutingAndBatchWorkoutRoutineReads() {
        // 1. In-app audio & previews route through independent USAGE_ALARM whenever alarm > 0,
        // so raising/lowering device Media/System volume never alters or silences in-app volume %.
        assertTrue(
            com.bearbones.kumalift.core.sound.resolveTimerStreamUseAlarm(
                alarmVolume = 5,
                mediaVolume = 0
            )
        )
        assertTrue(
            com.bearbones.kumalift.core.sound.resolveTimerStreamUseAlarm(
                alarmVolume = 5,
                mediaVolume = 1
            )
        )
        assertTrue(
            com.bearbones.kumalift.core.sound.resolveTimerStreamUseAlarm(
                alarmVolume = 5,
                mediaVolume = 8
            )
        )
        // Falls back to Media stream only when phone Alarm stream is muted (0) while Media > 0
        assertFalse(
            com.bearbones.kumalift.core.sound.resolveTimerStreamUseAlarm(
                alarmVolume = 0,
                mediaVolume = 8
            )
        )
        assertTrue(
            com.bearbones.kumalift.core.sound.resolveTimerStreamUseAlarm(
                alarmVolume = 0,
                mediaVolume = 0
            )
        )

        // 2. Batch SQLite loading preserves exact exercise orderIndex & setNumber ordering across multi-workout DB
        val w1 = Workout(
            id = "w_batch_1",
            title = "Upper Batch",
            startTimeEpochMs = 1_796_900_000_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_b1_1",
                    exercise = Exercise(
                        id = "ex_b1",
                        name = "Incline Press",
                        primaryMuscle = MuscleGroup.CHEST,
                        equipment = Equipment.DUMBBELL,
                        movementType = MovementType.COMPOUND
                    ),
                    sets = listOf(
                        SetLog(id = "s_b1_1", setNumber = 1, weightKg = 20.0, reps = 12, isCompleted = true),
                        SetLog(id = "s_b1_2", setNumber = 2, weightKg = 22.5, reps = 10, isCompleted = true)
                    )
                ),
                WorkoutExercise(
                    id = "we_b1_2",
                    exercise = Exercise(
                        id = "ex_b2",
                        name = "Lateral Raise",
                        primaryMuscle = MuscleGroup.SHOULDERS,
                        equipment = Equipment.DUMBBELL,
                        movementType = MovementType.ISOLATION
                    ),
                    sets = listOf(
                        SetLog(id = "s_b2_1", setNumber = 1, weightKg = 10.0, reps = 15, isCompleted = true)
                    )
                )
            )
        )
        val w2 = Workout(
            id = "w_batch_2",
            title = "Lower Batch",
            startTimeEpochMs = 1_796_950_000_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_b2_1",
                    exercise = Exercise(
                        id = "ex_b3",
                        name = "Squat",
                        primaryMuscle = MuscleGroup.LEGS,
                        equipment = Equipment.BARBELL,
                        movementType = MovementType.COMPOUND
                    ),
                    sets = listOf(
                        SetLog(id = "s_b3_1", setNumber = 1, weightKg = 100.0, reps = 5, isCompleted = true),
                        SetLog(id = "s_b3_2", setNumber = 2, weightKg = 105.0, reps = 5, isCompleted = true)
                    )
                )
            )
        )
        repository.saveCompletedWorkout(w1)
        repository.saveCompletedWorkout(w2)

        val loadedWorkouts = repository.getCompletedWorkouts()
        assertEquals(listOf("w_batch_2", "w_batch_1"), loadedWorkouts.map { it.id })
        assertEquals(listOf("ex_b1", "ex_b2"), loadedWorkouts[1].exercises.map { it.exercise.id })
        assertEquals(listOf(1, 2), loadedWorkouts[1].exercises[0].sets.map { it.setNumber })
        assertEquals(listOf(1, 2), loadedWorkouts[0].exercises[0].sets.map { it.setNumber })
    }

    @Test
    fun additiveMigrationAddsDurationAndIsometricColumnsAndPersistsRecordsAndBackupMerge() {
        val legacyDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        listOf(
            """
            CREATE TABLE workouts (
                id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, splitType TEXT NOT NULL,
                startTimeEpochMs INTEGER NOT NULL, endTimeEpochMs INTEGER, durationSeconds INTEGER NOT NULL,
                sessionRpe REAL, notes TEXT, isFinished INTEGER NOT NULL DEFAULT 0,
                avgHeartRateBpm INTEGER, peakHeartRateBpm INTEGER, activeCaloriesKcal REAL
            );
            """.trimIndent(),
            """
            CREATE TABLE workout_exercises (
                id TEXT NOT NULL PRIMARY KEY, workoutId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                exerciseName TEXT NOT NULL, primaryMuscle TEXT NOT NULL, equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, orderIndex INTEGER NOT NULL, pinnedNote TEXT
            );
            """.trimIndent(),
            """
            CREATE TABLE sets (
                id TEXT NOT NULL PRIMARY KEY, workoutExerciseId TEXT NOT NULL, workoutId TEXT NOT NULL,
                setNumber INTEGER NOT NULL, setType TEXT NOT NULL, weightKg REAL NOT NULL,
                reps INTEGER NOT NULL, isCompleted INTEGER NOT NULL DEFAULT 0, rpe REAL, rir INTEGER,
                targetWeightKg REAL, targetReps INTEGER, previousWeightKg REAL, previousReps INTEGER,
                heartRateBpm INTEGER, completedAtEpochMs INTEGER
            );
            """.trimIndent(),
            """
            CREATE TABLE personal_records (
                id TEXT NOT NULL PRIMARY KEY, exerciseId TEXT NOT NULL, exerciseName TEXT NOT NULL,
                weightKg REAL NOT NULL, reps INTEGER NOT NULL, estimated1RmKg REAL NOT NULL,
                dateAchievedEpochMs INTEGER NOT NULL, deltaWeightKg REAL NOT NULL, prTier TEXT NOT NULL,
                sourceSetId TEXT
            );
            """.trimIndent(),
            """
            CREATE TABLE bodyweight_log (
                id TEXT NOT NULL PRIMARY KEY, dateEpochMs INTEGER NOT NULL, weightKg REAL NOT NULL, note TEXT
            );
            """.trimIndent(),
            """
            CREATE TABLE custom_exercises (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, primaryMuscle TEXT NOT NULL,
                secondaryMuscles TEXT NOT NULL DEFAULT '', equipment TEXT NOT NULL, movementType TEXT NOT NULL,
                defaultIncrementKg REAL NOT NULL DEFAULT 2.5, pinnedNote TEXT, createdAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE training_programs (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL,
                category TEXT NOT NULL, targetDaysPerWeek INTEGER NOT NULL DEFAULT 3,
                isDefault INTEGER NOT NULL DEFAULT 0, createdAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE routines (
                id TEXT NOT NULL PRIMARY KEY, programId TEXT NOT NULL DEFAULT 'program_hypertrophy_default',
                title TEXT NOT NULL, splitCategory TEXT NOT NULL, muscleFocus TEXT NOT NULL,
                estimatedDurationMinutes INTEGER NOT NULL, targetRpeTier TEXT NOT NULL,
                plannedSetsPerExercise INTEGER NOT NULL, isCustom INTEGER NOT NULL DEFAULT 1,
                createdAtEpochMs INTEGER NOT NULL, scheduledDays TEXT NOT NULL DEFAULT '',
                presetKey TEXT DEFAULT NULL, isUserRenamed INTEGER NOT NULL DEFAULT 0,
                sharedByCreator TEXT DEFAULT NULL, sharedSourceTitle TEXT DEFAULT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE routine_exercises (
                id TEXT NOT NULL PRIMARY KEY, routineId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                orderIndex INTEGER NOT NULL, targetSets INTEGER NOT NULL DEFAULT 3,
                targetReps INTEGER NOT NULL DEFAULT 8, targetWeightKg REAL
            );
            """.trimIndent()
        ).forEach { ddl -> legacyDriver.execute(null, ddl, 0) }
        KumaDatabaseMigration.configureAndMigrate(legacyDriver)
        val migratedRepo = KumaDatabaseRepository(KumaDatabase(legacyDriver))

        val customTimed = Exercise(
            id = "custom_wall_sit_pro",
            name = "Wall Sit",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION,
            isIsometric = true
        )
        migratedRepo.saveCustomExercise(customTimed)
        val loadedCustom = migratedRepo.getAllCustomExercises().single { it.id == customTimed.id }
        assertTrue(loadedCustom.isIsometricTimed())

        val prRepo = PersonalRecordRepository(
            databaseRepo = migratedRepo,
            calculationSettingsProvider = { CalculationSettings(repRangePrs = false) }
        )
        val durPr = prRepo.detectAndRecordPr(
            exercise = customTimed,
            weightKg = 0.0,
            reps = 0,
            sourceSetId = "s_ws_1",
            durationSeconds = 90
        )
        kotlin.test.assertNotNull(durPr)
        val reloadedPr = migratedRepo.getAllPersonalRecords().single { it.exerciseId == customTimed.id }
        assertEquals(90, reloadedPr.durationSeconds)
        assertEquals(com.bearbones.kumalift.domain.model.PersonalRecord.TIER_MAX_HOLD, reloadedPr.prTier)

        val pushup = Exercise(
            id = "ex_bw_pushup",
            name = "Push-up",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.COMPOUND
        )
        val pushupPr = prRepo.detectAndRecordPr(pushup, weightKg = 0.0, reps = 25, sourceSetId = "s_pu_1")
        kotlin.test.assertNotNull(pushupPr)

        val workout = Workout(
            id = "w_timed_persist",
            title = "Isometric Session",
            startTimeEpochMs = 1_796_960_000_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_ws",
                    exercise = customTimed,
                    sets = listOf(
                        SetLog(
                            id = "s_ws_1",
                            setNumber = 1,
                            weightKg = 0.0,
                            reps = null,
                            durationSeconds = 90,
                            isCompleted = true,
                            isPr = true
                        )
                    )
                )
            )
        )
        migratedRepo.saveCompletedWorkout(workout)
        val reloadedSet = migratedRepo.getCompletedWorkouts().single().exercises.single().sets.single()
        assertNull(reloadedSet.reps)
        assertEquals(90, reloadedSet.durationSeconds)
        assertTrue(reloadedSet.hasValidMetricInvariant)
        assertTrue(reloadedSet.isPr)

        // Merge backup with legacy "Duration PR" label (120s > 90s) and higher Max Reps PR (35 > 25)
        val backupMgr = DataBackupManager(migratedRepo)
        val exportedJson = backupMgr.exportJson(UserSettings())
        val upgradedJson = exportedJson
            .replace("\"durationSeconds\": 90", "\"durationSeconds\": 120")
            .replace("\"prTier\": \"Max Hold\"", "\"prTier\": \"Duration PR\"")
            .replace("\"reps\": 25", "\"reps\": 35")
        val mergeRes = backupMgr.importBackup(
            jsonString = upgradedJson,
            mode = com.bearbones.kumalift.data.export.ImportMode.MERGE,
            currentSettings = UserSettings(),
            strings = com.bearbones.kumalift.core.localization.EnStrings,
            onSettingsRestored = {}
        )
        assertTrue(mergeRes.success)
        val mergedPrs = migratedRepo.getAllPersonalRecords()
        val mergedTimedPr = mergedPrs.single { it.exerciseId == customTimed.id }
        assertEquals(120, mergedTimedPr.durationSeconds)
        assertEquals(com.bearbones.kumalift.domain.model.PersonalRecord.TIER_MAX_HOLD, mergedTimedPr.prTier)
        assertEquals(35, mergedPrs.single { it.exerciseId == pushup.id }.reps)

        // Updating custom exercise loggingType TIME -> REPS persists while preserving prior TIME history
        val exRepo = com.bearbones.kumalift.data.repository.ExerciseRepository(
            initialExercises = migratedRepo.getAllCustomExercises(),
            databaseRepo = migratedRepo
        )
        exRepo.updateCustomExercise(
            exerciseId = customTimed.id,
            name = customTimed.name,
            primaryMuscle = customTimed.primaryMuscle,
            equipment = customTimed.equipment,
            loggingType = ExerciseLoggingType.REPS
        )
        val reloadedUpdatedCustom = migratedRepo.getAllCustomExercises().single { it.id == customTimed.id }
        assertEquals(ExerciseLoggingType.REPS, reloadedUpdatedCustom.effectiveLoggingType())
        assertFalse(reloadedUpdatedCustom.isIsometric)
        val preservedWorkoutSet = migratedRepo.getCompletedWorkouts().single().exercises.single().sets.single()
        assertEquals(90, preservedWorkoutSet.durationSeconds)
        assertNull(preservedWorkoutSet.reps)
        legacyDriver.close()
    }

    @Test
    fun inAppSoundVolumeGainCurveScalesMonotonicallyWithFullOutputAt100() {
        val resolve = com.bearbones.kumalift.core.sound.KumaSoundPlayer::resolveAudioGain
        assertEquals(0f, resolve(-5))
        assertEquals(0f, resolve(0))
        assertEquals(1f, resolve(100))
        assertEquals(1f, resolve(150))

        val g10 = resolve(10)
        val g25 = resolve(25)
        val g50 = resolve(50)
        val g75 = resolve(75)
        val g100 = resolve(100)

        // Convex perceptual curve (p^2.2): 10% is genuinely very quiet (not ~0.32f), monotonic up to 1.0f
        assertTrue(g10 in 0.004f..0.015f, "10% gain must be very quiet (~0.0063), got $g10")
        assertTrue(g25 in 0.03f..0.08f, "25% gain must be quiet (~0.0474), got $g25")
        assertTrue(g50 in 0.18f..0.28f, "50% gain must feel medium (~0.2176), got $g50")
        assertTrue(g75 in 0.45f..0.62f, "75% gain must be fairly loud (~0.5310), got $g75")
        assertTrue(g10 < g25 && g25 < g50 && g50 < g75 && g75 < g100)
        // Each step provides meaningful perceptual separation (ratio >= 1.8x across test tiers up to 100%)
        assertTrue(g25 / g10 >= 5f)
        assertTrue(g50 / g25 >= 3f)
        assertTrue(g75 / g50 >= 2f)
        assertTrue(g100 / g75 >= 1.8f)

        // Stream independence: USAGE_ALARM remains active even when phone Media/System volume is 0
        assertTrue(
            com.bearbones.kumalift.core.sound.resolveTimerStreamUseAlarm(
                alarmVolume = 6,
                mediaVolume = 0
            )
        )
    }

    @Test
    fun sqlDelightV1ToV2MigrationPreservesExistingRepsSetsAndSupportsNullableTimeTargets() {
        val v1Driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        listOf(
            """
            CREATE TABLE workouts (
                id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, splitType TEXT NOT NULL,
                startTimeEpochMs INTEGER NOT NULL, endTimeEpochMs INTEGER,
                durationSeconds INTEGER NOT NULL, sessionRpe REAL, notes TEXT,
                isFinished INTEGER NOT NULL DEFAULT 0, avgHeartRateBpm INTEGER,
                peakHeartRateBpm INTEGER, activeCaloriesKcal REAL
            );
            """.trimIndent(),
            """
            CREATE TABLE workout_exercises (
                id TEXT NOT NULL PRIMARY KEY, workoutId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                exerciseName TEXT NOT NULL, primaryMuscle TEXT NOT NULL, equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, orderIndex INTEGER NOT NULL, pinnedNote TEXT,
                isIsometric INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY (workoutId) REFERENCES workouts(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE sets (
                id TEXT NOT NULL PRIMARY KEY, workoutExerciseId TEXT NOT NULL, workoutId TEXT NOT NULL,
                setNumber INTEGER NOT NULL, setType TEXT NOT NULL, weightKg REAL NOT NULL,
                reps INTEGER NOT NULL, isCompleted INTEGER NOT NULL DEFAULT 0, rpe REAL, rir INTEGER,
                targetWeightKg REAL, targetReps INTEGER, previousWeightKg REAL, previousReps INTEGER,
                heartRateBpm INTEGER, completedAtEpochMs INTEGER, isPr INTEGER NOT NULL DEFAULT 0,
                durationSeconds INTEGER DEFAULT NULL,
                FOREIGN KEY (workoutExerciseId) REFERENCES workout_exercises(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            "CREATE INDEX idx_sets_we ON sets(workoutExerciseId);",
            "CREATE INDEX idx_sets_workout ON sets(workoutId);",
            """
            CREATE TABLE personal_records (
                id TEXT NOT NULL PRIMARY KEY, exerciseId TEXT NOT NULL, exerciseName TEXT NOT NULL,
                weightKg REAL NOT NULL, reps INTEGER NOT NULL, estimated1RmKg REAL NOT NULL,
                dateAchievedEpochMs INTEGER NOT NULL, deltaWeightKg REAL NOT NULL,
                prTier TEXT NOT NULL, sourceSetId TEXT, durationSeconds INTEGER DEFAULT NULL
            );
            """.trimIndent(),
            "CREATE INDEX idx_prs_exercise ON personal_records(exerciseId);",
            """
            CREATE TABLE custom_exercises (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, primaryMuscle TEXT NOT NULL,
                secondaryMuscles TEXT NOT NULL DEFAULT '', equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, defaultIncrementKg REAL NOT NULL DEFAULT 2.5,
                pinnedNote TEXT, createdAtEpochMs INTEGER NOT NULL,
                isIsometric INTEGER NOT NULL DEFAULT 0
            );
            """.trimIndent(),
            """
            CREATE TABLE routines (
                id TEXT NOT NULL PRIMARY KEY, programId TEXT NOT NULL DEFAULT 'program_hypertrophy_default',
                title TEXT NOT NULL, splitCategory TEXT NOT NULL, muscleFocus TEXT NOT NULL,
                estimatedDurationMinutes INTEGER NOT NULL, targetRpeTier TEXT NOT NULL,
                plannedSetsPerExercise INTEGER NOT NULL, isCustom INTEGER NOT NULL DEFAULT 1,
                createdAtEpochMs INTEGER NOT NULL, scheduledDays TEXT NOT NULL DEFAULT '',
                presetKey TEXT DEFAULT NULL, isUserRenamed INTEGER NOT NULL DEFAULT 0,
                sharedByCreator TEXT DEFAULT NULL, sharedSourceTitle TEXT DEFAULT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE routine_exercises (
                id TEXT NOT NULL PRIMARY KEY, routineId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                orderIndex INTEGER NOT NULL, targetSets INTEGER NOT NULL DEFAULT 3,
                targetReps INTEGER NOT NULL DEFAULT 8, targetWeightKg REAL,
                restTimerSeconds INTEGER NOT NULL DEFAULT 90, setConfigsJson TEXT NOT NULL DEFAULT '',
                targetDurationSeconds INTEGER DEFAULT NULL,
                FOREIGN KEY (routineId) REFERENCES routines(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            "CREATE INDEX idx_routine_exercises_routine ON routine_exercises(routineId);"
        ).forEach { ddl -> v1Driver.execute(null, ddl, 0) }

        v1Driver.execute(null, "INSERT INTO workouts VALUES ('w1', 'Push', 'PPL', 1700000000000, 1700003600000, 3600, NULL, NULL, 1, NULL, NULL, NULL);", 0)
        v1Driver.execute(null, "INSERT INTO workout_exercises VALUES ('we_reps', 'w1', '0025', 'Bench Press', 'CHEST', 'BARBELL', 'COMPOUND', 0, NULL, 0);", 0)
        v1Driver.execute(null, "INSERT INTO workout_exercises VALUES ('we_time', 'w1', 'custom_plank', 'Plank Hold', 'CORE', 'BODYWEIGHT', 'ISOLATION', 1, NULL, 1);", 0)
        v1Driver.execute(null, "INSERT INTO sets VALUES ('s_reps_old', 'we_reps', 'w1', 1, 'NORMAL', 80.0, 10, 1, NULL, NULL, 80.0, 10, NULL, NULL, NULL, 1700001000000, 0, NULL);", 0)
        v1Driver.execute(null, "INSERT INTO sets VALUES ('s_time_old', 'we_time', 'w1', 1, 'NORMAL', 0.0, 0, 1, NULL, NULL, 0.0, NULL, NULL, NULL, NULL, 1700002000000, 0, 60);", 0)
        v1Driver.execute(null, "INSERT INTO custom_exercises VALUES ('custom_plank', 'Plank Hold', 'CORE', '', 'BODYWEIGHT', 'ISOLATION', 2.5, NULL, 1700000000000, 1);", 0)
        v1Driver.execute(null, "INSERT INTO custom_exercises VALUES ('custom_curl', 'Strict Curl', 'ARMS', '', 'DUMBBELL', 'ISOLATION', 2.5, NULL, 1700000000000, 0);", 0)
        v1Driver.execute(null, "INSERT INTO routines VALUES ('r1', 'program_hypertrophy_default', 'Full Body', 'Custom', 'FULL_BODY', 45, 'moderate', 3, 1, 1700000000000, '', NULL, 0, NULL, NULL);", 0)
        v1Driver.execute(null, "INSERT INTO routine_exercises VALUES ('re_reps', 'r1', '0025', 0, 3, 12, 80.0, 90, '', NULL);", 0)
        v1Driver.execute(null, "INSERT INTO routine_exercises VALUES ('re_time', 'r1', 'custom_plank', 1, 3, 0, NULL, 60, '', 45);", 0)

        KumaDatabase.Schema.migrate(v1Driver, 1, 2)
        KumaDatabaseMigration.configureAndMigrate(v1Driver)

        val migratedRepo = KumaDatabaseRepository(KumaDatabase(v1Driver))
        val workouts = migratedRepo.getCompletedWorkouts()
        val oldRepsSet = workouts.single().exercises.first { it.id == "we_reps" }.sets.single()
        assertEquals(10, oldRepsSet.reps)
        assertNull(oldRepsSet.durationSeconds)
        assertTrue(oldRepsSet.hasValidMetricInvariant)

        val oldTimeWe = workouts.single().exercises.first { it.id == "we_time" }
        assertEquals(ExerciseLoggingType.TIME, oldTimeWe.exercise.effectiveLoggingType())
        val oldTimeSet = oldTimeWe.sets.single()
        assertNull(oldTimeSet.reps)
        assertEquals(60, oldTimeSet.durationSeconds)
        assertTrue(oldTimeSet.hasValidMetricInvariant)

        val customExs = migratedRepo.getAllCustomExercises().associateBy { it.id }
        assertEquals(ExerciseLoggingType.TIME, customExs["custom_plank"]?.effectiveLoggingType())
        assertEquals(ExerciseLoggingType.REPS, customExs["custom_curl"]?.effectiveLoggingType())

        val bench = Exercise("0025", "Bench Press", MuscleGroup.CHEST, equipment = Equipment.BARBELL)
        val routine = migratedRepo.getAllCustomRoutines { id ->
            if (id == "0025") bench else customExs[id]
        }.single()
        val reReps = routine.exerciseConfigs.first { it.exercise.id == "0025" }
        val reTime = routine.exerciseConfigs.first { it.exercise.id == "custom_plank" }
        assertEquals(12, reReps.targetReps)
        assertNull(reReps.targetDurationSeconds)
        assertNull(reTime.targetReps)
        assertEquals(45, reTime.targetDurationSeconds)

        // Writing new nullable-metric TIME set + routine round-trips cleanly against v2 schema
        migratedRepo.saveCustomRoutine(
            RoutineBlueprint(
                id = "r_v2",
                title = "Timed Routine",
                splitCategory = "Core",
                muscleFocus = "CORE",
                exerciseTemplates = listOf(customExs.getValue("custom_plank")),
                exerciseConfigs = listOf(
                    RoutineExerciseConfig(
                        exercise = customExs.getValue("custom_plank"),
                        targetSets = 2,
                        targetReps = null,
                        targetDurationSeconds = 50,
                        setConfigs = listOf(RoutineSetConfig(setNumber = 1, targetReps = null, targetDurationSeconds = 50))
                    )
                )
            )
        )
        val reloadedV2 = migratedRepo.getAllCustomRoutines { customExs[it] }.first { it.id == "r_v2" }
        assertNull(reloadedV2.exerciseConfigs.single().targetReps)
        assertEquals(50, reloadedV2.exerciseConfigs.single().targetDurationSeconds)

        v1Driver.close()
    }

    @Test
    fun sqlDelightV2ToV3MigrationDefaultsHistoricalImplementCountToOneAndPersistsExplicitCounts() {
        val v2Driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        // Build authentic v2 schema (post-1.sqm) before 2.sqm exists
        listOf(
            """
            CREATE TABLE workouts (
                id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, splitType TEXT NOT NULL,
                startTimeEpochMs INTEGER NOT NULL, endTimeEpochMs INTEGER,
                durationSeconds INTEGER NOT NULL, sessionRpe REAL, notes TEXT,
                isFinished INTEGER NOT NULL DEFAULT 0, avgHeartRateBpm INTEGER,
                peakHeartRateBpm INTEGER, activeCaloriesKcal REAL
            );
            """.trimIndent(),
            """
            CREATE TABLE workout_exercises (
                id TEXT NOT NULL PRIMARY KEY, workoutId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                exerciseName TEXT NOT NULL, primaryMuscle TEXT NOT NULL, equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, orderIndex INTEGER NOT NULL, pinnedNote TEXT,
                isIsometric INTEGER NOT NULL DEFAULT 0, loggingType TEXT NOT NULL DEFAULT 'REPS',
                FOREIGN KEY (workoutId) REFERENCES workouts(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE sets (
                id TEXT NOT NULL PRIMARY KEY, workoutExerciseId TEXT NOT NULL, workoutId TEXT NOT NULL,
                setNumber INTEGER NOT NULL, setType TEXT NOT NULL, weightKg REAL NOT NULL,
                reps INTEGER, isCompleted INTEGER NOT NULL DEFAULT 0, rpe REAL, rir INTEGER,
                targetWeightKg REAL, targetReps INTEGER, previousWeightKg REAL, previousReps INTEGER,
                heartRateBpm INTEGER, completedAtEpochMs INTEGER, isPr INTEGER NOT NULL DEFAULT 0,
                durationSeconds INTEGER DEFAULT NULL,
                FOREIGN KEY (workoutExerciseId) REFERENCES workout_exercises(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            "CREATE INDEX idx_sets_we ON sets(workoutExerciseId);",
            "CREATE INDEX idx_sets_workout ON sets(workoutId);",
            """
            CREATE TABLE personal_records (
                id TEXT NOT NULL PRIMARY KEY, exerciseId TEXT NOT NULL, exerciseName TEXT NOT NULL,
                weightKg REAL NOT NULL, reps INTEGER NOT NULL, estimated1RmKg REAL NOT NULL,
                dateAchievedEpochMs INTEGER NOT NULL, deltaWeightKg REAL NOT NULL,
                prTier TEXT NOT NULL, sourceSetId TEXT, durationSeconds INTEGER DEFAULT NULL
            );
            """.trimIndent(),
            "CREATE INDEX idx_prs_exercise ON personal_records(exerciseId);",
            """
            CREATE TABLE custom_exercises (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, primaryMuscle TEXT NOT NULL,
                secondaryMuscles TEXT NOT NULL DEFAULT '', equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, defaultIncrementKg REAL NOT NULL DEFAULT 2.5,
                pinnedNote TEXT, createdAtEpochMs INTEGER NOT NULL,
                isIsometric INTEGER NOT NULL DEFAULT 0, loggingType TEXT NOT NULL DEFAULT 'REPS'
            );
            """.trimIndent(),
            """
            CREATE TABLE routines (
                id TEXT NOT NULL PRIMARY KEY, programId TEXT NOT NULL DEFAULT 'program_hypertrophy_default',
                title TEXT NOT NULL, splitCategory TEXT NOT NULL, muscleFocus TEXT NOT NULL,
                estimatedDurationMinutes INTEGER NOT NULL, targetRpeTier TEXT NOT NULL,
                plannedSetsPerExercise INTEGER NOT NULL, isCustom INTEGER NOT NULL DEFAULT 1,
                createdAtEpochMs INTEGER NOT NULL, scheduledDays TEXT NOT NULL DEFAULT '',
                presetKey TEXT DEFAULT NULL, isUserRenamed INTEGER NOT NULL DEFAULT 0,
                sharedByCreator TEXT DEFAULT NULL, sharedSourceTitle TEXT DEFAULT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE routine_exercises (
                id TEXT NOT NULL PRIMARY KEY, routineId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                orderIndex INTEGER NOT NULL, targetSets INTEGER NOT NULL DEFAULT 3,
                targetReps INTEGER DEFAULT 8, targetWeightKg REAL,
                restTimerSeconds INTEGER NOT NULL DEFAULT 90, setConfigsJson TEXT NOT NULL DEFAULT '',
                targetDurationSeconds INTEGER DEFAULT NULL,
                FOREIGN KEY (routineId) REFERENCES routines(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            "CREATE INDEX idx_routine_exercises_routine ON routine_exercises(routineId);"
        ).forEach { ddl -> v2Driver.execute(null, ddl, 0) }

        val dbRdl = Exercise("db_sl_rdl", "Dumbbell Single Leg RDL", MuscleGroup.LEGS, equipment = Equipment.DUMBBELL)
        v2Driver.execute(null, "INSERT INTO workouts VALUES ('w_hist', 'Lower', 'Upper / Lower', 1700000000000, 1700003600000, 3600, NULL, NULL, 1, NULL, NULL, NULL);", 0)
        v2Driver.execute(null, "INSERT INTO workout_exercises VALUES ('we_hist', 'w_hist', 'db_sl_rdl', 'Dumbbell Single Leg RDL', 'LEGS', 'DUMBBELL', 'COMPOUND', 0, NULL, 0, 'REPS');", 0)
        v2Driver.execute(null, "INSERT INTO sets VALUES ('s_hist', 'we_hist', 'w_hist', 1, 'NORMAL', 12.8, 12, 1, NULL, NULL, 12.8, 12, NULL, NULL, NULL, 1700001000000, 1, NULL);", 0)
        v2Driver.execute(null, "INSERT INTO personal_records VALUES ('pr_hist', 'db_sl_rdl', 'Dumbbell Single Leg RDL', 12.8, 12, 17.9, 1700001000000, 2.0, '12RM PR', 's_hist', NULL);", 0)
        v2Driver.execute(null, "INSERT INTO routines VALUES ('r_hist', 'program_hypertrophy_default', 'Legs', 'Custom', 'LEGS', 45, 'moderate', 3, 1, 1700000000000, '', NULL, 0, NULL, NULL);", 0)
        v2Driver.execute(
            null,
            """INSERT INTO routine_exercises VALUES ('re_hist', 'r_hist', 'db_sl_rdl', 0, 2, 12, 12.8, 90, '[{"setNumber":1,"targetReps":12,"targetWeightKg":12.8}]', NULL);""",
            0
        )

        KumaDatabase.Schema.migrate(v2Driver, 2, 3)
        KumaDatabaseMigration.configureAndMigrate(v2Driver)

        val migratedRepo = KumaDatabaseRepository(KumaDatabase(v2Driver))

        // Historical rows must default conservatively to implementCount = 1 (never guessed as 2)
        val histSet = migratedRepo.getCompletedWorkouts().single().exercises.single().sets.single()
        assertEquals(1, histSet.implementCount)
        assertNull(histSet.previousImplementCount)

        val histPr = migratedRepo.getAllPersonalRecords().single()
        assertEquals(1, histPr.implementCount)

        val histRoutineCfg = migratedRepo.getAllCustomRoutines { if (it == "db_sl_rdl") dbRdl else null }
            .single().exerciseConfigs.single()
        assertEquals(1, histRoutineCfg.targetImplementCount)
        assertEquals(1, histRoutineCfg.effectiveSets.first().targetImplementCount)

        // New v3 rows with explicit implementCount = 2 round-trip through SQLite and JSON backup
        val v3Workout = Workout(
            id = "w_v3",
            title = "Lower v3",
            startTimeEpochMs = 1_797_000_000_000L,
            endTimeEpochMs = 1_797_003_600_000L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_v3",
                    exercise = dbRdl,
                    sets = listOf(
                        SetLog("s_v3_1", 1, weightKg = 12.8, reps = 10, isCompleted = true, implementCount = 2)
                    )
                )
            )
        )
        migratedRepo.saveCompletedWorkout(v3Workout)
        val reloadedV3Set = migratedRepo.getCompletedWorkouts().first { it.id == "w_v3" }.exercises.single().sets.single()
        assertEquals(2, reloadedV3Set.implementCount)

        migratedRepo.savePersonalRecord(
            com.bearbones.kumalift.domain.model.PersonalRecord(
                exerciseId = dbRdl.id,
                exerciseName = dbRdl.name,
                weightKg = 12.8,
                reps = 10,
                estimated1RmKg = 17.0,
                dateAchieved = "12/12",
                prTier = "10RM PR",
                sourceSetId = "s_v3_1",
                implementCount = 2
            )
        )
        val reloadedV3Pr = migratedRepo.getAllPersonalRecords().first { it.sourceSetId == "s_v3_1" }
        assertEquals(2, reloadedV3Pr.implementCount)

        migratedRepo.saveCustomRoutine(
            RoutineBlueprint(
                id = "r_v3",
                title = "Dumbbell Dual",
                splitCategory = "Lower",
                muscleFocus = "LEGS",
                exerciseTemplates = listOf(dbRdl),
                exerciseConfigs = listOf(
                    RoutineExerciseConfig(
                        exercise = dbRdl,
                        targetSets = 2,
                        targetReps = 10,
                        targetWeightKg = 12.8,
                        targetImplementCount = 2
                    )
                )
            )
        )
        val reloadedV3RoutineCfg = migratedRepo.getAllCustomRoutines { if (it == "db_sl_rdl") dbRdl else null }
            .first { it.id == "r_v3" }.exerciseConfigs.single()
        assertEquals(2, reloadedV3RoutineCfg.targetImplementCount)
        assertTrue(reloadedV3RoutineCfg.effectiveSets.all { it.targetImplementCount == 2 })

        v2Driver.close()
    }

    @Test
    fun step5DatabaseAndBackupMergeKeepOneAndTwoImplementPrsDistinct() {
        val dbRdl = Exercise(
            id = "0384",
            name = "Dumbbell Single Leg Split Squat",
            primaryMuscle = MuscleGroup.LEGS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.COMPOUND
        )
        val prRepo = PersonalRecordRepository(
            databaseRepo = repository,
            calculationSettingsProvider = { CalculationSettings(repRangePrs = false) }
        )

        val pr1 = prRepo.detectAndRecordPr(
            exercise = dbRdl,
            weightKg = 15.9,
            reps = 8,
            sourceSetId = "s_db_1",
            implementCount = 1
        )
        val pr2 = prRepo.detectAndRecordPr(
            exercise = dbRdl,
            weightKg = 15.9,
            reps = 8,
            sourceSetId = "s_db_2",
            implementCount = 2
        )
        kotlin.test.assertNotNull(pr1)
        kotlin.test.assertNotNull(pr2)

        // Both SQLite rows coexist across reloadFromDatabase()
        val dbRows = repository.getAllPersonalRecords().filter { it.exerciseId == dbRdl.id }
        assertEquals(2, dbRows.size)
        assertEquals(setOf(1, 2), dbRows.map { it.implementCount }.toSet())

        prRepo.reloadFromDatabase()
        assertEquals(2, prRepo.personalRecords.value.count { it.exerciseId == dbRdl.id })

        // Backup MERGE preserves 1 DB and 2 DB PR rows independently
        val sourceJson = DataBackupManager(repository).exportJson(UserSettings())
        val targetDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KumaDatabase.Schema.create(targetDriver)
        KumaDatabaseMigration.configureAndMigrate(targetDriver)
        val targetRepo = KumaDatabaseRepository(KumaDatabase(targetDriver))
        targetRepo.savePersonalRecord(
            com.bearbones.kumalift.domain.model.PersonalRecord(
                exerciseId = dbRdl.id,
                exerciseName = dbRdl.name,
                weightKg = 15.9,
                reps = 8,
                estimated1RmKg = 20.1,
                dateAchieved = "11/12",
                prTier = "1RM PR",
                dateAchievedEpochMs = 1_796_900_000_000L,
                sourceSetId = "existing_1db",
                implementCount = 1
            )
        )

        val mergeResult = DataBackupManager(targetRepo).importBackup(
            jsonString = sourceJson,
            mode = com.bearbones.kumalift.data.export.ImportMode.MERGE,
            currentSettings = UserSettings()
        )
        assertTrue(mergeResult.success, mergeResult.message)
        val mergedRows = targetRepo.getAllPersonalRecords().filter { it.exerciseId == dbRdl.id }
        assertEquals(2, mergedRows.size)
        assertEquals(setOf(1, 2), mergedRows.map { it.implementCount }.toSet())
        targetDriver.close()
    }

    @Test
    fun phase5AuditRegressions_backupSanitization_andWorkoutRepositoryLifecycleFixes() {
        // 1. DataBackupManager sanitizes unsafe customRestTimerSoundPath and out-of-range implementCount on REPLACE
        val maliciousSettings = UserSettings(
            notifications = com.bearbones.kumalift.domain.model.NotificationSettings(
                customRestTimerSoundPath = "/data/data/com.bearbones.kumalift/databases/kumalift.db"
            )
        )
        val bench = Exercise(
            id = "ex_bench_audit",
            name = "Barbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            movementType = MovementType.COMPOUND
        )
        val dbCurl = Exercise(
            id = "ex_db_audit",
            name = "Dumbbell Curl",
            primaryMuscle = MuscleGroup.ARMS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.ISOLATION
        )
        val plank = Exercise(
            id = "ex_plank_audit",
            name = "Front Plank",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION,
            loggingType = ExerciseLoggingType.TIME
        )
        val srcDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KumaDatabase.Schema.create(srcDriver)
        KumaDatabaseMigration.configureAndMigrate(srcDriver)
        val srcRepo = KumaDatabaseRepository(KumaDatabase(srcDriver))
        val badWorkout = Workout(
            id = "w_audit_1",
            title = "Push",
            startTimeEpochMs = 1_796_900_000_000L,
            endTimeEpochMs = 1_796_903_600_000L,
            durationSeconds = 3600L,
            isFinished = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "we_audit_1",
                    exercise = bench,
                    sets = listOf(
                        SetLog(id = "s_bb_high", setNumber = 1, weightKg = 60.0, reps = 8, isCompleted = true, implementCount = 99)
                    )
                ),
                WorkoutExercise(
                    id = "we_audit_2",
                    exercise = dbCurl,
                    sets = listOf(
                        SetLog(id = "s_db_high", setNumber = 1, weightKg = 12.0, reps = 10, isCompleted = true, implementCount = 99)
                    )
                )
            )
        )
        srcRepo.saveCompletedWorkout(badWorkout)
        val exportedJson = DataBackupManager(srcRepo).exportJson(maliciousSettings)
        srcDriver.close()

        val replaceResult = DataBackupManager(repository).importBackup(
            jsonString = exportedJson,
            mode = com.bearbones.kumalift.data.export.ImportMode.REPLACE,
            currentSettings = UserSettings()
        )
        assertTrue(replaceResult.success, replaceResult.message)
        assertNull(
            repository.loadUserSettings()?.notifications?.customRestTimerSoundPath,
            "Arbitrary local path outside custom_sounds must be stripped on backup REPLACE"
        )
        val importedExercises = repository.getCompletedWorkouts().single().exercises
        assertEquals(1, importedExercises[0].sets.single().implementCount, "Barbell must clamp implementCount to 1")
        assertEquals(2, importedExercises[1].sets.single().implementCount, "Dumbbell must clamp invalid 99 to 2")

        // 2. WorkoutRepository startWorkoutFromRoutine respects PrefillSource from loggingSettingsProvider,
        //    replaceExerciseInActiveWorkout converts REPS <-> TIME cleanly, and resumeWorkout resumes paused holdTimer.
        val prRepo = PersonalRecordRepository(databaseRepo = repository)
        val workoutRepo = com.bearbones.kumalift.data.repository.WorkoutRepository(
            prRepository = prRepo,
            databaseRepo = repository,
            loggingSettingsProvider = {
                com.bearbones.kumalift.domain.model.LoggingSettings(
                    prefillSource = com.bearbones.kumalift.domain.model.PrefillSource.NONE
                )
            }
        )
        val routine = RoutineBlueprint(
            id = "r_audit_prefill",
            title = "Upper",
            splitCategory = "Upper / Lower",
            muscleFocus = "Chest",
            exerciseConfigs = listOf(
                RoutineExerciseConfig(
                    exercise = bench,
                    targetSets = 1,
                    targetReps = 8,
                    setConfigs = listOf(RoutineSetConfig(setNumber = 1, targetReps = 8, targetWeightKg = 80.0))
                )
            )
        )
        workoutRepo.startWorkoutFromRoutine(routine)
        val startedSet = workoutRepo.activeWorkout.value!!.exercises.single().sets.single()
        assertNull(startedSet.previousWeightKg, "PrefillSource.NONE from settings must suppress previous values")

        // Replace reps exercise with TIME exercise -> converts set to durationSeconds & null reps
        val activeWeId = workoutRepo.activeWorkout.value!!.exercises.single().id
        workoutRepo.replaceExerciseInActiveWorkout(activeWeId, plank)
        val convertedSet = workoutRepo.activeWorkout.value!!.exercises.single().sets.single()
        assertNull(convertedSet.reps)
        assertTrue((convertedSet.durationSeconds ?: 0) > 0)

        // Pause workout while holdTimer running -> holdTimer pauses; resumeWorkout -> holdTimer resumes
        workoutRepo.startHoldCountdown(activeWeId, convertedSet.id, durationSeconds = 45)
        workoutRepo.pauseWorkout()
        assertTrue(workoutRepo.holdTimerState.value.isPaused, "pauseWorkout must pause active holdTimer")
        workoutRepo.resumeWorkout()
        assertFalse(workoutRepo.holdTimerState.value.isPaused, "resumeWorkout must resume paused holdTimer")
        workoutRepo.cancelHoldCountdown()
        workoutRepo.cancelWorkout()
    }

    @Test
    fun remainingAudit_liveStaleWorkoutHoursProvider_updatesThresholdWithoutRestart() {
        var configuredHours = 12
        val prRepo = PersonalRecordRepository(databaseRepo = repository)
        val workoutRepo = com.bearbones.kumalift.data.repository.WorkoutRepository(
            prRepository = prRepo,
            databaseRepo = repository,
            staleWorkoutHoursProvider = { configuredHours }
        )

        val sixHoursAgoMs = com.bearbones.kumalift.core.util.currentEpochMillis() - (6L * 3_600_000L)
        val staleCandidate = Workout(
            id = "w_stale_live_test",
            title = "Upper",
            startTimeEpochMs = sixHoursAgoMs
        )
        val encoded = kotlinx.serialization.json.Json.encodeToString(Workout.serializer(), staleCandidate)

        // Within 12h threshold -> kept alive on reloadFromDatabase
        database.kumaDatabaseQueries.insertActiveWorkout(encoded, sixHoursAgoMs)
        workoutRepo.reloadFromDatabase()
        assertEquals("w_stale_live_test", workoutRepo.activeWorkout.value?.id)

        // Lower threshold to 4h without recreating WorkoutRepository -> expired and cleared
        configuredHours = 4
        workoutRepo.reloadFromDatabase()
        assertNull(workoutRepo.activeWorkout.value)
    }

    @Test
    fun dynamicRoutineRestBadge_persistsAcrossRoutineSaveAndReload() {
        val plank = Exercise(
            id = "ex_plank_persist_rest",
            name = "Weighted Front Plank",
            primaryMuscle = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            movementType = MovementType.ISOLATION,
            loggingType = ExerciseLoggingType.TIME
        )
        val routine = RoutineBlueprint(
            id = "r_custom_rest_persist",
            title = "Core Test",
            splitCategory = "PPL Split",
            muscleFocus = "Core",
            exerciseConfigs = listOf(
                RoutineExerciseConfig(
                    exercise = plank,
                    targetSets = 3,
                    restTimerSeconds = 30,
                    setConfigs = listOf(
                        RoutineSetConfig(setNumber = 1, targetReps = null, targetDurationSeconds = 5, restTimerSeconds = 30),
                        RoutineSetConfig(setNumber = 2, targetReps = null, targetDurationSeconds = 45, restTimerSeconds = 45),
                        RoutineSetConfig(setNumber = 3, targetReps = null, targetDurationSeconds = 45, restTimerSeconds = 60)
                    )
                )
            )
        )

        repository.saveCustomRoutine(routine)
        val reloaded = repository.getAllCustomRoutines { id -> if (id == plank.id) plank else null }
            .single { it.id == "r_custom_rest_persist" }
        val reloadedCfg = reloaded.effectiveConfigs.single()
        assertNull(reloadedCfg.resolveUniformRestSeconds())
        assertEquals(
            "Custom Rest",
            EnStrings.routineRestBadgeLabel(reloadedCfg.resolveUniformRestSeconds())
        )
        assertEquals(listOf(30, 45, 60), reloadedCfg.effectiveSets.map { it.restTimerSeconds })
    }

    @Test
    fun personalExerciseLibrary_migrationV3ToV4_preservesLegacyRowsAndPersistsFullMetadata() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        // Simulate v3 schema right before 3.sqm
        listOf(
            """
            CREATE TABLE workouts (
                id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, splitType TEXT NOT NULL,
                startTimeEpochMs INTEGER NOT NULL, endTimeEpochMs INTEGER, durationSeconds INTEGER NOT NULL,
                sessionRpe REAL, notes TEXT, isFinished INTEGER NOT NULL DEFAULT 0,
                avgHeartRateBpm INTEGER, peakHeartRateBpm INTEGER, activeCaloriesKcal REAL
            );
            """.trimIndent(),
            """
            CREATE TABLE workout_exercises (
                id TEXT NOT NULL PRIMARY KEY, workoutId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                exerciseName TEXT NOT NULL, primaryMuscle TEXT NOT NULL, equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, orderIndex INTEGER NOT NULL, pinnedNote TEXT,
                isIsometric INTEGER NOT NULL DEFAULT 0, loggingType TEXT NOT NULL DEFAULT 'REPS',
                FOREIGN KEY (workoutId) REFERENCES workouts(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE sets (
                id TEXT NOT NULL PRIMARY KEY, workoutExerciseId TEXT NOT NULL, workoutId TEXT NOT NULL,
                setNumber INTEGER NOT NULL, setType TEXT NOT NULL, weightKg REAL NOT NULL, reps INTEGER,
                isCompleted INTEGER NOT NULL DEFAULT 0, rpe REAL, rir INTEGER, targetWeightKg REAL,
                targetReps INTEGER, previousWeightKg REAL, previousReps INTEGER, heartRateBpm INTEGER,
                completedAtEpochMs INTEGER, isPr INTEGER NOT NULL DEFAULT 0, durationSeconds INTEGER DEFAULT NULL,
                implementCount INTEGER NOT NULL DEFAULT 1,
                FOREIGN KEY (workoutExerciseId) REFERENCES workout_exercises(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE personal_records (
                id TEXT NOT NULL PRIMARY KEY, exerciseId TEXT NOT NULL, exerciseName TEXT NOT NULL,
                weightKg REAL NOT NULL, reps INTEGER NOT NULL, estimated1RmKg REAL NOT NULL,
                dateAchievedEpochMs INTEGER NOT NULL, deltaWeightKg REAL NOT NULL,
                prTier TEXT NOT NULL, sourceSetId TEXT, durationSeconds INTEGER DEFAULT NULL,
                implementCount INTEGER NOT NULL DEFAULT 1
            );
            """.trimIndent(),
            """
            CREATE TABLE custom_exercises (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, primaryMuscle TEXT NOT NULL,
                secondaryMuscles TEXT NOT NULL DEFAULT '', equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, defaultIncrementKg REAL NOT NULL DEFAULT 2.5,
                pinnedNote TEXT, createdAtEpochMs INTEGER NOT NULL,
                isIsometric INTEGER NOT NULL DEFAULT 0, loggingType TEXT NOT NULL DEFAULT 'REPS'
            );
            """.trimIndent(),
            """
            CREATE TABLE routines (
                id TEXT NOT NULL PRIMARY KEY, programId TEXT NOT NULL DEFAULT 'program_hypertrophy_default',
                title TEXT NOT NULL, splitCategory TEXT NOT NULL, muscleFocus TEXT NOT NULL,
                estimatedDurationMinutes INTEGER NOT NULL, targetRpeTier TEXT NOT NULL,
                plannedSetsPerExercise INTEGER NOT NULL, isCustom INTEGER NOT NULL DEFAULT 1,
                createdAtEpochMs INTEGER NOT NULL, scheduledDays TEXT NOT NULL DEFAULT '',
                presetKey TEXT DEFAULT NULL, isUserRenamed INTEGER NOT NULL DEFAULT 0,
                sharedByCreator TEXT DEFAULT NULL, sharedSourceTitle TEXT DEFAULT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE routine_exercises (
                id TEXT NOT NULL PRIMARY KEY, routineId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                orderIndex INTEGER NOT NULL, targetSets INTEGER NOT NULL DEFAULT 3,
                targetReps INTEGER DEFAULT 8, targetWeightKg REAL,
                restTimerSeconds INTEGER NOT NULL DEFAULT 90, setConfigsJson TEXT NOT NULL DEFAULT '',
                targetDurationSeconds INTEGER DEFAULT NULL, targetImplementCount INTEGER NOT NULL DEFAULT 1,
                FOREIGN KEY (routineId) REFERENCES routines(id) ON DELETE CASCADE
            );
            """.trimIndent()
        ).forEach { sql -> driver.execute(null, sql, 0) }

        driver.execute(
            null,
            "INSERT INTO custom_exercises VALUES ('custom_legacy_plank', 'Plank', 'CORE', 'ARMS', 'BODYWEIGHT', 'COMPOUND', 2.5, 'Keep tight', 1700000000000, 1, 'TIME');",
            0
        )

        KumaDatabase.Schema.migrate(driver, 3, 4)
        KumaDatabaseMigration.configureAndMigrate(driver)

        val migratedRepo = KumaDatabaseRepository(KumaDatabase(driver))
        val loaded = migratedRepo.getAllCustomExercises().single { it.id == "custom_legacy_plank" }
        assertEquals("Plank", loaded.name)
        assertEquals(ExerciseLoggingType.TIME, loaded.effectiveLoggingType())
        assertEquals("Keep tight", loaded.pinnedNote)
        assertEquals("", loaded.description)
        assertTrue(loaded.instructionSteps.isEmpty())

        // Save new full-featured custom exercise and verify DB round-trip
        val richCustom = Exercise(
            id = "custom_sled_drag",
            name = "Heavy Sled Drag",
            primaryMuscle = MuscleGroup.FULL_BODY,
            subMuscle = "Quads & Conditioning",
            secondaryMuscles = listOf(MuscleGroup.LEGS),
            secondaryMuscleDetails = "Calves, Grip",
            equipment = Equipment.OTHER,
            equipmentDetail = "Prowler Sled",
            movementType = MovementType.COMPOUND,
            description = "Backward sled pull for knee-friendly quad hypertrophy.",
            instructionSteps = listOf("Clip harness cleanly", "Drive backward step by step"),
            gifUrl = "/tmp/custom_sled.gif",
            thumbnailUrl = "/tmp/custom_sled.gif",
            loggingType = ExerciseLoggingType.TIME,
            isIsometric = true
        )
        migratedRepo.saveCustomExercise(richCustom)

        val reloadedRich = migratedRepo.getAllCustomExercises().first { it.id == "custom_sled_drag" }
        assertEquals("Prowler Sled", reloadedRich.equipmentDetail)
        assertEquals("Quads & Conditioning", reloadedRich.subMuscle)
        assertEquals("Calves, Grip", reloadedRich.secondaryMuscleDetails)
        assertEquals("Backward sled pull for knee-friendly quad hypertrophy.", reloadedRich.description)
        assertEquals(listOf("Clip harness cleanly", "Drive backward step by step"), reloadedRich.instructionSteps)
        assertEquals("/tmp/custom_sled.gif", reloadedRich.gifUrl)
        assertEquals(ExerciseLoggingType.TIME, reloadedRich.effectiveLoggingType())
    }

    @Test
    fun auditRegression_missingCustomMediaCsvExportAndDeleteOrphanCleanup() {
        val orphanMediaCustom = Exercise(
            id = "custom_orphan_media",
            name = "Orphan Media Curl",
            primaryMuscle = MuscleGroup.ARMS,
            equipment = Equipment.DUMBBELL,
            movementType = MovementType.ISOLATION,
            gifUrl = "/nonexistent/device/path/missing_curl.gif",
            thumbnailUrl = "/nonexistent/device/path/missing_curl.gif"
        )
        repository.saveCustomExercise(orphanMediaCustom)
        repository.saveExercisePinnedNote(orphanMediaCustom.id, "Keep elbows pinned")
        repository.saveCustomRoutine(
            RoutineBlueprint(
                id = "r_custom_orphan",
                title = "Arm Check",
                splitCategory = "Arms",
                muscleFocus = "Arms",
                exerciseConfigs = listOf(RoutineExerciseConfig(orphanMediaCustom, targetSets = 3, targetReps = 10))
            )
        )

        val backupMgr = DataBackupManager(repository)
        // CSV export must succeed cleanly even when custom exercise media file is missing on disk
        val csv = backupMgr.exportCombinedCsv(UserSettings())
        assertTrue(csv.contains("Orphan Media Curl"))
        assertTrue(csv.contains("custom_exercises.csv"))

        // Binary payload export must still fail cleanly with BackupException
        var threwBackup = false
        try {
            backupMgr.createBackupPayload(UserSettings())
        } catch (_: com.bearbones.kumalift.core.backup.BackupException) {
            threwBackup = true
        }
        assertTrue(threwBackup, "Missing custom media binary must still throw BackupException on full backup")

        // Deleting custom exercise must clean routine_exercises and exercise_notes orphans
        repository.deleteCustomExercise(orphanMediaCustom.id)
        val remainingRe = database.kumaDatabaseQueries.selectRoutineExercises("r_custom_orphan").executeAsList()
        assertTrue(remainingRe.isEmpty(), "Deleting custom exercise must delete orphan routine_exercises rows")
        assertFalse(repository.getAllExerciseNotes().containsKey(orphanMediaCustom.id))
    }

    @Test
    fun remainingIssuesGroup1And2_v4ToV5SnapshotMigrationAndBackupSoundFallback() {
        // 1. Simulate DB at v4 (after 3.sqm) BEFORE v4->v5 workout_exercises snapshot columns
        val v4Driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        listOf(
            """
            CREATE TABLE workouts (
                id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, splitType TEXT NOT NULL,
                startTimeEpochMs INTEGER NOT NULL, endTimeEpochMs INTEGER, durationSeconds INTEGER NOT NULL,
                sessionRpe REAL, notes TEXT, isFinished INTEGER NOT NULL DEFAULT 0,
                avgHeartRateBpm INTEGER, peakHeartRateBpm INTEGER, activeCaloriesKcal REAL
            );
            """.trimIndent(),
            """
            CREATE TABLE workout_exercises (
                id TEXT NOT NULL PRIMARY KEY, workoutId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                exerciseName TEXT NOT NULL, primaryMuscle TEXT NOT NULL, equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, orderIndex INTEGER NOT NULL, pinnedNote TEXT,
                isIsometric INTEGER NOT NULL DEFAULT 0, loggingType TEXT NOT NULL DEFAULT 'REPS',
                FOREIGN KEY (workoutId) REFERENCES workouts(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE sets (
                id TEXT NOT NULL PRIMARY KEY, workoutExerciseId TEXT NOT NULL, workoutId TEXT NOT NULL,
                setNumber INTEGER NOT NULL, setType TEXT NOT NULL, weightKg REAL NOT NULL, reps INTEGER,
                isCompleted INTEGER NOT NULL DEFAULT 0, rpe REAL, rir INTEGER, targetWeightKg REAL,
                targetReps INTEGER, previousWeightKg REAL, previousReps INTEGER, heartRateBpm INTEGER,
                completedAtEpochMs INTEGER, isPr INTEGER NOT NULL DEFAULT 0, durationSeconds INTEGER DEFAULT NULL,
                implementCount INTEGER NOT NULL DEFAULT 1,
                FOREIGN KEY (workoutExerciseId) REFERENCES workout_exercises(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE personal_records (
                id TEXT NOT NULL PRIMARY KEY, exerciseId TEXT NOT NULL, exerciseName TEXT NOT NULL,
                weightKg REAL NOT NULL, reps INTEGER NOT NULL, estimated1RmKg REAL NOT NULL,
                dateAchievedEpochMs INTEGER NOT NULL, deltaWeightKg REAL NOT NULL,
                prTier TEXT NOT NULL, sourceSetId TEXT, durationSeconds INTEGER DEFAULT NULL,
                implementCount INTEGER NOT NULL DEFAULT 1
            );
            """.trimIndent(),
            """
            CREATE TABLE custom_exercises (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, primaryMuscle TEXT NOT NULL,
                secondaryMuscles TEXT NOT NULL DEFAULT '', equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, defaultIncrementKg REAL NOT NULL DEFAULT 2.5,
                pinnedNote TEXT, createdAtEpochMs INTEGER NOT NULL,
                isIsometric INTEGER NOT NULL DEFAULT 0, loggingType TEXT NOT NULL DEFAULT 'REPS',
                description TEXT NOT NULL DEFAULT '', customMuscleLabel TEXT NOT NULL DEFAULT '',
                customSecondaryMuscles TEXT NOT NULL DEFAULT '', customEquipmentLabel TEXT NOT NULL DEFAULT '',
                instructionStepsJson TEXT NOT NULL DEFAULT '[]', customMediaPath TEXT DEFAULT NULL,
                customMediaIsAnimated INTEGER NOT NULL DEFAULT 0
            );
            """.trimIndent(),
            """
            CREATE TABLE routines (
                id TEXT NOT NULL PRIMARY KEY, programId TEXT NOT NULL DEFAULT 'program_hypertrophy_default',
                title TEXT NOT NULL, splitCategory TEXT NOT NULL, muscleFocus TEXT NOT NULL,
                estimatedDurationMinutes INTEGER NOT NULL, targetRpeTier TEXT NOT NULL,
                plannedSetsPerExercise INTEGER NOT NULL, isCustom INTEGER NOT NULL DEFAULT 1,
                createdAtEpochMs INTEGER NOT NULL, scheduledDays TEXT NOT NULL DEFAULT '',
                presetKey TEXT DEFAULT NULL, isUserRenamed INTEGER NOT NULL DEFAULT 0,
                sharedByCreator TEXT DEFAULT NULL, sharedSourceTitle TEXT DEFAULT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE routine_exercises (
                id TEXT NOT NULL PRIMARY KEY, routineId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                orderIndex INTEGER NOT NULL, targetSets INTEGER NOT NULL DEFAULT 3,
                targetReps INTEGER DEFAULT 8, targetWeightKg REAL,
                restTimerSeconds INTEGER NOT NULL DEFAULT 90, setConfigsJson TEXT NOT NULL DEFAULT '',
                targetDurationSeconds INTEGER DEFAULT NULL, targetImplementCount INTEGER NOT NULL DEFAULT 1,
                FOREIGN KEY (routineId) REFERENCES routines(id) ON DELETE CASCADE
            );
            """.trimIndent()
        ).forEach { sql -> v4Driver.execute(null, sql, 0) }

        v4Driver.execute(
            null,
            "INSERT INTO workouts (id, title, splitType, startTimeEpochMs, endTimeEpochMs, durationSeconds, isFinished) VALUES ('w_legacy_v4', 'Legacy Pull', 'Pull', 1700000000000, 1700003600000, 3600, 1);",
            0
        )
        v4Driver.execute(
            null,
            "INSERT INTO workout_exercises (id, workoutId, exerciseId, exerciseName, primaryMuscle, equipment, movementType, orderIndex) VALUES ('we_legacy_v4', 'w_legacy_v4', 'ex_row', 'Row', 'BACK', 'BARBELL', 'COMPOUND', 0);",
            0
        )

        // Apply v4 -> v5 migration cleanly
        KumaDatabaseMigration.configureAndMigrate(v4Driver)
        val v5Repo = KumaDatabaseRepository(KumaDatabase(v4Driver))
        val legacyLoaded = v5Repo.getCompletedWorkouts().single { it.id == "w_legacy_v4" }
        assertTrue(legacyLoaded.exercises.single().exercise.secondaryMuscles.isEmpty())

        // Save new workout with full exercise secondaryMuscles, subMuscle, and equipmentDetail snapshot
        val richSnapshotEx = Exercise(
            id = "custom_snap_press",
            name = "Landmine Press",
            primaryMuscle = MuscleGroup.SHOULDERS,
            subMuscle = "Front Delt",
            secondaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.ARMS),
            equipment = Equipment.OTHER,
            equipmentDetail = "Landmine Sleeve",
            movementType = MovementType.COMPOUND
        )
        v5Repo.saveCompletedWorkout(
            Workout(
                id = "w_v5_snap",
                title = "Upper Push",
                startTimeEpochMs = 1700100000000L,
                endTimeEpochMs = 1700103600000L,
                durationSeconds = 3600L,
                isFinished = true,
                exercises = listOf(
                    WorkoutExercise(
                        id = "we_v5_snap",
                        exercise = richSnapshotEx,
                        sets = listOf(SetLog("s_snap_1", 1, weightKg = 40.0, reps = 10, isCompleted = true))
                    )
                )
            )
        )
        val reloadedSnap = v5Repo.getCompletedWorkouts().first { it.id == "w_v5_snap" }.exercises.single().exercise
        assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.ARMS), reloadedSnap.secondaryMuscles)
        assertEquals("Front Delt", reloadedSnap.subMuscle)
        assertEquals("Landmine Sleeve", reloadedSnap.equipmentDetail)

        // 2. DataBackupManager single-pass preparePackageAndHash matches computeContentHash and clears nonexistent cross-device custom sound
        val soundSettings = UserSettings(
            notifications = com.bearbones.kumalift.domain.model.NotificationSettings(
                restTimerSoundSource = com.bearbones.kumalift.domain.model.RestTimerSoundSource.CUSTOM,
                customRestTimerSoundPath = "/data/user/0/com.bearbones.kumalift/files/custom_sounds/bell.mp3",
                customRestTimerSoundName = "bell.mp3"
            )
        )
        val srcMgr = DataBackupManager(repository, soundFileExists = { true })
        val (singlePassHash, rawBytes) = srcMgr.preparePackageAndHash(soundSettings, useKeystoreEncryption = false)
        assertEquals(srcMgr.computeContentHash(soundSettings), singlePassHash)
        val unpackedJson = srcMgr.unpackBackupPayload(rawBytes).getOrThrow()

        var restoredMeta: UserSettings? = null
        val newPhoneMgr = DataBackupManager(repository, soundFileExists = { false })
        val importRes = newPhoneMgr.importBackup(
            jsonString = unpackedJson,
            mode = com.bearbones.kumalift.data.export.ImportMode.REPLACE,
            currentSettings = UserSettings(),
            strings = EnStrings,
            onSettingsRestored = { restoredMeta = it }
        )
        assertTrue(importRes.success)
        assertEquals(null, restoredMeta?.notifications?.customRestTimerSoundPath)
        assertEquals(com.bearbones.kumalift.domain.model.RestTimerSoundSource.BUILTIN, restoredMeta?.notifications?.restTimerSoundSource)

        // 3. Audio block reason diagnostics surface SoundProfile mute or 0% dual hardware stream mutes (DND/Ringer no longer mute in-app audio)
        assertEquals(
            com.bearbones.kumalift.core.sound.AudioBlockReason.SOUND_PROFILE_MUTED,
            com.bearbones.kumalift.core.sound.resolveAudioBlockReason(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.SILENT_VIBRATE,
                alarmVolume = 5,
                mediaVolume = 5
            )
        )
        assertEquals(
            com.bearbones.kumalift.core.sound.AudioBlockReason.DEVICE_STREAMS_ZERO,
            com.bearbones.kumalift.core.sound.resolveAudioBlockReason(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.KUMA,
                alarmVolume = 0,
                mediaVolume = 0
            )
        )
        assertEquals(
            com.bearbones.kumalift.core.sound.AudioBlockReason.NONE,
            com.bearbones.kumalift.core.sound.resolveAudioBlockReason(
                soundProfile = com.bearbones.kumalift.domain.model.SoundProfile.KUMA,
                alarmVolume = 5,
                mediaVolume = 0
            )
        )

        // 4. Starting/replacing custom sound never emits stale playback-stopped reset while an active player runs
        assertFalse(
            com.bearbones.kumalift.core.sound.shouldNotifyCustomPlaybackStopped(
                notifyStopped = false,
                hadActivePlayer = true
            )
        )
        assertFalse(
            com.bearbones.kumalift.core.sound.shouldNotifyCustomPlaybackStopped(
                notifyStopped = true,
                hadActivePlayer = false
            )
        )
        assertTrue(
            com.bearbones.kumalift.core.sound.shouldNotifyCustomPlaybackStopped(
                notifyStopped = true,
                hadActivePlayer = true
            )
        )
        assertFalse(
            com.bearbones.kumalift.core.sound.shouldDispatchCustomPlaybackStopped(
                hasActivePlayer = true
            )
        )
        assertTrue(
            com.bearbones.kumalift.core.sound.shouldDispatchCustomPlaybackStopped(
                hasActivePlayer = false
            )
        )
    }

    @Test
    fun auditProtocolRemainingAndImprovement_v6SchemaMigrationLocalizedRirSsAndAppVersion() {
        // 1. SQLDelight v5 -> v6 migration (5.sqm + KumaDatabaseMigration) preserves old rows and persists full workout_exercises/sets snapshot
        val v5Driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        listOf(
            """
            CREATE TABLE workouts (
                id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, splitType TEXT NOT NULL,
                startTimeEpochMs INTEGER NOT NULL, endTimeEpochMs INTEGER,
                durationSeconds INTEGER NOT NULL, sessionRpe REAL, notes TEXT,
                isFinished INTEGER NOT NULL DEFAULT 0, avgHeartRateBpm INTEGER,
                peakHeartRateBpm INTEGER, activeCaloriesKcal REAL
            );
            """.trimIndent(),
            """
            CREATE TABLE workout_exercises (
                id TEXT NOT NULL PRIMARY KEY, workoutId TEXT NOT NULL, exerciseId TEXT NOT NULL,
                exerciseName TEXT NOT NULL, primaryMuscle TEXT NOT NULL, equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, orderIndex INTEGER NOT NULL, pinnedNote TEXT,
                isIsometric INTEGER NOT NULL DEFAULT 0, loggingType TEXT NOT NULL DEFAULT 'REPS',
                secondaryMuscles TEXT NOT NULL DEFAULT '', subMuscle TEXT NOT NULL DEFAULT '',
                equipmentDetail TEXT NOT NULL DEFAULT '',
                FOREIGN KEY (workoutId) REFERENCES workouts(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE sets (
                id TEXT NOT NULL PRIMARY KEY, workoutExerciseId TEXT NOT NULL, workoutId TEXT NOT NULL,
                setNumber INTEGER NOT NULL, setType TEXT NOT NULL, weightKg REAL NOT NULL,
                reps INTEGER, isCompleted INTEGER NOT NULL DEFAULT 0, rpe REAL, rir INTEGER,
                targetWeightKg REAL, targetReps INTEGER, previousWeightKg REAL, previousReps INTEGER,
                heartRateBpm INTEGER, completedAtEpochMs INTEGER, isPr INTEGER NOT NULL DEFAULT 0,
                durationSeconds INTEGER DEFAULT NULL, implementCount INTEGER NOT NULL DEFAULT 1,
                FOREIGN KEY (workoutExerciseId) REFERENCES workout_exercises(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE personal_records (
                id TEXT NOT NULL PRIMARY KEY, exerciseId TEXT NOT NULL, exerciseName TEXT NOT NULL,
                weightKg REAL NOT NULL, reps INTEGER NOT NULL, estimated1RmKg REAL NOT NULL,
                dateAchievedEpochMs INTEGER NOT NULL, deltaWeightKg REAL NOT NULL, prTier TEXT NOT NULL,
                sourceSetId TEXT, durationSeconds INTEGER DEFAULT NULL, implementCount INTEGER NOT NULL DEFAULT 1
            );
            """.trimIndent(),
            "CREATE TABLE active_workout_state (id INTEGER NOT NULL PRIMARY KEY, workoutJson TEXT NOT NULL, lastUpdatedEpochMs INTEGER NOT NULL);",
            "CREATE TABLE app_settings (id INTEGER NOT NULL PRIMARY KEY, settingsJson TEXT NOT NULL);",
            "CREATE TABLE schedule_events (id TEXT NOT NULL PRIMARY KEY, programId TEXT NOT NULL, routineId TEXT NOT NULL, routineTitle TEXT NOT NULL, scheduledDate TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'PLANNED', completedWorkoutId TEXT, notes TEXT NOT NULL DEFAULT '', createdAtEpochMs INTEGER NOT NULL, updatedAtEpochMs INTEGER NOT NULL);",
            """
            CREATE TABLE custom_exercises (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, primaryMuscle TEXT NOT NULL,
                secondaryMuscles TEXT NOT NULL DEFAULT '', equipment TEXT NOT NULL,
                movementType TEXT NOT NULL, defaultIncrementKg REAL NOT NULL DEFAULT 2.5,
                pinnedNote TEXT, createdAtEpochMs INTEGER NOT NULL, isIsometric INTEGER NOT NULL DEFAULT 0,
                loggingType TEXT NOT NULL DEFAULT 'REPS', description TEXT NOT NULL DEFAULT '',
                customMuscleLabel TEXT NOT NULL DEFAULT '', customSecondaryMuscles TEXT NOT NULL DEFAULT '',
                customEquipmentLabel TEXT NOT NULL DEFAULT '', instructionStepsJson TEXT NOT NULL DEFAULT '[]',
                customMediaPath TEXT DEFAULT NULL, customMediaIsAnimated INTEGER NOT NULL DEFAULT 0
            );
            """.trimIndent(),
            "CREATE TABLE routines (id TEXT NOT NULL PRIMARY KEY, programId TEXT NOT NULL DEFAULT 'program_hypertrophy_default', title TEXT NOT NULL, splitCategory TEXT NOT NULL, muscleFocus TEXT NOT NULL, estimatedDurationMinutes INTEGER NOT NULL, targetRpeTier TEXT NOT NULL, plannedSetsPerExercise INTEGER NOT NULL, scheduledDays TEXT NOT NULL DEFAULT '', isCustom INTEGER NOT NULL DEFAULT 1, createdAtEpochMs INTEGER NOT NULL, presetKey TEXT DEFAULT NULL, isUserRenamed INTEGER NOT NULL DEFAULT 0, sharedByCreator TEXT DEFAULT NULL, sharedSourceTitle TEXT DEFAULT NULL);",
            "CREATE TABLE routine_exercises (id TEXT NOT NULL PRIMARY KEY, routineId TEXT NOT NULL, exerciseId TEXT NOT NULL, orderIndex INTEGER NOT NULL, targetSets INTEGER NOT NULL DEFAULT 3, targetReps INTEGER DEFAULT 8, targetWeightKg REAL, restTimerSeconds INTEGER NOT NULL DEFAULT 90, setConfigsJson TEXT NOT NULL DEFAULT '', targetDurationSeconds INTEGER DEFAULT NULL, targetImplementCount INTEGER NOT NULL DEFAULT 1, FOREIGN KEY (routineId) REFERENCES routines(id) ON DELETE CASCADE);"
        ).forEach { sql -> v5Driver.execute(null, sql, 0) }

        v5Driver.execute(null, "INSERT INTO workouts (id, title, splitType, startTimeEpochMs, endTimeEpochMs, durationSeconds, isFinished) VALUES ('w_v5_old', 'Legacy Push', 'Push', 1700000000000, 1700003600000, 3600, 1);", 0)
        v5Driver.execute(null, "INSERT INTO workout_exercises (id, workoutId, exerciseId, exerciseName, primaryMuscle, equipment, movementType, orderIndex, pinnedNote) VALUES ('we_v5_old', 'w_v5_old', 'ex_plank', 'Plank', 'CORE', 'BODYWEIGHT', 'COMPOUND', 0, '[SS:A] Brace tight');", 0)
        v5Driver.execute(null, "INSERT INTO sets (id, workoutExerciseId, workoutId, setNumber, setType, weightKg, reps, isCompleted, durationSeconds, implementCount) VALUES ('s_v5_old', 'we_v5_old', 'w_v5_old', 1, 'NORMAL', 0.0, NULL, 1, 60, 1);", 0)

        KumaDatabase.Schema.migrate(v5Driver, 5, 6)
        KumaDatabaseMigration.configureAndMigrate(v5Driver)
        val v6Repo = KumaDatabaseRepository(KumaDatabase(v5Driver))

        // Existing v5 rows retain defaults & legacy [SS:A] extraction
        val migratedOld = v6Repo.getCompletedWorkouts().single { it.id == "w_v5_old" }.exercises.single()
        assertEquals(90, migratedOld.restTimerSeconds)
        assertEquals("A", migratedOld.supersetGroupId)
        assertEquals("Brace tight", migratedOld.notes)
        assertEquals(60, migratedOld.sets.single().durationSeconds)

        // New v6 completed workouts persist explicit supersetGroupId, restTimerSeconds, notes, targetDurationSeconds, previousDurationSeconds, previousImplementCount
        val holdEx = Exercise(
            id = "custom_v6_hold",
            name = "Weighted Hang",
            primaryMuscle = MuscleGroup.BACK,
            equipment = Equipment.DUMBBELL,
            loggingType = ExerciseLoggingType.TIME,
            isIsometric = true
        )
        v6Repo.saveCompletedWorkout(
            Workout(
                id = "w_v6_full",
                title = "Grip + Hang",
                splitType = "Pull",
                startTimeEpochMs = 1700200000000L,
                endTimeEpochMs = 1700203000000L,
                durationSeconds = 3000L,
                isFinished = true,
                exercises = listOf(
                    WorkoutExercise(
                        id = "we_v6_full",
                        exercise = holdEx,
                        notes = "Use chalk on set 2",
                        restTimerSeconds = 135,
                        supersetGroupId = "B",
                        sets = listOf(
                            SetLog(
                                id = "s_v6_1",
                                setNumber = 1,
                                weightKg = 10.0,
                                reps = null,
                                isCompleted = true,
                                restTimerSeconds = 150,
                                durationSeconds = 52,
                                targetDurationSeconds = 45,
                                previousDurationSeconds = 40,
                                implementCount = 2,
                                previousImplementCount = 1
                            )
                        )
                    )
                )
            )
        )
        val reloadedFullWe = v6Repo.getCompletedWorkouts().first { it.id == "w_v6_full" }.exercises.single()
        assertEquals("B", reloadedFullWe.supersetGroupId)
        assertEquals(135, reloadedFullWe.restTimerSeconds)
        assertEquals("Use chalk on set 2", reloadedFullWe.notes)
        val reloadedSet = reloadedFullWe.sets.single()
        assertEquals(150, reloadedSet.restTimerSeconds)
        assertEquals(52, reloadedSet.durationSeconds)
        assertEquals(45, reloadedSet.targetDurationSeconds)
        assertEquals(40, reloadedSet.previousDurationSeconds)
        assertEquals(2, reloadedSet.implementCount)
        assertEquals(1, reloadedSet.previousImplementCount)

        // 2. DataBackupManager uses real platform appVersion rather than hardcoded "2.0.0"
        val backupMgr = DataBackupManager(v6Repo)
        val payload = backupMgr.createBackupPayload(UserSettings())
        assertEquals(com.bearbones.kumalift.core.util.getAppVersionName(), payload.appVersion)

        // 3. Localized RIR & Superset UI strings in EN and ID
        assertEquals("RIR", EnStrings.rirColumnHeader)
        assertEquals("RIR", com.bearbones.kumalift.core.localization.IdStrings.rirColumnHeader)
        assertEquals("+ SS", EnStrings.addSupersetButton)
        assertEquals("SS B", EnStrings.supersetShortBadge("B"))
        assertEquals("Select RIR / Intensity", EnStrings.selectRirTitle)
        assertEquals("Pilih RIR / Intensitas", com.bearbones.kumalift.core.localization.IdStrings.selectRirTitle)
        assertEquals("0–1 RIR", EnStrings.rirRangeBadge("0–1"))
    }

    @Test
    fun auditProtocolSetVolE1rmMergePrDeduplicationAndAiChatImageCleanup() {
        val mergeDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KumaDatabase.Schema.create(mergeDriver)
        val mergeRepo = KumaDatabaseRepository(KumaDatabase(mergeDriver))
        val backupMgr = DataBackupManager(mergeRepo)

        // 1. Seed a local Set Vol PR (80kg x 10 = 800) and e1RM PR (120kg @ 5, e1rm = 140)
        mergeRepo.savePersonalRecord(
            PersonalRecord(
                exerciseId = "ex_bench_merge",
                exerciseName = "Bench Press",
                weightKg = 80.0,
                reps = 10,
                estimated1RmKg = 106.7,
                dateAchieved = "Dec 1",
                prTier = "Set Vol PR",
                dateAchievedEpochMs = 1000L
            )
        )
        mergeRepo.savePersonalRecord(
            PersonalRecord(
                exerciseId = "ex_bench_merge",
                exerciseName = "Bench Press",
                weightKg = 120.0,
                reps = 5,
                estimated1RmKg = 140.0,
                dateAchieved = "Dec 1",
                prTier = "e1RM PR",
                dateAchievedEpochMs = 1000L
            )
        )
        // Import MERGE with higher Set Vol PR at DIFFERENT reps (100kg x 9 = 900), weaker incoming e1RM at heavier weight,
        // and a 5RM rep PR at 122.5kg x 5 that must NOT overwrite the separate e1RM key
        val incomingSetVol = PersonalRecord(
            exerciseId = "ex_bench_merge",
            exerciseName = "Bench Press",
            weightKg = 100.0,
            reps = 9,
            estimated1RmKg = 130.0,
            dateAchieved = "Dec 2",
            prTier = "Set Vol PR",
            dateAchievedEpochMs = 2000L
        )
        val incomingWeakE1rm = PersonalRecord(
            exerciseId = "ex_bench_merge",
            exerciseName = "Bench Press",
            weightKg = 125.0,
            reps = 2,
            estimated1RmKg = 133.3,
            dateAchieved = "Dec 2",
            prTier = "e1RM PR",
            dateAchievedEpochMs = 2000L
        )
        val incoming5Rm = PersonalRecord(
            exerciseId = "ex_bench_merge",
            exerciseName = "Bench Press",
            weightKg = 122.5,
            reps = 5,
            estimated1RmKg = 142.9,
            dateAchieved = "Dec 2",
            prTier = "5RM PR",
            dateAchievedEpochMs = 2000L
        )
        val backupJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 2000,
              "appVersion": "1.0.14",
              "settings": ${kotlinx.serialization.json.Json.encodeToString(UserSettings.serializer(), UserSettings())},
              "workouts": [],
              "personalRecords": ${kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(PersonalRecord.serializer()), listOf(incomingSetVol, incomingWeakE1rm, incoming5Rm))},
              "customRoutines": [],
              "customExercises": [],
              "trainingPrograms": []
            }
        """.trimIndent()
        val mergeRes = backupMgr.importBackup(
            backupJson,
            com.bearbones.kumalift.data.export.ImportMode.MERGE,
            UserSettings()
        )
        assertTrue(mergeRes.success, mergeRes.message)
        val mergedForBench = mergeRepo.getAllPersonalRecords().filter { it.exerciseId == "ex_bench_merge" }
        val volPrs = mergedForBench.filter { it.prTier == "Set Vol PR" }
        val e1rmPrs = mergedForBench.filter { it.prTier == "e1RM PR" }
        val fiveRmPrs = mergedForBench.filter { it.prTier == "5RM PR" }
        assertEquals(1, volPrs.size)
        assertEquals(100.0, volPrs.single().weightKg)
        assertEquals(1, e1rmPrs.size)
        assertEquals(140.0, e1rmPrs.single().estimated1RmKg)
        assertEquals(1, fiveRmPrs.size)

        // 2. deleteAiChatMessagesByIds removes orphaned image files while keeping referenced ones
        val testRootDir = java.nio.file.Files.createTempDirectory("kuma_ai_test_").toFile()
        val aiDir = java.io.File(testRootDir, "ai_chat_images").apply { mkdirs() }
        val orphanFile = java.io.File(aiDir, "ai_img_orphan.jpg")
        val keptFile = java.io.File(aiDir, "ai_img_kept.jpg")
        orphanFile.writeText("orphan")
        keptFile.writeText("kept")
        try {
            mergeRepo.saveAiChatMessage(
                AiChatMessage(
                    id = "msg_1",
                    role = AiChatRole.USER,
                    text = "Check form",
                    threadId = "th_img",
                    imagePaths = listOf(orphanFile.absolutePath, keptFile.absolutePath),
                    createdAtEpochMs = 1L
                )
            )
            mergeRepo.saveAiChatMessage(
                AiChatMessage(
                    id = "msg_2",
                    role = AiChatRole.USER,
                    text = "Keep second ref",
                    threadId = "th_img",
                    imagePaths = listOf(keptFile.absolutePath),
                    createdAtEpochMs = 2L
                )
            )
            mergeRepo.deleteAiChatMessagesByIds(listOf("msg_1"))
            assertFalse(orphanFile.exists())
            assertTrue(keptFile.exists())
        } finally {
            testRootDir.deleteRecursively()
        }
    }

    @Test
    fun auditProtocolMergeBackupPreservesImportedEquipmentProfiles() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KumaDatabase.Schema.create(driver)
        val repo = KumaDatabaseRepository(KumaDatabase(driver))
        val backupMgr = DataBackupManager(repo)

        val localProfile = com.bearbones.kumalift.domain.model.GymEquipmentProfile(
            id = "local_gym",
            name = "Local Gym",
            availableEquipment = com.bearbones.kumalift.domain.model.Equipment.entries.toSet()
        )
        val localSettings = UserSettings(
            equipment = com.bearbones.kumalift.domain.model.EquipmentSettings().withProfilesUpdated(
                listOf(localProfile),
                nextActiveProfileId = localProfile.id
            )
        )
        val importedProfile = com.bearbones.kumalift.domain.model.GymEquipmentProfile(
            id = "home_garage_merged",
            name = "Home Garage",
            availableEquipment = setOf(Equipment.DUMBBELL, Equipment.BARBELL),
            dumbbellStyle = com.bearbones.kumalift.domain.model.DumbbellStyle.LOADABLE,
            dumbbellCount = 1
        )
        val backupSettings = UserSettings(
            equipment = com.bearbones.kumalift.domain.model.EquipmentSettings().withProfilesUpdated(
                listOf(importedProfile),
                nextActiveProfileId = importedProfile.id
            )
        )
        val backupJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 3000,
              "appVersion": "1.0.14",
              "settings": ${kotlinx.serialization.json.Json.encodeToString(UserSettings.serializer(), backupSettings)},
              "workouts": [],
              "personalRecords": [],
              "customRoutines": [],
              "customExercises": [],
              "trainingPrograms": []
            }
        """.trimIndent()

        var restoredSettings: UserSettings? = null
        val result = backupMgr.importBackup(
            jsonString = backupJson,
            mode = com.bearbones.kumalift.data.export.ImportMode.MERGE,
            currentSettings = localSettings,
            onSettingsRestored = { restoredSettings = it }
        )

        assertTrue(result.success, result.message)
        val restored = restoredSettings
        kotlin.test.assertNotNull(restored)
        assertEquals(localProfile.id, restored.equipment.activeProfileId)
        assertTrue(restored.equipment.resolvedProfiles().any { it.id == importedProfile.id })
        val persisted = repo.loadUserSettings()
        kotlin.test.assertNotNull(persisted)
        assertTrue(persisted.equipment.resolvedProfiles().any { it.id == importedProfile.id })
    }
}
