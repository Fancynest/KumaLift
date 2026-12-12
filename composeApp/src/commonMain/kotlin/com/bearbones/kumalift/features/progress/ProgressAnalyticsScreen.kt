package com.bearbones.kumalift.features.progress

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.graphicsLayer
import com.bearbones.kumalift.core.designsystem.KumaAnimatedMetricContent
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.ChartAxisTickText
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.HairlineRow
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaSessionBarChart
import com.bearbones.kumalift.core.designsystem.KumaSessionBarItem
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.KumaUnderlineTabRow
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.SectionLabel
import com.bearbones.kumalift.core.designsystem.buildDistinctChartDateLabels
import com.bearbones.kumalift.core.designsystem.formatCompactChartValue
import com.bearbones.kumalift.core.designsystem.formatIntegerChartValue
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.formatPrImplementSuffix
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.VolumeCalculator
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.data.local.ExerciseDataset
import com.bearbones.kumalift.data.repository.ExerciseRepository
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.DateFormatPreference
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.FitnessHistoryOrganizer
import com.bearbones.kumalift.domain.model.MuscleVolumeCalculator
import com.bearbones.kumalift.domain.model.PersonalRecord
import com.bearbones.kumalift.domain.model.PrExerciseGroup
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.features.analytics.AnatomyBodyHighlighter

@Composable
fun ProgressAnalyticsScreen(
    personalRecordRepository: PersonalRecordRepository,
    settingsRepository: SettingsRepository? = null,
    workoutRepository: WorkoutRepository? = null,
    exerciseRepository: ExerciseRepository? = null,
    listState: LazyListState = rememberLazyListState()
) {
    val resolvePrEquipment: (PersonalRecord) -> Equipment? = remember(exerciseRepository) {
        { pr ->
            exerciseRepository?.getExerciseById(pr.exerciseId)?.equipment
                ?: ExerciseDataset.allExercises.firstOrNull { it.id == pr.exerciseId }?.equipment
        }
    }
    val settings = settingsRepository?.settings?.collectAsState()?.value
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current
    val metrics = KumaTheme.metrics
    val s = LocalStrings.current
    val language = settings?.appearance?.language ?: AppLanguage.SYSTEM
    val dateFormat = settings?.units?.dateFormat ?: DateFormatPreference.SYSTEM
    val weightUnit = settings?.units?.weightUnit ?: WeightUnit.KG
    val calcSettings = settings?.calculations ?: CalculationSettings()
    val userBwKg = settings?.profile?.bodyweightKg
    val firstDayOfWeek = settings?.units?.firstDayOfWeek ?: com.bearbones.kumalift.domain.model.FirstDayOfWeek.MONDAY
    val isLb = weightUnit == WeightUnit.LB
    val unitStr = if (isLb) s.unitLb else s.unitKg
    val prs by personalRecordRepository.personalRecords.collectAsState()
    val completedWorkouts by (workoutRepository?.completedWorkouts ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()
    val (nowInstant, timeZone) = com.bearbones.kumalift.core.designsystem.rememberLiveClockState()
    val nowMs = nowInstant.toEpochMilliseconds()
    val muscleVolumeStats = remember(completedWorkouts, calcSettings, userBwKg, nowMs) {
        MuscleVolumeCalculator.calculateWeeklyVolume(
            completedWorkouts = completedWorkouts,
            currentEpochMs = nowMs,
            calcSettings = calcSettings,
            userBodyweightKg = userBwKg
        )
    }

    var selectedTimeframe by rememberSaveable { mutableStateOf("3M") }
    val timeframes = listOf("1M", "3M", "6M", "1Y", "ALL")

    val cutoffEpochMs = remember(selectedTimeframe, nowMs) {
        val days = when (selectedTimeframe) {
            "1M" -> 30L
            "3M" -> 90L
            "6M" -> 180L
            "1Y" -> 365L
            else -> null
        }
        days?.let { nowMs - it * 86_400_000L }
    }
    val filteredPrs = remember(prs, cutoffEpochMs) {
        if (cutoffEpochMs == null) prs
        else prs.filter { it.dateAchievedEpochMs > 0L && it.dateAchievedEpochMs >= cutoffEpochMs }
    }
    val filteredWorkouts = remember(completedWorkouts, cutoffEpochMs) {
        if (cutoffEpochMs == null) completedWorkouts
        else completedWorkouts.filter { it.startTimeEpochMs > 0L && it.startTimeEpochMs >= cutoffEpochMs }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Editorial Header
            Text(
                text = s.progressAndAnalyticsTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = metrics.screenHorizontalPadding, vertical = 14.dp)
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = metrics.screenHorizontalPadding),
                contentPadding = PaddingValues(top = 4.dp, bottom = rememberKumaBottomScrollClearance(20.dp)),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
                // Underlined Accent Timeframe Tabs (1M, 3M, 6M, 1Y, All)
                item {
                    val tfLabels = timeframes.map { tf ->
                        when (tf) {
                            "1M" -> s.timeframeMonthShort(1)
                            "3M" -> s.timeframeMonthShort(3)
                            "6M" -> s.timeframeMonthShort(6)
                            "1Y" -> s.timeframeYearShort(1)
                            else -> s.all
                        }
                    }
                    KumaUnderlineTabRow(
                        labels = tfLabels,
                        selectedIndex = timeframes.indexOf(selectedTimeframe).coerceAtLeast(0),
                        onSelect = { idx -> selectedTimeframe = timeframes[idx] }
                    )
                }

                // 1. Estimated 1RM Trajectory (cardless editorial hero + dashed line plot)
                item {
                    val activePrPool = filteredPrs
                    val topPr = activePrPool.maxWithOrNull(
                        compareBy<PersonalRecord>(
                            { effectiveOneRmKg(it) },
                            { it.durationSeconds ?: 0 },
                            { it.reps }
                        )
                    )
                    AnimatedContent(
                        targetState = Triple(selectedTimeframe, topPr?.exerciseId, topPr == null),
                        transitionSpec = { KumaMotion.fadeThrough(reducedMotion) }
                    ) { (_, _, isEmpty) ->
                        if (isEmpty || topPr == null) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                SectionLabel(text = s.estimatedOneRepMaxHeader, color = colors.accentText)
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = s.noPrsLoggedYet,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                HairlineDivider()
                            }
                        } else {
                            val exercisePrs = activePrPool
                                .filter {
                                    it.exerciseId == topPr.exerciseId &&
                                        it.isTimedPr == topPr.isTimedPr &&
                                        it.isBodyweightRepsPr == topPr.isBodyweightRepsPr &&
                                        (topPr.isBodyweightRepsPr || it.implementCount.coerceIn(1, 2) == topPr.implementCount.coerceIn(1, 2))
                                }
                                .sortedBy { it.dateAchievedEpochMs }
                                .takeLast(6)
                            val heroNumberText = when {
                                topPr.isTimedPr -> "${topPr.durationSeconds ?: 0}"
                                topPr.isBodyweightRepsPr -> "${topPr.reps}"
                                else -> formatMetricDecimal(
                                    UnitConverters.toDisplayWeight(effectiveOneRmKg(topPr), weightUnit),
                                    language
                                )
                            }
                            val heroUnitText = when {
                                topPr.isTimedPr -> s.durationSecColumnHeader.lowercase()
                                topPr.isBodyweightRepsPr -> s.repsAbbrev
                                else -> unitStr
                            }
                            val actualWeightText = formatMetricDecimal(
                                UnitConverters.toDisplayWeight(topPr.weightKg.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0, weightUnit),
                                language
                            )
                            val topPrImplSuffix = formatPrImplementSuffix(
                                equipment = resolvePrEquipment(topPr),
                                implementCount = topPr.implementCount,
                                strings = s,
                                fallbackExerciseName = topPr.exerciseName
                            )
                            val actualLiftSummary = when {
                                topPr.isTimedPr && topPr.weightKg > 0.0 -> "$actualWeightText $unitStr$topPrImplSuffix · ${s.secondsShort(topPr.durationSeconds ?: 0)}"
                                topPr.isTimedPr -> s.secondsShort(topPr.durationSeconds ?: 0)
                                topPr.isBodyweightRepsPr -> "${topPr.reps} ${s.repsAbbrev}"
                                else -> "$actualWeightText $unitStr$topPrImplSuffix × ${topPr.reps} ${s.repsAbbrev}"
                            }

                            var selectedPrIdx by remember(exercisePrs) {
                                mutableStateOf((exercisePrs.size - 1).coerceAtLeast(0))
                            }
                            val clampedPrIdx = selectedPrIdx.coerceIn(0, (exercisePrs.size - 1).coerceAtLeast(0))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                val sectionTitle = when {
                                    topPr.isTimedPr -> "${s.bestDurationPrLabel} · ${topPr.exerciseName}"
                                    topPr.isBodyweightRepsPr -> "${s.maxRepsPrLabel} · ${topPr.exerciseName}"
                                    else -> "${s.estimatedOneRepMaxHeader} · ${topPr.exerciseName}"
                                }
                                SectionLabel(
                                    text = sectionTitle,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    KumaAnimatedMetricContent(
                                        targetState = heroNumberText,
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .padding(end = metrics.smallGap)
                                    ) { animatedHero ->
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            KumaFitText(
                                                text = animatedHero,
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                minFontSize = 28.sp,
                                                style = KumaTheme.typography.statNumber64.copy(
                                                    color = colors.textPrimary
                                                )
                                            )
                                            Text(
                                                text = heroUnitText,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(bottom = 8.dp),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    color = colors.textSecondary
                                                )
                                            )
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        modifier = Modifier
                                            .weight(0.75f)
                                            .padding(bottom = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        KumaFitText(
                                            text = localizedPrTierLabel(topPr.prTier, s),
                                            maxLines = 1,
                                            minFontSize = 10.sp,
                                            textAlign = TextAlign.End,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = colors.accentText,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                        KumaFitText(
                                            text = "${s.bestSetLabel} · $actualLiftSummary",
                                            maxLines = 2,
                                            minFontSize = 8.5.sp,
                                            preventMidWordBreak = true,
                                            allowTighterTracking = true,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.fillMaxWidth(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = colors.textSecondary,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                val chartPoints = remember(exercisePrs, weightUnit, language, dateFormat, s.todayShortLabel) {
                                    val xLabels = buildDistinctChartDateLabels(
                                        epochs = exercisePrs.map { it.dateAchievedEpochMs },
                                        fallbacks = exercisePrs.map { it.dateAchieved },
                                        pref = dateFormat,
                                        language = language,
                                        todayFallback = s.todayShortLabel
                                    )
                                    exercisePrs.mapIndexed { idx, pr ->
                                        val pointValue = when {
                                            pr.isTimedPr -> (pr.durationSeconds ?: 0).toDouble()
                                            pr.isBodyweightRepsPr -> pr.reps.toDouble()
                                            else -> UnitConverters.toDisplayWeight(effectiveOneRmKg(pr), weightUnit)
                                        }
                                        val valueLabel = when {
                                            pr.isTimedPr -> "${pr.durationSeconds ?: 0}"
                                            pr.isBodyweightRepsPr -> "${pr.reps}"
                                            else -> formatMetricDecimal(pointValue, language)
                                        }
                                        val weightDisplay = UnitConverters.toDisplayWeight(
                                            pr.weightKg.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                                            weightUnit
                                        )
                                        val prImplSuffix = formatPrImplementSuffix(
                                            equipment = resolvePrEquipment(pr),
                                            implementCount = pr.implementCount,
                                            strings = s,
                                            fallbackExerciseName = pr.exerciseName
                                        )
                                        val detail = when {
                                            pr.isTimedPr -> {
                                                val tierLabel = localizedPrTierLabel(pr.prTier, s)
                                                val weightedHoldPrefix = if (pr.weightKg > 0.0) {
                                                    "${formatMetricDecimal(weightDisplay, language)} $unitStr$prImplSuffix · "
                                                } else ""
                                                "${xLabels[idx]} · $weightedHoldPrefix${s.secondsShort(pr.durationSeconds ?: 0)} · $tierLabel"
                                            }
                                            pr.isBodyweightRepsPr -> "${xLabels[idx]} · ${pr.reps} ${s.repsAbbrev} · ${localizedPrTierLabel(pr.prTier, s)}"
                                            else -> "${xLabels[idx]} · ${formatMetricDecimal(weightDisplay, language)} $unitStr$prImplSuffix × ${pr.reps} ${s.repsAbbrev} · ${s.estimatedOneRmLabel}: $valueLabel $unitStr"
                                        }
                                        OneRmPlotPoint(
                                            valueDisplay = pointValue,
                                            valueLabel = valueLabel,
                                            xLabel = xLabels[idx],
                                            detailSummary = detail
                                        )
                                    }
                                }

                                OneRepMaxLineChart(
                                    points = chartPoints,
                                    selectedIndex = clampedPrIdx,
                                    onSelectPoint = { selectedPrIdx = it },
                                    language = language
                                )

                                chartPoints.getOrNull(clampedPrIdx)?.let { activePoint ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    KumaAnimatedMetricContent(targetState = activePoint.detailSummary) { summaryText ->
                                        Text(
                                            text = summaryText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.textSecondary,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))
                                HairlineDivider()
                            }
                        }
                    }
                }

                // 2. Weekly Volume (shared BarChart, no card wrapper)
                item {
                    val activeWorkouts = filteredWorkouts
                    AnimatedContent(
                        targetState = Pair(selectedTimeframe, activeWorkouts.isEmpty()),
                        transitionSpec = { KumaMotion.fadeThrough(reducedMotion) }
                    ) { (_, isEmpty) ->
                        if (isEmpty) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                SectionLabel(text = s.weeklyVolumeTonnageHeader)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = s.noVolumeHistoryYet,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                HairlineDivider()
                            }
                        } else {
                            val weeklyBuckets = remember(activeWorkouts, calcSettings, userBwKg, firstDayOfWeek, timeZone) {
                                VolumeCalculator.aggregateWeeklyVolumeBuckets(
                                    workouts = activeWorkouts,
                                    calcSettings = calcSettings,
                                    userBodyweightKg = userBwKg,
                                    firstDayOfWeek = firstDayOfWeek,
                                    timeZone = timeZone
                                ).takeLast(6)
                            }
                            val weeklyVolDisplays = remember(weeklyBuckets, weightUnit) {
                                weeklyBuckets.map { bucket ->
                                    UnitConverters.toDisplayWeight(bucket.totalVolumeKg, weightUnit)
                                }
                            }
                            val avgVolDisplay = if (weeklyVolDisplays.isNotEmpty()) {
                                weeklyVolDisplays.average().takeIf { it.isFinite() } ?: 0.0
                            } else 0.0
                            val formattedAvg = formatIntegerChartValue(avgVolDisplay, language)
                            var selectedBarIdx by remember(weeklyBuckets) {
                                mutableStateOf((weeklyBuckets.size - 1).coerceAtLeast(0))
                            }
                            val clampedBarIdx = selectedBarIdx.coerceIn(0, (weeklyBuckets.size - 1).coerceAtLeast(0))

                            val barItems = remember(weeklyBuckets, weeklyVolDisplays, language, dateFormat, s.todayShortLabel, unitStr) {
                                val xLabels = buildDistinctChartDateLabels(
                                    epochs = weeklyBuckets.map { it.weekStartEpochMs },
                                    fallbacks = weeklyBuckets.map { "" },
                                    pref = dateFormat,
                                    language = language,
                                    todayFallback = s.todayShortLabel
                                )
                                weeklyBuckets.mapIndexed { idx, bucket ->
                                    val displayVol = weeklyVolDisplays.getOrElse(idx) { 0.0 }
                                    val fullVol = formatIntegerChartValue(displayVol, language)
                                    val sessionWord = if (bucket.sessionCount == 1 && s.tabWorkouts.equals("Workouts", ignoreCase = true)) {
                                        "workout"
                                    } else {
                                        s.tabWorkouts.lowercase()
                                    }
                                    KumaSessionBarItem(
                                        valueDisplay = displayVol,
                                        compactValueLabel = formatCompactChartValue(displayVol, language),
                                        xLabel = xLabels[idx],
                                        detailSummary = "${xLabels[idx]} · ${bucket.sessionCount} $sessionWord · $fullVol $unitStr"
                                    )
                                }
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionLabel(
                                        text = s.weeklyVolumeTonnageHeader,
                                        maxLines = 2,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )
                                    KumaAnimatedMetricContent(targetState = formattedAvg) { avgLabel ->
                                        SectionLabel(
                                            text = "${s.avgPrefix} $avgLabel $unitStr",
                                            color = colors.accentText,
                                            maxLines = 2
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = s.progressRecentWeeksCount(weeklyBuckets.size),
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                KumaSessionBarChart(
                                    bars = barItems,
                                    avgDisplay = avgVolDisplay,
                                    selectedIndex = clampedBarIdx,
                                    onSelectBar = { selectedBarIdx = it },
                                    language = language
                                )

                                barItems.getOrNull(clampedBarIdx)?.let { activeBar ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    KumaAnimatedMetricContent(targetState = activeBar.detailSummary) { barSummary ->
                                        Text(
                                            text = barSummary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.textSecondary,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))
                                HairlineDivider()
                            }
                        }
                    }
                }

                // 3. Muscle Volume Landmarks & Preserved Anatomy Body Highlighter
                item {
                    AnatomyBodyHighlighter(statsMap = muscleVolumeStats)
                    Spacer(modifier = Modifier.height(18.dp))
                    HairlineDivider()
                }

                // 4. Personal Records (Hairline rows — no cards inside cards)
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionLabel(text = s.personalRecordsHeader)
                        Spacer(modifier = Modifier.height(10.dp))

                        if (filteredPrs.isEmpty()) {
                            HairlineDivider()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.noPersonalRecordsYet,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary),
                                    textAlign = TextAlign.Center
                                )
                            }
                            HairlineDivider()
                        } else {
                            val groupedPrs = remember(filteredPrs) {
                                FitnessHistoryOrganizer.organizePersonalRecords(filteredPrs)
                            }
                            GroupedPersonalRecordsSection(
                                groups = groupedPrs,
                                weightUnit = weightUnit,
                                language = language,
                                resolvePrEquipment = resolvePrEquipment
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class OneRmPlotPoint(
    val valueDisplay: Double,
    val valueLabel: String,
    val xLabel: String,
    val detailSummary: String
)

@Composable
private fun OneRepMaxLineChart(
    points: List<OneRmPlotPoint>,
    selectedIndex: Int,
    onSelectPoint: (Int) -> Unit,
    language: AppLanguage
) {
    if (points.isEmpty()) return
    val colors = LocalKumaColors.current
    val count = points.size
    val values = points.map { it.valueDisplay.takeIf { v -> v.isFinite() && v >= 0.0 } ?: 0.0 }
    val rawMin = values.minOrNull() ?: 0.0
    val rawMax = values.maxOrNull() ?: 1.0
    val span = rawMax - rawMin
    val yMin = if (span < 0.25) (rawMin * 0.85).coerceAtLeast(0.0) else (rawMin - span * 0.25).coerceAtLeast(0.0)
    val yMax = if (span < 0.25) (rawMax * 1.15).coerceAtLeast(yMin + 1.0) else (rawMax + span * 0.25).coerceAtLeast(yMin + 1.0)
    val yMid = (yMax + yMin) / 2.0

    val plotHeight = 140.dp
    val topPad = 24.dp
    val bottomPad = 14.dp
    val horizontalSlotPadding = when {
        count <= 1 -> 0.dp
        count == 2 -> 28.dp
        count == 3 -> 12.dp
        else -> 4.dp
    }

    val accentColor = colors.accentChart
    val gridColor = colors.border
    val inactiveDotFill = colors.textSecondary
    val innerCutoutColor = colors.canvas

    val yAxisWidth = if (KumaTheme.metrics.isUltraCompact) 36.dp else 42.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(plotHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(yAxisWidth)
                    .fillMaxHeight()
                    .padding(top = topPad - 8.dp, bottom = bottomPad - 8.dp, end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                ChartAxisTickText(formatMetricDecimal(yMax, language))
                ChartAxisTickText(formatMetricDecimal(yMid, language))
                ChartAxisTickText(formatMetricDecimal(yMin, language))
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val containerHeight = this.maxHeight
                val usableHeight = (containerHeight - topPad - bottomPad).coerceAtLeast(1.dp)
                val normalizedHeights = values.map { v ->
                    ((v - yMin) / (yMax - yMin)).toFloat().coerceIn(0f, 1f)
                }
                val animatedHeights = normalizedHeights.map { targetH ->
                    animateFloatAsState(
                        targetValue = targetH,
                        animationSpec = KumaMotion.spatialSpec()
                    ).value
                }
                val animatedDotRadii = points.indices.map { idx ->
                    animateDpAsState(
                        targetValue = if (idx == selectedIndex) 5.dp else 3.dp,
                        animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.86f, stiffness = 560f)
                    ).value
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padX = horizontalSlotPadding.toPx()
                    val topPx = topPad.toPx()
                    val bottomPx = bottomPad.toPx()
                    val usableWidthPx = (size.width - padX * 2f).coerceAtLeast(1f)
                    val usableHeightPx = (size.height - topPx - bottomPx).coerceAtLeast(1f)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))

                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val gridY = topPx + frac * usableHeightPx
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, gridY),
                            end = Offset(size.width, gridY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dash
                        )
                    }

                    val coords = animatedHeights.mapIndexed { idx, norm ->
                        val cx = padX + usableWidthPx * ((idx + 0.5f) / count)
                        val cy = topPx + (1f - norm) * usableHeightPx
                        Offset(cx, cy)
                    }

                    if (coords.size >= 2) {
                        val strokePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                lineTo(coords[i].x, coords[i].y)
                            }
                        }
                        drawPath(
                            path = strokePath,
                            color = accentColor,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    coords.forEachIndexed { idx, center ->
                        val active = idx == selectedIndex
                        val rPx = animatedDotRadii[idx].toPx()
                        if (active) {
                            drawCircle(
                                color = accentColor,
                                radius = rPx,
                                center = center
                            )
                        } else {
                            drawCircle(
                                color = innerCutoutColor,
                                radius = rPx + 1.5.dp.toPx(),
                                center = center
                            )
                            drawCircle(
                                color = inactiveDotFill,
                                radius = rPx,
                                center = center
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalSlotPadding)
                ) {
                    points.forEachIndexed { idx, pt ->
                        val active = idx == selectedIndex
                        val dotTopDp = topPad + usableHeight * (1f - animatedHeights[idx])
                        val labelYDp = (dotTopDp - 22.dp).coerceAtLeast(2.dp)
                        val labelColor = animateColorAsState(
                            targetValue = if (active) colors.accentText else colors.textSecondary,
                            animationSpec = KumaMotion.effectsSpec(170)
                        ).value

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onSelectPoint(idx) },
                            contentAlignment = Alignment.TopCenter
                        ) {
                            KumaFitText(
                                text = pt.valueLabel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = labelYDp),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                minFontSize = 7.5.sp,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = labelColor
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = yAxisWidth + horizontalSlotPadding, end = horizontalSlotPadding)
        ) {
            points.forEachIndexed { idx, pt ->
                val active = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { onSelectPoint(idx) },
                    contentAlignment = Alignment.TopCenter
                ) {
                    KumaFitText(
                        text = pt.xLabel,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        minFontSize = 8.sp,
                        preventMidWordBreak = true,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontFeatureSettings = "tnum",
                            color = if (active) colors.accentText else colors.textSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}

private fun effectiveOneRmKg(pr: PersonalRecord): Double {
    if (pr.isTimedPr || com.bearbones.kumalift.domain.model.PersonalRecord.isTimedPrTier(pr.prTier)) return 0.0
    val raw = if (pr.estimated1RmKg > 0.0) pr.estimated1RmKg else pr.weightKg
    return raw.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
}

private fun localizedPrTierLabel(tier: String, s: AppStrings): String = when {
    com.bearbones.kumalift.domain.model.PersonalRecord.isTimedPrTier(tier) -> s.bestDurationPrLabel
    tier == "Max Reps PR" -> s.maxRepsPrLabel
    tier == "e1RM PR" -> s.estimatedOneRmLabel
    tier == "Set Vol PR" -> s.bestSetVolumeTab
    else -> tier.ifBlank { s.prBadge }
}

private fun formatMetricDecimal(value: Double, language: AppLanguage): String =
    NumberFormatUtils.formatDecimal(value, language, decimals = 1, trimTrailingZeros = true)

@Composable
private fun GroupedPersonalRecordsSection(
    groups: List<PrExerciseGroup>,
    weightUnit: WeightUnit,
    language: AppLanguage,
    resolvePrEquipment: (PersonalRecord) -> Equipment? = { null }
) {
    val expandedState = remember { mutableStateMapOf<String, Boolean>() }
    Column(modifier = Modifier.fillMaxWidth()) {
        HairlineDivider()
        groups.forEachIndexed { idx, group ->
            val key = group.exerciseId.ifBlank { "${group.exerciseName}_$idx" }
            val isExpanded = expandedState[key] ?: (idx == 0)
            GroupedPersonalRecordRow(
                group = group,
                isExpanded = isExpanded,
                onToggleExpand = { expandedState[key] = !isExpanded },
                weightUnit = weightUnit,
                language = language,
                resolvePrEquipment = resolvePrEquipment
            )
        }
    }
}

@Composable
private fun GroupedPersonalRecordRow(
    group: PrExerciseGroup,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    weightUnit: WeightUnit,
    language: AppLanguage,
    resolvePrEquipment: (PersonalRecord) -> Equipment? = { null }
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
    val bestOneRmText = formatMetricDecimal(UnitConverters.toDisplayWeight(group.bestOneRmKg, weightUnit), language)

    Column(modifier = Modifier.fillMaxWidth()) {
        HairlineRow(
            minHeight = 64.dp,
            showDivider = !isExpanded,
            contentPadding = PaddingValues(vertical = 14.dp),
            onClick = onToggleExpand
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = group.exerciseName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val summaryLine = if (group.bestOneRmKg > 0.0) {
                    "${s.prRecordsCountBadge(group.totalAchievements)} · ${s.prBestOneRmSummary("$bestOneRmText $unitLabel")}"
                } else {
                    s.prRecordsCountBadge(group.totalAchievements)
                }
                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colors.textSecondary,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val chevronRotation = animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.88f, stiffness = 500f)
            ).value
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) s.prCollapseDetailsDesc else s.prExpandDetailsDesc,
                tint = colors.accentText,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }

        KumaAnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp)
            ) {
                group.weightGroups.forEach { weightGroup ->
                    val weightFormatted = formatMetricDecimal(
                        UnitConverters.toDisplayWeight(weightGroup.weightKg, weightUnit),
                        language
                    )
                    weightGroup.records.forEach { record ->
                        val dateText = FitnessHistoryOrganizer.formatFullDateWithYear(
                            epochMs = record.dateAchievedEpochMs,
                            fallback = record.dateAchieved,
                            s = s
                        )
                        val leftText = if (record.isTimedPr) {
                            val tierLabel = localizedPrTierLabel(record.prTier, s)
                            s.durationRecordSummary(record.durationSeconds ?: 0, tierLabel, dateText)
                        } else {
                            s.repRecordSummary(record.reps, localizedPrTierLabel(record.prTier, s), dateText)
                        }
                        val recordImplSuffix = formatPrImplementSuffix(
                            equipment = resolvePrEquipment(record),
                            implementCount = record.implementCount,
                            strings = s,
                            fallbackExerciseName = record.exerciseName
                        )
                        val rightText = when {
                            record.isTimedPr && record.weightKg > 0.0 -> "$weightFormatted $unitLabel$recordImplSuffix · ${s.secondsShort(record.durationSeconds ?: 0)}"
                            record.isTimedPr -> s.secondsShort(record.durationSeconds ?: 0)
                            record.isBodyweightRepsPr -> "${record.reps} ${s.repsAbbrev}"
                            else -> "$weightFormatted $unitLabel$recordImplSuffix"
                        }
                        HairlineRow(
                            minHeight = 52.dp,
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Text(
                                text = leftText,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.textSecondary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            KumaFitText(
                                text = rightText,
                                maxLines = 1,
                                minFontSize = 10.sp,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.accentText,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
