package com.bearbones.kumalift.features.library

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaBadge
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.media.ControllableGifPlayer
import com.bearbones.kumalift.core.media.CustomExerciseMediaError
import com.bearbones.kumalift.core.media.CustomExerciseMediaValidator
import com.bearbones.kumalift.core.media.PickedExerciseMediaResult
import com.bearbones.kumalift.core.media.PlatformExerciseMediaStorage
import com.bearbones.kumalift.core.media.rememberCustomExerciseMediaPicker
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExerciseLoggingType
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup

data class CustomExerciseDraft(
    val name: String,
    val primaryMuscle: MuscleGroup,
    val equipment: Equipment,
    val secondaryMuscles: List<MuscleGroup>,
    val movementType: MovementType,
    val loggingType: ExerciseLoggingType,
    val subMuscle: String = "",
    val secondaryMuscleDetails: String = "",
    val equipmentDetail: String = "",
    val description: String = "",
    val instructionSteps: List<String> = emptyList(),
    val mediaPath: String? = null
)

/**
 * Full-screen Create / Edit Custom Exercise screen for Personal Exercise Library.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateExerciseScreen(
    initialExercise: Exercise? = null,
    onNavigateBack: () -> Unit,
    onSaveExercise: (CustomExerciseDraft) -> Unit,
    onDeleteExercise: (() -> Unit)? = null
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val formKey = initialExercise?.id
    val initialMediaPath = remember(formKey) {
        (initialExercise?.gifUrl ?: initialExercise?.thumbnailUrl)
            ?.trim()
            ?.takeIf { it.isNotBlank() && !CustomExerciseMediaValidator.isBuiltInAssetPath(it) }
    }

    var nameInput by rememberSaveable(formKey) { mutableStateOf(initialExercise?.name.orEmpty()) }
    var selectedEquipment by rememberEnumSaveable(formKey, Equipment.entries, initialExercise?.equipment ?: Equipment.BARBELL)
    var customEquipmentInput by rememberSaveable(formKey) {
        mutableStateOf(initialExercise?.equipmentDetail.orEmpty())
    }

    val initialIsCustomMuscle = remember(formKey) {
        initialExercise != null &&
            initialExercise.primaryMuscle == MuscleGroup.FULL_BODY &&
            initialExercise.subMuscle.isNotBlank()
    }
    var useCustomPrimaryMuscle by rememberSaveable(formKey) { mutableStateOf(initialIsCustomMuscle) }
    var selectedPrimaryMuscle by rememberEnumSaveable(formKey, MuscleGroup.entries, initialExercise?.primaryMuscle ?: MuscleGroup.CHEST)
    var customMuscleInput by rememberSaveable(formKey) {
        mutableStateOf(initialExercise?.subMuscle.orEmpty())
    }

    var selectedSecondaryMuscles by rememberSaveable(
        formKey,
        stateSaver = Saver<Set<MuscleGroup>, List<String>>(
            save = { set -> set.map { it.name } },
            restore = { list -> list.mapNotNull { n -> MuscleGroup.entries.firstOrNull { it.name == n } }.toSet() }
        )
    ) { mutableStateOf(initialExercise?.secondaryMuscles?.toSet() ?: emptySet()) }
    var customSecondaryMuscleInput by rememberSaveable(formKey) {
        mutableStateOf(initialExercise?.secondaryMuscleDetails.orEmpty())
    }

    var selectedMovementType by rememberEnumSaveable(formKey, MovementType.entries, initialExercise?.movementType ?: MovementType.COMPOUND)
    var selectedLoggingType by rememberEnumSaveable(
        formKey,
        ExerciseLoggingType.entries,
        initialExercise?.effectiveLoggingType() ?: ExerciseLoggingType.REPS
    )

    var descriptionInput by rememberSaveable(formKey) {
        mutableStateOf(initialExercise?.description.orEmpty())
    }
    var selectedMediaPath by rememberSaveable(formKey) {
        mutableStateOf<String?>(initialMediaPath)
    }
    var selectedMediaIsGif by rememberSaveable(formKey) {
        mutableStateOf(initialMediaPath?.lowercase()?.endsWith(".gif") == true)
    }
    var mediaErrorReason by remember { mutableStateOf<CustomExerciseMediaError?>(null) }
    val stagedTempMediaPaths = rememberSaveable(
        formKey,
        saver = listSaver(
            save = { list -> list.toList() },
            restore = { restored -> mutableStateListOf<String>().apply { addAll(restored) } }
        )
    ) { mutableStateListOf<String>() }

    val stepsState = rememberSaveable(
        formKey,
        saver = listSaver(
            save = { list -> list.toList() },
            restore = { restored -> mutableStateListOf<String>().apply { addAll(restored) } }
        )
    ) {
        mutableStateListOf<String>().apply {
            initialExercise?.instructionSteps
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.let { addAll(it) }
        }
    }
    val stepIds = rememberSaveable(
        formKey,
        saver = listSaver(
            save = { list -> list.toList() },
            restore = { restored -> mutableStateListOf<Int>().apply { addAll(restored) } }
        )
    ) {
        mutableStateListOf<Int>().apply { repeat(stepsState.size) { add(it) } }
    }
    var nextStepId by rememberSaveable(formKey) { mutableStateOf(stepsState.size) }
    fun swapSteps(a: Int, b: Int) {
        val tmpText = stepsState[a]
        stepsState[a] = stepsState[b]
        stepsState[b] = tmpText
        if (a < stepIds.size && b < stepIds.size) {
            val tmpId = stepIds[a]
            stepIds[a] = stepIds[b]
            stepIds[b] = tmpId
        }
    }

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var hasAttemptedSubmit by rememberSaveable(formKey) { mutableStateOf(false) }

    val discardAndNavigateBack: () -> Unit = {
        stagedTempMediaPaths.forEach { path ->
            if (path != initialMediaPath) {
                PlatformExerciseMediaStorage.deleteMediaFile(path)
            }
        }
        stagedTempMediaPaths.clear()
        onNavigateBack()
    }

    com.bearbones.kumalift.core.navigation.KumaBackHandler {
        discardAndNavigateBack()
    }

    val mediaPickerLauncher = rememberCustomExerciseMediaPicker { result ->
        when (result) {
            is PickedExerciseMediaResult.Success -> {
                mediaErrorReason = null
                val previous = selectedMediaPath
                if (previous != null && previous != initialMediaPath && previous != result.localPath) {
                    PlatformExerciseMediaStorage.deleteMediaFile(previous)
                    stagedTempMediaPaths.remove(previous)
                }
                if (result.localPath != initialMediaPath && result.localPath !in stagedTempMediaPaths) {
                    stagedTempMediaPaths.add(result.localPath)
                }
                selectedMediaPath = result.localPath
                selectedMediaIsGif = result.isAnimatedGif
            }
            is PickedExerciseMediaResult.Error -> {
                mediaErrorReason = result.reason
            }
            PickedExerciseMediaResult.Cancelled -> Unit
        }
    }

    val isNameValid = nameInput.trim().isNotEmpty()

    if (showDeleteConfirmDialog && onDeleteExercise != null) {
        KumaAlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = colors.surface,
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
                        stagedTempMediaPaths.forEach { path ->
                            if (path != initialMediaPath) {
                                PlatformExerciseMediaStorage.deleteMediaFile(path)
                            }
                        }
                        onDeleteExercise()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error)
                ) {
                    Text(
                        text = s.deleteExerciseButton,
                        color = colors.onError,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(s.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KumaColors.CanvasLowest)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar: Back Arrow + Title + Save Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KumaColors.SurfaceDim)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KumaColors.SurfaceContainer)
                        .clickable(onClick = discardAndNavigateBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.cancel,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                KumaFitText(
                    text = if (initialExercise != null) s.editExerciseTitle else s.createExerciseTitle,
                    maxLines = 2,
                    minFontSize = 13.sp,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        fontSize = 18.sp
                    ),
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = {
                        hasAttemptedSubmit = true
                        if (isNameValid) {
                            val finalMediaPath = selectedMediaPath?.takeIf { it.isNotBlank() }
                            val finalEquipmentDetail = if (selectedEquipment == Equipment.OTHER) {
                                customEquipmentInput.trim()
                            } else {
                                ""
                            }
                            val finalPrimary = if (useCustomPrimaryMuscle) MuscleGroup.FULL_BODY else selectedPrimaryMuscle
                            val finalSubMuscle = customMuscleInput.trim()
                            val cleanSteps = stepsState.map { it.trim() }.filter { it.isNotBlank() }

                            val draft = CustomExerciseDraft(
                                name = nameInput.trim(),
                                primaryMuscle = finalPrimary,
                                equipment = selectedEquipment,
                                secondaryMuscles = selectedSecondaryMuscles.toList(),
                                movementType = selectedMovementType,
                                loggingType = selectedLoggingType,
                                subMuscle = finalSubMuscle,
                                secondaryMuscleDetails = customSecondaryMuscleInput.trim(),
                                equipmentDetail = finalEquipmentDetail,
                                description = descriptionInput.trim(),
                                instructionSteps = cleanSteps,
                                mediaPath = finalMediaPath
                            )
                            onSaveExercise(draft)
                            stagedTempMediaPaths.forEach { path ->
                                if (path != finalMediaPath) {
                                    PlatformExerciseMediaStorage.deleteMediaFile(path)
                                }
                            }
                            stagedTempMediaPaths.clear()
                            if (initialMediaPath != null && initialMediaPath != finalMediaPath) {
                                PlatformExerciseMediaStorage.deleteMediaFile(initialMediaPath)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isNameValid) colors.accentFill else colors.accentFill.copy(alpha = 0.4f),
                        contentColor = colors.onAccentFill
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = s.save,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    )
                }
            }

            // Scrollable Form Body
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .kumaKeyboardAvoidance()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Section 1: Exercise Name
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = s.exerciseNameLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        KumaInputFieldBox(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            placeholder = s.exerciseNamePlaceholder,
                            isError = hasAttemptedSubmit && !isNameValid,
                            singleLine = true
                        )
                        if (hasAttemptedSubmit && !isNameValid) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = s.exerciseNameRequiredError,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.error,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }

                // Section 2: Demonstration Media (Image or Animated GIF)
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = s.customExerciseMediaLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = s.customExerciseMediaSub,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(KumaColors.SurfaceContainer)
                                .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedMediaPath != null) {
                                ControllableGifPlayer(
                                    assetPath = selectedMediaPath,
                                    contentDescription = nameInput.ifBlank { s.customExerciseMediaLabel },
                                    isPlaying = true,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp)
                                )
                                if (selectedMediaIsGif) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                    ) {
                                        KumaBadge(text = s.animatedGifBadge)
                                    }
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FitnessCenter,
                                        contentDescription = null,
                                        tint = colors.mediaPlaceholderIcon,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }

                        if (mediaErrorReason != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when (mediaErrorReason!!) {
                                    CustomExerciseMediaError.UNSUPPORTED_FORMAT -> s.mediaErrorUnsupported
                                    CustomExerciseMediaError.FILE_TOO_LARGE -> s.mediaErrorTooLarge
                                    CustomExerciseMediaError.READ_OR_SAVE_FAILED -> s.mediaErrorReadFailed
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.error,
                                    fontSize = 12.sp
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { mediaPickerLauncher() },
                                shape = PillShape,
                                border = BorderStroke(1.dp, colors.accentFill),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = colors.accentText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (selectedMediaPath == null) s.uploadMediaAction else s.replaceMediaAction,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = colors.accentText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            if (selectedMediaPath != null) {
                                OutlinedButton(
                                    onClick = {
                                        val prev = selectedMediaPath
                                        selectedMediaPath = null
                                        selectedMediaIsGif = false
                                        mediaErrorReason = null
                                        if (prev != null && prev != initialMediaPath) {
                                            PlatformExerciseMediaStorage.deleteMediaFile(prev)
                                            stagedTempMediaPaths.remove(prev)
                                        }
                                    },
                                    shape = PillShape,
                                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = s.removeMediaAction,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = colors.error,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 3: Equipment (+ Custom Equipment Name when Other selected)
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = s.equipmentLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = s.equipmentSub,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Equipment.entries.forEach { eq ->
                                val isSelected = selectedEquipment == eq
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(PillShape)
                                        .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colors.accentFill else colors.border,
                                            shape = PillShape
                                        )
                                        .clickable { selectedEquipment = eq }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = eq.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.onAccentFill else colors.textPrimary
                                        )
                                    )
                                }
                            }
                        }

                        if (selectedEquipment == Equipment.OTHER) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = s.customEquipmentLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            KumaInputFieldBox(
                                value = customEquipmentInput,
                                onValueChange = { customEquipmentInput = it },
                                placeholder = s.customEquipmentPlaceholder,
                                singleLine = true
                            )
                        }
                    }
                }

                // Section 4: Primary Muscle Group (+ Other custom input + optional focus note)
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = s.primaryMuscleLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = s.primaryMuscleSub,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val availableMuscles = MuscleGroup.entries
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            availableMuscles.forEach { muscle ->
                                val isSelected = !useCustomPrimaryMuscle && selectedPrimaryMuscle == muscle
                                val muscleColor = muscleAccentColor(muscle, colors)

                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(PillShape)
                                        .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colors.accentFill else colors.border,
                                            shape = PillShape
                                        )
                                        .clickable {
                                            useCustomPrimaryMuscle = false
                                            selectedPrimaryMuscle = muscle
                                            selectedSecondaryMuscles = selectedSecondaryMuscles - muscle
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) colors.onAccentFill else muscleColor)
                                        )
                                        Text(
                                            text = muscle.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colors.onAccentFill else colors.textPrimary
                                            )
                                        )
                                    }
                                }
                            }

                            // Custom "Other" muscle pill
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(PillShape)
                                    .background(if (useCustomPrimaryMuscle) colors.accentFill else KumaColors.SurfaceContainer)
                                    .border(
                                        width = 1.dp,
                                        color = if (useCustomPrimaryMuscle) colors.accentFill else colors.border,
                                        shape = PillShape
                                    )
                                    .clickable {
                                        useCustomPrimaryMuscle = true
                                        selectedPrimaryMuscle = MuscleGroup.FULL_BODY
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.equipOther,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (useCustomPrimaryMuscle) FontWeight.Bold else FontWeight.Medium,
                                        color = if (useCustomPrimaryMuscle) colors.onAccentFill else colors.textPrimary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (useCustomPrimaryMuscle) {
                            Text(
                                text = s.customPrimaryMuscleLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        KumaInputFieldBox(
                            value = customMuscleInput,
                            onValueChange = { customMuscleInput = it },
                            placeholder = if (useCustomPrimaryMuscle) s.customPrimaryMusclePlaceholder else s.customPrimaryMuscleSubPlaceholder,
                            singleLine = true
                        )
                    }
                }

                // Section 5: Other Muscles (Secondary Muscles - Optional + Custom Free Text)
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = s.secondaryMusclesLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = s.secondaryMusclesSub,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val secondaryCandidates = MuscleGroup.entries.filter {
                            it != MuscleGroup.FULL_BODY && (useCustomPrimaryMuscle || it != selectedPrimaryMuscle)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            secondaryCandidates.forEach { muscle ->
                                val isSelected = selectedSecondaryMuscles.contains(muscle)
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(PillShape)
                                        .background(if (isSelected) colors.accentFill.copy(alpha = 0.25f) else KumaColors.SurfaceContainer)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colors.accentFill else colors.border,
                                            shape = PillShape
                                        )
                                        .clickable {
                                            selectedSecondaryMuscles = if (isSelected) {
                                                selectedSecondaryMuscles - muscle
                                            } else {
                                                selectedSecondaryMuscles + muscle
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = colors.accentText,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = muscle.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colors.accentText else colors.textPrimary
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        KumaInputFieldBox(
                            value = customSecondaryMuscleInput,
                            onValueChange = { customSecondaryMuscleInput = it },
                            placeholder = s.customSecondaryMusclesPlaceholder,
                            singleLine = true
                        )
                    }
                }

                // Section 6: Exercise Type (Compound vs Isolation)
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = s.movementTypeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = s.movementTypeSub,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                MovementType.COMPOUND to s.movementCompoundDesc,
                                MovementType.ISOLATION to s.movementIsolationDesc
                            ).forEach { (type, description) ->
                                val isSelected = selectedMovementType == type
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colors.accentFill else colors.border,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedMovementType = type }
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        KumaFitText(
                                            text = type.label,
                                            modifier = Modifier.fillMaxWidth(),
                                            maxLines = 2,
                                            minFontSize = 11.sp,
                                            preventMidWordBreak = true,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) colors.onAccentFill else colors.textPrimary
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = description,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                color = if (isSelected) colors.onAccentFill.copy(alpha = 0.8f) else colors.textSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 7: Tracking Mode (Reps vs Timed Hold)
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = s.trackingModeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                Triple(ExerciseLoggingType.REPS, s.trackingWeightRepsTitle, s.trackingWeightRepsDesc),
                                Triple(ExerciseLoggingType.TIME, s.trackingIsometricSecTitle, s.trackingIsometricDesc)
                            ).forEach { (optionType, title, description) ->
                                val isSelected = selectedLoggingType == optionType
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colors.accentFill else colors.border,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            selectedLoggingType = optionType
                                        }
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        KumaFitText(
                                            text = title,
                                            modifier = Modifier.fillMaxWidth(),
                                            maxLines = 2,
                                            minFontSize = 11.sp,
                                            preventMidWordBreak = true,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) colors.onAccentFill else colors.textPrimary
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = description,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                color = if (isSelected) colors.onAccentFill.copy(alpha = 0.8f) else colors.textSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 8: Exercise Description (Optional)
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = s.exerciseDescriptionLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        KumaInputFieldBox(
                            value = descriptionInput,
                            onValueChange = { descriptionInput = it },
                            placeholder = s.exerciseDescriptionPlaceholder,
                            singleLine = false,
                            minHeightDp = 88
                        )
                    }
                }

                // Section 9: How to Perform Steps (Optional, Add/Edit/Reorder/Delete)
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = s.howToPerformSectionLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colors.accentText,
                                        letterSpacing = 1.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = s.howToPerformSectionSub,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.textSecondary,
                                        fontSize = 12.sp
                                    )
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    stepsState.add("")
                                    stepIds.add(nextStepId++)
                                },
                                shape = PillShape,
                                border = BorderStroke(1.dp, colors.accentFill),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = colors.accentText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = s.addInstructionStepButton,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = colors.accentText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        if (stepsState.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                stepsState.forEachIndexed { idx, stepText ->
                                    val stepId = stepIds.getOrElse(idx) { idx }
                                    key(stepId) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}.",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.accentText
                                                ),
                                                modifier = Modifier.width(22.dp)
                                            )
                                            KumaInputFieldBox(
                                                value = stepText,
                                                onValueChange = { updated -> stepsState[idx] = updated },
                                                placeholder = s.instructionStepPlaceholder,
                                                singleLine = false,
                                                minHeightDp = 48,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                IconButton(
                                                    onClick = { if (idx > 0) swapSteps(idx - 1, idx) },
                                                    enabled = idx > 0,
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowUp,
                                                        contentDescription = s.moveStepUpDesc,
                                                        tint = if (idx > 0) colors.textPrimary else colors.textSubtle.copy(alpha = 0.35f),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { if (idx < stepsState.lastIndex) swapSteps(idx, idx + 1) },
                                                    enabled = idx < stepsState.lastIndex,
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowDown,
                                                        contentDescription = s.moveStepDownDesc,
                                                        tint = if (idx < stepsState.lastIndex) colors.textPrimary else colors.textSubtle.copy(alpha = 0.35f),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    stepsState.removeAt(idx)
                                                    if (idx < stepIds.size) stepIds.removeAt(idx)
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = s.removeStepDesc,
                                                    tint = colors.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 10: Delete Custom Exercise (when editing an existing custom exercise)
                if (initialExercise != null && onDeleteExercise != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirmDialog = true },
                        shape = PillShape,
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.errorTint,
                            contentColor = colors.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.deleteExerciseButton,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.error
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(24.dp)))
            }
        }
    }
}

@Composable
private fun <T : Enum<T>> rememberEnumSaveable(
    formKey: String?,
    entries: List<T>,
    initial: T
): MutableState<T> = rememberSaveable(
    formKey,
    stateSaver = Saver(
        save = { it.name },
        restore = { saved -> entries.firstOrNull { it.name == saved } ?: initial }
    )
) { mutableStateOf(initial) }

@Composable
private fun KumaInputFieldBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    singleLine: Boolean = true,
    minHeightDp: Int = 52
) {
    val colors = LocalKumaColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                maxLines = if (singleLine) 1 else 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = colors.textSecondary.copy(alpha = 0.6f)
            )
        },
        singleLine = singleLine,
        isError = isError,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 15.sp,
            color = colors.textPrimary,
            fontWeight = FontWeight.Medium
        ),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = KumaColors.SurfaceContainer,
            unfocusedContainerColor = KumaColors.SurfaceContainer,
            errorContainerColor = KumaColors.SurfaceContainer,
            focusedBorderColor = colors.accentFill,
            unfocusedBorderColor = colors.border,
            errorBorderColor = colors.error,
            cursorColor = colors.accentText
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeightDp.dp)
    )
}
