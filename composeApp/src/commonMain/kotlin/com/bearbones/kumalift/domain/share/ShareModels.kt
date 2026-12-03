package com.bearbones.kumalift.domain.share

import com.bearbones.kumalift.domain.model.ShareItemOffset
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val SHARE_CANONICAL_DENSITY = 3f
const val SHARE_EXPORT_WIDTH_PX = 1080
const val SHARE_MAX_HEIGHT_PX = 6000
const val MAX_WORKOUT_SHARE_STATS = 6

@Serializable
enum class ShareAspectRatio(
    val widthPx: Int,
    val heightPx: Int
) {
    SQUARE(1080, 1080),
    PORTRAIT(1080, 1350),
    STORY(1080, 1920),
    TALL_LIST(1080, 0)
}

@Serializable
enum class ShareBackgroundMode {
    PHOTO,
    SOLID_COLOR,
    GRADIENT,
    TRANSPARENT
}

@Serializable
enum class ShareAccentPreset {
    LIME,
    WHITE,
    BLUE,
    AMBER,
    CORAL
}

@Serializable
enum class ShareCardTemplateStyle {
    HEVY_CLASSIC,
    BOLD_CENTER,
    MINIMAL_CORNER
}

@Serializable
enum class ProgramShareTemplateStyle {
    DARK_KUMA,
    CLEAN_LIGHT
}

enum class ShareSlotType {
    STAT_CHIP,
    TEXT,
    LOGO,
    EXERCISE_ROW
}

enum class ShareSlotAlignment {
    TOP_START,
    TOP_CENTER,
    TOP_END,
    CENTER_START,
    CENTER,
    CENTER_END,
    BOTTOM_START,
    BOTTOM_CENTER,
    BOTTOM_END
}

data class ShareTemplateSlot(
    val type: ShareSlotType,
    val slotId: String,
    val alignment: ShareSlotAlignment,
    val weight: Float = 1f
)

data class ShareTemplate(
    val id: String,
    val aspectRatio: ShareAspectRatio,
    val defaultBackgroundMode: ShareBackgroundMode,
    val accentPreset: ShareAccentPreset = ShareAccentPreset.LIME,
    val safeAreaTopDp: Float = 24f,
    val safeAreaBottomDp: Float = 24f,
    val safeAreaHorizontalDp: Float = 20f,
    val slots: List<ShareTemplateSlot>
)

data class ShareExportDimensions(
    val widthPx: Int,
    val heightPx: Int,
    val scaleFactor: Float,
    val isCapped: Boolean
)

/**
 * Deterministic pixel dimension capping for tall or scaled exports (default cap 1080x6000 px).
 */
fun calculateCappedExportDimensions(
    naturalWidthPx: Int,
    naturalHeightPx: Int,
    maxWidthPx: Int = SHARE_EXPORT_WIDTH_PX,
    maxHeightPx: Int = SHARE_MAX_HEIGHT_PX
): ShareExportDimensions {
    val safeW = naturalWidthPx.coerceAtLeast(1)
    val safeH = naturalHeightPx.coerceAtLeast(1)
    val widthScale = maxWidthPx.toFloat() / safeW.toFloat()
    val candidateH = (safeH * widthScale).roundToInt().coerceAtLeast(1)
    return if (candidateH > maxHeightPx) {
        val scale = maxHeightPx.toFloat() / safeH.toFloat()
        val cappedW = (safeW * scale).roundToInt().coerceIn(1, maxWidthPx)
        ShareExportDimensions(
            widthPx = cappedW,
            heightPx = maxHeightPx,
            scaleFactor = scale,
            isCapped = true
        )
    } else {
        ShareExportDimensions(
            widthPx = maxWidthPx,
            heightPx = candidateH,
            scaleFactor = widthScale,
            isCapped = false
        )
    }
}

/**
 * Builds deterministic PNG filename safe for cache & MediaStore exports.
 */
fun buildShareExportFileName(prefix: String, epochMs: Long): String {
    val cleanPrefix = prefix
        .trim()
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifBlank { "kumalift_share" }
    val safeEpoch = epochMs.coerceAtLeast(0L)
    return "${cleanPrefix}_${safeEpoch}.png"
}

object BuiltInShareTemplates {
    fun workoutTemplate(
        style: ShareCardTemplateStyle,
        aspectRatio: ShareAspectRatio,
        backgroundMode: ShareBackgroundMode,
        accentPreset: ShareAccentPreset
    ): ShareTemplate {
        val safeTop = if (aspectRatio == ShareAspectRatio.STORY) 54f else 22f
        val safeBottom = if (aspectRatio == ShareAspectRatio.STORY) 54f else 22f
        val slots = when (style) {
            ShareCardTemplateStyle.HEVY_CLASSIC -> listOf(
                ShareTemplateSlot(ShareSlotType.STAT_CHIP, "stats_strip", ShareSlotAlignment.TOP_CENTER),
                ShareTemplateSlot(ShareSlotType.TEXT, "workout_title", ShareSlotAlignment.BOTTOM_START),
                ShareTemplateSlot(ShareSlotType.LOGO, "brand_mark", ShareSlotAlignment.BOTTOM_END)
            )
            ShareCardTemplateStyle.BOLD_CENTER -> listOf(
                ShareTemplateSlot(ShareSlotType.TEXT, "workout_title", ShareSlotAlignment.TOP_CENTER),
                ShareTemplateSlot(ShareSlotType.STAT_CHIP, "stats_grid", ShareSlotAlignment.CENTER),
                ShareTemplateSlot(ShareSlotType.LOGO, "brand_mark", ShareSlotAlignment.BOTTOM_CENTER)
            )
            ShareCardTemplateStyle.MINIMAL_CORNER -> listOf(
                ShareTemplateSlot(ShareSlotType.LOGO, "brand_mark", ShareSlotAlignment.TOP_START),
                ShareTemplateSlot(ShareSlotType.TEXT, "workout_title", ShareSlotAlignment.TOP_END),
                ShareTemplateSlot(ShareSlotType.STAT_CHIP, "stats_footer", ShareSlotAlignment.BOTTOM_CENTER)
            )
        }
        return ShareTemplate(
            id = "workout_${style.name.lowercase()}",
            aspectRatio = aspectRatio,
            defaultBackgroundMode = backgroundMode,
            accentPreset = accentPreset,
            safeAreaTopDp = safeTop,
            safeAreaBottomDp = safeBottom,
            safeAreaHorizontalDp = 20f,
            slots = slots
        )
    }
}

object ShareLayoutKeys {
    const val WORKOUT_TITLE = "__workout_title__"
    const val BRAND_MARK = "__brand_mark__"

    fun clampOffset(x: Float, y: Float): ShareItemOffset = ShareItemOffset(
        x = x.coerceIn(0f, 1f),
        y = y.coerceIn(0f, 1f)
    )

    fun defaultPositions(
        style: ShareCardTemplateStyle,
        visibleStatIds: List<String>
    ): Map<String, ShareItemOffset> {
        val result = linkedMapOf<String, ShareItemOffset>()
        when (style) {
            ShareCardTemplateStyle.HEVY_CLASSIC -> {
                visibleStatIds.forEachIndexed { idx, statId ->
                    val col = idx % 3
                    val row = idx / 3
                    val countInRow = minOf(3, visibleStatIds.size - row * 3).coerceAtLeast(1)
                    val x = when (countInRow) {
                        1 -> 0.50f
                        2 -> if (col == 0) 0.28f else 0.72f
                        else -> when (col) {
                            0 -> 0.16f
                            1 -> 0.50f
                            else -> 0.84f
                        }
                    }
                    val y = if (row == 0) 0.08f else 0.24f
                    result[statId] = ShareItemOffset(x, y)
                }
                result[WORKOUT_TITLE] = ShareItemOffset(0.05f, 0.94f)
                result[BRAND_MARK] = ShareItemOffset(0.95f, 0.94f)
            }
            ShareCardTemplateStyle.BOLD_CENTER -> {
                result[WORKOUT_TITLE] = ShareItemOffset(0.50f, 0.08f)
                visibleStatIds.forEachIndexed { idx, statId ->
                    val col = idx % 2
                    val row = idx / 2
                    val x = if (col == 0) 0.26f else 0.74f
                    val y = (0.36f + row * 0.20f).coerceAtMost(0.84f)
                    result[statId] = ShareItemOffset(x, y)
                }
                result[BRAND_MARK] = ShareItemOffset(0.50f, 0.94f)
            }
            ShareCardTemplateStyle.MINIMAL_CORNER -> {
                result[BRAND_MARK] = ShareItemOffset(0.05f, 0.06f)
                result[WORKOUT_TITLE] = ShareItemOffset(0.95f, 0.06f)
                visibleStatIds.forEachIndexed { idx, statId ->
                    val col = idx % 2
                    val row = idx / 2
                    val x = if (col == 0) 0.25f else 0.75f
                    val y = (0.74f + row * 0.10f).coerceAtMost(0.94f)
                    result[statId] = ShareItemOffset(x, y)
                }
            }
        }
        return result
    }
}

enum class ShareGuideOrientation {
    VERTICAL,
    HORIZONTAL
}

data class ShareAlignGuide(
    val orientation: ShareGuideOrientation,
    val positionPx: Float,
    val isCanvasCenter: Boolean = false
)

data class ShareElementBounds(
    val key: String,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val centerX: Float get() = left + width / 2f
    val centerY: Float get() = top + height / 2f
}

data class ShareSnapResult(
    val snappedOffset: ShareItemOffset,
    val guides: List<ShareAlignGuide>
)

private data class SnapAxisTarget(
    val positionPx: Float,
    val isCanvasCenter: Boolean
)

/**
 * Computes snapping and active alignment guides against canvas boundaries, centers, and sibling elements.
 */
fun computeShareAlignmentSnap(
    draggedKey: String,
    rawOffset: ShareItemOffset,
    draggedWidthPx: Float,
    draggedHeightPx: Float,
    otherElements: List<ShareElementBounds>,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    snapThresholdPx: Float = 16f
): ShareSnapResult {
    val safeW = draggedWidthPx.coerceAtLeast(1f)
    val safeH = draggedHeightPx.coerceAtLeast(1f)
    val maxX = (canvasWidthPx - safeW).coerceAtLeast(0f)
    val maxY = (canvasHeightPx - safeH).coerceAtLeast(0f)

    val rawLeft = rawOffset.x.coerceIn(0f, 1f) * maxX
    val rawTop = rawOffset.y.coerceIn(0f, 1f) * maxY

    val xTargets = buildList {
        add(SnapAxisTarget(0f, isCanvasCenter = false))
        add(SnapAxisTarget(canvasWidthPx / 2f, isCanvasCenter = true))
        add(SnapAxisTarget(canvasWidthPx, isCanvasCenter = false))
        otherElements.forEach { other ->
            if (other.key != draggedKey) {
                add(SnapAxisTarget(other.left, isCanvasCenter = false))
                add(SnapAxisTarget(other.centerX, isCanvasCenter = false))
                add(SnapAxisTarget(other.right, isCanvasCenter = false))
            }
        }
    }
    val yTargets = buildList {
        add(SnapAxisTarget(0f, isCanvasCenter = false))
        add(SnapAxisTarget(canvasHeightPx / 2f, isCanvasCenter = true))
        add(SnapAxisTarget(canvasHeightPx, isCanvasCenter = false))
        otherElements.forEach { other ->
            if (other.key != draggedKey) {
                add(SnapAxisTarget(other.top, isCanvasCenter = false))
                add(SnapAxisTarget(other.centerY, isCanvasCenter = false))
                add(SnapAxisTarget(other.bottom, isCanvasCenter = false))
            }
        }
    }

    val bestDeltaX = findBestAxisDelta(
        anchors = floatArrayOf(rawLeft, rawLeft + safeW / 2f, rawLeft + safeW),
        targets = xTargets,
        thresholdPx = snapThresholdPx
    )
    val bestDeltaY = findBestAxisDelta(
        anchors = floatArrayOf(rawTop, rawTop + safeH / 2f, rawTop + safeH),
        targets = yTargets,
        thresholdPx = snapThresholdPx
    )

    val finalLeft = (rawLeft + bestDeltaX).coerceIn(0f, maxX)
    val finalTop = (rawTop + bestDeltaY).coerceIn(0f, maxY)
    val finalXAnchors = floatArrayOf(finalLeft, finalLeft + safeW / 2f, finalLeft + safeW)
    val finalYAnchors = floatArrayOf(finalTop, finalTop + safeH / 2f, finalTop + safeH)

    val guides = buildList {
        val seenKeys = HashSet<String>()
        xTargets.forEach { t ->
            if (finalXAnchors.any { abs(it - t.positionPx) <= 1.5f }) {
                val id = "V_${t.positionPx.roundToInt()}_${t.isCanvasCenter}"
                if (seenKeys.add(id)) {
                    add(ShareAlignGuide(ShareGuideOrientation.VERTICAL, t.positionPx, t.isCanvasCenter))
                }
            }
        }
        yTargets.forEach { t ->
            if (finalYAnchors.any { abs(it - t.positionPx) <= 1.5f }) {
                val id = "H_${t.positionPx.roundToInt()}_${t.isCanvasCenter}"
                if (seenKeys.add(id)) {
                    add(ShareAlignGuide(ShareGuideOrientation.HORIZONTAL, t.positionPx, t.isCanvasCenter))
                }
            }
        }
    }

    val snappedX = if (maxX > 0f) (finalLeft / maxX).coerceIn(0f, 1f) else rawOffset.x.coerceIn(0f, 1f)
    val snappedY = if (maxY > 0f) (finalTop / maxY).coerceIn(0f, 1f) else rawOffset.y.coerceIn(0f, 1f)
    return ShareSnapResult(
        snappedOffset = ShareItemOffset(snappedX, snappedY),
        guides = guides
    )
}

private fun findBestAxisDelta(
    anchors: FloatArray,
    targets: List<SnapAxisTarget>,
    thresholdPx: Float
): Float {
    var bestAbs = Float.MAX_VALUE
    var bestDelta = 0f
    for (anchor in anchors) {
        for (target in targets) {
            val delta = target.positionPx - anchor
            val dAbs = abs(delta)
            // Slightly prefer canvas center over nearby edges on ties
            val adjustedAbs = if (target.isCanvasCenter) dAbs - 0.5f else dAbs
            if (dAbs <= thresholdPx && adjustedAbs < bestAbs) {
                bestAbs = adjustedAbs
                bestDelta = delta
            }
        }
    }
    return bestDelta
}

fun parseHexArgb(raw: String, fallbackAlpha: Float = 1f): Long? {
    val clean = raw.trim().removePrefix("#").uppercase()
    if (clean.isEmpty() || !clean.all { it in '0'..'9' || it in 'A'..'F' }) return null
    val alphaByte = (fallbackAlpha.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255).toLong()
    return when (clean.length) {
        6 -> {
            val rgb = clean.toLongOrNull(16) ?: return null
            (alphaByte shl 24) or rgb
        }
        8 -> clean.toLongOrNull(16)
        else -> null
    }
}

fun formatHexColor(argb: Long, includeAlpha: Boolean = false): String {
    val u = argb and 0xFFFFFFFFL
    val a = ((u ushr 24) and 0xFF).toInt()
    val r = ((u ushr 16) and 0xFF).toInt()
    val g = ((u ushr 8) and 0xFF).toInt()
    val b = (u and 0xFF).toInt()
    fun hex2(v: Int): String = v.toString(16).uppercase().padStart(2, '0')
    return if (includeAlpha && a < 255) {
        "#${hex2(a)}${hex2(r)}${hex2(g)}${hex2(b)}"
    } else {
        "#${hex2(r)}${hex2(g)}${hex2(b)}"
    }
}

fun rgbToHsv(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
    val maxVal = max(r, max(g, b))
    val minVal = min(r, min(g, b))
    val delta = maxVal - minVal
    val hue = when {
        delta == 0f -> 0f
        maxVal == r -> 60f * (((g - b) / delta) % 6f)
        maxVal == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val sat = if (maxVal == 0f) 0f else delta / maxVal
    return Triple(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), maxVal.coerceIn(0f, 1f))
}
