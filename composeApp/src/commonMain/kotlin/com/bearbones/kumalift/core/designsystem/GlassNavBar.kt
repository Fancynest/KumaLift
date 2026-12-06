package com.bearbones.kumalift.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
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
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    val glass = remember(colors) { colors.toGlassPalette() }
    val haptic = LocalHapticFeedback.current
    val selectedIdx = items.indexOfFirst { it.isSelected }.coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (hasActiveWorkout) {
            val infiniteTransition = rememberInfiniteTransition()
            val dotAlpha by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 0.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
            val (activeInteraction, activeScale) = rememberKumaPressScale(targetScale = 0.97f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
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
                    .padding(horizontal = 18.dp),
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
                    Text(
                        text = activeWorkoutText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = KumaTheme.typography.sectionLabel.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.08.em,
                            color = colors.onAccentFill
                        )
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = resumeText,
                        maxLines = 1,
                        softWrap = false,
                        style = KumaTheme.typography.sectionLabel.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.08.em,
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

        // Floating liquid-glass bottom navigation pill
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
                        // Outer perimeter border 1dp
                        drawRoundRect(
                            color = glass.border,
                            topLeft = Offset(borderStrokePx * 0.5f, borderStrokePx * 0.5f),
                            size = pillSize,
                            cornerRadius = pillRadius,
                            style = Stroke(width = borderStrokePx)
                        )
                        // Top specular highlight 1.5dp fading vertically along full pill rim so no line crosses center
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
                        // Subtle bottom highlight fading vertically near bottom rim only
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
                // Layer 1: Backdrop blur (Haze 22dp) + AGSL edge refraction / saturation (isolated from foreground)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .liquidGlassBackdropEffect(cornerRadius = 38.dp, saturationBoost = 1.35f)
                        .hazeEffect(
                            state = hazeState,
                            style = HazeStyle(
                                backgroundColor = glass.hazeBackground,
                                tints = listOf(
                                    HazeTint(glass.baseVeil),
                                    HazeTint(glass.tintFill)
                                ),
                                blurRadius = 22.dp,
                                noiseFactor = 0.04f,
                                fallbackTint = HazeTint(glass.fallbackScrim)
                            )
                        ) {
                            blurEnabled = HazeDefaults.blurEnabled()
                        }
                )

                // Layer 2: Active spring-sliding pill + 5 nav destinations
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp)
                ) {
                    val slotWidth = if (items.isNotEmpty()) maxWidth / items.size else 0.dp
                    val indicatorOffset by animateDpAsState(
                        targetValue = slotWidth * selectedIdx,
                        animationSpec = KumaMotion.expressiveSpatialSpring()
                    )

                    if (items.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(slotWidth)
                                .height(56.dp)
                                .clip(GlassActivePillShape)
                                .background(glass.activePillBg)
                                .border(
                                    width = 0.75.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            glass.activePillHighlight,
                                            Color.Transparent
                                        )
                                    ),
                                    shape = GlassActivePillShape
                                )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEach { dest ->
                            val (interactionSource, pressScale) = rememberKumaPressScale(targetScale = 0.93f)
                            val iconScale by animateFloatAsState(
                                targetValue = if (dest.isSelected) 1.08f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                            val iconTint by animateColorAsState(
                                targetValue = if (dest.isSelected) glass.activeIconTint else colors.textPreview,
                                animationSpec = tween(160)
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (dest.isSelected) colors.textPrimary else colors.textPreview,
                                animationSpec = tween(160)
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .kumaScale(pressScale)
                                    .clip(GlassActivePillShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = LocalIndication.current
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        dest.onClick()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                            ) {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = dest.label,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .kumaScale(iconScale)
                                )
                                Text(
                                    text = dest.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = KumaTheme.typography.navLabel.copy(
                                        fontWeight = if (dest.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = textColor
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
