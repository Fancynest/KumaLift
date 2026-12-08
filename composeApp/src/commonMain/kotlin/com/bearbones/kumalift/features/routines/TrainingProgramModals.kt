package com.bearbones.kumalift.features.routines

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaPrimaryButton
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.localizedTitle
import com.bearbones.kumalift.domain.model.localizedDescription

@Composable
fun TrainingProgramSelectorModal(
    programs: List<TrainingProgram>,
    activeProgramId: String,
    routinesCountByProgram: Map<String, Int>,
    onSelectProgram: (TrainingProgram) -> Unit,
    onEditProgram: (TrainingProgram) -> Unit,
    onDeleteProgram: (TrainingProgram) -> Unit,
    onShareProgram: ((TrainingProgram) -> Unit)? = null,
    onCreateNewProgram: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 620.dp),
                shape = RoundedCornerShape(20.dp),
                color = KumaColors.SurfaceDim,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.trainingProgramsTitle,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = KumaColors.TextWhite
                            )
                        )

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = s.cancel,
                                tint = KumaColors.TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Programs List
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(programs, key = { it.id }) { program ->
                            val isActive = program.id == activeProgramId
                            val routineCount = routinesCountByProgram[program.id] ?: 0

                            ProgramItemCard(
                                program = program,
                                isActive = isActive,
                                routineCount = routineCount,
                                onSelect = { onSelectProgram(program) },
                                onEdit = { onEditProgram(program) },
                                onDelete = { onDeleteProgram(program) },
                                onShare = onShareProgram?.let { cb -> { cb(program) } },
                                canDelete = programs.size > 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Button: Create New Program
                    KumaPrimaryButton(
                        text = s.newProgramButton,
                        onClick = onCreateNewProgram,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgramItemCard(
    program: TrainingProgram,
    isActive: Boolean,
    routineCount: Int,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: (() -> Unit)? = null,
    canDelete: Boolean
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    val borderColor = if (isActive) colors.accentFill else KumaColors.BorderDefault
    val bgColor = if (isActive) KumaColors.SurfaceContainerHigh else KumaColors.SurfaceContainer

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onSelect() }
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Title & Active Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = program.localizedTitle(s),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = KumaColors.TextWhite
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (isActive) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(colors.accentFill)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = s.activeBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.onAccentFill
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Metadata Row: Category Chip (left) & Routines Count (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Chip
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(PillShape)
                        .background(KumaColors.SurfaceDim)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = program.category.label(s),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = KumaColors.TextSecondary
                        )
                    )
                }

                // Routines Count
                Text(
                    text = s.routinesInProgramCount(routineCount),
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = KumaColors.TextMuted,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Target Days Summary
            val dayLabels = program.activeDays.mapNotNull { d ->
                s.dayNamesShort.getOrNull(d - 1)
            }.joinToString(", ")
            val targetDaysSummary = buildString {
                append(program.targetDaysPerWeek)
                append(" ")
                append(s.daysPerWeek)
                if (dayLabels.isNotBlank()) {
                    append(" (")
                    append(dayLabels)
                    append(")")
                }
            }
            Text(
                text = targetDaysSummary,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KumaColors.TextMuted
                )
            )

            if (program.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = program.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = KumaColors.TextSecondary
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (!isActive) {
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(colors.accentFill.copy(alpha = 0.15f))
                                .border(1.dp, colors.accentFill, PillShape)
                                .clickable { onSelect() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            KumaFitText(
                                text = s.useProgramButton,
                                maxLines = 1,
                                minFontSize = 9.5.sp,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentText
                                )
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (onShare != null) {
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = s.sharePlanDesc,
                                tint = colors.accentText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = s.edit,
                            tint = KumaColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = s.delete,
                                tint = KumaColors.ErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEditProgramModal(
    programToEdit: TrainingProgram? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, category: TrainingGoal) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    var name by remember(programToEdit) { mutableStateOf(programToEdit?.localizedTitle(s) ?: "") }
    var description by remember(programToEdit) { mutableStateOf(programToEdit?.localizedDescription(s) ?: "") }
    var category by remember(programToEdit) { mutableStateOf(programToEdit?.category ?: TrainingGoal.HYPERTROPHY) }
    var nameError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 680.dp),
                shape = RoundedCornerShape(20.dp),
                color = KumaColors.SurfaceDim,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                        .kumaKeyboardAvoidance()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Modal Title
                    Text(
                        text = if (programToEdit != null) s.editProgramTitle else s.createProgramTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = KumaColors.TextWhite
                        )
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Program Name Input
                    Text(
                        text = s.programNameLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KumaColors.TextSecondary
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (it.isNotBlank()) nameError = false
                        },
                        placeholder = { Text(s.programNamePlaceholder, color = KumaColors.TextMuted) },
                        isError = nameError,
                        supportingText = if (nameError) {
                            { Text(s.programNameRequiredError, color = KumaColors.ErrorRed) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentFill,
                            unfocusedBorderColor = KumaColors.BorderDefault,
                            focusedTextColor = KumaColors.TextWhite,
                            unfocusedTextColor = KumaColors.TextWhite,
                            focusedContainerColor = KumaColors.SurfaceContainer,
                            unfocusedContainerColor = KumaColors.SurfaceContainer
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Description Input
                    Text(
                        text = s.programDescriptionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KumaColors.TextSecondary
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        placeholder = { Text(s.programDescriptionPlaceholder, color = KumaColors.TextMuted) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentFill,
                            unfocusedBorderColor = KumaColors.BorderDefault,
                            focusedTextColor = KumaColors.TextWhite,
                            unfocusedTextColor = KumaColors.TextWhite,
                            focusedContainerColor = KumaColors.SurfaceContainer,
                            unfocusedContainerColor = KumaColors.SurfaceContainer
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Category Selection Chips
                    Text(
                        text = s.programCategoryLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KumaColors.TextSecondary
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TrainingGoal.entries.forEach { goal ->
                            val isSelected = goal == category
                            Box(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) colors.accentFill else KumaColors.BorderDefault,
                                        shape = PillShape
                                    )
                                    .clickable { category = goal }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = goal.label(s),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) colors.onAccentFill else KumaColors.TextWhite
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    // Actions (Cancel / Save)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            KumaFitText(
                                text = s.cancel,
                                maxLines = 1,
                                minFontSize = 11.sp,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = KumaColors.TextSecondary
                                )
                            )
                        }

                        Button(
                            onClick = {
                                if (name.isBlank()) {
                                    nameError = true
                                } else {
                                    onSave(name.trim(), description.trim(), category)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentFill,
                                contentColor = colors.onAccentFill
                            )
                        ) {
                            KumaFitText(
                                text = s.save,
                                maxLines = 1,
                                minFontSize = 11.sp,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onAccentFill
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
fun DeleteProgramConfirmationDialog(
    program: TrainingProgram,
    routineCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = KumaColors.SurfaceDim,
            border = androidx.compose.foundation.BorderStroke(1.dp, KumaColors.BorderDefault),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(0.95f)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = s.deleteProgramTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = KumaColors.TextWhite
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = s.deleteProgramMessage(program.localizedTitle(s), routineCount),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = KumaColors.TextSecondary
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = s.cancel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = KumaColors.TextSecondary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KumaColors.ErrorRed,
                            contentColor = LocalKumaColors.current.onError
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = s.delete,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}


