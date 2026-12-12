package com.bearbones.kumalift.features.profile

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import com.bearbones.kumalift.core.designsystem.KumaAnimatedMetricContent
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaDialogHost
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaOriginKeys
import com.bearbones.kumalift.core.designsystem.kumaOriginSource
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaOriginTrigger
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import com.bearbones.kumalift.core.designsystem.rememberSheetDismissHandler
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bearbones.kumalift.core.designsystem.BigStat
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.HairlineRow
import com.bearbones.kumalift.core.designsystem.KumaColors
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
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.media.ProfileAvatarMedia
import com.bearbones.kumalift.core.media.ProfilePhotoCropDialog
import com.bearbones.kumalift.core.media.ProfilePhotoPreviewDialog
import com.bearbones.kumalift.core.media.rememberProfileImagePicker
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.ProgressPhotoRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.VolumeCalculator
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.AthleteSex
import com.bearbones.kumalift.domain.model.BodyMeasurementUnit
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.DateFormatPreference
import com.bearbones.kumalift.domain.model.ExperienceLevel
import com.bearbones.kumalift.domain.model.FitnessHistoryOrganizer
import com.bearbones.kumalift.domain.model.MonthlyWorkoutGroup
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.features.share.WorkoutShareEditorDialog

enum class AnalyticsMetric {
    DURATION,
    VOLUME,
    REPS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeScreen(
    workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
    personalRecordRepository: PersonalRecordRepository,
    progressPhotoRepository: ProgressPhotoRepository? = null,
    onNavigateToSettings: () -> Unit,
    onNavigateToProgress: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToRoutines: () -> Unit,
    onOpenProgressPhotos: () -> Unit = {},
    onStartWorkout: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val completedWorkouts by workoutRepository.completedWorkouts.collectAsState()
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    val s = LocalStrings.current
    val language = settings.appearance.language
    val dateFormat = settings.units.dateFormat

    var selectedMetric by rememberSaveable { mutableStateOf(AnalyticsMetric.VOLUME) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAvatarPreview by remember { mutableStateOf(false) }
    var pendingAvatarCropUri by remember { mutableStateOf<String?>(null) }
    var showMeasuresDialog by remember { mutableStateOf(false) }
    var showScheduleModal by remember { mutableStateOf(false) }
    var showAllWorkoutHistoryDialog by remember { mutableStateOf(false) }
    var workoutToShare by remember { mutableStateOf<Workout?>(null) }
    val meCoroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val expandedHistoryMonths = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    val photoCount = progressPhotoRepository?.photos?.collectAsState()?.value?.size ?: 0
    val quickAvatarPicker = rememberProfileImagePicker { newPath ->
        pendingAvatarCropUri = newPath
    }

    val athleteName = settings.profile.name.ifBlank { s.athleteDefault }
    val athleteUsername = settings.profile.username.ifBlank { s.athleteUsernameDefault }
    val workoutCount = completedWorkouts.size
    val allPrs by personalRecordRepository.personalRecords.collectAsState()
    val prCount = allPrs.size
    val weightUnit = settings.units.weightUnit
    val isLb = weightUnit == WeightUnit.LB
    val unitSuffix = if (isLb) s.unitLb else s.unitKg
    val totalVolumeKg = completedWorkouts.sumOf {
        VolumeCalculator.calculateWorkoutVolumeKg(it, settings.calculations, settings.profile.bodyweightKg)
    }
    val totalVolumeDisplay = UnitConverters.toDisplayVolume(totalVolumeKg, weightUnit)
    val totalVolumeFormatted = if (totalVolumeDisplay >= 1000L) {
        val thousands = (totalVolumeDisplay / 100.0).roundToInt() / 10.0
        "${NumberFormatUtils.formatDecimal(thousands, language, decimals = 1, trimTrailingZeros = true)}k"
    } else {
        NumberFormatUtils.formatIntegerWithSeparators(totalVolumeDisplay, language)
    }
    val totalVolumeText = "$totalVolumeFormatted $unitSuffix"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = metrics.screenHorizontalPadding),
            contentPadding = PaddingValues(bottom = rememberKumaBottomScrollClearance(20.dp)),
            verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
        ) {
            // Top App Bar: Name/Username left, round 48dp Edit and Settings buttons right
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = athleteUsername,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = colors.textPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                            .clickable { showEditProfileDialog = true }
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(metrics.smallGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (editInteraction, editScale) = rememberKumaPressScale(targetScale = 0.90f)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .kumaScale(editScale)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .clickable(
                                    interactionSource = editInteraction,
                                    indication = LocalIndication.current
                                ) { showEditProfileDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = s.editProfileContentDesc,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        val (settingsOriginMod, openSettingsWithOrigin) = rememberKumaOriginTrigger(
                            originKey = KumaOriginKeys.SETTINGS,
                            cornerRadius = 24.dp,
                            tintColor = colors.surface,
                            pressScale = 0.90f,
                            onTrigger = onNavigateToSettings
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .then(settingsOriginMod)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = LocalIndication.current,
                                    onClick = openSettingsWithOrigin
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = s.settingsContentDesc,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Athlete Profile Header: responsive round avatar (2dp accent outline) + 3 stats + full name + bio
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (avatarOriginMod, openAvatarWithOrigin) = rememberKumaOriginTrigger(
                            originKey = KumaOriginKeys.ME_AVATAR,
                            cornerRadius = 40.dp,
                            tintColor = colors.surface,
                            pressScale = 0.94f,
                            onTrigger = { showAvatarPreview = true }
                        )
                        Box(
                            modifier = Modifier
                                .size(metrics.avatarSizeLarge)
                                .then(avatarOriginMod)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .border(2.dp, colors.accentFill, CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = LocalIndication.current,
                                    onClick = openAvatarWithOrigin
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarMedia(
                                avatarUri = settings.profile.avatarUri,
                                fallbackInitial = athleteName.take(1).ifBlank { "K" },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(metrics.mediumGap))

                        val statNumStyle = KumaTheme.typography.statNumberMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = (24f * metrics.largeTypeScale).sp
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(metrics.smallGap),
                            verticalAlignment = Alignment.Top
                        ) {
                            BigStat(
                                value = "$workoutCount",
                                label = s.tabWorkouts,
                                valueStyle = statNumStyle,
                                modifier = Modifier.weight(1f)
                            )
                            BigStat(
                                value = "$prCount",
                                label = s.prRecordsStatLabel,
                                valueStyle = statNumStyle,
                                valueColor = colors.accentText,
                                modifier = Modifier.weight(1f)
                            )
                            BigStat(
                                value = totalVolumeFormatted,
                                label = s.volumeStatLabel(unitSuffix),
                                valueStyle = statNumStyle,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = athleteName,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )

                    if (settings.profile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = settings.profile.bio,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textSecondary
                            )
                        )
                    }
                }
            }

            // Analytics: Duration/Volume/Reps underlined tabs, 36sp big total, shared BarChart
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val metricTabs = listOf(AnalyticsMetric.DURATION, AnalyticsMetric.VOLUME, AnalyticsMetric.REPS)
                    KumaUnderlineTabRow(
                        labels = listOf(s.metricDurationLabel, s.metricVolumeLabel, s.metricRepsLabel),
                        selectedIndex = metricTabs.indexOf(selectedMetric).coerceAtLeast(0),
                        onSelect = { idx -> selectedMetric = metricTabs[idx] }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val metricTitle = when (selectedMetric) {
                        AnalyticsMetric.DURATION -> s.workoutDurationMetricLabel
                        AnalyticsMetric.VOLUME -> s.totalVolumeLiftedMetricLabel
                        AnalyticsMetric.REPS -> s.totalRepetitionsMetricLabel
                    }
                    val metricSubtitle = when (selectedMetric) {
                        AnalyticsMetric.DURATION -> s.profileDurationChartSubtitle
                        AnalyticsMetric.VOLUME -> s.profileVolumeChartSubtitle
                        AnalyticsMetric.REPS -> s.profileRepsChartSubtitle
                    }
                    val heroMetricValue = if (completedWorkouts.isEmpty()) "—" else when (selectedMetric) {
                        AnalyticsMetric.DURATION -> {
                            val avgMins = completedWorkouts
                                .map { (it.durationSeconds / 60).coerceAtLeast(1) }
                                .average()
                                .toInt()
                            s.avgMinutesLabel(avgMins)
                        }
                        AnalyticsMetric.VOLUME -> totalVolumeText
                        AnalyticsMetric.REPS -> {
                            val totalReps = completedWorkouts.sumOf { w ->
                                w.exercises.sumOf { ex -> ex.sets.filter { it.isCompleted }.sumOf { it.reps ?: 0 } }
                            }
                            "${formatIntegerChartValue(totalReps.toDouble(), language)} ${s.repsAbbrev}"
                        }
                    }

                    KumaAnimatedMetricContent(targetState = selectedMetric) { currentMetric ->
                        val titleTxt = when (currentMetric) {
                            AnalyticsMetric.DURATION -> s.workoutDurationMetricLabel
                            AnalyticsMetric.VOLUME -> s.totalVolumeLiftedMetricLabel
                            AnalyticsMetric.REPS -> s.totalRepetitionsMetricLabel
                        }
                        val subTxt = when (currentMetric) {
                            AnalyticsMetric.DURATION -> s.profileDurationChartSubtitle
                            AnalyticsMetric.VOLUME -> s.profileVolumeChartSubtitle
                            AnalyticsMetric.REPS -> s.profileRepsChartSubtitle
                        }
                        val chartWorkouts = remember(completedWorkouts) {
                            completedWorkouts.sortedBy { it.startTimeEpochMs }.takeLast(6)
                        }
                        val heroTxt = if (completedWorkouts.isEmpty()) "—" else when (currentMetric) {
                            AnalyticsMetric.DURATION -> {
                                val avgMins = chartWorkouts
                                    .map { (it.durationSeconds / 60).coerceAtLeast(1) }
                                    .average()
                                    .toInt()
                                s.avgMinutesLabel(avgMins)
                            }
                            AnalyticsMetric.VOLUME -> totalVolumeText
                            AnalyticsMetric.REPS -> {
                                val totalReps = completedWorkouts.sumOf { w ->
                                    w.exercises.sumOf { ex -> ex.sets.filter { it.isCompleted }.sumOf { it.reps ?: 0 } }
                                }
                                "${formatIntegerChartValue(totalReps.toDouble(), language)} ${s.repsAbbrev}"
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionLabel(text = titleTxt, maxLines = 2)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = heroTxt,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = KumaTheme.typography.statNumberHero.copy(
                                    fontSize = 32.sp,
                                    lineHeight = 36.sp,
                                    color = colors.textPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subTxt,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (completedWorkouts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.noWorkoutDataChartMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        val chartWorkouts = remember(completedWorkouts) {
                            completedWorkouts.sortedBy { it.startTimeEpochMs }.takeLast(6)
                        }
                        var selectedBarIdx by remember(chartWorkouts, selectedMetric) {
                            mutableStateOf((chartWorkouts.size - 1).coerceAtLeast(0))
                        }
                        val clampedIdx = selectedBarIdx.coerceIn(0, (chartWorkouts.size - 1).coerceAtLeast(0))

                        val barItems = remember(chartWorkouts, selectedMetric, weightUnit, settings.calculations, settings.profile.bodyweightKg, language, dateFormat, s.todayShortLabel, unitSuffix) {
                            val xLabels = buildDistinctChartDateLabels(
                                epochs = chartWorkouts.map { it.startTimeEpochMs },
                                fallbacks = chartWorkouts.map { "" },
                                pref = dateFormat,
                                language = language,
                                todayFallback = s.todayShortLabel
                            )
                            chartWorkouts.mapIndexed { idx, w ->
                                val rawVal = when (selectedMetric) {
                                    AnalyticsMetric.DURATION -> (w.durationSeconds / 60).coerceAtLeast(1).toDouble()
                                    AnalyticsMetric.VOLUME -> UnitConverters.toDisplayWeight(
                                        VolumeCalculator.calculateWorkoutVolumeKg(w, settings.calculations, settings.profile.bodyweightKg),
                                        weightUnit
                                    )
                                    AnalyticsMetric.REPS -> w.exercises.sumOf { ex ->
                                        ex.sets.filter { it.isCompleted }.sumOf { it.reps ?: 0 }
                                    }.toDouble()
                                }
                                val unitLabel = when (selectedMetric) {
                                    AnalyticsMetric.DURATION -> s.minAbbrev
                                    AnalyticsMetric.VOLUME -> unitSuffix
                                    AnalyticsMetric.REPS -> s.repsAbbrev
                                }
                                val fullFormatted = formatIntegerChartValue(rawVal, language)
                                KumaSessionBarItem(
                                    valueDisplay = rawVal,
                                    compactValueLabel = formatCompactChartValue(rawVal, language),
                                    xLabel = xLabels[idx],
                                    detailSummary = "${xLabels[idx]} · ${w.title} · $fullFormatted $unitLabel"
                                )
                            }
                        }
                        val avgVal = barItems.map { it.valueDisplay }.average()

                        KumaSessionBarChart(
                            bars = barItems,
                            avgDisplay = avgVal,
                            selectedIndex = clampedIdx,
                            onSelectBar = { selectedBarIdx = it },
                            language = language
                        )

                        barItems.getOrNull(clampedIdx)?.let { activeItem ->
                            Spacer(modifier = Modifier.height(6.dp))
                            KumaAnimatedMetricContent(targetState = activeItem.detailSummary) { summaryText ->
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
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HairlineDivider()
                }
            }

            // Dashboard Hairline Row List (replaces 6-card grid)
            item {
                val bw = settings.profile.bodyweightKg
                val ht = settings.profile.heightCm
                val sizeUnit = settings.units.bodyMeasurementUnit
                val sizeUnitSuffix = if (sizeUnit == BodyMeasurementUnit.IN) s.sizeUnitIn else s.sizeUnitCm
                val formattedBw = bw?.let {
                    NumberFormatUtils.formatDecimal(
                        UnitConverters.toDisplayWeight(it, settings.units.weightUnit),
                        settings.appearance.language,
                        1,
                        trimTrailingZeros = true
                    )
                }
                val formattedHt = ht?.let {
                    NumberFormatUtils.formatDecimal(
                        UnitConverters.toDisplayLength(it, sizeUnit),
                        settings.appearance.language,
                        if (sizeUnit == BodyMeasurementUnit.IN) 1 else 0,
                        trimTrailingZeros = true
                    )
                }
                val measuresSubtitle = when {
                    formattedBw != null && formattedHt != null -> "$formattedBw $unitSuffix · $formattedHt $sizeUnitSuffix"
                    formattedBw != null -> "$formattedBw $unitSuffix"
                    formattedHt != null -> "$formattedHt $sizeUnitSuffix"
                    else -> s.noMeasuresRecorded
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel(text = s.dashboardSection)
                    Spacer(modifier = Modifier.height(10.dp))
                    HairlineDivider()

                    DashboardHairlineItem(
                        title = s.statisticsCardTitle,
                        subtitle = s.statisticsCardSubtitle,
                        onClick = onNavigateToProgress
                    )
                    DashboardHairlineItem(
                        title = s.exercisesCardTitle,
                        subtitle = s.exercisesCardSubtitle,
                        onClick = onNavigateToLibrary
                    )
                    DashboardHairlineItem(
                        title = s.measuresCardTitle,
                        subtitle = measuresSubtitle,
                        onClick = { showMeasuresDialog = true }
                    )
                    DashboardHairlineItem(
                        title = s.calendarCardTitle,
                        subtitle = s.trainingDaysSubtitle(settings.profile.trainingDaysPerWeek),
                        onClick = { showScheduleModal = true }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .kumaOriginSource(
                                originKey = KumaOriginKeys.PROGRESS_PHOTOS,
                                cornerRadius = 16.dp,
                                tintColor = colors.surface
                            )
                    ) {
                        DashboardHairlineItem(
                            title = s.progressPhotosTitle,
                            subtitle = s.progressPhotosDashboardSubtitle(photoCount),
                            onClick = onOpenProgressPhotos
                        )
                    }
                    DashboardHairlineItem(
                        title = s.shareStudioCardTitle,
                        subtitle = s.shareStudioCardSubtitle,
                        onClick = {
                            workoutToShare = completedWorkouts.firstOrNull() ?: Workout(
                                id = "preview_session",
                                title = s.freestyleWorkoutName,
                                startTimeEpochMs = com.bearbones.kumalift.core.util.currentEpochMillis(),
                                durationSeconds = 2700L,
                                isFinished = true
                            )
                        }
                    )
                }
            }

            // Workout History: monthly hairline rows with expand chevron
            item {
                val monthlyGroups = remember(completedWorkouts, settings.calculations, settings.profile.bodyweightKg) {
                    FitnessHistoryOrganizer.groupWorkoutsByMonth(
                        completedWorkouts,
                        calcSettings = settings.calculations,
                        userBodyweightKg = settings.profile.bodyweightKg
                    )
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel(
                            text = s.allWorkoutsHeader,
                            maxLines = 2,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        val (viewAllMod, openAllHistory) = rememberKumaOriginTrigger(
                            originKey = KumaOriginKeys.ME_HISTORY,
                            cornerRadius = 14.dp,
                            pressScale = 0.94f,
                            onTrigger = { showAllWorkoutHistoryDialog = true }
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .then(viewAllMod)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = LocalIndication.current,
                                    onClick = openAllHistory
                                )
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            KumaFitText(
                                text = s.viewAllButton,
                                maxLines = 1,
                                minFontSize = 11.sp,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.accentText
                                )
                            )
                        }
                    }

                    if (monthlyGroups.isEmpty()) {
                        HairlineDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = s.noWorkoutsCompletedYet,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textSecondary
                                ),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onStartWorkout,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentFill,
                                    contentColor = colors.onAccentFill
                                ),
                                shape = com.bearbones.kumalift.core.designsystem.HeroButtonShape
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = s.startWorkoutButton,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        HairlineDivider()
                    } else {
                        Text(
                            text = s.historyMonthCollapsedHint,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.textSecondary
                            ),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        HairlineDivider()
                        monthlyGroups.forEach { group ->
                            val isExpanded = expandedHistoryMonths[group.key] ?: false
                            MonthlyWorkoutGroupCard(
                                group = group,
                                isExpanded = isExpanded,
                                onToggleExpand = { expandedHistoryMonths[group.key] = !isExpanded },
                                onShareWorkout = { w -> workoutToShare = w },
                                isLb = isLb,
                                unitSuffix = unitSuffix,
                                language = language,
                                calcSettings = settings.calculations,
                                userBodyweightKg = settings.profile.bodyweightKg
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAvatarPreview) {
        ProfilePhotoPreviewDialog(
            avatarUri = settings.profile.avatarUri,
            fallbackInitial = athleteName.take(1).ifBlank { "K" },
            originKey = KumaOriginKeys.ME_AVATAR,
            onDismiss = { showAvatarPreview = false },
            onChangePicture = {
                showAvatarPreview = false
                quickAvatarPicker()
            }
        )
    }

    pendingAvatarCropUri?.let { cropUri ->
        ProfilePhotoCropDialog(
            imageUri = cropUri,
            onCancel = { pendingAvatarCropUri = null },
            onConfirm = { confirmedUri ->
                settingsRepository.update { current ->
                    current.copy(profile = current.profile.copy(avatarUri = confirmedUri))
                }
                pendingAvatarCropUri = null
            }
        )
    }

    // Edit Profile Dialog/Sheet matching profile.jpg
    if (showEditProfileDialog) {
        EditProfileModal(
            settingsRepository = settingsRepository,
            onDismiss = { showEditProfileDialog = false }
        )
    }

    // Measures Dialog
    if (showMeasuresDialog) {
        MeasuresModal(
            settingsRepository = settingsRepository,
            onSyncWriteMetrics = { parsedW, parsedH ->
                meCoroutineScope.launch {
                    com.bearbones.kumalift.core.health.HealthSyncManager.writeBodyMetrics(
                        bodyweightKg = parsedW,
                        heightCm = parsedH
                    )
                }
            },
            onDismiss = { showMeasuresDialog = false }
        )
    }

    if (showScheduleModal) {
        com.bearbones.kumalift.features.routines.WorkoutScheduleModal(
            settingsRepository = settingsRepository,
            onDismiss = { showScheduleModal = false }
        )
    }

    if (showAllWorkoutHistoryDialog) {
        val allGroups = remember(completedWorkouts, settings.calculations, settings.profile.bodyweightKg) {
            FitnessHistoryOrganizer.groupWorkoutsByMonth(
                completedWorkouts,
                calcSettings = settings.calculations,
                userBodyweightKg = settings.profile.bodyweightKg
            )
        }
        FullMonthlyWorkoutHistoryDialog(
            groups = allGroups,
            expandedMonths = expandedHistoryMonths,
            isLb = isLb,
            unitSuffix = unitSuffix,
            language = language,
            calcSettings = settings.calculations,
            userBodyweightKg = settings.profile.bodyweightKg,
            onShareWorkout = { w -> workoutToShare = w },
            onStartWorkout = {
                showAllWorkoutHistoryDialog = false
                onStartWorkout()
            },
            onDismiss = { showAllWorkoutHistoryDialog = false }
        )
    }

    workoutToShare?.let { targetWorkout ->
        WorkoutShareEditorDialog(
            workout = targetWorkout,
            workoutRepository = workoutRepository,
            settingsRepository = settingsRepository,
            personalRecordRepository = personalRecordRepository,
            allowSessionSwitching = true,
            onDismiss = { workoutToShare = null }
        )
    }
}

@Composable
private fun MonthlyWorkoutGroupCard(
    group: MonthlyWorkoutGroup,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onShareWorkout: (Workout) -> Unit,
    isLb: Boolean,
    unitSuffix: String,
    language: AppLanguage,
    calcSettings: CalculationSettings = CalculationSettings(),
    userBodyweightKg: Double? = null
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val weightUnit = if (isLb) WeightUnit.LB else WeightUnit.KG
    val monthHeader = FitnessHistoryOrganizer.formatMonthYearHeader(group.year, group.monthNumber, s)
    val totalMinutes = (group.totalDurationSeconds / 60).toInt()
    val volVal = UnitConverters.toDisplayVolume(group.totalVolumeKg, weightUnit)
    val volText = "${NumberFormatUtils.formatIntegerWithSeparators(volVal, language)} $unitSuffix"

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
                    text = monthHeader,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = s.monthlyWorkoutCountSummary(group.workouts.size, totalMinutes, volText),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colors.textSecondary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            val chevronRotation = animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.88f, stiffness = 500f)
            ).value
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) s.collapseMonthActionDesc else s.expandMonthActionDesc,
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
                group.workouts.forEach { workout ->
                    val durationMin = (workout.durationSeconds / 60).coerceAtLeast(1)
                    val wVolKg = VolumeCalculator.calculateWorkoutVolumeKg(workout, calcSettings, userBodyweightKg)
                    val wVol = UnitConverters.toDisplayVolume(wVolKg, weightUnit)
                    val wVolFormatted = "${NumberFormatUtils.formatIntegerWithSeparators(wVol, language)} $unitSuffix"
                    val fullDateText = FitnessHistoryOrganizer.formatFullDateWithYear(
                        epochMs = workout.startTimeEpochMs,
                        fallback = s.todayLabel,
                        s = s,
                        includeDayOfWeek = true
                    )
                    WorkoutSummaryCard(
                        title = workout.title,
                        date = fullDateText,
                        duration = "$durationMin ${s.minAbbrev}",
                        volume = wVolFormatted,
                        exerciseCount = workout.exercises.size,
                        onShareClick = { onShareWorkout(workout) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FullMonthlyWorkoutHistoryDialog(
    groups: List<MonthlyWorkoutGroup>,
    expandedMonths: MutableMap<String, Boolean>,
    isLb: Boolean,
    unitSuffix: String,
    language: AppLanguage,
    calcSettings: CalculationSettings = CalculationSettings(),
    userBodyweightKg: Double? = null,
    onShareWorkout: (Workout) -> Unit,
    onStartWorkout: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        KumaDialogHost(
            onDismiss = onDismiss,
            originKey = KumaOriginKeys.ME_HISTORY
        ) { requestClose ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 28.dp),
                shape = RoundedCornerShape(22.dp),
                color = KumaColors.SurfaceDim,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.workoutHistoryFullTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.textPrimary
                            )
                        )
                        val (closeInteraction, closeScale) = rememberKumaPressScale(targetScale = 0.90f)
                        IconButton(
                            onClick = requestClose,
                            interactionSource = closeInteraction,
                            modifier = Modifier.kumaScale(closeScale)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = s.close,
                                tint = colors.textSecondary
                            )
                        }
                    }

                if (groups.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = s.noWorkoutsCompletedYet,
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onStartWorkout,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentFill,
                                contentColor = colors.onAccentFill
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(s.startWorkoutButton, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(
                        text = s.historyMonthCollapsedHint,
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(groups, key = { it.key }) { group ->
                            val isExpanded = expandedMonths[group.key] ?: false
                            MonthlyWorkoutGroupCard(
                                group = group,
                                isExpanded = isExpanded,
                                onToggleExpand = { expandedMonths[group.key] = !isExpanded },
                                onShareWorkout = onShareWorkout,
                                isLb = isLb,
                                unitSuffix = unitSuffix,
                                language = language,
                                calcSettings = calcSettings,
                                userBodyweightKg = userBodyweightKg
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun DashboardHairlineItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    HairlineRow(
        minHeight = 64.dp,
        contentPadding = PaddingValues(vertical = 14.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = colors.textPrimary
                )
            )
            Text(
                text = subtitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary,
                    fontFeatureSettings = "tnum"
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

@Composable
private fun WorkoutSummaryCard(
    title: String,
    date: String,
    duration: String,
    volume: String,
    exerciseCount: Int,
    onShareClick: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    HairlineRow(
        minHeight = 64.dp,
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = "$date · $duration · $volume · ${s.workoutSummaryMovements(exerciseCount)}",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        if (onShareClick != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onShareClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = s.shareWorkoutCardAction,
                    tint = colors.accentText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileModal(
    settingsRepository: SettingsRepository,
    onDismiss: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    val s = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissSheet = rememberSheetDismissHandler(sheetState, onDismiss)

    var nameInput by remember { mutableStateOf(settings.profile.name) }
    var usernameInput by remember { mutableStateOf(settings.profile.username) }
    var bioInput by remember { mutableStateOf(settings.profile.bio) }
    var selectedSex by remember { mutableStateOf(settings.profile.sex) }
    var birthdayInput by remember { mutableStateOf(settings.profile.birthday) }
    var avatarUriState by remember { mutableStateOf(settings.profile.avatarUri) }
    var showAvatarPreview by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<String?>(null) }
    val avatarFallbackInitial = nameInput.trim().ifBlank { s.athleteDefault }.take(1).ifBlank { "K" }

    val imagePicker = rememberProfileImagePicker { newPath ->
        pendingCropUri = newPath
    }

    if (showAvatarPreview) {
        ProfilePhotoPreviewDialog(
            avatarUri = avatarUriState,
            fallbackInitial = avatarFallbackInitial,
            onDismiss = { showAvatarPreview = false },
            onChangePicture = {
                showAvatarPreview = false
                imagePicker()
            }
        )
    }

    if (pendingCropUri != null) {
        ProfilePhotoCropDialog(
            imageUri = pendingCropUri!!,
            onCancel = { pendingCropUri = null },
            onConfirm = { confirmedUri ->
                avatarUriState = confirmedUri
                pendingCropUri = null
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .kumaKeyboardAvoidance()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
        ) {
            // Header: Close / Title / Done
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = dismissSheet),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = s.close,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Text(
                    text = s.editProfileTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )

                Button(
                    onClick = {
                        settingsRepository.update { current ->
                            val trimmedBirthday = birthdayInput.trim()
                            val resolvedBirthYear = com.bearbones.kumalift.domain.model.StrengthLevelEvaluator.extractBirthYear(
                                birthday = trimmedBirthday,
                                explicitBirthYear = if (trimmedBirthday == current.profile.birthday.trim()) {
                                    current.profile.birthYear
                                } else {
                                    null
                                }
                            )
                            current.copy(
                                profile = current.profile.copy(
                                    avatarUri = avatarUriState,
                                    name = nameInput.trim(),
                                    username = usernameInput.trim().lowercase().replace(" ", "_"),
                                    bio = bioInput.trim(),
                                    sex = selectedSex,
                                    birthday = trimmedBirthday,
                                    birthYear = resolvedBirthYear
                                )
                            )
                        }
                        dismissSheet()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = s.done,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Avatar + Change Picture
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(colors.canvas)
                        .border(2.dp, colors.accentFill, CircleShape)
                        .clickable { showAvatarPreview = true },
                    contentAlignment = Alignment.Center
                ) {
                    ProfileAvatarMedia(
                        avatarUri = avatarUriState,
                        fallbackInitial = avatarFallbackInitial,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = s.changePictureButton,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.accentText,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { imagePicker() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(20.dp))

            // Public profile data section
            SectionLabel(
                text = s.publicProfileSection,
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            ProfileField(
                label = s.profileNameInputLabel,
                value = nameInput,
                onValueChange = { nameInput = it },
                placeholder = s.profileNamePlaceholder
            )

            Spacer(modifier = Modifier.height(14.dp))

            ProfileField(
                label = s.profileBioFieldPlaceholder,
                value = bioInput,
                onValueChange = { bioInput = it },
                placeholder = s.profileBioPlaceholder
            )

            Spacer(modifier = Modifier.height(20.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(20.dp))

            // Private data section
            SectionLabel(
                text = s.privateProfileSection,
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Sex Selector (Male, Female)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.sexFieldLabel,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.textPrimary
                    )
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AthleteSex.MALE to s.sexMale,
                        AthleteSex.FEMALE to s.sexFemale
                    ).forEach { (sex, label) ->
                        val isSelected = selectedSex == sex
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) colors.accentFill else colors.canvas
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) colors.accentFill else colors.border,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedSex = sex }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.onAccentFill else colors.textSecondary
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ProfileField(
                label = s.birthdayFieldLabel,
                value = birthdayInput,
                onValueChange = { birthdayInput = it },
                placeholder = s.birthdayFieldPlaceholder
            )
        }
    }
}

@Composable
private fun ProfileField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val colors = LocalKumaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.canvas)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = colors.textPrimary
                ),
                cursorBrush = SolidColor(colors.accentText),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    if (value.isBlank()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textSecondary.copy(alpha = 0.5f)
                            )
                        )
                    }
                    innerTextField()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MeasuresModal(
    settingsRepository: SettingsRepository,
    onSyncWriteMetrics: (Double?, Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    val s = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissSheet = rememberSheetDismissHandler(sheetState, onDismiss)
    val healthSyncController = com.bearbones.kumalift.features.settings.rememberHealthBodyMetricsSyncController(
        settingsRepository = settingsRepository
    )

    var weightInput by remember(settings.profile.bodyweightKg, settings.units.weightUnit) {
        mutableStateOf(
            settings.profile.bodyweightKg?.let { kg ->
                val disp = UnitConverters.toDisplayWeight(kg, settings.units.weightUnit)
                if (disp == disp.toLong().toDouble()) disp.toLong().toString() else disp.toString()
            } ?: ""
        )
    }
    val lengthUnit = settings.units.bodyMeasurementUnit
    val lengthUnitStr = if (lengthUnit == BodyMeasurementUnit.IN) s.sizeUnitIn else s.sizeUnitCm
    var heightInput by remember(settings.profile.heightCm, lengthUnit) {
        mutableStateOf(
            settings.profile.heightCm?.let { cm ->
                val disp = UnitConverters.toDisplayLength(cm, lengthUnit)
                val rounded = (disp * 10.0).roundToInt() / 10.0
                if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
            } ?: ""
        )
    }
    var weightValidationError by remember { mutableStateOf(false) }
    var heightValidationError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KumaColors.SurfaceDim
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .kumaKeyboardAvoidance()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
        ) {
            Text(
                text = s.bodyMeasuresTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            val hcStatus = com.bearbones.kumalift.core.health.HealthSyncManager.getStatus()
            if (hcStatus != com.bearbones.kumalift.domain.model.HealthSyncStatus.UNAVAILABLE) {
                androidx.compose.material3.OutlinedButton(
                    onClick = { healthSyncController.syncNow() },
                    enabled = !healthSyncController.isSyncing,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = s.healthSyncFromHealthConnectAction,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accentText
                    )
                }
                healthSyncController.statusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.accentText)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            } else {
                Spacer(modifier = Modifier.height(4.dp))
            }

            val weightUnitStr = if (settings.units.weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
            ProfileField(
                label = "${s.bodyWeightMeasureLabel} ($weightUnitStr)",
                value = weightInput,
                onValueChange = {
                    weightInput = it
                    weightValidationError = false
                },
                placeholder = "0.0"
            )

            Spacer(modifier = Modifier.height(12.dp))

            ProfileField(
                label = com.bearbones.kumalift.core.util.formatBodyHeightFieldLabel(s, lengthUnit),
                value = heightInput,
                onValueChange = {
                    heightInput = it
                    heightValidationError = false
                },
                placeholder = "0"
            )

            com.bearbones.kumalift.core.util.resolveBodyMetricErrorHint(
                strings = s,
                weightInvalid = weightValidationError,
                heightInvalid = heightValidationError,
                lengthUnit = lengthUnit
            )?.let { errorText ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.error)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val validation = com.bearbones.kumalift.core.util.validateBodyMetricInputs(
                        weightRaw = weightInput,
                        heightRaw = heightInput,
                        weightUnit = settings.units.weightUnit,
                        lengthUnit = lengthUnit
                    )
                    if (!validation.isValid) {
                        weightValidationError = validation.weightInvalid
                        heightValidationError = validation.heightInvalid
                    } else {
                        val parsedW = validation.bodyweightKg
                        val parsedH = validation.heightCm
                        val currentHealth = settings.health
                        settingsRepository.update { current ->
                            current.copy(
                                profile = current.profile.copy(
                                    bodyweightKg = parsedW,
                                    heightCm = parsedH
                                )
                            )
                        }
                        if (currentHealth.healthEnabled && (currentHealth.syncBodyMetrics || currentHealth.writeBodyWeight)) {
                            onSyncWriteMetrics(parsedW, parsedH)
                        }
                        dismissSheet()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentFill,
                    contentColor = colors.onAccentFill
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(s.saveMeasuresButton, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
