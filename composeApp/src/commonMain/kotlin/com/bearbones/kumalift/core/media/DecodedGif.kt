package com.bearbones.kumalift.core.media

import androidx.compose.ui.graphics.ImageBitmap

/**
 * A single decoded frame of an animated GIF.
 *
 * @param pixels ARGB_8888 pixel array (width * height).
 * @param width Width in pixels.
 * @param height Height in pixels.
 * @param delayMs Duration to display this frame in milliseconds.
 * @param cumulativeTimeMs Start time offset of this frame within the loop.
 * @param imageBitmap Optional cached Compose ImageBitmap for direct canvas rendering.
 */
class GifFrame(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
    val delayMs: Int,
    val cumulativeTimeMs: Int,
    var imageBitmap: ImageBitmap? = null
) {
    val byteSize: Long
        get() = pixels.size.toLong() * 4L
}

/**
 * A fully decoded animated GIF representation.
 */
class DecodedGif(
    val assetPath: String,
    val width: Int,
    val height: Int,
    val frames: List<GifFrame>,
    val totalDurationMs: Int
) {
    val totalByteSize: Long = frames.sumOf { it.byteSize }

    fun findFrameIndex(timeMs: Long): Int = findAnimationFrameIndex(
        frameCount = frames.size,
        totalDurationMs = totalDurationMs,
        timeMs = timeMs,
        frameStartAt = { frames[it].cumulativeTimeMs },
        frameDelayAt = { frames[it].delayMs }
    )

    fun calculateTransitionAlpha(timeMs: Long, currentFrameIndex: Int): Float = calculateAnimationTransitionAlpha(
        frameCount = frames.size,
        totalDurationMs = totalDurationMs,
        timeMs = timeMs,
        currentFrameIndex = currentFrameIndex,
        frameStartAt = { frames[it].cumulativeTimeMs },
        frameDelayAt = { frames[it].delayMs }
    )
}

internal inline fun findAnimationFrameIndex(
    frameCount: Int,
    totalDurationMs: Int,
    timeMs: Long,
    frameStartAt: (Int) -> Int,
    frameDelayAt: (Int) -> Int
): Int {
    if (frameCount <= 0) return -1
    if (frameCount == 1 || totalDurationMs <= 0) return 0

    val loopedTime = (timeMs % totalDurationMs).toInt()
    var low = 0
    var high = frameCount - 1

    while (low <= high) {
        val mid = (low + high) ushr 1
        val start = frameStartAt(mid)
        val end = start + frameDelayAt(mid)

        if (loopedTime in start until end) {
            return mid
        } else if (loopedTime < start) {
            high = mid - 1
        } else {
            low = mid + 1
        }
    }
    return (frameCount - 1).coerceAtLeast(0)
}

internal inline fun calculateAnimationTransitionAlpha(
    frameCount: Int,
    totalDurationMs: Int,
    timeMs: Long,
    currentFrameIndex: Int,
    frameStartAt: (Int) -> Int,
    frameDelayAt: (Int) -> Int
): Float {
    if (frameCount <= 1 || totalDurationMs <= 0 || currentFrameIndex !in 0 until frameCount) {
        return 0f
    }
    val frameDelay = frameDelayAt(currentFrameIndex)
    val transitionWindowMs = (frameDelay * 0.25f).toInt().coerceIn(0, 50)
    if (transitionWindowMs <= 0) return 0f

    val loopedTime = (timeMs % totalDurationMs).toInt()
    val transitionStart = frameStartAt(currentFrameIndex) + frameDelay - transitionWindowMs
    return if (loopedTime >= transitionStart) {
        ((loopedTime - transitionStart).toFloat() / transitionWindowMs).coerceIn(0f, 1f)
    } else {
        0f
    }
}
