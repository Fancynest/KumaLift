package com.bearbones.kumalift.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.timer.AndroidAppProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

private const val MAX_STATIC_IMAGE_PASSTHROUGH_BYTES = 2 * 1024 * 1024
private const val MAX_STATIC_IMAGE_DIMENSION_PX = 1600
private const val NORMALIZED_IMAGE_DIMENSION_PX = 1280

actual object PlatformExerciseMediaStorage : ExerciseMediaStorage {
    private fun mediaDir(context: Context): File =
        File(context.filesDir, CUSTOM_EXERCISE_MEDIA_DIR).apply { mkdirs() }

    private fun isInsideMediaDir(dir: File, candidate: File): Boolean {
        return try {
            val root = dir.canonicalPath.trimEnd(File.separatorChar) + File.separatorChar
            candidate.canonicalPath.startsWith(root)
        } catch (_: Throwable) {
            false
        }
    }

    actual override fun isManagedCustomMediaPath(path: String?): Boolean {
        val clean = path?.trim()?.removePrefix("file://")?.takeIf { it.isNotBlank() } ?: return false
        val context = AndroidAppProvider.appContext ?: return clean.contains(CUSTOM_EXERCISE_MEDIA_DIR)
        val dir = File(context.filesDir, CUSTOM_EXERCISE_MEDIA_DIR)
        val file = File(clean)
        return isInsideMediaDir(dir, file)
    }

    actual override fun readMediaBytes(path: String): ByteArray? {
        val clean = path.trim().removePrefix("file://")
        if (clean.isBlank()) return null
        val context = AndroidAppProvider.appContext ?: return null
        val dir = File(context.filesDir, CUSTOM_EXERCISE_MEDIA_DIR)
        val file = File(clean)
        if (!isInsideMediaDir(dir, file) || !file.isFile) return null
        return try {
            val len = file.length()
            if (len <= 0L || len > MAX_CUSTOM_EXERCISE_MEDIA_BYTES) null else file.readBytes()
        } catch (e: Throwable) {
            KumaLogger.w("CustomExerciseMedia", "Failed reading media file: ${e.message}")
            null
        }
    }

    actual override fun saveMediaBytes(exerciseId: String, extension: String, bytes: ByteArray): String? {
        if (bytes.isEmpty() || bytes.size.toLong() > MAX_CUSTOM_EXERCISE_MEDIA_BYTES) return null
        val context = AndroidAppProvider.appContext ?: return null
        val cleanExt = extension.lowercase().trim().let {
            if (it == "jpeg") "jpg" else it
        }
        if (cleanExt !in setOf("jpg", "png", "webp", "gif")) return null
        val safeExPart = exerciseId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "ex" }
        val dir = mediaDir(context)
        val destFile = File(dir, "${safeExPart}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$cleanExt")
        val tmpFile = File(dir, "${destFile.name}.tmp")
        return try {
            if (!isInsideMediaDir(dir, destFile)) return null
            tmpFile.writeBytes(bytes)
            if (tmpFile.renameTo(destFile)) {
                destFile.absolutePath
            } else {
                destFile.writeBytes(bytes)
                tmpFile.delete()
                destFile.absolutePath
            }
        } catch (e: Throwable) {
            try { tmpFile.delete() } catch (_: Throwable) {}
            try { destFile.delete() } catch (_: Throwable) {}
            KumaLogger.w("CustomExerciseMedia", "Failed writing media file: ${e.message}")
            null
        }
    }

    actual override fun deleteMediaFile(path: String?): Boolean {
        val clean = path?.trim()?.removePrefix("file://")?.takeIf { it.isNotBlank() } ?: return false
        val context = AndroidAppProvider.appContext ?: return false
        val dir = File(context.filesDir, CUSTOM_EXERCISE_MEDIA_DIR)
        val file = File(clean)
        if (!isInsideMediaDir(dir, file) || !file.isFile) return false
        return try {
            file.delete()
        } catch (_: Throwable) {
            false
        }
    }

    actual override fun listManagedMediaPaths(): Set<String> {
        val context = AndroidAppProvider.appContext ?: return emptySet()
        val dir = File(context.filesDir, CUSTOM_EXERCISE_MEDIA_DIR)
        if (!dir.isDirectory) return emptySet()
        return dir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".tmp") }
            ?.map { it.absolutePath }
            ?.toSet()
            ?: emptySet()
    }
}

@Composable
actual fun rememberCustomExerciseMediaPicker(
    onResult: (PickedExerciseMediaResult) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnResult by rememberUpdatedState(onResult)

    val handleUri: (Uri?) -> Unit = { uri ->
        if (uri == null) {
            latestOnResult(PickedExerciseMediaResult.Cancelled)
        } else {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    importPickedExerciseMediaUri(context, uri)
                }
                latestOnResult(res)
            }
        }
    }

    val pickVisualLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handleUri(uri) }

    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handleUri(uri) }

    return remember(context, pickVisualLauncher, getContentLauncher) {
        {
            try {
                if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
                    pickVisualLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } else {
                    getContentLauncher.launch("image/*")
                }
            } catch (_: Throwable) {
                try {
                    getContentLauncher.launch("image/*")
                } catch (_: Throwable) {
                    latestOnResult(PickedExerciseMediaResult.Error(CustomExerciseMediaError.READ_OR_SAVE_FAILED))
                }
            }
        }
    }
}

private fun importPickedExerciseMediaUri(
    context: Context,
    uri: Uri
): PickedExerciseMediaResult {
    return try {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = stream.read(buf)
                if (n < 0) break
                total += n
                if (total > MAX_CUSTOM_EXERCISE_MEDIA_BYTES) {
                    return PickedExerciseMediaResult.Error(CustomExerciseMediaError.FILE_TOO_LARGE)
                }
                out.write(buf, 0, n)
            }
            out.toByteArray()
        } ?: return PickedExerciseMediaResult.Error(CustomExerciseMediaError.READ_OR_SAVE_FAILED)

        val format = CustomExerciseMediaValidator.inspectFormat(rawBytes)
            ?: return PickedExerciseMediaResult.Error(CustomExerciseMediaError.UNSUPPORTED_FORMAT)

        if (format.isAnimatedGif) {
            // Preserve GIF bytes verbatim so animations, frame timings, and transparency stay intact.
            val savedPath = saveMediaBytesUsingContext(context, "custom_ex", format.extension, rawBytes)
                ?: return PickedExerciseMediaResult.Error(CustomExerciseMediaError.READ_OR_SAVE_FAILED)
            return PickedExerciseMediaResult.Success(
                localPath = savedPath,
                mimeType = format.mimeType,
                isAnimatedGif = true
            )
        }

        val normalized = normalizeStaticImageBytes(rawBytes, format)
            ?: return PickedExerciseMediaResult.Error(CustomExerciseMediaError.UNSUPPORTED_FORMAT)
        val savedPath = saveMediaBytesUsingContext(context, "custom_ex", normalized.first.extension, normalized.second)
            ?: return PickedExerciseMediaResult.Error(CustomExerciseMediaError.READ_OR_SAVE_FAILED)

        PickedExerciseMediaResult.Success(
            localPath = savedPath,
            mimeType = normalized.first.mimeType,
            isAnimatedGif = false
        )
    } catch (e: Throwable) {
        KumaLogger.w("CustomExerciseMedia", "Failed importing picked media: ${e.message}")
        PickedExerciseMediaResult.Error(CustomExerciseMediaError.READ_OR_SAVE_FAILED)
    }
}

private fun saveMediaBytesUsingContext(
    context: Context,
    prefix: String,
    extension: String,
    bytes: ByteArray
): String? {
    val dir = File(context.filesDir, CUSTOM_EXERCISE_MEDIA_DIR).apply { mkdirs() }
    val dest = File(dir, "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$extension")
    return try {
        dest.writeBytes(bytes)
        if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
    } catch (_: Throwable) {
        try { dest.delete() } catch (_: Throwable) {}
        null
    }
}

private fun normalizeStaticImageBytes(
    rawBytes: ByteArray,
    format: DetectedMediaFormat
): Pair<DetectedMediaFormat, ByteArray>? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
    val w = bounds.outWidth
    val h = bounds.outHeight
    if (w <= 0 || h <= 0) return null

    if (rawBytes.size <= MAX_STATIC_IMAGE_PASSTHROUGH_BYTES && maxOf(w, h) <= MAX_STATIC_IMAGE_DIMENSION_PX) {
        return format to rawBytes
    }

    var sampleSize = 1
    while (maxOf(w, h) / sampleSize > MAX_STATIC_IMAGE_DIMENSION_PX) {
        sampleSize *= 2
    }
    var workBitmap: Bitmap? = null
    return try {
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return null
        workBitmap = decoded

        val oriented = applyExifIfJpeg(rawBytes, format, decoded)
        if (oriented !== workBitmap) {
            workBitmap.recycle()
            workBitmap = oriented
        }

        val maxSide = maxOf(oriented.width, oriented.height)
        val scaled = if (maxSide > NORMALIZED_IMAGE_DIMENSION_PX) {
            val ratio = NORMALIZED_IMAGE_DIMENSION_PX.toFloat() / maxSide.toFloat()
            val tw = (oriented.width * ratio).toInt().coerceAtLeast(1)
            val th = (oriented.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, tw, th, true).also {
                if (it !== oriented) {
                    oriented.recycle()
                    workBitmap = it
                }
            }
        } else {
            oriented
        }

        val baos = ByteArrayOutputStream()
        val (outFormat, ok) = when (format.extension) {
            "png" -> format to scaled.compress(Bitmap.CompressFormat.PNG, 100, baos)
            "webp" -> {
                val cmp = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                format to scaled.compress(cmp, 88, baos)
            }
            else -> DetectedMediaFormat("jpg", "image/jpeg", false) to scaled.compress(Bitmap.CompressFormat.JPEG, 88, baos)
        }
        if (!ok || baos.size() == 0) null else outFormat to baos.toByteArray()
    } finally {
        try { workBitmap?.recycle() } catch (_: Throwable) {}
    }
}

private fun applyExifIfJpeg(
    rawBytes: ByteArray,
    format: DetectedMediaFormat,
    bitmap: Bitmap
): Bitmap {
    if (format.extension != "jpg") return bitmap
    return try {
        val exif = ExifInterface(ByteArrayInputStream(rawBytes))
        val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    } catch (_: Throwable) {
        bitmap
    }
}
