package com.bearbones.kumalift.core.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberProfileImagePicker(
    onImagePicked: (String) -> Unit
): () -> Unit {
    return remember { {} }
}

@Composable
internal actual fun rememberProfileAvatarCropper(): suspend (
    imageUri: String,
    viewportPx: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float
) -> String {
    return remember { { imageUri, _, _, _, _ -> imageUri } }
}
