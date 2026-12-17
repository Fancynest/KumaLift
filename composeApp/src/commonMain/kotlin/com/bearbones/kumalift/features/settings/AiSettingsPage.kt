package com.bearbones.kumalift.features.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.ai.AiSecretStore
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.HairlineRow
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaPageTopBar
import com.bearbones.kumalift.core.designsystem.KumaDeleteConfirmationDialog
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaSwitch
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.SectionLabel
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.domain.ai.GeminiApiClient
import com.bearbones.kumalift.domain.ai.GeminiApiException
import com.bearbones.kumalift.domain.ai.localizedSummary
import com.bearbones.kumalift.domain.model.AiAutonomyMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSettingsPage(
    settingsRepository: SettingsRepository,
    secretStore: AiSecretStore,
    geminiClient: GeminiApiClient = remember { GeminiApiClient() },
    onNavigateBack: () -> Unit,
    onOpenAiChat: (() -> Unit)? = null,
    onClearMemories: (() -> Unit)? = null
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()

    var apiKeyInput by remember { mutableStateOf(secretStore.getGeminiApiKey()) }
    val hasStoredKey by secretStore.hasApiKeyFlow.collectAsState()
    var keyVisible by remember { mutableStateOf(false) }
    var preferencesInput by remember { mutableStateOf(settings.ai.preferencesNote) }
    LaunchedEffect(settings.ai.preferencesNote) {
        if (preferencesInput != settings.ai.preferencesNote) {
            preferencesInput = settings.ai.preferencesNote
        }
    }

    var isTesting by remember { mutableStateOf(false) }
    var testStatusMessage by remember { mutableStateOf<String?>(null) }
    var testStatusSuccess by remember { mutableStateOf<Boolean?>(null) }
    var availableModels by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(hasStoredKey) {
        if (!hasStoredKey) {
            availableModels = emptyList()
            return@LaunchedEffect
        }
        val storedKey = secretStore.getGeminiApiKey()
        if (storedKey.isBlank()) return@LaunchedEffect
        geminiClient.listAvailableModels(storedKey).onSuccess { live ->
            if (live.isNotEmpty()) {
                availableModels = live
                val current = settingsRepository.settings.value.ai.modelId.trim()
                if (!live.contains(current)) {
                    val replacement = GeminiApiClient.pickPreferredChatModel(live)
                    if (replacement != null) {
                        settingsRepository.update { cur ->
                            cur.copy(ai = cur.ai.copy(modelId = replacement))
                        }
                    }
                }
            }
        }
    }

    val modelGroups = remember(availableModels, settings.ai.modelId) {
        GeminiApiClient.categorizeModels(
            models = availableModels,
            activeModelId = settings.ai.modelId
        )
    }
    var expandedRecommended by remember { mutableStateOf(true) }
    var expandedFree by remember { mutableStateOf(false) }
    var expandedPaid by remember { mutableStateOf(false) }

    val layoutMetrics = KumaTheme.metrics
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        KumaPageTopBar(
            title = s.aiSettingsTitle,
            backContentDescription = s.back,
            onNavigateBack = onNavigateBack,
            horizontalPadding = layoutMetrics.screenHorizontalPadding
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .kumaKeyboardAvoidance()
                .padding(horizontal = layoutMetrics.screenHorizontalPadding),
            contentPadding = PaddingValues(top = 12.dp, bottom = rememberKumaBottomScrollClearance(24.dp)),
            verticalArrangement = Arrangement.spacedBy(layoutMetrics.sectionSpacing)
        ) {
            // Section: Gemini API Connection
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel(text = s.aiSectionConnection, color = colors.accentText)
                    Spacer(modifier = Modifier.height(8.dp))
                    HairlineDivider()

                    HairlineRow(
                        minHeight = 64.dp,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.aiApiKeyStatusLabel,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = if (hasStoredKey) s.aiApiKeyConfiguredBadge else s.aiApiKeyMissingBadge,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (hasStoredKey) colors.accentText else colors.textSecondary
                                )
                            )
                        }
                        var showClearKeyDialog by remember { mutableStateOf(false) }
                        if (showClearKeyDialog) {
                            KumaDeleteConfirmationDialog(
                                title = s.aiClearKeyConfirmTitle,
                                message = s.aiClearKeyConfirmMessage,
                                confirmText = s.aiClearApiKeyAction,
                                cancelText = s.cancel,
                                onConfirm = {
                                    showClearKeyDialog = false
                                    secretStore.clearGeminiApiKey()
                                    apiKeyInput = ""
                                    testStatusMessage = null
                                    testStatusSuccess = null
                                },
                                onDismiss = { showClearKeyDialog = false }
                            )
                        }
                        if (hasStoredKey) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showClearKeyDialog = true }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.aiClearApiKeyAction,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = colors.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = s.aiApiKeyLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (apiKeyInput.isEmpty()) {
                                Text(
                                    text = s.aiApiKeyPlaceholder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.textSecondary
                                    )
                                )
                            }
                            BasicTextField(
                                value = apiKeyInput,
                                onValueChange = {
                                    apiKeyInput = it
                                    testStatusMessage = null
                                    testStatusSuccess = null
                                },
                                singleLine = true,
                                visualTransformation = if (keyVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textPrimary
                                ),
                                cursorBrush = SolidColor(colors.accentFill),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        IconButton(
                            onClick = { keyVisible = !keyVisible },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = s.aiApiKeyLabel,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = s.aiApiKeyHelper,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                secretStore.saveGeminiApiKey(apiKeyInput)
                                apiKeyInput = secretStore.getGeminiApiKey()
                                testStatusMessage = null
                                testStatusSuccess = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentFill,
                                contentColor = colors.onAccentFill
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            KumaFitText(
                                text = s.aiSaveApiKeyAction,
                                maxLines = 1,
                                minFontSize = 10.sp,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val keyToTest = apiKeyInput.trim()
                                isTesting = true
                                testStatusMessage = s.aiTestingConnectionStatus
                                testStatusSuccess = null
                                scope.launch {
                                    val res = geminiClient.verifyConnection(
                                        apiKey = keyToTest,
                                        modelId = settings.ai.modelId
                                    )
                                    isTesting = false
                                    if (res.isSuccess) {
                                        secretStore.saveGeminiApiKey(keyToTest)
                                        val info = res.getOrNull()
                                        if (info != null && info.availableModels.isNotEmpty()) {
                                            availableModels = info.availableModels
                                        }
                                        testStatusSuccess = true
                                        if (info != null && info.modelAutoSwitched) {
                                            settingsRepository.update { cur ->
                                                cur.copy(ai = cur.ai.copy(modelId = info.activeModelId))
                                            }
                                            testStatusMessage = s.aiConnectionSuccessSwitched(info.activeModelId)
                                        } else {
                                            testStatusMessage = s.aiConnectionSuccessStatus
                                        }
                                    } else {
                                        testStatusSuccess = false
                                        val err = res.exceptionOrNull() as? GeminiApiException
                                        testStatusMessage = err.localizedSummary(s)
                                    }
                                }
                            },
                            enabled = !isTesting && apiKeyInput.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, colors.borderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = colors.textPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            AnimatedContent(
                                targetState = isTesting,
                                transitionSpec = { KumaMotion.fadeThrough(reducedMotion) }
                            ) { testing ->
                                if (testing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.accentText
                                    )
                                } else {
                                    KumaFitText(
                                        text = s.aiTestConnectionAction,
                                        maxLines = 1,
                                        minFontSize = 10.sp,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    var lastStatusMessage by remember { mutableStateOf("") }
                    if (testStatusMessage != null) {
                        lastStatusMessage = testStatusMessage!!
                    }
                    KumaAnimatedVisibility(visible = testStatusMessage != null) {
                        val statusMsg = testStatusMessage ?: lastStatusMessage
                        val bg = when (testStatusSuccess) {
                            true -> colors.accentTint
                            false -> colors.errorTint
                            null -> colors.surface
                        }
                        val fg = when (testStatusSuccess) {
                            true -> colors.accentTextOnTint
                            false -> colors.error
                            null -> colors.textSecondary
                        }
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (testStatusSuccess == true) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = statusMsg,
                                    style = MaterialTheme.typography.bodySmall.copy(color = fg)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HairlineDivider()
                    val uriHandler = LocalUriHandler.current
                    HairlineRow(
                        minHeight = 64.dp,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        onClick = { runCatching { uriHandler.openUri(AI_STUDIO_API_KEY_URL) } }
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = s.aiGetApiKeyAction,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = s.aiGetApiKeySubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.textSecondary
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = s.aiOpenLinkDesc,
                            tint = colors.accentText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Section: Model Selection
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SectionLabel(text = s.aiSectionModel, color = colors.accentText)
                        KumaFitText(
                            text = s.aiActiveModelSummary(settings.ai.modelId),
                            maxLines = 1,
                            minFontSize = 9.5.sp,
                            textAlign = TextAlign.End,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HairlineDivider()

                    val onSelectModel: (String) -> Unit = { modelId ->
                        settingsRepository.update { cur ->
                            cur.copy(ai = cur.ai.copy(modelId = modelId))
                        }
                    }

                    ModelDropdownSection(
                        title = s.aiModelGroupRecommended,
                        subtitle = s.aiModelGroupRecommendedDesc,
                        countLabel = s.aiModelCountBadge(modelGroups.recommended.size),
                        models = modelGroups.recommended,
                        selectedModelId = settings.ai.modelId,
                        expanded = expandedRecommended,
                        onToggle = { expandedRecommended = !expandedRecommended },
                        onSelectModel = onSelectModel
                    )

                    if (modelGroups.freeTier.isNotEmpty()) {
                        ModelDropdownSection(
                            title = s.aiModelGroupFree,
                            subtitle = s.aiModelGroupFreeDesc,
                            countLabel = s.aiModelCountBadge(modelGroups.freeTier.size),
                            models = modelGroups.freeTier,
                            selectedModelId = settings.ai.modelId,
                            expanded = expandedFree,
                            onToggle = { expandedFree = !expandedFree },
                            onSelectModel = onSelectModel
                        )
                    }

                    if (modelGroups.paidOnly.isNotEmpty()) {
                        ModelDropdownSection(
                            title = s.aiModelGroupPaid,
                            subtitle = s.aiModelGroupPaidDesc,
                            countLabel = s.aiModelCountBadge(modelGroups.paidOnly.size),
                            models = modelGroups.paidOnly,
                            selectedModelId = settings.ai.modelId,
                            expanded = expandedPaid,
                            onToggle = { expandedPaid = !expandedPaid },
                            onSelectModel = onSelectModel
                        )
                    }
                }
            }

            // Section: Persistent Training Constraints (single instance)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel(text = s.aiSectionNotes, color = colors.accentText)
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 112.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .padding(16.dp),
                        contentAlignment = Alignment.TopStart
                    ) {
                        if (preferencesInput.isEmpty()) {
                            Text(
                                text = s.aiPreferencesPlaceholder,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textSecondary
                                )
                            )
                        }
                        BasicTextField(
                            value = preferencesInput,
                            onValueChange = { updated ->
                                preferencesInput = updated
                                settingsRepository.update { cur ->
                                    cur.copy(ai = cur.ai.copy(preferencesNote = updated))
                                }
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textPrimary
                            ),
                            cursorBrush = SolidColor(colors.accentFill),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = s.aiPreferencesHelper,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    )
                }
            }

            // Section: Autonomy & Proactive Agent
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel(text = s.aiSectionAutonomy, color = colors.accentText)
                    Spacer(modifier = Modifier.height(8.dp))
                    HairlineDivider()

                    listOf(
                        Triple(AiAutonomyMode.AUTO_SAFE_ACTIONS, s.aiAutonomyAutoSafeTitle, s.aiAutonomyAutoSafeDesc),
                        Triple(AiAutonomyMode.ASK_EVERY_TIME, s.aiAutonomyAskTitle, s.aiAutonomyAskDesc)
                    ).forEach { (mode, title, desc) ->
                        val selected = settings.ai.autonomyMode == mode
                        HairlineRow(
                            minHeight = 64.dp,
                            contentPadding = PaddingValues(vertical = 14.dp),
                            onClick = {
                                settingsRepository.update { cur ->
                                    cur.copy(ai = cur.ai.copy(autonomyMode = mode))
                                }
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.dp,
                                        color = if (selected) colors.accentFill else colors.borderStrong,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(colors.accentFill)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.textSecondary
                                    )
                                )
                            }
                        }
                    }

                    HairlineRow(
                        minHeight = 64.dp,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        onClick = {
                            settingsRepository.update { cur ->
                                cur.copy(ai = cur.ai.copy(proactiveSuggestionsEnabled = !cur.ai.proactiveSuggestionsEnabled))
                            }
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = s.aiProactiveToggleTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = s.aiProactiveToggleDesc,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.textSecondary
                                )
                            )
                        }
                        KumaSwitch(
                            checked = settings.ai.proactiveSuggestionsEnabled,
                            onCheckedChange = { enabled ->
                                settingsRepository.update { cur ->
                                    cur.copy(ai = cur.ai.copy(proactiveSuggestionsEnabled = enabled))
                                }
                            }
                        )
                    }

                    if (onClearMemories != null) {
                        var showClearMemConfirm by remember { mutableStateOf(false) }
                        if (showClearMemConfirm) {
                            KumaDeleteConfirmationDialog(
                                title = s.aiClearMemoriesAction,
                                message = s.aiPreferencesHelper,
                                confirmText = s.delete,
                                cancelText = s.cancel,
                                onConfirm = {
                                    showClearMemConfirm = false
                                    onClearMemories()
                                },
                                onDismiss = { showClearMemConfirm = false }
                            )
                        }
                        HairlineRow(
                            minHeight = 56.dp,
                            contentPadding = PaddingValues(vertical = 14.dp),
                            onClick = { showClearMemConfirm = true }
                        ) {
                            Text(
                                text = s.aiClearMemoriesAction,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.error
                                )
                            )
                        }
                    }
                }
            }

            // Optional navigation row into Kuma AI
            if (onOpenAiChat != null) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HairlineDivider()
                        HairlineRow(
                            minHeight = 64.dp,
                            contentPadding = PaddingValues(vertical = 14.dp),
                            onClick = onOpenAiChat
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = s.aiOpenChatTooltip,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ModelDropdownSection(
    title: String,
    subtitle: String,
    countLabel: String,
    models: List<String>,
    selectedModelId: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelectModel: (String) -> Unit
) {
    val colors = LocalKumaColors.current
    val containsSelected = models.contains(selectedModelId)

    Column(modifier = Modifier.fillMaxWidth()) {
        HairlineRow(
            minHeight = 64.dp,
            showDivider = !expanded,
            contentPadding = PaddingValues(vertical = 14.dp),
            onClick = onToggle
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    )
                    SectionLabel(
                        text = countLabel,
                        color = if (containsSelected) colors.accentText else colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            val reducedMotion = LocalKumaReducedMotion.current
            val chevronRotation by animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = if (reducedMotion) tween(80) else KumaMotion.snappySpec()
            )
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = title,
                tint = colors.textSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }

        KumaAnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.fillMaxWidth()) {
                models.forEach { modelId ->
                    val selected = selectedModelId == modelId
                    HairlineRow(
                        minHeight = 56.dp,
                        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, bottom = 12.dp),
                        onClick = { onSelectModel(modelId) }
                    ) {
                        Text(
                            text = modelId,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = KumaTheme.typography.statNumberSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.textPrimary else colors.textSecondary
                            )
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val AI_STUDIO_API_KEY_URL = "https://aistudio.google.com/apikey"
