package com.bearbones.kumalift.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Applies uniform X/Y layer scale without triggering relayout.
 */
fun Modifier.kumaScale(scale: Float): Modifier = graphicsLayer {
    scaleX = scale
    scaleY = scale
}

/**
 * State-animated vector icon with spring morphing between icons and optional spring rotation.
 */
@Composable
fun KumaAnimatedIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    rotationDegrees: Float = 0f
) {
    val animatedRotation = animateFloatAsState(
        targetValue = rotationDegrees,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    ).value
    AnimatedContent(
        targetState = imageVector,
        transitionSpec = {
            (scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeIn(tween(120))) togetherWith
                (scaleOut(targetScale = 0.72f, animationSpec = tween(90)) + fadeOut(tween(90)))
        }
    ) { icon ->
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier.graphicsLayer { rotationZ = animatedRotation }
        )
    }
}

/**
 * Material 3 Expressive-inspired floating pill toolbar container.
 */
@Composable
fun KumaFloatingToolbar(
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    containerColor: Color = KumaColors.SurfaceDim,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(6.dp),
    content: @Composable RowScope.() -> Unit
) {
    val colors = LocalKumaColors.current
    Surface(
        modifier = modifier,
        shape = PillShape,
        color = containerColor,
        shadowElevation = 10.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor ?: colors.border)
    ) {
        Row(
            modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier).padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = horizontalArrangement,
            content = content
        )
    }
}

/**
 * Returns pressed interaction source and spring-animated scale for tactile UI controls.
 */
@Composable
fun rememberKumaPressScale(
    enabled: Boolean = true,
    targetScale: Float = 0.96f
): Pair<MutableInteractionSource, Float> {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = interactionSource.collectIsPressedAsState().value
    val scale = animateFloatAsState(
        targetValue = if (isPressed && enabled) targetScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    ).value
    return interactionSource to scale
}

@Composable
fun KumaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    val haptic = LocalHapticFeedback.current
    val (interactionSource, pressScale) = rememberKumaPressScale(
        enabled = enabled,
        targetScale = 0.97f
    )
    val buttonBorder = if (colors.isDark || !enabled) Color.Transparent else colors.accentFillBorder
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .kumaScale(pressScale)
            .clip(PillShape)
            .background(if (enabled) colors.accentFill else colors.surfaceBright)
            .border(1.dp, buttonBorder, PillShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = metrics.cardPadding, vertical = 10.dp)
        ) {
            Text(
                text = text,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = if (enabled) colors.onAccentFill else colors.textSubtle,
                    letterSpacing = if (metrics.isUltraCompact) 0.2.sp else 0.5.sp
                )
            )
            if (icon != null) {
                Box(modifier = Modifier.padding(start = 8.dp)) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) colors.onAccentFill else colors.textSubtle,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun KumaCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = KumaColors.SurfaceContainerLow,
    borderColor: Color = KumaColors.BorderDefault,
    cornerRadius: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(cornerRadius)),
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        content()
    }
}

@Composable
fun KumaSetCheckbox(
    isCompleted: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val (interactionSource, pressScale) = rememberKumaPressScale(targetScale = 0.88f)
    val containerColor = animateColorAsState(
        targetValue = if (isCompleted) KumaColors.ElectricLime else KumaColors.SurfaceContainer,
        animationSpec = tween(durationMillis = 180)
    ).value
    val borderColor = animateColorAsState(
        targetValue = if (isCompleted) Color.Transparent else KumaColors.BorderDefault,
        animationSpec = tween(durationMillis = 180)
    ).value
    // 48x48 touch target
    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(
                        if (!isCompleted) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                    )
                    onToggle()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .kumaScale(pressScale)
                .clip(RoundedCornerShape(8.dp))
                .background(containerColor)
                .border(
                    width = if (isCompleted) 0.dp else 1.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = isCompleted,
                enter = scaleIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(120)),
                exit = scaleOut(tween(100)) + fadeOut(tween(100))
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = KumaColors.OnElectricLime,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun KumaBadge(
    text: String,
    modifier: Modifier = Modifier,
    isPr: Boolean = false,
    icon: ImageVector? = null,
    backgroundColor: Color? = null,
    contentColor: Color? = null
) {
    val colors = LocalKumaColors.current
    val bg = backgroundColor ?: if (isPr) colors.accentTint else colors.surfaceVariant
    val border = if (backgroundColor != null) {
        (contentColor ?: colors.textPrimary).copy(alpha = 0.35f)
    } else if (isPr) {
        if (colors.isDark) colors.accentFill else colors.accentFillBorder
    } else colors.border
    val textColor = contentColor ?: if (isPr) {
        if (colors.isDark) colors.accentText else colors.accentTextOnTint
    } else colors.textPrimary

    val metrics = KumaTheme.metrics
    Row(
        modifier = modifier
            .clip(PillShape)
            .background(bg)
            .border(1.dp, border, PillShape)
            .padding(horizontal = if (metrics.isUltraCompact) 8.dp else 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        KumaFitText(
            text = text,
            maxLines = 1,
            minFontSize = 9.sp,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        )
    }
}

@Composable
fun KumaLogoMark(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalKumaColors.current.accentFill,
    darkColor: Color = LocalKumaColors.current.canvas
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 512f
        fun x(v: Float) = v * s
        fun y(v: Float) = (v - 14f) * s

        // Ears outer
        drawCircle(color = accentColor, radius = 44f * s, center = Offset(x(146f), y(110f)))
        drawCircle(color = accentColor, radius = 44f * s, center = Offset(x(366f), y(110f)))
        // Ears inner
        drawCircle(color = darkColor, radius = 16f * s, center = Offset(x(146f), y(110f)))
        drawCircle(color = darkColor, radius = 16f * s, center = Offset(x(366f), y(110f)))

        // Head chamfered
        val headPath = Path().apply {
            moveTo(x(176f), y(118f))
            lineTo(x(336f), y(118f))
            lineTo(x(396f), y(178f))
            lineTo(x(396f), y(290f))
            lineTo(x(336f), y(374f))
            lineTo(x(176f), y(374f))
            lineTo(x(116f), y(290f))
            lineTo(x(116f), y(178f))
            close()
        }
        drawPath(headPath, color = accentColor)

        // Eyes
        val leftEye = Path().apply {
            moveTo(x(172f), y(222f))
            lineTo(x(234f), y(238f))
            lineTo(x(230f), y(258f))
            lineTo(x(174f), y(244f))
            close()
        }
        drawPath(leftEye, color = darkColor)

        val rightEye = Path().apply {
            moveTo(x(340f), y(222f))
            lineTo(x(278f), y(238f))
            lineTo(x(282f), y(258f))
            lineTo(x(338f), y(244f))
            close()
        }
        drawPath(rightEye, color = darkColor)

        // Muzzle
        val muzzlePath = Path().apply {
            addOval(Rect(
                x(256f) - 64f * s,
                y(304f) - 46f * s,
                x(256f) + 64f * s,
                y(304f) + 46f * s
            ))
        }
        drawPath(muzzlePath, color = darkColor)

        // Nose
        val nosePath = Path().apply {
            moveTo(x(232f), y(284f))
            quadraticTo(x(256f), y(272f), x(280f), y(284f))
            quadraticTo(x(272f), y(304f), x(256f), y(308f))
            quadraticTo(x(240f), y(304f), x(232f), y(284f))
            close()
        }
        drawPath(nosePath, color = accentColor)

        // Barbell
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(52f * s, 428f * s),
            size = Size(408f * s, 16f * s),
            cornerRadius = CornerRadius(3f * s, 3f * s)
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(84f * s, 396f * s),
            size = Size(30f * s, 80f * s),
            cornerRadius = CornerRadius(4f * s, 4f * s)
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(120f * s, 412f * s),
            size = Size(18f * s, 48f * s),
            cornerRadius = CornerRadius(3f * s, 3f * s)
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(398f * s, 396f * s),
            size = Size(30f * s, 80f * s),
            cornerRadius = CornerRadius(4f * s, 4f * s)
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(374f * s, 412f * s),
            size = Size(18f * s, 48f * s),
            cornerRadius = CornerRadius(3f * s, 3f * s)
        )
    }
}

/**
 * Isolates horizontal scrolling in child components (e.g. LazyRow filter chips)
 * so that overscrolling or dragging at boundaries does not bubble up to the parent HorizontalPager.
 */
@Composable
fun Modifier.isolateHorizontalScroll(): Modifier {
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Absorb all horizontal overscroll so parent HorizontalPager never receives it
                return Offset(x = available.x, y = 0f)
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {
                // Absorb any leftover horizontal fling velocity
                return Velocity(x = available.x, y = 0f)
            }
        }
    }
    return this.nestedScroll(connection)
}

@OptIn(ExperimentalLayoutApi::class)
fun Modifier.kumaKeyboardAvoidance(
    enableNestedScroll: Boolean = false
): Modifier {
    return this
        .imePadding()
        .then(if (enableNestedScroll) Modifier.imeNestedScroll() else Modifier)
}

@Composable
fun KumaPageTopBar(
    title: String,
    backContentDescription: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium,
    horizontalPadding: androidx.compose.ui.unit.Dp = KumaTheme.metrics.screenHorizontalPadding,
    trailingContent: @Composable RowScope.() -> Unit = {}
) {
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(KumaColors.SurfaceDim)
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding, vertical = if (metrics.isUltraCompact) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onNavigateBack),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(KumaColors.SurfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = backContentDescription,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(if (metrics.isUltraCompact) 8.dp else 12.dp))
        KumaFitText(
            text = title,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            minFontSize = 13.sp,
            style = titleStyle.copy(
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
        )
        trailingContent()
    }
}

@Composable
fun KumaDeleteConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalKumaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KumaColors.SurfaceContainer,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.error
                )
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = colors.textSecondary
                )
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError
                )
            ) {
                Text(
                    text = confirmText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = cancelText,
                    style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary)
                )
            }
        }
    )
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKumaColors.current.textSecondary,
    maxLines: Int = 1
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = KumaTheme.typography.sectionLabel.copy(color = color)
    )
}

@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    color: Color = LocalKumaColors.current.border
) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = color
    )
}

@Composable
fun HairlineRow(
    modifier: Modifier = Modifier,
    minHeight: Dp = 56.dp,
    showDivider: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(vertical = 14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = LocalIndication.current,
            onClick = onClick
        )
    } else {
        Modifier
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .then(clickModifier)
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
        if (showDivider) {
            HairlineDivider()
        }
    }
}

@Composable
fun BigStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    valueStyle: TextStyle = KumaTheme.typography.statNumber30,
    valueColor: Color = LocalKumaColors.current.textPrimary,
    labelColor: Color = LocalKumaColors.current.textSecondary,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start
) {
    val labelAlign = when (horizontalAlignment) {
        Alignment.CenterHorizontally -> TextAlign.Center
        Alignment.End -> TextAlign.End
        else -> TextAlign.Start
    }
    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        KumaFitText(
            text = value,
            trailingText = unit?.takeIf { it.isNotBlank() },
            trailingStyle = KumaTheme.typography.statUnit.copy(color = labelColor),
            textAlign = labelAlign,
            maxLines = 1,
            minFontSize = 11.sp,
            style = valueStyle.copy(color = valueColor)
        )
        KumaFitText(
            text = label.uppercase(),
            modifier = Modifier.fillMaxWidth(),
            textAlign = labelAlign,
            maxLines = 2,
            minFontSize = 8.sp,
            preventMidWordBreak = true,
            style = KumaTheme.typography.sectionLabel.copy(
                color = labelColor,
                letterSpacing = minOf(KumaTheme.metrics.sectionLetterSpacingEm, 0.08f).em
            )
        )
    }
}

@Composable
fun KumaUnderlineTabRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false
) {
    val colors = LocalKumaColors.current
    if (labels.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, labels.lastIndex)

    Column(modifier = modifier.fillMaxWidth()) {
        if (scrollable) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .isolateHorizontalScroll()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                labels.forEachIndexed { idx, label ->
                    val isSelected = idx == safeIndex
                    val textColor = animateColorAsState(
                        targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                        animationSpec = tween(150)
                    ).value
                    val indicatorAlpha = animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = tween(150)
                    ).value
                    Column(
                        modifier = Modifier
                            .widthIn(min = 48.dp)
                            .heightIn(min = 48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = LocalIndication.current
                            ) { onSelect(idx) }
                            .padding(horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = label,
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = textColor
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(colors.accentFill.copy(alpha = indicatorAlpha))
                        )
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val tabWidth = maxWidth / labels.size
                val indicatorX = animateDpAsState(
                    targetValue = tabWidth * safeIndex,
                    animationSpec = KumaMotion.expressiveSpatialSpring()
                ).value
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        labels.forEachIndexed { idx, label ->
                            val isSelected = idx == safeIndex
                            val textColor = animateColorAsState(
                                targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                                animationSpec = tween(150)
                            ).value
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = LocalIndication.current
                                    ) { onSelect(idx) }
                                    .padding(horizontal = 3.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                KumaFitText(
                                    text = label,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 2,
                                    minFontSize = 9.5.sp,
                                    preventMidWordBreak = true,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = textColor
                                    )
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(2.dp)) {
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorX)
                                .width(tabWidth)
                                .height(2.dp)
                                .background(colors.accentFill)
                        )
                    }
                }
            }
        }
        HairlineDivider()
    }
}

@Composable
fun KumaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    val trackColor = animateColorAsState(
        targetValue = if (checked) colors.accentFill else Color.Transparent,
        animationSpec = tween(160)
    ).value
    val borderColor = animateColorAsState(
        targetValue = if (checked) colors.accentFill else colors.borderStrong,
        animationSpec = tween(160)
    ).value
    val thumbColor = animateColorAsState(
        targetValue = if (checked) colors.onAccentFill else colors.textSecondary,
        animationSpec = tween(160)
    ).value
    val thumbSize = animateDpAsState(
        targetValue = if (checked) 22.dp else 16.dp,
        animationSpec = KumaMotion.expressiveSpatialSpring()
    ).value
    val thumbOffset = animateDpAsState(
        targetValue = if (checked) 22.dp else 5.dp,
        animationSpec = KumaMotion.expressiveSpatialSpring()
    ).value

    Box(
        modifier = modifier
            .size(width = 50.dp, height = 30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(trackColor)
            .border(width = 2.dp, color = borderColor, shape = RoundedCornerShape(15.dp))
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(RoundedCornerShape(50))
                .background(thumbColor)
        )
    }
}

