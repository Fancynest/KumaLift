package com.bearbones.kumalift.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.bearbones.kumalift.database.KumaDatabase

actual class DatabaseDriverFactory(private val context: Context) {
    actual fun createDriver(): SqlDriver {
        val callback = object : AndroidSqliteDriver.Callback(KumaDatabase.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                db.setForeignKeyConstraintsEnabled(true)
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                if (oldVersion < 2) {
                    ensureLegacyV1ColumnsBeforeV2(db)
                }
                super.onUpgrade(db, oldVersion, newVersion)
            }
        }
        val driver = AndroidSqliteDriver(
            schema = KumaDatabase.Schema,
            context = context,
            name = "kumalift.db",
            callback = callback
        )
        KumaDatabaseMigration.configureAndMigrate(driver)
        return driver
    }

    private fun ensureLegacyV1ColumnsBeforeV2(db: SupportSQLiteDatabase) {
        ensureTableColumns(
            db,
            "workout_exercises",
            listOf("isIsometric" to "ALTER TABLE workout_exercises ADD COLUMN isIsometric INTEGER NOT NULL DEFAULT 0;")
        )
        ensureTableColumns(
            db,
            "custom_exercises",
            listOf("isIsometric" to "ALTER TABLE custom_exercises ADD COLUMN isIsometric INTEGER NOT NULL DEFAULT 0;")
        )
        ensureTableColumns(
            db,
            "sets",
            listOf(
                "isPr" to "ALTER TABLE sets ADD COLUMN isPr INTEGER NOT NULL DEFAULT 0;",
                "durationSeconds" to "ALTER TABLE sets ADD COLUMN durationSeconds INTEGER DEFAULT NULL;"
            )
        )
        ensureTableColumns(
            db,
            "routine_exercises",
            listOf(
                "restTimerSeconds" to "ALTER TABLE routine_exercises ADD COLUMN restTimerSeconds INTEGER NOT NULL DEFAULT 90;",
                "setConfigsJson" to "ALTER TABLE routine_exercises ADD COLUMN setConfigsJson TEXT NOT NULL DEFAULT '';",
                "targetDurationSeconds" to "ALTER TABLE routine_exercises ADD COLUMN targetDurationSeconds INTEGER DEFAULT NULL;"
            )
        )
    }

    private fun ensureTableColumns(
        db: SupportSQLiteDatabase,
        table: String,
        required: List<Pair<String, String>>
    ) {
        val existing = mutableSetOf<String>()
        db.query("PRAGMA table_info($table);").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.lowercase()?.let { existing.add(it) }
                }
            }
        }
        if (existing.isEmpty()) return
        for ((colName, alterSql) in required) {
            if (!existing.contains(colName.lowercase())) {
                db.execSQL(alterSql)
            }
        }
    }
}

object AndroidDatabaseProvider {
    private val lock = Any()
    @Volatile
    private var cachedRepo: KumaDatabaseRepository? = null

    fun getRepository(context: Context): KumaDatabaseRepository {
        cachedRepo?.let { return it }
        return synchronized(lock) {
            cachedRepo ?: run {
                val appContext = context.applicationContext ?: context
                val driver = DatabaseDriverFactory(appContext).createDriver()
                val repo = KumaDatabaseRepository(KumaDatabase(driver))
                cachedRepo = repo
                repo
            }
        }
    }
}
