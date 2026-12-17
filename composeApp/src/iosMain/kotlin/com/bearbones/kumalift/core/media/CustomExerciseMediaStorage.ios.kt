package com.bearbones.kumalift.core.media

import androidx.compose.runtime.Composable

actual object PlatformExerciseMediaStorage : ExerciseMediaStorage {
    actual override fun isManagedCustomMediaPath(path: String?): Boolean = false
    actual override fun readMediaBytes(path: String): ByteArray? = null
    actual override fun saveMediaBytes(exerciseId: String, extension: String, bytes: ByteArray): String? = null
    actual override fun deleteMediaFile(path: String?): Boolean = false
    actual override fun listManagedMediaPaths(): Set<String> = emptySet()
}

@Composable
actual fun rememberCustomExerciseMediaPicker(
    onResult: (PickedExerciseMediaResult) -> Unit
): () -> Unit {
    return {
        onResult(PickedExerciseMediaResult.Cancelled)
    }
}
