package com.bearbones.kumalift.features.logger

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.VolumeCalculator
import com.bearbones.kumalift.core.util.formatHoldDurationCompact
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.EquipmentSettings
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.IntensityScale
import com.bearbones.kumalift.domain.model.SetType
import com.bearbones.kumalift.domain.model.WeightUnit
import kotlin.math.roundToInt

@Composable
fun WeightInputDialog(
    initialWeight: Double,
    unit: WeightUnit,
    showPlateCalculatorButton: Boolean = true,
    equipment: Equipment? = null,
    implementCount: Int = 1,
    language: AppLanguage = AppLanguage.SYSTEM,
    equipmentSettings: EquipmentSettings = EquipmentSettings(),
    onSelectEquipmentProfile: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val focusManager = LocalFocusManager.current
    val initialStr = if (initialWeight > 0.0) {
        if (initialWeight == initialWeight.toLong().toDouble()) initialWeight.toLong().toString() else initialWeight.toString()
    } else ""
    var textValue by remember { mutableStateOf(initialStr) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPlateCalcModal by remember { mutableStateOf(false) }

    val handleConfirm = {
        val trimmed = textValue.trim()
        if (trimmed.isEmpty()) {
            onConfirm(0.0)
        } else {
            val parsed = NumberFormatUtils.parseDecimalInput(trimmed)
            if (parsed != null && parsed.isFinite() && parsed in 0.0..1500.0) {
                onConfirm(parsed)
            } else {
                errorMessage = s.enterValidWeightHint
            }
        }
    }

    if (showPlateCalcModal) {
        val currentDisplayWeight = NumberFormatUtils.parseDecimalInput(textValue) ?: initialWeight
        val initialKg = UnitConverters.toStorageWeightKg(currentDisplayWeight, unit)
        PlateCalculatorDialog(
            initialWeightKg = initialKg,
            unit = unit,
            language = language,
            equipmentContext = equipment,
            initialImplementCount = implementCount,
            equipmentSettings = equipmentSettings,
            onSelectProfile = onSelectEquipmentProfile,
            onDismiss = { showPlateCalcModal = false },
            onConfirm = { calculatedWeightKg ->
                val converted = UnitConverters.toDisplayWeight(calculatedWeightKg, unit)
                val formatted = if (converted == converted.toLong().toDouble()) {
                    converted.toLong().toString()
                } else {
                    converted.toString()
                }
                textValue = formatted
                errorMessage = null
                showPlateCalcModal = false
            }
        )
    }

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = "${s.editWeightTitle} (${if (unit == WeightUnit.LB) s.unitLb else s.unitKg})",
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
                    .padding(vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*[,.]?\d*$"""))) {
                            textValue = input
                            errorMessage = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("0", style = MaterialTheme.typography.bodyLarge.copy(color = KumaColors.TextMuted)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        focusManager.clearFocus()
                        handleConfirm()
                    }),
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = {
                        if (errorMessage != null) {
                            Text(errorMessage!!, style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.ErrorRed))
                        } else {
                            val parsedLive = NumberFormatUtils.parseDecimalInput(textValue)?.takeIf { it.isFinite() && it > 0.0 }
                            val derivedCaption = if (equipment != null && parsedLive != null) {
                                formatDerivedTotalLoadCaption(
                                    equipment = equipment,
                                    perImplementWeightKg = UnitConverters.toStorageWeightKg(parsedLive, unit),
                                    implementCount = implementCount,
                                    weightUnit = unit,
                                    language = language,
                                    strings = s
                                )
                            } else null
                            if (derivedCaption != null) {
                                Text(
                                    text = "${s.enterValidWeightHint} · $derivedCaption",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.accentText)
                                )
                            } else {
                                Text(s.enterValidWeightHint, style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.TextMuted))
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = KumaColors.BorderDefault
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-5.0, -1.0, 1.0, 5.0).forEach { delta ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KumaColors.SurfaceContainer)
                                .clickable {
                                    val current = NumberFormatUtils.parseDecimalInput(textValue) ?: 0.0
                                    val updated = kotlin.math.round(maxOf(0.0, current + delta) * 100.0) / 100.0
                                    textValue = if (updated == updated.toLong().toDouble()) updated.toLong().toString() else updated.toString()
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            KumaFitText(
                                text = (if (delta > 0) "+$delta" else "$delta").removeSuffix(".0"),
                                maxLines = 1,
                                minFontSize = 9.sp,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (delta > 0) colors.accentText else colors.textPrimary
                                )
                            )
                        }
                    }
                }

                if (showPlateCalculatorButton) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentFill.copy(alpha = 0.12f))
                            .clickable { showPlateCalcModal = true }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = s.plateCalculatorTitle,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = handleConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentFill,
                    contentColor = colors.onAccentFill
                )
            ) {
                Text(s.save, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
            }
        }
    )
}

@Composable
fun RepsInputDialog(
    initialReps: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val focusManager = LocalFocusManager.current
    var textValue by remember { mutableStateOf(if (initialReps > 0) initialReps.toString() else "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val handleConfirm = {
        val reps = textValue.trim().toIntOrNull()
        if (reps != null && reps in 1..999) {
            onConfirm(reps)
        } else {
            errorMessage = s.enterValidRepsHint
        }
    }

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = s.editRepsTitle,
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
                    .padding(vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d+$"""))) {
                            textValue = input
                            errorMessage = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("0", style = MaterialTheme.typography.bodyLarge.copy(color = KumaColors.TextMuted)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        focusManager.clearFocus()
                        handleConfirm()
                    }),
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = {
                        if (errorMessage != null) {
                            Text(errorMessage!!, style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.ErrorRed))
                        } else {
                            Text(s.enterValidRepsHint, style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.TextMuted))
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = KumaColors.BorderDefault
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-5, -1, 1, 5).forEach { delta ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KumaColors.SurfaceContainer)
                                .clickable {
                                    val current = textValue.toIntOrNull() ?: 0
                                    val updated = maxOf(0, current + delta)
                                    textValue = updated.toString()
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            KumaFitText(
                                text = if (delta > 0) "+$delta" else "$delta",
                                maxLines = 1,
                                minFontSize = 9.sp,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (delta > 0) colors.accentText else colors.textPrimary
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = handleConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentFill,
                    contentColor = colors.onAccentFill
                )
            ) {
                Text(s.save, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DurationInputDialog(
    initialSeconds: Int,
    showStartCountdownButton: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    onStartCountdown: ((Int) -> Unit)? = null
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val focusManager = LocalFocusManager.current
    val initialSafe = initialSeconds.coerceIn(1, 3600)
    var textValue by remember {
        mutableStateOf(
            if (initialSafe >= 60) com.bearbones.kumalift.core.util.formatHoldDurationCompact(initialSafe)
            else initialSafe.toString()
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val parseValid: () -> Int? = {
        com.bearbones.kumalift.core.util.parseDurationInputSeconds(textValue)
    }
    val handleConfirm = {
        val sec = parseValid()
        if (sec != null) {
            onConfirm(sec)
        } else {
            errorMessage = s.enterValidDurationHint
        }
    }

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = s.editDurationSecTitle,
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
                    .padding(vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^(\d{1,4}|\d{1,2}:\d{0,2})$"""))) {
                            textValue = input
                            errorMessage = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("45 / 1:30", style = MaterialTheme.typography.bodyLarge.copy(color = KumaColors.TextMuted)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        focusManager.clearFocus()
                        handleConfirm()
                    }),
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = {
                        val parsedSec = parseValid()
                        when {
                            errorMessage != null -> Text(errorMessage!!, style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.ErrorRed))
                            parsedSec != null -> Text(s.secondsShort(parsedSec), style = MaterialTheme.typography.bodySmall.copy(color = colors.accentText))
                            else -> Text(s.enterValidDurationHint, style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.TextMuted))
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = KumaColors.BorderDefault
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(20, 30, 45, 60, 90, 120).forEach { preset ->
                        val isSelected = parseValid() == preset
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                .clickable {
                                    textValue = if (preset >= 60) {
                                        com.bearbones.kumalift.core.util.formatHoldDurationCompact(preset)
                                    } else {
                                        preset.toString()
                                    }
                                    errorMessage = null
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = com.bearbones.kumalift.core.util.formatHoldDurationCompact(preset),
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) colors.onAccentFill else colors.textPrimary
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-15, -5, 5, 15).forEach { delta ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KumaColors.SurfaceContainer)
                                .clickable {
                                    val current = parseValid() ?: 0
                                    val updated = (current + delta).coerceIn(1, 3600)
                                    textValue = if (updated >= 60) {
                                        com.bearbones.kumalift.core.util.formatHoldDurationCompact(updated)
                                    } else {
                                        updated.toString()
                                    }
                                    errorMessage = null
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            KumaFitText(
                                text = if (delta > 0) "+$delta" else "$delta",
                                maxLines = 1,
                                minFontSize = 9.sp,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (delta > 0) colors.accentText else colors.textPrimary
                                )
                            )
                        }
                    }
                }

                if (showStartCountdownButton && onStartCountdown != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentFill.copy(alpha = 0.14f))
                            .clickable {
                                val sec = parseValid()
                                if (sec != null) {
                                    onStartCountdown(sec)
                                } else {
                                    errorMessage = s.enterValidDurationHint
                                }
                            }
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = s.holdStartAction,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentText
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = handleConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentFill,
                    contentColor = colors.onAccentFill
                )
            ) {
                Text(s.save, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RpePickerDialog(
    initialRpe: Double?,
    intensityScale: IntensityScale = IntensityScale.RPE,
    onDismiss: () -> Unit,
    onConfirm: (Double?) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val isRir = intensityScale == IntensityScale.RIR
    var selectedRpe by remember { mutableStateOf(initialRpe) }
    var textValue by remember {
        mutableStateOf(
            if (initialRpe != null) {
                val raw = if (isRir) (10.0 - initialRpe).coerceIn(0.0, 9.0) else initialRpe
                val clean = (raw * 10.0).roundToInt() / 10.0
                if (clean == clean.toLong().toDouble()) clean.toLong().toString() else clean.toString()
            } else ""
        )
    }

    val rpePresets = listOf(
        10.0 to s.rirRangeBadge("0"),
        9.5 to s.rirRangeBadge("0–1"),
        9.0 to s.rirRangeBadge("1"),
        8.5 to s.rirRangeBadge("1–2"),
        8.0 to s.rirRangeBadge("2"),
        7.5 to s.rirRangeBadge("2–3"),
        7.0 to s.rirRangeBadge("3"),
        6.5 to s.rirRangeBadge("3–4"),
        6.0 to s.rirRangeBadge("4+")
    )

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Column {
                Text(
                    text = if (isRir) s.selectRirTitle else s.selectRpeTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isRir) s.rirScaleHint else s.rpeScaleHint,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.textSecondary
                    )
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp)
            ) {
                // Preset chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rpePresets.forEach { (rpeVal, rirLabel) ->
                        val isSelected = selectedRpe == rpeVal
                        val rpeDisplay = if (rpeVal == rpeVal.toLong().toDouble()) rpeVal.toLong().toString() else rpeVal.toString()
                        val rirVal = (10.0 - rpeVal).coerceIn(0.0, 9.0)
                        val rirDisplay = if (rirVal == rirVal.toLong().toDouble()) rirVal.toLong().toString() else rirVal.toString()
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                .clickable {
                                    selectedRpe = rpeVal
                                    textValue = if (isRir) rirDisplay else rpeDisplay
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isRir) "$rirLabel · $rpeDisplay ${s.rpeColumnHeader}" else "$rpeDisplay · $rirLabel",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) colors.onAccentFill else colors.textPrimary
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Custom Decimal Input
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*[,.]?\d*$"""))) {
                            textValue = input
                            val parsed = NumberFormatUtils.parseDecimalInput(input)
                            selectedRpe = when {
                                parsed == null -> null
                                isRir && parsed in 0.0..9.0 -> (10.0 - parsed).coerceIn(1.0, 10.0)
                                !isRir && parsed in 1.0..10.0 -> parsed
                                else -> null
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (isRir) s.rirColumnHeader else s.rpeColumnHeader, style = MaterialTheme.typography.labelSmall) },
                    placeholder = { Text(if (isRir) "2" else "8.0", style = MaterialTheme.typography.bodyLarge.copy(color = KumaColors.TextMuted)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = textValue.isNotBlank() && selectedRpe == null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = KumaColors.BorderDefault
                    )
                )
            }
        },
        confirmButton = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = s.cancel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary)
                    )
                }
                TextButton(
                    onClick = { onConfirm(null) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = s.clearValueButton,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(color = KumaColors.ErrorRed)
                    )
                }
                Button(
                    onClick = {
                        val parsed = NumberFormatUtils.parseDecimalInput(textValue)
                        val finalRpe = when {
                            parsed != null && isRir && parsed in 0.0..9.0 -> (10.0 - parsed).coerceIn(1.0, 10.0)
                            parsed != null && !isRir && parsed in 1.0..10.0 -> parsed
                            else -> selectedRpe?.coerceIn(1.0, 10.0)
                        }
                        if (finalRpe != null) {
                            onConfirm(finalRpe)
                        }
                    },
                    enabled = run {
                        val parsed = NumberFormatUtils.parseDecimalInput(textValue)
                        if (textValue.isNotBlank()) {
                            if (isRir) parsed != null && parsed in 0.0..9.0
                            else parsed != null && parsed in 1.0..10.0
                        } else {
                            selectedRpe != null
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    )
                ) {
                    Text(
                        text = s.save,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrevInputDialog(
    initialWeightKg: Double?,
    initialReps: Int?,
    unit: WeightUnit,
    isTimedExercise: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Double?, Int?) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    val initialDisplayWeight = initialWeightKg?.let { UnitConverters.toDisplayWeight(it, unit) }
    var weightText by remember {
        mutableStateOf(
            if (initialDisplayWeight != null && initialDisplayWeight > 0.0) {
                if (initialDisplayWeight == initialDisplayWeight.toLong().toDouble()) {
                    initialDisplayWeight.toLong().toString()
                } else initialDisplayWeight.toString()
            } else ""
        )
    }
    var repsText by remember {
        mutableStateOf(if (initialReps != null && initialReps > 0) initialReps.toString() else "")
    }

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = s.editPreviousTitle,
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
                    .padding(vertical = 4.dp)
            ) {
                // Weight input
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*[,.]?\d*$"""))) {
                            weightText = input
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            text = "${s.previousWeightLabel} (${if (unit == WeightUnit.LB) s.unitLb else s.unitKg})",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    placeholder = { Text("0", style = MaterialTheme.typography.bodyLarge.copy(color = KumaColors.TextMuted)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = KumaColors.BorderDefault
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-5.0, -1.0, 1.0, 5.0).forEach { delta ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KumaColors.SurfaceContainer)
                                .clickable {
                                    val current = NumberFormatUtils.parseDecimalInput(weightText) ?: 0.0
                                    val updated = kotlin.math.round(maxOf(0.0, current + delta) * 100.0) / 100.0
                                    weightText = if (updated == updated.toLong().toDouble()) updated.toLong().toString() else updated.toString()
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (if (delta > 0) "+$delta" else "$delta").removeSuffix(".0"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (delta > 0) colors.accentText else colors.textPrimary
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Reps input
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d+$"""))) {
                            repsText = input
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            if (isTimedExercise) "${s.prevColumnHeader} (${s.durationSecColumnHeader})" else s.previousRepsLabel,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    placeholder = { Text("0", style = MaterialTheme.typography.bodyLarge.copy(color = KumaColors.TextMuted)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = KumaColors.BorderDefault
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-2, -1, 1, 2).forEach { delta ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KumaColors.SurfaceContainer)
                                .clickable {
                                    val current = repsText.toIntOrNull() ?: 0
                                    val updated = maxOf(0, current + delta)
                                    repsText = updated.toString()
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (delta > 0) "+$delta" else "$delta",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (delta > 0) colors.accentText else colors.textPrimary
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = s.cancel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary)
                    )
                }
                TextButton(
                    onClick = { onConfirm(null, null) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = s.clearValueButton,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(color = KumaColors.ErrorRed)
                    )
                }
                Button(
                    onClick = {
                        val parsedWeight = NumberFormatUtils.parseDecimalInput(weightText)
                            ?.takeIf { it.isFinite() && it in 0.0..1500.0 }
                        val weightKg = parsedWeight?.let { UnitConverters.toStorageWeightKg(it, unit) }
                        val reps = repsText.toIntOrNull()?.takeIf { it in 0..999 }
                        onConfirm(weightKg, reps)
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    )
                ) {
                    Text(
                        text = s.save,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomRestTimerDialog(
    initialSeconds: Int,
    title: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    val initialSec = initialSeconds.coerceIn(5, 1800)
    var totalSeconds by remember { mutableStateOf(initialSec) }
    var minText by remember { mutableStateOf("${initialSec / 60}") }
    var secText by remember { mutableStateOf("${initialSec % 60}") }

    val presets = listOf(30, 45, 60, 90, 120, 150, 180, 240, 300)

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = title ?: s.customRestTimerTitle,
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
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Big preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KumaColors.SurfaceContainer)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = s.secondsRestLabel(totalSeconds),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.accentText
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Presets
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { secPreset ->
                        val isSelected = totalSeconds == secPreset
                        val (chipInteraction, chipScale) = rememberKumaPressScale(targetScale = 0.93f)
                        val chipBg = animateColorAsState(
                            targetValue = if (isSelected) colors.accentFill else KumaColors.SurfaceContainer,
                            animationSpec = KumaMotion.effectsSpec(160)
                        ).value
                        val chipText = animateColorAsState(
                            targetValue = if (isSelected) colors.onAccentFill else colors.textPrimary,
                            animationSpec = KumaMotion.effectsSpec(160)
                        ).value
                        Box(
                            modifier = Modifier
                                .kumaScale(chipScale)
                                .clip(PillShape)
                                .background(chipBg)
                                .clickable(
                                    interactionSource = chipInteraction,
                                    indication = null
                                ) {
                                    totalSeconds = secPreset
                                    minText = "${secPreset / 60}"
                                    secText = "${secPreset % 60}"
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.secondsShort(secPreset),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = chipText
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Minutes & Seconds Inputs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("""^\d+$"""))) {
                                minText = input
                                val mins = input.toIntOrNull() ?: 0
                                val secs = secText.toIntOrNull() ?: 0
                                totalSeconds = (mins * 60 + secs).coerceAtLeast(5)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text(s.customRestTimerMinutes, style = MaterialTheme.typography.labelSmall) },
                        placeholder = { Text("0", style = MaterialTheme.typography.bodyLarge.copy(color = KumaColors.TextMuted)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedBorderColor = colors.accentFill,
                            unfocusedBorderColor = KumaColors.BorderDefault
                        )
                    )

                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary
                        )
                    )

                    OutlinedTextField(
                        value = secText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("""^\d+$"""))) {
                                secText = input
                                val mins = minText.toIntOrNull() ?: 0
                                val secs = input.toIntOrNull() ?: 0
                                totalSeconds = (mins * 60 + secs).coerceAtLeast(5)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text(s.customRestTimerSeconds, style = MaterialTheme.typography.labelSmall) },
                        placeholder = { Text("0", style = MaterialTheme.typography.bodyLarge.copy(color = KumaColors.TextMuted)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedBorderColor = colors.accentFill,
                            unfocusedBorderColor = KumaColors.BorderDefault
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(totalSeconds.coerceIn(5, 1800))
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentFill,
                    contentColor = colors.onAccentFill
                )
            ) {
                Text(s.setTimerButton, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseRestTimerDialog(
    exerciseName: String,
    initialExerciseSeconds: Int,
    sets: List<Triple<String, Int, Int>>, // id, setNumber, reps or durationSec
    initialSetTimers: Map<String, Int?> = emptyMap(),
    isTimedExercise: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (exerciseSeconds: Int, perSetTimers: Map<String, Int?>) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    val baseSec = initialExerciseSeconds.coerceIn(5, 1800)
    var selectedTab by remember {
        mutableStateOf(
            if (sets.map { (id, _, _) -> initialSetTimers[id] ?: baseSec }.distinct().size > 1) 1 else 0
        )
    } // 0 = All Sets, 1 = Per Set
    var globalSeconds by remember { mutableStateOf(baseSec) }
    val setTimerMap = remember {
        mutableStateOf(
            sets.associate { (id, _, _) ->
                id to (initialSetTimers[id] ?: baseSec)
            }.toMutableMap()
        )
    }

    val presets = listOf(30, 45, 60, 90, 120, 150, 180, 240, 300)
    var activeEditingSetId by remember { mutableStateOf(sets.firstOrNull()?.first ?: "") }
    val reducedMotion = LocalKumaReducedMotion.current

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Column {
                Text(
                    text = s.customRestTimerTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Segmented Tabs: [ Semua Set ] | [ Tiap Set / Reps ]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KumaColors.SurfaceContainer)
                        .padding(3.dp)
                ) {
                    listOf(0 to s.restTimerAllSetsTab, 1 to s.restTimerPerSetTab).forEach { (tabIdx, tabLabel) ->
                        val isTabActive = selectedTab == tabIdx
                        val (tabInteraction, tabScale) = rememberKumaPressScale(targetScale = 0.96f)
                        val tabBg = animateColorAsState(
                            targetValue = if (isTabActive) colors.accentFill else KumaColors.SurfaceContainer,
                            animationSpec = KumaMotion.effectsSpec(160)
                        ).value
                        val tabTextColor = animateColorAsState(
                            targetValue = if (isTabActive) colors.onAccentFill else colors.textPrimary,
                            animationSpec = KumaMotion.effectsSpec(160)
                        ).value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .kumaScale(tabScale)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tabBg)
                                .clickable(
                                    interactionSource = tabInteraction,
                                    indication = null
                                ) { selectedTab = tabIdx }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabLabel,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = tabTextColor
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        KumaMotion.subtleStepTransform(
                            forward = targetState > initialState,
                            reducedMotion = reducedMotion
                        )
                    }
                ) { tabMode ->
                if (tabMode == 0) {
                    // ALL SETS MODE
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(KumaColors.SurfaceContainer)
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.secondsRestLabel(globalSeconds),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.accentText
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presets.forEach { secPreset ->
                                val isSelected = globalSeconds == secPreset
                                val (presetInteraction, presetScale) = rememberKumaPressScale(targetScale = 0.93f)
                                val presetBg = animateColorAsState(
                                    targetValue = if (isSelected) colors.accentFill else KumaColors.SurfaceContainer,
                                    animationSpec = KumaMotion.effectsSpec(160)
                                ).value
                                val presetText = animateColorAsState(
                                    targetValue = if (isSelected) colors.onAccentFill else colors.textPrimary,
                                    animationSpec = KumaMotion.effectsSpec(160)
                                ).value
                                Box(
                                    modifier = Modifier
                                        .kumaScale(presetScale)
                                        .clip(PillShape)
                                        .background(presetBg)
                                        .clickable(
                                            interactionSource = presetInteraction,
                                            indication = null
                                        ) {
                                            globalSeconds = secPreset
                                            // update all per-set maps as well
                                            sets.forEach { (id, _, _) -> setTimerMap.value[id] = secPreset }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = s.secondsShort(secPreset),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = presetText
                                        )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // PER SET / REPS MODE
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sets.forEach { (setId, setNum, reps) ->
                            val currentSec = setTimerMap.value[setId] ?: globalSeconds
                            val isEditingThis = activeEditingSetId == setId

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(KumaColors.SurfaceContainer)
                                    .border(
                                        width = if (isEditingThis) 1.5.dp else 0.dp,
                                        color = if (isEditingThis) colors.accentFill else KumaColors.BorderDefault,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { activeEditingSetId = setId }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(PillShape)
                                                .background(if (isEditingThis) colors.accentFill else KumaColors.SurfaceContainerHigh),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$setNum",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isEditingThis) colors.onAccentFill else colors.textPrimary
                                                )
                                            )
                                        }
                                        Text(
                                            text = if (isTimedExercise) {
                                                "${s.setColumnHeader.lowercase().replaceFirstChar { it.uppercase() }} $setNum (${formatHoldDurationCompact(reps.coerceAtLeast(1))})"
                                            } else {
                                                s.setRepsTimerLabel(setNum, reps)
                                            },
                                            maxLines = 2,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary
                                            )
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        // -15s
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    val newSec = (currentSec - 15).coerceAtLeast(5)
                                                    val map = setTimerMap.value.toMutableMap()
                                                    map[setId] = newSec
                                                    setTimerMap.value = map
                                                    activeEditingSetId = setId
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(KumaColors.SurfaceContainerHigh),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Remove,
                                                    contentDescription = "-" + s.secondsShort(15),
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }

                                        // Seconds Pill
                                        Box(
                                            modifier = Modifier
                                                .clip(PillShape)
                                                .background(if (isEditingThis) colors.accentTint else KumaColors.SurfaceContainerHigh)
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Timer,
                                                    contentDescription = null,
                                                    tint = if (isEditingThis) colors.accentTextOnTint else colors.accentText,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = s.secondsShort(currentSec),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isEditingThis) colors.accentTextOnTint else colors.accentText
                                                    )
                                                )
                                            }
                                        }

                                        // +15s
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    val newSec = (currentSec + 15).coerceAtMost(1800)
                                                    val map = setTimerMap.value.toMutableMap()
                                                    map[setId] = newSec
                                                    setTimerMap.value = map
                                                    activeEditingSetId = setId
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(KumaColors.SurfaceContainerHigh),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = "+" + s.secondsShort(15),
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Presets bar for active editing set
                        if (activeEditingSetId.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                presets.take(6).forEach { secPreset ->
                                    val currentSec = setTimerMap.value[activeEditingSetId] ?: globalSeconds
                                    val isSelected = currentSec == secPreset
                                    Box(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                            .clickable {
                                                val map = setTimerMap.value.toMutableMap()
                                                map[activeEditingSetId] = secPreset
                                                setTimerMap.value = map
                                            }
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = s.secondsShort(secPreset),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) colors.onAccentFill else colors.textPrimary,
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
        },
        confirmButton = {
            Button(
                onClick = {
                    val clampedGlobal = globalSeconds.coerceIn(5, 1800)
                    val finalMap = if (selectedTab == 0) {
                        sets.associate { (id, _, _) -> id to clampedGlobal }
                    } else {
                        setTimerMap.value.mapValues { (_, sec) -> sec?.coerceIn(5, 1800) }
                    }
                    onConfirm(clampedGlobal, finalMap)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentFill,
                    contentColor = colors.onAccentFill
                )
            ) {
                Text(s.setTimerButton, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
            }
        }
    )
}

@Composable
fun ExerciseOptionsMenuButton(
    isSupersetGrouped: Boolean,
    showPlateCalculator: Boolean = true,
    onAddWarmupSets: () -> Unit,
    onReplaceExercise: () -> Unit,
    onOpenPlateCalculator: () -> Unit,
    onOpenCustomRestTimer: () -> Unit,
    onToggleSuperset: () -> Unit,
    onRemoveExercise: () -> Unit,
    modifier: Modifier = Modifier,
    removeLabel: String? = null
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    var showMenu by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(
            onClick = { showMenu = true },
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = s.overflowMenuDesc,
                tint = KumaColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text(s.addWarmupSetsAction, style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                    showMenu = false
                    onAddWarmupSets()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = null,
                        tint = colors.accentText
                    )
                }
            )
            DropdownMenuItem(
                text = { Text(s.replaceExerciseAction, style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                    showMenu = false
                    onReplaceExercise()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = colors.accentText
                    )
                }
            )
            if (showPlateCalculator) {
                DropdownMenuItem(
                    text = { Text(s.plateCalculatorTitle, style = MaterialTheme.typography.bodyMedium) },
                    onClick = {
                        showMenu = false
                        onOpenPlateCalculator()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = colors.info
                        )
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(s.customRestTimerTitle, style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                    showMenu = false
                    onOpenCustomRestTimer()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(24.dp)
                    )
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (isSupersetGrouped) s.supersetUngroupAction else s.supersetGroupAction,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                onClick = {
                    showMenu = false
                    onToggleSuperset()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = null,
                        tint = colors.supersetBadge
                    )
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        removeLabel ?: s.removeExerciseAction,
                        style = MaterialTheme.typography.bodyMedium.copy(color = KumaColors.ErrorRed)
                    )
                },
                onClick = {
                    showMenu = false
                    onRemoveExercise()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = KumaColors.ErrorRed
                    )
                }
            )
        }
    }
}

@Composable
fun SetTypeBadgeSelector(
    setNumber: Int,
    setType: SetType,
    restTimerSeconds: Int?,
    isCompleted: Boolean = false,
    onSetTypeChange: (SetType) -> Unit,
    onOpenRestTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    var showTypeMenu by remember { mutableStateOf(false) }

    val label = when (setType) {
        SetType.WARMUP -> s.setTypeWarmupBadge
        SetType.DROP -> s.setTypeDropBadge
        SetType.FAILURE -> s.setTypeFailureBadge
        SetType.NORMAL -> s.setTypeNormalBadge(setNumber)
    }
    val typeColor = when (setType) {
        SetType.WARMUP -> colors.setTypeWarmup
        SetType.DROP -> colors.setTypeDrop
        SetType.FAILURE -> colors.setTypeFailure
        SetType.NORMAL -> if (isCompleted) {
            if (colors.isDark) colors.accentText else colors.accentTextOnTint
        } else colors.textPrimary
    }

    Box(
        modifier = modifier
            .clickable { showTypeMenu = true },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KumaFitText(
                text = label,
                maxLines = 1,
                minFontSize = 11.sp,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = typeColor
                )
            )
            if (restTimerSeconds != null) {
                KumaFitText(
                    text = s.timerBadgeSeconds(restTimerSeconds),
                    maxLines = 1,
                    minFontSize = 7.sp,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.warning
                    )
                )
            }
        }

        DropdownMenu(
            expanded = showTypeMenu,
            onDismissRequest = { showTypeMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text(s.setTypeNormalMenuLabel(setNumber), style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                    onSetTypeChange(SetType.NORMAL)
                    showTypeMenu = false
                }
            )
            DropdownMenuItem(
                text = { Text(s.setTypeWarmupMenuLabel, style = MaterialTheme.typography.bodyMedium.copy(color = colors.setTypeWarmup)) },
                onClick = {
                    onSetTypeChange(SetType.WARMUP)
                    showTypeMenu = false
                }
            )
            DropdownMenuItem(
                text = { Text(s.setTypeDropMenuLabel, style = MaterialTheme.typography.bodyMedium.copy(color = colors.setTypeDrop)) },
                onClick = {
                    onSetTypeChange(SetType.DROP)
                    showTypeMenu = false
                }
            )
            DropdownMenuItem(
                text = { Text(s.setTypeFailureMenuLabel, style = MaterialTheme.typography.bodyMedium.copy(color = colors.setTypeFailure)) },
                onClick = {
                    onSetTypeChange(SetType.FAILURE)
                    showTypeMenu = false
                }
            )
            DropdownMenuItem(
                text = { Text(s.setRestTimerMenuLabel(setNumber), style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                    showTypeMenu = false
                    onOpenRestTimer()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(24.dp)
                    )
                }
            )
        }
    }
}

/**
 * Compact 1-vs-2 implement selector (e.g. 1 DB / 2 DB or 1 KB / 2 KB) rendered directly below
 * the KG cell only when [Exercise.allowsMultipleImplements] is true.
 */
@Composable
fun ImplementCountToggle(
    equipment: Equipment,
    selectedCount: Int,
    onSelectCount: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val isKettlebell = equipment == Equipment.KETTLEBELL
    val equipName = equipment.label(s)
    val effectiveSelected = selectedCount.coerceIn(1, 2)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(KumaColors.SurfaceContainerLowest)
            .border(1.dp, KumaColors.BorderDefault.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(1.dp),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(1, 2).forEach { count ->
            val isSelected = effectiveSelected == count
            val chipText = s.implementCountChip(count, isKettlebell)
            val a11yLabel = s.implementCountChoiceDesc(count, equipName)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isSelected) colors.accentFill.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable {
                        if (!isSelected) onSelectCount(count)
                    }
                    .padding(horizontal = 1.dp, vertical = 3.dp)
                    .semantics {
                        role = androidx.compose.ui.semantics.Role.Tab
                        selected = isSelected
                        contentDescription = a11yLabel
                    },
                contentAlignment = Alignment.Center
            ) {
                KumaFitText(
                    text = chipText,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    minFontSize = 3.sp,
                    allowTighterTracking = true,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) colors.accentText else KumaColors.TextMuted,
                        fontFeatureSettings = "tnum",
                        letterSpacing = 0.sp,
                        lineHeight = 9.5.sp
                    )
                )
            }
        }
    }
}

fun formatPreviousSetDisplay(
    previousWeightKg: Double?,
    previousReps: Int?,
    previousDurationSeconds: Int?,
    previousImplementCount: Int?,
    currentImplementCount: Int,
    exercise: Exercise,
    weightUnit: WeightUnit,
    language: AppLanguage,
    strings: AppStrings,
    emptyFallback: String = "-"
): String {
    val base = if (exercise.isIsometricTimed()) {
        val dur = previousDurationSeconds?.takeIf { it > 0 } ?: return emptyFallback
        val durLabel = formatHoldDurationCompact(dur)
        val w = previousWeightKg?.takeIf { it > 0.0 }
        if (w != null) {
            val prevDisp = NumberFormatUtils.formatDecimal(
                UnitConverters.toDisplayWeight(w, weightUnit),
                language,
                decimals = 2,
                trimTrailingZeros = true
            )
            "$prevDisp × $durLabel"
        } else durLabel
    } else {
        val reps = previousReps?.takeIf { it > 0 } ?: return emptyFallback
        val w = previousWeightKg?.takeIf { it > 0.0 }
        if (w != null) {
            val prevDisp = NumberFormatUtils.formatDecimal(
                UnitConverters.toDisplayWeight(w, weightUnit),
                language,
                decimals = 2,
                trimTrailingZeros = true
            )
            "$prevDisp × $reps"
        } else "$reps"
    }

    val prevImpl = previousImplementCount?.takeIf { it in 1..2 }
    val showImplTag = exercise.allowsMultipleImplements &&
        prevImpl != null &&
        (previousWeightKg ?: 0.0) > 0.0 &&
        (prevImpl != currentImplementCount || prevImpl != exercise.defaultImplementCount())
    return if (showImplTag) {
        val chip = strings.implementCountChip(prevImpl, exercise.equipment == Equipment.KETTLEBELL)
        "$base\n($chip)"
    } else {
        base
    }
}

fun formatDerivedTotalLoadCaption(
    equipment: Equipment,
    perImplementWeightKg: Double,
    implementCount: Int,
    weightUnit: WeightUnit,
    language: AppLanguage,
    strings: AppStrings
): String? {
    val effectiveCount = VolumeCalculator.effectiveImplementCount(equipment, implementCount)
    if (!equipment.allowsMultipleImplements || effectiveCount <= 1) return null
    if (!perImplementWeightKg.isFinite() || perImplementWeightKg <= 0.0) return null
    val totalKg = VolumeCalculator.effectiveSetLoadKg(
        equipment = equipment,
        setWeightKg = perImplementWeightKg,
        implementCount = effectiveCount
    )
    val displayTotal = UnitConverters.toDisplayWeight(totalKg, weightUnit)
    val rawFormatted = NumberFormatUtils.formatDecimal(
        value = displayTotal,
        language = language,
        decimals = 2,
        trimTrailingZeros = true
    )
    val cleanNumber = if (rawFormatted.contains('.') || rawFormatted.contains(',')) {
        rawFormatted.trimEnd('0').trimEnd('.', ',')
    } else rawFormatted
    val unitLabel = if (weightUnit == WeightUnit.LB) strings.unitLb else strings.unitKg
    return strings.totalLoadCaption("$cleanNumber $unitLabel")
}
