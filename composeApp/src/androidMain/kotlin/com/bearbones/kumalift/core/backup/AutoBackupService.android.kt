package com.bearbones.kumalift.core.backup

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.documentfile.provider.DocumentFile
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bearbones.kumalift.MainActivity
import com.bearbones.kumalift.core.localization.resolveAppStrings
import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.timer.AndroidAppProvider
import com.bearbones.kumalift.data.export.DataBackupManager
import com.bearbones.kumalift.data.local.DatabaseDriverFactory
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import com.bearbones.kumalift.database.KumaDatabase
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.BackupFrequency
import com.bearbones.kumalift.domain.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object AutoBackupRunner {
    private const val TAG = "AutoBackupRunner"

    @Volatile
    var onDataBackupMetadataUpdated: ((com.bearbones.kumalift.domain.model.DataBackupSettings) -> Unit)? = null

    private fun persistUpdatedDataBackup(
        databaseRepo: KumaDatabaseRepository,
        settings: UserSettings,
        updatedDataBackup: com.bearbones.kumalift.domain.model.DataBackupSettings
    ) {
        val updated = settings.copy(dataBackup = updatedDataBackup)
        databaseRepo.saveUserSettings(updated)
        onDataBackupMetadataUpdated?.invoke(updatedDataBackup)
    }

    suspend fun executeBackup(
        context: Context,
        databaseRepo: KumaDatabaseRepository,
        settings: UserSettings
    ): AutoBackupExecutionResult = DataBackupManager.backupMutex.withLock {
        val dataBackup = settings.dataBackup
        val folderUriStr = dataBackup.autoBackupFolderUri
        if (folderUriStr.isNullOrBlank()) {
            val code = BackupErrorCode.FOLDER_NOT_CONFIGURED
            persistUpdatedDataBackup(
                databaseRepo,
                settings,
                dataBackup.copy(
                    lastBackupResultSuccess = false,
                    lastBackupResultError = code.name
                )
            )
            return AutoBackupExecutionResult(false, null, code.name, code)
        }

        val folderUri = Uri.parse(folderUriStr)
        val folderDoc = try {
            val doc = DocumentFile.fromTreeUri(context, folderUri)
            if (doc != null && doc.exists() && doc.canWrite()) doc else null
        } catch (e: Exception) {
            KumaLogger.e(TAG, "Error accessing tree URI", e)
            null
        }

        if (folderDoc == null) {
            val code = BackupErrorCode.FOLDER_INACCESSIBLE
            persistUpdatedDataBackup(
                databaseRepo,
                settings,
                dataBackup.copy(
                    lastBackupResultSuccess = false,
                    lastBackupResultError = code.name
                )
            )
            return AutoBackupExecutionResult(false, null, code.name, code)
        }

        return@withLock try {
            val backupManager = DataBackupManager(
                databaseRepo = databaseRepo,
                soundFileExists = { path ->
                    com.bearbones.kumalift.core.sound.PlatformSoundPlayer.customSoundFileExists(path)
                }
            )
            val (contentHash, packageBytes) = backupManager.preparePackageAndHash(settings, useKeystoreEncryption = true)
            if (backupManager.isHashBackedUpToday(settings, contentHash)) {
                val effectiveMeta = backupManager.resolveLatestBackupMetadata(settings).dataBackup
                KumaLogger.i(TAG, "Auto-backup skipped: identical data already backed up today")
                return@withLock AutoBackupExecutionResult(
                    success = true,
                    fileName = effectiveMeta.lastBackupFileName,
                    errorMessage = null,
                    errorCode = null,
                    contentHash = contentHash,
                    skippedDuplicate = true
                )
            }

            val sdf = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
            val timestampStr = sdf.format(Date())
            val fileName = "KumaLift-backup-$timestampStr.kumalift"

            val fileDoc = folderDoc.createFile("application/octet-stream", fileName)
                ?: throw BackupException(BackupErrorCode.WRITE_FAILED, null, "Cannot create backup file in destination folder")

            try {
                val out = context.contentResolver.openOutputStream(fileDoc.uri)
                    ?: throw BackupException(BackupErrorCode.WRITE_FAILED, null, "Cannot write to destination backup file")
                out.use { it.write(packageBytes) }
            } catch (writeErr: Throwable) {
                runCatching { fileDoc.delete() }
                throw writeErr
            }

            // Pruning old backups past autoBackupKeepLast
            val keepLast = dataBackup.autoBackupKeepLast.coerceAtLeast(1)
            val existingBackups = folderDoc.listFiles()
                .filter { doc ->
                    val name = doc.name ?: ""
                    name.startsWith("KumaLift-backup-") && name.endsWith(".kumalift")
                }
                .sortedByDescending { it.name ?: "" }

            if (existingBackups.size > keepLast) {
                existingBackups.drop(keepLast).forEach { doc ->
                    try {
                        doc.delete()
                    } catch (e: Exception) {
                        KumaLogger.w(TAG, "Failed to prune older backup: ${doc.name}")
                    }
                }
            }

            val now = System.currentTimeMillis()
            persistUpdatedDataBackup(
                databaseRepo,
                settings,
                dataBackup.copy(
                    lastBackupEpochMs = now,
                    lastBackupResultSuccess = true,
                    lastBackupResultError = null,
                    lastBackupFileName = fileName,
                    lastBackupContentHash = contentHash
                )
            )
            KumaLogger.i(TAG, "Auto-backup succeeded: $fileName")
            AutoBackupExecutionResult(true, fileName, null, null, contentHash = contentHash, skippedDuplicate = false)
        } catch (e: SecurityException) {
            val code = BackupErrorCode.PERMISSION_LOST
            KumaLogger.e(TAG, "Auto-backup permission lost: ${e.message}", e)
            persistUpdatedDataBackup(
                databaseRepo,
                settings,
                dataBackup.copy(
                    lastBackupResultSuccess = false,
                    lastBackupResultError = code.name
                )
            )
            AutoBackupExecutionResult(false, null, code.name, code)
        } catch (e: Exception) {
            val code = (e as? BackupException)?.errorCode ?: BackupErrorCode.WRITE_FAILED
            KumaLogger.e(TAG, "Auto-backup failed: ${e.message}", e)
            persistUpdatedDataBackup(
                databaseRepo,
                settings,
                dataBackup.copy(
                    lastBackupResultSuccess = false,
                    lastBackupResultError = code.name
                )
            )
            AutoBackupExecutionResult(false, null, code.name, code)
        }
    }
}

class AutoBackupWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        var userSettings: UserSettings? = null
        try {
            val databaseRepo = com.bearbones.kumalift.data.local.AndroidDatabaseProvider.getRepository(applicationContext)
            val settings = databaseRepo.loadUserSettings() ?: return@withContext Result.failure()
            userSettings = settings

            if (!settings.dataBackup.autoBackupEnabled) {
                return@withContext Result.success()
            }

            val execution = AutoBackupRunner.executeBackup(applicationContext, databaseRepo, settings)
            if (execution.success) {
                Result.success()
            } else {
                postBackupFailureNotification(applicationContext, settings.appearance.language)
                Result.failure()
            }
        } catch (e: Exception) {
            KumaLogger.e("AutoBackupWorker", "Worker execution exception", e)
            val lang = userSettings?.appearance?.language ?: AppLanguage.SYSTEM
            postBackupFailureNotification(applicationContext, lang)
            Result.failure()
        }
    }

    private fun postBackupFailureNotification(context: Context, language: AppLanguage) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val strings = resolveAppStrings(language)

            com.bearbones.kumalift.core.notification.PlatformNotificationChannels.ensureChannels(context, language)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                com.bearbones.kumalift.core.notification.NotificationRequestCodes.AUTO_BACKUP_FAILURE_CONTENT,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(context, com.bearbones.kumalift.core.notification.PlatformNotificationChannels.CHANNEL_BACKUP_ERROR)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(context)
            }

            val appIconRes = context.applicationInfo.icon.let { if (it != 0) it else android.R.drawable.ic_dialog_info }
            val notification = builder
                .setSmallIcon(appIconRes)
                .setContentTitle(strings.autoBackupFailureNotificationTitle)
                .setContentText(strings.autoBackupFailureNotificationBody)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setShowWhen(true)
                .build()

            notificationManager.notify(3003, notification)
        } catch (t: Throwable) {
            KumaLogger.e("AutoBackupWorker", "Failed to post failure notification", t)
        }
    }
}

object AutoBackupScheduler {
    const val UNIQUE_WORK_NAME = "kumalift_local_auto_backup"

    private data class ScheduleSnapshot(
        val enabled: Boolean,
        val folderUri: String?,
        val frequency: BackupFrequency
    )

    @Volatile
    private var lastSchedule: ScheduleSnapshot? = null

    fun scheduleOrUpdate(context: Context, settings: UserSettings) {
        val currentSnapshot = ScheduleSnapshot(
            enabled = settings.dataBackup.autoBackupEnabled,
            folderUri = settings.dataBackup.autoBackupFolderUri,
            frequency = settings.dataBackup.autoBackupFrequency
        )
        if (lastSchedule == currentSnapshot) return
        try {
            val workManager = WorkManager.getInstance(context)
            if (!currentSnapshot.enabled || currentSnapshot.folderUri.isNullOrBlank()) {
                workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
                lastSchedule = currentSnapshot
                return
            }

            val intervalHours = when (currentSnapshot.frequency) {
                BackupFrequency.DAILY -> 24L
                BackupFrequency.WEEKLY -> 24L * 7
                BackupFrequency.MONTHLY -> 24L * 30
            }

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(intervalHours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            workManager.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
            lastSchedule = currentSnapshot
        } catch (e: Exception) {
            KumaLogger.e("AutoBackupScheduler", "Failed to schedule work", e)
        }
    }

    fun cancel(context: Context) {
        try {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
            lastSchedule = null
        } catch (e: Exception) {
            KumaLogger.e("AutoBackupScheduler", "Failed to cancel work", e)
        }
    }
}

actual object AutoBackupService {
    actual fun schedule(settings: UserSettings) {
        val context = AndroidAppProvider.appContext ?: return
        AutoBackupScheduler.scheduleOrUpdate(context, settings)
    }

    actual fun cancel() {
        val context = AndroidAppProvider.appContext ?: return
        AutoBackupScheduler.cancel(context)
    }

    actual suspend fun runBackupNow(
        databaseRepo: KumaDatabaseRepository,
        settings: UserSettings
    ): AutoBackupExecutionResult = withContext(Dispatchers.IO) {
        val context = AndroidAppProvider.appContext
            ?: return@withContext AutoBackupExecutionResult(false, null, BackupErrorCode.UNKNOWN.name, BackupErrorCode.UNKNOWN)
        AutoBackupRunner.executeBackup(context, databaseRepo, settings)
    }
}
