package com.bearbones.kumalift.features.analytics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.HairlineRow
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaUnderlineTabRow
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.SectionLabel
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.domain.model.DefaultVolumeLandmarks
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.MuscleVolumeStats
import com.bearbones.kumalift.domain.model.MuscleVolumeStatus

enum class BodyView {
    FRONT,
    BACK
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnatomyBodyHighlighter(
    statsMap: Map<MuscleGroup, MuscleVolumeStats>,
    modifier: Modifier = Modifier,
    initialView: BodyView = BodyView.FRONT,
    onMuscleSelected: ((MuscleGroup) -> Unit)? = null
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current

    val muscleList = listOf(
        MuscleGroup.CHEST,
        MuscleGroup.BACK,
        MuscleGroup.SHOULDERS,
        MuscleGroup.ARMS,
        MuscleGroup.LEGS,
        MuscleGroup.CORE
    )

    var currentView by remember { mutableStateOf(initialView) }
    var selectedMuscle by remember { mutableStateOf(MuscleGroup.CHEST) }

    fun statusColor(status: MuscleVolumeStatus): Color = when (status) {
        MuscleVolumeStatus.RECOVERING -> colors.surfaceBright
        MuscleVolumeStatus.MAINTENANCE -> colors.textSecondary
        MuscleVolumeStatus.OPTIMAL -> colors.accentChart
        MuscleVolumeStatus.OVERREACHING -> colors.recoveryMid
        MuscleVolumeStatus.OVERTRAINED -> colors.error
    }

    val visibleStats = muscleList.mapNotNull { statsMap[it] }
    val totalWeeklySets = visibleStats.sumOf { it.weeklySets }
    val optimalCount = visibleStats.count { it.status == MuscleVolumeStatus.OPTIMAL }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Summary Line ("57 weekly sets · 4 optimal")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel(
                text = s.muscleVolumeIntelligenceTitle,
                maxLines = 2,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            SectionLabel(
                text = s.optimalCountSummary(totalWeeklySets, optimalCount),
                color = if (optimalCount > 0) colors.accentText else colors.textSecondary,
                maxLines = 2
            )
        }

        // 2. Volume Landmarks per muscle as hairline rows (name, 8dp bar, "12 / 12–20", empty track when 0)
        Column(modifier = Modifier.fillMaxWidth()) {
            HairlineDivider()
            muscleList.forEach { muscle ->
                val mStat = statsMap[muscle] ?: MuscleVolumeStats(
                    muscleGroup = muscle,
                    weeklySets = 0,
                    directSets = 0,
                    indirectSets = 0,
                    totalVolumeKg = 0.0,
                    landmark = DefaultVolumeLandmarks.forMuscle(muscle),
                    status = MuscleVolumeStatus.RECOVERING
                )
                val mColor = statusColor(mStat.status)
                val reducedMotion = LocalKumaReducedMotion.current
                val isSelected = muscle == selectedMuscle
                val maxVolume = maxOf(mStat.landmark.mrv, 20)
                val fillFraction = if (mStat.weeklySets <= 0) 0f else (mStat.weeklySets.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
                val animatedFill by animateFloatAsState(
                    targetValue = fillFraction,
                    animationSpec = if (reducedMotion) tween(90) else KumaMotion.chartProgressSpec()
                )
                val animatedBarColor by animateColorAsState(
                    targetValue = mColor,
                    animationSpec = KumaMotion.colorSpec(reducedMotion)
                )

                HairlineRow(
                    minHeight = 52.dp,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    onClick = {
                        selectedMuscle = muscle
                        onMuscleSelected?.invoke(muscle)
                        if (muscle == MuscleGroup.CHEST || muscle == MuscleGroup.CORE) {
                            currentView = BodyView.FRONT
                        } else if (muscle == MuscleGroup.BACK) {
                            currentView = BodyView.BACK
                        }
                    }
                ) {
                    KumaFitText(
                        text = muscle.label(s),
                        maxLines = 2,
                        minFontSize = 10.sp,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.accentText else colors.textPrimary
                        ),
                        modifier = Modifier.widthIn(min = 68.dp, max = 104.dp)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp)
                            .height(8.dp)
                            .clip(PillShape)
                            .background(colors.border)
                    ) {
                        if (animatedFill > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedFill)
                                    .height(8.dp)
                                    .clip(PillShape)
                                    .background(animatedBarColor)
                            )
                        }
                    }

                    KumaFitText(
                        text = "${mStat.weeklySets} / ${mStat.landmark.mavMin}–${mStat.landmark.mavMax}",
                        maxLines = 1,
                        minFontSize = 9.sp,
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            color = if (isSelected) colors.textPrimary else colors.textSecondary
                        )
                    )
                }
            }
        }

        // 3. Preserved Interactive SVG Anatomy Body Highlighter recolored to dark editorial tokens
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.anatomyBase)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KumaUnderlineTabRow(
                labels = listOf(s.bodyViewFront, s.bodyViewBack),
                selectedIndex = if (currentView == BodyView.FRONT) 0 else 1,
                onSelect = { idx ->
                    val view = if (idx == 0) BodyView.FRONT else BodyView.BACK
                    currentView = view
                    if (view == BodyView.BACK && selectedMuscle == MuscleGroup.CHEST) {
                        selectedMuscle = MuscleGroup.BACK
                        onMuscleSelected?.invoke(MuscleGroup.BACK)
                    } else if (view == BodyView.FRONT && selectedMuscle == MuscleGroup.BACK) {
                        selectedMuscle = MuscleGroup.CHEST
                        onMuscleSelected?.invoke(MuscleGroup.CHEST)
                    }
                }
            )

            val reducedMotion = LocalKumaReducedMotion.current
            AnimatedContent(
                targetState = currentView,
                transitionSpec = { KumaMotion.fadeThrough(reducedMotion) }
            ) { animatedView ->
                AnatomySvgBodyCanvas(
                    currentView = animatedView,
                    selectedMuscle = selectedMuscle,
                    statsMap = statsMap,
                    statusColor = ::statusColor
                )
            }
        }

        // 4. Muscle Selector Underlined Tabs + Inspection Detail
        val selectedMuscleIdx = muscleList.indexOf(selectedMuscle).coerceAtLeast(0)
        KumaUnderlineTabRow(
            labels = muscleList.map { it.label(s) },
            selectedIndex = selectedMuscleIdx,
            onSelect = { idx ->
                val muscle = muscleList[idx]
                selectedMuscle = muscle
                onMuscleSelected?.invoke(muscle)
                if (muscle == MuscleGroup.CHEST || muscle == MuscleGroup.CORE) {
                    currentView = BodyView.FRONT
                } else if (muscle == MuscleGroup.BACK) {
                    currentView = BodyView.BACK
                }
            },
            scrollable = true
        )

        val activeStat = statsMap[selectedMuscle] ?: MuscleVolumeStats(
            muscleGroup = selectedMuscle,
            weeklySets = 0,
            directSets = 0,
            indirectSets = 0,
            totalVolumeKg = 0.0,
            landmark = DefaultVolumeLandmarks.forMuscle(selectedMuscle),
            status = MuscleVolumeStatus.RECOVERING
        )

        MuscleVolumeDetailCard(
            stat = activeStat,
            statusColor = statusColor(activeStat.status)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleVolumeDetailCard(
    stat: MuscleVolumeStats,
    statusColor: Color
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current

    val statusText = when (stat.status) {
        MuscleVolumeStatus.RECOVERING -> s.volumeStatusRecovering
        MuscleVolumeStatus.MAINTENANCE -> s.volumeStatusMaintenance
        MuscleVolumeStatus.OPTIMAL -> s.volumeStatusOptimal
        MuscleVolumeStatus.OVERREACHING -> s.volumeStatusOverreaching
        MuscleVolumeStatus.OVERTRAINED -> s.volumeStatusOvertrained
    }

    val setsNeededForOptimal = maxOf(0, stat.landmark.mev - stat.weeklySets)
    val recommendationText = s.volumeRecommendationHint(stat.status.name, setsNeededForOptimal)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stat.muscleGroup.label(s),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
                Text(
                    text = "${stat.weeklySets} ${s.weeklySetsCountLabel} (${stat.directSets} ${s.directVsIndirectSetsLabel})",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colors.textSecondary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            SectionLabel(
                text = statusText,
                color = if (stat.status == MuscleVolumeStatus.OPTIMAL) colors.accentText else colors.textSecondary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SectionLabel(text = s.targetVolumeLandmarkLabel)
                Text(
                    text = s.landmarkValuesFormat(
                        stat.landmark.mev,
                        stat.landmark.mavMin,
                        stat.landmark.mavMax,
                        stat.landmark.mrv
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.textSecondary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            val reducedMotion = LocalKumaReducedMotion.current
            val maxScale = maxOf(stat.landmark.mrv + 4, stat.weeklySets + 2)
            val fillFraction = if (stat.weeklySets <= 0) 0f else (stat.weeklySets.toFloat() / maxScale.toFloat()).coerceIn(0f, 1f)
            val animatedDetailFill by animateFloatAsState(
                targetValue = fillFraction,
                animationSpec = if (reducedMotion) tween(90) else KumaMotion.chartProgressSpec()
            )
            val animatedDetailColor by animateColorAsState(
                targetValue = statusColor,
                animationSpec = KumaMotion.colorSpec(reducedMotion)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(PillShape)
                    .background(colors.border)
            ) {
                if (animatedDetailFill > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedDetailFill)
                            .height(8.dp)
                            .clip(PillShape)
                            .background(animatedDetailColor)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = recommendationText,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary
                )
            )
        }

        if (stat.topExercises.isNotEmpty()) {
            SectionLabel(text = s.topExercisesContributingLabel)
            Text(
                text = stat.topExercises.take(3).joinToString(" · ") { (exName, count) -> "$exName ($count)" },
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textPreview,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}

@Composable
private fun AnatomySvgBodyCanvas(
    currentView: BodyView,
    selectedMuscle: MuscleGroup,
    statsMap: Map<MuscleGroup, MuscleVolumeStats>,
    statusColor: (MuscleVolumeStatus) -> Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current

    val frontParsed = remember {
        val parser = PathParser()
        val outline = parser.parsePathString(BodyHighlighterSvgData.FRONT_OUTLINE).toPath()
        val parts = BodyHighlighterSvgData.FRONT_PARTS.map { part ->
            part to part.pathDataList.map { d ->
                parser.parsePathString(d).toPath()
            }
        }
        outline to parts
    }

    val backParsed = remember {
        val parser = PathParser()
        val outline = parser.parsePathString(BodyHighlighterSvgData.BACK_OUTLINE).toPath()
        val parts = BodyHighlighterSvgData.BACK_PARTS.map { part ->
            part to part.pathDataList.map { d ->
                parser.parsePathString(d).toPath()
            }
        }
        outline to parts
    }

    val (outlinePath, partsList) = if (currentView == BodyView.FRONT) frontParsed else backParsed

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp)
    ) {
        val scale = size.height / BodyHighlighterSvgData.VIEW_BOX_HEIGHT
        val baseOffsetX = (size.width - BodyHighlighterSvgData.VIEW_BOX_WIDTH * scale) / 2f
        val offsetX = if (currentView == BodyView.FRONT) {
            baseOffsetX
        } else {
            baseOffsetX - BodyHighlighterSvgData.BACK_OFFSET_X * scale
        }

        withTransform({
            translate(left = offsetX, top = 0f)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            // 1. Draw neutral anatomical body parts (head, hands, feet, etc.)
            partsList.forEach { (part, paths) ->
                if (part.muscleGroup == null) {
                    paths.forEach { path ->
                        drawPath(
                            path = path,
                            color = colors.anatomyNeutral,
                            style = Fill
                        )
                        drawPath(
                            path = path,
                            color = colors.anatomyNeutralStroke,
                            style = Stroke(width = if (colors.isDark) 1.2f else 1f)
                        )
                    }
                }
            }

            // 2. Draw muscle parts with hypertrophy coloring
            partsList.forEach { (part, paths) ->
                val mg = part.muscleGroup ?: return@forEach
                val isSelected = mg == selectedMuscle
                val stat = statsMap[mg]
                val muscleStatusColor = statusColor(stat?.status ?: MuscleVolumeStatus.RECOVERING)

                val highlightColor = if (stat != null && stat.weeklySets > 0) {
                    muscleStatusColor
                } else {
                    colors.accentFill
                }

                val fillColor = when {
                    isSelected -> highlightColor.copy(alpha = 0.90f)
                    (stat?.weeklySets ?: 0) > 0 -> muscleStatusColor.copy(alpha = 0.40f)
                    else -> colors.anatomyNeutral
                }

                val strokeColor = when {
                    isSelected -> if (colors.isDark) highlightColor else colors.accentText
                    (stat?.weeklySets ?: 0) > 0 -> muscleStatusColor.copy(alpha = 0.70f)
                    else -> colors.anatomyNeutralStroke
                }

                paths.forEach { path ->
                    drawPath(
                        path = path,
                        color = fillColor,
                        style = Fill
                    )
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = Stroke(width = if (isSelected) 3.5f else 1.2f)
                    )
                }
            }

            // 3. Draw overall body silhouette outline
            drawPath(
                path = outlinePath,
                color = colors.anatomySilhouette,
                style = Stroke(width = if (colors.isDark) 2.2f else 2.5f)
            )
        }
    }
}
