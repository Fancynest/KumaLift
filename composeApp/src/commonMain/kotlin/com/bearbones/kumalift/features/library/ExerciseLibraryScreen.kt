package com.bearbones.kumalift.features.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.DropdownChipShape
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.HairlineRow
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaOriginOverlayHost
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.KumaUnderlineTabRow
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.SearchFieldShape
import com.bearbones.kumalift.core.designsystem.SectionLabel
import com.bearbones.kumalift.core.designsystem.ThumbnailSquareShape
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.designsystem.kumaOriginSource
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.localization.localizedEquipmentDetail
import com.bearbones.kumalift.core.localization.localizedMuscleSubtitle
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.data.repository.ExerciseRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.features.settings.GymProfilePickerDialog
import com.bearbones.kumalift.features.settings.localizedDisplayName

private enum class LibraryOverlayTarget {
    DETAIL,
    CREATE,
    EDIT
}

@Composable
fun ExerciseLibraryScreen(
    exerciseRepository: ExerciseRepository,
    workoutRepository: WorkoutRepository? = null,
    settingsRepository: SettingsRepository? = null,
    personalRecordRepository: com.bearbones.kumalift.data.repository.PersonalRecordRepository? = null,
    filterState: LibraryFilterState = rememberLibraryFilterState(),
    listState: LazyListState = rememberLazyListState(),
    isTabActive: Boolean = true,
    onSubViewActiveChanged: ((Boolean) -> Unit)? = null,
    onExerciseSelected: ((Exercise) -> Unit)? = null,
    onCustomExerciseMutated: ((Exercise) -> Unit)? = null,
    onDeleteCustomExercise: ((Exercise) -> Unit)? = null
) {
    var selectedExerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    var cachedDetailExerciseId by remember { mutableStateOf<String?>(null) }
    if (selectedExerciseId != null) {
        cachedDetailExerciseId = selectedExerciseId
    }
    var isCreatingExercise by rememberSaveable { mutableStateOf(false) }
    var editingExerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    var cachedEditExerciseId by remember { mutableStateOf<String?>(null) }
    if (editingExerciseId != null) {
        cachedEditExerciseId = editingExerciseId
    }
    val allExercises by exerciseRepository.exercises.collectAsState()
    val activeWorkout by (workoutRepository?.activeWorkout ?: remember { kotlinx.coroutines.flow.MutableStateFlow(null) }).collectAsState()

    androidx.compose.runtime.LaunchedEffect(selectedExerciseId != null || isCreatingExercise || editingExerciseId != null) {
        onSubViewActiveChanged?.invoke(selectedExerciseId != null || isCreatingExercise || editingExerciseId != null)
    }

    KumaBackHandler(enabled = isTabActive && editingExerciseId != null) {
        editingExerciseId = null
    }
    KumaBackHandler(enabled = isTabActive && selectedExerciseId != null && editingExerciseId == null) {
        selectedExerciseId = null
    }
    KumaBackHandler(enabled = isTabActive && isCreatingExercise && selectedExerciseId == null && editingExerciseId == null) {
        isCreatingExercise = false
    }

    val overlayTarget = when {
        editingExerciseId != null -> LibraryOverlayTarget.EDIT
        selectedExerciseId != null -> LibraryOverlayTarget.DETAIL
        isCreatingExercise -> LibraryOverlayTarget.CREATE
        else -> null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ExerciseCatalogList(
            exerciseRepository = exerciseRepository,
            workoutRepository = workoutRepository,
            settingsRepository = settingsRepository,
            filterState = filterState,
            listState = listState,
            onOpenDetail = { selectedExerciseId = it.id },
            onOpenCreate = { isCreatingExercise = true },
            onAddExercise = { exercise ->
                workoutRepository?.addExerciseToActiveWorkout(exercise)
                onExerciseSelected?.invoke(exercise)
            }
        )

        KumaOriginOverlayHost(
            targetState = overlayTarget,
            originKeyFor = { target ->
                when (target) {
                    LibraryOverlayTarget.DETAIL, LibraryOverlayTarget.EDIT -> "library_detail"
                    LibraryOverlayTarget.CREATE -> "library_create"
                }
            }
        ) { target ->
            when (target) {
                LibraryOverlayTarget.DETAIL -> {
                    val targetId = selectedExerciseId ?: cachedDetailExerciseId
                    val detailedExercise = allExercises.find { it.id == targetId }
                    if (detailedExercise != null) {
                        ExerciseDetailScreen(
                            exercise = detailedExercise,
                            settingsRepository = settingsRepository,
                            personalRecordRepository = personalRecordRepository,
                            workoutRepository = workoutRepository,
                            onNavigateBack = { selectedExerciseId = null },
                            onAddExercise = if (activeWorkout != null) {
                                {
                                    workoutRepository?.addExerciseToActiveWorkout(detailedExercise)
                                    onExerciseSelected?.invoke(detailedExercise)
                                }
                            } else null,
                            onEditExercise = if (detailedExercise.isCustomExercise) {
                                { editingExerciseId = detailedExercise.id }
                            } else null,
                            onDeleteExercise = if (detailedExercise.isCustomExercise) {
                                {
                                    val deleted = exerciseRepository.deleteCustomExercise(detailedExercise.id)
                                    if (deleted != null) {
                                        com.bearbones.kumalift.core.media.PlatformExerciseMediaStorage.deleteMediaFile(deleted.gifUrl)
                                        onDeleteCustomExercise?.invoke(deleted)
                                    }
                                    editingExerciseId = null
                                    selectedExerciseId = null
                                }
                            } else null,
                            onSaveNote = { note ->
                                exerciseRepository.updatePinnedNote(detailedExercise.id, note)
                            }
                        )
                    }
                }
                LibraryOverlayTarget.CREATE -> {
                    CreateExerciseScreen(
                        onNavigateBack = { isCreatingExercise = false },
                        onSaveExercise = { draft ->
                            val created = exerciseRepository.addCustomExercise(
                                name = draft.name,
                                primaryMuscle = draft.primaryMuscle,
                                equipment = draft.equipment,
                                secondaryMuscles = draft.secondaryMuscles,
                                movementType = draft.movementType,
                                loggingType = draft.loggingType,
                                subMuscle = draft.subMuscle,
                                secondaryMuscleDetails = draft.secondaryMuscleDetails,
                                equipmentDetail = draft.equipmentDetail,
                                description = draft.description,
                                instructionSteps = draft.instructionSteps,
                                mediaPath = draft.mediaPath
                            )
                            onCustomExerciseMutated?.invoke(created)
                            isCreatingExercise = false
                            selectedExerciseId = created.id
                        }
                    )
                }
                LibraryOverlayTarget.EDIT -> {
                    val targetEditId = editingExerciseId ?: cachedEditExerciseId
                    val existing = allExercises.find { it.id == targetEditId }
                    if (existing != null) {
                        CreateExerciseScreen(
                            initialExercise = existing,
                            onNavigateBack = { editingExerciseId = null },
                            onSaveExercise = { draft ->
                                val updated = exerciseRepository.updateCustomExercise(
                                    exerciseId = existing.id,
                                    name = draft.name,
                                    primaryMuscle = draft.primaryMuscle,
                                    equipment = draft.equipment,
                                    secondaryMuscles = draft.secondaryMuscles,
                                    movementType = draft.movementType,
                                    loggingType = draft.loggingType,
                                    subMuscle = draft.subMuscle,
                                    secondaryMuscleDetails = draft.secondaryMuscleDetails,
                                    equipmentDetail = draft.equipmentDetail,
                                    description = draft.description,
                                    instructionSteps = draft.instructionSteps,
                                    mediaPath = draft.mediaPath
                                )
                                if (updated != null) {
                                    onCustomExerciseMutated?.invoke(updated)
                                }
                                editingExerciseId = null
                            },
                            onDeleteExercise = {
                                val deleted = exerciseRepository.deleteCustomExercise(existing.id)
                                if (deleted != null) {
                                    com.bearbones.kumalift.core.media.PlatformExerciseMediaStorage.deleteMediaFile(deleted.gifUrl)
                                    onDeleteCustomExercise?.invoke(deleted)
                                }
                                editingExerciseId = null
                                selectedExerciseId = null
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseCatalogList(
    exerciseRepository: ExerciseRepository,
    workoutRepository: WorkoutRepository?,
    settingsRepository: SettingsRepository?,
    filterState: LibraryFilterState,
    listState: LazyListState,
    onOpenDetail: (Exercise) -> Unit,
    onOpenCreate: () -> Unit,
    onAddExercise: (Exercise) -> Unit
) {
    val allExercises by exerciseRepository.exercises.collectAsState()
    val activeWorkout = workoutRepository?.activeWorkout?.collectAsState()?.value
    val settings = settingsRepository?.settings?.collectAsState()?.value
    val language = settings?.appearance?.language ?: AppLanguage.SYSTEM
    val colors = LocalKumaColors.current
    val s = LocalStrings.current

    val equipmentProfiles = remember(settings?.equipment) { settings?.equipment?.resolvedProfiles().orEmpty() }
    val activeProfile = remember(settings?.equipment) { settings?.equipment?.effectiveActiveProfile() }
    var showProfilePicker by remember { mutableStateOf(false) }

    if (showProfilePicker && settingsRepository != null && activeProfile != null) {
        GymProfilePickerDialog(
            profiles = equipmentProfiles,
            activeProfileId = activeProfile.id,
            onSelectProfile = { profileId -> settingsRepository.selectEquipmentProfile(profileId) },
            onDismiss = { showProfilePicker = false }
        )
    }

    val filteredExercises = remember(
        allExercises,
        filterState.searchQuery,
        filterState.selectedMuscle,
        filterState.selectedEquipment,
        filterState.selectedMovementType,
        filterState.onlyCustom,
        filterState.onlyMyGym,
        activeProfile?.availableEquipment
    ) {
        if (!filterState.isActive) {
            allExercises
        } else {
            allExercises.filter { filterState.matches(it, activeProfile?.availableEquipment) }
        }
    }

    val muscleFilters = remember {
        listOf<MuscleGroup?>(null) + MuscleGroup.entries.filter { it != MuscleGroup.FULL_BODY }
    }
    val selectedMuscleIdx = muscleFilters.indexOf(filterState.selectedMuscle).coerceAtLeast(0)

    var showEquipmentMenu by remember { mutableStateOf(false) }
    var showTypeMenu by remember { mutableStateOf(false) }

    val metrics = KumaTheme.metrics
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Editorial Header: Title + Create CTA (>= 48dp hit target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = metrics.screenHorizontalPadding, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KumaFitText(
                    text = s.exercisesTitle,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = metrics.smallGap),
                    maxLines = 2,
                    minFontSize = 18.sp,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = colors.textPrimary
                    )
                )

                val (createInteraction, createScale) = rememberKumaPressScale(targetScale = 0.94f)
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .kumaOriginSource(
                            originKey = "library_create",
                            cornerRadius = 14.dp,
                            tintColor = colors.surface
                        )
                        .kumaScale(createScale)
                        .clickable(
                            interactionSource = createInteraction,
                            indication = LocalIndication.current,
                            onClick = onOpenCreate
                        )
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    KumaFitText(
                        text = s.createExerciseButton,
                        maxLines = 1,
                        minFontSize = 11.sp,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.accentText
                        )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = metrics.screenHorizontalPadding)
            ) {
                // Search Bar: surface (#1A1A18), radius 16dp, min height 52dp, NO border
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(SearchFieldShape)
                        .background(colors.surface)
                        .padding(horizontal = metrics.cardPadding, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = s.search,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (filterState.searchQuery.isEmpty()) {
                            Text(
                                text = s.searchExerciseHint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textSecondary
                                )
                            )
                        }
                        BasicTextField(
                            value = filterState.searchQuery,
                            onValueChange = { filterState.searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textPrimary
                            ),
                            cursorBrush = SolidColor(colors.accentText),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    AnimatedVisibility(
                        visible = filterState.searchQuery.isNotEmpty(),
                        enter = if (LocalKumaReducedMotion.current) fadeIn() else scaleIn(initialScale = 0.8f) + fadeIn(),
                        exit = if (LocalKumaReducedMotion.current) fadeOut() else scaleOut(targetScale = 0.8f) + fadeOut()
                    ) {
                        val (clearInteraction, clearScale) = rememberKumaPressScale(targetScale = 0.90f)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .kumaScale(clearScale)
                                .clickable(
                                    interactionSource = clearInteraction,
                                    indication = LocalIndication.current
                                ) { filterState.searchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = s.close,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Horizontal Scrollable Muscle Filter Tabs (underlined)
                KumaUnderlineTabRow(
                    labels = muscleFilters.map { it?.label(s) ?: s.allMusclesFilter },
                    selectedIndex = selectedMuscleIdx,
                    onSelect = { idx ->
                        val picked = muscleFilters[idx]
                        filterState.selectedMuscle = if (picked != null && filterState.selectedMuscle == picked) null else picked
                    },
                    scrollable = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Equipment & Type Compact Side-by-Side Dropdowns (44dp visual, >=48dp touch target)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        CompactFilterDropdownButton(
                            label = filterState.selectedEquipment?.label ?: s.allEquipmentFilter,
                            isActive = filterState.selectedEquipment != null,
                            isExpanded = showEquipmentMenu,
                            onClick = { showEquipmentMenu = true }
                        )
                        DropdownMenu(
                            expanded = showEquipmentMenu,
                            onDismissRequest = { showEquipmentMenu = false },
                            containerColor = colors.surface
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = s.allEquipmentFilter,
                                        color = if (filterState.selectedEquipment == null) colors.accentText else colors.textPrimary
                                    )
                                },
                                onClick = {
                                    filterState.selectedEquipment = null
                                    showEquipmentMenu = false
                                }
                            )
                            Equipment.entries.forEach { eq ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = eq.label(s),
                                            color = if (filterState.selectedEquipment == eq) colors.accentText else colors.textPrimary
                                        )
                                    },
                                    onClick = {
                                        filterState.selectedEquipment = eq
                                        showEquipmentMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        CompactFilterDropdownButton(
                            label = filterState.selectedMovementType?.label ?: s.allTypesFilter,
                            isActive = filterState.selectedMovementType != null,
                            isExpanded = showTypeMenu,
                            onClick = { showTypeMenu = true }
                        )
                        DropdownMenu(
                            expanded = showTypeMenu,
                            onDismissRequest = { showTypeMenu = false },
                            containerColor = colors.surface
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = s.allTypesFilter,
                                        color = if (filterState.selectedMovementType == null) colors.accentText else colors.textPrimary
                                    )
                                },
                                onClick = {
                                    filterState.selectedMovementType = null
                                    showTypeMenu = false
                                }
                            )
                            MovementType.entries.forEach { mt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mt.label(s),
                                            color = if (filterState.selectedMovementType == mt) colors.accentText else colors.textPrimary
                                        )
                                    },
                                    onClick = {
                                        filterState.selectedMovementType = mt
                                        showTypeMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Formatted exercise count as SectionLabel + optional Reset action
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val countFormatted = NumberFormatUtils.formatIntegerWithSeparators(
                            filteredExercises.size.toLong(),
                            language
                        )
                        SectionLabel(
                            text = "$countFormatted ${s.tabExercises}",
                            maxLines = 1,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(end = 8.dp)
                        )

                        AnimatedVisibility(
                            visible = filterState.isActive,
                            enter = if (LocalKumaReducedMotion.current) fadeIn() else fadeIn() + scaleIn(initialScale = 0.9f),
                            exit = if (LocalKumaReducedMotion.current) fadeOut() else fadeOut() + scaleOut(targetScale = 0.9f)
                        ) {
                            val (resetInteraction, resetScale) = rememberKumaPressScale(targetScale = 0.95f)
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .kumaScale(resetScale)
                                    .clickable(
                                        interactionSource = resetInteraction,
                                        indication = LocalIndication.current
                                    ) { filterState.reset() }
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                SectionLabel(
                                    text = s.resetFilters,
                                    color = colors.accentText
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (activeProfile != null) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(PillShape)
                                    .background(if (filterState.onlyMyGym) colors.accentFill else colors.surface)
                                    .clickable { filterState.onlyMyGym = !filterState.onlyMyGym }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.myGymFilterBadge,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (filterState.onlyMyGym) colors.onAccentFill else colors.textSecondary
                                    )
                                )
                            }
                            if (equipmentProfiles.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 34.dp)
                                        .clip(PillShape)
                                        .background(colors.surface)
                                        .clickable { showProfilePicker = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${activeProfile.localizedDisplayName(s)} ▾",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
                                        )
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .clip(PillShape)
                                .background(if (filterState.onlyCustom) colors.accentFill else colors.surface)
                                .clickable { filterState.onlyCustom = !filterState.onlyCustom }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.customFilterBadge,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (filterState.onlyCustom) colors.onAccentFill else colors.textSecondary
                                )
                            )
                        }
                    }
                }

                HairlineDivider()

                // Hairline Exercise List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .kumaKeyboardAvoidance(),
                    contentPadding = PaddingValues(bottom = rememberKumaBottomScrollClearance(20.dp))
                ) {
                    if (filteredExercises.isEmpty()) {
                        item(key = "empty_library_state") {
                            val colors = LocalKumaColors.current
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = colors.textSubtle,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = s.exercisesFoundCount(0),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textSecondary
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                if (filterState.isActive) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(PillShape)
                                            .background(colors.accentTint)
                                            .clickable { filterState.reset() }
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = s.resetFilters,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = colors.accentTextOnTint
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = filteredExercises,
                            key = { it.id },
                            contentType = { "exercise_row" }
                        ) { exercise ->
                            ExerciseRowItem(
                                exercise = exercise,
                                hasActiveWorkout = activeWorkout != null,
                                onItemClick = { onOpenDetail(exercise) },
                                onAddClick = { onAddExercise(exercise) }
                            )
                        }
                    }

                }
            }
        }
    }
}

@Composable
private fun CompactFilterDropdownButton(
    label: String,
    isActive: Boolean,
    isExpanded: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current
    val (interactionSource, pressScale) = rememberKumaPressScale(targetScale = 0.96f)
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = if (reducedMotion) androidx.compose.animation.core.tween(80) else KumaMotion.snappySpec()
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .kumaScale(pressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        val metrics = KumaTheme.metrics
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(DropdownChipShape)
                .background(colors.surface)
                .padding(horizontal = if (metrics.isUltraCompact) 8.dp else 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            KumaFitText(
                text = label,
                maxLines = 2,
                minFontSize = 9.5.sp,
                preventMidWordBreak = true,
                modifier = Modifier.weight(1f).padding(end = 4.dp),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isActive) colors.accentText else colors.textPrimary
                )
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = if (isActive) colors.accentText else colors.textSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }
    }
}

@Composable
private fun ExerciseRowItem(
    exercise: Exercise,
    hasActiveWorkout: Boolean,
    onItemClick: () -> Unit,
    onAddClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    val metrics = KumaTheme.metrics
    val s = LocalStrings.current
    HairlineRow(
        minHeight = 72.dp,
        contentPadding = PaddingValues(vertical = 12.dp),
        modifier = Modifier.kumaOriginSource(
            originKey = "library_detail",
            cornerRadius = 12.dp,
            tintColor = colors.canvas
        ),
        onClick = onItemClick
    ) {
        // Responsive square-rounded thumbnail (#F4F1EA backing so white dataset artwork stays crisp)
        ExerciseThumbnail(
            exercise = exercise,
            size = metrics.thumbnailSize,
            shape = ThumbnailSquareShape
        )

        Spacer(modifier = Modifier.width(if (metrics.isUltraCompact) 10.dp else 14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = metrics.smallGap),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = exercise.name,
                style = KumaTheme.typography.exerciseName.copy(
                    color = colors.textPrimary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = exercise.localizedMuscleSubtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (exercise.isCustomExercise) {
                Text(
                    text = "${s.customFilterBadge} · ${exercise.localizedEquipmentDetail(s)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.accentText,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (hasActiveWorkout) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = metrics.smallGap),
                contentAlignment = Alignment.Center
            ) {
                KumaFitText(
                    text = s.addExerciseToWorkout,
                    maxLines = 1,
                    minFontSize = 10.sp,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = colors.accentText
                    )
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
