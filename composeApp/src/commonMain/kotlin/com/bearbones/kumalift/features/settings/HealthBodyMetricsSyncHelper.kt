package com.bearbones.kumalift.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.health.HealthSyncManager
import com.bearbones.kumalift.core.health.rememberHealthPermissionLauncher
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.domain.model.BodyMeasurementUnit
import com.bearbones.kumalift.domain.model.FitnessHistoryOrganizer
import com.bearbones.kumalift.domain.model.HealthBodyMetricResolutionChoice
import com.bearbones.kumalift.domain.model.HealthBodySyncCoordinator
import com.bearbones.kumalift.domain.model.HealthBodySyncDecision
import com.bearbones.kumalift.domain.model.HealthSyncStatus
import com.bearbones.kumalift.domain.model.WeightUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HealthBodyMetricsSyncController(
    val syncNow: () -> Unit,
    val statusMessage: String?,
    val isSyncing: Boolean,
    val clearMessage: () -> Unit,
    val lastSyncSucceeded: Boolean = false
)

internal fun applyAutoFillSyncDecision(
    settingsRepository: SettingsRepository,
    decision: HealthBodySyncDecision
) {
    if (decision.hasAutoFills || decision.syncedWeightRecordId != null || decision.syncedHeightRecordId != null) {
        settingsRepository.update { prev ->
            prev.copy(
                profile = prev.profile.copy(
                    bodyweightKg = decision.autoFillWeightKg ?: prev.profile.bodyweightKg,
                    heightCm = decision.autoFillHeightCm ?: prev.profile.heightCm
                ),
                health = prev.health.copy(
                    lastWeightSyncRecordId = decision.syncedWeightRecordId ?: prev.health.lastWeightSyncRecordId,
                    lastWeightSyncEpochMs = decision.syncedWeightEpochMs ?: prev.health.lastWeightSyncEpochMs,
                    lastHeightSyncRecordId = decision.syncedHeightRecordId ?: prev.health.lastHeightSyncRecordId,
                    lastHeightSyncEpochMs = decision.syncedHeightEpochMs ?: prev.health.lastHeightSyncEpochMs
                )
            )
        }
    }
}

internal fun shouldAutoSyncBodyMetrics(settings: com.bearbones.kumalift.domain.model.UserSettings): Boolean =
    settings.health.healthEnabled && (settings.health.syncBodyMetrics || settings.health.readBodyWeight)

internal fun canExecuteManualBodySync(settings: com.bearbones.kumalift.domain.model.UserSettings): Boolean =
    shouldAutoSyncBodyMetrics(settings)

internal fun resolveManualBodySyncBlockedMessage(
    settings: com.bearbones.kumalift.domain.model.UserSettings,
    disabledHint: String
): String? = if (!canExecuteManualBodySync(settings)) disabledHint else null

/**
 * Automatically pulls missing or updated Weight & Height records from Health Connect when
 * permissions are granted, without prompting conflicts during background startup/resume.
 */
suspend fun syncHealthBodyMetricsSilently(
    settingsRepository: SettingsRepository,
    enableIfPermissionsGranted: Boolean = false
): HealthSyncStatus {
    val initialSettings = settingsRepository.settings.value
    if (!enableIfPermissionsGranted && !shouldAutoSyncBodyMetrics(initialSettings)) {
        return HealthSyncStatus.NOT_CONFIGURED
    }

    val status = withContext(Dispatchers.Default) { HealthSyncManager.refreshStatus() }
    val hasRead = HealthSyncManager.hasWeightReadPermission() || HealthSyncManager.hasHeightReadPermission()
    if (!hasRead || status == HealthSyncStatus.UNAVAILABLE) return status

    if (enableIfPermissionsGranted) {
        val cur = settingsRepository.settings.value.health
        if (!cur.healthEnabled || !cur.syncBodyMetrics) {
            settingsRepository.update {
                it.copy(
                    health = it.health.copy(
                        healthEnabled = true,
                        syncBodyMetrics = true,
                        readBodyWeight = true
                    )
                )
            }
        }
    }

    val current = settingsRepository.settings.value
    if (!shouldAutoSyncBodyMetrics(current)) return status

    val payload = withContext(Dispatchers.Default) { HealthSyncManager.readLatestBodyMetrics() }
    if (!payload.hasWeightReadPermission && !payload.hasHeightReadPermission) return payload.status

    val decision = HealthBodySyncCoordinator.evaluateSync(
        profile = current.profile,
        healthSettings = current.health,
        payload = payload
    )
    applyAutoFillSyncDecision(settingsRepository, decision)
    return payload.status
}

@Composable
fun rememberHealthBodyMetricsSyncController(
    settingsRepository: SettingsRepository,
    onStatusUpdated: (HealthSyncStatus) -> Unit = {}
): HealthBodyMetricsSyncController {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var isSyncing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var lastSyncSucceeded by remember { mutableStateOf(false) }
    var pendingDecision by remember { mutableStateOf<HealthBodySyncDecision?>(null) }

    fun executeSync() {
        if (isSyncing) return
        val initialSettings = settingsRepository.settings.value
        val blockedMessage = resolveManualBodySyncBlockedMessage(initialSettings, s.healthSyncDisabledHint)
        if (blockedMessage != null) {
            lastSyncSucceeded = false
            statusMessage = blockedMessage
            return
        }
        scope.launch {
            isSyncing = true
            lastSyncSucceeded = false
            statusMessage = null
            val payload = HealthSyncManager.readLatestBodyMetrics()
            onStatusUpdated(payload.status)

            val current = settingsRepository.settings.value
            val weightUnit = current.units.weightUnit
            val lengthUnit = current.units.bodyMeasurementUnit
            val lang = current.appearance.language
            val unitStr = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
            val lengthStr = if (lengthUnit == BodyMeasurementUnit.IN) s.sizeUnitIn else s.sizeUnitCm

            if (payload.status == HealthSyncStatus.UNAVAILABLE) {
                lastSyncSucceeded = false
                statusMessage = s.healthUnavailableStatus
                isSyncing = false
                return@launch
            }
            if (!payload.hasWeightReadPermission && !payload.hasHeightReadPermission) {
                lastSyncSucceeded = false
                statusMessage = s.healthPermissionRequiredStatus
                isSyncing = false
                return@launch
            }

            val decision = HealthBodySyncCoordinator.evaluateSync(
                profile = current.profile,
                healthSettings = current.health,
                payload = payload
            )

            applyAutoFillSyncDecision(settingsRepository, decision)

            when {
                decision.hasConflicts -> {
                    pendingDecision = decision
                }
                decision.hasAutoFills -> {
                    val wTxt = decision.autoFillWeightKg?.let { kg ->
                        val disp = NumberFormatUtils.formatDecimal(UnitConverters.toDisplayWeight(kg, weightUnit), lang, 1, trimTrailingZeros = true)
                        "$disp $unitStr"
                    }
                    val hTxt = decision.autoFillHeightCm?.let { cm ->
                        val disp = NumberFormatUtils.formatDecimal(
                            UnitConverters.toDisplayLength(cm, lengthUnit),
                            lang,
                            1,
                            trimTrailingZeros = true
                        )
                        "$disp $lengthStr"
                    }
                    lastSyncSucceeded = true
                    statusMessage = s.healthSyncAutoFilledSummary(wTxt, hTxt)
                }
                decision.alreadyUpToDate -> {
                    lastSyncSucceeded = true
                    statusMessage = s.healthSyncAlreadyUpToDate
                }
                else -> {
                    lastSyncSucceeded = false
                    statusMessage = s.healthSyncNoNewBodyRecords
                }
            }
            isSyncing = false
        }
    }

    val permissionLauncher = rememberHealthPermissionLauncher(includeBodyMetrics = true) { refreshed ->
        onStatusUpdated(refreshed)
        if (HealthSyncManager.hasWeightReadPermission() || HealthSyncManager.hasHeightReadPermission()) {
            executeSync()
        } else {
            lastSyncSucceeded = false
            statusMessage = s.healthPermissionRequiredStatus
        }
    }

    pendingDecision?.let { decision ->
        HealthBodyMetricsConflictDialog(
            decision = decision,
            settingsRepository = settingsRepository,
            onResolved = { resolvedMsg ->
                pendingDecision = null
                lastSyncSucceeded = true
                statusMessage = resolvedMsg
            },
            onDismiss = { pendingDecision = null }
        )
    }

    return HealthBodyMetricsSyncController(
        syncNow = {
            if (!HealthSyncManager.hasWeightReadPermission() && !HealthSyncManager.hasHeightReadPermission()) {
                permissionLauncher()
            } else {
                executeSync()
            }
        },
        statusMessage = statusMessage,
        isSyncing = isSyncing,
        clearMessage = {
            lastSyncSucceeded = false
            statusMessage = null
        },
        lastSyncSucceeded = lastSyncSucceeded
    )
}

@Composable
private fun HealthBodyMetricsConflictDialog(
    decision: HealthBodySyncDecision,
    settingsRepository: SettingsRepository,
    onResolved: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val settings = settingsRepository.settings.value
    val weightUnit = settings.units.weightUnit
    val lengthUnit = settings.units.bodyMeasurementUnit
    val lang = settings.appearance.language
    val unitStr = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
    val lengthStr = if (lengthUnit == BodyMeasurementUnit.IN) s.sizeUnitIn else s.sizeUnitCm

    var weightChoice by remember(decision) {
        mutableStateOf(
            if (decision.weightConflict != null) HealthBodyMetricResolutionChoice.KEEP_KUMALIFT else null
        )
    }
    var heightChoice by remember(decision) {
        mutableStateOf(
            if (decision.heightConflict != null) HealthBodyMetricResolutionChoice.KEEP_KUMALIFT else null
        )
    }

    KumaAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KumaColors.SurfaceDim,
        title = {
            Text(
                text = s.healthSyncConflictTitle,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = s.healthSyncConflictSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )

                decision.weightConflict?.let { conflict ->
                    val currentTxt = NumberFormatUtils.formatDecimal(
                        UnitConverters.toDisplayWeight(conflict.currentKumaValue, weightUnit),
                        lang,
                        1,
                        trimTrailingZeros = true
                    ) + " $unitStr"
                    val hcTxt = NumberFormatUtils.formatDecimal(
                        UnitConverters.toDisplayWeight(conflict.healthConnectSample.value, weightUnit),
                        lang,
                        1,
                        trimTrailingZeros = true
                    ) + " $unitStr"
                    val dateTxt = FitnessHistoryOrganizer.formatFullDateWithYear(
                        conflict.healthConnectSample.recordedAtEpochMs,
                        "",
                        s
                    )
                    ConflictChoiceCard(
                        headline = s.healthConflictWeightLine(currentTxt, hcTxt, dateTxt),
                        selectedChoice = weightChoice ?: HealthBodyMetricResolutionChoice.KEEP_KUMALIFT,
                        keepKumaLabel = s.healthConflictKeepKumaAction,
                        useHealthLabel = s.healthConflictUseHealthAction,
                        onSelect = { weightChoice = it }
                    )
                }

                decision.heightConflict?.let { conflict ->
                    val currentTxt = NumberFormatUtils.formatDecimal(
                        UnitConverters.toDisplayLength(conflict.currentKumaValue, lengthUnit),
                        lang,
                        1,
                        trimTrailingZeros = true
                    ) + " $lengthStr"
                    val hcTxt = NumberFormatUtils.formatDecimal(
                        UnitConverters.toDisplayLength(conflict.healthConnectSample.value, lengthUnit),
                        lang,
                        1,
                        trimTrailingZeros = true
                    ) + " $lengthStr"
                    val dateTxt = FitnessHistoryOrganizer.formatFullDateWithYear(
                        conflict.healthConnectSample.recordedAtEpochMs,
                        "",
                        s
                    )
                    ConflictChoiceCard(
                        headline = s.healthConflictHeightLine(currentTxt, hcTxt, dateTxt),
                        selectedChoice = heightChoice ?: HealthBodyMetricResolutionChoice.KEEP_KUMALIFT,
                        keepKumaLabel = s.healthConflictKeepKumaAction,
                        useHealthLabel = s.healthConflictUseHealthAction,
                        onSelect = { heightChoice = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val wc = weightChoice ?: HealthBodyMetricResolutionChoice.KEEP_KUMALIFT
                    val hc = heightChoice ?: HealthBodyMetricResolutionChoice.KEEP_KUMALIFT
                    settingsRepository.update { prev ->
                        val resolvedWeight = if (decision.weightConflict != null && wc == HealthBodyMetricResolutionChoice.USE_HEALTH_CONNECT) {
                            decision.weightConflict.healthConnectSample.value
                        } else {
                            prev.profile.bodyweightKg
                        }
                        val resolvedHeight = if (decision.heightConflict != null && hc == HealthBodyMetricResolutionChoice.USE_HEALTH_CONNECT) {
                            decision.heightConflict.healthConnectSample.value
                        } else {
                            prev.profile.heightCm
                        }
                        prev.copy(
                            profile = prev.profile.copy(
                                bodyweightKg = resolvedWeight,
                                heightCm = resolvedHeight
                            ),
                            health = prev.health.copy(
                                lastWeightSyncRecordId = decision.weightConflict?.healthConnectSample?.recordId ?: prev.health.lastWeightSyncRecordId,
                                lastWeightSyncEpochMs = decision.weightConflict?.healthConnectSample?.recordedAtEpochMs ?: prev.health.lastWeightSyncEpochMs,
                                lastHeightSyncRecordId = decision.heightConflict?.healthConnectSample?.recordId ?: prev.health.lastHeightSyncRecordId,
                                lastHeightSyncEpochMs = decision.heightConflict?.healthConnectSample?.recordedAtEpochMs ?: prev.health.lastHeightSyncEpochMs
                            )
                        )
                    }
                    onResolved(s.healthSyncAlreadyUpToDate)
                },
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
private fun ConflictChoiceCard(
    headline: String,
    selectedChoice: HealthBodyMetricResolutionChoice,
    keepKumaLabel: String,
    useHealthLabel: String,
    onSelect: (HealthBodyMetricResolutionChoice) -> Unit
) {
    val colors = LocalKumaColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KumaColors.SurfaceContainer)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = headline,
            style = MaterialTheme.typography.bodySmall.copy(
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                HealthBodyMetricResolutionChoice.KEEP_KUMALIFT to keepKumaLabel,
                HealthBodyMetricResolutionChoice.USE_HEALTH_CONNECT to useHealthLabel
            ).forEach { (choice, choiceLabel) ->
                OutlinedButton(
                    onClick = { onSelect(choice) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selectedChoice == choice) {
                            colors.accentFill.copy(alpha = 0.16f)
                        } else {
                            KumaColors.SurfaceDim
                        }
                    )
                ) {
                    KumaFitText(
                        text = choiceLabel,
                        maxLines = 1,
                        minFontSize = 9.sp,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
