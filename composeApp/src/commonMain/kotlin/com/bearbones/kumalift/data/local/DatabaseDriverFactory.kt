package com.bearbones.kumalift.data.local

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.bearbones.kumalift.core.logging.KumaLogger

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

object KumaDatabaseMigration {

    fun configureAndMigrate(driver: SqlDriver) {
        try {
            migrateSchemaAdditively(driver)
            cleanupLegacyOrphans(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        } catch (e: Exception) {
            KumaLogger.e("KumaDatabaseMigration", "SQLite configuration/migration failed: ${e.message}", e)
            throw e
        }
    }

    private fun tableColumns(driver: SqlDriver, table: String): Set<String> {
        return driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info($table);",
            mapper = { cursor ->
                val cols = mutableSetOf<String>()
                while (cursor.next().value) {
                    cursor.getString(1)?.lowercase()?.let { cols.add(it) }
                }
                QueryResult.Value(cols)
            },
            parameters = 0
        ).value
    }

    private fun ensureColumns(
        driver: SqlDriver,
        table: String,
        required: List<Pair<String, String>>
    ): Boolean {
        val existing = tableColumns(driver, table)
        var addedAny = false
        for ((colName, alterSql) in required) {
            if (!existing.contains(colName.lowercase())) {
                driver.execute(null, alterSql, 0)
                addedAny = true
            }
        }
        return addedAny
    }

    private fun migrateSchemaAdditively(driver: SqlDriver) {
        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS training_programs (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT NOT NULL,
                category TEXT NOT NULL,
                targetDaysPerWeek INTEGER NOT NULL DEFAULT 3,
                activeDays TEXT NOT NULL DEFAULT '1,3,5',
                isDefault INTEGER NOT NULL DEFAULT 0,
                createdAtEpochMs INTEGER NOT NULL,
                presetKey TEXT DEFAULT NULL,
                isUserRenamed INTEGER NOT NULL DEFAULT 0
            );
            """.trimIndent(),
            0
        )

        ensureColumns(
            driver,
            "training_programs",
            listOf(
                "activeDays" to "ALTER TABLE training_programs ADD COLUMN activeDays TEXT NOT NULL DEFAULT '1,3,5';",
                "presetKey" to "ALTER TABLE training_programs ADD COLUMN presetKey TEXT DEFAULT NULL;",
                "isUserRenamed" to "ALTER TABLE training_programs ADD COLUMN isUserRenamed INTEGER NOT NULL DEFAULT 0;"
            )
        )

        ensureColumns(
            driver,
            "routines",
            listOf(
                "programId" to "ALTER TABLE routines ADD COLUMN programId TEXT NOT NULL DEFAULT 'program_hypertrophy_default';",
                "scheduledDays" to "ALTER TABLE routines ADD COLUMN scheduledDays TEXT NOT NULL DEFAULT '';",
                "presetKey" to "ALTER TABLE routines ADD COLUMN presetKey TEXT DEFAULT NULL;",
                "isUserRenamed" to "ALTER TABLE routines ADD COLUMN isUserRenamed INTEGER NOT NULL DEFAULT 0;",
                "sharedByCreator" to "ALTER TABLE routines ADD COLUMN sharedByCreator TEXT DEFAULT NULL;",
                "sharedSourceTitle" to "ALTER TABLE routines ADD COLUMN sharedSourceTitle TEXT DEFAULT NULL;"
            )
        )

        ensureColumns(
            driver,
            "workout_exercises",
            listOf(
                "isIsometric" to "ALTER TABLE workout_exercises ADD COLUMN isIsometric INTEGER NOT NULL DEFAULT 0;",
                "loggingType" to "ALTER TABLE workout_exercises ADD COLUMN loggingType TEXT NOT NULL DEFAULT 'REPS';",
                "secondaryMuscles" to "ALTER TABLE workout_exercises ADD COLUMN secondaryMuscles TEXT NOT NULL DEFAULT '';",
                "subMuscle" to "ALTER TABLE workout_exercises ADD COLUMN subMuscle TEXT NOT NULL DEFAULT '';",
                "equipmentDetail" to "ALTER TABLE workout_exercises ADD COLUMN equipmentDetail TEXT NOT NULL DEFAULT '';",
                "restTimerSeconds" to "ALTER TABLE workout_exercises ADD COLUMN restTimerSeconds INTEGER NOT NULL DEFAULT 90;",
                "supersetGroupId" to "ALTER TABLE workout_exercises ADD COLUMN supersetGroupId TEXT DEFAULT NULL;",
                "notes" to "ALTER TABLE workout_exercises ADD COLUMN notes TEXT NOT NULL DEFAULT '';"
            )
        )
        driver.execute(
            null,
            "UPDATE workout_exercises SET loggingType = 'TIME' WHERE isIsometric = 1 AND loggingType != 'TIME';",
            0
        )

        ensureColumns(
            driver,
            "routine_exercises",
            listOf(
                "restTimerSeconds" to "ALTER TABLE routine_exercises ADD COLUMN restTimerSeconds INTEGER NOT NULL DEFAULT 90;",
                "setConfigsJson" to "ALTER TABLE routine_exercises ADD COLUMN setConfigsJson TEXT NOT NULL DEFAULT '';",
                "targetDurationSeconds" to "ALTER TABLE routine_exercises ADD COLUMN targetDurationSeconds INTEGER DEFAULT NULL;"
            )
        )

        ensureColumns(
            driver,
            "sets",
            listOf(
                "isPr" to "ALTER TABLE sets ADD COLUMN isPr INTEGER NOT NULL DEFAULT 0;",
                "durationSeconds" to "ALTER TABLE sets ADD COLUMN durationSeconds INTEGER DEFAULT NULL;"
            )
        )

        ensureColumns(
            driver,
            "personal_records",
            listOf(
                "durationSeconds" to "ALTER TABLE personal_records ADD COLUMN durationSeconds INTEGER DEFAULT NULL;"
            )
        )

        ensureColumns(
            driver,
            "custom_exercises",
            listOf(
                "isIsometric" to "ALTER TABLE custom_exercises ADD COLUMN isIsometric INTEGER NOT NULL DEFAULT 0;",
                "loggingType" to "ALTER TABLE custom_exercises ADD COLUMN loggingType TEXT NOT NULL DEFAULT 'REPS';",
                "description" to "ALTER TABLE custom_exercises ADD COLUMN description TEXT NOT NULL DEFAULT '';",
                "customMuscleLabel" to "ALTER TABLE custom_exercises ADD COLUMN customMuscleLabel TEXT NOT NULL DEFAULT '';",
                "customSecondaryMuscles" to "ALTER TABLE custom_exercises ADD COLUMN customSecondaryMuscles TEXT NOT NULL DEFAULT '';",
                "customEquipmentLabel" to "ALTER TABLE custom_exercises ADD COLUMN customEquipmentLabel TEXT NOT NULL DEFAULT '';",
                "instructionStepsJson" to "ALTER TABLE custom_exercises ADD COLUMN instructionStepsJson TEXT NOT NULL DEFAULT '[]';",
                "customMediaPath" to "ALTER TABLE custom_exercises ADD COLUMN customMediaPath TEXT DEFAULT NULL;",
                "customMediaIsAnimated" to "ALTER TABLE custom_exercises ADD COLUMN customMediaIsAnimated INTEGER NOT NULL DEFAULT 0;"
            )
        )
        driver.execute(
            null,
            "UPDATE custom_exercises SET loggingType = 'TIME' WHERE isIsometric = 1 AND loggingType != 'TIME';",
            0
        )

        migrateSetsAndRoutineNullability(driver)

        ensureColumns(
            driver,
            "sets",
            listOf(
                "implementCount" to "ALTER TABLE sets ADD COLUMN implementCount INTEGER NOT NULL DEFAULT 1;",
                "restTimerSeconds" to "ALTER TABLE sets ADD COLUMN restTimerSeconds INTEGER DEFAULT NULL;",
                "targetDurationSeconds" to "ALTER TABLE sets ADD COLUMN targetDurationSeconds INTEGER DEFAULT NULL;",
                "previousDurationSeconds" to "ALTER TABLE sets ADD COLUMN previousDurationSeconds INTEGER DEFAULT NULL;",
                "previousImplementCount" to "ALTER TABLE sets ADD COLUMN previousImplementCount INTEGER DEFAULT NULL;"
            )
        )
        ensureColumns(
            driver,
            "routine_exercises",
            listOf("targetImplementCount" to "ALTER TABLE routine_exercises ADD COLUMN targetImplementCount INTEGER NOT NULL DEFAULT 1;")
        )
        ensureColumns(
            driver,
            "personal_records",
            listOf("implementCount" to "ALTER TABLE personal_records ADD COLUMN implementCount INTEGER NOT NULL DEFAULT 1;")
        )

        driver.execute(
            null,
            "UPDATE training_programs SET presetKey = 'program_hypertrophy' WHERE id = 'program_hypertrophy_default' AND (presetKey IS NULL OR presetKey = '');",
            0
        )
        listOf("starter_push", "starter_pull", "starter_strength_a", "starter_general_full").forEach { key ->
            driver.execute(
                null,
                "UPDATE routines SET presetKey = '$key' WHERE id = '$key' AND (presetKey IS NULL OR presetKey = '');",
                0
            )
        }

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS workout_schedule_events (
                id TEXT NOT NULL PRIMARY KEY,
                routineId TEXT,
                scheduledDate TEXT NOT NULL,
                status TEXT NOT NULL DEFAULT 'PLANNED',
                linkedWorkoutId TEXT,
                routineTitleSnapshot TEXT NOT NULL,
                splitTypeSnapshot TEXT,
                notes TEXT,
                createdAtEpochMs INTEGER NOT NULL,
                updatedAtEpochMs INTEGER NOT NULL,
                FOREIGN KEY (linkedWorkoutId) REFERENCES workouts(id) ON DELETE SET NULL
            );
            """.trimIndent(),
            0
        )
        migrateScheduleTableDropInvalidRoutineFk(driver)
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_workout_schedule_events_date ON workout_schedule_events(scheduledDate);", 0)

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS mesocycles (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                programId TEXT,
                totalWeeks INTEGER NOT NULL,
                currentWeek INTEGER NOT NULL,
                deloadWeek INTEGER NOT NULL,
                isDeloadActive INTEGER NOT NULL,
                startDateEpochMs INTEGER NOT NULL,
                endDateEpochMs INTEGER,
                status TEXT NOT NULL,
                notes TEXT NOT NULL DEFAULT '',
                createdAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            0
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_mesocycles_status ON mesocycles(status);", 0)

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS daily_readiness (
                id TEXT NOT NULL PRIMARY KEY,
                dateString TEXT NOT NULL,
                sleepScore INTEGER NOT NULL,
                sorenessScore INTEGER NOT NULL,
                energyScore INTEGER NOT NULL,
                stressScore INTEGER NOT NULL,
                overallPercentage INTEGER NOT NULL,
                recommendation TEXT NOT NULL,
                notes TEXT NOT NULL DEFAULT '',
                createdAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            0
        )
        driver.execute(null, "CREATE UNIQUE INDEX IF NOT EXISTS idx_daily_readiness_date ON daily_readiness(dateString);", 0)

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS safety_snapshots (
                id TEXT NOT NULL PRIMARY KEY,
                createdAtEpochMs INTEGER NOT NULL,
                payloadJson TEXT NOT NULL
            );
            """.trimIndent(),
            0
        )

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS ai_chat_threads (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                contextSummary TEXT NOT NULL DEFAULT '',
                messageCount INTEGER NOT NULL DEFAULT 0,
                createdAtEpochMs INTEGER NOT NULL,
                updatedAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            0
        )

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS ai_chat_messages (
                id TEXT NOT NULL PRIMARY KEY,
                threadId TEXT NOT NULL DEFAULT 'thread_default',
                role TEXT NOT NULL,
                messageText TEXT NOT NULL,
                imagePath TEXT,
                imagePathsJson TEXT NOT NULL DEFAULT '[]',
                stepLogsJson TEXT NOT NULL DEFAULT '[]',
                proposalJson TEXT,
                nutritionJson TEXT,
                taskExecutionJson TEXT DEFAULT NULL,
                isError INTEGER NOT NULL DEFAULT 0,
                createdAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            0
        )
        ensureColumns(
            driver,
            "ai_chat_messages",
            listOf(
                "threadId" to "ALTER TABLE ai_chat_messages ADD COLUMN threadId TEXT NOT NULL DEFAULT 'thread_default';",
                "imagePathsJson" to "ALTER TABLE ai_chat_messages ADD COLUMN imagePathsJson TEXT NOT NULL DEFAULT '[]';",
                "taskExecutionJson" to "ALTER TABLE ai_chat_messages ADD COLUMN taskExecutionJson TEXT DEFAULT NULL;"
            )
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_ai_chat_messages_thread ON ai_chat_messages(threadId, createdAtEpochMs);", 0)

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS progress_photos (
                id TEXT NOT NULL PRIMARY KEY,
                imagePath TEXT NOT NULL,
                capturedDateEpochMs INTEGER NOT NULL,
                bodyweightKg REAL DEFAULT NULL,
                waistCm REAL DEFAULT NULL,
                chestCm REAL DEFAULT NULL,
                armsCm REAL DEFAULT NULL,
                note TEXT NOT NULL DEFAULT '',
                isPrivate INTEGER NOT NULL DEFAULT 1,
                createdAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            0
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_progress_photos_date ON progress_photos(capturedDateEpochMs DESC);", 0)

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS exercise_notes (
                exerciseId TEXT NOT NULL PRIMARY KEY,
                pinnedNote TEXT NOT NULL,
                updatedAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            0
        )

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS ai_long_term_memories (
                id TEXT NOT NULL PRIMARY KEY,
                category TEXT NOT NULL,
                content TEXT NOT NULL,
                keywords TEXT NOT NULL DEFAULT '',
                importance INTEGER NOT NULL DEFAULT 3,
                isActive INTEGER NOT NULL DEFAULT 1,
                hitCount INTEGER NOT NULL DEFAULT 0,
                createdAtEpochMs INTEGER NOT NULL,
                updatedAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            0
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_ai_memories_active ON ai_long_term_memories(isActive, importance DESC, updatedAtEpochMs DESC);", 0)

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS ai_task_runs (
                id TEXT NOT NULL PRIMARY KEY,
                threadId TEXT NOT NULL,
                goal TEXT NOT NULL,
                status TEXT NOT NULL,
                stepsJson TEXT NOT NULL DEFAULT '[]',
                createdAtEpochMs INTEGER NOT NULL,
                updatedAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            0
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_ai_task_runs_updated ON ai_task_runs(updatedAtEpochMs DESC);", 0)

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS ai_audit_logs (
                id TEXT NOT NULL PRIMARY KEY,
                threadId TEXT NOT NULL,
                actionName TEXT NOT NULL,
                riskLevel TEXT NOT NULL,
                outcome TEXT NOT NULL,
                detail TEXT NOT NULL DEFAULT '',
                createdAtEpochMs INTEGER NOT NULL
            );
            """.trimIndent(),
            0
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_ai_audit_logs_time ON ai_audit_logs(createdAtEpochMs DESC);", 0)
    }

    private fun isColumnNotNull(driver: SqlDriver, table: String, column: String): Boolean {
        return driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info($table);",
            mapper = { cursor ->
                var notNull = false
                while (cursor.next().value) {
                    val colName = cursor.getString(1)
                    if (colName.equals(column, ignoreCase = true)) {
                        notNull = (cursor.getLong(3) ?: 0L) == 1L
                        break
                    }
                }
                QueryResult.Value(notNull)
            },
            parameters = 0
        ).value
    }

    private fun migrateSetsAndRoutineNullability(driver: SqlDriver) {
        if (isColumnNotNull(driver, "sets", "reps")) {
            driver.execute(
                null,
                """
                CREATE TABLE sets_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    workoutExerciseId TEXT NOT NULL,
                    workoutId TEXT NOT NULL,
                    setNumber INTEGER NOT NULL,
                    setType TEXT NOT NULL,
                    weightKg REAL NOT NULL,
                    reps INTEGER,
                    isCompleted INTEGER NOT NULL DEFAULT 0,
                    rpe REAL,
                    rir INTEGER,
                    targetWeightKg REAL,
                    targetReps INTEGER,
                    previousWeightKg REAL,
                    previousReps INTEGER,
                    heartRateBpm INTEGER,
                    completedAtEpochMs INTEGER,
                    isPr INTEGER NOT NULL DEFAULT 0,
                    durationSeconds INTEGER DEFAULT NULL,
                    FOREIGN KEY (workoutExerciseId) REFERENCES workout_exercises(id) ON DELETE CASCADE
                );
                """.trimIndent(),
                0
            )
            driver.execute(
                null,
                """
                INSERT INTO sets_new (
                    id, workoutExerciseId, workoutId, setNumber, setType,
                    weightKg, reps, isCompleted, rpe, rir, targetWeightKg, targetReps,
                    previousWeightKg, previousReps, heartRateBpm, completedAtEpochMs, isPr, durationSeconds
                )
                SELECT
                    id, workoutExerciseId, workoutId, setNumber, setType,
                    weightKg,
                    CASE WHEN durationSeconds IS NOT NULL AND durationSeconds > 0 THEN NULL ELSE reps END,
                    isCompleted, rpe, rir, targetWeightKg,
                    CASE WHEN durationSeconds IS NOT NULL AND durationSeconds > 0 THEN NULL ELSE targetReps END,
                    previousWeightKg, previousReps, heartRateBpm, completedAtEpochMs, isPr,
                    CASE WHEN durationSeconds IS NOT NULL AND durationSeconds > 0 THEN durationSeconds ELSE NULL END
                FROM sets;
                """.trimIndent(),
                0
            )
            driver.execute(null, "DROP TABLE sets;", 0)
            driver.execute(null, "ALTER TABLE sets_new RENAME TO sets;", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_sets_we ON sets(workoutExerciseId);", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_sets_workout ON sets(workoutId);", 0)
        }

        if (isColumnNotNull(driver, "routine_exercises", "targetReps")) {
            driver.execute(
                null,
                """
                CREATE TABLE routine_exercises_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    routineId TEXT NOT NULL,
                    exerciseId TEXT NOT NULL,
                    orderIndex INTEGER NOT NULL,
                    targetSets INTEGER NOT NULL DEFAULT 3,
                    targetReps INTEGER DEFAULT 8,
                    targetWeightKg REAL,
                    restTimerSeconds INTEGER NOT NULL DEFAULT 90,
                    setConfigsJson TEXT NOT NULL DEFAULT '',
                    targetDurationSeconds INTEGER DEFAULT NULL,
                    FOREIGN KEY (routineId) REFERENCES routines(id) ON DELETE CASCADE
                );
                """.trimIndent(),
                0
            )
            driver.execute(
                null,
                """
                INSERT INTO routine_exercises_new (
                    id, routineId, exerciseId, orderIndex, targetSets, targetReps,
                    targetWeightKg, restTimerSeconds, setConfigsJson, targetDurationSeconds
                )
                SELECT
                    id, routineId, exerciseId, orderIndex, targetSets,
                    CASE WHEN targetDurationSeconds IS NOT NULL AND targetDurationSeconds > 0 THEN NULL ELSE targetReps END,
                    targetWeightKg, restTimerSeconds, setConfigsJson,
                    CASE WHEN targetDurationSeconds IS NOT NULL AND targetDurationSeconds > 0 THEN targetDurationSeconds ELSE NULL END
                FROM routine_exercises;
                """.trimIndent(),
                0
            )
            driver.execute(null, "DROP TABLE routine_exercises;", 0)
            driver.execute(null, "ALTER TABLE routine_exercises_new RENAME TO routine_exercises;", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_routine_exercises_routine ON routine_exercises(routineId);", 0)
        }
    }

    private fun migrateScheduleTableDropInvalidRoutineFk(driver: SqlDriver) {
        val hasRoutineFk = driver.executeQuery(
            identifier = null,
            sql = "PRAGMA foreign_key_list(workout_schedule_events);",
            mapper = { cursor ->
                var found = false
                while (cursor.next().value) {
                    if (cursor.getString(2).equals("routines", ignoreCase = true)) {
                        found = true
                        break
                    }
                }
                QueryResult.Value(found)
            },
            parameters = 0
        ).value
        if (!hasRoutineFk) return

        driver.execute(null, "DROP INDEX IF EXISTS idx_workout_schedule_events_date;", 0)
        driver.execute(null, "ALTER TABLE workout_schedule_events RENAME TO workout_schedule_events_old;", 0)
        driver.execute(
            null,
            """
            CREATE TABLE workout_schedule_events (
                id TEXT NOT NULL PRIMARY KEY,
                routineId TEXT,
                scheduledDate TEXT NOT NULL,
                status TEXT NOT NULL DEFAULT 'PLANNED',
                linkedWorkoutId TEXT,
                routineTitleSnapshot TEXT NOT NULL,
                splitTypeSnapshot TEXT,
                notes TEXT,
                createdAtEpochMs INTEGER NOT NULL,
                updatedAtEpochMs INTEGER NOT NULL,
                FOREIGN KEY (linkedWorkoutId) REFERENCES workouts(id) ON DELETE SET NULL
            );
            """.trimIndent(),
            0
        )
        driver.execute(
            null,
            """
            INSERT INTO workout_schedule_events (
                id, routineId, scheduledDate, status, linkedWorkoutId,
                routineTitleSnapshot, splitTypeSnapshot, notes,
                createdAtEpochMs, updatedAtEpochMs
            )
            SELECT id, routineId, scheduledDate, status, linkedWorkoutId,
                   routineTitleSnapshot, splitTypeSnapshot, notes,
                   createdAtEpochMs, updatedAtEpochMs
            FROM workout_schedule_events_old;
            """.trimIndent(),
            0
        )
        driver.execute(null, "DROP TABLE workout_schedule_events_old;", 0)
    }

    private fun cleanupLegacyOrphans(driver: SqlDriver) {
        driver.execute(null, "DELETE FROM sets WHERE NOT EXISTS (SELECT 1 FROM workout_exercises we WHERE we.id = sets.workoutExerciseId);", 0)
        driver.execute(null, "DELETE FROM workout_exercises WHERE NOT EXISTS (SELECT 1 FROM workouts w WHERE w.id = workout_exercises.workoutId);", 0)
        driver.execute(null, "DELETE FROM routine_exercises WHERE NOT EXISTS (SELECT 1 FROM routines r WHERE r.id = routine_exercises.routineId);", 0)
        driver.execute(
            null,
            "UPDATE workout_schedule_events SET linkedWorkoutId = NULL WHERE linkedWorkoutId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM workouts w WHERE w.id = workout_schedule_events.linkedWorkoutId);",
            0
        )
    }
}
