package com.bearbones.kumalift.features.logger

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.bearbones.kumalift.core.designsystem.BarbellVisualTokens
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.domain.model.BarEquipment
import com.bearbones.kumalift.domain.model.GymEquipmentProfile
import com.bearbones.kumalift.domain.model.PlateCount
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private val RemoveEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
private val MountEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private typealias VisualPlate = Pair<Double, BarbellVisualTokens.PlateCylinderPalette>

private data class VisualizerSnapshot(
    val barId: String,
    val plates: List<VisualPlate>,
    val sleeveLen: Float
)

/**
 * High-craft 2D hardware-accelerated barbell, W-camber EZ bar, and loadable dumbbell Canvas
 * with cylindrical 3D gradients, machined flange bushings, animated lockjaw collars, and
 * sequential mount/unmount plate physics.
 */
@Composable
fun BarbellVisualizerCanvas(
    activeBar: BarEquipment,
    platesPerSide: List<PlateCount>,
    isLb: Boolean,
    modifier: Modifier = Modifier,
    rightPlatesPerSide: List<PlateCount>? = null
) {
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current

    val isDbHandle = activeBar.id == GymEquipmentProfile.LOADABLE_DUMBBELL_BAR_ID
    val isEz = !isDbHandle && (
        activeBar.id == "ez" ||
            Regex("""\bez\b""", RegexOption.IGNORE_CASE).containsMatchIn(activeBar.name)
        )
    val isShort = !isDbHandle && (isEz || activeBar.id == "women" || activeBar.weightKg <= 15.0)

    val flatPlates = remember(platesPerSide, isLb) {
        buildList {
            platesPerSide.forEach { pc ->
                val spec = pc.weightKg to BarbellVisualTokens.plateSpec(pc.weightKg, isLb)
                repeat(minOf(pc.countPerSide, 20)) {
                    add(spec)
                }
            }
        }
    }

    val flatRightPlates = remember(rightPlatesPerSide, flatPlates, isLb) {
        if (rightPlatesPerSide == null) flatPlates
        else buildList {
            rightPlatesPerSide.forEach { pc ->
                val spec = pc.weightKg to BarbellVisualTokens.plateSpec(pc.weightKg, isLb)
                repeat(minOf(pc.countPerSide, 20)) {
                    add(spec)
                }
            }
        }
    }

    val gap = 1.4f
    val stackW = flatPlates.sumOf { it.second.width.toDouble() }.toFloat() + max(0, flatPlates.size - 1) * gap
    val lockW = if (flatPlates.isNotEmpty()) (if (isDbHandle) 7.5f else 8.5f) else 0f
    val sleeveTip = if (isDbHandle) 10f else if (isEz) 10f else 14f
    val flangeW = if (isDbHandle) 5f else 7.5f
    val shaftW = when {
        isDbHandle -> 50f
        isEz -> 132f
        isShort -> 82f
        else -> 88f
    }
    val baseMinSleeve = when {
        isDbHandle -> 56f
        isEz -> 68f
        else -> 84f
    }

    var settledSnapshot by remember { mutableStateOf<VisualizerSnapshot?>(null) }
    var transitionPrevPlates by remember { mutableStateOf<List<VisualPlate>>(emptyList()) }
    var transitionPrefixLen by remember { mutableStateOf(flatPlates.size) }
    var transitionAnimate by remember { mutableStateOf(false) }

    val sameBarAsSettled = settledSnapshot?.barId == activeBar.id
    val neededSleeveLen = maxOf(
        baseMinSleeve,
        stackW + if (flatPlates.isNotEmpty()) 4f + lockW + sleeveTip else 0f
    )
    val prevNeededSleeve = if (sameBarAsSettled && transitionAnimate) settledSnapshot?.sleeveLen ?: 0f else 0f
    val currentSleeveLen = maxOf(neededSleeveLen, prevNeededSleeve)

    val animElapsedMs = remember { Animatable(0f) }

    // Synchronize synchronous transition plan when bar or plates change
    val plateWeightsKey = remember(flatPlates) { flatPlates.map { it.first } }
    LaunchedEffect(activeBar.id, plateWeightsKey, reducedMotion) {
        fun commitSettledState() {
            transitionPrevPlates = emptyList()
            transitionPrefixLen = flatPlates.size
            transitionAnimate = false
            settledSnapshot = VisualizerSnapshot(activeBar.id, flatPlates, neededSleeveLen)
        }

        val prev = settledSnapshot
        val sameBar = prev != null && prev.barId == activeBar.id
        val prevList = if (sameBar) prev.plates else emptyList()
        var prefix = 0
        if (sameBar) {
            while (prefix < prevList.size && prefix < flatPlates.size && abs(prevList[prefix].first - flatPlates[prefix].first) < 0.01) {
                prefix++
            }
        }
        val removed = if (sameBar) prevList.drop(prefix) else emptyList()
        val mountedCount = if (sameBar) max(0, flatPlates.size - prefix) else flatPlates.size
        val changed = !sameBar || removed.isNotEmpty() || mountedCount > 0

        if (reducedMotion || prev == null || !changed) {
            animElapsedMs.snapTo(10_000f)
            commitSettledState()
            return@LaunchedEffect
        }

        val prevHadPlates = sameBar && prevList.isNotEmpty()
        val collarPopDur = if (prevHadPlates) 55 else 0
        val removeStep = 42
        val removeDur = 210
        val mountBase = collarPopDur + if (removed.isNotEmpty()) removed.size * removeStep + 35 else 0
        val mountStep = 52
        val mountDur = 255
        val mountEnd = if (mountedCount > 0) mountBase + (mountedCount - 1) * mountStep + mountDur else mountBase
        val collarLockDelay = if (flatPlates.isNotEmpty()) {
            if (mountedCount > 0) mountBase + (mountedCount - 1) * mountStep + 145
            else max(55, mountBase + 10)
        } else 0
        val totalDurationMs = maxOf(
            if (removed.isNotEmpty()) 25 + removed.size * removeStep + removeDur else 0,
            if (prevHadPlates) 140 else 0,
            mountEnd,
            if (flatPlates.isNotEmpty()) collarLockDelay + 215 else 0
        ).coerceAtLeast(180)

        transitionPrevPlates = prevList
        transitionPrefixLen = prefix
        transitionAnimate = true
        try {
            animElapsedMs.snapTo(0f)
            animElapsedMs.animateTo(
                targetValue = totalDurationMs.toFloat(),
                animationSpec = tween(durationMillis = totalDurationMs, easing = LinearEasing)
            )
        } finally {
            commitSettledState()
        }
    }

    val accentColor = colors.accentFill

    Canvas(modifier = modifier.fillMaxSize()) {
        val coreW = currentSleeveLen * 2f + flangeW * 2f + shaftW
        val totalW = maxOf(if (isDbHandle) 228f else 260f, coreW + 16f)
        val logicalH = 100f
        val scale = min(size.width / totalW, size.height / logicalH)
        val offsetX = (size.width - totalW * scale) / 2f
        val offsetY = (size.height - logicalH * scale) / 2f

        val cy = 50f
        val padX = (totalW - coreW) / 2f
        val leftSleeveEndX = padX
        val leftFlangeX = leftSleeveEndX + currentSleeveLen
        val shaftStartX = leftFlangeX + flangeW
        val shaftEndX = shaftStartX + shaftW
        val rightFlangeX = shaftEndX
        val rightSleeveStartX = rightFlangeX + flangeW
        val rightSleeveEndX = rightSleeveStartX + currentSleeveLen
        val midX = (shaftStartX + shaftEndX) / 2f

        val steelBrush = Brush.verticalGradient(
            colorStops = BarbellVisualTokens.SteelStops,
            startY = cy - 7f,
            endY = cy + 7f
        )
        val flangeBrush = Brush.verticalGradient(
            colorStops = BarbellVisualTokens.FlangeStops,
            startY = cy - (if (isDbHandle) 13.5f else 17.5f),
            endY = cy + (if (isDbHandle) 13.5f else 17.5f)
        )
        val collarBrush = Brush.verticalGradient(
            colorStops = BarbellVisualTokens.CollarStops,
            startY = cy - 13f,
            endY = cy + 13f
        )
        val dbGripBrush = Brush.verticalGradient(
            colorStops = BarbellVisualTokens.DumbbellGripStops,
            startY = cy - 5.1f,
            endY = cy + 5.1f
        )
        val brassBrush = Brush.verticalGradient(
            colorStops = BarbellVisualTokens.BrassStops,
            startY = cy - 10.5f,
            endY = cy + 10.5f
        )

        withTransform({
            translate(left = offsetX, top = offsetY)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            // Subtle ambient ground contact shadow
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(BarbellVisualTokens.FloorShadow, Color.Transparent),
                    center = Offset(totalW / 2f, 91f),
                    radius = totalW * 0.42f
                ),
                topLeft = Offset(totalW * 0.08f, 86.5f),
                size = Size(totalW * 0.84f, 9f)
            )

            // Left & Right Chrome Sleeves + End Caps
            val sleeveH = if (isDbHandle) 10.4f else 13.6f
            val endCapW = 4f
            val endCapH = if (isDbHandle) 8.8f else 10.8f

            drawRect(
                brush = steelBrush,
                topLeft = Offset(leftSleeveEndX + 3.5f, cy - sleeveH / 2f),
                size = Size(currentSleeveLen - 3.5f, sleeveH)
            )
            drawSleeveRidges(leftSleeveEndX + 3.5f, currentSleeveLen - 3.5f, cy)
            drawRoundRect(
                brush = flangeBrush,
                topLeft = Offset(leftSleeveEndX, cy - endCapH / 2f),
                size = Size(endCapW, endCapH),
                cornerRadius = CornerRadius(1.4f, 1.4f)
            )
            drawRoundRect(
                color = BarbellVisualTokens.PinSlotDark,
                topLeft = Offset(leftSleeveEndX + 0.8f, cy - 2.2f),
                size = Size(1.4f, 4.4f),
                cornerRadius = CornerRadius(0.5f, 0.5f)
            )

            drawRect(
                brush = steelBrush,
                topLeft = Offset(rightSleeveStartX, cy - sleeveH / 2f),
                size = Size(currentSleeveLen - 3.5f, sleeveH)
            )
            drawSleeveRidges(rightSleeveStartX, currentSleeveLen - 3.5f, cy)
            drawRoundRect(
                brush = flangeBrush,
                topLeft = Offset(rightSleeveEndX - endCapW, cy - endCapH / 2f),
                size = Size(endCapW, endCapH),
                cornerRadius = CornerRadius(1.4f, 1.4f)
            )
            drawRoundRect(
                color = BarbellVisualTokens.PinSlotDark,
                topLeft = Offset(rightSleeveEndX - 2.2f, cy - 2.2f),
                size = Size(1.4f, 4.4f),
                cornerRadius = CornerRadius(0.5f, 0.5f)
            )

            // Center Shaft (Loadable DB Handle, W-Camber EZ Bar, or Straight Barbell)
            when {
                isDbHandle -> {
                    val gripH = 10.2f
                    drawRect(
                        color = BarbellVisualTokens.GripShadow,
                        topLeft = Offset(shaftStartX, cy + gripH / 2f - 0.5f),
                        size = Size(shaftW, 2.4f)
                    )
                    drawRoundRect(
                        brush = dbGripBrush,
                        topLeft = Offset(shaftStartX, cy - gripH / 2f),
                        size = Size(shaftW, gripH),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawLine(
                        color = BarbellVisualTokens.GripHighlight,
                        start = Offset(shaftStartX + 3f, cy - gripH / 2f + 1.6f),
                        end = Offset(shaftEndX - 3f, cy - gripH / 2f + 1.6f),
                        strokeWidth = 0.9f
                    )
                    drawKnurlTicks(shaftStartX + 6f, shaftW - 12f, cy)
                    drawRect(
                        color = accentColor.copy(alpha = 0.88f),
                        topLeft = Offset(shaftStartX + 1.5f, cy - gripH / 2f),
                        size = Size(3f, gripH)
                    )
                    drawRect(
                        color = accentColor.copy(alpha = 0.88f),
                        topLeft = Offset(shaftEndX - 4.5f, cy - gripH / 2f),
                        size = Size(3f, gripH)
                    )
                }

                isEz -> {
                    val pts = listOf(
                        Offset(shaftStartX - 0.8f, cy),
                        Offset(shaftStartX + 14f, cy),
                        Offset(shaftStartX + shaftW * 0.32f, cy - 7.5f),
                        Offset(midX, cy + 6.5f),
                        Offset(shaftStartX + shaftW * 0.68f, cy - 7.5f),
                        Offset(shaftEndX - 14f, cy),
                        Offset(shaftEndX + 0.8f, cy)
                    )
                    val ezPath = buildFilletedPath(pts, filletRadius = 4.2f)

                    // Soft underside shadow along W-camber bends
                    withTransform({ translate(0f, 2.2f) }) {
                        drawPath(
                            path = ezPath,
                            color = BarbellVisualTokens.EzShadow,
                            style = Stroke(width = 7.6f, cap = StrokeCap.Butt, join = StrokeJoin.Round)
                        )
                    }
                    // Multi-layer cylindrical steel reflection along W path
                    drawPath(ezPath, BarbellVisualTokens.EzRimSteel, style = Stroke(7.8f, cap = StrokeCap.Butt, join = StrokeJoin.Round))
                    drawPath(ezPath, BarbellVisualTokens.EzMidSteel, style = Stroke(6.0f, cap = StrokeCap.Butt, join = StrokeJoin.Round))
                    drawPath(ezPath, BarbellVisualTokens.EzSpecularSteel, style = Stroke(3.2f, cap = StrokeCap.Butt, join = StrokeJoin.Round))
                    drawPath(ezPath, BarbellVisualTokens.EzHighlightSteel, style = Stroke(1.3f, cap = StrokeCap.Butt, join = StrokeJoin.Round))

                    // Knurl bands perpendicular to each angled grip arm
                    drawAngledKnurlTicks(pts[1], pts[2])
                    drawAngledKnurlTicks(pts[2], pts[3])
                    drawAngledKnurlTicks(pts[3], pts[4])
                    drawAngledKnurlTicks(pts[4], pts[5])
                }

                else -> {
                    val barH = if (isShort) 7.4f else 8.4f
                    drawRect(
                        color = BarbellVisualTokens.ShaftShadow,
                        topLeft = Offset(shaftStartX, cy + barH / 2f - 0.5f),
                        size = Size(shaftW, 2.4f)
                    )
                    drawRect(
                        brush = steelBrush,
                        topLeft = Offset(shaftStartX, cy - barH / 2f),
                        size = Size(shaftW, barH)
                    )
                    drawLine(
                        color = BarbellVisualTokens.ShaftHighlight,
                        start = Offset(shaftStartX, cy - barH / 2f + 1.3f),
                        end = Offset(shaftEndX, cy - barH / 2f + 1.3f),
                        strokeWidth = 1f
                    )
                    drawKnurlTicks(shaftStartX + 7f, 20f, cy)
                    if (!isShort) drawKnurlTicks(midX - 5f, 10f, cy)
                    drawKnurlTicks(shaftEndX - 27f, 20f, cy)
                }
            }

            // Machined Flange Collars + Brass Bushing Rings
            val flangeH = if (isDbHandle) 27f else 35f
            if (!isDbHandle) {
                drawRoundRect(
                    brush = brassBrush,
                    topLeft = Offset(leftFlangeX - 1.8f, cy - 10.5f),
                    size = Size(2.2f, 21f),
                    cornerRadius = CornerRadius(0.8f, 0.8f)
                )
            }
            drawRoundRect(
                brush = flangeBrush,
                topLeft = Offset(leftFlangeX, cy - flangeH / 2f),
                size = Size(flangeW, flangeH),
                cornerRadius = CornerRadius(1.8f, 1.8f)
            )
            drawLine(
                color = BarbellVisualTokens.FlangeHighlight,
                start = Offset(leftFlangeX + 1.5f, cy - flangeH * 0.42f),
                end = Offset(leftFlangeX + 1.5f, cy + flangeH * 0.42f),
                strokeWidth = 0.8f
            )

            drawRoundRect(
                brush = flangeBrush,
                topLeft = Offset(rightFlangeX, cy - flangeH / 2f),
                size = Size(flangeW, flangeH),
                cornerRadius = CornerRadius(1.8f, 1.8f)
            )
            if (!isDbHandle) {
                drawRoundRect(
                    brush = brassBrush,
                    topLeft = Offset(rightFlangeX + flangeW - 0.4f, cy - 10.5f),
                    size = Size(2.2f, 21f),
                    cornerRadius = CornerRadius(0.8f, 0.8f)
                )
            }
            drawLine(
                color = BarbellVisualTokens.FlangeInnerEdge,
                start = Offset(rightFlangeX + flangeW - 1.5f, cy - flangeH * 0.42f),
                end = Offset(rightFlangeX + flangeW - 1.5f, cy + flangeH * 0.42f),
                strokeWidth = 0.8f
            )

            // Choreography timing constants matching HTML mockup
            val elapsed = animElapsedMs.value
            val prevHadPlates = transitionAnimate && transitionPrevPlates.isNotEmpty()
            val removedCount = if (transitionAnimate) max(0, transitionPrevPlates.size - transitionPrefixLen) else 0
            val mountedCount = if (transitionAnimate) max(0, flatPlates.size - transitionPrefixLen) else 0
            val platesChanged = transitionAnimate && (removedCount > 0 || mountedCount > 0)
            val collarPopMs = if (prevHadPlates && platesChanged) 55f else 0f
            val removeStepDelay = 42f
            val mountBaseDelay = collarPopMs + if (removedCount > 0) removedCount * removeStepDelay + 35f else 0f
            val mountStepDelay = 52f
            val collarLockDelay = if (flatPlates.isNotEmpty()) {
                if (mountedCount > 0) mountBaseDelay + max(0, mountedCount - 1) * mountStepDelay + 145f
                else max(55f, mountBaseDelay + 10f)
            } else 0f

            // 1. Retained & newly mounted plates
            var rx = rightSleeveStartX + 2.2f
            if (flatRightPlates.isNotEmpty()) {
                flatRightPlates.forEachIndexed { idx, plate ->
                    val w = plate.second.width
                    val isNew = transitionAnimate && idx >= transitionPrefixLen
                    val mountOrder = idx - transitionPrefixLen
                    val delay = mountBaseDelay + mountOrder * mountStepDelay
                    val dist = max(26f, rightSleeveEndX - rx - w - 4f)
                    val (dx, sy, alpha) = if (isNew) {
                        computeMountTransform(elapsed, delay, sign = 1f, dist = dist)
                    } else Triple(0f, 1f, 1f)

                    if (alpha > 0.01f) {
                        drawAnimatedPlate(rx, cy, plate, isLeftSide = false, dx = dx, scaleY = sy, alpha = alpha)
                    }
                    rx += w + gap
                }
            }

            if (flatPlates.isNotEmpty()) {
                var lx = leftFlangeX - 2.2f
                flatPlates.forEachIndexed { idx, plate ->
                    val w = plate.second.width
                    lx -= w
                    val isNew = transitionAnimate && idx >= transitionPrefixLen
                    val mountOrder = idx - transitionPrefixLen
                    val delay = mountBaseDelay + mountOrder * mountStepDelay
                    val dist = max(26f, lx - leftSleeveEndX - 4f)
                    val (dx, sy, alpha) = if (isNew) {
                        computeMountTransform(elapsed, delay, sign = -1f, dist = dist)
                    } else Triple(0f, 1f, 1f)

                    if (alpha > 0.01f) {
                        drawAnimatedPlate(lx, cy, plate, isLeftSide = true, dx = dx, scaleY = sy, alpha = alpha)
                    }
                    lx -= gap
                }

                // New Lockjaw / Spinlock Collars snapping onto the outermost plate
                for (isLeft in listOf(false, true)) {
                    val (colDx, colAlpha, camAngle) = if (platesChanged) {
                        computeCollarLockTransform(elapsed, collarLockDelay, sign = if (isLeft) -1f else 1f, dist = 28f)
                    } else Triple(0f, 1f, 0f)
                    if (colAlpha > 0.01f) {
                        val colX = if (isLeft) lx + gap - 0.8f - lockW + colDx else rx + 0.8f + colDx
                        drawLockCollar(colX, cy, isLeft, isDbHandle, lockW, collarBrush, accentColor, camAngle, colAlpha)
                    }
                }
            }

            // 2. Ghost unmount animation for removed plates + popped collar
            if (transitionAnimate && transitionPrevPlates.isNotEmpty() && (removedCount > 0 || (platesChanged && flatPlates.isEmpty()))) {
                var oldRx = rightSleeveStartX + 2.2f
                var oldLx = leftFlangeX - 2.2f
                transitionPrevPlates.forEachIndexed { idx, plate ->
                    val w = plate.second.width
                    oldLx -= w
                    if (idx >= transitionPrefixLen) {
                        val removeOrder = (transitionPrevPlates.size - 1) - idx
                        val delay = 25f + removeOrder * removeStepDelay
                        val rDist = max(24f, rightSleeveEndX - oldRx - w + 4f)
                        val lDist = max(24f, oldLx - leftSleeveEndX + 4f)
                        val (rDx, rSy, rAlpha) = computeRemoveTransform(elapsed, delay, sign = 1f, dist = rDist)
                        val (lDx, lSy, lAlpha) = computeRemoveTransform(elapsed, delay, sign = -1f, dist = lDist)

                        if (rAlpha > 0.01f) {
                            drawAnimatedPlate(oldRx, cy, plate, isLeftSide = false, dx = rDx, scaleY = rSy, alpha = rAlpha)
                        }
                        if (lAlpha > 0.01f) {
                            drawAnimatedPlate(oldLx, cy, plate, isLeftSide = true, dx = lDx, scaleY = lSy, alpha = lAlpha)
                        }
                    }
                    oldRx += w + gap
                    oldLx -= gap
                }

                val oldLockW = if (isDbHandle) 7.5f else 8.5f
                for (isLeft in listOf(false, true)) {
                    val (popDx, popAlpha, popCam) = computeCollarPopTransform(elapsed, sign = if (isLeft) -1f else 1f, dist = 24f)
                    if (popAlpha > 0.01f) {
                        val popX = if (isLeft) oldLx + gap - 0.8f - oldLockW + popDx else oldRx + 0.8f + popDx
                        drawLockCollar(popX, cy, isLeft, isDbHandle, oldLockW, collarBrush, accentColor, popCam, popAlpha)
                    }
                }
            }
        }
    }
}

private fun computeRemoveTransform(elapsed: Float, delay: Float, sign: Float, dist: Float): Triple<Float, Float, Float> {
    if (elapsed <= delay) return Triple(0f, 1f, 1f)
    val raw = ((elapsed - delay) / 210f).coerceIn(0f, 1f)
    val t = RemoveEasing.transform(raw)
    val dx = if (t < 0.55f) {
        val local = t / 0.55f
        sign * dist * 0.65f * local
    } else {
        val local = (t - 0.55f) / 0.45f
        sign * dist * (0.65f + 0.35f * local)
    }
    val sy = 1f - 0.08f * t
    val alpha = if (t < 0.55f) {
        1f - 0.25f * (t / 0.55f)
    } else {
        (0.75f * (1f - (t - 0.55f) / 0.45f)).coerceAtLeast(0f)
    }
    return Triple(dx, sy, alpha)
}

private fun computeMountTransform(elapsed: Float, delay: Float, sign: Float, dist: Float): Triple<Float, Float, Float> {
    if (elapsed <= delay) return Triple(sign * dist, 0.93f, 0f)
    val raw = ((elapsed - delay) / 255f).coerceIn(0f, 1f)
    val t = MountEasing.transform(raw)
    val dx = when {
        t < 0.35f -> {
            val l = t / 0.35f
            sign * dist * (1f - 0.72f * l)
        }
        t < 0.88f -> {
            val l = (t - 0.35f) / 0.53f
            sign * (dist * 0.28f * (1f - l) - 0.8f * l)
        }
        else -> {
            val l = (t - 0.88f) / 0.12f
            sign * -0.8f * (1f - l)
        }
    }
    val sy = when {
        t < 0.35f -> 0.93f + 0.07f * (t / 0.35f)
        t < 0.88f -> 1f + 0.015f * ((t - 0.35f) / 0.53f)
        else -> 1.015f - 0.015f * ((t - 0.88f) / 0.12f)
    }
    val alpha = (t / 0.35f).coerceIn(0f, 1f)
    return Triple(dx, sy, alpha)
}

private fun computeCollarPopTransform(elapsed: Float, sign: Float, dist: Float): Triple<Float, Float, Float> {
    val camT = (elapsed / 70f).coerceIn(0f, 1f)
    val camAngle = sign * 34f * RemoveEasing.transform(camT)
    if (elapsed <= 20f) return Triple(0f, 1f, camAngle)
    val slideT = ((elapsed - 20f) / 120f).coerceIn(0f, 1f)
    val eased = RemoveEasing.transform(slideT)
    return Triple(sign * dist * eased, 1f - eased, camAngle)
}

private fun computeCollarLockTransform(elapsed: Float, delay: Float, sign: Float, dist: Float): Triple<Float, Float, Float> {
    if (elapsed <= delay) return Triple(sign * dist, 0f, sign * 34f)
    val raw = ((elapsed - delay) / 175f).coerceIn(0f, 1f)
    val t = MountEasing.transform(raw)
    val dx = if (t < 0.86f) {
        val l = t / 0.86f
        sign * (dist * (1f - l) - 0.6f * l)
    } else {
        val l = (t - 0.86f) / 0.14f
        sign * -0.6f * (1f - l)
    }
    val alpha = (t * 2f).coerceIn(0f, 1f)
    val camRaw = ((elapsed - (delay + 100f)) / 110f).coerceIn(0f, 1f)
    val camAngle = sign * 34f * (1f - MountEasing.transform(camRaw))
    return Triple(dx, alpha, camAngle)
}

private fun buildFilletedPath(pts: List<Offset>, filletRadius: Float): Path {
    val path = Path()
    if (pts.isEmpty()) return path
    path.moveTo(pts.first().x, pts.first().y)
    for (i in 1 until pts.lastIndex) {
        val prev = pts[i - 1]
        val curr = pts[i]
        val next = pts[i + 1]
        val v1x = curr.x - prev.x
        val v1y = curr.y - prev.y
        val v2x = next.x - curr.x
        val v2y = next.y - curr.y
        val l1 = hypot(v1x, v1y).coerceAtLeast(1f)
        val l2 = hypot(v2x, v2y).coerceAtLeast(1f)
        val r1 = min(filletRadius, l1 * 0.38f)
        val r2 = min(filletRadius, l2 * 0.38f)
        val pInX = curr.x - (v1x / l1) * r1
        val pInY = curr.y - (v1y / l1) * r1
        val pOutX = curr.x + (v2x / l2) * r2
        val pOutY = curr.y + (v2y / l2) * r2
        path.lineTo(pInX, pInY)
        path.quadraticTo(curr.x, curr.y, pOutX, pOutY)
    }
    path.lineTo(pts.last().x, pts.last().y)
    return path
}

private fun DrawScope.drawKnurlTicks(startX: Float, width: Float, cy: Float) {
    var kx = startX
    while (kx < startX + width) {
        drawLine(
            color = BarbellVisualTokens.KnurlTickDark,
            start = Offset(kx, cy - 3.4f),
            end = Offset(kx, cy + 3.4f),
            strokeWidth = 0.85f
        )
        kx += 2.2f
    }
}

private fun DrawScope.drawSleeveRidges(startX: Float, len: Float, cy: Float) {
    var sx = startX + 3f
    while (sx < startX + len - 4f) {
        drawLine(
            color = BarbellVisualTokens.SleeveRidgeDark,
            start = Offset(sx, cy - 6.4f),
            end = Offset(sx, cy + 6.4f),
            strokeWidth = 0.55f
        )
        sx += 3.2f
    }
}

private fun DrawScope.drawAngledKnurlTicks(a: Offset, b: Offset) {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val nx = -uy * 2.9f
    val ny = ux * 2.9f
    var d = len * 0.24f
    while (d <= len * 0.76f) {
        val cx = a.x + ux * d
        val cy = a.y + uy * d
        drawLine(
            color = BarbellVisualTokens.AngledKnurlDark,
            start = Offset(cx - nx, cy - ny),
            end = Offset(cx + nx, cy + ny),
            strokeWidth = 0.65f
        )
        d += 1.9f
    }
}

private fun DrawScope.drawAnimatedPlate(
    x: Float,
    cy: Float,
    plate: VisualPlate,
    isLeftSide: Boolean,
    dx: Float,
    scaleY: Float,
    alpha: Float
) {
    val p = plate.second
    val px = x + dx
    val h = p.height * scaleY
    val y = cy - h / 2f
    val bevel = min(2.6f, p.width * 0.22f)
    val rimInset = max(2.2f, h * 0.08f)
    val shadowX = if (isLeftSide) px - 1.1f else px + p.width - 0.5f

    // Sleeve contact shadow
    drawRect(
        color = BarbellVisualTokens.BlackShadow.copy(alpha = 0.28f * alpha),
        topLeft = Offset(shadowX, y + 3f),
        size = Size(1.6f, max(4f, h - 6f))
    )

    // 3D cylindrical plate body gradient
    val plateBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to p.shadeColor.copy(alpha = alpha),
            0.12f to p.baseColor.copy(alpha = alpha),
            0.28f to p.highlightColor.copy(alpha = alpha),
            0.46f to p.baseColor.copy(alpha = alpha),
            0.84f to p.baseColor.copy(alpha = alpha),
            1.00f to p.shadeColor.copy(alpha = alpha)
        ),
        startY = y,
        endY = y + h
    )
    drawRoundRect(
        brush = plateBrush,
        topLeft = Offset(px, y),
        size = Size(p.width, h),
        cornerRadius = CornerRadius(bevel, bevel)
    )
    drawRoundRect(
        color = p.shadeColor.copy(alpha = alpha),
        topLeft = Offset(px, y),
        size = Size(p.width, h),
        cornerRadius = CornerRadius(bevel, bevel),
        style = Stroke(width = 0.75f)
    )

    // Top chamfer specular sheen
    drawRoundRect(
        color = Color.White.copy(alpha = 0.34f * alpha),
        topLeft = Offset(px + 0.8f, y + 1f),
        size = Size(max(1f, p.width - 1.6f), 1.4f),
        cornerRadius = CornerRadius(0.6f, 0.6f)
    )

    // Molded bumper rim groove lines on tall plates
    if (h >= 42f) {
        drawLine(
            color = p.shadeColor.copy(alpha = 0.45f * alpha),
            start = Offset(px + 0.6f, y + rimInset),
            end = Offset(px + p.width - 0.6f, y + rimInset),
            strokeWidth = 0.7f
        )
        drawLine(
            color = p.shadeColor.copy(alpha = 0.45f * alpha),
            start = Offset(px + 0.6f, y + h - rimInset),
            end = Offset(px + p.width - 0.6f, y + h - rimInset),
            strokeWidth = 0.7f
        )
    }

    // Center hub stripe where plate meets chrome sleeve
    drawRect(
        color = BarbellVisualTokens.HubOverlayDark.copy(alpha = 0.14f * alpha),
        topLeft = Offset(px, cy - 6.8f),
        size = Size(p.width, 13.6f)
    )
}

private fun DrawScope.drawLockCollar(
    x: Float,
    cy: Float,
    isLeft: Boolean,
    isDbHandle: Boolean,
    wCollar: Float,
    collarBrush: Brush,
    camColor: Color,
    camAngleDeg: Float,
    alpha: Float
) {
    val lh = if (isDbHandle) 21f else 26f
    val ly = cy - lh / 2f
    val bodyCorner = if (isDbHandle) 2f else 2.2f
    val strokeW = if (isDbHandle) 0.75f else 0.8f
    val insetX = if (isDbHandle) 1.2f else 1.6f
    val insetY = if (isDbHandle) 3.5f else 3f
    val bandColor = if (isDbHandle) {
        BarbellVisualTokens.CollarRecessSlate.copy(alpha = alpha)
    } else {
        BarbellVisualTokens.CollarBandSlate.copy(alpha = 0.75f * alpha)
    }

    drawRoundRect(
        brush = collarBrush,
        topLeft = Offset(x, ly),
        size = Size(wCollar, lh),
        cornerRadius = CornerRadius(bodyCorner, bodyCorner),
        alpha = alpha
    )
    drawRoundRect(
        color = BarbellVisualTokens.CollarStrokeDark.copy(alpha = alpha),
        topLeft = Offset(x, ly),
        size = Size(wCollar, lh),
        cornerRadius = CornerRadius(bodyCorner, bodyCorner),
        style = Stroke(strokeW)
    )
    drawRoundRect(
        color = bandColor,
        topLeft = Offset(x + insetX, ly + insetY),
        size = Size(wCollar - insetX * 2f, lh - insetY * 2f),
        cornerRadius = CornerRadius(1f, 1f)
    )

    if (isDbHandle) {
        val camPivot = Offset(x + (if (isLeft) 1f else wCollar - 1f), cy)
        withTransform({ rotate(camAngleDeg, pivot = camPivot) }) {
            drawRoundRect(
                color = camColor.copy(alpha = alpha),
                topLeft = Offset(x + (if (isLeft) 0f else wCollar - 2f), cy - 4f),
                size = Size(2f, 8f),
                cornerRadius = CornerRadius(0.6f, 0.6f)
            )
        }
        return
    }

    // Hinged Lockjaw Lever Cam Tab
    val camX = if (isLeft) x + 2.2f else x + 1.8f
    val camPath = Path().apply {
        moveTo(camX, ly)
        lineTo(camX + 4.5f, ly)
        lineTo(camX + if (isLeft) 3.5f else 5.5f, ly - 4.5f)
        lineTo(camX + if (isLeft) -1f else 1f, ly - 4.5f)
        close()
    }
    withTransform({ rotate(camAngleDeg, pivot = Offset(camX + 2.25f, ly)) }) {
        drawPath(camPath, color = camColor.copy(alpha = alpha))
        drawPath(camPath, color = BarbellVisualTokens.CamStrokeDark.copy(alpha = alpha), style = Stroke(0.6f))
    }

    drawLine(
        color = BarbellVisualTokens.CollarSeamLight.copy(alpha = alpha),
        start = Offset(x, cy - 4f),
        end = Offset(x + wCollar, cy - 4f),
        strokeWidth = 0.6f
    )
}
