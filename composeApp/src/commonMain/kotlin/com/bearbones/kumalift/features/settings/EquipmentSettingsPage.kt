package com.bearbones.kumalift.features.settings

import androidx.compose.foundation.LocalIndication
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.key
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaPageTopBar
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.SectionLabel
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.util.IdGenerator
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.BarEquipment
import com.bearbones.kumalift.domain.model.DumbbellStyle
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.GymEquipmentProfile
import com.bearbones.kumalift.domain.model.PlateItem
import com.bearbones.kumalift.domain.model.WeightUnit
import kotlin.math.abs

fun GymEquipmentProfile.localizedDisplayName(s: AppStrings): String =
    if (id == GymEquipmentProfile.DEFAULT_PROFILE_ID && name == GymEquipmentProfile.DEFAULT_PROFILE_NAME) {
        s.templateCommercialName
    } else {
        name
    }

fun GymEquipmentProfile.summaryLine(s: AppStrings): String {
    val count = availableEquipment.size
    return if (hasDumbbell) {
        s.gymEquipmentSummaryWithDb(count, dumbbellCount.coerceIn(1, 2))
    } else {
        s.gymEquipmentSummaryNoDb(count)
    }
}

fun BarEquipment.localizedTitle(s: AppStrings): String =
    if (id == GymEquipmentProfile.LOADABLE_DUMBBELL_BAR_ID) s.loadableDumbbellHandleName else name

fun plateTokenColor(weight: Double, isLb: Boolean, colors: KumaColors): Color =
    if (isLb) {
        when {
            abs(weight - 45.0) < 0.05 -> colors.plateBlue
            abs(weight - 35.0) < 0.05 -> colors.plateYellow
            abs(weight - 25.0) < 0.05 -> colors.plateGreen
            abs(weight - 10.0) < 0.05 -> colors.plateWhite
            abs(weight - 5.0) < 0.05 -> colors.plateBlack
            else -> colors.plateGray
        }
    } else {
        when {
            abs(weight - 25.0) < 0.05 -> colors.plateRed
            abs(weight - 20.0) < 0.05 -> colors.plateBlue
            abs(weight - 15.0) < 0.05 -> colors.plateYellow
            abs(weight - 10.0) < 0.05 -> colors.plateGreen
            abs(weight - 5.0) < 0.05 -> colors.plateWhite
            abs(weight - 2.5) < 0.05 -> colors.plateBlack
            else -> colors.plateGray
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EquipmentSettingsPage(
    settingsRepository: SettingsRepository,
    onNavigateBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val unit = settings.units.weightUnit
    val isLb = unit == WeightUnit.LB
    val language = settings.appearance.language
    val unitLabel = if (isLb) s.unitLb else s.unitKg

    val profiles = remember(settings.equipment) { settings.equipment.resolvedProfiles() }
    val activeProfile = remember(settings.equipment) { settings.equipment.effectiveActiveProfile() }

    var showAddProfileDialog by remember { mutableStateOf(false) }
    var renamingProfile by remember { mutableStateOf<GymEquipmentProfile?>(null) }
    var customWeightTarget by remember { mutableStateOf<CustomEquipmentWeightTarget?>(null) }

    if (showAddProfileDialog) {
        AddEquipmentProfileDialog(
            onCreateProfile = { created ->
                settingsRepository.addAndActivateEquipmentProfile(created)
                showAddProfileDialog = false
            },
            onDismiss = { showAddProfileDialog = false }
        )
    }

    customWeightTarget?.let { target ->
        CustomEquipmentWeightDialog(
            target = target,
            unitLabel = unitLabel,
            language = language,
            onDismiss = { customWeightTarget = null },
            onConfirm = { weight, customName, initialPairs ->
                when (target) {
                    is CustomEquipmentWeightTarget.Handle -> {
                        val bounded = if (isLb) weight.coerceIn(0.1, 65.0) else weight.coerceIn(0.05, 30.0)
                        settingsRepository.updateActiveEquipmentProfile { p ->
                            if (target.isSecondHandle) {
                                if (isLb) p.copy(dumbbellHandle2Lb = bounded) else p.copy(dumbbellHandle2Kg = bounded)
                            } else {
                                if (isLb) p.copy(dumbbellHandleLb = bounded) else p.copy(dumbbellHandleKg = bounded)
                            }
                        }
                    }

                    CustomEquipmentWeightTarget.Bar -> {
                        val wKg = if (isLb) UnitConverters.toStorageWeightKg(weight, WeightUnit.LB) else weight
                        val wFormatted = NumberFormatUtils.formatDecimal(weight, language, 3, trimTrailingZeros = true)
                        val barName = customName.trim().ifBlank { "$wFormatted $unitLabel" }
                        val newBar = BarEquipment(
                            id = IdGenerator.nextId("bar"),
                            name = barName,
                            weightKg = wKg.coerceIn(0.5, 200.0),
                            weightLb = if (isLb) weight.coerceIn(1.0, 440.0) else null
                        )
                        settingsRepository.updateActiveEquipmentProfile { p ->
                            p.copy(
                                bars = p.bars + newBar,
                                defaultBarId = newBar.id
                            )
                        }
                    }

                    is CustomEquipmentWeightTarget.Plate -> {
                        val bounded = if (isLb) weight.coerceIn(0.1, 220.0) else weight.coerceIn(0.05, 100.0)
                        settingsRepository.updateActiveEquipmentProfile { p ->
                            val existing = p.platesForEquipment(unit, isDumbbell = target.isDumbbell)
                            val updatedList = if (existing.any { abs(it.weight - bounded) < 0.0005 }) {
                                existing.map { item ->
                                    if (abs(item.weight - bounded) < 0.0005) {
                                        item.copy(enabled = true, maxPairs = initialPairs)
                                    } else item
                                }
                            } else {
                                (existing + PlateItem(weight = bounded, enabled = true, maxPairs = initialPairs))
                                    .sortedByDescending { it.weight }
                            }
                            withUnitPlatesUpdated(p, unit, isDumbbell = target.isDumbbell, updatedList = updatedList)
                        }
                    }

                    CustomEquipmentWeightTarget.Band -> {
                        val weightKg = UnitConverters.toStorageWeightKg(weight, unit).coerceIn(0.5, 150.0)
                        settingsRepository.updateActiveEquipmentProfile { p ->
                            val updated = (p.resistanceBandsKg + weightKg)
                                .distinctBy { (it * 100.0).toInt() }
                                .sorted()
                            p.copy(resistanceBandsKg = updated)
                        }
                    }
                }
                customWeightTarget = null
            }
        )
    }

    renamingProfile?.let { target ->
        RenameEquipmentProfileDialog(
            initialName = target.localizedDisplayName(s),
            onConfirm = { newName ->
                settingsRepository.renameEquipmentProfile(target.id, newName)
                renamingProfile = null
            },
            onDismiss = { renamingProfile = null }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            KumaPageTopBar(
                title = s.gymEquipmentSettingsRow,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack,
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(PillShape)
                            .clickable(role = Role.Button) { showAddProfileDialog = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = s.addProfileAction,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentText
                            )
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = KumaTheme.metrics.screenHorizontalPadding),
                contentPadding = PaddingValues(bottom = rememberKumaBottomScrollClearance(24.dp)),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(2.dp)) }

                // 1. Grouped Profile Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel(text = s.equipmentProfilesSection, color = colors.accentText, modifier = Modifier.padding(horizontal = 4.dp))
                        KumaCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                profiles.forEachIndexed { idx, profile ->
                                    if (idx > 0) SettingsDivider()
                                    ProfileListRow(
                                        profile = profile,
                                        isActive = profile.id == activeProfile.id,
                                        canDelete = profiles.size > 1,
                                        strings = s,
                                        onSelect = { settingsRepository.selectEquipmentProfile(profile.id) },
                                        onRename = { renamingProfile = profile },
                                        onDelete = { settingsRepository.deleteEquipmentProfile(profile.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Available Equipment Chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel(text = s.availableEquipmentSection, color = colors.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
                        KumaCard(modifier = Modifier.fillMaxWidth()) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Equipment.entries.forEach { eq ->
                                    val isSelected = eq in activeProfile.availableEquipment
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .clip(PillShape)
                                            .background(if (isSelected) colors.accentTint else colors.surfaceVariant)
                                            .clickable {
                                                settingsRepository.updateActiveEquipmentProfile { p ->
                                                    val next = if (eq in p.availableEquipment) {
                                                        if (p.availableEquipment.size > 1) p.availableEquipment - eq else p.availableEquipment
                                                    } else {
                                                        p.availableEquipment + eq
                                                    }
                                                    p.copy(availableEquipment = next)
                                                }
                                            }
                                            .semantics {
                                                role = Role.Checkbox
                                                selected = isSelected
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = eq.label(s),
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colors.accentTextOnTint else colors.textSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Dumbbell & Kettlebell Rules
                if (activeProfile.hasDumbbell || activeProfile.hasKettlebell) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionLabel(text = s.dumbbellKettlebellSection, color = colors.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
                            KumaCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    var addedRow = false
                                    if (activeProfile.hasDumbbell) {
                                        addedRow = true
                                        SegmentedSettingRow(
                                            label = s.dumbbellStyleLabel,
                                            options = listOf(
                                                DumbbellStyle.FIXED to s.dumbbellStyleFixed,
                                                DumbbellStyle.LOADABLE to s.dumbbellStyleLoadable,
                                                DumbbellStyle.BOTH to s.dumbbellStyleBoth
                                            ),
                                            selectedValue = activeProfile.dumbbellStyle,
                                            onSelect = { style ->
                                                settingsRepository.updateActiveEquipmentProfile { it.copy(dumbbellStyle = style) }
                                            }
                                        )
                                        SettingsDivider()
                                        SegmentedSettingRow(
                                            label = s.dumbbellCountLabel,
                                            options = listOf(
                                                1 to s.implementCountChip(1, isKettlebell = false),
                                                2 to s.implementCountChip(2, isKettlebell = false)
                                            ),
                                            selectedValue = activeProfile.dumbbellCount.coerceIn(1, 2),
                                            onSelect = { cnt ->
                                                settingsRepository.updateActiveEquipmentProfile { it.copy(dumbbellCount = cnt) }
                                            }
                                        )
                                        if (activeProfile.hasLoadableDumbbell) {
                                            SettingsDivider()
                                            val handlePresets = if (isLb) listOf(2.5, 5.0, 7.5, 10.0) else listOf(1.5, 2.0, 2.5, 5.0)
                                            val currentHandle = activeProfile.handleWeight(unit)
                                            val hasCustomHandle = handlePresets.none { abs(it - currentHandle) < 0.0005 }
                                            val handleChoices = if (hasCustomHandle) handlePresets + currentHandle else handlePresets
                                            SegmentedSettingRow(
                                                label = s.dumbbellHandleWeightLabel,
                                                options = handleChoices.map { w ->
                                                    w to NumberFormatUtils.formatDecimal(w, language, 3, trimTrailingZeros = true)
                                                } + (-1.0 to s.customChipLabel),
                                                selectedValue = handleChoices.firstOrNull { abs(it - currentHandle) < 0.0005 } ?: currentHandle,
                                                onSelect = { chosen ->
                                                    if (chosen < 0.0) {
                                                        customWeightTarget = CustomEquipmentWeightTarget.Handle(currentHandle, isSecondHandle = false)
                                                    } else {
                                                        settingsRepository.updateActiveEquipmentProfile { p ->
                                                            if (isLb) p.copy(dumbbellHandleLb = chosen) else p.copy(dumbbellHandleKg = chosen)
                                                        }
                                                    }
                                                }
                                            )
                                            if (activeProfile.dumbbellCount.coerceIn(1, 2) == 2) {
                                                SettingsDivider()
                                                val secondHandle = activeProfile.secondaryHandleWeight(unit)
                                                val secondOptions = buildList<Pair<Double, String>> {
                                                    add(-2.0 to s.sameHandleLabel)
                                                    if (secondHandle != null && abs(secondHandle - currentHandle) >= 0.0005) {
                                                        add(secondHandle to NumberFormatUtils.formatDecimal(secondHandle, language, 3, trimTrailingZeros = true))
                                                    }
                                                    add(-1.0 to s.customChipLabel)
                                                }
                                                SegmentedSettingRow(
                                                    label = s.secondHandleWeightLabel,
                                                    options = secondOptions,
                                                    selectedValue = if (secondHandle != null && abs(secondHandle - currentHandle) >= 0.0005) secondHandle else -2.0,
                                                    onSelect = { chosen ->
                                                        when {
                                                            chosen == -2.0 -> {
                                                                settingsRepository.updateActiveEquipmentProfile { p ->
                                                                    if (isLb) p.copy(dumbbellHandle2Lb = null) else p.copy(dumbbellHandle2Kg = null)
                                                                }
                                                            }
                                                            chosen < 0.0 -> {
                                                                customWeightTarget = CustomEquipmentWeightTarget.Handle(
                                                                    currentWeight = secondHandle ?: currentHandle,
                                                                    isSecondHandle = true
                                                                )
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    if (activeProfile.hasKettlebell) {
                                        if (addedRow) SettingsDivider()
                                        SegmentedSettingRow(
                                            label = s.kettlebellCountLabel,
                                            options = listOf(
                                                1 to s.implementCountChip(1, isKettlebell = true),
                                                2 to s.implementCountChip(2, isKettlebell = true)
                                            ),
                                            selectedValue = activeProfile.kettlebellCount.coerceIn(1, 2),
                                            onSelect = { cnt ->
                                                settingsRepository.updateActiveEquipmentProfile { it.copy(kettlebellCount = cnt) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Barbell & Bounded Plate Stock (always separated: Barbell vs Dumbbell)
                if (activeProfile.hasBarbell) {
                    item {
                        PlateStockSection(
                            title = s.barbellAndPlatesSection,
                            isDumbbell = false,
                            showBarSelector = true,
                            activeProfile = activeProfile,
                            unit = unit,
                            isLb = isLb,
                            unitLabel = unitLabel,
                            language = language,
                            strings = s,
                            settingsRepository = settingsRepository,
                            onAddBar = { customWeightTarget = CustomEquipmentWeightTarget.Bar },
                            onAddPlate = { customWeightTarget = CustomEquipmentWeightTarget.Plate(isDumbbell = false) }
                        )
                    }
                }

                if (activeProfile.hasLoadableDumbbell) {
                    item {
                        PlateStockSection(
                            title = s.dumbbellPlateStockHeader,
                            isDumbbell = true,
                            showBarSelector = false,
                            activeProfile = activeProfile,
                            unit = unit,
                            isLb = isLb,
                            unitLabel = unitLabel,
                            language = language,
                            strings = s,
                            settingsRepository = settingsRepository,
                            onAddBar = {},
                            onAddPlate = { customWeightTarget = CustomEquipmentWeightTarget.Plate(isDumbbell = true) }
                        )
                    }
                }

                if (activeProfile.hasResistanceBand) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = s.resistanceBandSectionHeader,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = colors.textSecondary
                                ),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            KumaCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.resistanceBandTensionLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textPrimary
                                        ),
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        activeProfile.resistanceBandsKg.forEach { bandKg ->
                                            val disp = UnitConverters.toDisplayWeight(bandKg, unit)
                                            val wDisplay = NumberFormatUtils.formatDecimal(disp, language, 1, trimTrailingZeros = true)
                                            val canRemove = activeProfile.resistanceBandsKg.size > 1
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(colors.surfaceVariant)
                                                    .padding(start = 10.dp, end = if (canRemove) 6.dp else 10.dp, top = 6.dp, bottom = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "$wDisplay $unitLabel",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.textPrimary
                                                    )
                                                )
                                                if (canRemove) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = s.removeCustomBandDesc,
                                                        tint = colors.textSecondary,
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                settingsRepository.updateActiveEquipmentProfile { p ->
                                                                    val remaining = p.resistanceBandsKg.filterNot { abs(it - bandKg) < 0.01 }
                                                                    if (remaining.isEmpty()) p else p.copy(resistanceBandsKg = remaining)
                                                                }
                                                            }
                                                    )
                                                }
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surfaceVariant)
                                                .clickable { customWeightTarget = CustomEquipmentWeightTarget.Band }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = s.customChipLabel,
                                                maxLines = 1,
                                                softWrap = false,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.accentText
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
}

private fun withUnitPlatesUpdated(
    profile: GymEquipmentProfile,
    unit: WeightUnit,
    isDumbbell: Boolean,
    updatedList: List<PlateItem>
): GymEquipmentProfile {
    val isLb = unit == WeightUnit.LB
    return if (isDumbbell) {
        if (isLb) profile.copy(platesLb = profile.platesLb, dumbbellPlatesLb = updatedList)
        else profile.copy(platesKg = profile.platesKg, dumbbellPlatesKg = updatedList)
    } else {
        if (isLb) profile.copy(platesLb = updatedList, dumbbellPlatesLb = profile.dumbbellPlatesLb ?: profile.platesLb)
        else profile.copy(platesKg = updatedList, dumbbellPlatesKg = profile.dumbbellPlatesKg ?: profile.platesKg)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlateStockSection(
    title: String,
    isDumbbell: Boolean,
    showBarSelector: Boolean,
    activeProfile: GymEquipmentProfile,
    unit: WeightUnit,
    isLb: Boolean,
    unitLabel: String,
    language: AppLanguage,
    strings: AppStrings,
    settingsRepository: SettingsRepository,
    onAddBar: () -> Unit,
    onAddPlate: () -> Unit
) {
    val colors = LocalKumaColors.current
    val plates = activeProfile.platesForEquipment(unit, isDumbbell)
    val defaultWeights = if (isLb) DEFAULT_IMPERIAL_PLATE_WEIGHTS else DEFAULT_METRIC_PLATE_WEIGHTS
    var pendingDeletePlateWeight by remember { mutableStateOf<Double?>(null) }

    pendingDeletePlateWeight?.let { targetWeight ->
        val wText = "${NumberFormatUtils.formatDecimal(targetWeight, language, 3, trimTrailingZeros = true)} $unitLabel"
        KumaAlertDialog(
            onDismissRequest = { pendingDeletePlateWeight = null },
            containerColor = KumaColors.SurfaceContainerLow,
            title = {
                Text(
                    text = strings.removeCustomPlateDesc,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            },
            text = {
                Text(
                    text = wText,
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        settingsRepository.updateActiveEquipmentProfile { p ->
                            val remaining = p.platesForEquipment(unit, isDumbbell)
                                .filterNot { abs(it.weight - targetWeight) < 0.0001 }
                            withUnitPlatesUpdated(p, unit, isDumbbell, remaining)
                        }
                        pendingDeletePlateWeight = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePlateWeight = null }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = colors.textSecondary
                )
            )
            Box(
                modifier = Modifier
                    .clip(PillShape)
                    .clickable {
                        settingsRepository.updateActiveEquipmentProfile { p ->
                            val resetList = p.platesForEquipment(unit, isDumbbell).map { item ->
                                item.copy(enabled = true, maxPairs = null)
                            }
                            withUnitPlatesUpdated(p, unit, isDumbbell, resetList)
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = strings.unlimitedShortAction,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.accentText
                    )
                )
            }
        }

        KumaCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (showBarSelector) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.primaryBarLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            ),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            activeProfile.bars.forEach { bar ->
                                val sel = bar.id == activeProfile.defaultBarId
                                val isCustomBar = bar.id !in DEFAULT_BAR_IDS && activeProfile.bars.size > 1
                                val wDisplay = NumberFormatUtils.formatDecimal(
                                    bar.displayWeight(unit),
                                    language,
                                    3,
                                    trimTrailingZeros = true
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) colors.accentTint else colors.surfaceVariant)
                                        .clickable {
                                            settingsRepository.updateActiveEquipmentProfile {
                                                it.copy(defaultBarId = bar.id)
                                            }
                                        }
                                        .padding(start = 10.dp, end = if (isCustomBar) 6.dp else 10.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "$wDisplay $unitLabel",
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (sel) colors.accentTextOnTint else colors.textSecondary
                                        )
                                    )
                                    if (isCustomBar) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.removeCustomBarDesc,
                                            tint = if (sel) colors.accentTextOnTint else colors.textSecondary,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    settingsRepository.updateActiveEquipmentProfile { p ->
                                                        val remaining = p.bars.filterNot { it.id == bar.id }
                                                            .ifEmpty { GymEquipmentProfile.defaultStandardBars() }
                                                        p.copy(
                                                            bars = remaining,
                                                            defaultBarId = if (p.defaultBarId == bar.id) remaining.first().id else p.defaultBarId
                                                        )
                                                    }
                                                }
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceVariant)
                                    .clickable(onClick = onAddBar)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = strings.customChipLabel,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.accentText
                                    )
                                )
                            }
                        }
                    }
                }

                plates.forEachIndexed { idx, plateItem ->
                    if (showBarSelector || idx > 0) SettingsDivider()
                    val isCustomPlate = defaultWeights.none { abs(it - plateItem.weight) < 0.0001 } && plates.size > 1
                    key(plateItem.weight) {
                        PlateInventoryRow(
                            plateItem = plateItem,
                            unitLabel = unitLabel,
                            isLb = isLb,
                            language = language,
                            strings = strings,
                            onRemoveCustomPlate = if (isCustomPlate) {
                                { pendingDeletePlateWeight = plateItem.weight }
                            } else null,
                            onDecrement = {
                                updatePlateStock(settingsRepository, unit, isDumbbell, plateItem.weight) { p ->
                                    when {
                                        !p.enabled || p.maxPairs == 0 -> p
                                        p.maxPairs == null -> p.copy(enabled = true, maxPairs = 2)
                                        p.maxPairs <= 1 -> p.copy(enabled = false, maxPairs = 0)
                                        else -> p.copy(enabled = true, maxPairs = p.maxPairs - 1)
                                    }
                                }
                            },
                            onIncrement = {
                                updatePlateStock(settingsRepository, unit, isDumbbell, plateItem.weight) { p ->
                                    when {
                                        !p.enabled || p.maxPairs == 0 -> p.copy(enabled = true, maxPairs = 1)
                                        p.maxPairs == null -> p
                                        else -> p.copy(enabled = true, maxPairs = (p.maxPairs + 1).coerceAtMost(12))
                                    }
                                }
                            },
                            onToggleUnlimited = {
                                updatePlateStock(settingsRepository, unit, isDumbbell, plateItem.weight) { p ->
                                    when {
                                        !p.enabled || p.maxPairs == 0 -> p.copy(enabled = true, maxPairs = 1)
                                        p.maxPairs == null -> p.copy(enabled = true, maxPairs = 1)
                                        else -> p.copy(enabled = true, maxPairs = null)
                                    }
                                }
                            }
                        )
                    }
                }

                if (showBarSelector || plates.isNotEmpty()) SettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onAddPlate)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = colors.accentText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.addPlateAction,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.accentText
                        )
                    )
                }
            }
        }
    }
}

private fun updatePlateStock(
    settingsRepository: SettingsRepository,
    unit: WeightUnit,
    isDumbbell: Boolean,
    targetWeight: Double,
    transform: (PlateItem) -> PlateItem
) {
    settingsRepository.updateActiveEquipmentProfile { profile ->
        val updatedList = profile.platesForEquipment(unit, isDumbbell).map { item ->
            if (abs(item.weight - targetWeight) < 0.0001) transform(item) else item
        }
        withUnitPlatesUpdated(profile, unit, isDumbbell, updatedList)
    }
}

@Composable
private fun ProfileListRow(
    profile: GymEquipmentProfile,
    isActive: Boolean,
    canDelete: Boolean,
    strings: AppStrings,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalKumaColors.current
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.localizedDisplayName(strings),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
            )
            Text(
                text = profile.summaryLine(strings),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary
                )
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isActive) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.accentText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    containerColor = colors.surface
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.renameProfileAction) },
                        onClick = {
                            showMenu = false
                            onRename()
                        }
                    )
                    if (canDelete) {
                        DropdownMenuItem(
                            text = { Text(strings.deleteProfileAction, color = colors.error) },
                            onClick = {
                                showMenu = false
                                onDelete()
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
private fun <T> SegmentedSettingRow(
    label: String,
    options: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalKumaColors.current
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary
            ),
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .padding(end = 10.dp)
        )
        FlowRow(
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceVariant)
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            options.forEach { (value, optionLabel) ->
                val isSelected = value == selectedValue
                Box(
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) colors.surface else Color.Transparent)
                        .clickable { onSelect(value) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = optionLabel,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.accentText else colors.textSecondary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PlateInventoryRow(
    plateItem: PlateItem,
    unitLabel: String,
    isLb: Boolean,
    language: AppLanguage,
    strings: AppStrings,
    onRemoveCustomPlate: (() -> Unit)? = null,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onToggleUnlimited: () -> Unit
) {
    val colors = LocalKumaColors.current
    val plateColor = plateTokenColor(plateItem.weight, isLb, colors)
    val effectivePairs = plateItem.effectiveMaxPairs
    val stockText = when {
        effectivePairs == 0 -> strings.plateEmptyLabel
        effectivePairs == null -> "∞"
        else -> strings.platePairsCount(effectivePairs)
    }

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(KumaColors.SurfaceContainerLow)
                .alpha(if (effectivePairs == 0) 0.48f else 1f)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(plateColor)
                        .border(0.8.dp, colors.borderStrong.copy(alpha = 0.6f), CircleShape)
                )
                Text(
                    text = "${NumberFormatUtils.formatDecimal(plateItem.weight, language, 3, trimTrailingZeros = true)} $unitLabel",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.surfaceVariant)
                    .clickable(onClick = onDecrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Box(
                modifier = Modifier
                    .widthIn(min = 64.dp)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(onClick = onToggleUnlimited)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                KumaFitText(
                    text = stockText,
                    maxLines = 1,
                    minFontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (effectivePairs != null && effectivePairs > 0) colors.accentText else colors.textSecondary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            val canIncrement = effectivePairs != null && effectivePairs < 12
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.surfaceVariant)
                    .clickable(enabled = canIncrement, onClick = onIncrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = colors.textPrimary.copy(alpha = if (canIncrement) 1f else 0.42f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        }
    }

    if (onRemoveCustomPlate != null) {
        val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.EndToStart) {
                    onRemoveCustomPlate()
                }
                false
            }
        )
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            enableDismissFromEndToStart = true,
            backgroundContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.error.copy(alpha = 0.18f))
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = strings.removeCustomPlateDesc,
                        tint = colors.error
                    )
                }
            },
            content = { rowContent() }
        )
    } else {
        rowContent()
    }
}

private val DEFAULT_BAR_IDS = setOf("olympic", "women", "ez")
private val DEFAULT_METRIC_PLATE_WEIGHTS = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25, 0.5)
private val DEFAULT_IMPERIAL_PLATE_WEIGHTS = listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5, 1.25)

private sealed interface CustomEquipmentWeightTarget {
    data class Handle(val currentWeight: Double, val isSecondHandle: Boolean = false) : CustomEquipmentWeightTarget
    data object Bar : CustomEquipmentWeightTarget
    data class Plate(val isDumbbell: Boolean) : CustomEquipmentWeightTarget
    data object Band : CustomEquipmentWeightTarget
}

@Composable
private fun CustomEquipmentWeightDialog(
    target: CustomEquipmentWeightTarget,
    unitLabel: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (weight: Double, barName: String, initialPairs: Int?) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    var weightText by remember(target) {
        mutableStateOf(
            when (target) {
                is CustomEquipmentWeightTarget.Handle ->
                    NumberFormatUtils.formatDecimal(target.currentWeight, language, 3, trimTrailingZeros = true)
                CustomEquipmentWeightTarget.Bar -> ""
                is CustomEquipmentWeightTarget.Plate -> ""
                CustomEquipmentWeightTarget.Band -> ""
            }
        )
    }
    var barNameText by remember(target) { mutableStateOf("") }
    var selectedPairs by remember(target) { mutableStateOf<Int?>(2) }
    var showError by remember { mutableStateOf(false) }

    val title = when (target) {
        is CustomEquipmentWeightTarget.Handle -> s.customHandleDialogTitle
        CustomEquipmentWeightTarget.Bar -> s.customBarDialogTitle
        is CustomEquipmentWeightTarget.Plate -> s.customPlateDialogTitle
        CustomEquipmentWeightTarget.Band -> s.customBandDialogTitle
    }

    fun submit() {
        val parsed = NumberFormatUtils.parseDecimalInput(weightText)
        if (parsed != null && parsed.isFinite() && parsed > 0.0) {
            onConfirm(parsed, barNameText, selectedPairs)
        } else {
            showError = true
        }
    }

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        weightText = it
                        showError = false
                    },
                    singleLine = true,
                    isError = showError,
                    label = { Text(s.weightInputLabel(unitLabel)) },
                    placeholder = { Text("1.5") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                if (target == CustomEquipmentWeightTarget.Bar) {
                    OutlinedTextField(
                        value = barNameText,
                        onValueChange = { barNameText = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = s.optionalBarNameHint,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentFill,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                }
                if (target is CustomEquipmentWeightTarget.Plate) {
                    Text(
                        text = s.initialPairsLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf<Int?>(1, 2, 4, null).forEach { count ->
                            val isSel = selectedPairs == count
                            val label = if (count == null) "∞" else s.platePairsCount(count)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isSel) colors.accentTint else colors.surfaceVariant)
                                    .clickable { selectedPairs = count }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) colors.accentTextOnTint else colors.textPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = ::submit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentFill,
                    contentColor = colors.onAccentFill
                )
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = colors.textSecondary)
            }
        }
    )
}

@Composable
private fun AddEquipmentProfileDialog(
    onCreateProfile: (GymEquipmentProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    var customName by remember { mutableStateOf("") }

    data class TemplateOption(
        val title: String,
        val subtitle: String,
        val build: (id: String, name: String) -> GymEquipmentProfile
    )

    val templates = listOf(
        TemplateOption(
            title = s.templateHomeGymName,
            subtitle = s.templateHomeGymDesc,
            build = { id, name ->
                GymEquipmentProfile(
                    id = id,
                    name = name,
                    availableEquipment = setOf(Equipment.BARBELL, Equipment.DUMBBELL, Equipment.BAND, Equipment.BODYWEIGHT),
                    dumbbellStyle = DumbbellStyle.BOTH,
                    dumbbellHandleKg = 2.0,
                    dumbbellHandleLb = 5.0,
                    dumbbellCount = 2,
                    kettlebellCount = 1,
                    defaultBarId = "women",
                    platesKg = GymEquipmentProfile.defaultMetricPlates(
                        mapOf(25.0 to 0, 20.0 to 1, 15.0 to 0, 10.0 to 2, 5.0 to 2, 2.5 to 2, 1.25 to 2, 0.5 to 0)
                    ),
                    platesLb = GymEquipmentProfile.defaultImperialPlates(
                        mapOf(45.0 to 1, 35.0 to 0, 25.0 to 2, 10.0 to 2, 5.0 to 2, 2.5 to 2, 1.25 to 0)
                    )
                )
            }
        ),
        TemplateOption(
            title = s.templateSingleDbName,
            subtitle = s.templateSingleDbDesc,
            build = { id, name ->
                GymEquipmentProfile(
                    id = id,
                    name = name,
                    availableEquipment = setOf(Equipment.DUMBBELL, Equipment.BODYWEIGHT, Equipment.BAND),
                    dumbbellStyle = DumbbellStyle.LOADABLE,
                    dumbbellHandleKg = 2.0,
                    dumbbellHandleLb = 5.0,
                    dumbbellCount = 1,
                    kettlebellCount = 1,
                    platesKg = GymEquipmentProfile.defaultMetricPlates(
                        mapOf(25.0 to 0, 20.0 to 0, 15.0 to 0, 10.0 to 1, 5.0 to 2, 2.5 to 2, 1.25 to 2, 0.5 to 0)
                    ),
                    platesLb = GymEquipmentProfile.defaultImperialPlates(
                        mapOf(45.0 to 0, 35.0 to 0, 25.0 to 1, 10.0 to 2, 5.0 to 2, 2.5 to 2, 1.25 to 0)
                    )
                )
            }
        ),
        TemplateOption(
            title = s.templateHotelName,
            subtitle = s.templateHotelDesc,
            build = { id, name ->
                GymEquipmentProfile(
                    id = id,
                    name = name,
                    availableEquipment = setOf(Equipment.DUMBBELL, Equipment.CABLE, Equipment.BODYWEIGHT),
                    dumbbellStyle = DumbbellStyle.FIXED,
                    dumbbellCount = 2,
                    kettlebellCount = 1
                )
            }
        ),
        TemplateOption(
            title = s.templateCalisthenicsName,
            subtitle = s.templateCalisthenicsDesc,
            build = { id, name ->
                GymEquipmentProfile(
                    id = id,
                    name = name,
                    availableEquipment = setOf(Equipment.BODYWEIGHT, Equipment.BAND, Equipment.KETTLEBELL),
                    dumbbellStyle = DumbbellStyle.FIXED,
                    dumbbellCount = 1,
                    kettlebellCount = 1
                )
            }
        )
    )

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = s.addProfileFromTemplateTitle,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = s.customProfileNameHint,
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentFill,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                templates.forEach { tpl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant)
                            .clickable {
                                val id = IdGenerator.nextId("gym")
                                val finalName = customName.trim().ifBlank { tpl.title }
                                onCreateProfile(tpl.build(id, finalName))
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tpl.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = tpl.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = colors.textSecondary)
            }
        }
    )
}

@Composable
private fun RenameEquipmentProfileDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    var text by remember(initialName) { mutableStateOf(initialName) }

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = s.renameProfileAction,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentFill,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                )
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.trim()) },
                enabled = text.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentFill,
                    contentColor = colors.onAccentFill
                )
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = colors.textSecondary)
            }
        }
    )
}

/**
 * Clean profile switcher dialog shared by PlateCalculator, Logger, and Exercise Library.
 */
@Composable
fun GymProfilePickerDialog(
    profiles: List<GymEquipmentProfile>,
    activeProfileId: String,
    onSelectProfile: (String) -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = s.chooseActiveProfileTitle,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profiles.forEach { profile ->
                    val isActive = profile.id == activeProfileId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isActive) colors.accentTint else colors.surfaceVariant)
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = LocalIndication.current
                            ) {
                                onSelectProfile(profile.id)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.localizedDisplayName(s),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) colors.accentTextOnTint else colors.textPrimary
                                )
                            )
                            Text(
                                text = profile.summaryLine(s),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (isActive) colors.accentTextOnTint.copy(alpha = 0.85f) else colors.textSecondary
                                )
                            )
                        }
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.accentTextOnTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (onOpenSettings != null) {
                TextButton(onClick = {
                    onDismiss()
                    onOpenSettings()
                }) {
                    Text(s.gymEquipmentSettingsRow, color = colors.accentText, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = colors.textSecondary)
            }
        }
    )
}
