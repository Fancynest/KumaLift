package com.bearbones.kumalift.core.media

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.serialization.Serializable

/**
 * Metadata for a packed sprite sheet of exercise animation frames.
 *
 * @param frameW Width of a single frame in physical pixels (e.g. 540).
 * @param frameH Height of a single frame in physical pixels (e.g. 540).
 * @param cols Number of columns in the sprite grid (max 4).
 * @param rows Number of rows in the sprite grid.
 * @param count Total number of animation frames.
 * @param delays Display duration in milliseconds for each frame.
 */
@Serializable
data class SpriteFrameMeta(
    val frameW: Int,
    val frameH: Int,
    val cols: Int,
    val rows: Int,
    val count: Int,
    val delays: List<Int>
)

/**
 * A decoded sprite sheet animation held as a single ImageBitmap.
 *
 * Preserves:
 * - Single GPU texture / ImageBitmap (no bitmap slicing)
 * - Exact per-frame durations with non-uniform delays
 * - Binary-search frame lookup O(log N)
 * - Soft crossfade alpha blending in the last window of each frame
 */
class SpriteAnimation(
    val stem: String,
    val image: ImageBitmap? = null,
    val meta: SpriteFrameMeta,
    val byteSize: Long
) {
    val totalDurationMs: Int
    val cumulativeDelays: IntArray

    init {
        var cum = 0
        cumulativeDelays = IntArray(meta.delays.size)
        for (i in meta.delays.indices) {
            cumulativeDelays[i] = cum
            cum += meta.delays[i]
        }
        totalDurationMs = cum
    }

    fun findFrameIndex(timeMs: Long): Int = findAnimationFrameIndex(
        frameCount = meta.count,
        totalDurationMs = totalDurationMs,
        timeMs = timeMs,
        frameStartAt = { cumulativeDelays[it] },
        frameDelayAt = { meta.delays[it] }
    )

    fun calculateTransitionAlpha(timeMs: Long, currentFrameIndex: Int): Float = calculateAnimationTransitionAlpha(
        frameCount = meta.count,
        totalDurationMs = totalDurationMs,
        timeMs = timeMs,
        currentFrameIndex = currentFrameIndex,
        frameStartAt = { cumulativeDelays[it] },
        frameDelayAt = { meta.delays[it] }
    )

    /**
     * Computes source top-left pixel offset within the packed sprite sheet for frame index.
     */
    fun getFrameSrcOffset(frameIndex: Int): IntOffset {
        val col = frameIndex % meta.cols
        val row = frameIndex / meta.cols
        return IntOffset(col * meta.frameW, row * meta.frameH)
    }

    val frameSize: IntSize = IntSize(meta.frameW, meta.frameH)
}
