package com.bearbones.kumalift.features.routines

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.HairlineRow
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaDeleteConfirmationDialog
import com.bearbones.kumalift.core.designsystem.KumaEmptyStateBear
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaOriginOverlayHost
import com.bearbones.kumalift.core.designsystem.KumaPrimaryButton
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.KumaUnderlineTabRow
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.SectionLabel
import com.bearbones.kumalift.core.designsystem.kumaOriginSource
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.media.QrPlanScannerDialog
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.data.repository.ExerciseRepository
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bearbones.kumalift.data.repository.RoutineRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.TrainingProgramRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.data.repository.WorkoutScheduleRepository
import com.bearbones.kumalift.domain.model.FirstDayOfWeek
import com.bearbones.kumalift.domain.model.ProfileSettings
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.SharedWorkoutPlanPackage
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.WeeklyAdherenceCalculator
import com.bearbones.kumalift.domain.model.WorkoutPlanShareCodec
import com.bearbones.kumalift.domain.model.localizedTitle
import com.bearbones.kumalift.domain.model.localizedMuscleFocus
import com.bearbones.kumalift.domain.model.localizedRpeTier
import com.bearbones.kumalift.domain.model.resolveWeeklyTargetDays
import com.bearbones.kumalift.domain.share.ProgramShareScope
import com.bearbones.kumalift.features.share.ProgramShareEditorDialog
import com.bearbones.kumalift.domain.model.localizedSplitCategory
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

private data class ProgramImageShareRequest(
    val programTitle: String,
    val routines: List<RoutineBlueprint>,
    val initialScope: ProgramShareScope,
    val initialRoutineId: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutinesScreen(
    routineRepository: RoutineRepository,
    workoutRepository: WorkoutRepository,
    trainingProgramRepository: TrainingProgramRepository,
    exerciseRepository: ExerciseRepository = remember { ExerciseRepository() },
    settingsRepository: SettingsRepository? = null,
    workoutScheduleRepository: WorkoutScheduleRepository? = null,
    listState: LazyListState = rememberLazyListState(),
    initialSharedPlanInput: String? = null,
    onConsumeSharedPlanInput: () -> Unit = {},
    isTabActive: Boolean = true,
    onSubViewActiveChanged: ((Boolean) -> Unit)? = null,
    onStartRoutine: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val routines by routineRepository.routines.collectAsState()
    val activeWorkout by workoutRepository.activeWorkout.collectAsState()
    val completedWorkouts by workoutRepository.completedWorkouts.collectAsState()
    val programs by trainingProgramRepository.programs.collectAsState()
    val activeProgramId by trainingProgramRepository.activeProgramId.collectAsState()
    val scheduledEvents by (workoutScheduleRepository?.events ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }).collectAsState()
    val currentSettings = settingsRepository?.settings?.collectAsState()?.value
    val currentProfile = currentSettings?.profile ?: ProfileSettings()

    var planToShare by remember { mutableStateOf<SharedWorkoutPlanPackage?>(null) }
    var programImageToShare by remember { mutableStateOf<ProgramImageShareRequest?>(null) }
    var showQrScannerModal by remember { mutableStateOf(false) }
    var showImportPlanModal by remember { mutableStateOf(false) }
    var importPlanInitialText by remember { mutableStateOf<String?>(null) }
    var shareFeedbackBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSharedPlanInput) {
        if (!initialSharedPlanInput.isNullOrBlank()) {
            importPlanInitialText = initialSharedPlanInput
            showImportPlanModal = true
            onConsumeSharedPlanInput()
        }
    }

    LaunchedEffect(shareFeedbackBanner) {
        if (shareFeedbackBanner != null) {
            delay(2800)
            shareFeedbackBanner = null
        }
    }

    val activeProgram = remember(programs, activeProgramId) {
        programs.find { it.id == activeProgramId } ?: programs.firstOrNull() ?: TrainingProgram.DEFAULT_HYPERTROPHY
    }

    val firstDayOfWeek = currentSettings?.units?.firstDayOfWeek ?: FirstDayOfWeek.MONDAY

    // Routines belonging strictly to the active program, ordered by scheduled day-of-week
    val programRoutines = remember(routines, activeProgram.id, firstDayOfWeek) {
        sortRoutinesByScheduleDay(
            routines.filter { it.programId == activeProgram.id },
            firstDayOfWeek
        )
    }

    // Mapping routines count per program for selector modal
    val routinesCountByProgram = remember(routines, programs) {
        programs.associate { p ->
            p.id to routines.count { it.programId == p.id }
        }
    }

    // Weekly adherence computation aligned identically with HomeScreen and Glance Widget
    val (nowInstant, tz) = com.bearbones.kumalift.core.designsystem.rememberLiveClockState()
    val fallbackDays = currentSettings?.profile?.trainingDaysPerWeek ?: activeProgram.targetDaysPerWeek
    val weekSummary = remember(
        completedWorkouts,
        programs,
        routines,
        scheduledEvents,
        firstDayOfWeek,
        fallbackDays,
        nowInstant,
        tz
    ) {
        WeeklyAdherenceCalculator.calculate(
            completedWorkouts = completedWorkouts,
            programs = programs,
            routines = routines,
            scheduledEvents = scheduledEvents,
            firstDayOfWeek = firstDayOfWeek,
            fallbackDaysPerWeek = fallbackDays,
            nowEpochMs = nowInstant.toEpochMilliseconds(),
            timeZone = tz
        )
    }
    val completedDaysCount = weekSummary.completedDaysCount
    val targetDays = weekSummary.targetWeeklyDays
    val adherencePct = weekSummary.adherencePct
    val progressFraction = weekSummary.progressFraction

    val allCategoryLabel = s.allProgramsCategory
    var selectedCategory by rememberSaveable(s.allProgramsCategory, activeProgram.id) { mutableStateOf(allCategoryLabel) }
    var showCreateRoutineScreen by rememberSaveable { mutableStateOf(false) }
    var selectedRoutineForDetailId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedRoutineForDetail = remember(selectedRoutineForDetailId, routines) {
        selectedRoutineForDetailId?.let { detailId -> routines.firstOrNull { it.id == detailId } }
    }
    var routineBeingEditedId by rememberSaveable { mutableStateOf<String?>(null) }
    val routineBeingEdited = remember(routineBeingEditedId, routines) {
        routineBeingEditedId?.let { editId -> routines.firstOrNull { it.id == editId } }
    }
    var pendingStartRoutine by remember { mutableStateOf<RoutineBlueprint?>(null) }

    // Training Programs Modal states
    var showProgramSelectorModal by remember { mutableStateOf(false) }
    var showCreateProgramModal by remember { mutableStateOf(false) }
    var programBeingEdited by remember { mutableStateOf<TrainingProgram?>(null) }
    var programToDelete by remember { mutableStateOf<TrainingProgram?>(null) }
    var routineToDelete by remember { mutableStateOf<RoutineBlueprint?>(null) }

    val hasNestedFlow = showCreateRoutineScreen ||
        selectedRoutineForDetail != null ||
        showProgramSelectorModal ||
        showCreateProgramModal ||
        programBeingEdited != null ||
        programToDelete != null ||
        routineToDelete != null ||
        planToShare != null ||
        programImageToShare != null ||
        showQrScannerModal ||
        showImportPlanModal

    LaunchedEffect(hasNestedFlow) {
        onSubViewActiveChanged?.invoke(hasNestedFlow)
    }

    // Back handling
    KumaBackHandler(
        enabled = isTabActive && hasNestedFlow
    ) {
        when {
            programImageToShare != null -> programImageToShare = null
            planToShare != null -> planToShare = null
            showQrScannerModal -> showQrScannerModal = false
            showImportPlanModal -> showImportPlanModal = false
            routineToDelete != null -> routineToDelete = null
            programToDelete != null -> programToDelete = null
            programBeingEdited != null -> programBeingEdited = null
            showCreateProgramModal -> showCreateProgramModal = false
            showProgramSelectorModal -> showProgramSelectorModal = false
            showCreateRoutineScreen -> {
                showCreateRoutineScreen = false
                routineBeingEditedId = null
            }
            selectedRoutineForDetail != null -> selectedRoutineForDetailId = null
        }
    }

    val todayDayOfWeek = remember(nowInstant, tz) {
        nowInstant.toLocalDateTime(tz).dayOfWeek.ordinal + 1
    }

    val categories = remember(programRoutines, allCategoryLabel, s) {
        val rawKeys = programRoutines.map { it.splitCategory }.distinct()
        listOf(allCategoryLabel to allCategoryLabel) + rawKeys.map { raw ->
            val localized = programRoutines.firstOrNull { it.splitCategory == raw }
                ?.localizedSplitCategory(s) ?: raw
            raw to localized
        }
    }

    val filteredRoutines = remember(selectedCategory, programRoutines, allCategoryLabel) {
        if (selectedCategory == allCategoryLabel) {
            programRoutines
        } else {
            programRoutines.filter { it.splitCategory == selectedCategory }
        }
    }

    val metrics = KumaTheme.metrics
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Editorial Top Header: headline title + two 48dp circular icon buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        horizontal = metrics.screenHorizontalPadding,
                        vertical = if (metrics.isUltraCompact) 10.dp else 14.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(metrics.smallGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KumaFitText(
                    text = s.workoutRoutinesTitle,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    minFontSize = 18.sp,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = colors.textPrimary
                    )
                )

                val (qrInteraction, qrScale) = rememberKumaPressScale(targetScale = 0.92f)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .kumaOriginSource(
                            originKey = "routines_qr",
                            cornerRadius = 24.dp,
                            tintColor = colors.surface
                        )
                        .kumaScale(qrScale)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .clickable(
                            interactionSource = qrInteraction,
                            indication = LocalIndication.current
                        ) { showQrScannerModal = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = s.scanBarcodeAction,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                val (createInteraction, createScale) = rememberKumaPressScale(targetScale = 0.92f)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .kumaOriginSource(
                            originKey = "routines_create",
                            cornerRadius = 24.dp,
                            tintColor = colors.accentFill
                        )
                        .kumaScale(createScale)
                        .clip(CircleShape)
                        .background(colors.accentFill)
                        .clickable(
                            interactionSource = createInteraction,
                            indication = LocalIndication.current
                        ) { showCreateRoutineScreen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = s.createRoutineButton,
                        tint = colors.onAccentFill,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = metrics.screenHorizontalPadding),
                contentPadding = PaddingValues(top = 6.dp, bottom = rememberKumaBottomScrollClearance(20.dp)),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Editorial Training Program Block (cardless + segmented adherence bar)
                item {
                    val (progInteraction, progScale) = rememberKumaPressScale(targetScale = 0.98f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .kumaOriginSource(
                                originKey = "routines_program_selector",
                                cornerRadius = 12.dp,
                                tintColor = colors.surface
                            )
                            .kumaScale(progScale)
                            .clickable(
                                interactionSource = progInteraction,
                                indication = LocalIndication.current
                            ) { showProgramSelectorModal = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionLabel(
                                text = s.trainingProgramHeader,
                                color = colors.accentText,
                                maxLines = 2,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            SectionLabel(
                                text = s.adherenceProgress(completedDaysCount, targetDays),
                                color = colors.textSecondary,
                                maxLines = 2
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = activeProgram.localizedTitle(s),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                color = colors.textPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "$targetDays ${s.daysPerWeek} · ${activeProgram.category.label(s)}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textSecondary
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Segmented adherence bar (accent filled, #2C2B28 track)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (segIdx in 0 until targetDays) {
                                val segColor = animateColorAsState(
                                    targetValue = if (segIdx < completedDaysCount) colors.accentFill else colors.border,
                                    animationSpec = KumaMotion.effectsSpec(220)
                                ).value
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(PillShape)
                                        .background(segColor)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${s.weeklyAdherenceLabel} $adherencePct%",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.textSecondary,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .padding(end = 12.dp)
                            )

                            Row(
                                modifier = Modifier.align(Alignment.CenterVertically),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            programImageToShare = ProgramImageShareRequest(
                                                programTitle = activeProgram.localizedTitle(s),
                                                routines = programRoutines,
                                                initialScope = ProgramShareScope.WHOLE_PROGRAM
                                            )
                                        }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = s.shareExportToAppsButton,
                                        style = MaterialTheme.typography.labelLarge.copy(color = colors.accentText)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { showProgramSelectorModal = true }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = s.switchProgramButton,
                                        style = MaterialTheme.typography.labelLarge.copy(color = colors.accentText)
                                    )
                                }
                            }
                        }

                        HairlineDivider()
                    }
                }

                // 2. Program Filter as Accent-Underlined TabRow
                if (programRoutines.isNotEmpty()) {
                    item {
                        val selectedIdx = categories.indexOfFirst { it.first == selectedCategory }.coerceAtLeast(0)
                        KumaUnderlineTabRow(
                            labels = categories.map { it.second },
                            selectedIndex = selectedIdx,
                            onSelect = { idx ->
                                selectedCategory = categories[idx].first
                            },
                            scrollable = true
                        )
                    }
                }

                // 3. Routine Hairline Rows or Empty State
                if (programRoutines.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp, horizontal = metrics.cardPadding),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            KumaEmptyStateBear(size = 84.dp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = s.noRoutinesInProgramYet,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = s.createRoutineForProgramHint(activeProgram.localizedTitle(s)),
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            KumaPrimaryButton(
                                text = s.createRoutineButton,
                                onClick = { showCreateRoutineScreen = true },
                                modifier = Modifier.fillMaxWidth(if (metrics.isCompactOrNarrower) 0.9f else 0.72f)
                            )
                        }
                    }
                } else if (filteredRoutines.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 30.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            KumaEmptyStateBear(size = 76.dp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = s.noRoutinesMessage,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(filteredRoutines, key = { it.id }) { routine ->
                        val isToday = routine.scheduledDays.contains(todayDayOfWeek)
                        Box(modifier = Modifier.animateItem()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .kumaOriginSource(
                                        originKey = "routines_detail",
                                        cornerRadius = 14.dp,
                                        tintColor = colors.canvas
                                    )
                            ) {
                                RoutineCardItem(
                                    routine = routine,
                                    isScheduledToday = isToday,
                                    onClick = { selectedRoutineForDetailId = routine.id },
                                    onStart = {
                                        if (activeWorkout != null) {
                                            pendingStartRoutine = routine
                                        } else {
                                            workoutRepository.startWorkoutFromRoutine(routine)
                                            onStartRoutine()
                                        }
                                    },
                                    onShare = {
                                        planToShare = WorkoutPlanShareCodec.fromRoutine(routine, s, currentProfile)
                                    },
                                    onDelete = { routineToDelete = routine }
                                )
                            }
                        }
                    }
                }


            }
        }

        // Confirm replacing active workout
        pendingStartRoutine?.let { targetRoutine ->
            KumaDeleteConfirmationDialog(
                title = s.cancelWorkoutDialogTitle,
                message = s.cancelWorkoutDialogMessage,
                confirmText = s.startWorkoutButton,
                cancelText = s.cancel,
                isDestructive = false,
                onConfirm = {
                    pendingStartRoutine = null
                    workoutRepository.startWorkoutFromRoutine(targetRoutine)
                    onStartRoutine()
                },
                onDismiss = { pendingStartRoutine = null }
            )
        }

        // Sub-view Overlays (Routine Detail <-> Create / Edit Routine) with origin container transforms
        val reducedMotion = LocalKumaReducedMotion.current
        var cachedDetailRoutine by remember { mutableStateOf<RoutineBlueprint?>(null) }
        if (selectedRoutineForDetail != null) {
            cachedDetailRoutine = selectedRoutineForDetail
        }
        val activeOverlayStage = when {
            showCreateRoutineScreen -> RoutinesOverlayStage.CREATE
            selectedRoutineForDetail != null -> RoutinesOverlayStage.DETAIL
            else -> null
        }
        KumaOriginOverlayHost(
            targetState = activeOverlayStage,
            originKeyFor = { stage ->
                when (stage) {
                    RoutinesOverlayStage.DETAIL -> "routines_detail"
                    RoutinesOverlayStage.CREATE -> "routines_create"
                }
            }
        ) { stage ->
            when (stage) {
                RoutinesOverlayStage.DETAIL -> {
                    val routine = selectedRoutineForDetail ?: cachedDetailRoutine
                    if (routine != null) {
                        val detailUnit = currentSettings?.units?.weightUnit ?: com.bearbones.kumalift.domain.model.WeightUnit.KG
                        val detailLang = currentSettings?.appearance?.language ?: com.bearbones.kumalift.domain.model.AppLanguage.SYSTEM
                        RoutineDetailScreen(
                            routine = routine,
                            weightUnit = detailUnit,
                            language = detailLang,
                            onNavigateBack = { selectedRoutineForDetailId = null },
                            onStartWorkout = { r ->
                                selectedRoutineForDetailId = null
                                if (activeWorkout != null) {
                                    pendingStartRoutine = r
                                } else {
                                    workoutRepository.startWorkoutFromRoutine(r)
                                    onStartRoutine()
                                }
                            },
                            onEditRoutine = { r ->
                                routineBeingEditedId = r.id
                                selectedRoutineForDetailId = null
                                showCreateRoutineScreen = true
                            },
                            onDeleteRoutine = { r ->
                                routineRepository.deleteRoutine(r.id)
                                selectedRoutineForDetailId = null
                            },
                            onShareRoutine = { r ->
                                planToShare = WorkoutPlanShareCodec.fromRoutine(r, s, currentProfile)
                            }
                        )
                    }
                }
                RoutinesOverlayStage.CREATE -> {
                    val userSettingsState = settingsRepository?.settings?.collectAsState()
                    val currentWeightUnit = userSettingsState?.value?.units?.weightUnit ?: com.bearbones.kumalift.domain.model.WeightUnit.KG
                    val currentLanguage = userSettingsState?.value?.appearance?.language ?: com.bearbones.kumalift.domain.model.AppLanguage.SYSTEM
                    val currentIntensityScale = userSettingsState?.value?.logging?.intensityScale ?: com.bearbones.kumalift.domain.model.IntensityScale.RPE
                    val currentImplementOverrides = userSettingsState?.value?.logging?.implementCountOverrides ?: emptyMap()
                    var cachedEditRoutine by remember { mutableStateOf<RoutineBlueprint?>(null) }
                    if (showCreateRoutineScreen) {
                        cachedEditRoutine = routineBeingEdited
                    }
                    val effectiveRoutineToEdit = if (showCreateRoutineScreen) routineBeingEdited else cachedEditRoutine
                    CreateRoutineScreen(
                        exerciseRepository = exerciseRepository,
                        routineToEdit = effectiveRoutineToEdit,
                        currentProgramId = activeProgram.id,
                        weightUnit = currentWeightUnit,
                        language = currentLanguage,
                        intensityScale = currentIntensityScale,
                        previousSetsProvider = { exerciseId ->
                            workoutRepository.getPreviousCompletedSetsForExercise(exerciseId)
                        },
                        implementCountOverrides = currentImplementOverrides,
                        onImplementCountOverride = { exId, count ->
                            settingsRepository?.setExerciseImplementCount(exId, count)
                        },
                        equipmentSettings = userSettingsState?.value?.equipment ?: com.bearbones.kumalift.domain.model.EquipmentSettings(),
                        plateCalculatorEnabled = userSettingsState?.value?.logging?.plateCalculatorEnabled ?: true,
                        onSelectEquipmentProfile = settingsRepository?.let { repo ->
                            { profileId -> repo.selectEquipmentProfile(profileId) }
                        },
                        onNavigateBack = {
                            showCreateRoutineScreen = false
                            routineBeingEditedId = null
                        },
                        onSaveRoutine = { updatedOrNewRoutine ->
                            if (effectiveRoutineToEdit != null) {
                                routineRepository.updateRoutine(updatedOrNewRoutine)
                            } else {
                                routineRepository.addRoutine(updatedOrNewRoutine)
                            }
                            showCreateRoutineScreen = false
                            routineBeingEditedId = null
                        }
                    )
                }
            }
        }

        // Modal 1: Training Programs Selector
        if (showProgramSelectorModal) {
            TrainingProgramSelectorModal(
                programs = programs,
                activeProgramId = activeProgram.id,
                routinesCountByProgram = routinesCountByProgram,
                originKey = "routines_program_selector",
                onSelectProgram = { prog ->
                    trainingProgramRepository.setActiveProgramId(prog.id)
                    settingsRepository?.updateProfile {
                        it.copy(
                            activeProgramId = prog.id,
                            trainingDaysPerWeek = prog.targetDaysPerWeek,
                            selectedTrainingDays = prog.activeDays,
                            goal = prog.category
                        )
                    }
                    showProgramSelectorModal = false
                },
                onEditProgram = { prog ->
                    programBeingEdited = prog
                    showProgramSelectorModal = false
                },
                onDeleteProgram = { prog ->
                    programToDelete = prog
                },
                onShareProgram = { prog ->
                    val progRoutines = routines.filter { it.programId == prog.id }
                    planToShare = WorkoutPlanShareCodec.fromProgram(prog, progRoutines, s, currentProfile)
                    showProgramSelectorModal = false
                },
                onCreateNewProgram = {
                    showCreateProgramModal = true
                    showProgramSelectorModal = false
                },
                onDismiss = { showProgramSelectorModal = false }
            )
        }

        // Modal 2: Create New Program
        if (showCreateProgramModal) {
            CreateEditProgramModal(
                programToEdit = null,
                onDismiss = { showCreateProgramModal = false },
                onSave = { name, description, category ->
                    val created = trainingProgramRepository.createProgram(
                        name = name,
                        description = description,
                        category = category
                    )
                    trainingProgramRepository.setActiveProgramId(created.id)
                    settingsRepository?.updateProfile {
                        it.copy(
                            activeProgramId = created.id,
                            trainingDaysPerWeek = created.targetDaysPerWeek,
                            goal = created.category
                        )
                    }
                    showCreateProgramModal = false
                }
            )
        }

        // Modal 3: Edit Existing Program
        if (programBeingEdited != null) {
            val prog = programBeingEdited!!
            CreateEditProgramModal(
                programToEdit = prog,
                onDismiss = { programBeingEdited = null },
                onSave = { name, description, category ->
                    val updated = prog.copy(
                        name = name,
                        description = description,
                        category = category
                    )
                    trainingProgramRepository.updateProgram(updated)
                    if (activeProgram.id == updated.id) {
                        settingsRepository?.updateProfile {
                            it.copy(
                                trainingDaysPerWeek = updated.targetDaysPerWeek,
                                goal = updated.category
                            )
                        }
                    }
                    programBeingEdited = null
                }
            )
        }

        // Modal 4: Delete Program Confirmation
        if (programToDelete != null) {
            val prog = programToDelete!!
            val count = routinesCountByProgram[prog.id] ?: 0
            DeleteProgramConfirmationDialog(
                program = prog,
                routineCount = count,
                onConfirm = {
                    trainingProgramRepository.deleteProgram(prog.id, routineRepository)
                    programToDelete = null
                },
                onDismiss = { programToDelete = null }
            )
        }

        // Modal 5: Delete Routine Confirmation
        routineToDelete?.let { targetRoutine ->
            KumaDeleteConfirmationDialog(
                title = s.deleteRoutineDialogTitle,
                message = s.deleteRoutineDialogMessage,
                confirmText = s.delete,
                cancelText = s.cancel,
                onConfirm = {
                    routineRepository.deleteRoutine(targetRoutine.id)
                    routineToDelete = null
                },
                onDismiss = { routineToDelete = null }
            )
        }

        // Modal 6: Share Plan Card & Actions
        planToShare?.let { pkg ->
            val currentUnit = currentSettings?.units?.weightUnit ?: com.bearbones.kumalift.domain.model.WeightUnit.KG
            val currentLang = currentSettings?.appearance?.language ?: com.bearbones.kumalift.domain.model.AppLanguage.SYSTEM
            ShareWorkoutPlanModal(
                pkg = pkg,
                weightUnit = currentUnit,
                language = currentLang,
                onShareAsImage = {
                    val isSingle = pkg.planType == com.bearbones.kumalift.domain.model.SharedPlanType.ROUTINE && pkg.routines.size == 1
                    val targetRoutineId = pkg.routines.firstOrNull()?.sourceRoutineId?.takeIf { it.isNotBlank() }
                    val sourceProgram = programs.firstOrNull { it.localizedTitle(s) == pkg.title || it.name == pkg.title }
                    val scopedRoutines = if (sourceProgram != null) {
                        routines.filter { it.programId == sourceProgram.id }.ifEmpty { programRoutines }
                    } else if (isSingle && targetRoutineId != null) {
                        routines.filter { it.id == targetRoutineId }.ifEmpty { programRoutines }
                    } else {
                        programRoutines
                    }
                    programImageToShare = ProgramImageShareRequest(
                        programTitle = pkg.title,
                        routines = scopedRoutines,
                        initialScope = if (isSingle) ProgramShareScope.SINGLE_ROUTINE else ProgramShareScope.WHOLE_PROGRAM,
                        initialRoutineId = targetRoutineId
                    )
                    planToShare = null
                },
                onDismiss = { planToShare = null },
                onStatusMessage = { msg -> shareFeedbackBanner = msg }
            )
        }

        programImageToShare?.let { req ->
            val currentUnit = currentSettings?.units?.weightUnit ?: com.bearbones.kumalift.domain.model.WeightUnit.KG
            val currentLang = currentSettings?.appearance?.language ?: com.bearbones.kumalift.domain.model.AppLanguage.SYSTEM
            val rawHandle = currentProfile.username.trim().trimStart('@')
            val athleteTag = when {
                rawHandle.isNotBlank() -> "@$rawHandle"
                currentProfile.name.isNotBlank() -> currentProfile.name.trim()
                else -> ""
            }
            ProgramShareEditorDialog(
                programTitle = req.programTitle,
                routines = req.routines,
                initialScope = req.initialScope,
                initialRoutineId = req.initialRoutineId,
                weightUnit = currentUnit,
                language = currentLang,
                athleteTag = athleteTag,
                onDismiss = { programImageToShare = null }
            )
        }

        // Modal 7: QR Barcode Scanner
        if (showQrScannerModal) {
            QrPlanScannerDialog(
                onCodeScanned = { scanned ->
                    showQrScannerModal = false
                    importPlanInitialText = scanned
                    showImportPlanModal = true
                },
                onDismiss = { showQrScannerModal = false }
            )
        }

        // Modal 8: Import Plan with Mandatory Pre-Import Preview
        if (showImportPlanModal) {
            ImportWorkoutPlanModal(
                initialRawInput = importPlanInitialText,
                exerciseRepository = exerciseRepository,
                routineRepository = routineRepository,
                trainingProgramRepository = trainingProgramRepository,
                settingsRepository = settingsRepository,
                onImported = {
                    showImportPlanModal = false
                    importPlanInitialText = null
                    shareFeedbackBanner = s.importPlanSuccessToast
                },
                onDismiss = {
                    showImportPlanModal = false
                    importPlanInitialText = null
                }
            )
        }

        var lastBannerMsg by remember { mutableStateOf("") }
        if (shareFeedbackBanner != null) {
            lastBannerMsg = shareFeedbackBanner!!
        }
        val bannerBottomClearance = rememberKumaBottomScrollClearance(16.dp)
        AnimatedVisibility(
            visible = shareFeedbackBanner != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = bannerBottomClearance),
            enter = if (reducedMotion) {
                fadeIn(androidx.compose.animation.core.tween(100))
            } else {
                fadeIn(androidx.compose.animation.core.tween(200, easing = KumaMotion.EaseOutQuint)) +
                    slideInVertically(androidx.compose.animation.core.tween(220, easing = KumaMotion.EaseOutQuint)) { it / 2 } +
                    scaleIn(initialScale = 0.94f, animationSpec = KumaMotion.tactilePressSpring())
            },
            exit = if (reducedMotion) {
                fadeOut(androidx.compose.animation.core.tween(80))
            } else {
                fadeOut(androidx.compose.animation.core.tween(150)) +
                    slideOutVertically(androidx.compose.animation.core.tween(160)) { it / 2 } +
                    scaleOut(targetScale = 0.95f)
            }
        ) {
            Box(
                modifier = Modifier
                    .clip(PillShape)
                    .background(KumaColors.SurfaceContainerHigh)
                    .border(1.dp, colors.accentFill.copy(alpha = 0.5f), PillShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = shareFeedbackBanner ?: lastBannerMsg,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.accentText,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
fun RoutineCardItem(
    routine: RoutineBlueprint,
    isScheduledToday: Boolean = false,
    onClick: (() -> Unit)? = null,
    onStart: () -> Unit,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    var showOverflowMenu by remember { mutableStateOf(false) }

    val dayText = when {
        isScheduledToday -> s.todayLabel
        routine.scheduledDays.isNotEmpty() -> {
            routine.scheduledDays.mapNotNull { s.dayNamesShort.getOrNull(it - 1) }.joinToString(" · ")
        }
        routine.lastPerformedDaysAgo != null -> s.lastPerformedDaysAgo(routine.lastPerformedDaysAgo.toString())
        else -> s.unscheduledLabel
    }
    val previewTemplates = routine.exerciseTemplates
    val previewText = when {
        previewTemplates.isEmpty() -> routine.localizedMuscleFocus(s)
        previewTemplates.size <= 2 -> previewTemplates.joinToString(" · ") { it.name }
        else -> previewTemplates.take(2).joinToString(" · ") { it.name } + " · " +
            s.moreExercisesCount(previewTemplates.size - 2)
    }

    HairlineRow(
        minHeight = 84.dp,
        contentPadding = PaddingValues(vertical = 16.dp),
        onClick = onClick
    ) {
        // Left day column
        Column(
            modifier = Modifier
                .widthIn(
                    min = if (metrics.isUltraCompact) 62.dp else 74.dp,
                    max = if (metrics.isUltraCompact) 82.dp else 104.dp
                )
                .padding(end = metrics.smallGap),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SectionLabel(
                text = dayText,
                color = if (isScheduledToday) colors.accentText else colors.textSecondary,
                maxLines = 3
            )
        }

        // Center: bold routine name + meta + 2-exercise preview
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = metrics.smallGap),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = routine.localizedTitle(s),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = colors.textPrimary
                )
            )
            Text(
                text = "${routine.localizedMuscleFocus(s)} · ${routine.estimatedDurationMinutes} ${s.minAbbrev} · ${routine.localizedRpeTier(s)}",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary
                )
            )
            Text(
                text = previewText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textPreview
                )
            )
        }

        // Right: Round 48dp Play button + overflow menu for Share/Delete
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val (playInteraction, playScale) = rememberKumaPressScale(targetScale = 0.90f)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .kumaScale(playScale)
                    .clip(CircleShape)
                    .background(if (isScheduledToday) colors.accentFill else colors.surface)
                    .clickable(
                        interactionSource = playInteraction,
                        indication = LocalIndication.current,
                        onClick = onStart
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = s.startRoutineButton,
                    tint = if (isScheduledToday) colors.onAccentFill else colors.accentText,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (onShare != null || onDelete != null) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { showOverflowMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = s.overflowMenuDesc,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        containerColor = colors.surface
                    ) {
                        if (onShare != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = s.shareExportToAppsButton,
                                        color = colors.textPrimary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onShare()
                                }
                            )
                        }
                        if (onDelete != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = s.delete,
                                        color = colors.error
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class RoutinesOverlayStage { DETAIL, CREATE }

internal fun sortRoutinesByScheduleDay(
    routines: List<RoutineBlueprint>,
    firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.MONDAY
): List<RoutineBlueprint> {
    val startDay = when (firstDayOfWeek) {
        FirstDayOfWeek.MONDAY -> 1
        FirstDayOfWeek.SUNDAY -> 7
        FirstDayOfWeek.SATURDAY -> 6
    }
    return routines.sortedBy { routine ->
        routine.scheduledDays
            .filter { it in 1..7 }
            .minOfOrNull { day -> (day - startDay + 7) % 7 }
            ?: Int.MAX_VALUE
    }
}


