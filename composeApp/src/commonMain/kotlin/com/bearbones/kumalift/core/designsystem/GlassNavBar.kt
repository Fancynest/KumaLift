package com.bearbones.kumalift.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import com.bearbones.kumalift.core.designsystem.KumaOriginKeys
import com.bearbones.kumalift.core.designsystem.kumaOriginSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

val LocalKumaBottomNavClearance = compositionLocalOf { 0.dp }

/**
 * Returns the bottom scroll clearance required so the last item scrolls cleanly above the floating
 * [GlassNavBar] (including its active-workout pill when visible) or the system navigation bar on
 * edge-to-edge overlay screens.
 */
@Composable
fun rememberKumaBottomScrollClearance(extraPadding: Dp = 16.dp): Dp {
    val navBarClearance = LocalKumaBottomNavClearance.current
    val systemNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return maxOf(navBarClearance, systemNavBottom) + extraPadding
}

data class GlassNavDestination(
    val icon: ImageVector,
    val label: String,
    val isSelected: Boolean,
    val onClick: () -> Unit
)

@Composable
fun GlassNavBar(
    items: List<GlassNavDestination>,
    hazeState: HazeState,
    hasActiveWorkout: Boolean,
    activeWorkoutText: String,
    resumeText: String,
    onActiveLoggerClick: () -> Unit,
    modifier: Modifier = Modifier,
    externalScrollProgress: Float? = null,
    onDragSlotChanged: ((Float?) -> Unit)? = null
) {
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    val reducedMotion = LocalKumaReducedMotion.current
    val glass = remember(colors) { colors.toGlassPalette() }
    val renderTier = remember { currentGlassRenderTier() }
    val baseVeilAlpha = remember(renderTier, colors.isDark) {
        resolveGlassBackdropVeilAlpha(renderTier, colors.isDark)
    }
    val haptic = LocalHapticFeedback.current
    val lightDir by rememberLiquidGlassLightDirection()
    val selectedIdx = items.indexOfFirst { it.isSelected }.coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = metrics.navBarOuterHorizontalPadding,
                end = metrics.navBarOuterHorizontalPadding,
                bottom = if (metrics.isUltraCompact) 12.dp else 16.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (hasActiveWorkout) {
            val dotAlpha = if (reducedMotion) {
                1f
            } else {
                val infiniteTransition = rememberInfiniteTransition()
                infiniteTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0.25f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                ).value
            }
            val (activeInteraction, activeScale) = rememberKumaPressScale(targetScale = 0.97f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .kumaOriginSource(
                        originKey = KumaOriginKeys.ACTIVE_LOGGER,
                        cornerRadius = 28.dp,
                        tintColor = colors.accentFill
                    )
                    .kumaScale(activeScale)
                    .clip(PillShape)
                    .background(colors.accentFill)
                    .clickable(
                        interactionSource = activeInteraction,
                        indication = LocalIndication.current
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onActiveLoggerClick()
                    }
                    .padding(horizontal = if (metrics.isUltraCompact) 14.dp else 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(colors.onAccentFill)
                    )
                    KumaFitText(
                        text = activeWorkoutText,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        minFontSize = 9.sp,
                        style = KumaTheme.typography.sectionLabel.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.06.em,
                            color = colors.onAccentFill
                        )
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KumaFitText(
                        text = resumeText,
                        maxLines = 1,
                        minFontSize = 9.sp,
                        style = KumaTheme.typography.sectionLabel.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.06.em,
                            color = colors.onAccentFill
                        )
                    )
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = colors.onAccentFill,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Floating liquid-glass bottom navigation pill + unclipped magnifying lens droplet
        val density = LocalDensity.current
        val backdropLayer = rememberGraphicsLayer()
        val accentTabsLayer = rememberGraphicsLayer()
        val currentItems by rememberUpdatedState(items)
        val currentSelectedIdx by rememberUpdatedState(selectedIdx)
        val currentOnDragSlotChanged by rememberUpdatedState(onDragSlotChanged)
        var isPointerDown by remember { mutableStateOf(false) }
        var isDragging by remember { mutableStateOf(false) }
        var dragSlotFloat by remember { mutableStateOf<Float?>(null) }
        var rowWidthPx by remember { mutableIntStateOf(0) }
        var rowHeightPx by remember { mutableIntStateOf(0) }

        val externalOrDragSlot = dragSlotFloat ?: externalScrollProgress
        val targetSlot = externalOrDragSlot ?: selectedIdx.toFloat()
        val isGestureDriven = dragSlotFloat != null || externalScrollProgress != null
        val animatedSlot by animateFloatAsState(
            targetValue = targetSlot,
            animationSpec = if (isGestureDriven || reducedMotion) {
                snap()
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                    visibilityThreshold = 0.001f
                )
            }
        )
        val currentAnimatedSlot by rememberUpdatedState(animatedSlot)
        val travelDelta = abs(animatedSlot - targetSlot)
        val isExternalMoving = externalScrollProgress != null && abs(externalScrollProgress - selectedIdx.toFloat()) > 0.02f
        val motionTarget = if (!reducedMotion && (isPointerDown || isDragging || isExternalMoving || travelDelta > 0.04f)) 1f else 0f
        val motionProgress by animateFloatAsState(
            targetValue = motionTarget,
            animationSpec = if (reducedMotion) {
                snap()
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 320f,
                    visibilityThreshold = 0.002f
                )
            }
        )
        val travelStretch by animateFloatAsState(
            targetValue = if (reducedMotion) 0f else (travelDelta * 0.14f).coerceIn(0f, 0.10f),
            animationSpec = if (reducedMotion) {
                snap()
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 320f,
                    visibilityThreshold = 0.002f
                )
            }
        )

        val hasMeasuredRow = items.isNotEmpty() && rowWidthPx > 0
        val padPx = with(density) { 6.dp.toPx() }
        val baseTabHeightPx = if (rowHeightPx > 0) rowHeightPx.toFloat() else with(density) { 56.dp.toPx() }
        val slotWidthPx = if (items.isNotEmpty()) rowWidthPx.toFloat() / items.size else 0f
        val (widthSwell, heightSwell) = resolveGlassDropletSwellScale(renderTier, motionProgress, travelStretch)
        val snappedWidthPx = (slotWidthPx * widthSwell).roundToInt().coerceAtLeast(1)
        val snappedHeightPx = (baseTabHeightPx * heightSwell).roundToInt().coerceAtLeast(1)
        val centerX = padPx + (animatedSlot + 0.5f) * slotWidthPx
        val centerY = padPx + baseTabHeightPx * 0.5f
        val snappedLeftPx = (centerX - snappedWidthPx * 0.5f).roundToInt()
        val snappedTopPx = (centerY - snappedHeightPx * 0.5f).roundToInt()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .softGlassShadow(
                    cornerRadius = 38.dp,
                    shadowColor = glass.outerShadow,
                    blurRadius = 36.dp,
                    offsetY = 14.dp
                )
        ) {
            // Clipped outer glass pill bar (frosted backdrop + neutral tabs)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GlassNavShape)
                    .drawWithContent {
                        drawContent()
                        val cornerPx = 38.dp.toPx()
                        val borderStrokePx = 1.dp.toPx()
                        val topStrokePx = 1.5.dp.toPx()
                        val pillSize = androidx.compose.ui.geometry.Size(
                            width = (size.width - borderStrokePx).coerceAtLeast(1f),
                            height = (size.height - borderStrokePx).coerceAtLeast(1f)
                        )
                        val pillRadius = CornerRadius(
                            (cornerPx - borderStrokePx * 0.5f).coerceAtLeast(0f),
                            (cornerPx - borderStrokePx * 0.5f).coerceAtLeast(0f)
                        )
                        drawRoundRect(
                            color = glass.border,
                            topLeft = Offset(borderStrokePx * 0.5f, borderStrokePx * 0.5f),
                            size = pillSize,
                            cornerRadius = pillRadius,
                            style = Stroke(width = borderStrokePx)
                        )
                        val topBrush = Brush.verticalGradient(
                            0.0f to glass.topHighlight,
                            0.26f to Color.Transparent,
                            startY = 0f,
                            endY = size.height
                        )
                        drawRoundRect(
                            brush = topBrush,
                            topLeft = Offset(topStrokePx * 0.5f, topStrokePx * 0.5f),
                            size = androidx.compose.ui.geometry.Size(
                                width = (size.width - topStrokePx).coerceAtLeast(1f),
                                height = (size.height - topStrokePx).coerceAtLeast(1f)
                            ),
                            cornerRadius = CornerRadius(
                                (cornerPx - topStrokePx * 0.5f).coerceAtLeast(0f),
                                (cornerPx - topStrokePx * 0.5f).coerceAtLeast(0f)
                            ),
                            style = Stroke(width = topStrokePx)
                        )
                        val bottomBrush = Brush.verticalGradient(
                            0.74f to Color.Transparent,
                            1.0f to glass.bottomHighlight,
                            startY = 0f,
                            endY = size.height
                        )
                        drawRoundRect(
                            brush = bottomBrush,
                            topLeft = Offset(borderStrokePx * 0.5f, borderStrokePx * 0.5f),
                            size = pillSize,
                            cornerRadius = pillRadius,
                            style = Stroke(width = borderStrokePx)
                        )
                    }
            ) {
                // Layer 1: Single-pass Haze backdrop clipped to capsule and captured into backdropLayer
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .liquidGlassBackdropEffect(
                            cornerRadius = 38.dp,
                            saturationBoost = 1.44f,
                            lightOffsetX = lightDir.x,
                            lightOffsetY = lightDir.y,
                            centerZoom = 0.02f
                        )
                        .drawWithContent {
                            backdropLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(backdropLayer)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(GlassNavShape)
                            .hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = glass.hazeBackground,
                                    tints = listOf(
                                        HazeTint(glass.baseVeil.copy(alpha = maxOf(glass.baseVeil.alpha, baseVeilAlpha))),
                                        HazeTint(glass.tintFill)
                                    ),
                                    blurRadius = 13.dp,
                                    noiseFactor = 0.025f,
                                    fallbackTint = HazeTint(glass.fallbackScrim)
                                )
                            ) {
                                blurEnabled = HazeDefaults.blurEnabled()
                            }
                    )
                }

                // Hidden accent-colored copy in full outer-pill coordinates so Layer 3 aligns 1:1 with Layer 1
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clearAndSetSemantics {}
                        .drawWithContent {
                            accentTabsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                        }
                        .padding(6.dp)
                ) {
                    GlassNavTabRow(
                        items = items,
                        iconColor = glass.activeIconTint,
                        labelColor = glass.activeIconTint,
                        labelFontWeight = FontWeight.SemiBold,
                        interactive = false,
                        onTabActivated = {}
                    )
                }

                // Layer 2: Base neutral tabs with the active droplet capsule punched out via DstOut
                // so white base labels/icons never double-expose underneath the translucent lens.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            if (hasMeasuredRow) {
                                val r = (snappedHeightPx * 0.5f).coerceAtLeast(1f)
                                drawRoundRect(
                                    color = Color.Black,
                                    topLeft = Offset(snappedLeftPx.toFloat(), snappedTopPx.toFloat()),
                                    size = Size(snappedWidthPx.toFloat(), snappedHeightPx.toFloat()),
                                    cornerRadius = CornerRadius(r, r),
                                    blendMode = BlendMode.DstOut
                                )
                            }
                        }
                        .padding(6.dp)
                        .onSizeChanged {
                            rowWidthPx = it.width
                            rowHeightPx = it.height
                        }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    isPointerDown = event.changes.any { it.pressed }
                                }
                            }
                        }
                        .pointerInput(items.size) {
                            if (items.size <= 1) return@pointerInput
                            var dragOffsetX = 0f
                            var lastHoveredIdx = currentSelectedIdx
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    val slotPx = size.width.toFloat() / currentItems.size.coerceAtLeast(1)
                                    if (slotPx <= 0f) return@detectHorizontalDragGestures
                                    isDragging = true
                                    val activeSlot = currentAnimatedSlot.coerceIn(0f, (currentItems.size - 1).toFloat())
                                    val activeSlotCenterPx = (activeSlot + 0.5f) * slotPx
                                    dragOffsetX = if (abs(startOffset.x - activeSlotCenterPx) <= slotPx * 0.75f) {
                                        activeSlot * slotPx
                                    } else {
                                        (startOffset.x - slotPx * 0.5f)
                                            .coerceIn(0f, (currentItems.size - 1) * slotPx)
                                    }
                                    val startSlot = dragOffsetX / slotPx
                                    dragSlotFloat = startSlot
                                    currentOnDragSlotChanged?.invoke(startSlot)
                                    val startIdx = startSlot.roundToInt().coerceIn(0, currentItems.lastIndex)
                                    lastHoveredIdx = startIdx
                                    if (startIdx != currentSelectedIdx) {
                                        currentItems[startIdx].onClick()
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    val slotPx = size.width.toFloat() / currentItems.size.coerceAtLeast(1)
                                    if (slotPx <= 0f) return@detectHorizontalDragGestures
                                    change.consume()
                                    dragOffsetX = (dragOffsetX + dragAmount)
                                        .coerceIn(0f, (currentItems.size - 1) * slotPx)
                                    val nextSlot = dragOffsetX / slotPx
                                    dragSlotFloat = nextSlot
                                    currentOnDragSlotChanged?.invoke(nextSlot)
                                    val hoveredIdx = nextSlot.roundToInt().coerceIn(0, currentItems.size - 1)
                                    if (hoveredIdx != lastHoveredIdx) {
                                        lastHoveredIdx = hoveredIdx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentItems[hoveredIdx].onClick()
                                    }
                                },
                                onDragEnd = {
                                    isDragging = false
                                    dragSlotFloat = null
                                    currentOnDragSlotChanged?.invoke(null)
                                },
                                onDragCancel = {
                                    isDragging = false
                                    dragSlotFloat = null
                                    currentOnDragSlotChanged?.invoke(null)
                                }
                            )
                        }
                ) {
                    GlassNavTabRow(
                        items = items,
                        iconColor = colors.textPreview,
                        labelColor = colors.textPreview,
                        labelFontWeight = FontWeight.SemiBold,
                        interactive = true,
                        onTabActivated = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }
            }

            // Layer 3: Swelling optical liquid-glass droplet lens over the active/sliding tab
            if (hasMeasuredRow) {
                val dropletGlazeAlpha = resolveGlassDropletFillAlpha(renderTier, colors.isDark, motionProgress)
                val dropletGlaze = Color.White.copy(alpha = dropletGlazeAlpha)
                val protrudingVeil = if (colors.isDark) {
                    Color.Black.copy(alpha = 0.12f * motionProgress)
                } else {
                    Color.White.copy(alpha = 0.22f * motionProgress)
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(snappedLeftPx, snappedTopPx) }
                        .width(with(density) { snappedWidthPx.toDp() })
                        .height(with(density) { snappedHeightPx.toDp() })
                        .softGlassShadow(
                            cornerRadius = 38.dp,
                            shadowColor = glass.outerShadow.copy(
                                alpha = (glass.outerShadow.alpha * (0.22f + 0.50f * motionProgress)).coerceIn(0f, 1f)
                            ),
                            blurRadius = (8f + 12f * motionProgress).dp,
                            offsetY = (3f + 5f * motionProgress).dp
                        )
                        .clip(GlassActivePillShape)
                        .drawWithContent {
                            drawContent()
                            val strokePx = 1.dp.toPx()
                            val w = size.width
                            val h = size.height
                            val radiusPx = (h * 0.5f).coerceAtLeast(1f)
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to glass.activePillHighlight,
                                    0.45f to glass.border.copy(alpha = glass.border.alpha * 0.45f),
                                    1.0f to glass.bottomHighlight.copy(alpha = (glass.bottomHighlight.alpha + 0.18f * motionProgress).coerceIn(0f, 1f))
                                ),
                                topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                                size = Size(
                                    (w - strokePx).coerceAtLeast(1f),
                                    (h - strokePx).coerceAtLeast(1f)
                                ),
                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                                style = Stroke(width = strokePx)
                            )
                        }
                        .liquidGlassBackdropEffect(
                            cornerRadius = 38.dp,
                            saturationBoost = 1.32f + 0.22f * motionProgress,
                            refractionHeight = (5f + 8f * motionProgress).dp,
                            refractionAmount = (2f + 10f * motionProgress).dp,
                            dispersion = 0.03f + 0.14f * motionProgress,
                            specularStrength = 0.18f + 0.26f * motionProgress,
                            lightOffsetX = lightDir.x,
                            lightOffsetY = lightDir.y,
                            centerZoom = 0.0f + 0.09f * motionProgress
                        )
                        .then(
                            if (shouldApplyLayer3ExtraHaze(renderTier)) {
                                Modifier.hazeEffect(
                                    state = hazeState,
                                    style = HazeStyle(
                                        backgroundColor = Color.Transparent,
                                        tints = listOf(HazeTint(protrudingVeil)),
                                        blurRadius = 2.dp,
                                        noiseFactor = 0f,
                                        fallbackTint = HazeTint(protrudingVeil)
                                    )
                                ) {
                                    blurEnabled = HazeDefaults.blurEnabled()
                                }
                            } else {
                                Modifier
                            }
                        )
                        .drawWithContent {
                            translate(left = -snappedLeftPx.toFloat(), top = -snappedTopPx.toFloat()) {
                                drawLayer(backdropLayer)
                            }
                            drawRect(color = dropletGlaze)
                            translate(left = -snappedLeftPx.toFloat(), top = -snappedTopPx.toFloat()) {
                                drawLayer(accentTabsLayer)
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun GlassNavTabRow(
    items: List<GlassNavDestination>,
    iconColor: Color,
    labelColor: Color,
    labelFontWeight: FontWeight,
    interactive: Boolean,
    onTabActivated: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { dest ->
            val interactionSource = remember { MutableInteractionSource() }
            val reducedMotion = LocalKumaReducedMotion.current
            val iconScale by animateFloatAsState(
                targetValue = if (!reducedMotion && dest.isSelected) 1.04f else 1f,
                animationSpec = if (reducedMotion) {
                    snap()
                } else {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                        visibilityThreshold = 0.001f
                    )
                }
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (interactive) {
                            Modifier.selectable(
                                selected = dest.isSelected,
                                role = Role.Tab,
                                interactionSource = interactionSource,
                                indication = LocalIndication.current
                            ) {
                                onTabActivated()
                                dest.onClick()
                            }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 1.5.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
            ) {
                Icon(
                    imageVector = dest.icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier
                        .size(22.dp)
                        .kumaScale(iconScale)
                )
                KumaFitText(
                    text = dest.label,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    minFontSize = 6.5.sp,
                    style = KumaTheme.typography.navLabel.copy(
                        fontWeight = labelFontWeight,
                        color = labelColor
                    )
                )
            }
        }
    }
}

internal fun resolveGlassBackdropVeilAlpha(tier: GlassRenderTier, isDark: Boolean): Float = when (tier) {
    GlassRenderTier.AGSL_REFRACTION_AND_BLUR -> if (isDark) 0.34f else 0.36f
    GlassRenderTier.ANDROID_RENDEREFFECT_SATURATION -> if (isDark) 0.62f else 0.72f
    GlassRenderTier.SCRIM_HIGHLIGHT_FALLBACK -> if (isDark) 0.78f else 0.84f
}

internal fun resolveGlassDropletFillAlpha(
    tier: GlassRenderTier,
    isDark: Boolean,
    motionProgress: Float
): Float = when (tier) {
    GlassRenderTier.AGSL_REFRACTION_AND_BLUR -> if (isDark) {
        0.08f + 0.08f * motionProgress
    } else {
        0.28f + 0.14f * motionProgress
    }
    else -> if (isDark) {
        0.13f + 0.05f * motionProgress
    } else {
        0.58f + 0.12f * motionProgress
    }
}

internal fun resolveGlassDropletSwellScale(
    tier: GlassRenderTier,
    motionProgress: Float,
    travelStretch: Float
): Pair<Float, Float> = if (tier == GlassRenderTier.AGSL_REFRACTION_AND_BLUR) {
    (1.02f + 0.22f * motionProgress + travelStretch) to (1.0f + 0.20f * motionProgress)
} else {
    (1.02f + 0.08f * motionProgress + travelStretch * 0.5f) to (1.0f + 0.04f * motionProgress)
}

internal fun shouldApplyLayer3ExtraHaze(tier: GlassRenderTier): Boolean =
    tier == GlassRenderTier.AGSL_REFRACTION_AND_BLUR
