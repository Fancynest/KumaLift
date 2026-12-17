package com.bearbones.kumalift.features.routines

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import com.bearbones.kumalift.core.designsystem.KumaMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.bearbones.kumalift.domain.model.RoutineExerciseConfig
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaDeleteConfirmationDialog
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.localization.localizedMuscleSubtitle
import com.bearbones.kumalift.core.localization.routineRestBadgeLabel
import com.bearbones.kumalift.core.media.ExerciseThumbnailMedia
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.formatHoldDurationCompact
import com.bearbones.kumalift.data.local.ExerciseDataset
import com.bearbones.kumalift.data.repository.ExerciseRepository
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.EquipmentSettings
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.RpeTier
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.WarmupSetCalculator
import com.bearbones.kumalift.domain.model.localizedTitle
import com.bearbones.kumalift.domain.model.localizedRpeTier
import com.bearbones.kumalift.domain.model.localizedSplitCategory
import com.bearbones.kumalift.domain.model.RoutineSetConfig
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.features.logger.CustomRestTimerDialog
import com.bearbones.kumalift.features.logger.DurationInputDialog
import com.bearbones.kumalift.features.logger.ExerciseOptionsMenuButton
import com.bearbones.kumalift.features.logger.ExerciseRestTimerDialog
import com.bearbones.kumalift.features.logger.ImplementCountToggle
import com.bearbones.kumalift.features.logger.PlateCalculatorDialog
import com.bearbones.kumalift.features.logger.PrevInputDialog
import com.bearbones.kumalift.features.logger.RepsInputDialog
import com.bearbones.kumalift.features.logger.RpePickerDialog
import com.bearbones.kumalift.features.logger.SetTypeBadgeSelector
import com.bearbones.kumalift.features.logger.SmartAlternativeDialog
import com.bearbones.kumalift.features.logger.WeightInputDialog
import com.bearbones.kumalift.features.logger.formatDerivedTotalLoadCaption
import com.bearbones.kumalift.features.logger.formatPreviousSetDisplay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateRoutineScreen(
    exerciseRepository: ExerciseRepository,
    routineToEdit: RoutineBlueprint? = null,
    currentProgramId: String = com.bearbones.kumalift.domain.model.DEFAULT_PROGRAM_ID,
    weightUnit: WeightUnit = WeightUnit.KG,
    language: AppLanguage = AppLanguage.SYSTEM,
    intensityScale: com.bearbones.kumalift.domain.model.IntensityScale = com.bearbones.kumalift.domain.model.IntensityScale.RPE,
    previousSetsProvider: (String) -> List<SetLog> = { emptyList() },
    implementCountOverrides: Map<String, Int> = emptyMap(),
    onImplementCountOverride: ((String, Int) -> Unit)? = null,
    equipmentSettings: EquipmentSettings = EquipmentSettings(),
    plateCalculatorEnabled: Boolean = true,
    onSelectEquipmentProfile: ((String) -> Unit)? = null,
    onNavigateBack: () -> Unit,
    onSaveRoutine: (RoutineBlueprint) -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current

    val presetCategories = s.presetRoutineCategories
    val initialSplit = routineToEdit?.localizedSplitCategory(s)
    val isInitialPreset = initialSplit != null && presetCategories.dropLast(1).contains(initialSplit)
    val fallbackCategory = presetCategories.firstOrNull() ?: ""
    val customCategoryOption = presetCategories.lastOrNull() ?: ""

    var routineTitle by rememberSaveable(routineToEdit?.id) { mutableStateOf(routineToEdit?.localizedTitle(s) ?: "") }
    var selectedCategory by rememberSaveable(routineToEdit?.id) {
        mutableStateOf(
            when {
                routineToEdit == null -> fallbackCategory
                isInitialPreset -> initialSplit!!
                else -> customCategoryOption
            }
        )
    }
    var customCategory by rememberSaveable(routineToEdit?.id) {
        mutableStateOf(
            if (routineToEdit != null && !isInitialPreset && initialSplit != null && initialSplit != customCategoryOption) {
                initialSplit
            } else {
                ""
            }
        )
    }
    var selectedDays by rememberSaveable(
        routineToEdit?.id,
        stateSaver = listSaver(
            save = { it },
            restore = { it }
        )
    ) {
        mutableStateOf(routineToEdit?.scheduledDays ?: emptyList())
    }
    var selectedDurationMinutes by rememberSaveable(routineToEdit?.id) {
        mutableStateOf(routineToEdit?.estimatedDurationMinutes ?: 60)
    }
    var selectedRpeTier by rememberSaveable(routineToEdit?.id) {
        mutableStateOf(routineToEdit?.localizedRpeTier(s) ?: s.rpeTiers.getOrElse(2) { "Heavy, RPE 8–9" })
    }
    val selectedConfigs = rememberSaveable(
        routineToEdit?.id,
        saver = listSaver(
            save = { configs -> configs.map { Json.encodeToString(it) } },
            restore = { encoded ->
                encoded.mapNotNull { runCatching { Json.decodeFromString<RoutineExerciseConfig>(it) }.getOrNull() }
                    .toMutableStateList()
            }
        )
    ) {
        mutableStateListOf<RoutineExerciseConfig>().apply {
            if (routineToEdit != null) {
                addAll(routineToEdit.effectiveConfigs)
            }
        }
    }
    var hasAttemptedSubmit by rememberSaveable(routineToEdit?.id) { mutableStateOf(false) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    val fallbackItemHeightPx = remember(density) { with(density) { 260.dp.toPx() } }
    val cardHeightsPx = remember { mutableStateMapOf<String, Float>() }
    var activeDragHeightPx by remember { mutableFloatStateOf(fallbackItemHeightPx) }
    var nextEntryKeySeq by rememberSaveable(routineToEdit?.id) { mutableStateOf(0) }
    val selectedEntryKeys = rememberSaveable(
        routineToEdit?.id,
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) {
        mutableStateListOf<String>().apply {
            repeat(selectedConfigs.size) {
                add("entry_${nextEntryKeySeq++}")
            }
        }
    }
    while (selectedEntryKeys.size < selectedConfigs.size) {
        selectedEntryKeys.add("entry_${nextEntryKeySeq++}")
    }
    while (selectedEntryKeys.size > selectedConfigs.size) {
        selectedEntryKeys.removeAt(selectedEntryKeys.lastIndex)
    }
    val allExercises by exerciseRepository.exercises.collectAsState()

    val durationOptions = listOf(30, 45, 60, 75, 90)
    val rpeOptions = s.rpeTiers

    val finalCategory = if (selectedCategory == s.presetRoutineCategories.last()) {
        customCategory.trim().ifBlank { s.custom }
    } else {
        selectedCategory
    }

    val autoMuscleFocus = remember(selectedConfigs.toList(), s) {
        val muscles = selectedConfigs.map { it.exercise.primaryMuscle.label(s) }.distinct()
        if (muscles.isEmpty()) s.muscleFullBody else muscles.joinToString(" · ")
    }

    val isTitleValid = routineTitle.trim().isNotEmpty()
    val isExercisesValid = selectedConfigs.isNotEmpty()
    val isFormValid = isTitleValid && isExercisesValid
    val screenTitle = if (routineToEdit != null) s.editRoutineTitle else s.createRoutineTitle

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KumaColors.CanvasLowest)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Screen Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KumaColors.SurfaceDim)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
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

                    Spacer(modifier = Modifier.width(if (KumaTheme.metrics.isUltraCompact) 8.dp else 12.dp))

                    KumaFitText(
                        text = screenTitle,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        minFontSize = 13.sp,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                }

                Button(
                    onClick = {
                        hasAttemptedSubmit = true
                        if (isFormValid) {
                            val routineId = routineToEdit?.id ?: com.bearbones.kumalift.core.util.IdGenerator.routineId(routineTitle.trim())
                            val muscleCodes = selectedConfigs.map { it.exercise.primaryMuscle.name }.distinct().joinToString(",")
                            val rpeTierCode = RpeTier.fromValue(selectedRpeTier).code
                            val isRenamed = if (routineToEdit != null) {
                                if (routineToEdit.presetKey != null) {
                                    routineTitle.trim() != routineToEdit.localizedTitle(s) || routineToEdit.isUserRenamed
                                } else {
                                    routineToEdit.isUserRenamed
                                }
                            } else {
                                false
                            }
                            val newRoutine = RoutineBlueprint(
                                id = routineId,
                                programId = routineToEdit?.programId ?: currentProgramId,
                                title = routineTitle.trim(),
                                splitCategory = finalCategory,
                                muscleFocus = muscleCodes.ifEmpty { "FULL_BODY" },
                                estimatedDurationMinutes = selectedDurationMinutes,
                                targetRpeTier = rpeTierCode,
                                exerciseTemplates = selectedConfigs.map { it.exercise },
                                exerciseConfigs = selectedConfigs.toList(),
                                plannedSetsPerExercise = selectedConfigs.firstOrNull()?.targetSets ?: 3,
                                scheduledDays = selectedDays.sorted(),
                                presetKey = routineToEdit?.presetKey,
                                isUserRenamed = isRenamed,
                                sharedByCreator = routineToEdit?.sharedByCreator,
                                sharedSourceTitle = routineToEdit?.sharedSourceTitle
                            )
                            onSaveRoutine(newRoutine)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = s.save,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Form Body (LazyColumn for viewport recycling during long routines)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .kumaKeyboardAvoidance(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp,
                    bottom = rememberKumaBottomScrollClearance(24.dp)
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "routine_name") {
                    // Section 1: Routine Name
                    Column {
                        Text(
                            text = s.routineNameLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.accentText,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(KumaColors.SurfaceContainer)
                                .border(
                                    width = 1.dp,
                                    color = if (hasAttemptedSubmit && !isTitleValid) colors.error else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            BasicTextField(
                                value = routineTitle,
                                onValueChange = { routineTitle = it },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = SolidColor(colors.accentText),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { innerTextField ->
                                    if (routineTitle.isEmpty()) {
                                        Text(
                                            text = s.routineNamePlaceholder,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = colors.textSecondary.copy(alpha = 0.45f)
                                            )
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                        }

                        if (hasAttemptedSubmit && !isTitleValid) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = s.routineNameRequiredError,
                                color = colors.error,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                item(key = "routine_category") {
                    // Section 2: Split Category
                    Column {
                        Text(
                            text = s.routineCategoryLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.accentText,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            presetCategories.forEach { category ->
                                val isSelected = selectedCategory == category
                                Box(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                        .clickable { selectedCategory = category }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.onAccentFill else colors.textSecondary
                                        )
                                    )
                                }
                            }
                        }

                        if (selectedCategory == presetCategories.last()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(KumaColors.SurfaceContainer)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                BasicTextField(
                                    value = customCategory,
                                    onValueChange = { customCategory = it },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.textPrimary
                                    ),
                                    cursorBrush = SolidColor(colors.accentText),
                                    modifier = Modifier.fillMaxWidth(),
                                    decorationBox = { innerTextField ->
                                        if (customCategory.isEmpty()) {
                                            Text(
                                                text = s.customCategoryPlaceholder,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = colors.textSecondary.copy(alpha = 0.45f)
                                                )
                                            )
                                        }
                                        innerTextField()
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "routine_days") {
                    // Section 3: Active Days (Jadwal Hari Aktif)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.routineActiveDaysLabel,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.accentText,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            if (selectedDays.isNotEmpty()) {
                                val countText = buildString {
                                    append(selectedDays.size)
                                    append(" ")
                                    append(s.daysPerWeek)
                                }
                                Text(
                                    text = countText,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.accentText
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = s.routineActiveDaysSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = KumaColors.TextMuted,
                                fontSize = 11.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        val allDays = (1..7).map { dayNum ->
                            dayNum to (s.dayNamesShort.getOrNull(dayNum - 1) ?: "")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allDays.forEach { (dayNum, dayLabel) ->
                                val isSelected = selectedDays.contains(dayNum)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colors.accentFill else KumaColors.BorderDefault,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            selectedDays = if (isSelected) {
                                                (selectedDays - dayNum).sorted()
                                            } else {
                                                (selectedDays + dayNum).sorted()
                                            }
                                        }
                                        .padding(horizontal = 2.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    KumaFitText(
                                        text = dayLabel,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        minFontSize = 8.5.sp,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) colors.onAccentFill else KumaColors.TextWhite,
                                            fontSize = 12.sp,
                                            letterSpacing = 0.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "routine_duration_rpe_focus") {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        // Section 4: Target Duration
                        Column {
                            Text(
                                text = s.estimatedDurationLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.accentText,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                durationOptions.forEach { mins ->
                                    val isSelected = selectedDurationMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                            .clickable { selectedDurationMinutes = mins }
                                            .padding(horizontal = 2.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        KumaFitText(
                                            text = "$mins ${s.minAbbrev}",
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            minFontSize = 8.5.sp,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colors.onAccentFill else colors.textSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // Section 4: Target Intensity (RPE)
                        Column {
                            Text(
                                text = s.targetIntensityLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.accentText,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rpeOptions.forEach { rpe ->
                                    val isSelected = selectedRpeTier == rpe
                                    Box(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                            .clickable { selectedRpeTier = rpe }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = rpe,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colors.onAccentFill else colors.textSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // Section 5: Muscle Focus
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.muscleFocusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.accentText,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                )
                                Text(
                                    text = s.autoLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(KumaColors.SurfaceContainer)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = autoMuscleFocus,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }

                        // Section 6 header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${s.exercisesInRoutineHeader} (${selectedConfigs.size}) *",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.accentText,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            )

                            Text(
                                text = s.add,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.accentText,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.clickable { showExercisePicker = true }
                            )
                        }
                    }
                }

                if (selectedConfigs.isEmpty()) {
                    item(key = "exercises_empty") {
                        Column {
                            KumaCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = KumaColors.SurfaceContainerLow,
                                cornerRadius = 14.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp, horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = s.noExercisesInRoutineYet,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.textSecondary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .background(colors.accentFill)
                                            .clickable { showExercisePicker = true }
                                            .padding(horizontal = 18.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = s.addExerciseToRoutineButton,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = colors.onAccentFill,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }

                            if (hasAttemptedSubmit && !isExercisesValid) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = s.exercisesInRoutineRequiredError,
                                    color = colors.error,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = selectedConfigs,
                        key = { index, _ ->
                            selectedEntryKeys.getOrElse(index) { "entry_$index" }
                        }
                    ) { index, config ->
                        val itemKey = selectedEntryKeys.getOrElse(index) { "entry_$index" }
                        val isThisDragging = draggingIndex == index
                        SelectedExerciseRow(
                            index = index + 1,
                            config = config,
                            allExercises = allExercises,
                            isDragging = isThisDragging,
                            dragOffsetY = if (isThisDragging) dragOffsetY else 0f,
                            onCardMeasured = { heightPx -> cardHeightsPx[itemKey] = heightPx },
                            onDragStart = {
                                draggingIndex = index
                                dragOffsetY = 0f
                                activeDragHeightPx = (cardHeightsPx[itemKey] ?: fallbackItemHeightPx).coerceAtLeast(120f)
                            },
                            onDrag = { delta ->
                                dragOffsetY += delta
                                val currentIdx = draggingIndex ?: return@SelectedExerciseRow
                                if (dragOffsetY > 0f && currentIdx < selectedConfigs.size - 1) {
                                    val targetIdx = currentIdx + 1
                                    val targetKey = selectedEntryKeys.getOrNull(targetIdx)
                                    val stepPx = (targetKey?.let { cardHeightsPx[it] } ?: activeDragHeightPx).coerceAtLeast(120f)
                                    if (dragOffsetY > stepPx * 0.65f) {
                                        val item = selectedConfigs.removeAt(currentIdx)
                                        selectedConfigs.add(targetIdx, item)
                                        val keyItem = selectedEntryKeys.removeAt(currentIdx)
                                        selectedEntryKeys.add(targetIdx, keyItem)
                                        draggingIndex = targetIdx
                                        dragOffsetY -= stepPx
                                    }
                                } else if (dragOffsetY < 0f && currentIdx > 0) {
                                    val targetIdx = currentIdx - 1
                                    val targetKey = selectedEntryKeys.getOrNull(targetIdx)
                                    val stepPx = (targetKey?.let { cardHeightsPx[it] } ?: activeDragHeightPx).coerceAtLeast(120f)
                                    if (dragOffsetY < -(stepPx * 0.65f)) {
                                        val item = selectedConfigs.removeAt(currentIdx)
                                        selectedConfigs.add(targetIdx, item)
                                        val keyItem = selectedEntryKeys.removeAt(currentIdx)
                                        selectedEntryKeys.add(targetIdx, keyItem)
                                        draggingIndex = targetIdx
                                        dragOffsetY += stepPx
                                    }
                                }
                            },
                            onDragEnd = {
                                draggingIndex = null
                                dragOffsetY = 0f
                            },
                            onDragCancel = {
                                draggingIndex = null
                                dragOffsetY = 0f
                            },
                            unit = weightUnit,
                            language = language,
                            intensityScale = intensityScale,
                            previousSessionSets = previousSetsProvider(config.exercise.id),
                            implementCountOverrides = implementCountOverrides,
                            onImplementCountOverride = onImplementCountOverride,
                            equipmentSettings = equipmentSettings,
                            plateCalculatorEnabled = plateCalculatorEnabled,
                            onSelectEquipmentProfile = onSelectEquipmentProfile,
                            onConfigChange = { updatedConfig ->
                                selectedConfigs[index] = updatedConfig
                            },
                            onSupersetChange = { newSs ->
                                selectedConfigs[index] = config.copy(supersetGroupId = newSs)
                            },
                            onRemove = {
                                if (draggingIndex == index) {
                                    draggingIndex = null
                                    dragOffsetY = 0f
                                }
                                selectedConfigs.removeAt(index)
                                if (index in selectedEntryKeys.indices) {
                                    cardHeightsPx.remove(selectedEntryKeys[index])
                                    selectedEntryKeys.removeAt(index)
                                }
                            }
                        )
                    }

                    item(key = "add_another_exercise") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(KumaColors.SurfaceContainerLow)
                                .border(1.dp, colors.accentText.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .clickable { showExercisePicker = true }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.addAnotherExerciseButton,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.accentText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        // Exercise Picker Sheet
        if (showExercisePicker) {
            ExercisePickerModal(
                exerciseRepository = exerciseRepository,
                selectedIds = selectedConfigs.map { it.exercise.id }.toSet(),
                onAddExercise = { ex ->
                    if (!selectedConfigs.any { it.exercise.id == ex.id }) {
                        val isTimedEx = ex.isIsometricTimed()
                        val profileCap = equipmentSettings.effectiveActiveProfile().maxImplementCountFor(ex.equipment)
                        val defaultImpl = ex.defaultImplementCount(implementCountOverrides[ex.id], profileCap)
                        val initialSets = (1..3).map { setNum ->
                            RoutineSetConfig(
                                setNumber = setNum,
                                targetReps = if (isTimedEx) null else 8,
                                targetDurationSeconds = if (isTimedEx) 45 else null,
                                targetImplementCount = defaultImpl
                            )
                        }
                        selectedConfigs.add(
                            RoutineExerciseConfig(
                                exercise = ex,
                                targetSets = 3,
                                targetReps = if (isTimedEx) null else 8,
                                targetDurationSeconds = if (isTimedEx) 45 else null,
                                restTimerSeconds = 90,
                                setConfigs = initialSets,
                                targetImplementCount = defaultImpl
                            )
                        )
                        selectedEntryKeys.add("entry_${nextEntryKeySeq++}")
                    }
                },
                onDismiss = { showExercisePicker = false }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedExerciseRow(
    index: Int,
    config: RoutineExerciseConfig,
    allExercises: List<Exercise>,
    isDragging: Boolean,
    dragOffsetY: Float,
    onCardMeasured: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    unit: WeightUnit = WeightUnit.KG,
    language: AppLanguage = AppLanguage.SYSTEM,
    intensityScale: com.bearbones.kumalift.domain.model.IntensityScale = com.bearbones.kumalift.domain.model.IntensityScale.RPE,
    previousSessionSets: List<SetLog> = emptyList(),
    implementCountOverrides: Map<String, Int> = emptyMap(),
    onImplementCountOverride: ((String, Int) -> Unit)? = null,
    equipmentSettings: EquipmentSettings = EquipmentSettings(),
    plateCalculatorEnabled: Boolean = true,
    onSelectEquipmentProfile: ((String) -> Unit)? = null,
    onConfigChange: (RoutineExerciseConfig) -> Unit,
    onSupersetChange: (String?) -> Unit,
    onRemove: () -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val exercise = config.exercise
    val isTimed = exercise.isIsometricTimed()
    val effectiveSets = config.effectiveSets

    var activeDialogSetIndex by remember { mutableStateOf<Int?>(null) }
    var showWeightDialogForSet by remember { mutableStateOf(false) }
    var showRepsDialogForSet by remember { mutableStateOf(false) }
    var showDurationDialogForSet by remember { mutableStateOf(false) }
    var showRpeDialogForSet by remember { mutableStateOf(false) }
    var showPrevDialogForSet by remember { mutableStateOf(false) }
    var showSetRestTimerDialog by remember { mutableStateOf(false) }
    var showCustomRestTimerDialog by remember { mutableStateOf(false) }
    var showAlternativesModal by remember { mutableStateOf(false) }
    var showPlateCalcModal by remember { mutableStateOf(false) }
    var showRemoveExerciseConfirm by remember { mutableStateOf(false) }

    fun updateWithSets(
        nextSets: List<RoutineSetConfig>,
        nextRestTimerSec: Int = config.restTimerSeconds
    ) {
        val workingSet = nextSets.firstOrNull { it.setType != SetType.WARMUP } ?: nextSets.firstOrNull()
        val workingWeight = nextSets.firstOrNull { it.setType != SetType.WARMUP && it.targetWeightKg != null }?.targetWeightKg
            ?: nextSets.firstOrNull { it.targetWeightKg != null }?.targetWeightKg
        val workingImpl = if (exercise.allowsMultipleImplements) {
            (workingSet?.targetImplementCount ?: config.targetImplementCount).coerceIn(1, 2)
        } else 1
        onConfigChange(
            config.copy(
                targetSets = nextSets.size,
                targetReps = if (isTimed) null else (workingSet?.targetReps ?: config.targetReps ?: 8),
                targetWeightKg = workingWeight,
                restTimerSeconds = nextRestTimerSec,
                setConfigs = nextSets,
                targetDurationSeconds = if (isTimed) (workingSet?.targetDurationSeconds ?: config.targetDurationSeconds ?: 45) else null,
                targetImplementCount = workingImpl
            )
        )
    }

    if (showRemoveExerciseConfirm) {
        KumaDeleteConfirmationDialog(
            title = s.removeRoutineExerciseConfirmTitle,
            message = s.removeRoutineExerciseConfirmMessage(exercise.name),
            confirmText = s.delete,
            cancelText = s.cancel,
            onConfirm = {
                showRemoveExerciseConfirm = false
                onRemove()
            },
            onDismiss = { showRemoveExerciseConfirm = false }
        )
    }

    if (showAlternativesModal) {
        SmartAlternativeDialog(
            currentExercise = exercise,
            allExercises = allExercises,
            onSelectAlternative = { newEx ->
                val newIsTimed = newEx.isIsometricTimed()
                val profileCap = equipmentSettings.effectiveActiveProfile().maxImplementCountFor(newEx.equipment)
                val newImpl = newEx.defaultImplementCount(implementCountOverrides[newEx.id], profileCap)
                val convertedSets = effectiveSets.map { sCfg ->
                    if (newIsTimed) {
                        sCfg.copy(
                            targetReps = null,
                            targetDurationSeconds = sCfg.targetDurationSeconds ?: config.targetDurationSeconds ?: 45,
                            targetImplementCount = newImpl
                        )
                    } else {
                        sCfg.copy(
                            targetReps = sCfg.targetReps ?: config.targetReps ?: 8,
                            targetDurationSeconds = null,
                            targetImplementCount = newImpl
                        )
                    }
                }
                onConfigChange(
                    config.copy(
                        exercise = newEx,
                        targetReps = if (newIsTimed) null else (config.targetReps ?: 8),
                        targetDurationSeconds = if (newIsTimed) (config.targetDurationSeconds ?: 45) else null,
                        targetImplementCount = newImpl,
                        setConfigs = convertedSets
                    )
                )
                showAlternativesModal = false
            },
            onDismiss = { showAlternativesModal = false }
        )
    }

    val currentTopWeight = effectiveSets
        .firstOrNull { it.setType != SetType.WARMUP && (it.targetWeightKg ?: 0.0) > 0.0 }?.targetWeightKg
        ?: config.targetWeightKg?.takeIf { it > 0.0 }
        ?: exercise.currentPrWeightKg?.takeIf { it > 0.0 }
        ?: 60.0

    if (showPlateCalcModal) {
        val calcImplCount = if (exercise.allowsMultipleImplements) {
            effectiveSets.firstOrNull { it.setType != SetType.WARMUP }?.targetImplementCount
                ?: equipmentSettings.effectiveActiveProfile().maxImplementCountFor(exercise.equipment)
        } else 1
        PlateCalculatorDialog(
            initialWeightKg = currentTopWeight,
            unit = unit,
            language = language,
            equipmentContext = exercise.equipment,
            initialImplementCount = calcImplCount,
            equipmentSettings = equipmentSettings,
            onSelectProfile = onSelectEquipmentProfile,
            onDismiss = { showPlateCalcModal = false },
            onConfirm = { calculatedWeight ->
                val targetIdx = effectiveSets.indexOfFirst { it.setType != SetType.WARMUP }
                    .takeIf { it >= 0 } ?: 0
                if (targetIdx < effectiveSets.size) {
                    val sets = effectiveSets.toMutableList()
                    sets[targetIdx] = sets[targetIdx].copy(
                        targetWeightKg = if (calculatedWeight > 0.0) calculatedWeight else null
                    )
                    updateWithSets(sets)
                }
                showPlateCalcModal = false
            }
        )
    }

    // Weight Dialog
    if (showWeightDialogForSet && activeDialogSetIndex != null && activeDialogSetIndex!! < effectiveSets.size) {
        val targetSet = effectiveSets[activeDialogSetIndex!!]
        val displayWeight = targetSet.targetWeightKg?.let { UnitConverters.toDisplayWeight(it, unit) } ?: 0.0
        WeightInputDialog(
            initialWeight = displayWeight,
            unit = unit,
            equipment = exercise.equipment,
            implementCount = targetSet.targetImplementCount,
            language = language,
            equipmentSettings = equipmentSettings,
            onSelectEquipmentProfile = onSelectEquipmentProfile,
            onDismiss = {
                showWeightDialogForSet = false
                activeDialogSetIndex = null
            },
            onConfirm = { newWeight ->
                val newStorageKg = UnitConverters.toStorageWeightKg(newWeight, unit)
                val sets = effectiveSets.toMutableList()
                sets[activeDialogSetIndex!!] = sets[activeDialogSetIndex!!].copy(
                    targetWeightKg = if (newStorageKg > 0.0 || (newStorageKg == 0.0 && exercise.equipment == com.bearbones.kumalift.domain.model.Equipment.BODYWEIGHT)) newStorageKg else null
                )
                updateWithSets(sets)
                showWeightDialogForSet = false
                activeDialogSetIndex = null
            }
        )
    }

    // Reps Dialog
    if (showRepsDialogForSet && activeDialogSetIndex != null && activeDialogSetIndex!! < effectiveSets.size) {
        val targetSet = effectiveSets[activeDialogSetIndex!!]
        RepsInputDialog(
            initialReps = targetSet.targetReps ?: 8,
            onDismiss = {
                showRepsDialogForSet = false
                activeDialogSetIndex = null
            },
            onConfirm = { newReps ->
                val sets = effectiveSets.toMutableList()
                sets[activeDialogSetIndex!!] = sets[activeDialogSetIndex!!].copy(targetReps = newReps)
                updateWithSets(sets)
                showRepsDialogForSet = false
                activeDialogSetIndex = null
            }
        )
    }

    // Duration Dialog (for isometric timed holds)
    if (showDurationDialogForSet && activeDialogSetIndex != null && activeDialogSetIndex!! < effectiveSets.size) {
        val targetSet = effectiveSets[activeDialogSetIndex!!]
        DurationInputDialog(
            initialSeconds = targetSet.targetDurationSeconds ?: config.targetDurationSeconds ?: 45,
            onDismiss = {
                showDurationDialogForSet = false
                activeDialogSetIndex = null
            },
            onConfirm = { newSec ->
                val sets = effectiveSets.toMutableList()
                sets[activeDialogSetIndex!!] = sets[activeDialogSetIndex!!].copy(
                    targetDurationSeconds = newSec,
                    targetReps = null
                )
                updateWithSets(sets)
                showDurationDialogForSet = false
                activeDialogSetIndex = null
            }
        )
    }

    // RPE Dialog
    if (showRpeDialogForSet && activeDialogSetIndex != null && activeDialogSetIndex!! < effectiveSets.size) {
        val targetSet = effectiveSets[activeDialogSetIndex!!]
        RpePickerDialog(
            initialRpe = targetSet.targetRpe,
            intensityScale = intensityScale,
            onDismiss = {
                showRpeDialogForSet = false
                activeDialogSetIndex = null
            },
            onConfirm = { newRpe ->
                val sets = effectiveSets.toMutableList()
                sets[activeDialogSetIndex!!] = sets[activeDialogSetIndex!!].copy(targetRpe = newRpe)
                onConfigChange(config.copy(targetSets = sets.size, setConfigs = sets))
                showRpeDialogForSet = false
                activeDialogSetIndex = null
            }
        )
    }

    // Previous Dialog
    if (showPrevDialogForSet && activeDialogSetIndex != null && activeDialogSetIndex!! < effectiveSets.size) {
        val targetSet = effectiveSets[activeDialogSetIndex!!]
        PrevInputDialog(
            initialWeightKg = targetSet.previousWeightKg,
            initialReps = if (isTimed) targetSet.previousDurationSeconds else targetSet.previousReps,
            unit = unit,
            isTimedExercise = isTimed,
            onDismiss = {
                showPrevDialogForSet = false
                activeDialogSetIndex = null
            },
            onConfirm = { prevWeightKg, prevVal ->
                val sets = effectiveSets.toMutableList()
                sets[activeDialogSetIndex!!] = sets[activeDialogSetIndex!!].copy(
                    previousWeightKg = prevWeightKg,
                    previousReps = if (isTimed) null else prevVal,
                    previousDurationSeconds = if (isTimed) prevVal else null
                )
                onConfigChange(config.copy(targetSets = sets.size, setConfigs = sets))
                showPrevDialogForSet = false
                activeDialogSetIndex = null
            }
        )
    }

    // Per-Set Custom Rest Timer Dialog
    if (showSetRestTimerDialog && activeDialogSetIndex != null && activeDialogSetIndex!! < effectiveSets.size) {
        val targetSet = effectiveSets[activeDialogSetIndex!!]
        CustomRestTimerDialog(
            initialSeconds = targetSet.restTimerSeconds ?: config.restTimerSeconds,
            title = s.setRestTimerTitleWithNumber(targetSet.setNumber),
            onDismiss = {
                showSetRestTimerDialog = false
                activeDialogSetIndex = null
            },
            onConfirm = { newSec ->
                val updated = effectiveSets.toMutableList()
                updated[activeDialogSetIndex!!] = targetSet.copy(restTimerSeconds = newSec)
                onConfigChange(config.copy(setConfigs = updated))
                showSetRestTimerDialog = false
                activeDialogSetIndex = null
            }
        )
    }

    // Custom Rest Timer Dialog (All sets & per-set tabs)
    if (showCustomRestTimerDialog) {
        ExerciseRestTimerDialog(
            exerciseName = config.exercise.name,
            initialExerciseSeconds = config.restTimerSeconds,
            sets = effectiveSets.map {
                Triple(
                    it.setNumber.toString(),
                    it.setNumber,
                    if (isTimed) (it.targetDurationSeconds ?: config.targetDurationSeconds ?: 45) else (it.targetReps ?: 0)
                )
            },
            isTimedExercise = isTimed,
            initialSetTimers = effectiveSets.associate { it.setNumber.toString() to (it.restTimerSeconds ?: config.restTimerSeconds) },
            onDismiss = { showCustomRestTimerDialog = false },
            onConfirm = { exerciseSec, perSetTimers ->
                val updatedSets = effectiveSets.map { sc ->
                    val setSec = perSetTimers[sc.setNumber.toString()]
                    sc.copy(restTimerSeconds = setSec)
                }
                onConfigChange(
                    config.copy(
                        restTimerSeconds = exerciseSec,
                        setConfigs = updatedSets
                    )
                )
                showCustomRestTimerDialog = false
            }
        )
    }

    val dragScale = animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1f,
        animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.88f, stiffness = 520f)
    ).value
    val dragElevation = animateDpAsState(
        targetValue = if (isDragging) 16.dp else 0.dp,
        animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.88f, stiffness = 520f)
    ).value
    val borderColor = animateColorAsState(
        targetValue = when {
            isDragging -> colors.accentFill
            config.supersetGroupId != null -> colors.supersetBadge
            else -> androidx.compose.ui.graphics.Color.Transparent
        },
        animationSpec = KumaMotion.effectsSpec(160)
    ).value
    val borderWidth = if (isDragging) 2.dp else if (config.supersetGroupId != null) 1.5.dp else 0.dp
    val cardBorder = if (borderWidth > 0.dp) {
        Modifier.border(borderWidth, borderColor, RoundedCornerShape(14.dp))
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { onCardMeasured(it.height.toFloat()) }
            .zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer {
                if (isDragging) {
                    translationY = dragOffsetY
                }
                scaleX = dragScale
                scaleY = dragScale
                shadowElevation = dragElevation.toPx()
                shape = RoundedCornerShape(14.dp)
                clip = false
            }
            .then(cardBorder)
    ) {
        KumaCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = if (isDragging) KumaColors.SurfaceContainerHigh else KumaColors.SurfaceContainerLow,
            cornerRadius = 14.dp
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Exercise Header Row
                val metrics = KumaTheme.metrics
                val showHeaderSuperset = !metrics.isCompactOrNarrower
                val dragBoxSize = if (metrics.isUltraCompact) 28.dp else 34.dp
                val indexBadgeSize = if (metrics.isUltraCompact) 22.dp else 26.dp
                val thumbSize = if (metrics.isUltraCompact) 36.dp else 44.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val latestOnDragStart by rememberUpdatedState(onDragStart)
                    val latestOnDrag by rememberUpdatedState(onDrag)
                    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
                    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

                    // Drag handle for smooth touch drag reordering
                    Box(
                        modifier = Modifier
                            .size(dragBoxSize)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDragging) colors.accentFill.copy(alpha = 0.2f) else Color.Transparent)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { latestOnDragStart() },
                                    onVerticalDrag = { change, amount ->
                                        change.consume()
                                        latestOnDrag(amount)
                                    },
                                    onDragEnd = { latestOnDragEnd() },
                                    onDragCancel = { latestOnDragCancel() }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = s.dragToReorder,
                            tint = if (isDragging) colors.accentFill else colors.textSecondary.copy(alpha = 0.7f),
                            modifier = Modifier.size(if (metrics.isUltraCompact) 18.dp else 22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(if (metrics.isUltraCompact) 2.dp else 4.dp))

                    // Index number badge
                    Box(
                        modifier = Modifier
                            .size(indexBadgeSize)
                            .clip(CircleShape)
                            .background(colors.accentFill),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$index",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.onAccentFill,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(if (metrics.isUltraCompact) 6.dp else 10.dp))

                    // Thumbnail
                    Box(
                        modifier = Modifier
                            .size(thumbSize)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.mediaPlaceholder)
                    ) {
                        ExerciseThumbnailMedia(
                            assetPath = exercise.thumbnailUrl,
                            contentDescription = exercise.name,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(if (metrics.isUltraCompact) 8.dp else 10.dp))

                    // Title, Muscle
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                fontSize = if (metrics.isUltraCompact) 14.sp else 15.sp,
                                lineHeight = if (metrics.isUltraCompact) 17.sp else 18.sp
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = exercise.localizedMuscleSubtitle(s),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.textSecondary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val derivedTotalCaption = if (exercise.allowsMultipleImplements) {
                            val repCfg = effectiveSets.lastOrNull { it.targetImplementCount > 1 && (it.targetWeightKg ?: 0.0) > 0.0 }
                            repCfg?.targetWeightKg?.let { wKg ->
                                formatDerivedTotalLoadCaption(
                                    equipment = exercise.equipment,
                                    perImplementWeightKg = wKg,
                                    implementCount = repCfg.targetImplementCount,
                                    weightUnit = unit,
                                    language = language,
                                    strings = s
                                )
                            }
                        } else null
                        if (derivedTotalCaption != null) {
                            KumaFitText(
                                text = derivedTotalCaption,
                                maxLines = 1,
                                minFontSize = 9.5.sp,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.textSecondary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (metrics.isUltraCompact) 2.dp else 4.dp)
                    ) {
                        if (showHeaderSuperset) {
                            // Superset Pill Toggle
                            Box(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .background(
                                        if (config.supersetGroupId != null) colors.supersetBadgeTint
                                        else KumaColors.SurfaceContainer
                                    )
                                    .clickable {
                                        val nextSs = when (config.supersetGroupId) {
                                            null -> "A"
                                            "A" -> "B"
                                            "B" -> null
                                            else -> null
                                        }
                                        onSupersetChange(nextSs)
                                    }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = config.supersetGroupId?.let { s.supersetShortBadge(it) } ?: s.addSupersetButton,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (config.supersetGroupId != null) colors.supersetBadge else KumaColors.TextMuted
                                    )
                                )
                            }
                        }

                        ExerciseOptionsMenuButton(
                            isSupersetGrouped = config.supersetGroupId != null,
                            showPlateCalculator = plateCalculatorEnabled,
                            onAddWarmupSets = {
                                if (!isTimed) {
                                    val warmupConfigs = WarmupSetCalculator
                                        .generateWarmupSetsForExercise(exercise, currentTopWeight, implementCount = config.targetImplementCount)
                                        .map { wu ->
                                            RoutineSetConfig(
                                                setNumber = wu.setNumber,
                                                targetReps = wu.reps,
                                                targetWeightKg = wu.weightKg,
                                                setType = SetType.WARMUP,
                                                targetImplementCount = config.targetImplementCount
                                            )
                                        }
                                    val existingNonWarmup = effectiveSets.filterNot { it.setType == SetType.WARMUP }
                                    val combined = (warmupConfigs + existingNonWarmup).mapIndexed { idx, sc ->
                                        sc.copy(setNumber = idx + 1)
                                    }
                                    if (combined.isNotEmpty()) {
                                        updateWithSets(combined)
                                    }
                                }
                            },
                            onReplaceExercise = { showAlternativesModal = true },
                            onOpenPlateCalculator = { if (plateCalculatorEnabled) showPlateCalcModal = true },
                            onOpenCustomRestTimer = { showCustomRestTimerDialog = true },
                            onToggleSuperset = {
                                val nextSs = when (config.supersetGroupId) {
                                    null -> "A"
                                    "A" -> "B"
                                    else -> null
                                }
                                onSupersetChange(nextSs)
                            },
                            onRemoveExercise = { showRemoveExerciseConfirm = true },
                            removeLabel = s.remove
                        )

                        // Remove button (48dp touch target, 28dp visual badge)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { showRemoveExerciseConfirm = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(KumaColors.SurfaceContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = s.remove,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Sets Table Header
                val setColWidth = if (metrics.isUltraCompact) 32.dp else 36.dp
                val delColWidth = if (metrics.isUltraCompact) 28.dp else 32.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KumaFitText(
                        text = s.setColumnHeader,
                        maxLines = 1,
                        minFontSize = 8.sp,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                        color = KumaColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(setColWidth)
                    )
                    KumaFitText(
                        text = s.prevColumnHeader,
                        maxLines = 1,
                        minFontSize = 8.sp,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                        color = KumaColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1.1f).padding(horizontal = 2.dp)
                    )
                    KumaFitText(
                        text = if (unit == WeightUnit.LB) s.unitLb.uppercase() else s.unitKg.uppercase(),
                        maxLines = 1,
                        minFontSize = 8.sp,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                        color = KumaColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1.1f).padding(horizontal = 2.dp)
                    )
                    KumaFitText(
                        text = if (isTimed) s.timeColumnHeader else s.repsColumnHeader,
                        maxLines = 1,
                        minFontSize = 8.sp,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                        color = KumaColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1.0f).padding(horizontal = 2.dp)
                    )
                    KumaFitText(
                        text = if (intensityScale == com.bearbones.kumalift.domain.model.IntensityScale.RIR) s.rirColumnHeader else s.rpeColumnHeader,
                        maxLines = 1,
                        minFontSize = 8.sp,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                        color = KumaColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(0.9f).padding(horizontal = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(delColWidth))
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Set Rows
                effectiveSets.forEachIndexed { sIndex, setCfg ->
                    val historySet = previousSessionSets.getOrNull(sIndex) ?: previousSessionSets.lastOrNull()
                    val resolvedPrevDur = if (isTimed) {
                        setCfg.previousDurationSeconds ?: historySet?.durationSeconds?.takeIf { it > 0 }
                    } else null
                    val resolvedPrevReps = if (isTimed) null else {
                        setCfg.previousReps ?: historySet?.reps?.takeIf { it > 0 }
                    }
                    val resolvedPrevWeight = setCfg.previousWeightKg ?: if (
                        (isTimed && setCfg.previousDurationSeconds == null && historySet?.durationSeconds != null) ||
                        (!isTimed && setCfg.previousReps == null && (historySet?.reps ?: 0) > 0)
                    ) historySet?.weightKg?.takeIf { it > 0.0 } else null
                    val resolvedPrevImpl = setCfg.previousImplementCount ?: historySet?.implementCount
                    val prevDisplay = formatPreviousSetDisplay(
                        previousWeightKg = resolvedPrevWeight,
                        previousReps = resolvedPrevReps,
                        previousDurationSeconds = resolvedPrevDur,
                        previousImplementCount = resolvedPrevImpl,
                        currentImplementCount = setCfg.targetImplementCount,
                        exercise = exercise,
                        weightUnit = unit,
                        language = language,
                        strings = s,
                        emptyFallback = setCfg.previousPerformance ?: "—"
                    )

                    val weightDisplay = if (setCfg.targetWeightKg != null && (setCfg.targetWeightKg > 0.0 || exercise.equipment == com.bearbones.kumalift.domain.model.Equipment.BODYWEIGHT)) {
                        NumberFormatUtils.formatDecimal(UnitConverters.toDisplayWeight(setCfg.targetWeightKg, unit), language)
                    } else "—"

                    val rpeDisplay = if (setCfg.targetRpe != null) {
                        if (setCfg.targetRpe == setCfg.targetRpe.toLong().toDouble()) setCfg.targetRpe.toLong().toString() else "${setCfg.targetRpe}"
                    } else "—"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SetTypeBadgeSelector(
                            setNumber = setCfg.setNumber,
                            setType = setCfg.setType,
                            restTimerSeconds = setCfg.restTimerSeconds,
                            onSetTypeChange = { newType ->
                                val updated = effectiveSets.toMutableList()
                                updated[sIndex] = setCfg.copy(setType = newType)
                                updateWithSets(updated)
                            },
                            onOpenRestTimer = {
                                activeDialogSetIndex = sIndex
                                showSetRestTimerDialog = true
                            },
                            modifier = Modifier.width(setColWidth)
                        )

                        // PREV Cell
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .padding(horizontal = 2.dp)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KumaColors.SurfaceContainer)
                                .clickable {
                                    activeDialogSetIndex = sIndex
                                    showPrevDialogForSet = true
                                }
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            KumaFitText(
                                text = prevDisplay,
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (prevDisplay == "—") FontWeight.Normal else FontWeight.SemiBold,
                                    color = if (prevDisplay == "—") KumaColors.TextMuted else colors.textPrimary
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                minFontSize = 7.5.sp
                            )
                        }

                        // KG Cell + optional 1 DB / 2 DB selector
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .padding(horizontal = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (exercise.allowsMultipleImplements) 34.dp else 38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(KumaColors.SurfaceContainer)
                                    .clickable {
                                        activeDialogSetIndex = sIndex
                                        showWeightDialogForSet = true
                                    }
                                    .padding(horizontal = 2.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                KumaFitText(
                                    text = weightDisplay,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    minFontSize = 9.5.sp,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (weightDisplay == "—") KumaColors.TextMuted else colors.textPrimary
                                    )
                                )
                            }
                            if (exercise.allowsMultipleImplements) {
                                ImplementCountToggle(
                                    equipment = exercise.equipment,
                                    selectedCount = setCfg.targetImplementCount,
                                    onSelectCount = { newCount ->
                                        val updated = effectiveSets.mapIndexed { idx, cfg ->
                                            if (idx >= sIndex) cfg.copy(targetImplementCount = newCount) else cfg
                                        }
                                        updateWithSets(updated)
                                        onImplementCountOverride?.invoke(exercise.id, newCount)
                                    }
                                )
                            }
                        }

                        // REPS or Isometric Duration (SEC) Cell
                        Box(
                            modifier = Modifier
                                .weight(1.0f)
                                .padding(horizontal = 2.dp)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KumaColors.SurfaceContainer)
                                .clickable {
                                    activeDialogSetIndex = sIndex
                                    if (isTimed) showDurationDialogForSet = true else showRepsDialogForSet = true
                                }
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            KumaFitText(
                                text = if (isTimed) {
                                    formatHoldDurationCompact(setCfg.targetDurationSeconds ?: config.targetDurationSeconds ?: 45)
                                } else {
                                    "${setCfg.targetReps ?: 0}"
                                },
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                minFontSize = 9.5.sp,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            )
                        }

                        // RPE Cell
                        Box(
                            modifier = Modifier
                                .weight(0.9f)
                                .padding(horizontal = 2.dp)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KumaColors.SurfaceContainer)
                                .clickable {
                                    activeDialogSetIndex = sIndex
                                    showRpeDialogForSet = true
                                }
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            KumaFitText(
                                text = rpeDisplay,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                minFontSize = 9.5.sp,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (rpeDisplay == "—") KumaColors.TextMuted else colors.accentText
                                )
                            )
                        }

                        // Delete Set button
                        if (effectiveSets.size > 1) {
                            var pendingDeleteSetIndex by remember { mutableStateOf<Int?>(null) }
                            pendingDeleteSetIndex?.let { setIdxToRemove ->
                                KumaDeleteConfirmationDialog(
                                    title = s.deleteRoutineSetConfirmTitle,
                                    message = s.deleteRoutineSetConfirmMessage(setIdxToRemove + 1),
                                    confirmText = s.delete,
                                    cancelText = s.cancel,
                                    onConfirm = {
                                        val currentSets = effectiveSets.toMutableList()
                                        if (setIdxToRemove in currentSets.indices) {
                                            currentSets.removeAt(setIdxToRemove)
                                            val renumbered = currentSets.mapIndexed { i, sCfg -> sCfg.copy(setNumber = i + 1) }
                                            updateWithSets(renumbered)
                                        }
                                        pendingDeleteSetIndex = null
                                    },
                                    onDismiss = { pendingDeleteSetIndex = null }
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(delColWidth)
                                    .clip(CircleShape)
                                    .clickable { pendingDeleteSetIndex = sIndex },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = s.deleteSetAction,
                                    tint = colors.textSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(delColWidth))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom actions: Add Set, optional compact Superset pill, & Custom Rest Timer
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // + Add Set Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(KumaColors.SurfaceContainer)
                            .border(1.dp, colors.accentFill.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .clickable {
                                val lastSet = effectiveSets.lastOrNull()
                                val nextNum = effectiveSets.size + 1
                                val newSet = RoutineSetConfig(
                                    setNumber = nextNum,
                                    targetReps = if (isTimed) null else (lastSet?.targetReps ?: 8),
                                    targetWeightKg = lastSet?.targetWeightKg,
                                    targetRpe = lastSet?.targetRpe,
                                    previousWeightKg = lastSet?.previousWeightKg,
                                    previousReps = if (isTimed) null else lastSet?.previousReps,
                                    restTimerSeconds = lastSet?.restTimerSeconds ?: config.restTimerSeconds,
                                    setType = SetType.NORMAL,
                                    targetDurationSeconds = if (isTimed) (lastSet?.targetDurationSeconds ?: config.targetDurationSeconds ?: 45) else null,
                                    previousDurationSeconds = if (isTimed) lastSet?.previousDurationSeconds else null,
                                    targetImplementCount = if (exercise.allowsMultipleImplements) {
                                        (lastSet?.targetImplementCount ?: config.targetImplementCount).coerceIn(1, 2)
                                    } else 1
                                )
                                val updatedSets = effectiveSets + newSet
                                updateWithSets(updatedSets)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = s.addSetButton,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentText
                                )
                            )
                        }
                    }

                    if (!showHeaderSuperset) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (config.supersetGroupId != null) colors.supersetBadgeTint
                                    else KumaColors.SurfaceContainer
                                )
                                .clickable {
                                    val nextSs = when (config.supersetGroupId) {
                                        null -> "A"
                                        "A" -> "B"
                                        "B" -> null
                                        else -> null
                                    }
                                    onSupersetChange(nextSs)
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = config.supersetGroupId?.let { s.supersetShortBadge(it) } ?: s.addSupersetButton,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (config.supersetGroupId != null) colors.supersetBadge else KumaColors.TextMuted
                                )
                            )
                        }
                    }

                    // Custom Rest Timer Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(KumaColors.SurfaceContainer)
                            .clickable { showCustomRestTimerDialog = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = s.routineRestBadgeLabel(config.resolveUniformRestSeconds()),
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExercisePickerModal(
    exerciseRepository: ExerciseRepository,
    selectedIds: Set<String>,
    onAddExercise: (Exercise) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val allExercises by exerciseRepository.exercises.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf<MuscleGroup?>(null) }

    val muscleOptions = listOf(
        null to s.all,
        MuscleGroup.CHEST to MuscleGroup.CHEST.label(s),
        MuscleGroup.BACK to MuscleGroup.BACK.label(s),
        MuscleGroup.LEGS to MuscleGroup.LEGS.label(s),
        MuscleGroup.SHOULDERS to MuscleGroup.SHOULDERS.label(s),
        MuscleGroup.ARMS to MuscleGroup.ARMS.label(s),
        MuscleGroup.CORE to MuscleGroup.CORE.label(s),
        MuscleGroup.FULL_BODY to MuscleGroup.FULL_BODY.label(s),
        MuscleGroup.CARDIO to MuscleGroup.CARDIO.label(s),
        MuscleGroup.NECK to MuscleGroup.NECK.label(s)
    )

    val filteredList = remember(searchQuery, selectedMuscle, allExercises, s) {
        if (searchQuery.isBlank() && selectedMuscle == null) {
            allExercises
        } else {
            allExercises.filter { ex ->
                val matchQuery = searchQuery.isBlank() ||
                        ex.name.contains(searchQuery, ignoreCase = true) ||
                        ex.equipment.label(s).contains(searchQuery, ignoreCase = true) ||
                        ex.equipmentDetail.contains(searchQuery, ignoreCase = true) ||
                        ex.primaryMuscle.label(s).contains(searchQuery, ignoreCase = true) ||
                        ex.subMuscle.contains(searchQuery, ignoreCase = true) ||
                        ex.secondaryMuscleDetails.contains(searchQuery, ignoreCase = true) ||
                        ex.description.contains(searchQuery, ignoreCase = true)
                val matchMuscle = selectedMuscle == null || ex.primaryMuscle == selectedMuscle
                matchQuery && matchMuscle
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = KumaColors.CanvasLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .kumaKeyboardAvoidance()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
            ) {
                // Header: Title & Done
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                Text(
                    text = s.exercisePickerTitle,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(s.done, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(KumaColors.SurfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = s.search,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accentText),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = s.exercisePickerSearchPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.textSecondary.copy(alpha = 0.5f)
                                    )
                                )
                            }
                            innerTextField()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { searchQuery = "" },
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
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Muscle filter pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(muscleOptions) { (muscle, label) ->
                    val isSelected = selectedMuscle == muscle
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                            .clickable { selectedMuscle = muscle }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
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

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = s.exercisesFoundCount(filteredList.size),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Medium
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Exercises list
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = filteredList,
                    key = { it.id },
                    contentType = { "exercise_picker_row" }
                ) { ex ->
                    val isAlreadyAdded = selectedIds.contains(ex.id)
                    KumaCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = KumaColors.SurfaceContainerLow,
                        cornerRadius = 10.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                            ) {
                                ExerciseThumbnailMedia(
                                    assetPath = ex.thumbnailUrl,
                                    contentDescription = ex.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        fontSize = 15.sp,
                                        lineHeight = 18.sp
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ex.localizedMuscleSubtitle(s),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.textSecondary
                                    ),
                                    maxLines = 1
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            if (isAlreadyAdded) {
                                Box(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .background(colors.accentFill.copy(alpha = 0.2f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = s.exercisePickerAddedBadge,
                                            tint = colors.accentText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = s.exercisePickerAddedBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.accentText,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .background(colors.accentFill)
                                        .clickable { onAddExercise(ex) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = s.add,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.onAccentFill,
                                            fontWeight = FontWeight.Bold
                                        )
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
