package com.bearbones.kumalift.features.library

import androidx.compose.animation.AnimatedContent
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.KumaAnimatedMetricContent
import com.bearbones.kumalift.core.designsystem.KumaBadge
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaSessionBarChart
import com.bearbones.kumalift.core.designsystem.KumaSessionBarItem
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.buildDistinctChartDateLabels
import com.bearbones.kumalift.core.designsystem.formatCompactChartValue
import com.bearbones.kumalift.core.designsystem.formatIntegerChartValue
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaLottie
import com.bearbones.kumalift.core.designsystem.KumaLottieAsset
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.formatPrImplementSuffix
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.domain.model.DateFormatPreference
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.Workout
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import com.bearbones.kumalift.core.health.HealthSyncManager
import com.bearbones.kumalift.domain.model.AthleteSex
import com.bearbones.kumalift.domain.model.HealthBodySyncCoordinator
import com.bearbones.kumalift.domain.model.StrengthLevelEvaluator
import com.bearbones.kumalift.domain.model.StrengthTier
import kotlinx.coroutines.launch
import com.bearbones.kumalift.core.localization.localizedEquipmentDetail
import com.bearbones.kumalift.core.localization.localizedMuscleSubtitle
import com.bearbones.kumalift.core.localization.localizedSecondaryMuscles
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.OneRepMaxCalculator
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.VolumeCalculator
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.OneRepMaxFormula
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.TrainingGoalConfig
import com.bearbones.kumalift.domain.model.WeightUnit
import androidx.compose.runtime.collectAsState

enum class ExerciseDetailTab {
    SUMMARY,
    HOW_TO
}

enum class MetricSwitcherType {
    HEAVIEST_WEIGHT,
    ONE_REP_MAX,
    BEST_SET_VOLUME,
    HOLD_DURATION
}

data class ExerciseDetailChartSeries(
    val bars: List<KumaSessionBarItem>,
    val averageDisplay: Double
)

fun buildExerciseDetailChartSeries(
    exercise: Exercise,
    completedWorkouts: List<Workout>,
    metric: MetricSwitcherType,
    calcSettings: CalculationSettings = CalculationSettings(),
    userBodyweightKg: Double? = null,
    weightUnit: WeightUnit = WeightUnit.KG,
    language: AppLanguage = AppLanguage.SYSTEM,
    dateFormat: DateFormatPreference = DateFormatPreference.SYSTEM,
    strings: AppStrings
): ExerciseDetailChartSeries {
    val sessions = completedWorkouts
        .asSequence()
        .mapNotNull { workout ->
            val sets = workout.exercises
                .filter { it.exercise.id == exercise.id }
                .flatMap { it.sets }
                .filter { it.isCompleted }
            if (sets.isEmpty()) return@mapNotNull null

            val epoch = workout.endTimeEpochMs ?: workout.startTimeEpochMs
            when (metric) {
                MetricSwitcherType.HOLD_DURATION -> {
                    val timedSets = sets.filter { (it.durationSeconds ?: 0) > 0 }
                    val bestSec = timedSets.maxOfOrNull { it.durationSeconds ?: 0 } ?: return@mapNotNull null
                    Triple(epoch, bestSec.toDouble(), bestSec to null as com.bearbones.kumalift.domain.model.SetLog?)
                }
                MetricSwitcherType.HEAVIEST_WEIGHT -> {
                    val repOrWeightedSets = if (exercise.isIsometricTimed()) {
                        sets.filter { it.weightKg.isFinite() && it.weightKg > 0.0 }
                    } else {
                        sets.filter { !it.isTimedSet && (it.reps ?: 0) > 0 }
                    }
                    if (repOrWeightedSets.isEmpty()) return@mapNotNull null
                    val nonWarmups = repOrWeightedSets.filter { it.setType != SetType.WARMUP }.ifEmpty { repOrWeightedSets }
                    val bestSet = nonWarmups.maxWithOrNull(
                        compareBy({ it.weightKg }, { it.effectiveImplementCount }, { it.reps ?: 0 }, { it.durationSeconds ?: 0 })
                    ) ?: return@mapNotNull null
                    val disp = UnitConverters.toDisplayWeight(bestSet.weightKg, weightUnit)
                    Triple(epoch, disp, 0 to bestSet)
                }
                MetricSwitcherType.ONE_REP_MAX -> {
                    val eligible = sets.filter {
                        !it.isTimedSet &&
                            it.setType != SetType.WARMUP &&
                            it.weightKg.isFinite() &&
                            it.weightKg > 0.0 &&
                            (it.reps ?: 0) in 1..calcSettings.maxRepsForEstimate
                    }
                    val best1RmKg = eligible.maxOfOrNull { set ->
                        OneRepMaxCalculator.calculate(
                            weightKg = set.weightKg,
                            reps = set.reps ?: 0,
                            formula = calcSettings.oneRepMaxFormula,
                            maxReps = calcSettings.maxRepsForEstimate
                        )
                    }?.takeIf { it.isFinite() && it > 0.0 } ?: return@mapNotNull null
                    val disp = UnitConverters.toDisplayWeight(best1RmKg, weightUnit)
                    Triple(epoch, disp, 0 to null)
                }
                MetricSwitcherType.BEST_SET_VOLUME -> {
                    val eligible = sets.filter {
                        !it.isTimedSet &&
                            VolumeCalculator.isSetIncluded(it.setType, calcSettings) &&
                            (it.reps ?: 0) > 0
                    }
                    val bestVolKg = eligible.maxOfOrNull { set ->
                        VolumeCalculator.effectiveSetVolumeKg(
                            set = set,
                            equipment = exercise.equipment,
                            calcSettings = calcSettings,
                            userBodyweightKg = userBodyweightKg
                        )
                    }?.takeIf { it.isFinite() && it > 0.0 } ?: return@mapNotNull null
                    val disp = UnitConverters.toDisplayWeight(bestVolKg, weightUnit)
                    Triple(epoch, disp, 0 to null)
                }
            }
        }
        .sortedBy { it.first }
        .toList()
        .takeLast(8)

    if (sessions.isEmpty()) {
        return ExerciseDetailChartSeries(bars = emptyList(), averageDisplay = 0.0)
    }

    val xLabels = buildDistinctChartDateLabels(
        epochs = sessions.map { it.first },
        fallbacks = List(sessions.size) { strings.todayShortLabel },
        pref = dateFormat,
        language = language,
        todayFallback = strings.todayShortLabel
    )
    val unitStr = if (weightUnit == WeightUnit.LB) strings.unitLb else strings.unitKg

    val bars = sessions.mapIndexed { idx, (_, valueDisplay, extra) ->
        val dateLabel = xLabels[idx]
        when (metric) {
            MetricSwitcherType.HOLD_DURATION -> {
                val sec = extra.first
                KumaSessionBarItem(
                    valueDisplay = valueDisplay,
                    compactValueLabel = strings.secondsShort(sec),
                    xLabel = dateLabel,
                    detailSummary = "$dateLabel · ${strings.bestDurationPrLabel}: ${strings.secondsShort(sec)}"
                )
            }
            MetricSwitcherType.HEAVIEST_WEIGHT -> {
                val bestSet = extra.second
                val formattedVal = NumberFormatUtils.formatDecimal(valueDisplay, language, 1, trimTrailingZeros = true)
                val implSuffix = if (bestSet != null && exercise.allowsMultipleImplements) {
                    formatPrImplementSuffix(exercise.equipment, bestSet.effectiveImplementCount, strings, exercise.name)
                } else ""
                val repSuffix = bestSet?.reps?.takeIf { it > 0 }?.let { " × $it ${strings.repsAbbrev}" }
                    ?: bestSet?.durationSeconds?.takeIf { it > 0 }?.let { " · ${strings.secondsShort(it)}" }
                    ?: ""
                KumaSessionBarItem(
                    valueDisplay = valueDisplay,
                    compactValueLabel = formattedVal,
                    xLabel = dateLabel,
                    detailSummary = "$dateLabel · $formattedVal $unitStr$implSuffix$repSuffix"
                )
            }
            MetricSwitcherType.ONE_REP_MAX -> {
                val formattedVal = NumberFormatUtils.formatDecimal(valueDisplay, language, 1, trimTrailingZeros = true)
                KumaSessionBarItem(
                    valueDisplay = valueDisplay,
                    compactValueLabel = formattedVal,
                    xLabel = dateLabel,
                    detailSummary = "$dateLabel · ${strings.oneRepMaxTab}: $formattedVal $unitStr"
                )
            }
            MetricSwitcherType.BEST_SET_VOLUME -> {
                val compact = formatCompactChartValue(valueDisplay, language)
                val full = formatIntegerChartValue(valueDisplay, language)
                KumaSessionBarItem(
                    valueDisplay = valueDisplay,
                    compactValueLabel = compact,
                    xLabel = dateLabel,
                    detailSummary = "$dateLabel · ${strings.bestSetVolumeTab}: $full $unitStr"
                )
            }
        }
    }

    val averageDisplay = bars.map { it.valueDisplay }.average().takeIf { it.isFinite() } ?: 0.0
    return ExerciseDetailChartSeries(bars = bars, averageDisplay = averageDisplay)
}

data class ExerciseDetailPrMetrics(
    val heaviestWeightKg: Double?,
    val estimated1RmKg: Double?,
    val bestSetVolumeKg: Double?,
    val maxReps: Int? = null,
    val bestDurationSeconds: Int? = null,
    val heaviestWeightByImplement: Map<Int, Double> = emptyMap()
)

fun resolveExerciseDetailPrMetrics(
    exercise: Exercise,
    livePrs: List<com.bearbones.kumalift.domain.model.PersonalRecord>,
    formula: OneRepMaxFormula,
    maxRepsForEstimate: Int,
    calcSettings: CalculationSettings = CalculationSettings(),
    userBodyweightKg: Double? = null
): ExerciseDetailPrMetrics {
    val matching = livePrs.filter { it.exerciseId == exercise.id }
    val staticWeightKg = exercise.currentPrWeightKg?.takeIf { it.isFinite() && it > 0.0 }
    val staticReps = (exercise.currentPrReps ?: 1).coerceAtLeast(1)

    val repsMatching = matching.filter { !it.isTimedPr && !com.bearbones.kumalift.domain.model.PersonalRecord.isTimedPrTier(it.prTier) }
    val heaviestByImpl = if (exercise.allowsMultipleImplements) {
        val grouped = repsMatching
            .filter { it.weightKg.isFinite() && it.weightKg > 0.0 }
            .groupBy { it.implementCount.coerceIn(1, 2) }
            .mapValues { (_, list) -> list.maxOf { it.weightKg } }
            .toMutableMap()
        if (staticWeightKg != null) {
            grouped[1] = maxOf(grouped[1] ?: 0.0, staticWeightKg)
        }
        grouped.toList().sortedBy { it.first }.toMap()
    } else emptyMap()
    val heaviest = listOfNotNull(
        repsMatching.maxOfOrNull { it.weightKg }?.takeIf { it.isFinite() && it > 0.0 },
        staticWeightKg
    ).maxOrNull()

    val staticE1rm = staticWeightKg?.let { kg ->
        OneRepMaxCalculator.calculate(
            weightKg = kg,
            reps = staticReps,
            formula = formula,
            maxReps = maxRepsForEstimate
        ).takeIf { it.isFinite() && it > 0.0 }
    }
    val bestLiveE1rm = repsMatching
        .map { it.estimated1RmKg }
        .filter { it.isFinite() && it > 0.0 }
        .maxOrNull()
    val est1rm = listOfNotNull(bestLiveE1rm, staticE1rm).maxOrNull()

    val bestSetVol = listOfNotNull(
        repsMatching.maxOfOrNull {
            VolumeCalculator.effectiveSetVolumeKg(
                equipment = exercise.equipment,
                setWeightKg = it.weightKg,
                reps = it.reps,
                calcSettings = calcSettings,
                userBodyweightKg = userBodyweightKg,
                implementCount = it.implementCount
            )
        }?.takeIf { it.isFinite() && it > 0.0 },
        staticWeightKg?.let { it * staticReps }
    ).maxOrNull()

    val maxBwReps = listOfNotNull(
        matching.filter { !it.isTimedPr && it.weightKg <= 0.0 }.maxOfOrNull { it.reps }?.takeIf { it > 0 },
        if (exercise.currentPrWeightKg == 0.0) exercise.currentPrReps?.takeIf { it > 0 } else null
    ).maxOrNull()

    val bestDuration = matching
        .filter { it.isTimedPr }
        .mapNotNull { it.durationSeconds }
        .filter { it > 0 }
        .maxOrNull()

    return ExerciseDetailPrMetrics(
        heaviestWeightKg = heaviest,
        estimated1RmKg = est1rm,
        bestSetVolumeKg = bestSetVol,
        maxReps = maxBwReps,
        bestDurationSeconds = bestDuration,
        heaviestWeightByImplement = heaviestByImpl
    )
}

fun formatHeaviestWeightMetricDisplay(
    exercise: Exercise,
    prMetrics: ExerciseDetailPrMetrics,
    weightUnit: WeightUnit,
    language: AppLanguage,
    strings: AppStrings
): String {
    val unitLabel = if (weightUnit == WeightUnit.LB) strings.unitLb else strings.unitKg
    if (exercise.allowsMultipleImplements && prMetrics.heaviestWeightByImplement.isNotEmpty()) {
        return prMetrics.heaviestWeightByImplement.entries
            .sortedBy { it.key }
            .joinToString(" · ") { (impl, kg) ->
                val disp = UnitConverters.toDisplayWeight(kg, weightUnit)
                val formatted = NumberFormatUtils.formatDecimal(disp, language, 1, trimTrailingZeros = true)
                val implSuffix = formatPrImplementSuffix(exercise.equipment, impl, strings, exercise.name)
                "$formatted $unitLabel$implSuffix"
            }
    }
    return prMetrics.heaviestWeightKg?.let { kg ->
        val disp = UnitConverters.toDisplayWeight(kg, weightUnit)
        "${NumberFormatUtils.formatDecimal(disp, language, 1, trimTrailingZeros = true)} $unitLabel"
    } ?: "—"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailScreen(
    exercise: Exercise,
    settingsRepository: SettingsRepository? = null,
    personalRecordRepository: com.bearbones.kumalift.data.repository.PersonalRecordRepository? = null,
    workoutRepository: WorkoutRepository? = null,
    initialTab: ExerciseDetailTab = ExerciseDetailTab.SUMMARY,
    onNavigateBack: () -> Unit,
    onAddExercise: (() -> Unit)? = null,
    onEditExercise: (() -> Unit)? = null,
    onDeleteExercise: (() -> Unit)? = null,
    onSaveNote: ((String) -> Unit)? = null
) {
    val s = LocalStrings.current
    val userSettings = settingsRepository?.settings?.collectAsState()?.value
    val allPrs by (personalRecordRepository?.personalRecords ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }).collectAsState()
    val completedWorkouts by (workoutRepository?.completedWorkouts ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }).collectAsState()
    var selectedTab by rememberSaveable(exercise.id, initialTab) { mutableStateOf(initialTab) }
    var selectedMetric by rememberSaveable(exercise.id, exercise.loggingType) {
        mutableStateOf(
            if (exercise.isIsometricTimed()) MetricSwitcherType.HOLD_DURATION else MetricSwitcherType.HEAVIEST_WEIGHT
        )
    }
    var showNoteDialog by rememberSaveable { mutableStateOf(false) }
    var currentNote by remember(exercise.pinnedNote) { mutableStateOf(exercise.pinnedNote) }
    var showHelpDialog by remember { mutableStateOf<String?>(null) }
    var showTipDialog by rememberSaveable { mutableStateOf(false) }
    var showStrengthProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val steps = remember(exercise, s) {
        exercise.getEffectiveSteps(s)
    }

    val colors = LocalKumaColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KumaColors.CanvasLowest)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KumaColors.SurfaceDim)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KumaColors.SurfaceContainer)
                        .clickable(onClick = onNavigateBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.back,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        fontSize = 17.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )

                if (onDeleteExercise != null && exercise.isCustomExercise) {
                    Box(
                        modifier = Modifier
                            .padding(end = if (onEditExercise != null || onAddExercise != null) 8.dp else 0.dp)
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KumaColors.SurfaceContainer)
                            .clickable { showDeleteConfirmDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = s.deleteExerciseButton,
                            tint = colors.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (onEditExercise != null) {
                    Box(
                        modifier = Modifier
                            .padding(end = if (onAddExercise != null) 8.dp else 0.dp)
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KumaColors.SurfaceContainer)
                            .clickable(onClick = onEditExercise),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = s.edit,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (onAddExercise != null) {
                    Button(
                        onClick = onAddExercise,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentFill,
                            contentColor = colors.onAccentFill
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(s.add, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp))
                    }
                }
            }

            // Top Tab Navigation: Summary | How to
            TabRow(
                selectedTabIndex = if (selectedTab == ExerciseDetailTab.SUMMARY) 0 else 1,
                containerColor = KumaColors.SurfaceDim,
                contentColor = colors.accentText,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[if (selectedTab == ExerciseDetailTab.SUMMARY) 0 else 1]),
                        color = colors.accentText,
                        height = 3.dp
                    )
                },
                divider = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(KumaColors.SurfaceContainer)
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == ExerciseDetailTab.SUMMARY,
                    onClick = { selectedTab = ExerciseDetailTab.SUMMARY },
                    text = {
                        Text(
                            text = s.summaryTab,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selectedTab == ExerciseDetailTab.SUMMARY) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == ExerciseDetailTab.SUMMARY) colors.accentText else colors.textSecondary
                            )
                        )
                    }
                )
                Tab(
                    selected = selectedTab == ExerciseDetailTab.HOW_TO,
                    onClick = { selectedTab = ExerciseDetailTab.HOW_TO },
                    text = {
                        Text(
                            text = s.howToTab,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selectedTab == ExerciseDetailTab.HOW_TO) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == ExerciseDetailTab.HOW_TO) colors.accentText else colors.textSecondary
                            )
                        )
                    }
                )
            }

            // Scrollable Content with smooth directional tab transitions
            val reducedMotion = LocalKumaReducedMotion.current
            val bottomClearance = rememberKumaBottomScrollClearance(24.dp)
            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    KumaMotion.subtleStepTransform(
                        forward = targetState == ExerciseDetailTab.HOW_TO,
                        reducedMotion = reducedMotion
                    )
                }
            ) { currentTab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomClearance)
            ) {
                // Shared Visual Animation on Top (matching exercises-dataset GIF/video player)
                item {
                    ExerciseVisualAnimation(
                        exercise = exercise,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                when (currentTab) {
                    ExerciseDetailTab.SUMMARY -> {
                        // Exercise Header & Target Muscles
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp)
                            ) {
                                Text(
                                    text = exercise.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.textPrimary
                                    )
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = s.targetMuscleLabel(exercise.localizedMuscleSubtitle(s)),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.textSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )

                                val secondaryStr = exercise.localizedSecondaryMuscles(s)

                                Text(
                                    text = s.secondaryMusclesLabel(secondaryStr),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.textSecondary
                                    )
                                )

                                if (exercise.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = s.exerciseDescriptionHeader,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.accentText,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = exercise.description,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.textPrimary.copy(alpha = 0.9f),
                                            lineHeight = 20.sp
                                        )
                                    )
                                }
                            }
                        }

                        // Guidance Tip Banner (Lightbulb)
                        item {
                            val equipmentStr = exercise.localizedEquipmentDetail(s)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KumaColors.SurfaceDim)
                                    .clickable { showTipDialog = true }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lightbulb,
                                        contentDescription = null,
                                        tint = colors.info,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = s.howToLogEquipmentTitle(equipmentStr.lowercase()),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }

                        // Adaptive Training Goal Recommendation Card
                        item {
                            val userSettings = settingsRepository?.settings?.collectAsState()?.value
                            val currentGoal = userSettings?.profile?.goal ?: TrainingGoal.GENERAL
                            val goalRec = remember(currentGoal, s) {
                                TrainingGoalConfig.getConfig(currentGoal, s)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp)
                            ) {
                                KumaCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    backgroundColor = KumaColors.SurfaceContainerLow,
                                    cornerRadius = 14.dp
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = s.trainingGoalTitle.uppercase(),
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.accentText,
                                                    letterSpacing = 0.5.sp
                                                )
                                            )
                                            KumaBadge(text = goalRec.phaseLabel)
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Text(
                                            text = goalRec.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary
                                            )
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Metric Pills: Sets, Reps, Rest, RPE (2x2 balanced grid)
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(IntrinsicSize.Max),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(KumaColors.SurfaceContainer)
                                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        KumaFitText(
                                                            text = s.setColumnHeader,
                                                            modifier = Modifier.fillMaxWidth(),
                                                            maxLines = 1,
                                                            minFontSize = 9.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = KumaColors.TextMuted
                                                        )
                                                        KumaFitText(
                                                            text = goalRec.setsRangeText,
                                                            modifier = Modifier.fillMaxWidth(),
                                                            maxLines = 1,
                                                            minFontSize = 9.5.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                color = colors.textPrimary
                                                            )
                                                        )
                                                    }
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(KumaColors.SurfaceContainer)
                                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val isTimedExercise = exercise.isIsometricTimed()
                                                    val secUnit = if (s.minAbbrev == "mnt") "dtk" else "sec"
                                                    val timedRangeText = when (currentGoal) {
                                                        TrainingGoal.STRENGTH -> "20–30 $secUnit"
                                                        TrainingGoal.ENDURANCE -> "45–60+ $secUnit"
                                                        else -> "30–45 $secUnit"
                                                    }
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        KumaFitText(
                                                            text = if (isTimedExercise) s.timeColumnHeader else s.repsColumnHeader,
                                                            modifier = Modifier.fillMaxWidth(),
                                                            maxLines = 1,
                                                            minFontSize = 9.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = KumaColors.TextMuted
                                                        )
                                                        KumaFitText(
                                                            text = if (isTimedExercise) timedRangeText else goalRec.repsRangeText,
                                                            modifier = Modifier.fillMaxWidth(),
                                                            maxLines = 1,
                                                            minFontSize = 9.5.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                color = colors.textPrimary
                                                            )
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(IntrinsicSize.Max),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(KumaColors.SurfaceContainer)
                                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        KumaFitText(
                                                            text = s.targetRestStat,
                                                            modifier = Modifier.fillMaxWidth(),
                                                            maxLines = 1,
                                                            minFontSize = 9.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = KumaColors.TextMuted
                                                        )
                                                        KumaFitText(
                                                            text = goalRec.restRangeText,
                                                            modifier = Modifier.fillMaxWidth(),
                                                            maxLines = 1,
                                                            minFontSize = 9.5.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                color = colors.textPrimary
                                                            )
                                                        )
                                                    }
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(KumaColors.SurfaceContainer)
                                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        KumaFitText(
                                                            text = s.targetLabel,
                                                            modifier = Modifier.fillMaxWidth(),
                                                            maxLines = 1,
                                                            minFontSize = 9.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = KumaColors.TextMuted
                                                        )
                                                        KumaFitText(
                                                            text = goalRec.targetRpe,
                                                            modifier = Modifier.fillMaxWidth(),
                                                            maxLines = 1,
                                                            minFontSize = 9.5.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                color = colors.textPrimary
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Text(
                                            text = goalRec.progressionPrinciple,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = colors.textSecondary,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // Analytics Chart Widget with Metric Toggle Pills
                        item {
                            val chartWeightUnit = userSettings?.units?.weightUnit ?: WeightUnit.KG
                            val chartLanguage = userSettings?.appearance?.language ?: AppLanguage.SYSTEM
                            val chartDateFormat = userSettings?.units?.dateFormat ?: DateFormatPreference.SYSTEM
                            val chartCalcSettings = userSettings?.calculations ?: CalculationSettings()
                            val chartBodyweightKg = userSettings?.profile?.bodyweightKg
                            val metricOptions = remember(exercise.id, exercise.loggingType, completedWorkouts, s) {
                                if (exercise.isIsometricTimed()) {
                                    val hasWeightedSets = completedWorkouts.any { w ->
                                        w.exercises.any { we ->
                                            we.exercise.id == exercise.id && we.sets.any { it.isCompleted && it.weightKg > 0.0 }
                                        }
                                    }
                                    buildList {
                                        add(MetricSwitcherType.HOLD_DURATION to s.bestDurationPrLabel)
                                        if (hasWeightedSets) {
                                            add(MetricSwitcherType.HEAVIEST_WEIGHT to s.heaviestWeightTab)
                                        }
                                    }
                                } else {
                                    listOf(
                                        MetricSwitcherType.HEAVIEST_WEIGHT to s.heaviestWeightTab,
                                        MetricSwitcherType.ONE_REP_MAX to s.oneRepMaxTab,
                                        MetricSwitcherType.BEST_SET_VOLUME to s.bestSetVolumeTab
                                    )
                                }
                            }
                            val effectiveMetric = if (metricOptions.any { it.first == selectedMetric }) {
                                selectedMetric
                            } else {
                                metricOptions.first().first
                            }
                            val chartSeries = remember(
                                exercise,
                                completedWorkouts,
                                effectiveMetric,
                                chartCalcSettings,
                                chartBodyweightKg,
                                chartWeightUnit,
                                chartLanguage,
                                chartDateFormat,
                                s
                            ) {
                                buildExerciseDetailChartSeries(
                                    exercise = exercise,
                                    completedWorkouts = completedWorkouts,
                                    metric = effectiveMetric,
                                    calcSettings = chartCalcSettings,
                                    userBodyweightKg = chartBodyweightKg,
                                    weightUnit = chartWeightUnit,
                                    language = chartLanguage,
                                    dateFormat = chartDateFormat,
                                    strings = s
                                )
                            }
                            var selectedChartBarIdx by remember(exercise.id, effectiveMetric, chartSeries.bars.size) {
                                mutableStateOf((chartSeries.bars.size - 1).coerceAtLeast(0))
                            }
                            val clampedBarIdx = if (chartSeries.bars.isNotEmpty()) {
                                selectedChartBarIdx.coerceIn(0, chartSeries.bars.lastIndex)
                            } else 0

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp)
                            ) {
                                KumaCard(modifier = Modifier.fillMaxWidth()) {
                                    if (chartSeries.bars.isEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                                contentDescription = null,
                                                tint = colors.textSecondary.copy(alpha = 0.4f),
                                                modifier = Modifier.size(44.dp)
                                            )

                                            Spacer(modifier = Modifier.height(10.dp))

                                            Text(
                                                text = s.noWorkoutLogsYet,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = colors.textSecondary
                                                )
                                            )
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp)
                                        ) {
                                            KumaSessionBarChart(
                                                bars = chartSeries.bars,
                                                avgDisplay = chartSeries.averageDisplay,
                                                selectedIndex = clampedBarIdx,
                                                onSelectBar = { selectedChartBarIdx = it },
                                                language = chartLanguage
                                            )

                                            chartSeries.bars.getOrNull(clampedBarIdx)?.let { activeBar ->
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
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    metricOptions.forEach { (metric, label) ->
                                        val isSelected = effectiveMetric == metric
                                        Box(
                                            modifier = Modifier
                                                .clip(PillShape)
                                                .background(if (isSelected) colors.accentFill else KumaColors.SurfaceDim)
                                                .clickable { selectedMetric = metric }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                softWrap = false,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) colors.onAccentFill else colors.textSecondary
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Personal Records Section
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = colors.gold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = s.personalRecordsSection,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary
                                            )
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { showHelpDialog = s.prHelpDialog },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                            contentDescription = s.prHelpContentDesc,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                val weightUnit = userSettings?.units?.weightUnit ?: WeightUnit.KG
                                val language = userSettings?.appearance?.language ?: AppLanguage.SYSTEM
                                val calcSettings = userSettings?.calculations ?: CalculationSettings()
                                val oneRmFormula = calcSettings.oneRepMaxFormula
                                val maxRepsEst = calcSettings.maxRepsForEstimate
                                val userBwKg = userSettings?.profile?.bodyweightKg
                                val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
                                val prMetrics = remember(exercise, allPrs, calcSettings, userBwKg) {
                                    resolveExerciseDetailPrMetrics(exercise, allPrs, oneRmFormula, maxRepsEst, calcSettings, userBwKg)
                                }
                                val prWeight = formatHeaviestWeightMetricDisplay(
                                    exercise = exercise,
                                    prMetrics = prMetrics,
                                    weightUnit = weightUnit,
                                    language = language,
                                    strings = s
                                )
                                val pr1rm = prMetrics.estimated1RmKg?.let { est1rmKg ->
                                    val disp = UnitConverters.toDisplayWeight(est1rmKg, weightUnit)
                                    "${NumberFormatUtils.formatDecimal(disp, language, 1, trimTrailingZeros = true)} $unitLabel"
                                } ?: "—"
                                val bestSetVol = prMetrics.bestSetVolumeKg?.let { volKg ->
                                    val disp = UnitConverters.toDisplayWeight(volKg, weightUnit)
                                    "${NumberFormatUtils.formatDecimal(disp, language, 1, trimTrailingZeros = true)} $unitLabel"
                                } ?: "—"

                                PrMetricRow(label = s.heaviestWeightTab, value = prWeight)
                                Spacer(modifier = Modifier.height(10.dp))
                                PrMetricRow(label = s.oneRepMaxTab, value = pr1rm)
                                Spacer(modifier = Modifier.height(10.dp))
                                PrMetricRow(label = s.bestSetVolumeTab, value = bestSetVol)
                                if (exercise.isIsometricTimed() || prMetrics.bestDurationSeconds != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    PrMetricRow(
                                        label = s.bestDurationPrLabel,
                                        value = prMetrics.bestDurationSeconds?.let { s.secondsShort(it) } ?: "—"
                                    )
                                } else if (exercise.equipment == com.bearbones.kumalift.domain.model.Equipment.BODYWEIGHT || prMetrics.maxReps != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    PrMetricRow(
                                        label = s.maxRepsPrLabel,
                                        value = prMetrics.maxReps?.let { "$it ${s.repsAbbrev}" } ?: "—"
                                    )
                                }
                            }
                        }

                        // Strength Level Section
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.strengthLevelTitle,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { showHelpDialog = s.strengthLevelHelpDialog },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                            contentDescription = s.strengthLevelHelpContentDesc,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                val weightUnit = userSettings?.units?.weightUnit ?: WeightUnit.KG
                                val language = userSettings?.appearance?.language ?: AppLanguage.SYSTEM
                                val oneRmFormula = userSettings?.calculations?.oneRepMaxFormula ?: OneRepMaxFormula.EPLEY
                                val maxRepsEst = userSettings?.calculations?.maxRepsForEstimate ?: 10
                                val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
                                val est1rmKg = remember(exercise, allPrs, oneRmFormula, maxRepsEst) {
                                    resolveExerciseDetailPrMetrics(exercise, allPrs, oneRmFormula, maxRepsEst).estimated1RmKg
                                }
                                val strengthAssessment = remember(
                                    exercise,
                                    userSettings?.profile,
                                    est1rmKg
                                ) {
                                    StrengthLevelEvaluator.evaluate(
                                        exercise = exercise,
                                        profile = userSettings?.profile,
                                        bestOneRepMaxKgOverride = est1rmKg
                                    )
                                }

                                val tierLabel = when (strengthAssessment.tier) {
                                    StrengthTier.BEGINNER -> s.strengthTierBeginner
                                    StrengthTier.NOVICE -> s.strengthTierNovice
                                    StrengthTier.INTERMEDIATE -> s.strengthTierIntermediate
                                    StrengthTier.ADVANCED -> s.strengthTierAdvanced
                                    StrengthTier.ELITE -> s.strengthTierElite
                                    null -> null
                                }
                                val badgeText = when (strengthAssessment.tier) {
                                    StrengthTier.BEGINNER -> "I"
                                    StrengthTier.NOVICE -> "II"
                                    StrengthTier.INTERMEDIATE -> "III"
                                    StrengthTier.ADVANCED -> "IV"
                                    StrengthTier.ELITE -> "V"
                                    null -> "${strengthAssessment.completedFieldsCount}/3"
                                }
                                val strengthSubtitle = when {
                                    tierLabel != null && strengthAssessment.estimatedOneRepMaxKg != null && strengthAssessment.bodyweightRatio != null -> {
                                        val disp1rm = UnitConverters.toDisplayWeight(strengthAssessment.estimatedOneRepMaxKg, weightUnit)
                                        val oneRmStr = "${NumberFormatUtils.formatDecimal(disp1rm, language, 1, trimTrailingZeros = true)} $unitLabel"
                                        val ratioStr = NumberFormatUtils.formatDecimal(strengthAssessment.bodyweightRatio, language, 2, trimTrailingZeros = true)
                                        s.strengthLevelSummary(tierLabel, oneRmStr, ratioStr)
                                    }
                                    strengthAssessment.isProfileComplete -> s.strengthLevelReadyNoRecords(exercise.name)
                                    else -> s.strengthLevelHint
                                }

                                KumaCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = settingsRepository != null) {
                                            showStrengthProfileDialog = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (strengthAssessment.tier != null && tierLabel != null) {
                                            KumaLottie(
                                                asset = KumaLottieAsset.TIER_BADGE,
                                                modifier = Modifier.size(56.dp),
                                                isPlaying = true,
                                                loop = false,
                                                restartKey = strengthAssessment.tier
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .sizeIn(minWidth = 46.dp, minHeight = 46.dp)
                                                    .clip(CircleShape)
                                                    .background(KumaColors.SurfaceContainer)
                                                    .border(
                                                        2.dp,
                                                        colors.accentText,
                                                        CircleShape
                                                    )
                                                    .padding(horizontal = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                KumaFitText(
                                                    text = badgeText,
                                                    maxLines = 1,
                                                    minFontSize = 9.sp,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.accentText
                                                    )
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(14.dp))

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (tierLabel != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(PillShape)
                                                        .background(colors.accentTint)
                                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                                ) {
                                                    KumaFitText(
                                                        text = "$badgeText · $tierLabel",
                                                        maxLines = 1,
                                                        minFontSize = 9.sp,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.accentTextOnTint
                                                        )
                                                    )
                                                }
                                            }
                                            Text(
                                                text = strengthSubtitle,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = colors.textPrimary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            )
                                        }

                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ExerciseDetailTab.HOW_TO -> {
                        // Title
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp)
                            ) {
                                Text(
                                    text = exercise.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.textPrimary
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (exercise.isCustomExercise) s.customInstructionsHeader else s.stepByStepHeader,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.textSecondary
                                    )
                                )
                            }
                        }

                        if (exercise.isCustomExercise && steps.isEmpty()) {
                            item {
                                KumaCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = s.noCustomInstructionsTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary
                                            )
                                        )
                                        Text(
                                            text = s.noCustomInstructionsSubtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = colors.textSecondary
                                            )
                                        )
                                        if (onEditExercise != null) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Button(
                                                onClick = onEditExercise,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.accentFill,
                                                    contentColor = colors.onAccentFill
                                                ),
                                                shape = PillShape,
                                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = s.addInstructionsButton,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Numbered Step-by-Step Instructions
                            itemsIndexed(steps) { index, stepText ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "${index + 1}.",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                            fontSize = 16.sp
                                        ),
                                        modifier = Modifier.width(28.dp)
                                    )

                                    Text(
                                        text = stepText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.textPrimary.copy(alpha = 0.9f),
                                            fontSize = 15.sp,
                                            lineHeight = 22.sp
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Pinned Exercise Notes Section
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 24.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.pinnedNoteSection,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                    )

                                    Text(
                                        text = if (currentNote.isNotBlank()) s.edit else s.add,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.accentText
                                        ),
                                        modifier = Modifier.clickable { showNoteDialog = true }
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                KumaCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showNoteDialog = true }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = null,
                                            tint = if (currentNote.isNotBlank()) colors.accentText else colors.textSecondary.copy(alpha = 0.5f),
                                            modifier = Modifier.size(36.dp)
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Text(
                                            text = if (currentNote.isNotBlank()) {
                                                currentNote
                                            } else {
                                                s.pinnedNotePlaceholder
                                            },
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = if (currentNote.isNotBlank()) colors.textPrimary else colors.textSecondary,
                                                fontSize = 14.sp
                                            ),
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    // Pinned Note Editor Dialog
    if (showNoteDialog) {
        var noteInput by rememberSaveable(currentNote) { mutableStateOf(currentNote) }
        KumaAlertDialog(
            onDismissRequest = { showNoteDialog = false },
            containerColor = colors.surface,
            modifier = Modifier.imePadding(),
            title = {
                Text(
                    text = s.pinnedNoteSection,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = s.pinnedNoteAutoHint(exercise.name),
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        BasicTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentText),
                            modifier = Modifier.fillMaxSize(),
                            decorationBox = { inner ->
                                if (noteInput.isBlank()) {
                                    Text(s.pinnedNoteInputPlaceholder, style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary.copy(alpha = 0.5f)))
                                }
                                inner()
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = noteInput.trim()
                        currentNote = cleaned
                        onSaveNote?.invoke(cleaned)
                        showNoteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    )
                ) {
                    Text(s.saveNoteButton, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
                }
            }
        )
    }

    // Help Dialog
    if (showHelpDialog != null) {
        KumaAlertDialog(
            onDismissRequest = { showHelpDialog = null },
            title = {
                Text(
                    s.infoTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            },
            text = {
                Text(
                    showHelpDialog!!,
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                )
            },
            confirmButton = {
                Button(
                    onClick = { showHelpDialog = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    )
                ) {
                    Text(s.done, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        )
    }

    // Barbell Tip Dialog
    if (showTipDialog) {
        val equipmentStr = exercise.localizedEquipmentDetail(s)
        KumaAlertDialog(
            onDismissRequest = { showTipDialog = false },
            title = {
                Text(
                    s.howToLogDialogTitle(equipmentStr),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            },
            text = {
                Text(
                    s.howToLogDialogBody(equipmentStr),
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                )
            },
            confirmButton = {
                Button(
                    onClick = { showTipDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    )
                ) {
                    Text(s.understandButton, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        )
    }

    if (showDeleteConfirmDialog && onDeleteExercise != null && exercise.isCustomExercise) {
        KumaAlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = s.deleteExerciseTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            },
            text = {
                Text(
                    text = s.deleteExerciseMessage,
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteExercise()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                ) {
                    Text(s.deleteExerciseButton, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
                }
            }
        )
    }

    // Inline Strength Profile Metrics Editor Dialog (Sex, Birth Year/Birthday, Weight)
    if (showStrengthProfileDialog && settingsRepository != null) {
        val currentSettings = userSettings ?: settingsRepository.settings.value
        val profile = currentSettings.profile
        val weightUnit = currentSettings.units.weightUnit
        val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
        val scope = rememberCoroutineScope()

        var editSex by rememberSaveable(showStrengthProfileDialog) { mutableStateOf(profile.sex) }
        var editBirthday by rememberSaveable(showStrengthProfileDialog) {
            mutableStateOf(
                profile.birthday.ifBlank { profile.birthYear?.toString().orEmpty() }
            )
        }
        var editWeight by rememberSaveable(showStrengthProfileDialog) {
            mutableStateOf(
                profile.bodyweightKg?.let { kg ->
                    val disp = UnitConverters.toDisplayWeight(kg, weightUnit)
                    if (disp == disp.toLong().toDouble()) disp.toLong().toString() else disp.toString()
                }.orEmpty()
            )
        }
        var hasWeightError by remember { mutableStateOf(false) }
        var healthPullNote by remember { mutableStateOf<String?>(null) }
        var isPullingHealth by remember { mutableStateOf(false) }

        KumaAlertDialog(
            onDismissRequest = { showStrengthProfileDialog = false },
            containerColor = colors.surface,
            modifier = Modifier.imePadding(),
            title = {
                Text(
                    text = s.strengthLevelDialogTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = s.strengthLevelDialogDesc,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )

                    Text(
                        text = s.sexFieldLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AthleteSex.MALE to s.sexMale,
                            AthleteSex.FEMALE to s.sexFemale
                        ).forEach { (sexOpt, optLabel) ->
                            val isSel = editSex == sexOpt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) colors.accentFill else colors.surfaceVariant)
                                    .border(
                                        1.dp,
                                        if (isSel) colors.accentFill else colors.border,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { editSex = sexOpt }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = optLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) colors.onAccentFill else colors.textSecondary
                                    )
                                )
                            }
                        }
                    }

                    Text(
                        text = s.birthdayFieldLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        BasicTextField(
                            value = editBirthday,
                            onValueChange = { editBirthday = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentText),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (editBirthday.isBlank()) {
                                    Text(
                                        text = s.birthYearInputHint,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.textSecondary.copy(alpha = 0.6f)
                                        )
                                    )
                                }
                                inner()
                            }
                        )
                    }

                    Text(
                        text = "${s.bodyWeightMeasureLabel} ($unitLabel)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceVariant)
                            .border(
                                1.dp,
                                if (hasWeightError) colors.error else colors.border,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        BasicTextField(
                            value = editWeight,
                            onValueChange = {
                                editWeight = it
                                hasWeightError = false
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentText),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (editWeight.isBlank()) {
                                    Text(
                                        text = if (weightUnit == WeightUnit.LB) "155" else "70",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.textSecondary.copy(alpha = 0.6f)
                                        )
                                    )
                                }
                                inner()
                            }
                        )
                    }

                    if (HealthSyncManager.hasWeightReadPermission()) {
                        OutlinedButton(
                            enabled = !isPullingHealth,
                            onClick = {
                                scope.launch {
                                    isPullingHealth = true
                                    healthPullNote = null
                                    val payload = HealthSyncManager.readLatestBodyMetrics()
                                    val wSample = payload.weightSample
                                    if (wSample != null) {
                                        val disp = UnitConverters.toDisplayWeight(wSample.value, weightUnit)
                                        editWeight = NumberFormatUtils.formatDecimal(disp, currentSettings.appearance.language, 1, trimTrailingZeros = true)
                                        hasWeightError = false
                                        val decision = HealthBodySyncCoordinator.evaluateSync(
                                            profile = profile,
                                            healthSettings = currentSettings.health,
                                            payload = payload
                                        )
                                        if (decision.autoFillWeightKg != null || decision.autoFillHeightCm != null) {
                                            settingsRepository.update { prev ->
                                                prev.copy(
                                                    profile = prev.profile.copy(
                                                        bodyweightKg = decision.autoFillWeightKg ?: prev.profile.bodyweightKg,
                                                        heightCm = decision.autoFillHeightCm ?: prev.profile.heightCm
                                                    ),
                                                    health = prev.health.copy(
                                                        lastWeightSyncRecordId = decision.syncedWeightRecordId ?: prev.health.lastWeightSyncRecordId,
                                                        lastWeightSyncEpochMs = decision.syncedWeightEpochMs ?: prev.health.lastWeightSyncEpochMs,
                                                        lastHeightSyncRecordId = decision.syncedHeightRecordId ?: prev.health.lastHeightSyncRecordId,
                                                        lastHeightSyncEpochMs = decision.syncedHeightEpochMs ?: prev.health.lastHeightSyncEpochMs
                                                    )
                                                )
                                            }
                                        }
                                    } else {
                                        healthPullNote = s.healthSyncNoNewBodyRecords
                                    }
                                    isPullingHealth = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = s.syncWeightFromHealthAction,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    healthPullNote?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedW = editWeight.trim()
                        val parsedWeightKg = if (trimmedW.isEmpty()) {
                            null
                        } else {
                            NumberFormatUtils.parseDecimalInput(trimmedW)
                                ?.takeIf { it.isFinite() && it > 0.0 && it <= 1000.0 }
                                ?.let { UnitConverters.toStorageWeightKg(it, weightUnit) }
                        }
                        if (trimmedW.isNotEmpty() && parsedWeightKg == null) {
                            hasWeightError = true
                            return@Button
                        }
                        val trimmedBirthday = editBirthday.trim()
                        val parsedBirthYear = StrengthLevelEvaluator.extractBirthYear(
                            birthday = trimmedBirthday,
                            explicitBirthYear = null
                        )
                        settingsRepository.update { prev ->
                            prev.copy(
                                profile = prev.profile.copy(
                                    sex = editSex,
                                    birthday = trimmedBirthday,
                                    birthYear = parsedBirthYear ?: if (trimmedBirthday.isEmpty()) null else prev.profile.birthYear,
                                    bodyweightKg = parsedWeightKg
                                )
                            )
                        }
                        showStrengthProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    )
                ) {
                    Text(s.save, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showStrengthProfileDialog = false }) {
                    Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
                }
            }
        )
    }
}

@Composable
private fun PrMetricRow(
    label: String,
    value: String
) {
    val colors = LocalKumaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = colors.textSecondary
            )
        )
        KumaFitText(
            text = value,
            maxLines = 1,
            minFontSize = 9.5.sp,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
        )
    }
}
