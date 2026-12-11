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

    private fun hasColumn(driver: SqlDriver, table: String, column: String): Boolean {
        return driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info($table);",
            mapper = { cursor ->
                var found = false
                while (cursor.next().value) {
                    if (cursor.getString(1).equals(column, ignoreCase = true)) {
                        found = true
                        break
                    }
                }
                QueryResult.Value(found)
            },
            parameters = 0
        ).value
    }

    private fun ensureColumn(driver: SqlDriver, table: String, column: String, alterSql: String) {
        if (!hasColumn(driver, table, column)) {
            driver.execute(null, alterSql, 0)
        }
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

        ensureColumn(driver, "training_programs", "activeDays", "ALTER TABLE training_programs ADD COLUMN activeDays TEXT NOT NULL DEFAULT '1,3,5';")
        ensureColumn(driver, "training_programs", "presetKey", "ALTER TABLE training_programs ADD COLUMN presetKey TEXT DEFAULT NULL;")
        ensureColumn(driver, "training_programs", "isUserRenamed", "ALTER TABLE training_programs ADD COLUMN isUserRenamed INTEGER NOT NULL DEFAULT 0;")

        ensureColumn(driver, "routines", "programId", "ALTER TABLE routines ADD COLUMN programId TEXT NOT NULL DEFAULT 'program_hypertrophy_default';")
        ensureColumn(driver, "routines", "scheduledDays", "ALTER TABLE routines ADD COLUMN scheduledDays TEXT NOT NULL DEFAULT '';")
        ensureColumn(driver, "routines", "presetKey", "ALTER TABLE routines ADD COLUMN presetKey TEXT DEFAULT NULL;")
        ensureColumn(driver, "routines", "isUserRenamed", "ALTER TABLE routines ADD COLUMN isUserRenamed INTEGER NOT NULL DEFAULT 0;")
        ensureColumn(driver, "routines", "sharedByCreator", "ALTER TABLE routines ADD COLUMN sharedByCreator TEXT DEFAULT NULL;")
        ensureColumn(driver, "routines", "sharedSourceTitle", "ALTER TABLE routines ADD COLUMN sharedSourceTitle TEXT DEFAULT NULL;")

        ensureColumn(driver, "routine_exercises", "restTimerSeconds", "ALTER TABLE routine_exercises ADD COLUMN restTimerSeconds INTEGER NOT NULL DEFAULT 90;")
        ensureColumn(driver, "routine_exercises", "setConfigsJson", "ALTER TABLE routine_exercises ADD COLUMN setConfigsJson TEXT NOT NULL DEFAULT '';")

        ensureColumn(driver, "sets", "isPr", "ALTER TABLE sets ADD COLUMN isPr INTEGER NOT NULL DEFAULT 0;")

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
        ensureColumn(driver, "ai_chat_messages", "threadId", "ALTER TABLE ai_chat_messages ADD COLUMN threadId TEXT NOT NULL DEFAULT 'thread_default';")
        ensureColumn(driver, "ai_chat_messages", "imagePathsJson", "ALTER TABLE ai_chat_messages ADD COLUMN imagePathsJson TEXT NOT NULL DEFAULT '[]';")
        ensureColumn(driver, "ai_chat_messages", "taskExecutionJson", "ALTER TABLE ai_chat_messages ADD COLUMN taskExecutionJson TEXT DEFAULT NULL;")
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
        driver.execute(null, "DELETE FROM sets WHERE workoutExerciseId NOT IN (SELECT id FROM workout_exercises);", 0)
        driver.execute(null, "DELETE FROM workout_exercises WHERE workoutId NOT IN (SELECT id FROM workouts);", 0)
        driver.execute(null, "DELETE FROM routine_exercises WHERE routineId NOT IN (SELECT id FROM routines);", 0)
        driver.execute(
            null,
            "UPDATE workout_schedule_events SET linkedWorkoutId = NULL WHERE linkedWorkoutId IS NOT NULL AND linkedWorkoutId NOT IN (SELECT id FROM workouts);",
            0
        )
    }
}
