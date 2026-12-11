package com.bearbones.kumalift.data.repository

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.bearbones.kumalift.core.ai.AndroidAiSecretStore
import com.bearbones.kumalift.core.backup.AutoBackupRunner
import com.bearbones.kumalift.core.backup.AutoBackupScheduler
import com.bearbones.kumalift.core.notification.AndroidWorkoutReminderScheduler
import com.bearbones.kumalift.data.local.AndroidDatabaseProvider
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import com.bearbones.kumalift.data.local.SeedData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

actual val kumaIoDispatcher: CoroutineDispatcher = Dispatchers.IO

object AndroidAppBootstrap {
    private val lock = Any()
    @Volatile
    private var cached: PlatformAppDependencies? = null

    fun getOrLoad(context: Context): PlatformAppDependencies {
        cached?.let { return it }
        return synchronized(lock) {
            cached ?: buildDependencies(context.applicationContext ?: context).also {
                cached = it
            }
        }
    }

    private fun buildDependencies(appContext: Context): PlatformAppDependencies {
        val databaseRepo = AndroidDatabaseProvider.getRepository(appContext)
        val savedDbSettings = databaseRepo.loadUserSettings()
        val initialSettings = if (savedDbSettings != null) {
            savedDbSettings
        } else {
            val migrated = AndroidSettingsStore(appContext).load()
            databaseRepo.saveUserSettings(migrated)
            migrated
        }

        var lastNotifs = initialSettings.notifications
        var lastLang = initialSettings.appearance.language
        var lastAvatarUri = initialSettings.profile.avatarUri

        val settingsRepository = SettingsRepository(
            initialSettings = initialSettings,
            onSave = { updated ->
                databaseRepo.saveUserSettings(updated)
                AutoBackupScheduler.scheduleOrUpdate(appContext, updated)
                if (updated.notifications != lastNotifs || updated.appearance.language != lastLang) {
                    AndroidWorkoutReminderScheduler.saveAndSchedule(
                        appContext,
                        updated.notifications,
                        updated.appearance.language
                    )
                    lastNotifs = updated.notifications
                    lastLang = updated.appearance.language
                }
                if (updated.profile.avatarUri != lastAvatarUri) {
                    val keepName = updated.profile.avatarUri?.let { path -> java.io.File(path).name }
                    appContext.filesDir.listFiles { _, name ->
                        name.startsWith("profile_avatar_") && name != keepName
                    }?.forEach { oldFile ->
                        try { oldFile.delete() } catch (_: Exception) {}
                    }
                    lastAvatarUri = updated.profile.avatarUri
                }
                com.bearbones.kumalift.core.timer.RestTimerCoordinator.userSettingsProvider = { updated }
            }
        )
        AutoBackupRunner.onDataBackupMetadataUpdated = { updatedBackupMeta ->
            val current = settingsRepository.settings.value
            if (current.dataBackup != updatedBackupMeta) {
                settingsRepository.reload(current.copy(dataBackup = updatedBackupMeta))
            }
        }
        com.bearbones.kumalift.core.timer.RestTimerCoordinator.userSettingsProvider = {
            settingsRepository.settings.value
        }

        val migPrefs = appContext.getSharedPreferences("kumalift_legacy_migrations", Context.MODE_PRIVATE)
        val dbCustomExercises = databaseRepo.getAllCustomExercises()
        val customExercises = if (dbCustomExercises.isNotEmpty() || migPrefs.getBoolean("migrated_exercises_v1", false)) {
            if (!migPrefs.getBoolean("migrated_exercises_v1", false)) {
                migPrefs.edit().putBoolean("migrated_exercises_v1", true).apply()
            }
            dbCustomExercises
        } else {
            val migrated = AndroidExerciseStore(appContext).loadCustomExercises()
            migrated.forEach { databaseRepo.saveCustomExercise(it) }
            migPrefs.edit().putBoolean("migrated_exercises_v1", true).apply()
            migrated
        }
        val exerciseRepository = ExerciseRepository(
            initialExercises = customExercises + SeedData.defaultExercises,
            databaseRepo = databaseRepo
        )

        val dbCustomRoutines = databaseRepo.getAllCustomRoutines { id -> exerciseRepository.getExerciseById(id) }
        val customRoutines = if (dbCustomRoutines.isNotEmpty() || migPrefs.getBoolean("migrated_routines_v1", false)) {
            if (!migPrefs.getBoolean("migrated_routines_v1", false)) {
                migPrefs.edit().putBoolean("migrated_routines_v1", true).apply()
            }
            dbCustomRoutines
        } else {
            val migrated = AndroidRoutineStore(appContext, exerciseRepository).loadCustomRoutines()
            migrated.forEach { databaseRepo.saveCustomRoutine(it) }
            migPrefs.edit().putBoolean("migrated_routines_v1", true).apply()
            migrated
        }
        val routineRepository = RoutineRepository(
            initialRoutines = customRoutines.filterNot { it.id.startsWith("rt_") },
            databaseRepo = databaseRepo
        )

        var dbPrograms = databaseRepo.getAllTrainingPrograms()
        if (dbPrograms.isEmpty()) {
            databaseRepo.saveTrainingProgram(com.bearbones.kumalift.domain.model.TrainingProgram.DEFAULT_HYPERTROPHY)
            dbPrograms = databaseRepo.getAllTrainingPrograms()
        }
        val trainingProgramRepository = TrainingProgramRepository(
            initialPrograms = dbPrograms,
            initialActiveProgramId = settingsRepository.settings.value.profile.activeProgramId,
            databaseRepo = databaseRepo,
            onActiveProgramChanged = { newId ->
                settingsRepository.updateProfile { it.copy(activeProgramId = newId) }
            }
        )

        val aiSecretStore = AndroidAiSecretStore(appContext)
        // Warm AndroidKeyStore and encrypted SharedPreferences on background IO thread.
        aiSecretStore.hasApiKeyFlow.value

        return PlatformAppDependencies(
            databaseRepo = databaseRepo,
            settingsRepository = settingsRepository,
            exerciseRepository = exerciseRepository,
            routineRepository = routineRepository,
            trainingProgramRepository = trainingProgramRepository,
            aiSecretStore = aiSecretStore
        )
    }
}

@Composable
actual fun rememberPlatformDependencyLoader(): () -> PlatformAppDependencies {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        { AndroidAppBootstrap.getOrLoad(context) }
    }
}

@Composable
actual fun rememberDatabaseRepository(): KumaDatabaseRepository {
    val context = LocalContext.current.applicationContext
    return remember<KumaDatabaseRepository>(context) {
        AndroidAppBootstrap.getOrLoad(context).databaseRepo
    }
}

@Composable
actual fun rememberSettingsRepository(databaseRepo: KumaDatabaseRepository): SettingsRepository {
    val context = LocalContext.current.applicationContext
    return remember<SettingsRepository>(context, databaseRepo) {
        AndroidAppBootstrap.getOrLoad(context).settingsRepository
    }
}

@Composable
actual fun rememberExerciseRepository(databaseRepo: KumaDatabaseRepository): ExerciseRepository {
    val context = LocalContext.current.applicationContext
    return remember<ExerciseRepository>(context, databaseRepo) {
        AndroidAppBootstrap.getOrLoad(context).exerciseRepository
    }
}

@Composable
actual fun rememberRoutineRepository(
    exerciseRepository: ExerciseRepository,
    databaseRepo: KumaDatabaseRepository
): RoutineRepository {
    val context = LocalContext.current.applicationContext
    return remember<RoutineRepository>(context, exerciseRepository, databaseRepo) {
        AndroidAppBootstrap.getOrLoad(context).routineRepository
    }
}

@Composable
actual fun rememberTrainingProgramRepository(
    databaseRepo: KumaDatabaseRepository,
    settingsRepository: SettingsRepository
): TrainingProgramRepository {
    val context = LocalContext.current.applicationContext
    return remember<TrainingProgramRepository>(context, databaseRepo, settingsRepository) {
        AndroidAppBootstrap.getOrLoad(context).trainingProgramRepository
    }
}
