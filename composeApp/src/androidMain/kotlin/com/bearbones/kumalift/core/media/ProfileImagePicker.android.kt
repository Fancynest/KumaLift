package com.bearbones.kumalift.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_AVATAR_BYTES = 25L * 1024L * 1024L
private const val MAX_AVATAR_DECODE_DIM = 2048
private const val MAX_AVATAR_OUTPUT_PX = 1024

@Composable
internal actual fun rememberProfileAvatarCropper(): suspend (
    imageUri: String,
    viewportPx: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float
) -> String {
    val context = LocalContext.current
    return remember(context) {
        { imageUri, viewportPx, scale, offsetX, offsetY ->
            withContext(Dispatchers.IO) {
                cropAndSaveAvatar(context, imageUri, viewportPx, scale, offsetX, offsetY) ?: imageUri
            }
        }
    }
}

private fun cropAndSaveAvatar(
    context: Context,
    imageUri: String,
    viewportPx: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float
): String? {
    val srcFile = File(imageUri.removePrefix("file://"))
    if (!srcFile.exists() || srcFile.length() <= 0L) return null
    var workBitmap: Bitmap? = null
    var outFile: File? = null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(srcFile.absolutePath, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (maxOf(rawW, rawH) / sampleSize > MAX_AVATAR_DECODE_DIM) {
            sampleSize *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            srcFile.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return null
        workBitmap = applyExifOrientationIfNeeded(srcFile.absolutePath, decoded)
        val oriented = workBitmap

        val rect = computeAvatarCropRect(
            imageWidth = oriented.width,
            imageHeight = oriented.height,
            viewportPx = viewportPx,
            scale = scale,
            offsetX = offsetX,
            offsetY = offsetY
        )
        val cropped = Bitmap.createBitmap(oriented, rect.left, rect.top, rect.size, rect.size)
        if (cropped !== oriented) {
            oriented.recycle()
            workBitmap = cropped
        }

        val finalBitmap = if (cropped.width > MAX_AVATAR_OUTPUT_PX || cropped.height > MAX_AVATAR_OUTPUT_PX) {
            Bitmap.createScaledBitmap(cropped, MAX_AVATAR_OUTPUT_PX, MAX_AVATAR_OUTPUT_PX, true).also {
                if (it !== cropped) {
                    cropped.recycle()
                    workBitmap = it
                }
            }
        } else cropped

        val target = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
        outFile = target
        target.outputStream().use { stream ->
            if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)) {
                return null
            }
            stream.flush()
        }
        if (!target.exists() || target.length() <= 0L) {
            target.delete()
            return null
        }
        target.absolutePath
    } catch (_: Exception) {
        try { outFile?.delete() } catch (_: Exception) {}
        null
    } finally {
        try { workBitmap?.recycle() } catch (_: Exception) {}
    }
}

@Composable
actual fun rememberProfileImagePicker(
    onImagePicked: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnImagePicked by rememberUpdatedState(onImagePicked)

    val handlePickedUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) {
                    saveAvatarFromUri(context, uri)
                }
                if (path != null) {
                    latestOnImagePicked(path)
                }
            }
        }
    }

    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        handlePickedUri(uri)
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        handlePickedUri(uri)
    }

    return remember(context) {
        {
            try {
                if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
                    pickMediaLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } else {
                    getContentLauncher.launch("image/*")
                }
            } catch (_: Exception) {
                try {
                    getContentLauncher.launch("image/*")
                } catch (_: Exception) {
                }
            }
        }
    }
}

private fun saveAvatarFromUri(
    context: Context,
    uri: Uri
): String? {
    var destFile: File? = null
    return try {
        val timestamp = System.currentTimeMillis()
        val targetFile = File(context.filesDir, "profile_avatar_$timestamp.jpg")
        destFile = targetFile
        var totalBytes = 0L
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            targetFile.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    totalBytes += read
                    if (totalBytes > MAX_AVATAR_BYTES) {
                        throw IllegalStateException("Avatar exceeds max size")
                    }
                    output.write(buffer, 0, read)
                }
                output.flush()
            }
            true
        } ?: false
        if (!copied || totalBytes <= 0L) {
            targetFile.delete()
            return null
        }

        targetFile.absolutePath
    } catch (_: Exception) {
        try { destFile?.delete() } catch (_: Exception) {}
        null
    }
}
