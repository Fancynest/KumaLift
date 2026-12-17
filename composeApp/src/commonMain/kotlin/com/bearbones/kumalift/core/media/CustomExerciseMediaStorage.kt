package com.bearbones.kumalift.core.media

import androidx.compose.runtime.Composable

const val CUSTOM_EXERCISE_MEDIA_DIR = "custom_exercise_media"
const val MAX_CUSTOM_EXERCISE_MEDIA_BYTES = 12L * 1024L * 1024L

data class DetectedMediaFormat(
    val extension: String,
    val mimeType: String,
    val isAnimatedGif: Boolean
)

enum class CustomExerciseMediaError {
    UNSUPPORTED_FORMAT,
    FILE_TOO_LARGE,
    READ_OR_SAVE_FAILED
}

sealed interface PickedExerciseMediaResult {
    data class Success(
        val localPath: String,
        val mimeType: String,
        val isAnimatedGif: Boolean
    ) : PickedExerciseMediaResult

    data class Error(val reason: CustomExerciseMediaError) : PickedExerciseMediaResult
    data object Cancelled : PickedExerciseMediaResult
}

/**
 * Abstract persistent storage for custom exercise image/GIF files.
 * Implemented by [PlatformExerciseMediaStorage] in platform targets and mockable in JVM tests.
 */
interface ExerciseMediaStorage {
    fun isManagedCustomMediaPath(path: String?): Boolean
    fun readMediaBytes(path: String): ByteArray?
    fun saveMediaBytes(exerciseId: String, extension: String, bytes: ByteArray): String?
    fun deleteMediaFile(path: String?): Boolean
    fun listManagedMediaPaths(): Set<String>
}

expect object PlatformExerciseMediaStorage : ExerciseMediaStorage {
    override fun isManagedCustomMediaPath(path: String?): Boolean
    override fun readMediaBytes(path: String): ByteArray?
    override fun saveMediaBytes(exerciseId: String, extension: String, bytes: ByteArray): String?
    override fun deleteMediaFile(path: String?): Boolean
    override fun listManagedMediaPaths(): Set<String>
}

@Composable
expect fun rememberCustomExerciseMediaPicker(
    onResult: (PickedExerciseMediaResult) -> Unit
): () -> Unit

object CustomExerciseMediaValidator {
    fun inspectFormat(bytes: ByteArray): DetectedMediaFormat? {
        if (bytes.size >= 6) {
            val header6 = bytes.decodeToString(0, 6)
            if (header6 == "GIF87a" || header6 == "GIF89a") {
                return DetectedMediaFormat(
                    extension = "gif",
                    mimeType = "image/gif",
                    isAnimatedGif = true
                )
            }
        }
        if (bytes.size >= 8 &&
            (bytes[0].toInt() and 0xFF) == 0x89 &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() &&
            bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() &&
            bytes[7] == 0x0A.toByte()
        ) {
            return DetectedMediaFormat(
                extension = "png",
                mimeType = "image/png",
                isAnimatedGif = false
            )
        }
        if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
        ) {
            return DetectedMediaFormat(
                extension = "jpg",
                mimeType = "image/jpeg",
                isAnimatedGif = false
            )
        }
        if (bytes.size >= 12 &&
            bytes.decodeToString(0, 4) == "RIFF" &&
            bytes.decodeToString(8, 12) == "WEBP"
        ) {
            return DetectedMediaFormat(
                extension = "webp",
                mimeType = "image/webp",
                isAnimatedGif = false
            )
        }
        return null
    }

    fun isBuiltInAssetPath(path: String?): Boolean {
        val normalized = path?.trim()?.removePrefix("/") ?: return false
        return normalized.startsWith("videos/") ||
            normalized.startsWith("images/") ||
            normalized.startsWith("anim/") ||
            normalized.startsWith("gifs/")
    }

    fun portableMediaFileName(path: String?): String? {
        val clean = path?.trim()?.removePrefix("file://")?.takeIf { it.isNotBlank() } ?: return null
        if (isBuiltInAssetPath(clean)) return null
        val fileName = clean.substringAfterLast('/').substringAfterLast('\\')
        if (fileName.isBlank() || fileName.contains("..")) return null
        return fileName
    }
}
