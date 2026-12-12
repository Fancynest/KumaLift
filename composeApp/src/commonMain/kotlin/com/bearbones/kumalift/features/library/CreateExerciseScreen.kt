package com.bearbones.kumalift.features.library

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExerciseLoggingType
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.MuscleGroup

/**
 * Full-screen Create / Edit Exercise screen styled with authentic KumaLift design language.
 * No photo/camera asset uploader per user specification.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateExerciseScreen(
    initialExercise: Exercise? = null,
    onNavigateBack: () -> Unit,
    onSaveExercise: (name: String, primaryMuscle: MuscleGroup, equipment: Equipment, secondaryMuscles: List<MuscleGroup>, movementType: MovementType, loggingType: ExerciseLoggingType) -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val formKey = initialExercise?.id

    var nameInput by rememberSaveable(formKey) { mutableStateOf(initialExercise?.name.orEmpty()) }
    var selectedEquipment by rememberSaveable(
        formKey,
        stateSaver = Saver(
            save = { it.name },
            restore = { saved -> Equipment.entries.firstOrNull { it.name == saved } ?: Equipment.BARBELL }
        )
    ) { mutableStateOf(initialExercise?.equipment ?: Equipment.BARBELL) }
    var selectedPrimaryMuscle by rememberSaveable(
        formKey,
        stateSaver = Saver(
            save = { it.name },
            restore = { saved -> MuscleGroup.entries.firstOrNull { it.name == saved } ?: MuscleGroup.CHEST }
        )
    ) { mutableStateOf(initialExercise?.primaryMuscle ?: MuscleGroup.CHEST) }
    var selectedSecondaryMuscles by rememberSaveable(
        formKey,
        stateSaver = Saver<Set<MuscleGroup>, List<String>>(
            save = { set -> set.map { it.name } },
            restore = { list -> list.mapNotNull { n -> MuscleGroup.entries.firstOrNull { it.name == n } }.toSet() }
        )
    ) { mutableStateOf(initialExercise?.secondaryMuscles?.toSet() ?: emptySet()) }
    var selectedMovementType by rememberSaveable(
        formKey,
        stateSaver = Saver(
            save = { it.name },
            restore = { saved -> MovementType.entries.firstOrNull { it.name == saved } ?: MovementType.COMPOUND }
        )
    ) { mutableStateOf(initialExercise?.movementType ?: MovementType.COMPOUND) }
    var selectedLoggingType by rememberSaveable(
        formKey,
        stateSaver = Saver(
            save = { it.name },
            restore = { saved ->
                runCatching { ExerciseLoggingType.valueOf(saved) }.getOrNull() ?: ExerciseLoggingType.REPS
            }
        )
    ) { mutableStateOf(initialExercise?.effectiveLoggingType() ?: ExerciseLoggingType.REPS) }
    var hasAttemptedSubmit by rememberSaveable(formKey) { mutableStateOf(false) }

    val isNameValid = nameInput.trim().isNotEmpty()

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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KumaColors.SurfaceContainer)
                        .clickable(onClick = onNavigateBack),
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
                            onSaveExercise(
                                nameInput.trim(),
                                selectedPrimaryMuscle,
                                selectedEquipment,
                                selectedSecondaryMuscles.toList(),
                                selectedMovementType,
                                selectedLoggingType
                            )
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

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(KumaColors.SurfaceContainer)
                                .border(
                                    width = 1.dp,
                                    color = if (hasAttemptedSubmit && !isNameValid) colors.error else colors.border,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (nameInput.isEmpty()) {
                                Text(
                                    text = s.exerciseNamePlaceholder,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                    color = colors.textSecondary.copy(alpha = 0.6f)
                                )
                            }
                            BasicTextField(
                                value = nameInput,
                                onValueChange = { updated ->
                                    nameInput = updated
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(colors.accentText),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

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

                // Section 2: Equipment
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
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Equipment.entries.forEach { eq ->
                                val isSelected = selectedEquipment == eq
                                Box(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colors.accentFill else colors.border,
                                            shape = PillShape
                                        )
                                        .clickable { selectedEquipment = eq }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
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
                    }
                }

                // Section 3: Primary Muscle Group (Target Muscle)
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

                        val availableMuscles = MuscleGroup.entries.filter { it != MuscleGroup.FULL_BODY }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            availableMuscles.forEach { muscle ->
                                val isSelected = selectedPrimaryMuscle == muscle
                                val muscleColor = muscleAccentColor(muscle, colors)

                                Box(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colors.accentFill else colors.border,
                                            shape = PillShape
                                        )
                                        .clickable {
                                            selectedPrimaryMuscle = muscle
                                            // Remove from secondary if it was selected there
                                            selectedSecondaryMuscles = selectedSecondaryMuscles - muscle
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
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
                        }
                    }
                }

                // Section 4: Other Muscles (Secondary Muscles - Optional)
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
                            it != MuscleGroup.FULL_BODY && it != selectedPrimaryMuscle 
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            secondaryCandidates.forEach { muscle ->
                                val isSelected = selectedSecondaryMuscles.contains(muscle)
                                Box(
                                    modifier = Modifier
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
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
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
                    }
                }

                // Section 5: Exercise Type (Compound vs Isolation)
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

                // Section 6: Tracking Mode (Reps vs Isometric Duration)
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

                Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(24.dp)))
            }
        }
    }
}
