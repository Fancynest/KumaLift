package com.bearbones.kumalift.features.logger

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.localization.localizedEquipmentDetail
import com.bearbones.kumalift.core.localization.localizedMuscleSubtitle
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.GymEquipmentProfile
import com.bearbones.kumalift.domain.model.SmartExerciseAlternativeAdvisor
import com.bearbones.kumalift.features.settings.localizedDisplayName
import kotlinx.coroutines.launch

enum class SmartGymSheetStep {
    ACTIONS,
    ALTERNATIVES
}

private const val FILTER_ALL = "ALL"
private const val FILTER_SINGLE_DB = "SINGLE_DB"

/**
 * Session-only bottom sheet for handling occupied gym equipment without mutating the source routine.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartGymModeSheet(
    currentExercise: Exercise,
    nextActiveExerciseName: String?,
    allExercises: List<Exercise>,
    activeProfile: GymEquipmentProfile? = null,
    initialStep: SmartGymSheetStep = SmartGymSheetStep.ACTIONS,
    onDefer: () -> Unit,
    onSwapWithNext: () -> Unit,
    onSelectReplacement: (Exercise, Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var stepIsAlternatives by rememberSaveable { mutableStateOf(initialStep == SmartGymSheetStep.ALTERNATIVES) }
    var selectedFilter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    var onlyProfileEquipment by rememberSaveable(activeProfile?.id) {
        mutableStateOf(activeProfile != null && activeProfile.availableEquipment.size < Equipment.entries.size)
    }
    var manualSearchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isClosing by remember { mutableStateOf(false) }

    val step = if (stepIsAlternatives) SmartGymSheetStep.ALTERNATIVES else SmartGymSheetStep.ACTIONS
    val canBackToActions = initialStep == SmartGymSheetStep.ACTIONS

    // Capture initial context once per sheet instance so post-action dismiss doesn't flash new state mid-slide.
    val snapshotExercise = remember { currentExercise }
    val snapshotNextName = remember { nextActiveExerciseName }

    fun closeWithAction(action: (() -> Unit)? = null) {
        if (isClosing) return
        isClosing = true
        scope.launch {
            runCatching { sheetState.hide() }
        }.invokeOnCompletion {
            action?.invoke()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isClosing) {
                isClosing = true
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(PillShape)
                    .background(colors.border)
            )
        }
    ) {
        KumaBackHandler(enabled = !isClosing && canBackToActions && step == SmartGymSheetStep.ALTERNATIVES) {
            stepIsAlternatives = false
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                KumaMotion.expandFadeEnter(reducedMotion) togetherWith KumaMotion.shrinkFadeExit(reducedMotion)
            }
        ) { activeStep ->
            when (activeStep) {
                SmartGymSheetStep.ACTIONS -> {
                    SmartGymActionsStepContent(
                        exerciseName = snapshotExercise.name,
                        nextActiveExerciseName = snapshotNextName,
                        isClosing = isClosing,
                        onDefer = { closeWithAction(onDefer) },
                        onGoAlternatives = { if (!isClosing) stepIsAlternatives = true },
                        onSwapWithNext = { closeWithAction(onSwapWithNext) },
                        onClose = { closeWithAction() }
                    )
                }

                SmartGymSheetStep.ALTERNATIVES -> {
                    SmartGymAlternativesStepContent(
                        currentExercise = snapshotExercise,
                        allExercises = allExercises,
                        activeProfile = activeProfile,
                        onlyProfileEquipment = onlyProfileEquipment,
                        onToggleProfileEquipment = {
                            if (!isClosing) {
                                val nextOnlyProfile = !onlyProfileEquipment
                                onlyProfileEquipment = nextOnlyProfile
                                val nextAllowed = if (nextOnlyProfile) activeProfile?.availableEquipment else null
                                if (nextAllowed != null) {
                                    val eqFilter = Equipment.entries.firstOrNull { it.name == selectedFilter }
                                    val keep = selectedFilter == FILTER_ALL ||
                                        (selectedFilter == FILTER_SINGLE_DB && Equipment.DUMBBELL in nextAllowed) ||
                                        (eqFilter != null && eqFilter in nextAllowed)
                                    if (!keep) selectedFilter = FILTER_ALL
                                }
                            }
                        },
                        selectedFilter = selectedFilter,
                        onSelectFilter = { if (!isClosing) selectedFilter = it },
                        manualSearchOpen = manualSearchOpen,
                        onToggleManualSearch = {
                            if (!isClosing) {
                                manualSearchOpen = !manualSearchOpen
                                if (!manualSearchOpen) searchQuery = ""
                            }
                        },
                        searchQuery = searchQuery,
                        onSearchQueryChange = { if (!isClosing) searchQuery = it },
                        showBackButton = canBackToActions,
                        onBack = { if (!isClosing && canBackToActions) stepIsAlternatives = false },
                        onClose = { closeWithAction() },
                        onPickExercise = { chosen, preferredImplCount ->
                            closeWithAction { onSelectReplacement(chosen, preferredImplCount) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetRoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SmartGymActionsStepContent(
    exerciseName: String,
    nextActiveExerciseName: String?,
    isClosing: Boolean,
    onDefer: () -> Unit,
    onGoAlternatives: () -> Unit,
    onSwapWithNext: () -> Unit,
    onClose: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = exerciseName,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = s.equipmentBusySubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )
            }
            SheetRoundIconButton(
                icon = Icons.Default.Close,
                contentDescription = s.close,
                tint = colors.textSecondary,
                onClick = onClose
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceVariant)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
        ) {
            SmartGymActionRow(
                icon = Icons.Outlined.Schedule,
                title = s.deferExerciseTitle,
                subtitle = s.deferExerciseSubtitle,
                enabled = !isClosing,
                onClick = onDefer
            )
            HorizontalDivider(color = colors.border, thickness = 1.dp)
            SmartGymActionRow(
                icon = Icons.Rounded.Sync,
                title = s.replaceExerciseSessionTitle,
                subtitle = s.replaceExerciseSessionSubtitle,
                enabled = !isClosing,
                onClick = onGoAlternatives
            )
            HorizontalDivider(color = colors.border, thickness = 1.dp)
            SmartGymActionRow(
                icon = Icons.Default.SwapVert,
                title = s.swapOrderTitle,
                subtitle = nextActiveExerciseName?.let { s.swapOrderSubtitle(it) } ?: s.swapOrderLastHint,
                enabled = !isClosing && nextActiveExerciseName != null,
                onClick = onSwapWithNext
            )
        }
    }
}

@Composable
private fun SmartGymActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
            )
            Text(
                text = subtitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SmartGymAlternativesStepContent(
    currentExercise: Exercise,
    allExercises: List<Exercise>,
    activeProfile: GymEquipmentProfile?,
    onlyProfileEquipment: Boolean,
    onToggleProfileEquipment: () -> Unit,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    manualSearchOpen: Boolean,
    onToggleManualSearch: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onPickExercise: (Exercise, Int?) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(manualSearchOpen) {
        if (manualSearchOpen) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val isSingleDb = selectedFilter == FILTER_SINGLE_DB
    val equipFilter = Equipment.entries.firstOrNull { it.name == selectedFilter }
    val allowedEquipment = if (onlyProfileEquipment) activeProfile?.availableEquipment else null
    val restrictedProfile = activeProfile?.takeIf { it.availableEquipment.size < Equipment.entries.size }

    val filterOptions = remember(allowedEquipment) {
        (listOf(FILTER_ALL, FILTER_SINGLE_DB) + Equipment.entries.map { it.name }).filter { key ->
            when (key) {
                FILTER_ALL -> true
                FILTER_SINGLE_DB -> allowedEquipment == null || Equipment.DUMBBELL in allowedEquipment
                else -> allowedEquipment == null || Equipment.entries.firstOrNull { it.name == key } in allowedEquipment
            }
        }
    }

    val displayedExercises = remember(
        currentExercise,
        allExercises,
        selectedFilter,
        manualSearchOpen,
        searchQuery,
        allowedEquipment,
        activeProfile?.dumbbellCount,
        s
    ) {
        val raw = if (manualSearchOpen) {
            SmartExerciseAlternativeAdvisor.searchManualAlternatives(
                targetExercise = currentExercise,
                allExercises = allExercises,
                query = searchQuery,
                equipmentFilter = equipFilter,
                singleDumbbellOnly = isSingleDb,
                limit = 30,
                localizedMuscleLabel = { it.label(s) },
                localizedEquipmentLabel = { it.label(s) },
                allowedEquipment = allowedEquipment
            )
        } else {
            SmartExerciseAlternativeAdvisor.findAlternatives(
                targetExercise = currentExercise,
                allExercises = allExercises,
                equipmentFilter = equipFilter,
                limit = 12,
                singleDumbbellOnly = isSingleDb,
                preferDifferentEquipment = true,
                matchLoggingType = true,
                allowedEquipment = allowedEquipment
            ).map { it.exercise }
        }
        if (activeProfile?.dumbbellCount == 1 && !isSingleDb) {
            raw.sortedByDescending { candidate ->
                candidate.equipment == Equipment.DUMBBELL && candidate.defaultImplementCount() == 1
            }
        } else {
            raw
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val listMaxHeight = (maxHeight * 0.45f).coerceIn(140.dp, 320.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showBackButton) {
                    SheetRoundIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.back,
                        tint = colors.textPrimary,
                        onClick = onBack
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.replaceExerciseSessionTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                    Text(
                        text = s.sessionOnlyReplaceHint,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )
                }
                SheetRoundIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = s.close,
                    tint = colors.textSecondary,
                    onClick = onClose
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                if (restrictedProfile != null) {
                    item(key = "profile_scope") {
                        val chipBg by animateColorAsState(
                            targetValue = if (onlyProfileEquipment) colors.accentTint else colors.surfaceVariant,
                            animationSpec = KumaMotion.colorSpec(reducedMotion)
                        )
                        val chipFg by animateColorAsState(
                            targetValue = if (onlyProfileEquipment) colors.accentTextOnTint else colors.textSecondary,
                            animationSpec = KumaMotion.colorSpec(reducedMotion)
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(PillShape)
                                .background(chipBg)
                                .clickable(onClick = onToggleProfileEquipment)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (onlyProfileEquipment) {
                                    s.smartGymMatchesProfile(restrictedProfile.localizedDisplayName(s))
                                } else {
                                    s.smartGymAllEquipmentToggle
                                },
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = chipFg
                                )
                            )
                        }
                    }
                }
                items(filterOptions) { filterKey ->
                    val isSelected = filterKey == selectedFilter
                    val chipLabel = when (filterKey) {
                        FILTER_ALL -> s.allEquipmentLabel
                        FILTER_SINGLE_DB -> s.singleDumbbellFilterLabel
                        else -> Equipment.entries.first { it.name == filterKey }.label(s)
                    }
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) colors.accentFill else colors.surfaceVariant,
                        animationSpec = KumaMotion.colorSpec(reducedMotion)
                    )
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) colors.onAccentFill else colors.textSecondary,
                        animationSpec = KumaMotion.colorSpec(reducedMotion)
                    )
                    val borderCol by animateColorAsState(
                        targetValue = if (isSelected) colors.accentFill else colors.border,
                        animationSpec = KumaMotion.colorSpec(reducedMotion)
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(PillShape)
                            .background(bg)
                            .border(1.dp, borderCol, PillShape)
                            .clickable { onSelectFilter(filterKey) }
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chipLabel,
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = fg
                            )
                        )
                    }
                }
            }

            if (manualSearchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = s.searchExercisePlaceholder,
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = s.close,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = colors.border,
                        focusedContainerColor = colors.surfaceVariant,
                        unfocusedContainerColor = colors.surfaceVariant,
                        cursorColor = colors.accentText
                    )
                )
            }

            if (displayedExercises.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = s.noMatchingExercisesLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    )
                    TextButton(
                        onClick = {
                            onSelectFilter(FILTER_ALL)
                            onSearchQueryChange("")
                        },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(
                            text = s.resetFilterAction,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accentText
                            )
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = listMaxHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                ) {
                    itemsIndexed(displayedExercises, key = { _, ex -> ex.id }) { idx, candidate ->
                        val singleDbTag = if (isSingleDb || (activeProfile?.dumbbellCount == 1 && candidate.equipment == Equipment.DUMBBELL)) {
                            " · ${s.implementCountChip(1, false)}"
                        } else ""
                        val metaLine = "${candidate.localizedEquipmentDetail(s)} · ${candidate.localizedMuscleSubtitle(s)}$singleDbTag"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable(
                                    role = Role.Button,
                                    indication = LocalIndication.current,
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                ) {
                                    val preferredImpl = when {
                                        isSingleDb -> 1
                                        candidate.allowsMultipleImplements && activeProfile?.maxImplementCountFor(candidate.equipment) == 1 -> 1
                                        else -> null
                                    }
                                    onPickExercise(candidate, preferredImpl)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = candidate.name,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                )
                                Text(
                                    text = metaLine,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (idx < displayedExercises.lastIndex) {
                            HorizontalDivider(color = colors.border, thickness = 1.dp)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onToggleManualSearch)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (manualSearchOpen) s.backToSuggestionsAction else s.searchLibraryFallbackAction,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
