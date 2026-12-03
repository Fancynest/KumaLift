package com.bearbones.kumalift.data.repository

import androidx.compose.runtime.Composable
import com.bearbones.kumalift.data.local.KumaDatabaseRepository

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
