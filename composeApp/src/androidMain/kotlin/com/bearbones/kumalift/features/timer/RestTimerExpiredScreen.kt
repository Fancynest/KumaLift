package com.bearbones.kumalift.features.timer

import android.graphics.Path as AndroidPath
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.bearbones.kumalift.core.designsystem.RestTimerMintColors
import com.bearbones.kumalift.core.localization.IdStrings
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.timer.formatOvertime
import com.bearbones.kumalift.core.timer.formatTimerPreset
import kotlinx.coroutines.android.awaitFrame
import kotlin.math.PI
import kotlin.math.cos

private val RestTimerExpiredColorScheme = darkColorScheme(
    primary = RestTimerMintColors.Primary,
    onPrimary = RestTimerMintColors.OnPrimary,
    secondaryContainer = RestTimerMintColors.SecondaryContainer,
    onSecondaryContainer = RestTimerMintColors.OnSecondaryContainer,
    surface = RestTimerMintColors.Surface,
    background = RestTimerMintColors.Surface,
    onSurface = RestTimerMintColors.OnSurface,
    onSurfaceVariant = RestTimerMintColors.OnSurfaceVariant
)

private enum class CookieMorphPhase {
    INTRO,
    IDLE,
    TO_CIRCLE
}

@Composable
fun RestTimerExpiredScreen(
    uiState: RestTimerExpiredUiState,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
    onAddOneMinute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val dismissFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching {
            awaitFrame()
            dismissFocusRequester.requestFocus()
        }
    }

    MaterialTheme(colorScheme = RestTimerExpiredColorScheme) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(RestTimerMintColors.Surface)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // 1. Top status pill
            val (chipIcon, chipLabel) = when (uiState.status) {
                TimerExpiredActionState.RINGING ->
                    Icons.Outlined.NotificationsActive to s.timerExpiredChip
                TimerExpiredActionState.DISMISSED ->
                    Icons.Rounded.Check to s.timerDismissedChip
                TimerExpiredActionState.ADDED_ONE_MINUTE ->
                    Icons.Outlined.HourglassEmpty to s.timerRunningChip
            }

            Surface(
                color = RestTimerMintColors.SecondaryContainer,
                contentColor = RestTimerMintColors.OnSecondaryContainer,
                shape = CircleShape,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = chipIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            // 2 & 3. Centered Cookie + Timer Name/Preset
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val timeA11yDescription = if (uiState.isRemainingPositive) {
                    s.timerRemainingA11yLabel(uiState.a11ySeconds)
                } else {
                    s.timerOvertimeA11yLabel(uiState.a11ySeconds)
                }

                Box(
                    modifier = Modifier.size(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MorphingCookieBackground(
                        status = uiState.status,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (uiState.status == TimerExpiredActionState.DISMISSED) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = s.timerDismissedChip,
                            tint = RestTimerMintColors.OnPrimary,
                            modifier = Modifier.size(58.dp)
                        )
                    } else {
                        Text(
                            text = uiState.formattedTime,
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = if (uiState.formattedTime.length >= 8) 38.sp else 50.sp,
                                fontWeight = FontWeight.Medium,
                                color = RestTimerMintColors.OnPrimary,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.semantics {
                                contentDescription = timeA11yDescription
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = uiState.timerName.ifBlank { s.restTimerChannelName },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = RestTimerMintColors.OnSurface
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                val subtitleText = when (uiState.status) {
                    TimerExpiredActionState.RINGING ->
                        s.timerPresetDurationLabel(formatTimerPreset(uiState.presetTotalSeconds))
                    TimerExpiredActionState.DISMISSED -> s.timerDoneSubtitle
                    TimerExpiredActionState.ADDED_ONE_MINUTE -> s.timerAddedOneMinuteSubtitle
                }
                Text(
                    text = subtitleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        color = RestTimerMintColors.OnSurfaceVariant,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            // 4. Bottom Connected Button Group
            val actionsEnabled = uiState.status == TimerExpiredActionState.RINGING
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    enabled = actionsEnabled,
                    shape = RoundedCornerShape(
                        topStart = 32.dp,
                        bottomStart = 32.dp,
                        topEnd = 10.dp,
                        bottomEnd = 10.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RestTimerMintColors.Primary,
                        contentColor = RestTimerMintColors.OnPrimary,
                        disabledContainerColor = RestTimerMintColors.Primary,
                        disabledContentColor = RestTimerMintColors.OnPrimary
                    ),
                    elevation = null,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .weight(2f)
                        .height(64.dp)
                        .focusRequester(dismissFocusRequester)
                ) {
                    Text(
                        text = s.timerDismissAction,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                FilledTonalButton(
                    onClick = onAddOneMinute,
                    enabled = actionsEnabled,
                    shape = RoundedCornerShape(
                        topStart = 10.dp,
                        bottomStart = 10.dp,
                        topEnd = 32.dp,
                        bottomEnd = 32.dp
                    ),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = RestTimerMintColors.SecondaryContainer,
                        contentColor = RestTimerMintColors.OnSecondaryContainer,
                        disabledContainerColor = RestTimerMintColors.SecondaryContainer,
                        disabledContentColor = RestTimerMintColors.OnSecondaryContainer
                    ),
                    elevation = null,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(64.dp)
                ) {
                    Text(
                        text = s.timerAddOneMinuteAction,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun MorphingCookieBackground(
    status: TimerExpiredActionState,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    var phase by remember {
        mutableStateOf(
            when {
                status != TimerExpiredActionState.RINGING -> CookieMorphPhase.TO_CIRCLE
                reducedMotion -> CookieMorphPhase.IDLE
                else -> CookieMorphPhase.INTRO
            }
        )
    }
    val introProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    var idleMorphProgress by remember { mutableFloatStateOf(0f) }
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    val exitProgress = remember {
        Animatable(if (status != TimerExpiredActionState.RINGING) 1f else 0f)
    }

    LaunchedEffect(status, reducedMotion) {
        if (status != TimerExpiredActionState.RINGING) {
            phase = CookieMorphPhase.TO_CIRCLE
            if (reducedMotion) {
                exitProgress.snapTo(1f)
            } else {
                exitProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
                )
            }
            return@LaunchedEffect
        }

        if (reducedMotion) {
            phase = CookieMorphPhase.IDLE
            introProgress.snapTo(1f)
            idleMorphProgress = 0f
            rotationDegrees = 0f
            return@LaunchedEffect
        }

        phase = CookieMorphPhase.INTRO
        introProgress.snapTo(0f)
        introProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.65f,
                stiffness = 75f // ~900ms settle with gentle bounce
            )
        )

        phase = CookieMorphPhase.IDLE
        val startNs = withFrameNanos { it }
        var lastNs = startNs
        // Battery cap: stop idle morph and rotation cleanly after 30s (resting statically on cookie)
        while (true) {
            val frameNs = withFrameNanos { it }
            val totalElapsedMs = (frameNs - startNs) / 1_000_000L
            if (totalElapsedMs >= 30_000L) break
            val dtSec = (frameNs - lastNs) / 1_000_000_000f
            lastNs = frameNs
            rotationDegrees = (rotationDegrees + 14f * dtSec) % 360f
            val cyclePhase = (totalElapsedMs % 6_400L) / 6_400f
            idleMorphProgress = (0.5f - 0.5f * cos(cyclePhase * 2.0 * PI).toFloat())
        }
    }

    val androidPath = remember { AndroidPath() }

    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        if (diameter <= 0f) return@Canvas
        val r = diameter / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f

        val circlePoly = RoundedPolygon.circle(numVertices = 9, radius = r, centerX = cx, centerY = cy)
        val cookie9Poly = RoundedPolygon.star(
            numVerticesPerRadius = 9,
            radius = r,
            innerRadius = r * 0.80f,
            rounding = CornerRounding(radius = r * 0.28f),
            innerRounding = CornerRounding(radius = r * 0.16f),
            centerX = cx,
            centerY = cy
        )
        val cookie6Poly = RoundedPolygon.star(
            numVerticesPerRadius = 6,
            radius = r,
            innerRadius = r * 0.78f,
            rounding = CornerRounding(radius = r * 0.30f),
            innerRounding = CornerRounding(radius = r * 0.18f),
            centerX = cx,
            centerY = cy
        )

        val currentRotation = if (phase == CookieMorphPhase.IDLE) rotationDegrees else rotationDegrees
        when (phase) {
            CookieMorphPhase.INTRO -> {
                Morph(circlePoly, cookie9Poly).toPath(introProgress.value.coerceIn(0f, 1f), androidPath)
            }
            CookieMorphPhase.IDLE -> {
                Morph(cookie9Poly, cookie6Poly).toPath(idleMorphProgress.coerceIn(0f, 1f), androidPath)
            }
            CookieMorphPhase.TO_CIRCLE -> {
                val basePoly = if (idleMorphProgress >= 0.5f) cookie6Poly else cookie9Poly
                Morph(basePoly, circlePoly).toPath(exitProgress.value.coerceIn(0f, 1f), androidPath)
            }
        }

        rotate(degrees = currentRotation, pivot = androidx.compose.ui.geometry.Offset(cx, cy)) {
            drawPath(
                path = androidPath.asComposePath(),
                color = RestTimerMintColors.Primary
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F1513)
@Composable
private fun RestTimerExpiredRingingPreview() {
    androidx.compose.runtime.CompositionLocalProvider(LocalStrings provides IdStrings) {
        RestTimerExpiredScreen(
            uiState = RestTimerExpiredUiState(
                status = TimerExpiredActionState.RINGING,
                formattedTime = formatOvertime(-1_000L),
                a11ySeconds = 1L,
                isRemainingPositive = false,
                timerName = IdStrings.timerPresetDurationLabel("2").let { "Istirahat set 2" },
                presetTotalSeconds = 120
            ),
            reducedMotion = true,
            onDismiss = {},
            onAddOneMinute = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F1513)
@Composable
private fun RestTimerExpiredDismissedPreview() {
    androidx.compose.runtime.CompositionLocalProvider(LocalStrings provides IdStrings) {
        RestTimerExpiredScreen(
            uiState = RestTimerExpiredUiState(
                status = TimerExpiredActionState.DISMISSED,
                formattedTime = formatOvertime(0L),
                a11ySeconds = 0L,
                isRemainingPositive = false,
                timerName = "Istirahat set 2",
                presetTotalSeconds = 120
            ),
            reducedMotion = true,
            onDismiss = {},
            onAddOneMinute = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F1513)
@Composable
private fun RestTimerExpiredAddedMinutePreview() {
    androidx.compose.runtime.CompositionLocalProvider(LocalStrings provides IdStrings) {
        RestTimerExpiredScreen(
            uiState = RestTimerExpiredUiState(
                status = TimerExpiredActionState.ADDED_ONE_MINUTE,
                formattedTime = formatTimerPreset(60),
                a11ySeconds = 60L,
                isRemainingPositive = true,
                timerName = "Istirahat set 2",
                presetTotalSeconds = 120
            ),
            reducedMotion = true,
            onDismiss = {},
            onAddOneMinute = {}
        )
    }
}
