package com.bearbones.kumalift.data.repository

import androidx.compose.runtime.Composable
import com.bearbones.kumalift.core.ai.AiSecretStore
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import kotlinx.coroutines.CoroutineDispatcher

data class PlatformAppDependencies(
    val databaseRepo: KumaDatabaseRepository,
    val settingsRepository: SettingsRepository,
    val exerciseRepository: ExerciseRepository,
    val routineRepository: RoutineRepository,
    val trainingProgramRepository: TrainingProgramRepository,
    val aiSecretStore: AiSecretStore
)

expect val kumaIoDispatcher: CoroutineDispatcher

@Composable
expect fun rememberPlatformDependencyLoader(): () -> PlatformAppDependencies

@Composable
expect fun rememberDatabaseRepository(): KumaDatabaseRepository

@Composable
expect fun rememberSettingsRepository(databaseRepo: KumaDatabaseRepository): SettingsRepository

@Composable
expect fun rememberExerciseRepository(databaseRepo: KumaDatabaseRepository): ExerciseRepository

@Composable
expect fun rememberRoutineRepository(
    exerciseRepository: ExerciseRepository,
    databaseRepo: KumaDatabaseRepository
): RoutineRepository

@Composable
expect fun rememberTrainingProgramRepository(
    databaseRepo: KumaDatabaseRepository,
    settingsRepository: SettingsRepository
): TrainingProgramRepository
