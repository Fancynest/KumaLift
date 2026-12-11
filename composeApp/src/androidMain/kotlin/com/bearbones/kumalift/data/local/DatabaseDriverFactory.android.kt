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
