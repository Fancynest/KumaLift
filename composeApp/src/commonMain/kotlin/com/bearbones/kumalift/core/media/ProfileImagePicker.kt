package com.bearbones.kumalift.core.media

import androidx.compose.runtime.Composable
import kotlin.math.roundToInt

/**
 * Platform-specific image picker launcher.
 * Invoking the returned lambda opens the device gallery/photo picker.
 * When an image is picked, it is copied to permanent private local storage
 * and the callback is invoked with the permanent local file path.
 */
@Composable
expect fun rememberProfileImagePicker(
    onImagePicked: (String) -> Unit
): () -> Unit

internal data class AvatarCropRect(
    val left: Int,
    val top: Int,
    val size: Int
)

internal fun computeAvatarCropRect(
    imageWidth: Int,
    imageHeight: Int,
    viewportPx: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float
): AvatarCropRect {
    if (imageWidth <= 0 || imageHeight <= 0) return AvatarCropRect(0, 0, 1)
    val minDim = minOf(imageWidth, imageHeight).toFloat()
    val safeScale = scale.coerceIn(1f, 4f)
    val cropSide = (minDim / safeScale).coerceIn(1f, minDim)
    val safeViewport = viewportPx.coerceAtLeast(1f)
    val shiftX = -(offsetX / safeViewport) * cropSide
    val shiftY = -(offsetY / safeViewport) * cropSide
    val cropSizeInt = cropSide.roundToInt().coerceIn(1, minOf(imageWidth, imageHeight))
    val maxLeft = (imageWidth - cropSizeInt).coerceAtLeast(0)
    val maxTop = (imageHeight - cropSizeInt).coerceAtLeast(0)
    val left = ((imageWidth / 2f + shiftX) - cropSide / 2f).roundToInt().coerceIn(0, maxLeft)
    val top = ((imageHeight / 2f + shiftY) - cropSide / 2f).roundToInt().coerceIn(0, maxTop)
    return AvatarCropRect(left = left, top = top, size = cropSizeInt)
}

@Composable
internal expect fun rememberProfileAvatarCropper(): suspend (
    imageUri: String,
    viewportPx: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float
) -> String
