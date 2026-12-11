package com.bearbones.kumalift.data.repository

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bearbones.kumalift.core.ai.IosAiSecretStore
import com.bearbones.kumalift.data.local.DatabaseDriverFactory
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import com.bearbones.kumalift.data.local.SeedData
import com.bearbones.kumalift.database.KumaDatabase
import com.bearbones.kumalift.domain.model.UserSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

actual val kumaIoDispatcher: CoroutineDispatcher = Dispatchers.Default

private object IosAppBootstrap {
    private var cached: PlatformAppDependencies? = null

    fun getOrLoad(): PlatformAppDependencies {
        cached?.let { return it }
        val driver = DatabaseDriverFactory().createDriver()
        val databaseRepo = KumaDatabaseRepository(KumaDatabase(driver))
        val initial = databaseRepo.loadUserSettings() ?: UserSettings()
        val settingsRepo = SettingsRepository(
            initialSettings = initial,
            onSave = { updated -> databaseRepo.saveUserSettings(updated) }
        )
        val customExercises = databaseRepo.getAllCustomExercises()
        val exerciseRepo = ExerciseRepository(
            initialExercises = customExercises + SeedData.defaultExercises,
            databaseRepo = databaseRepo
        )
        val customRoutines = databaseRepo.getAllCustomRoutines { id -> exerciseRepo.getExerciseById(id) }
        val routineRepo = RoutineRepository(
            initialRoutines = customRoutines.filterNot { it.id.startsWith("rt_") },
            databaseRepo = databaseRepo
        )
        var dbPrograms = databaseRepo.getAllTrainingPrograms()
        if (dbPrograms.isEmpty()) {
            databaseRepo.saveTrainingProgram(com.bearbones.kumalift.domain.model.TrainingProgram.DEFAULT_HYPERTROPHY)
            dbPrograms = databaseRepo.getAllTrainingPrograms()
        }
        val trainingProgramRepo = TrainingProgramRepository(
            initialPrograms = dbPrograms,
            initialActiveProgramId = settingsRepo.settings.value.profile.activeProgramId,
            databaseRepo = databaseRepo,
            onActiveProgramChanged = { newId ->
                settingsRepo.updateProfile { it.copy(activeProgramId = newId) }
            }
        )
        val aiSecretStore = IosAiSecretStore()
        return PlatformAppDependencies(
            databaseRepo = databaseRepo,
            settingsRepository = settingsRepo,
            exerciseRepository = exerciseRepo,
            routineRepository = routineRepo,
            trainingProgramRepository = trainingProgramRepo,
            aiSecretStore = aiSecretStore
        ).also { cached = it }
    }
}

@Composable
actual fun rememberPlatformDependencyLoader(): () -> PlatformAppDependencies {
    return remember { { IosAppBootstrap.getOrLoad() } }
}

@Composable
actual fun rememberDatabaseRepository(): KumaDatabaseRepository = remember {
    IosAppBootstrap.getOrLoad().databaseRepo
}

@Composable
actual fun rememberSettingsRepository(databaseRepo: KumaDatabaseRepository): SettingsRepository = remember(databaseRepo) {
    IosAppBootstrap.getOrLoad().settingsRepository
}

@Composable
actual fun rememberExerciseRepository(databaseRepo: KumaDatabaseRepository): ExerciseRepository = remember(databaseRepo) {
    IosAppBootstrap.getOrLoad().exerciseRepository
}

@Composable
actual fun rememberRoutineRepository(
    exerciseRepository: ExerciseRepository,
    databaseRepo: KumaDatabaseRepository
): RoutineRepository = remember(exerciseRepository, databaseRepo) {
    IosAppBootstrap.getOrLoad().routineRepository
}

@Composable
actual fun rememberTrainingProgramRepository(
    databaseRepo: KumaDatabaseRepository,
    settingsRepository: SettingsRepository
): TrainingProgramRepository = remember(databaseRepo, settingsRepository) {
    IosAppBootstrap.getOrLoad().trainingProgramRepository
}
