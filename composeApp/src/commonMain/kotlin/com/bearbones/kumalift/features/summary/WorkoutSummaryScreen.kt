package com.bearbones.kumalift.features.summary

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.BorderStroke
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.core.designsystem.KumaBadge
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaLottie
import com.bearbones.kumalift.core.designsystem.KumaLottieAsset
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.KumaPrimaryButton
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.formatPrImplementSuffix
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.VolumeCalculator
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.features.share.WorkoutShareEditorDialog
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutSummaryScreen(
    workout: Workout? = null,
    workoutRepository: WorkoutRepository? = null,
    settingsRepository: SettingsRepository? = null,
    personalRecordRepository: PersonalRecordRepository? = null,
    onSaveAndClose: () -> Unit
) {
    KumaBackHandler(onBack = onSaveAndClose)
    val settings = settingsRepository?.settings?.collectAsState()?.value
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current
    val weightUnit = settings?.units?.weightUnit ?: WeightUnit.KG
    val calcSettings = settings?.calculations ?: CalculationSettings()
    val userBwKg = settings?.profile?.bodyweightKg
    val isLb = weightUnit == WeightUnit.LB
    val unitStr = if (isLb) s.unitLb else s.unitKg

    val durationSec = workout?.durationSeconds ?: 0
    val durMins = durationSec / 60
    val durSecs = durationSec % 60
    val durationFormatted = "${durMins}:${if (durSecs < 10) "0$durSecs" else "$durSecs"}"

    val rawVolKg = workout?.let { VolumeCalculator.calculateWorkoutVolumeKg(it, calcSettings, userBwKg) } ?: 0.0
    val volVal = UnitConverters.toDisplayVolume(rawVolKg, weightUnit)
    val volFormatted = "${NumberFormatUtils.formatIntegerWithSeparators(volVal, settings?.appearance?.language ?: AppLanguage.EN)} $unitStr"

    val completedSets = workout?.totalCompletedSets ?: 0
    val totalSets = workout?.totalSets ?: 0
    val setsFormatted = "$completedSets / $totalSets"
    val setsSubtext = if (totalSets > 0) s.completedPercent((completedSets * 100) / totalSets) else "—"

    val configuredRest = workout?.exercises
        ?.flatMap { ex -> ex.sets.mapNotNull { it.restTimerSeconds ?: ex.restTimerSeconds } }
        ?.filter { it > 0 }
        .orEmpty()
    val restSec = if (configuredRest.isNotEmpty()) {
        configuredRest.average().toInt()
    } else {
        settings?.logging?.restTimerDefaultSec ?: 90
    }
    val restFormatted = s.secondsShort(restSec)

    val prSets = workout?.exercises?.flatMap { ex -> ex.sets.filter { it.isPr }.map { ex to it } } ?: emptyList()
    var showShareWorkoutDialog by remember { mutableStateOf(false) }

    if (showShareWorkoutDialog && workout != null) {
        WorkoutShareEditorDialog(
            workout = workout,
            workoutRepository = workoutRepository,
            settingsRepository = settingsRepository,
            personalRecordRepository = personalRecordRepository,
            allowSessionSwitching = true,
            onDismiss = { showShareWorkoutDialog = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KumaColors.CanvasLowest)
    ) {
        val metrics = KumaTheme.metrics
        Column(modifier = Modifier.fillMaxSize()) {
            // Screen Top Header with statusBarsPadding
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KumaColors.SurfaceDim)
                    .statusBarsPadding()
                    .padding(horizontal = metrics.screenHorizontalPadding, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.smallGap)
            ) {
                KumaFitText(
                    text = s.workoutSummaryHeader,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    minFontSize = 14.sp,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = KumaColors.TextWhite
                    )
                )
                if (workout != null) {
                    val (shareIconInteraction, shareIconScale) = rememberKumaPressScale(targetScale = 0.90f)
                    IconButton(
                        onClick = { showShareWorkoutDialog = true },
                        interactionSource = shareIconInteraction,
                        modifier = Modifier
                            .size(36.dp)
                            .kumaScale(shareIconScale)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = s.shareWorkoutCardAction,
                            tint = colors.accentText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = metrics.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    // Session Header Card
                    KumaCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = KumaColors.SurfaceContainerLow,
                        cornerRadius = 18.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .background(KumaColors.ElectricLime)
                                        .padding(horizontal = 12.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = s.workoutCompletedTitle,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = KumaColors.OnElectricLime,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = workout?.title ?: s.workoutCompletedTitle,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 28.sp
                                    )
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "${s.todaySummaryPrefix} · $durationFormatted",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KumaColors.TextMuted
                                )
                            }
                            KumaLottie(
                                asset = KumaLottieAsset.WORKOUT_COMPLETE,
                                modifier = Modifier.size(64.dp),
                                isPlaying = true,
                                loop = false,
                                contentDescription = s.workoutCompletedTitle
                            )
                        }
                    }
                }

                // Core 2x2 Grid Metrics
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SummaryMetricCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                label = s.workoutDurationStat,
                                value = durationFormatted,
                                subtext = s.activeSessionSubtext,
                                icon = Icons.Default.Timer
                            )
                            SummaryMetricCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                label = s.totalVolumeStat,
                                value = volFormatted,
                                subtext = s.totalTonnageSubtext,
                                icon = Icons.Default.FitnessCenter,
                                isAccent = true
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SummaryMetricCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                label = s.totalSetsStat,
                                value = setsFormatted,
                                subtext = setsSubtext,
                                icon = Icons.Default.CheckCircle
                            )
                            SummaryMetricCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                label = s.targetRestStat,
                                value = restFormatted,
                                subtext = s.perSetIntervalSubtext,
                                icon = Icons.Default.Speed
                            )
                        }
                    }
                }


                // PR Showcase Card
                if (prSets.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            prSets.forEach { (ex, set) ->
                                val prWeightVal = UnitConverters.toDisplayWeight(set.weightKg, weightUnit)
                                val prWeightDisplay = "${NumberFormatUtils.formatDecimal(prWeightVal, settings?.appearance?.language ?: AppLanguage.EN, 1, trimTrailingZeros = true)} $unitStr"
                                val implSuffix = formatPrImplementSuffix(ex.exercise.equipment, set.implementCount, s, ex.exercise.name)
                                val isTimedPrSet = (set.durationSeconds ?: 0) > 0
                                val primaryTitle = when {
                                    isTimedPrSet && set.weightKg > 0.0 -> "${ex.exercise.name}: $prWeightDisplay$implSuffix"
                                    isTimedPrSet -> "${ex.exercise.name}: ${s.secondsShort(set.durationSeconds ?: 0)}"
                                    set.weightKg <= 0.0 -> "${ex.exercise.name}: ${set.reps ?: 0} ${s.repsAbbrev}"
                                    else -> "${ex.exercise.name}: $prWeightDisplay$implSuffix"
                                }
                                val secondarySub = when {
                                    isTimedPrSet && set.weightKg > 0.0 -> s.secondsShort(set.durationSeconds ?: 0)
                                    isTimedPrSet -> s.bestDurationPrLabel
                                    set.weightKg <= 0.0 -> s.maxRepsPrLabel
                                    else -> "${set.reps ?: 0} ${s.repsAbbrev}"
                                }
                                KumaCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    backgroundColor = KumaColors.SurfaceContainer,
                                    cornerRadius = 16.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = s.newRecordPrBadge,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = LocalKumaColors.current.accentText,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp
                                                )
                                            )
                                            KumaBadge(
                                                text = s.prBadge,
                                                isPr = true
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = primaryTitle,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = secondarySub,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KumaColors.TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Volume Distribution by Muscle Group
                item {
                    val muscleMap = remember(workout, calcSettings, userBwKg, s) {
                        val dist = workout?.let {
                            VolumeCalculator.calculateMuscleDistribution(it, calcSettings, userBwKg)
                        } ?: emptyMap()
                        val totalVol = dist.values.sum()
                        if (totalVol > 0.0) {
                            dist.entries
                                .sortedByDescending { it.value }
                                .take(3)
                                .map { (muscle, v) -> muscle.label(s) to ((v / totalVol) * 100.0).roundToInt() }
                        } else emptyList()
                    }

                    KumaCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = KumaColors.SurfaceContainerLow,
                        cornerRadius = 18.dp
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = s.trainedMuscleFocusHeader,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            if (muscleMap.isNotEmpty()) {
                                // Segmented bar with smooth horizontal entrance fill
                                var barRevealed by remember(muscleMap) { mutableStateOf(false) }
                                LaunchedEffect(muscleMap) { barRevealed = true }
                                val barRevealFraction by animateFloatAsState(
                                    targetValue = if (reducedMotion || barRevealed) 1f else 0f,
                                    animationSpec = if (reducedMotion) tween(0) else KumaMotion.chartProgressSpec()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(PillShape)
                                        .background(KumaColors.SurfaceContainer)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth(barRevealFraction.coerceIn(0.01f, 1f))
                                            .fillMaxHeight()
                                            .clip(PillShape)
                                    ) {
                                        val barColors = listOf(
                                            KumaColors.ElectricLime,
                                            colors.info,
                                            colors.warning,
                                            colors.surfaceBright
                                        )
                                        val totalDisplayedPct = muscleMap.sumOf { it.second }.coerceAtLeast(1)
                                        for ((idx, pair) in muscleMap.withIndex()) {
                                            val weightFraction = (pair.second.coerceAtLeast(1).toFloat() / totalDisplayedPct.toFloat())
                                            Box(
                                                modifier = Modifier
                                                    .weight(weightFraction)
                                                    .fillMaxSize()
                                                    .background(barColors.getOrElse(idx) { colors.surfaceBright })
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for ((idx, pair) in muscleMap.withIndex()) {
                                        Text(
                                            text = "${pair.first}: ${pair.second}%",
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (idx == 0) colors.accentText else KumaColors.TextMuted,
                                                fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = s.noCompletedVolumeRecord,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KumaColors.TextMuted
                                )
                            }
                        }
                    }
                }

                // Save Action
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    if (workout != null) {
                        val (shareInteraction, shareScale) = rememberKumaPressScale(targetScale = 0.97f)
                        OutlinedButton(
                            onClick = { showShareWorkoutDialog = true },
                            interactionSource = shareInteraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .kumaScale(shareScale),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            shape = PillShape,
                            border = BorderStroke(1.dp, colors.accentText.copy(alpha = 0.65f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            KumaFitText(
                                text = s.shareWorkoutCardAction,
                                maxLines = 1,
                                minFontSize = 11.sp,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.accentText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    KumaPrimaryButton(
                        text = s.saveAndFinishSessionButton,
                        onClick = onSaveAndClose
                    )
                    Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(24.dp)))
                }
            }
        }
    }
}

@Composable
fun SummaryMetricCard(
    label: String,
    value: String,
    subtext: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false
) {
    KumaCard(
        modifier = modifier,
        backgroundColor = KumaColors.SurfaceContainerLow,
        cornerRadius = 16.dp
    ) {
        Column(modifier = Modifier.padding(KumaTheme.metrics.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KumaFitText(
                    text = label,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    minFontSize = 8.5.sp,
                    preventMidWordBreak = true,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        color = KumaColors.TextMuted
                    )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isAccent) LocalKumaColors.current.accentText else KumaColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            KumaFitText(
                text = value,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                minFontSize = 13.sp,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isAccent) LocalKumaColors.current.accentText else LocalKumaColors.current.textPrimary
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    color = if (isAccent) LocalKumaColors.current.accentText else KumaColors.TextMuted
                )
            )
        }
    }
}
