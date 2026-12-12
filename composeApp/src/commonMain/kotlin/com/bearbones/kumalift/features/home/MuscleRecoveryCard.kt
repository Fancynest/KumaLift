package com.bearbones.kumalift.features.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.HairlineRow
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.KumaUnderlineTabRow
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.SectionLabel
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.MuscleRecoveryState
import com.bearbones.kumalift.domain.model.MuscleRecoveryStatus
import com.bearbones.kumalift.domain.model.MuscleRecoveryTracker
import com.bearbones.kumalift.domain.model.MuscleVolumeCalculator
import com.bearbones.kumalift.domain.model.MuscleVolumeStats
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.features.analytics.AnatomyBodyHighlighter

@Composable
fun MuscleRecoveryCard(
    completedWorkouts: List<Workout>,
    calcSettings: com.bearbones.kumalift.domain.model.CalculationSettings = com.bearbones.kumalift.domain.model.CalculationSettings(),
    userBodyweightKg: Double? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    val recoveryStates = remember(completedWorkouts) {
        MuscleRecoveryTracker.calculateRecovery(completedWorkouts)
    }
    val volumeStats = remember(completedWorkouts, calcSettings, userBodyweightKg) {
        MuscleVolumeCalculator.calculateWeeklyVolume(
            completedWorkouts = completedWorkouts,
            calcSettings = calcSettings,
            userBodyweightKg = userBodyweightKg
        )
    }

    var showDetailDialog by remember { mutableStateOf(false) }

    if (showDetailDialog) {
        MuscleRecoveryDetailDialog(
            recoveryStates = recoveryStates,
            volumeStats = volumeStats,
            onDismiss = { showDetailDialog = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current
            ) { showDetailDialog = true }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel(
                text = s.muscleRecoveryTitle,
                maxLines = 2,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            SectionLabel(
                text = s.recoveryWindow72h,
                color = colors.textSecondary,
                maxLines = 2
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            recoveryStates.take(6).forEach { state ->
                val fillFraction = (state.readinessPercentage / 100f).coerceIn(0f, 1f)
                val animatedFraction = animateFloatAsState(
                    targetValue = fillFraction,
                    animationSpec = KumaMotion.spatialSpec()
                ).value
                val barColor = animateColorAsState(
                    targetValue = when {
                        state.readinessPercentage >= 95 -> colors.textPrimary
                        state.status == MuscleRecoveryStatus.RECOVERING || state.readinessPercentage >= 45 -> colors.recoveryMid
                        else -> colors.accentFill
                    },
                    animationSpec = KumaMotion.effectsSpec(200)
                ).value
                val pctColor = animateColorAsState(
                    targetValue = if (state.readinessPercentage < 45) colors.accentText else colors.textPrimary,
                    animationSpec = KumaMotion.effectsSpec(200)
                ).value

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (KumaTheme.metrics.isUltraCompact) 8.dp else 12.dp)
                ) {
                    KumaFitText(
                        text = state.muscleGroup.label(s),
                        maxLines = 2,
                        minFontSize = 10.sp,
                        preventMidWordBreak = true,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.weight(0.34f)
                    )

                    Box(
                        modifier = Modifier
                            .weight(0.46f)
                            .height(8.dp)
                            .clip(PillShape)
                            .background(colors.border)
                    ) {
                        if (animatedFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedFraction)
                                    .height(8.dp)
                                    .clip(PillShape)
                                    .background(barColor)
                            )
                        }
                    }

                    KumaFitText(
                        text = "${state.readinessPercentage}%",
                        maxLines = 1,
                        minFontSize = 9.5.sp,
                        textAlign = TextAlign.End,
                        style = KumaTheme.typography.statUnit.copy(
                            color = pctColor,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        ),
                        modifier = Modifier.weight(0.20f)
                    )
                }
            }
        }
    }
}

@Composable
fun MuscleRecoveryDetailDialog(
    recoveryStates: List<MuscleRecoveryState>,
    volumeStats: Map<MuscleGroup, MuscleVolumeStats>,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    var selectedTab by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = s.close,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.accentText
                    )
                )
            }
        },
        containerColor = colors.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (selectedTab == 0) s.muscleRecoveryTitle else s.muscleVolumeIntelligenceTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = colors.textPrimary
                    )
                )
                KumaUnderlineTabRow(
                    labels = listOf(s.muscleRecoveryTitle, s.muscleVolumeIntelligenceTitle),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 1) {
                    AnatomyBodyHighlighter(statsMap = volumeStats)
                } else {
                    recoveryStates.forEach { state ->
                        val barColor = when {
                            state.readinessPercentage >= 95 -> colors.textPrimary
                            state.status == MuscleRecoveryStatus.RECOVERING || state.readinessPercentage >= 45 -> colors.recoveryMid
                            else -> colors.accentFill
                        }
                        val statusText = when (state.status) {
                            MuscleRecoveryStatus.FRESH -> s.recoveryFresh
                            MuscleRecoveryStatus.RECOVERING -> s.recoveryRecovering
                            MuscleRecoveryStatus.FATIGUED -> s.recoveryFatigued
                        }
                        val fillFraction = (state.readinessPercentage / 100f).coerceIn(0f, 1f)

                        HairlineRow(
                            minHeight = 56.dp,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = state.muscleGroup.label(s),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = colors.textPrimary
                                        )
                                    )
                                    KumaFitText(
                                        text = s.recoveryStatusFormat(statusText, state.readinessPercentage),
                                        maxLines = 2,
                                        minFontSize = 9.sp,
                                        textAlign = TextAlign.End,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (state.readinessPercentage < 45) colors.accentText else colors.textSecondary
                                        )
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(PillShape)
                                        .background(colors.border)
                                ) {
                                    if (fillFraction > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fillFraction)
                                                .height(8.dp)
                                                .clip(PillShape)
                                                .background(barColor)
                                        )
                                    }
                                }

                                Text(
                                    text = if (state.hoursSinceLastTrained != null) {
                                        s.recoveryTrainedAgo(state.hoursSinceLastTrained.toInt(), state.setsLast72h)
                                    } else {
                                        s.recoveryNotTrainedIn72h
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.textSecondary
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    HairlineDivider()
                    Text(
                        text = s.recoveryDisclaimer,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    )
                }
            }
        }
    )
}
