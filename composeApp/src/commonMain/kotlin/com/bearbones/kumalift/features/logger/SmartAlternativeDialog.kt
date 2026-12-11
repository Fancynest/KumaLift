package com.bearbones.kumalift.features.logger

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.MovementType
import com.bearbones.kumalift.domain.model.SmartExerciseAlternativeAdvisor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartAlternativeDialog(
    currentExercise: Exercise,
    allExercises: List<Exercise>,
    originKey: Any? = null,
    onSelectAlternative: (Exercise) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current

    var selectedEquipmentFilter by remember { mutableStateOf<Equipment?>(null) }

    val alternatives = remember(currentExercise, allExercises, selectedEquipmentFilter) {
        SmartExerciseAlternativeAdvisor.findAlternatives(
            targetExercise = currentExercise,
            allExercises = allExercises,
            equipmentFilter = selectedEquipmentFilter,
            limit = 12
        )
    }

    val equipmentFilters = listOf(
        null,
        Equipment.DUMBBELL,
        Equipment.BARBELL,
        Equipment.CABLE,
        Equipment.MACHINE,
        Equipment.BODYWEIGHT,
        Equipment.SMITH_MACHINE
    )

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        originKey = originKey,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = s.close,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.accentText
                    )
                )
            }
        },
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = colors.accentText,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = s.smartAlternativesTitle,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = s.close,
                            tint = colors.textSecondary
                        )
                    }
                }
                Text(
                    text = "${s.smartAlternativesSubtitle}: ${currentExercise.name}",
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Equipment Filter Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    equipmentFilters.forEach { equip ->
                        val isSelected = equip == selectedEquipmentFilter
                        val label = equip?.label(s) ?: s.allEquipmentLabel
                        val (chipInteraction, chipScale) = rememberKumaPressScale(targetScale = 0.94f)
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) colors.surfaceBright else colors.surfaceVariant,
                            animationSpec = KumaMotion.colorSpec(reducedMotion)
                        )
                        val chipBorder by animateColorAsState(
                            targetValue = if (isSelected) colors.accentFill else colors.border,
                            animationSpec = KumaMotion.colorSpec(reducedMotion)
                        )
                        val chipText by animateColorAsState(
                            targetValue = if (isSelected) colors.accentText else colors.textSecondary,
                            animationSpec = KumaMotion.colorSpec(reducedMotion)
                        )
                        Box(
                            modifier = Modifier
                                .kumaScale(chipScale)
                                .clip(PillShape)
                                .background(chipBg)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = chipBorder,
                                    shape = PillShape
                                )
                                .clickable(
                                    interactionSource = chipInteraction,
                                    indication = LocalIndication.current
                                ) { selectedEquipmentFilter = equip }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = chipText,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Alternatives List
                AnimatedContent(
                    targetState = alternatives.isEmpty(),
                    transitionSpec = { KumaMotion.fadeThrough(reducedMotion) }
                ) { isEmpty ->
                    if (isEmpty) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.exercisesFoundCount(0),
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(alternatives, key = { it.exercise.id }) { item ->
                                val (reasonColor, reasonText) = when (item.matchReasonCode) {
                                    "same_pattern" -> Pair(colors.recoveryFresh, s.matchReasonSamePattern)
                                    "same_muscle" -> Pair(colors.info, s.matchReasonSameMuscle)
                                    else -> Pair(colors.warning, s.matchReasonSecondary)
                                }
                                val (rowInteraction, rowScale) = rememberKumaPressScale(targetScale = 0.98f)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                        .kumaScale(rowScale)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceVariant)
                                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                                        .clickable(
                                            interactionSource = rowInteraction,
                                            indication = LocalIndication.current
                                        ) {
                                            onSelectAlternative(item.exercise)
                                            onDismiss()
                                        }
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.exercise.name,
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    FlowRow(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Reason Pill
                                        Box(
                                            modifier = Modifier
                                                .clip(PillShape)
                                                .background(reasonColor.copy(alpha = 0.15f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = reasonText,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = reasonColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }

                                        // Equipment Label Badge
                                        Text(
                                            text = "• ${item.exercise.equipment.label(s)}",
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.textSecondary,
                                                fontSize = 11.sp
                                            )
                                        )

                                        // Movement Type Badge
                                        Text(
                                            text = "• ${item.exercise.movementType.label(s)}",
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.textSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }

                                // Select / Swap Button
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.accentFill)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    KumaFitText(
                                        text = s.swapExerciseButton,
                                        maxLines = 1,
                                        minFontSize = 9.sp,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onAccentFill,
                                            fontSize = 11.sp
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
    )
}
