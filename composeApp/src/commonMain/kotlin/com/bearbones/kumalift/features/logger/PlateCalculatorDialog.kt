package com.bearbones.kumalift.features.logger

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.EquipmentSettings
import com.bearbones.kumalift.domain.model.GymEquipmentProfile
import com.bearbones.kumalift.domain.model.PlateCalculator
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.features.settings.GymProfilePickerDialog
import com.bearbones.kumalift.features.settings.localizedDisplayName
import com.bearbones.kumalift.features.settings.localizedTitle
import com.bearbones.kumalift.features.settings.plateTokenColor
import kotlinx.coroutines.delay
import kotlin.math.abs

private fun formatWeightDisplay(weight: Double, language: AppLanguage): String =
    NumberFormatUtils.formatDecimal(weight, language, 3, trimTrailingZeros = true)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlateCalculatorDialog(
    initialWeightKg: Double,
    unit: WeightUnit = WeightUnit.KG,
    language: AppLanguage = AppLanguage.SYSTEM,
    equipmentContext: Equipment? = null,
    initialImplementCount: Int? = null,
    equipmentSettings: EquipmentSettings = EquipmentSettings(),
    onSelectProfile: ((String) -> Unit)? = null,
    onOpenEquipmentSettings: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current

    val isLb = unit == WeightUnit.LB
    val unitLabel = if (isLb) s.unitLb else s.unitKg

    val profiles = remember(equipmentSettings) { equipmentSettings.resolvedProfiles() }
    val activeProfile = remember(equipmentSettings) { equipmentSettings.effectiveActiveProfile() }
    val implementOptions = remember(activeProfile, unit) { activeProfile.calculatorImplements(unit) }

    val preferredBarId = remember(activeProfile, implementOptions, equipmentContext) {
        if (equipmentContext == Equipment.DUMBBELL && activeProfile.hasLoadableDumbbell) {
            GymEquipmentProfile.LOADABLE_DUMBBELL_BAR_ID
        } else {
            implementOptions.firstOrNull { it.id == activeProfile.defaultBarId }?.id
                ?: implementOptions.first().id
        }
    }

    var selectedBarId by remember(preferredBarId) { mutableStateOf(preferredBarId) }
    LaunchedEffect(activeProfile.id, implementOptions) {
        if (implementOptions.none { it.id == selectedBarId }) {
            selectedBarId = preferredBarId
        } else if (equipmentContext == Equipment.DUMBBELL && activeProfile.hasLoadableDumbbell) {
            selectedBarId = GymEquipmentProfile.LOADABLE_DUMBBELL_BAR_ID
        }
    }
    val activeBar = remember(implementOptions, selectedBarId) {
        implementOptions.firstOrNull { it.id == selectedBarId } ?: implementOptions.first()
    }
    val isDbSelected = activeBar.id == GymEquipmentProfile.LOADABLE_DUMBBELL_BAR_ID
    var selectedDbStickIndex by remember(activeProfile.id, unit) { mutableStateOf(0) }
    val hasSecondStick = isDbSelected && activeProfile.dumbbellCount.coerceIn(1, 2) == 2 && activeProfile.hasDistinctSecondHandle(unit)
    val activeBarWeight = remember(activeBar, activeProfile, unit, isDbSelected, hasSecondStick, selectedDbStickIndex) {
        if (isDbSelected) {
            activeProfile.effectiveHandleWeight(unit, if (hasSecondStick) selectedDbStickIndex else 0)
        } else {
            activeBar.displayWeight(unit)
        }
    }

    var selectedDbMode by remember(activeProfile.id, initialImplementCount) {
        mutableStateOf(
            (initialImplementCount ?: activeProfile.dumbbellCount)
                .coerceIn(1, activeProfile.dumbbellCount.coerceIn(1, 2))
        )
    }
    val effectiveHandles = if (isDbSelected) selectedDbMode else 1

    val stepIncrement = when {
        isDbSelected -> if (isLb) 2.5 else 1.0
        isLb -> 5.0
        else -> 2.5
    }
    val maxTargetWeight = if (isLb) 4400.0 else 2000.0
    val defaultTarget = when {
        isDbSelected -> if (isLb) 25.0 else 12.0
        isLb -> 135.0
        else -> 60.0
    }

    var targetWeight by remember(unit, initialWeightKg) {
        mutableStateOf(
            if (initialWeightKg > 0.0) {
                UnitConverters.toDisplayWeight(initialWeightKg, unit).coerceIn(activeBarWeight, maxTargetWeight)
            } else {
                defaultTarget.coerceAtLeast(activeBarWeight)
            }
        )
    }
    LaunchedEffect(activeProfile.id, activeBar.id, activeBarWeight) {
        targetWeight = when {
            isDbSelected && targetWeight > (if (isLb) 180.0 else 80.0) && initialWeightKg <= 0.0 ->
                defaultTarget.coerceAtLeast(activeBarWeight)
            !isDbSelected && targetWeight < activeBarWeight ->
                activeBarWeight
            else -> targetWeight.coerceIn(activeBarWeight, maxTargetWeight)
        }
    }

    var isUnloadedReplay by remember { mutableStateOf(false) }
    var showProfilePicker by remember { mutableStateOf(false) }
    var isCustomPlateMode by remember(activeProfile.id, unit) { mutableStateOf(false) }
    var selectedSideIndex by remember { mutableStateOf(0) }
    var customLeftPlates by remember(activeProfile.id, unit) { mutableStateOf<List<Double>>(emptyList()) }
    var customRightPlates by remember(activeProfile.id, unit) { mutableStateOf<List<Double>>(emptyList()) }

    val plateInventory = remember(activeProfile, unit, isDbSelected) {
        activeProfile.platesForEquipment(unit, isDumbbell = isDbSelected)
    }

    val calcResult = remember(targetWeight, activeBarWeight, plateInventory, effectiveHandles) {
        PlateCalculator.calculateWithInventory(
            targetWeight = targetWeight,
            barWeight = activeBarWeight,
            plateInventory = plateInventory,
            setsOfHandles = effectiveHandles
        )
    }

    val effectiveMaxTargetWeight = (calcResult.maxAchievableWeightKg ?: maxTargetWeight).coerceAtLeast(activeBarWeight)
    LaunchedEffect(effectiveMaxTargetWeight) {
        if (targetWeight > effectiveMaxTargetWeight) {
            targetWeight = effectiveMaxTargetWeight
        }
    }

    LaunchedEffect(isUnloadedReplay) {
        if (isUnloadedReplay) {
            val totalPlatesPerSide = calcResult.platesPerSide.sumOf { it.countPerSide }.coerceAtMost(20)
            val unmountWaitMs = (25L + totalPlatesPerSide * 42L + 230L).coerceAtLeast(540L)
            delay(unmountWaitMs)
            isUnloadedReplay = false
        }
    }

    val customTotalWeight = activeBarWeight + customLeftPlates.sum() + customRightPlates.sum()
    val effectiveSaveWeight = if (isCustomPlateMode) customTotalWeight else calcResult.totalCalculatedWeightKg

    val customLeftVisualPlates = remember(customLeftPlates) {
        customLeftPlates.groupingBy { (it * 1000.0).toInt() }
            .eachCount()
            .entries
            .sortedByDescending { it.key }
            .map { (scaled, cnt) ->
                com.bearbones.kumalift.domain.model.PlateCount(
                    weightKg = scaled / 1000.0,
                    countPerSide = cnt
                )
            }
    }
    val customRightVisualPlates = remember(customRightPlates) {
        customRightPlates.groupingBy { (it * 1000.0).toInt() }
            .eachCount()
            .entries
            .sortedByDescending { it.key }
            .map { (scaled, cnt) ->
                com.bearbones.kumalift.domain.model.PlateCount(
                    weightKg = scaled / 1000.0,
                    countPerSide = cnt
                )
            }
    }

    val visualPlates = remember(calcResult.platesPerSide, isUnloadedReplay, isCustomPlateMode, customLeftVisualPlates) {
        if (isUnloadedReplay) emptyList()
        else if (isCustomPlateMode) customLeftVisualPlates
        else calcResult.platesPerSide
    }

    val quickWeights = remember(isDbSelected, isLb, activeBarWeight) {
        val raw = when {
            isDbSelected && isLb -> listOf(15.0, 25.0, 35.0, 45.0, 55.0)
            isDbSelected -> listOf(7.0, 12.0, 17.0, 22.0, 27.0)
            isLb -> listOf(95.0, 135.0, 185.0, 225.0, 315.0)
            else -> listOf(55.0, 70.0, 95.0, 110.0, 140.0)
        }
        raw.filter { it >= activeBarWeight }
    }

    if (showProfilePicker && onSelectProfile != null) {
        GymProfilePickerDialog(
            profiles = profiles,
            activeProfileId = activeProfile.id,
            onSelectProfile = onSelectProfile,
            onOpenSettings = onOpenEquipmentSettings,
            onDismiss = { showProfilePicker = false }
        )
    }

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = s.plateCalculatorTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )

                if (onSelectProfile != null) {
                    Row(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(colors.surfaceVariant)
                            .clickable { showProfilePicker = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = activeProfile.localizedDisplayName(s),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(false to s.autoModeLabel, true to s.customModeLabel).forEach { (mode, label) ->
                        val isSel = isCustomPlateMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) colors.surfaceVariant else Color.Transparent)
                                .clickable {
                                    isUnloadedReplay = false
                                    isCustomPlateMode = mode
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) colors.accentText else colors.textSecondary
                                )
                            )
                        }
                    }
                }

                if (!isCustomPlateMode) {
                // Clean Target Weight Control + Flat Preset Pills
                KumaCard(
                    backgroundColor = KumaColors.SurfaceContainer,
                    borderColor = Color.Transparent,
                    cornerRadius = 16.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceVariant)
                                    .clickable(enabled = targetWeight > activeBarWeight) {
                                        isUnloadedReplay = false
                                        targetWeight = (targetWeight - stepIncrement).coerceAtLeast(activeBarWeight)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "-${formatWeightDisplay(stepIncrement, language)}",
                                    tint = if (targetWeight > activeBarWeight) colors.textPrimary else colors.textSubtle,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(horizontal = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                KumaFitText(
                                    text = "${formatWeightDisplay(targetWeight, language)} $unitLabel",
                                    maxLines = 1,
                                    minFontSize = 16.sp,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.accentText,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                                KumaAnimatedVisibility(visible = !calcResult.isExactMatch) {
                                    val formattedTotal = "${formatWeightDisplay(calcResult.totalCalculatedWeightKg, language)} $unitLabel"
                                    val mismatchText = if (calcResult.isCappedByStock) {
                                        s.maxAchievableLabel(formattedTotal)
                                    } else {
                                        s.nearestLoadableLabel(formattedTotal)
                                    }
                                    Text(
                                        text = mismatchText,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.warning
                                        )
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceVariant)
                                    .clickable(enabled = targetWeight < effectiveMaxTargetWeight) {
                                        isUnloadedReplay = false
                                        targetWeight = (targetWeight + stepIncrement).coerceAtMost(effectiveMaxTargetWeight)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "+${formatWeightDisplay(stepIncrement, language)}",
                                    tint = if (targetWeight < effectiveMaxTargetWeight) colors.textPrimary else colors.textSubtle,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (quickWeights.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                quickWeights.forEach { preset ->
                                    val isSelected = abs(targetWeight - preset) < 0.01
                                    val (interaction, pressScale) = rememberKumaPressScale(targetScale = 0.93f)
                                    val bg by animateColorAsState(
                                        targetValue = if (isSelected) colors.accentFill else colors.surfaceVariant,
                                        animationSpec = KumaMotion.colorSpec(reducedMotion)
                                    )
                                    val fg by animateColorAsState(
                                        targetValue = if (isSelected) colors.onAccentFill else colors.textSecondary,
                                        animationSpec = KumaMotion.colorSpec(reducedMotion)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .kumaScale(pressScale)
                                            .clip(PillShape)
                                            .background(bg)
                                            .clickable(
                                                interactionSource = interaction,
                                                indication = LocalIndication.current
                                            ) {
                                                isUnloadedReplay = false
                                                targetWeight = preset.coerceAtMost(effectiveMaxTargetWeight)
                                            }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        KumaFitText(
                                            text = formatWeightDisplay(preset, language),
                                            maxLines = 1,
                                            minFontSize = 9.sp,
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = fg,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                } else {
                    KumaCard(
                        backgroundColor = KumaColors.SurfaceContainer,
                        borderColor = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatWeightDisplay(customTotalWeight, language)} $unitLabel",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colors.accentText,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface)
                                        .padding(2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    listOf(0 to s.leftSideLabel, 1 to s.rightSideLabel).forEach { (idx, label) ->
                                        val isSel = selectedSideIndex == idx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) colors.surfaceVariant else Color.Transparent)
                                                .clickable { selectedSideIndex = idx }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSel) colors.accentText else colors.textSecondary
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            val activeSidePlates = if (selectedSideIndex == 0) customLeftPlates else customRightPlates
                            if (activeSidePlates.isEmpty()) {
                                Text(
                                    text = s.tapPlateToAddHint,
                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.textSubtle)
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeSidePlates.forEachIndexed { pIdx, w ->
                                        Row(
                                            modifier = Modifier
                                                .clip(PillShape)
                                                .background(colors.accentTint)
                                                .clickable {
                                                    if (selectedSideIndex == 0) {
                                                        customLeftPlates = customLeftPlates.toMutableList().apply { removeAt(pIdx) }
                                                    } else {
                                                        customRightPlates = customRightPlates.toMutableList().apply { removeAt(pIdx) }
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${formatWeightDisplay(w, language)} $unitLabel ×",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.accentTextOnTint,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                plateInventory.filter { it.enabled && (it.maxPairs == null || it.maxPairs > 0) }.forEach { plateItem ->
                                    val totalPieces = if (plateItem.maxPairs == null) Int.MAX_VALUE else plateItem.maxPairs
                                    val usedOnLeft = customLeftPlates.count { abs(it - plateItem.weight) < 0.0001 }
                                    val usedOnRight = customRightPlates.count { abs(it - plateItem.weight) < 0.0001 }
                                    val usedTotal = usedOnLeft + usedOnRight
                                    val usedOnActive = if (selectedSideIndex == 0) usedOnLeft else usedOnRight
                                    val remaining = (totalPieces - usedTotal).coerceAtLeast(0)
                                    val isSelectedOnActive = usedOnActive > 0
                                    val canTap = remaining > 0 || isSelectedOnActive
                                    Box(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .background(if (isSelectedOnActive) colors.accentTint else colors.surfaceVariant)
                                            .clickable(enabled = canTap) {
                                                if (isSelectedOnActive && (totalPieces == 1 || remaining == 0)) {
                                                    if (selectedSideIndex == 0) {
                                                        val idx = customLeftPlates.indexOfLast { abs(it - plateItem.weight) < 0.0001 }
                                                        if (idx >= 0) customLeftPlates = customLeftPlates.toMutableList().apply { removeAt(idx) }
                                                    } else {
                                                        val idx = customRightPlates.indexOfLast { abs(it - plateItem.weight) < 0.0001 }
                                                        if (idx >= 0) customRightPlates = customRightPlates.toMutableList().apply { removeAt(idx) }
                                                    }
                                                } else if (remaining > 0) {
                                                    if (selectedSideIndex == 0) {
                                                        customLeftPlates = customLeftPlates + plateItem.weight
                                                    } else {
                                                        customRightPlates = customRightPlates + plateItem.weight
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        val countSuffix = if (usedOnActive > 1) " ×$usedOnActive" else ""
                                        Text(
                                            text = "${formatWeightDisplay(plateItem.weight, language)} $unitLabel$countSuffix",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelectedOnActive) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelectedOnActive) colors.accentTextOnTint else if (canTap) colors.textSecondary else colors.textSubtle,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Flat Bar / Implement Chips + 1 DB / 2 DB mode
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        implementOptions.forEach { bar ->
                            val isSelected = bar.id == activeBar.id
                            val (barInteraction, barScale) = rememberKumaPressScale(targetScale = 0.95f)
                            val barBg by animateColorAsState(
                                targetValue = if (isSelected) colors.accentFill else colors.surface,
                                animationSpec = KumaMotion.colorSpec(reducedMotion)
                            )
                            val barFg by animateColorAsState(
                                targetValue = if (isSelected) colors.onAccentFill else colors.textSecondary,
                                animationSpec = KumaMotion.colorSpec(reducedMotion)
                            )
                            val barWText = formatWeightDisplay(bar.displayWeight(unit), language)
                            Box(
                                modifier = Modifier
                                    .kumaScale(barScale)
                                    .clip(PillShape)
                                    .background(barBg)
                                    .clickable(
                                        interactionSource = barInteraction,
                                        indication = LocalIndication.current
                                    ) {
                                        isUnloadedReplay = false
                                        selectedBarId = bar.id
                                        val nextBarW = bar.displayWeight(unit)
                                        val heavyCutoff = if (isLb) 105.0 else 48.0
                                        val minBarCutoff = if (isLb) 50.0 else 22.0
                                        if (bar.id == GymEquipmentProfile.LOADABLE_DUMBBELL_BAR_ID && targetWeight > heavyCutoff) {
                                            targetWeight = (if (isLb) 25.0 else 12.0).coerceAtLeast(nextBarW)
                                        } else if (bar.id != GymEquipmentProfile.LOADABLE_DUMBBELL_BAR_ID && targetWeight < minBarCutoff) {
                                            targetWeight = (if (isLb) 135.0 else 70.0).coerceAtLeast(nextBarW)
                                        } else if (targetWeight < nextBarW) {
                                            targetWeight = nextBarW
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val barTitle = bar.localizedTitle(s)
                                val barWeightText = "$barWText $unitLabel"
                                val barChipText = if (barTitle.equals(barWeightText, ignoreCase = true)) {
                                    "${s.customChipLabel} · $barWeightText"
                                } else {
                                    "$barTitle · $barWeightText"
                                }
                                Text(
                                    text = barChipText,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = barFg
                                    )
                                )
                            }
                        }
                    }

                    if (isDbSelected) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface)
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                listOf(1, 2).forEach { cnt ->
                                    val isSel = selectedDbMode == cnt
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) colors.surfaceVariant else Color.Transparent)
                                            .clickable {
                                                isUnloadedReplay = false
                                                selectedDbMode = cnt
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = s.implementCountChip(cnt, isKettlebell = false),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) colors.accentText else colors.textSecondary
                                            )
                                        )
                                    }
                                }
                            }

                            if (hasSecondStick) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface)
                                        .padding(2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    listOf(0, 1).forEach { stickIdx ->
                                        val isSel = selectedDbStickIndex == stickIdx
                                        val stickW = activeProfile.effectiveHandleWeight(unit, stickIdx)
                                        val stickText = "${NumberFormatUtils.formatDecimal(stickW, language, 3, trimTrailingZeros = true)} $unitLabel"
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) colors.surfaceVariant else Color.Transparent)
                                                .clickable {
                                                    isUnloadedReplay = false
                                                    selectedDbStickIndex = stickIdx
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = s.dumbbellStickChip(stickIdx + 1, stickText),
                                                maxLines = 1,
                                                softWrap = false,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSel) colors.accentText else colors.textSecondary
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Animated Barbell / EZ Bar / Loadable Dumbbell Canvas Stage
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.plateTrack)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatWeightDisplay(if (isUnloadedReplay) 0.0 else calcResult.weightPerSideKg, language)} $unitLabel ${s.perSideSuffix}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.textSecondary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        val loadedStr = formatWeightDisplay(
                            if (isUnloadedReplay) activeBarWeight else calcResult.totalCalculatedWeightKg,
                            language
                        )
                        val multSuffix = if (isDbSelected && selectedDbMode == 2) " ×2" else ""
                        Text(
                            text = "$loadedStr $unitLabel$multSuffix",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BarbellVisualizerCanvas(
                            activeBar = activeBar,
                            platesPerSide = visualPlates,
                            isLb = isLb,
                            rightPlatesPerSide = if (isCustomPlateMode && !isUnloadedReplay) customRightVisualPlates else null
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val inlineSummary = if (calcResult.platesPerSide.isEmpty()) {
                            s.bareBarbellLabel
                        } else {
                            calcResult.platesPerSide.joinToString(" · ") {
                                "${it.countPerSide}×${formatWeightDisplay(it.weightKg, language)} $unitLabel"
                            }
                        }
                        Text(
                            text = inlineSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.textSecondary,
                                fontFeatureSettings = "tnum"
                            )
                        )

                        if (!reducedMotion && calcResult.platesPerSide.isNotEmpty()) {
                            Text(
                                text = if (isUnloadedReplay) s.remountingStatusAction else s.unmountMountReplayAction,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentText
                                ),
                                modifier = Modifier
                                    .clip(PillShape)
                                    .clickable {
                                        if (!isUnloadedReplay) isUnloadedReplay = true
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Clean Hairline Plate Breakdown
                if (calcResult.platesPerSide.isNotEmpty()) {
                    KumaCard(
                        backgroundColor = colors.surface,
                        borderColor = Color.Transparent,
                        cornerRadius = 14.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            calcResult.platesPerSide.forEachIndexed { idx, item ->
                                if (idx > 0) HairlineDivider()
                                val dotColor = plateTokenColor(item.weightKg, isLb, colors)
                                val pairsUsed = item.countPerSide * effectiveHandles
                                val stockLabel = item.maxPairsStock?.let { maxP ->
                                    s.stockPairsUsage(pairsUsed, maxP)
                                } ?: s.stockUnlimitedLabel
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                                .border(0.8.dp, colors.borderStrong.copy(alpha = 0.6f), CircleShape)
                                        )
                                        Text(
                                            text = "${formatWeightDisplay(item.weightKg, language)} $unitLabel",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                        Text(
                                            text = stockLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.textSecondary
                                            )
                                        )
                                    }
                                    Text(
                                        text = s.countPerSideFormat(item.countPerSide),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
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
                    onConfirm(UnitConverters.toStorageWeightKg(effectiveSaveWeight, unit))
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentFill,
                    contentColor = colors.onAccentFill
                ),
                shape = PillShape
            ) {
                Text(
                    text = "${s.save} (${formatWeightDisplay(effectiveSaveWeight, language)} $unitLabel)",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = s.cancel,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge.copy(color = KumaColors.TextMuted)
                )
            }
        }
    )
}

