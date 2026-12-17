package com.bearbones.kumalift.core.data

import androidx.compose.runtime.Composable
import com.bearbones.kumalift.core.localization.AppStrings

@Composable
actual fun rememberDataExportLauncher(
    strings: AppStrings,
    mimeType: String,
    successMessage: String?,
    onExportResult: (Boolean, String) -> Unit
): (fileName: String, content: String) -> Unit {
    return { _, _ ->
        onExportResult(
            false,
            strings.backupErrorWriteFailed
        )
    }
}

@Composable
actual fun rememberDataImportLauncher(
    onContentRead: (String?) -> Unit
): () -> Unit {
    return {
        onContentRead(null)
    }
}

@Composable
actual fun rememberFolderPickerLauncher(
    onFolderPicked: (folderUri: String?, folderDisplayName: String?) -> Unit
): () -> Unit {
    return {
        onFolderPicked(null, null)
    }
}

@Composable
actual fun rememberDataExportBytesLauncher(
    strings: AppStrings,
    onExportResult: (Boolean, String) -> Unit
): (fileName: String, mimeType: String, bytes: ByteArray) -> Unit {
    return { _, _, _ ->
        onExportResult(false, strings.backupErrorWriteFailed)
    }
}

@Composable
actual fun rememberDataImportBytesLauncher(
    onBytesRead: (ByteArray?) -> Unit
): () -> Unit {
    return {
        onBytesRead(null)
    }
}

@Composable
actual fun rememberAudioPickerLauncher(
    strings: AppStrings,
    onAudioPicked: (fileName: String?, localFilePath: String?, errorMessage: String?) -> Unit
): () -> Unit {
    return {
        onAudioPicked(null, null, strings.customSoundInvalidFormat)
    }
}

actual fun deleteCustomAudioFile(filePath: String?) {
    // iOS stub
}

actual fun clearPlatformUserArtifacts() {
    val fm = platform.Foundation.NSFileManager.defaultManager
    val docs = fm.URLsForDirectory(
        platform.Foundation.NSDocumentDirectory,
        platform.Foundation.NSUserDomainMask
    ).firstOrNull() as? platform.Foundation.NSURL ?: return
    listOf("custom_sounds", "custom_exercise_media", "progress_photos", "ai_chat_images", "share_card_photos").forEach { folder ->
        docs.URLByAppendingPathComponent(folder)?.let { target ->
            try { fm.removeItemAtURL(target, null) } catch (_: Throwable) {}
        }
    }
}
