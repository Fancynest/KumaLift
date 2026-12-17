package com.bearbones.kumalift.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bearbones.kumalift.core.util.millisUntilNextLocalMidnight
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
 * Combines root-space origin tracking with spring press compression so buttons/cards can launch
 * origin-based container transforms without duplicating positioning logic.
 */
@Composable
fun rememberKumaOriginTrigger(
    originKey: Any,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    pressScale: Float = 0.92f,
    enabled: Boolean = true,
    onTrigger: () -> Unit
): Pair<Modifier, () -> Unit> {
    val registry = LocalKumaOriginRegistry.current
    val (_, scale) = rememberKumaPressScale(enabled = enabled, targetScale = pressScale)
    val latestBounds = androidx.compose.runtime.remember(originKey) {
        object {
            var rect: androidx.compose.ui.geometry.Rect? = null
        }
    }
    val trackedMod = Modifier
        .kumaScale(scale)
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                val r = coords.boundsInRoot()
                if (r.width > 0f && r.height > 0f) {
                    latestBounds.rect = r
                }
            }
        }
    val wrappedTrigger: () -> Unit = {
        latestBounds.rect?.let { rect ->
            registry.record(originKey, KumaOriginBounds(rect, cornerRadius, tintColor))
        }
        onTrigger()
    }
    return trackedMod to wrappedTrigger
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
    val reducedMotion = LocalKumaReducedMotion.current
    val animatedRotation = animateFloatAsState(
        targetValue = rotationDegrees,
        animationSpec = KumaMotion.spatialSpec(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessMedium
        )
    ).value
    AnimatedContent(
        targetState = imageVector,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(90)) togetherWith fadeOut(tween(80))
            } else {
                (scaleIn(
                    initialScale = 0.78f,
                    animationSpec = KumaMotion.tactilePressSpring()
                ) + fadeIn(tween(130, easing = KumaMotion.EaseOutQuint))) togetherWith
                    (scaleOut(targetScale = 0.78f, animationSpec = tween(90)) + fadeOut(tween(90)))
            }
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
    val reducedMotion = LocalKumaReducedMotion.current
    val isPressed = interactionSource.collectIsPressedAsState().value
    val scale = animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed && enabled) targetScale else 1f,
        animationSpec = KumaMotion.snappySpec()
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
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val (interactionSource, pressScale) = rememberKumaPressScale(
        enabled = onClick != null,
        targetScale = 0.985f
    )
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick
        )
    } else {
        Modifier
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.kumaScale(pressScale) else Modifier)
            .clip(RoundedCornerShape(cornerRadius))
            .then(clickMod)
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
    val reducedMotion = KumaTheme.reducedMotion
    val (interactionSource, pressScale) = rememberKumaPressScale(targetScale = 0.88f)
    val triggerState = remember { KumaCompletionTriggerState(isCompleted) }
    val playCount = triggerState.sync(isCompleted)

    // 48x48 touch target
    Box(
        modifier = modifier
            .size(48.dp)
            .toggleable(
                value = isCompleted,
                role = Role.Checkbox,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = {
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
                .kumaScale(pressScale),
            contentAlignment = Alignment.Center
        ) {
            // Unchecked circular frame stays anchored cleanly underneath for draw-on and 120ms uncheck fade-back.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(KumaColors.SurfaceContainer)
                    .border(
                        width = 1.5.dp,
                        color = KumaColors.BorderDefault,
                        shape = CircleShape
                    )
            )
            AnimatedVisibility(
                visible = isCompleted,
                enter = EnterTransition.None,
                exit = if (reducedMotion) {
                    fadeOut(tween(80))
                } else {
                    scaleOut(
                        targetScale = 0.76f,
                        animationSpec = tween(durationMillis = 160, easing = KumaMotion.EaseOutQuint)
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 160, easing = KumaMotion.EaseOutQuint)
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) {
                KumaLottie(
                    asset = KumaLottieAsset.CHECKMARK,
                    modifier = Modifier.fillMaxSize(),
                    isPlaying = playCount > 0,
                    loop = false,
                    restartKey = playCount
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

@Suppress("UNUSED_PARAMETER")
@Composable
fun KumaLogoMark(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalKumaColors.current.accentFill,
    darkColor: Color = LocalKumaColors.current.canvas
) {
    Canvas(modifier = modifier) {
        val scale = (size.minDimension / 72f) * 0.80f
        val cx = size.width / 2f
        val cy = size.height / 2f
        fun x(v: Float) = cx + (v - 59f) * scale
        fun y(v: Float) = cy + (v - 60f) * scale

        val stemAndKick = Path().apply {
            moveTo(x(30f), y(24f))
            lineTo(x(44f), y(24f))
            lineTo(x(44f), y(60f))
            lineTo(x(88f), y(96f))
            lineTo(x(68f), y(96f))
            lineTo(x(44f), y(76.4f))
            lineTo(x(44f), y(96f))
            lineTo(x(30f), y(96f))
            close()
        }
        drawPath(stemAndKick, color = accentColor)

        val upperBlade = Path().apply {
            moveTo(x(51f), y(50f))
            lineTo(x(70f), y(24f))
            lineTo(x(88f), y(24f))
            lineTo(x(62f), y(59f))
            close()
        }
        drawPath(upperBlade, color = accentColor)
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
    val haptic = LocalHapticFeedback.current
    val (backInteraction, backScale) = rememberKumaPressScale(targetScale = 0.90f)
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
                .kumaScale(backScale)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = backInteraction,
                    indication = LocalIndication.current
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNavigateBack()
                },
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

@OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class
)
@Composable
fun KumaAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = KumaColors.SurfaceContainerLow,
    originKey: Any? = null,
    properties: DialogProperties = DialogProperties()
) {
    androidx.compose.material3.BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
        modifier = modifier
    ) {
        KumaDialogEntrance(originKey = originKey) {
            Surface(
                modifier = Modifier.widthIn(min = 280.dp, max = 560.dp),
                shape = RoundedCornerShape(28.dp),
                color = containerColor,
                border = BorderStroke(1.dp, LocalKumaColors.current.border),
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    title?.invoke()
                    if (text != null) {
                        Box(modifier = Modifier.weight(1f, fill = false)) {
                            text()
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        if (dismissButton != null) {
                            dismissButton()
                        }
                        confirmButton()
                    }
                }
            }
        }
    }
}

/**
 * Custom full-content Dialog wrapper with reversible origin-aware spring enter & exit.
 */
@Composable
fun KumaDialog(
    onDismissRequest: () -> Unit,
    originKey: Any? = null,
    properties: DialogProperties = DialogProperties(),
    content: @Composable (requestClose: () -> Unit) -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        KumaDialogHost(
            onDismiss = onDismissRequest,
            originKey = originKey,
            content = content
        )
    }
}

@Composable
fun KumaDeleteConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    originKey: Any? = null,
    isDestructive: Boolean = true
) {
    val colors = LocalKumaColors.current
    KumaAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KumaColors.SurfaceContainer,
        originKey = originKey,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isDestructive) colors.error else colors.textPrimary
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
                    containerColor = if (isDestructive) colors.error else colors.accentFill,
                    contentColor = if (isDestructive) colors.onError else colors.onAccentFill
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
    val (interactionSource, pressScale) = rememberKumaPressScale(
        enabled = onClick != null,
        targetScale = 0.985f
    )
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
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
                .then(if (onClick != null) Modifier.kumaScale(pressScale) else Modifier)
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
            maxLines = if (label.trim().any { it.isWhitespace() }) 2 else 1,
            minFontSize = 5.sp,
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
                    val (tabInteraction, tabScale) = rememberKumaPressScale(targetScale = 0.96f)
                    val textColor = animateColorAsState(
                        targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                        animationSpec = KumaMotion.effectsSpec(150)
                    ).value
                    val indicatorAlpha = animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = KumaMotion.effectsSpec(150)
                    ).value
                    Column(
                        modifier = Modifier
                            .widthIn(min = 48.dp)
                            .heightIn(min = 48.dp)
                            .kumaScale(tabScale)
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                interactionSource = tabInteraction,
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
                    animationSpec = KumaMotion.spatialSpec()
                ).value
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        labels.forEachIndexed { idx, label ->
                            val isSelected = idx == safeIndex
                            val (tabInteraction, tabScale) = rememberKumaPressScale(targetScale = 0.96f)
                            val textColor = animateColorAsState(
                                targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                                animationSpec = KumaMotion.effectsSpec(150)
                            ).value
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .kumaScale(tabScale)
                                    .selectable(
                                        selected = isSelected,
                                        role = Role.Tab,
                                        interactionSource = tabInteraction,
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
    val haptic = LocalHapticFeedback.current
    val (interactionSource, pressScale) = rememberKumaPressScale(targetScale = 0.94f)
    val trackColor = animateColorAsState(
        targetValue = if (checked) colors.accentFill else Color.Transparent,
        animationSpec = KumaMotion.effectsSpec(160)
    ).value
    val borderColor = animateColorAsState(
        targetValue = if (checked) colors.accentFill else colors.borderStrong,
        animationSpec = KumaMotion.effectsSpec(160)
    ).value
    val thumbColor = animateColorAsState(
        targetValue = if (checked) colors.onAccentFill else colors.textSecondary,
        animationSpec = KumaMotion.effectsSpec(160)
    ).value
    val thumbSize = animateDpAsState(
        targetValue = if (checked) 22.dp else 16.dp,
        animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.86f, stiffness = 560f)
    ).value
    val thumbOffset = animateDpAsState(
        targetValue = if (checked) 22.dp else 5.dp,
        animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.86f, stiffness = 560f)
    ).value

    Box(
        modifier = modifier
            .kumaScale(pressScale)
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 50.dp, height = 30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(trackColor)
                .border(width = 2.dp, color = borderColor, shape = RoundedCornerShape(15.dp)),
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
}

@Composable
fun rememberLiveClockState(): Pair<Instant, TimeZone> {
    var nowInstant by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(Clock.System.now())
    }
    var timeZone by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(TimeZone.currentSystemDefault())
    }

    LifecycleResumeEffect(Unit) {
        nowInstant = Clock.System.now()
        timeZone = TimeZone.currentSystemDefault()
        onPauseOrDispose {}
    }

    LaunchedEffect(nowInstant, timeZone) {
        val waitMs = millisUntilNextLocalMidnight(nowInstant, timeZone)
        delay(waitMs)
        nowInstant = Clock.System.now()
        timeZone = TimeZone.currentSystemDefault()
    }

    return nowInstant to timeZone
}

