package com.bearbones.kumalift.features.settings

import androidx.compose.animation.AnimatedContent
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaDialogEntrance
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.bearbones.kumalift.core.backup.AutoBackupService
import com.bearbones.kumalift.core.backup.BackupErrorCode
import com.bearbones.kumalift.core.crypto.BackupCrypto
import com.bearbones.kumalift.core.crypto.BackupFileType
import com.bearbones.kumalift.core.data.clearPlatformUserArtifacts
import com.bearbones.kumalift.core.data.deleteCustomAudioFile
import com.bearbones.kumalift.core.data.rememberAudioPickerLauncher
import com.bearbones.kumalift.core.data.rememberDataExportBytesLauncher
import com.bearbones.kumalift.core.data.rememberDataExportLauncher
import com.bearbones.kumalift.core.data.rememberDataImportBytesLauncher
import com.bearbones.kumalift.core.data.rememberFolderPickerLauncher
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.core.util.formatEpochToDateString
import androidx.compose.runtime.produceState
import com.bearbones.kumalift.data.export.DataBackupManager
import com.bearbones.kumalift.data.export.ImportMode
import com.bearbones.kumalift.data.export.StorageUsage
import com.bearbones.kumalift.data.repository.kumaIoDispatcher
import kotlinx.coroutines.sync.withLock
import com.bearbones.kumalift.domain.model.BackupFrequency
import com.bearbones.kumalift.features.routines.WorkoutScheduleModal
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bearbones.kumalift.core.designsystem.KumaDeleteConfirmationDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bearbones.kumalift.core.designsystem.HairlineDivider
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaLoadingIndicator
import com.bearbones.kumalift.core.designsystem.KumaLottie
import com.bearbones.kumalift.core.designsystem.KumaLottieAsset
import com.bearbones.kumalift.core.designsystem.KumaLogoMark
import com.bearbones.kumalift.core.designsystem.KumaPageTopBar
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.ai.AiSecretStore
import com.bearbones.kumalift.core.ai.rememberAiSecretStore
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.media.ProfileAvatarMedia
import com.bearbones.kumalift.core.media.ProfilePhotoCropDialog
import com.bearbones.kumalift.core.media.ProfilePhotoPreviewDialog
import com.bearbones.kumalift.core.media.rememberProfileImagePicker
import com.bearbones.kumalift.core.notification.rememberNotificationPermissionLauncher
import com.bearbones.kumalift.core.notification.rememberWorkoutReminderManager
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.domain.ai.GeminiApiClient
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.AppTheme
import com.bearbones.kumalift.domain.model.AthleteSex
import com.bearbones.kumalift.domain.model.BodyMeasurementUnit
import com.bearbones.kumalift.domain.model.DateFormatPreference
import com.bearbones.kumalift.domain.model.ExperienceLevel
import com.bearbones.kumalift.domain.model.FirstDayOfWeek
import com.bearbones.kumalift.domain.model.OneRepMaxFormula
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.core.sound.SoundEvent
import com.bearbones.kumalift.core.sound.SoundManager
import com.bearbones.kumalift.domain.model.RestTimerSoundSource
import com.bearbones.kumalift.domain.model.SoundProfile
import com.bearbones.kumalift.domain.model.SoundVolume
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.UserSettings

enum class SettingsDestination {
    MAIN,
    PROFILE,
    ACCOUNT_USERNAME,
    NOTIFICATIONS,
    WORKOUTS,
    EQUIPMENT,
    UNITS,
    LANGUAGE,
    THEME,
    WIDGET_APPEARANCE,
    EXPORT_IMPORT,
    HEALTH,
    SMARTWATCH,
    AI_ASSISTANT,
    ABOUT
}

@Composable
fun SettingsScreen(
    settingsRepository: SettingsRepository,
    databaseRepo: com.bearbones.kumalift.data.local.KumaDatabaseRepository? = null,
    workoutRepository: com.bearbones.kumalift.data.repository.WorkoutRepository? = null,
    secretStore: AiSecretStore = rememberAiSecretStore(),
    geminiClient: GeminiApiClient = remember { GeminiApiClient() },
    initialDestination: SettingsDestination = SettingsDestination.MAIN,
    onDataMutated: (resetToOnboarding: Boolean) -> Unit = {},
    onOpenAiChat: (() -> Unit)? = null,
    onNavigateBack: () -> Unit
) {
    val destinationStack = rememberSaveable(
        initialDestination,
        saver = listSaver(
            save = { stack -> stack.map { it.name } },
            restore = { saved ->
                saved.mapNotNull { name -> SettingsDestination.entries.firstOrNull { it.name == name } }
                    .ifEmpty { listOf(initialDestination) }
                    .toMutableStateList()
            }
        )
    ) { mutableStateListOf(initialDestination) }
    val currentDestination = destinationStack.lastOrNull() ?: SettingsDestination.MAIN
    var isNavigatingForward by remember { mutableStateOf(true) }
    val reducedMotion = LocalKumaReducedMotion.current

    DisposableEffect(Unit) {
        onDispose {
            SoundManager.stopSound()
        }
    }

    val popDestination: () -> Unit = {
        SoundManager.stopSound()
        isNavigatingForward = false
        if (destinationStack.size > 1) {
            destinationStack.removeAt(destinationStack.lastIndex)
        } else {
            onNavigateBack()
        }
    }

    com.bearbones.kumalift.core.navigation.KumaBackHandler(
        enabled = destinationStack.size > 1
    ) {
        SoundManager.stopSound()
        isNavigatingForward = false
        if (destinationStack.size > 1) {
            destinationStack.removeAt(destinationStack.lastIndex)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = KumaColors.CanvasLowest
    ) {
        AnimatedContent(
            targetState = currentDestination,
            transitionSpec = {
                val forward = when {
                    targetState == SettingsDestination.MAIN -> false
                    initialState == SettingsDestination.MAIN -> true
                    else -> isNavigatingForward
                }
                KumaMotion.pushTransform(forward = forward, reducedMotion = reducedMotion)
            }
        ) { destination ->
            when (destination) {
                SettingsDestination.MAIN -> {
                    SettingsMainMenu(
                        settingsRepository = settingsRepository,
                        onNavigateBack = onNavigateBack,
                        onNavigateTo = { target ->
                            if (destinationStack.lastOrNull() != target) {
                                isNavigatingForward = true
                                destinationStack.add(target)
                            }
                        }
                    )
                }
                SettingsDestination.PROFILE -> {
                    ProfileSettingsPage(
                        settingsRepository = settingsRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.ACCOUNT_USERNAME -> {
                    ChangeUsernamePage(
                        settingsRepository = settingsRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.NOTIFICATIONS -> {
                    NotificationSettingsPage(
                        settingsRepository = settingsRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.WORKOUTS -> {
                    WorkoutSettingsPage(
                        settingsRepository = settingsRepository,
                        workoutRepository = workoutRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.EQUIPMENT -> {
                    EquipmentSettingsPage(
                        settingsRepository = settingsRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.UNITS -> {
                    UnitsSettingsPage(
                        settingsRepository = settingsRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.LANGUAGE -> {
                    LanguageSettingsPage(
                        settingsRepository = settingsRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.THEME -> {
                    ThemeSettingsPage(
                        settingsRepository = settingsRepository,
                        onOpenWidgetAppearance = {
                            if (destinationStack.lastOrNull() != SettingsDestination.WIDGET_APPEARANCE) {
                                isNavigatingForward = true
                                destinationStack.add(SettingsDestination.WIDGET_APPEARANCE)
                            }
                        },
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.WIDGET_APPEARANCE -> {
                    WidgetAppearanceSettingsPage(
                        settingsRepository = settingsRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.EXPORT_IMPORT -> {
                    ExportImportDataPage(
                        settingsRepository = settingsRepository,
                        databaseRepo = databaseRepo,
                        secretStore = secretStore,
                        onDataMutated = onDataMutated,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.HEALTH -> {
                    HealthSettingsPage(
                        settingsRepository = settingsRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.SMARTWATCH -> {
                    SmartwatchSettingsPage(
                        settingsRepository = settingsRepository,
                        onNavigateBack = popDestination
                    )
                }
                SettingsDestination.AI_ASSISTANT -> {
                    AiSettingsPage(
                        settingsRepository = settingsRepository,
                        secretStore = secretStore,
                        geminiClient = geminiClient,
                        onNavigateBack = popDestination,
                        onOpenAiChat = onOpenAiChat,
                        onClearMemories = databaseRepo?.let { repo ->
                            { repo.clearAllAiMemories() }
                        }
                    )
                }
                SettingsDestination.ABOUT -> {
                    AboutSettingsPage(
                        onNavigateBack = popDestination
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsMainMenu(
    settingsRepository: SettingsRepository,
    onNavigateBack: () -> Unit,
    onNavigateTo: (SettingsDestination) -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val settings by settingsRepository.settings.collectAsState()
    val activeEquipProfile = remember(settings.equipment) { settings.equipment.effectiveActiveProfile() }
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.settingsTitle,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack,
                titleStyle = MaterialTheme.typography.titleLarge
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = KumaTheme.metrics.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                // Section: Account
                item {
                    SettingsGroupSection(title = s.accountGroupTitle) {
                        SettingsNavigationRow(
                            icon = Icons.Default.Person,
                            title = s.profileSettingsRow,
                            onClick = { onNavigateTo(SettingsDestination.PROFILE) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.AlternateEmail,
                            title = s.usernameInputLabel,
                            onClick = { onNavigateTo(SettingsDestination.ACCOUNT_USERNAME) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Notifications,
                            title = s.notificationsSettingsRow,
                            onClick = { onNavigateTo(SettingsDestination.NOTIFICATIONS) }
                        )
                    }
                }

                // Section: Preferences
                item {
                    SettingsGroupSection(title = s.preferencesGroupTitle) {
                        SettingsNavigationRow(
                            icon = Icons.Default.FitnessCenter,
                            title = s.workoutsSettingsRow,
                            onClick = { onNavigateTo(SettingsDestination.WORKOUTS) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Tune,
                            title = s.gymEquipmentSettingsRow,
                            subtitle = "${activeEquipProfile.localizedDisplayName(s)} · ${activeEquipProfile.summaryLine(s)}",
                            onClick = { onNavigateTo(SettingsDestination.EQUIPMENT) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Scale,
                            title = s.unitsSettingsRow,
                            onClick = { onNavigateTo(SettingsDestination.UNITS) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Language,
                            title = s.languageSettingsRow,
                            onClick = { onNavigateTo(SettingsDestination.LANGUAGE) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Palette,
                            title = s.themeSettingsRow,
                            onClick = { onNavigateTo(SettingsDestination.THEME) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.AutoMirrored.Filled.Send,
                            title = s.exportImportSettingsRow,
                            onClick = { onNavigateTo(SettingsDestination.EXPORT_IMPORT) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Favorite,
                            title = s.healthSettingsTitle,
                            onClick = { onNavigateTo(SettingsDestination.HEALTH) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Watch,
                            title = s.smartwatchSettingsTitle,
                            onClick = { onNavigateTo(SettingsDestination.SMARTWATCH) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            title = s.aiSettingsTitle,
                            subtitle = s.aiSettingsSubtitle,
                            onClick = { onNavigateTo(SettingsDestination.AI_ASSISTANT) }
                        )
                        SettingsDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Info,
                            title = s.aboutLicensesSettingsRow,
                            onClick = { onNavigateTo(SettingsDestination.ABOUT) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(24.dp))) }
            }
        }
    }
}

@Composable
private fun SettingsGroupSection(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalKumaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                fontSize = 17.sp
            ),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        )
        KumaCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colors.textSecondary
                        )
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsTopBar(
    title: String,
    backContentDescription: String,
    onNavigateBack: () -> Unit,
    titleStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium
) {
    KumaPageTopBar(
        title = title,
        backContentDescription = backContentDescription,
        onNavigateBack = {
            SoundManager.stopSound()
            onNavigateBack()
        },
        titleStyle = titleStyle
    )
}

@Composable
internal fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(KumaColors.SurfaceContainer)
    )
}

@Composable
private fun ProfileSettingsPage(
    settingsRepository: SettingsRepository,
    onNavigateBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()

    var nameInput by rememberSaveable(settings.profile.name) { mutableStateOf(settings.profile.name) }
    var bioInput by rememberSaveable(settings.profile.bio) { mutableStateOf(settings.profile.bio) }
    var birthdayInput by rememberSaveable(settings.profile.birthday) { mutableStateOf(settings.profile.birthday) }
    var selectedSex by rememberSaveable(
        settings.profile.sex,
        stateSaver = Saver(
            save = { it.name },
            restore = { name -> AthleteSex.entries.firstOrNull { it.name == name } ?: settings.profile.sex }
        )
    ) { mutableStateOf(settings.profile.sex) }
    var selectedGoal by rememberSaveable(
        settings.profile.goal,
        stateSaver = Saver(
            save = { it?.name ?: "" },
            restore = { name -> TrainingGoal.entries.firstOrNull { it.name == name } }
        )
    ) { mutableStateOf<TrainingGoal?>(settings.profile.goal) }
    var selectedExperience by rememberSaveable(
        settings.profile.experienceLevel,
        stateSaver = Saver(
            save = { it?.name ?: "" },
            restore = { name -> ExperienceLevel.entries.firstOrNull { it.name == name } }
        )
    ) { mutableStateOf<ExperienceLevel?>(settings.profile.experienceLevel) }
    var showScheduleModal by rememberSaveable { mutableStateOf(false) }
    var bwInput by rememberSaveable(settings.profile.bodyweightKg, settings.units.weightUnit) {
        mutableStateOf(
            settings.profile.bodyweightKg?.let { kg ->
                val disp = UnitConverters.toDisplayWeight(kg, settings.units.weightUnit)
                if (disp == disp.toLong().toDouble()) disp.toLong().toString() else disp.toString()
            } ?: ""
        )
    }
    var htInput by rememberSaveable(settings.profile.heightCm, settings.units.bodyMeasurementUnit) {
        mutableStateOf(
            settings.profile.heightCm?.let { cm ->
                val disp = UnitConverters.toDisplayLength(cm, settings.units.bodyMeasurementUnit)
                val rounded = ((disp * 10.0).toInt() + if (disp * 10.0 - (disp * 10.0).toInt() >= 0.5) 1 else 0) / 10.0
                if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
            } ?: ""
        )
    }
    var weightValidationError by remember { mutableStateOf(false) }
    var heightValidationError by remember { mutableStateOf(false) }
    var avatarUriState by rememberSaveable { mutableStateOf(settings.profile.avatarUri) }
    var showAvatarPreview by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<String?>(null) }
    val avatarFallbackInitial = nameInput.trim().ifBlank { s.athleteDefault }.take(1).ifBlank { "K" }

    val imagePicker = rememberProfileImagePicker { newPath ->
        pendingCropUri = newPath
    }

    if (showAvatarPreview) {
        ProfilePhotoPreviewDialog(
            avatarUri = avatarUriState,
            fallbackInitial = avatarFallbackInitial,
            onDismiss = { showAvatarPreview = false },
            onChangePicture = {
                showAvatarPreview = false
                imagePicker()
            }
        )
    }

    if (pendingCropUri != null) {
        ProfilePhotoCropDialog(
            imageUri = pendingCropUri!!,
            onCancel = { pendingCropUri = null },
            onConfirm = { confirmedUri ->
                avatarUriState = confirmedUri
                pendingCropUri = null
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar: Back, "Edit Profile", "Done"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KumaColors.SurfaceDim)
                    .statusBarsPadding()
                    .padding(horizontal = KumaTheme.metrics.screenHorizontalPadding, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KumaColors.SurfaceContainer)
                        .clickable(onClick = {
                            SoundManager.stopSound()
                            onNavigateBack()
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.back,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                KumaFitText(
                    text = s.editProfileTitle,
                    maxLines = 1,
                    minFontSize = 13.sp,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )

                Button(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    onClick = {
                        val validation = com.bearbones.kumalift.core.util.validateBodyMetricInputs(
                            weightRaw = bwInput,
                            heightRaw = htInput,
                            weightUnit = settings.units.weightUnit,
                            lengthUnit = settings.units.bodyMeasurementUnit
                        )
                        if (!validation.isValid) {
                            weightValidationError = validation.weightInvalid
                            heightValidationError = validation.heightInvalid
                            return@Button
                        }
                        val parsedBwKg = validation.bodyweightKg
                        val parsedHtCm = validation.heightCm
                        settingsRepository.update { current ->
                            val trimmedBirthday = birthdayInput.trim()
                            val resolvedBirthYear = com.bearbones.kumalift.domain.model.StrengthLevelEvaluator.extractBirthYear(
                                birthday = trimmedBirthday,
                                explicitBirthYear = if (trimmedBirthday == current.profile.birthday.trim()) {
                                    current.profile.birthYear
                                } else {
                                    null
                                }
                            )
                            current.copy(
                                profile = current.profile.copy(
                                    avatarUri = avatarUriState,
                                    name = nameInput.trim(),
                                    bio = bioInput.trim(),
                                    birthday = trimmedBirthday,
                                    birthYear = resolvedBirthYear,
                                    sex = selectedSex,
                                    goal = selectedGoal,
                                    experienceLevel = selectedExperience,
                                    bodyweightKg = parsedBwKg,
                                    heightCm = parsedHtCm
                                )
                            )
                        }
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    KumaFitText(
                        text = s.done,
                        maxLines = 1,
                        minFontSize = 11.sp,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .kumaKeyboardAvoidance()
                    .padding(horizontal = KumaTheme.metrics.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(10.dp)) }

                // Avatar + Change Picture
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .border(2.dp, colors.accentFill, CircleShape)
                                .clickable { showAvatarPreview = true },
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarMedia(
                                avatarUri = avatarUriState,
                                fallbackInitial = avatarFallbackInitial,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = s.changePictureButton,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.accentText,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { imagePicker() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Public profile data
                item {
                    HairlineDivider(modifier = Modifier.padding(bottom = 12.dp))
                    Text(
                        text = s.publicProfileSection,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                }

                item {
                    KumaInputField(
                        label = s.profileNameInputLabel,
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        placeholder = s.profileNamePlaceholder
                    )
                }

                item {
                    KumaInputField(
                        label = s.profileBioLabel,
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        placeholder = s.profileBioPlaceholder
                    )
                }

                // Private data
                item {
                    HairlineDivider(modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                    Text(
                        text = s.privateProfileSection,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.sexFieldLabel,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textPrimary
                            )
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AthleteSex.MALE to s.sexMale,
                                AthleteSex.FEMALE to s.sexFemale
                            ).forEach { (sex, label) ->
                                val isSelected = selectedSex == sex
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) colors.accentFill else KumaColors.SurfaceContainer
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) colors.accentFill else colors.border,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedSex = sex }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.onAccentFill else colors.textSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    KumaInputField(
                        label = s.birthdayFieldLabel,
                        value = birthdayInput,
                        onValueChange = { birthdayInput = it },
                        placeholder = s.birthdayFieldPlaceholder
                    )
                }

                item {
                    val weightUnitStr = if (settings.units.weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
                    val lengthUnit = settings.units.bodyMeasurementUnit
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                KumaInputField(
                                    label = "${s.bodyWeightMeasureLabel} ($weightUnitStr)",
                                    value = bwInput,
                                    onValueChange = {
                                        bwInput = it
                                        weightValidationError = false
                                    },
                                    placeholder = "75.0"
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                KumaInputField(
                                    label = com.bearbones.kumalift.core.util.formatBodyHeightFieldLabel(s, lengthUnit),
                                    value = htInput,
                                    onValueChange = {
                                        htInput = it
                                        heightValidationError = false
                                    },
                                    placeholder = if (lengthUnit == BodyMeasurementUnit.IN) "68.9" else "175.0"
                                )
                            }
                        }
                        com.bearbones.kumalift.core.util.resolveBodyMetricErrorHint(
                            strings = s,
                            weightInvalid = weightValidationError,
                            heightInvalid = heightValidationError,
                            lengthUnit = lengthUnit
                        )?.let { errorText ->
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.error)
                            )
                        }
                    }
                }

                // Training Goal Section
                item {
                    HairlineDivider(modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                    Text(
                        text = s.trainingGoalTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            TrainingGoal.HYPERTROPHY to s.programHypertrophy,
                            TrainingGoal.STRENGTH to s.programStrength,
                            TrainingGoal.ENDURANCE to s.programEndurance,
                            TrainingGoal.FAT_LOSS to s.programFatLoss,
                            TrainingGoal.GENERAL to s.programGeneral
                        ).forEach { (goal, label) ->
                            val isSelected = selectedGoal == goal
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.accentFill else colors.border,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedGoal = goal }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.onAccentFill else colors.textPrimary
                                        )
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = colors.onAccentFill,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Experience Level Section
                item {
                    HairlineDivider(modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
                    Text(
                        text = s.onboardingStepExp,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(ExperienceLevel.BEGINNER, s.levelBeginner, s.onboardingExpBeginnerDesc),
                            Triple(ExperienceLevel.INTERMEDIATE, s.levelIntermediate, s.onboardingExpIntermediateDesc),
                            Triple(ExperienceLevel.ADVANCED, s.levelAdvanced, s.onboardingExpAdvancedDesc)
                        ).forEach { (level, label, subtitle) ->
                            val isSelected = selectedExperience == level
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.accentFill else colors.border,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedExperience = level }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colors.onAccentFill else colors.textPrimary
                                            )
                                        )
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = if (isSelected) colors.onAccentFill.copy(alpha = 0.8f) else colors.textSecondary
                                            )
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = colors.onAccentFill,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Training Schedule Section
                item {
                    Text(
                        text = s.trainingScheduleTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        ),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(KumaColors.SurfaceContainer)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .clickable { showScheduleModal = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.trainingScheduleTitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                )
                                Text(
                                    text = s.trainingDaysSubtitle(settings.profile.trainingDaysPerWeek),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.textSecondary
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(24.dp))) }
            }
        }

        if (showScheduleModal) {
            WorkoutScheduleModal(
                settingsRepository = settingsRepository,
                onDismiss = { showScheduleModal = false }
            )
        }
    }
}

/**
 * Change Username Page matching username.jpg
 */
@Composable
private fun ChangeUsernamePage(
    settingsRepository: SettingsRepository,
    onNavigateBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()
    var usernameInput by remember { mutableStateOf(settings.profile.username) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.usernameInputLabel,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .kumaKeyboardAvoidance()
                    .padding(20.dp)
            ) {
                Text(
                    text = s.usernameInputLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(KumaColors.SurfaceContainer)
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    BasicTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(colors.accentText),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = {
                        val cleaned = usernameInput.trim().lowercase().replace(" ", "_")
                        settingsRepository.update {
                            it.copy(profile = it.profile.copy(username = cleaned))
                        }
                        onNavigateBack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(s.updateButton, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp))
                }

                Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(8.dp)))
            }
        }
    }
}

/**
 * Push Notifications Page matching notifcation.jpg + Workout Reminders & Battery Optimization
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun NotificationSettingsPage(
    settingsRepository: SettingsRepository,
    onNavigateBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()
    val workoutReminderManager = rememberWorkoutReminderManager()
    var showCustomTimeDialog by remember { mutableStateOf(false) }
    var hasPostNotificationPermission by remember {
        mutableStateOf(workoutReminderManager.hasNotificationPermission())
    }
    var hasFullScreenIntentPermission by remember {
        mutableStateOf(workoutReminderManager.hasFullScreenIntentPermission())
    }
    var hasExactAlarmPermission by remember {
        mutableStateOf(workoutReminderManager.hasExactAlarmPermission())
    }
    var isCustomPreviewPlaying by remember { mutableStateOf(false) }
    var customSoundError by remember { mutableStateOf<String?>(null) }
    var audioBlockReason by remember(settings.notifications.soundProfile) {
        mutableStateOf(
            com.bearbones.kumalift.core.sound.PlatformSoundPlayer.getAudioBlockReason(settings.notifications.soundProfile)
        )
    }

    com.bearbones.kumalift.core.navigation.KumaBackHandler(enabled = true) {
        SoundManager.stopSound()
        isCustomPreviewPlaying = false
        onNavigateBack()
    }

    // Dynamic sync on resume: automatically dismisses or restores the warning card
    // when returning from system notification settings.
    LifecycleResumeEffect(workoutReminderManager) {
        val currentPermission = workoutReminderManager.hasNotificationPermission()
        hasPostNotificationPermission = currentPermission
        hasFullScreenIntentPermission = workoutReminderManager.hasFullScreenIntentPermission()
        hasExactAlarmPermission = workoutReminderManager.hasExactAlarmPermission()
        audioBlockReason = com.bearbones.kumalift.core.sound.PlatformSoundPlayer.getAudioBlockReason(settings.notifications.soundProfile)
        if (currentPermission && settings.notifications.workoutReminders) {
            workoutReminderManager.syncSettings(settings.notifications, settings.appearance.language)
        }
        onPauseOrDispose {
            SoundManager.stopSound()
            isCustomPreviewPlaying = false
        }
    }

    DisposableEffect(Unit) {
        SoundManager.onPlaybackStopped = {
            isCustomPreviewPlaying = false
        }
        onDispose {
            SoundManager.stopSound()
            SoundManager.onPlaybackStopped = null
            isCustomPreviewPlaying = false
        }
    }

    val requestNotificationPermission = rememberNotificationPermissionLauncher { granted ->
        hasPostNotificationPermission = granted
        if (granted) {
            settingsRepository.update {
                it.copy(notifications = it.notifications.copy(workoutReminders = true))
            }
            workoutReminderManager.syncSettings(settings.notifications.copy(workoutReminders = true), settings.appearance.language)
        }
    }

    val audioPickerLauncher = rememberAudioPickerLauncher(strings = s) { fileName, localPath, errorMsg ->
        if (errorMsg != null) {
            customSoundError = errorMsg
        } else if (fileName != null && localPath != null) {
            customSoundError = null
            settingsRepository.update {
                it.copy(
                    notifications = it.notifications.copy(
                        restTimerSoundSource = RestTimerSoundSource.CUSTOM,
                        customRestTimerSoundPath = localPath,
                        customRestTimerSoundName = fileName
                    )
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.notificationsSettingsRow,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack,
                titleStyle = MaterialTheme.typography.titleLarge
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = rememberKumaBottomScrollClearance(24.dp)),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val showNotifPermBanner = !hasPostNotificationPermission && (
                    settings.notifications.workoutReminders ||
                        settings.notifications.restTimerAlert ||
                        settings.notifications.ongoingWorkout
                    )
                val showFsiBanner = !hasFullScreenIntentPermission && settings.notifications.restTimerAlert
                val showExactAlarmBanner = !hasExactAlarmPermission && (
                    settings.notifications.restTimerAlert ||
                        settings.notifications.workoutReminders
                    )
                if (showNotifPermBanner || showFsiBanner || showExactAlarmBanner) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (showNotifPermBanner) {
                                SettingsPermissionWarningCard(
                                    title = s.notificationPermissionRequiredTitle,
                                    body = s.notificationPermissionRequiredBody,
                                    actionLabel = s.openNotificationSettingsButton,
                                    onActionClick = { workoutReminderManager.openNotificationSettings() }
                                )
                            }
                            if (showFsiBanner) {
                                SettingsPermissionWarningCard(
                                    title = s.timerFullScreenPermissionTitle,
                                    body = s.timerFullScreenPermissionBody,
                                    actionLabel = s.timerOpenSpecialPermissionAction,
                                    onActionClick = { workoutReminderManager.openFullScreenIntentSettings() }
                                )
                            }
                            if (showExactAlarmBanner) {
                                SettingsPermissionWarningCard(
                                    title = s.timerOpenExactAlarmSettingsTitle,
                                    body = s.timerOpenExactAlarmSettingsBody,
                                    actionLabel = s.timerOpenSpecialPermissionAction,
                                    onActionClick = { workoutReminderManager.openExactAlarmSettings() }
                                )
                            }
                        }
                    }
                }

                // General section matching notifcation.jpg (omitting 'Follows' per red X)
                item {
                    Text(
                        text = s.generalSectionTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                }

                item {
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 1. Sound Profile Selector
                            UnitOptionGroup(
                                title = s.soundProfileTitle,
                                options = listOf(
                                    SoundProfile.KUMA to s.soundProfileKuma,
                                    SoundProfile.SILENT_VIBRATE to s.soundProfileSilentVibrate,
                                    SoundProfile.SILENT to s.soundProfileSilent
                                ),
                                selected = settings.notifications.soundProfile,
                                onSelect = { profile ->
                                    SoundManager.stopSound()
                                    isCustomPreviewPlaying = false
                                    settingsRepository.update {
                                        it.copy(notifications = it.notifications.copy(soundProfile = profile))
                                    }
                                    workoutReminderManager.syncSettings(
                                        settings.notifications.copy(soundProfile = profile),
                                        settings.appearance.language
                                    )
                                }
                            )

                            SettingsDivider()

                            // 2. In-App Sound Volume Slider (multiples of 10, default 50%)
                            var draftVolume by remember(settings.notifications.soundVolume) {
                                mutableStateOf(settings.notifications.soundVolume)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.soundVolumeTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = s.soundVolumeSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Text(
                                        text = if (draftVolume == 0) "0% (${s.soundProfileSilent})" else "$draftVolume%",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (draftVolume == 0) colors.textSecondary else colors.accentText
                                    )
                                }

                                Slider(
                                    value = draftVolume.toFloat(),
                                    onValueChange = { newVal ->
                                        val snapped = (((newVal + 5f) / 10f).toInt() * 10).coerceIn(0, 100)
                                        if (snapped != draftVolume) {
                                            draftVolume = snapped
                                            SoundManager.updateActiveVolume(snapped)
                                            if (snapped == 0) {
                                                isCustomPreviewPlaying = false
                                            }
                                        }
                                    },
                                    valueRange = 0f..100f,
                                    steps = 9,
                                    onValueChangeFinished = {
                                        val finalVol = draftVolume
                                        if (finalVol != settings.notifications.soundVolume) {
                                            settingsRepository.update {
                                                it.copy(notifications = it.notifications.copy(soundVolume = finalVol))
                                            }
                                        }
                                        audioBlockReason = com.bearbones.kumalift.core.sound.PlatformSoundPlayer
                                            .getAudioBlockReason(settings.notifications.soundProfile)
                                        if (finalVol <= 0) {
                                            SoundManager.stopSound()
                                            isCustomPreviewPlaying = false
                                        } else if (!isCustomPreviewPlaying) {
                                            SoundManager.previewSound(
                                                com.bearbones.kumalift.core.sound.SoundEvent.TICK,
                                                finalVol,
                                                settings.notifications.soundProfile
                                            )
                                        }
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.accentFill,
                                        activeTrackColor = colors.accentFill,
                                        inactiveTrackColor = colors.surfaceVariant,
                                        activeTickColor = colors.surfaceBright,
                                        inactiveTickColor = colors.textSecondary.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("0%", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    Text("50%", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    Text("100%", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }

                                val blockWarningText = when (audioBlockReason) {
                                    com.bearbones.kumalift.core.sound.AudioBlockReason.SOUND_PROFILE_MUTED -> s.audioBlockedSoundProfile
                                    com.bearbones.kumalift.core.sound.AudioBlockReason.DEVICE_STREAMS_ZERO -> s.audioBlockedDeviceStreamsZero
                                    com.bearbones.kumalift.core.sound.AudioBlockReason.NONE -> null
                                }
                                if (blockWarningText != null && draftVolume > 0) {
                                    Text(
                                        text = blockWarningText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = colors.warning,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.warning.copy(alpha = 0.12f))
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            SettingsDivider()

                            // 2b. Rest Timer Sound Source Selector
                            UnitOptionGroup(
                                title = s.restTimerSoundSourceTitle,
                                options = listOf(
                                    RestTimerSoundSource.BUILTIN to s.restTimerSoundBuiltin,
                                    RestTimerSoundSource.SYSTEM_DEFAULT to s.restTimerSoundSystemDefault,
                                    RestTimerSoundSource.CUSTOM to s.restTimerSoundCustom
                                ),
                                selected = settings.notifications.restTimerSoundSource,
                                onSelect = { source ->
                                    SoundManager.stopSound()
                                    isCustomPreviewPlaying = false
                                    settingsRepository.update {
                                        it.copy(notifications = it.notifications.copy(restTimerSoundSource = source))
                                    }
                                }
                            )

                            KumaAnimatedVisibility(visible = settings.notifications.restTimerSoundSource == RestTimerSoundSource.CUSTOM) {
                                val customFileName = settings.notifications.customRestTimerSoundName
                                val customFilePath = settings.notifications.customRestTimerSoundPath

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceVariant.copy(alpha = 0.5f))
                                        .border(1.dp, colors.surfaceVariant, RoundedCornerShape(12.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!customFileName.isNullOrBlank() && !customFilePath.isNullOrBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accentFill.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MusicNote,
                                                    contentDescription = null,
                                                    tint = colors.accentText,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = customFileName,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.textPrimary
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = s.customSoundReady,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        color = colors.accentText,
                                                        fontSize = 11.sp
                                                    )
                                                )
                                            }

                                            var showDeleteCustomSoundDialog by remember { mutableStateOf(false) }
                                            if (showDeleteCustomSoundDialog) {
                                                KumaDeleteConfirmationDialog(
                                                    title = s.removeCustomSoundConfirmTitle,
                                                    message = s.removeCustomSoundConfirmMessage,
                                                    confirmText = s.delete,
                                                    cancelText = s.cancel,
                                                    onConfirm = {
                                                        showDeleteCustomSoundDialog = false
                                                        deleteCustomAudioFile(customFilePath)
                                                        SoundManager.stopSound()
                                                        isCustomPreviewPlaying = false
                                                        settingsRepository.update {
                                                            it.copy(
                                                                notifications = it.notifications.copy(
                                                                    restTimerSoundSource = RestTimerSoundSource.BUILTIN,
                                                                    customRestTimerSoundPath = null,
                                                                    customRestTimerSoundName = null
                                                                )
                                                            )
                                                        }
                                                    },
                                                    onDismiss = { showDeleteCustomSoundDialog = false }
                                                )
                                            }
                                            IconButton(
                                                onClick = { showDeleteCustomSoundDialog = true },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = s.removeCustomSound,
                                                    tint = KumaColors.ErrorRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isCustomPreviewPlaying) colors.accentFill else KumaColors.SurfaceDim)
                                                    .clickable {
                                                        audioBlockReason = com.bearbones.kumalift.core.sound.PlatformSoundPlayer
                                                            .getAudioBlockReason(settings.notifications.soundProfile)
                                                        if (isCustomPreviewPlaying) {
                                                            SoundManager.stopSound()
                                                            isCustomPreviewPlaying = false
                                                        } else {
                                                            isCustomPreviewPlaying = SoundManager.previewCustomSound(
                                                                customFilePath,
                                                                settings.notifications.soundVolume,
                                                                settings.notifications.soundProfile
                                                            )
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isCustomPreviewPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                        contentDescription = null,
                                                        tint = if (isCustomPreviewPlaying) colors.onAccentFill else colors.accentText,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    KumaFitText(
                                                        text = if (isCustomPreviewPlaying) s.customSoundPlaying else s.previewSoundsTitle,
                                                        maxLines = 1,
                                                        minFontSize = 10.sp,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            color = if (isCustomPreviewPlaying) colors.onAccentFill else colors.textPrimary,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    )
                                                }
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(KumaColors.SurfaceDim)
                                                    .clickable {
                                                        SoundManager.stopSound()
                                                        isCustomPreviewPlaying = false
                                                        audioPickerLauncher()
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.FolderOpen,
                                                        contentDescription = null,
                                                        tint = colors.textPrimary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    KumaFitText(
                                                        text = s.replaceCustomSound,
                                                        maxLines = 1,
                                                        minFontSize = 10.sp,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            color = colors.textPrimary,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = s.customSoundNoFileSelected,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.textPrimary
                                                )
                                            )
                                            Text(
                                                text = s.customSoundSupportedFormats,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = colors.textSecondary
                                                )
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Button(
                                                onClick = {
                                                    customSoundError = null
                                                    audioPickerLauncher()
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.accentFill,
                                                    contentColor = colors.onAccentFill
                                                ),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.UploadFile,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = s.uploadCustomSound,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    if (customSoundError != null) {
                                        Text(
                                            text = customSoundError ?: "",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = KumaColors.ErrorRed,
                                                fontWeight = FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }
                            KumaAnimatedVisibility(visible = settings.notifications.restTimerSoundSource == RestTimerSoundSource.SYSTEM_DEFAULT) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceVariant)
                                        .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                        .clickable {
                                            audioBlockReason = com.bearbones.kumalift.core.sound.PlatformSoundPlayer
                                                .getAudioBlockReason(settings.notifications.soundProfile)
                                            SoundManager.previewSystemDefaultSound(
                                                settings.notifications.soundVolume,
                                                settings.notifications.soundProfile
                                            )
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = colors.accentText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${s.previewSoundsTitle} (${s.restTimerSoundSystemDefault})",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }

                            SettingsDivider()

                            // 3. In-App Audio Feedback switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.inAppSoundAlertsTitle,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        text = s.inAppSoundAlertsSubtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = colors.textSecondary
                                        )
                                    )
                                }
                                Switch(
                                    checked = settings.logging.soundAlerts,
                                    onCheckedChange = { checked ->
                                        settingsRepository.update {
                                            it.copy(logging = it.logging.copy(soundAlerts = checked))
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.accentText,
                                        checkedTrackColor = colors.accentText.copy(alpha = 0.35f)
                                    )
                                )
                            }

                            SettingsDivider()

                            // 4. Rest Timer Notification in Background switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.restTimerHeader,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        text = s.restTimerChannelDescription,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = colors.textSecondary
                                        )
                                    )
                                }
                                Switch(
                                    checked = settings.notifications.restTimerAlert,
                                    onCheckedChange = { checked ->
                                        settingsRepository.update {
                                            it.copy(notifications = it.notifications.copy(restTimerAlert = checked))
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.accentText,
                                        checkedTrackColor = colors.accentText.copy(alpha = 0.35f)
                                    )
                                )
                            }

                            SettingsDivider()

                            // 5. Tick during last 3 seconds switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.countdownTicksTitle,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        text = s.countdownTicksSubtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = colors.textSecondary
                                        )
                                    )
                                }
                                Switch(
                                    checked = settings.notifications.countdownBeeps,
                                    onCheckedChange = { checked ->
                                        settingsRepository.update {
                                            it.copy(notifications = it.notifications.copy(countdownBeeps = checked))
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.accentText,
                                        checkedTrackColor = colors.accentText.copy(alpha = 0.35f)
                                    )
                                )
                            }

                            SettingsDivider()

                            // 6. Ongoing Workout Notification switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.ongoingWorkoutNotifTitle,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        text = s.ongoingWorkoutNotifSubtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = colors.textSecondary
                                        )
                                    )
                                }
                                Switch(
                                    checked = settings.notifications.ongoingWorkout,
                                    onCheckedChange = { checked ->
                                        settingsRepository.update {
                                            it.copy(notifications = it.notifications.copy(ongoingWorkout = checked))
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.accentText,
                                        checkedTrackColor = colors.accentText.copy(alpha = 0.35f)
                                    )
                                )
                            }

                            SettingsDivider()

                            // 7. Preview Sounds Row
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = s.previewSoundsTitle,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = s.previewSoundsSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.textSecondary
                                    )
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                val previewSoundsList = listOf(
                                    s.soundPreviewRestEnd to SoundEvent.REST_END,
                                    s.soundPreviewTick to SoundEvent.TICK,
                                    s.soundPreviewSetDone to SoundEvent.SET_DONE,
                                    s.soundPreviewPr to SoundEvent.PR,
                                    s.soundPreviewWorkoutDone to SoundEvent.WORKOUT_DONE,
                                    s.soundPreviewReminder to SoundEvent.REMINDER,
                                    s.soundPreviewError to SoundEvent.ERROR
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    previewSoundsList.forEach { (label, event) ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.surfaceVariant)
                                                .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    audioBlockReason = com.bearbones.kumalift.core.sound.PlatformSoundPlayer
                                                        .getAudioBlockReason(settings.notifications.soundProfile)
                                                    SoundManager.previewSound(
                                                        event,
                                                        settings.notifications.soundVolume,
                                                        settings.notifications.soundProfile
                                                    )
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = label,
                                                tint = colors.accentText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = colors.textPrimary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Workout Reminders & Battery Optimization
                item {
                    Text(
                        text = s.dailyWorkoutReminderTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                }

                item {
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.dailyWorkoutReminderTitle,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Text(
                                        text = s.dailyWorkoutReminderSubtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = colors.textSecondary
                                        )
                                    )
                                }
                                Switch(
                                    checked = settings.notifications.workoutReminders,
                                    onCheckedChange = { enabled ->
                                        if (enabled && !workoutReminderManager.hasNotificationPermission()) {
                                            requestNotificationPermission()
                                        } else {
                                            settingsRepository.update {
                                                it.copy(notifications = it.notifications.copy(workoutReminders = enabled))
                                            }
                                            workoutReminderManager.syncSettings(settings.notifications.copy(workoutReminders = enabled), settings.appearance.language)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.accentText,
                                        checkedTrackColor = colors.accentText.copy(alpha = 0.35f)
                                    )
                                )
                            }

                            KumaAnimatedVisibility(visible = settings.notifications.workoutReminders) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                SettingsDivider()

                                // Time selector presets + Custom
                                Text(
                                    text = s.reminderTimeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                                )
                                val presets = listOf("06:00", "07:00", "17:00", "18:30", "20:00")
                                val isCustomTime = !presets.contains(settings.notifications.reminderTime)

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    presets.forEach { timeStr ->
                                        val isSelected = settings.notifications.reminderTime == timeStr
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSelected) colors.accentFill else KumaColors.SurfaceContainer
                                                )
                                                .clickable {
                                                    settingsRepository.update {
                                                        it.copy(notifications = it.notifications.copy(reminderTime = timeStr))
                                                    }
                                                    workoutReminderManager.syncSettings(settings.notifications.copy(reminderTime = timeStr), settings.appearance.language)
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = timeStr,
                                                maxLines = 1,
                                                softWrap = false,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) colors.onAccentFill else colors.textSecondary,
                                                    fontSize = 11.sp
                                                )
                                            )
                                        }
                                    }

                                    // Custom button/pill
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isCustomTime) colors.accentFill else KumaColors.SurfaceContainer
                                            )
                                            .clickable { showCustomTimeDialog = true }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (isCustomTime) "${settings.notifications.reminderTime} (${s.custom})" else "${s.custom}...",
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isCustomTime) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isCustomTime) colors.onAccentFill else colors.textSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }

                                // Days selector
                                Text(
                                    text = s.activeDaysLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val daysLabels = s.daysMondayStart.mapIndexed { idx, dayName ->
                                        (idx + 1) to dayName.take(1)
                                    }
                                    daysLabels.forEach { (dayInt, label) ->
                                        val isDayActive = settings.notifications.reminderDays.contains(dayInt)
                                        val dayCircleSize = if (KumaTheme.metrics.isUltraCompact) 30.dp else 34.dp
                                        Box(
                                            modifier = Modifier
                                                .size(dayCircleSize)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isDayActive) colors.accentFill else KumaColors.SurfaceContainer
                                                )
                                                .clickable {
                                                    val newDays = if (isDayActive) {
                                                        settings.notifications.reminderDays - dayInt
                                                    } else {
                                                        settings.notifications.reminderDays + dayInt
                                                    }
                                                    settingsRepository.update {
                                                        it.copy(notifications = it.notifications.copy(reminderDays = newDays))
                                                    }
                                                    workoutReminderManager.syncSettings(settings.notifications.copy(reminderDays = newDays), settings.appearance.language)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            KumaFitText(
                                                text = label,
                                                maxLines = 1,
                                                minFontSize = 9.sp,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDayActive) colors.onAccentFill else colors.textSecondary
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


                item { Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(24.dp))) }
            }
        }
    }

    // Custom Time Picker Dialog (Redesigned per contohtampilancustomreminder.jpg with flexible 00-59 minute keypad)
    if (showCustomTimeDialog) {
        val initialParts = settings.notifications.reminderTime.split(":")
        var selectedHour by remember { mutableStateOf(initialParts.getOrNull(0)?.toIntOrNull() ?: 17) }
        var selectedMinute by remember { mutableStateOf(initialParts.getOrNull(1)?.toIntOrNull() ?: 0) }
        var isEditingHour by remember { mutableStateOf(true) }
        var hourInputBuffer by remember { mutableStateOf("") }
        var minuteInputBuffer by remember { mutableStateOf("") }

        KumaAlertDialog(
            onDismissRequest = { showCustomTimeDialog = false },
            modifier = Modifier.imePadding(),
            containerColor = KumaColors.SurfaceContainerLow,
            title = {
                Text(
                    text = s.selectCustomReminderTimeTitle,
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
                    // Large Hours : Minutes Display matching contohtampilancustomreminder.jpg
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 228.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Hours Box
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    isEditingHour = true
                                    hourInputBuffer = ""
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isEditingHour) colors.accentFill.copy(alpha = 0.15f) else KumaColors.SurfaceContainer)
                                    .border(
                                        width = if (isEditingHour) 2.dp else 1.dp,
                                        color = if (isEditingHour) colors.accentFill else KumaColors.BorderDefault,
                                        shape = RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                KumaFitText(
                                    text = selectedHour.toString().padStart(2, '0'),
                                    maxLines = 1,
                                    minFontSize = 24.sp,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isEditingHour) colors.accentText else colors.textPrimary
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = s.hoursLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isEditingHour) colors.accentText else KumaColors.TextMuted,
                                    fontWeight = if (isEditingHour) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        }

                        Text(
                            text = ":",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            ),
                            modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 18.dp)
                        )

                        // Minutes Box
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    isEditingHour = false
                                    minuteInputBuffer = ""
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (!isEditingHour) colors.accentFill.copy(alpha = 0.15f) else KumaColors.SurfaceContainer)
                                    .border(
                                        width = if (!isEditingHour) 2.dp else 1.dp,
                                        color = if (!isEditingHour) colors.accentFill else KumaColors.BorderDefault,
                                        shape = RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                KumaFitText(
                                    text = selectedMinute.toString().padStart(2, '0'),
                                    maxLines = 1,
                                    minFontSize = 24.sp,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isEditingHour) colors.accentText else colors.textPrimary
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = s.minutesLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (!isEditingHour) colors.accentText else KumaColors.TextMuted,
                                    fontWeight = if (!isEditingHour) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Numeric Keypad matching contohtampilancustomreminder.jpg
                    val keys = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("00", "0", "DEL")
                    )

                    keys.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 260.dp)
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KumaColors.SurfaceContainer)
                                        .clickable {
                                            when (key) {
                                                "DEL" -> {
                                                    if (isEditingHour) {
                                                        hourInputBuffer = ""
                                                        selectedHour = 0
                                                    } else {
                                                        minuteInputBuffer = ""
                                                        selectedMinute = 0
                                                    }
                                                }
                                                "00" -> {
                                                    if (isEditingHour) {
                                                        selectedHour = 0
                                                        isEditingHour = false
                                                        minuteInputBuffer = ""
                                                    } else {
                                                        selectedMinute = 0
                                                    }
                                                }
                                                else -> {
                                                    val digit = key.toIntOrNull() ?: 0
                                                    if (isEditingHour) {
                                                        val newBuf = (hourInputBuffer + digit).takeLast(2)
                                                        hourInputBuffer = newBuf
                                                        val parsed = newBuf.toIntOrNull() ?: digit
                                                        selectedHour = minOf(23, parsed)
                                                        if (newBuf.length >= 2 || parsed >= 3) {
                                                            isEditingHour = false
                                                            minuteInputBuffer = ""
                                                        }
                                                    } else {
                                                        val newBuf = (minuteInputBuffer + digit).takeLast(2)
                                                        minuteInputBuffer = newBuf
                                                        val parsed = newBuf.toIntOrNull() ?: digit
                                                        selectedMinute = minOf(59, parsed)
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (key == "DEL") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleMedium.copy(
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
            },
            confirmButton = {
                Button(
                    onClick = {
                        val formatted = "${selectedHour.toString().padStart(2, '0')}:${selectedMinute.toString().padStart(2, '0')}"
                        settingsRepository.update {
                            it.copy(notifications = it.notifications.copy(reminderTime = formatted))
                        }
                        workoutReminderManager.syncSettings(settings.notifications.copy(reminderTime = formatted), settings.appearance.language)
                        showCustomTimeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = s.save, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimeDialog = false }) {
                    Text(text = s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutSettingsPage(
    settingsRepository: SettingsRepository,
    workoutRepository: com.bearbones.kumalift.data.repository.WorkoutRepository? = null,
    onNavigateBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.workoutsSettingsRow,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = KumaTheme.metrics.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                item {
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Default Rest Timer
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.defaultRestTimeLabel,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                val sec = settings.logging.restTimerDefaultSec
                                val mins = sec / 60
                                val rem = sec % 60
                                val restSummary = when {
                                    rem == 0 && mins > 0 -> "$mins ${s.minAbbrev}"
                                    mins == 0 -> s.secondsShort(rem)
                                    else -> "$mins${s.minAbbrev} ${s.secondsShort(rem)}"
                                }
                                Text(
                                    text = restSummary,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.accentText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(60 to s.secondsShort(60), 90 to s.secondsShort(90), 120 to s.secondsShort(120), 180 to "3 ${s.minAbbrev}").forEach { (sec, label) ->
                                    val isSelected = settings.logging.restTimerDefaultSec == sec
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) colors.accentFill else KumaColors.SurfaceContainer
                                            )
                                            .clickable {
                                                settingsRepository.update {
                                                    it.copy(logging = it.logging.copy(restTimerDefaultSec = sec))
                                                }
                                            }
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        KumaFitText(
                                            text = label,
                                            maxLines = 1,
                                            minFontSize = 8.5.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colors.onAccentFill else colors.textSecondary
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            // First day of the week
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                            ) {
                                Text(
                                    text = s.firstDayOfWeekTitle,
                                    modifier = Modifier.padding(end = 4.dp),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        FirstDayOfWeek.MONDAY to s.dayNamesShort[0],
                                        FirstDayOfWeek.SATURDAY to s.dayNamesShort[5],
                                        FirstDayOfWeek.SUNDAY to s.dayNamesShort[6]
                                    ).forEach { (day, label) ->
                                        val isSel = settings.units.firstDayOfWeek == day
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) colors.accentFill else KumaColors.SurfaceContainer)
                                                .clickable {
                                                    settingsRepository.update {
                                                        it.copy(units = it.units.copy(firstDayOfWeek = day))
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                softWrap = false,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) colors.onAccentFill else colors.textSecondary
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Toggles from workoutsettings.jpg
                item {
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Keep Awake During Workout
                            WorkoutSettingToggle(
                                title = s.keepAwakeTitle,
                                description = s.keepAwakeSubtitle,
                                isChecked = settings.logging.keepScreenOn,
                                onCheckedChange = { chk ->
                                    settingsRepository.update {
                                        it.copy(logging = it.logging.copy(keepScreenOn = chk))
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            // Plate Calculator
                            WorkoutSettingToggle(
                                title = s.plateCalculatorTitle,
                                description = s.plateCalculatorSubtitle,
                                isChecked = settings.logging.plateCalculatorEnabled,
                                onCheckedChange = { chk ->
                                    settingsRepository.update {
                                        it.copy(logging = it.logging.copy(plateCalculatorEnabled = chk))
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            // RPE Tracking
                            WorkoutSettingToggle(
                                title = s.rpeOptionTitle,
                                description = s.rpeOptionSubtitle,
                                isChecked = settings.logging.trackIntensity,
                                onCheckedChange = { chk ->
                                    settingsRepository.update {
                                        it.copy(logging = it.logging.copy(trackIntensity = chk))
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            // Smart Superset Scrolling
                            WorkoutSettingToggle(
                                title = s.smartSupersetTitle,
                                description = s.smartSupersetSubtitle,
                                isChecked = settings.logging.smartSupersetScrolling,
                                onCheckedChange = { chk ->
                                    settingsRepository.update {
                                        it.copy(logging = it.logging.copy(smartSupersetScrolling = chk))
                                    }
                                }
                            )


                            // Auto-start Rest Timer
                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            WorkoutSettingToggle(
                                title = s.autoRestTimerTitle,
                                description = s.autoRestTimerSubtitle,
                                isChecked = settings.logging.restTimerAutoStart,
                                onCheckedChange = { chk ->
                                    settingsRepository.update {
                                        it.copy(logging = it.logging.copy(restTimerAutoStart = chk))
                                    }
                                }
                            )

                            // Confirm Before Finish
                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            WorkoutSettingToggle(
                                title = s.confirmFinishTitle,
                                description = s.confirmFinishSubtitle,
                                isChecked = settings.logging.confirmFinish,
                                onCheckedChange = { chk ->
                                    settingsRepository.update {
                                        it.copy(logging = it.logging.copy(confirmFinish = chk))
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.staleWorkoutHoursLabel,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Text(
                                    text = "${settings.logging.staleWorkoutHours} ${s.hourAbbrev}",
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.accentText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = s.staleWorkoutHoursSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.textSecondary
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(4, 6, 12, 24).forEach { hours ->
                                    val isSelected = settings.logging.staleWorkoutHours == hours
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) colors.accentFill else KumaColors.SurfaceContainer
                                            )
                                            .clickable {
                                                settingsRepository.update {
                                                    it.copy(logging = it.logging.copy(staleWorkoutHours = hours))
                                                }
                                            }
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        KumaFitText(
                                            text = "$hours ${s.hourAbbrev}",
                                            maxLines = 1,
                                            minFontSize = 9.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colors.onAccentFill else colors.textSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Calculations & 1RM Analytics Card
                item {
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = s.calculationsHeader,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = s.estimated1RmFormulaTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    OneRepMaxFormula.EPLEY to "Epley",
                                    OneRepMaxFormula.BRZYCKI to "Brzycki",
                                    OneRepMaxFormula.LOMBARDI to "Lombardi",
                                    OneRepMaxFormula.OCONNER to "O'Conner"
                                ).forEach { (formula, name) ->
                                    val isSel = settings.calculations.oneRepMaxFormula == formula
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) colors.accentFill else KumaColors.SurfaceContainer)
                                            .clickable {
                                                settingsRepository.update {
                                                    it.copy(calculations = it.calculations.copy(oneRepMaxFormula = formula))
                                                }
                                                coroutineScope.launch(Dispatchers.Default) {
                                                    workoutRepository?.recomputeDerivedStats()
                                                }
                                            }
                                            .padding(horizontal = 4.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        KumaFitText(
                                            text = name,
                                            maxLines = 1,
                                            minFontSize = 8.5.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) colors.onAccentFill else colors.textSecondary
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            // Max Reps for 1RM Estimate
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = s.maxRepsFor1RmTitle,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(5, 8, 10, 12).forEach { maxReps ->
                                        val isSel = settings.calculations.maxRepsForEstimate == maxReps
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) colors.accentFill else KumaColors.SurfaceContainer)
                                                .clickable {
                                                    settingsRepository.update {
                                                        it.copy(calculations = it.calculations.copy(maxRepsForEstimate = maxReps))
                                                    }
                                                    coroutineScope.launch(Dispatchers.Default) {
                                                        workoutRepository?.recomputeDerivedStats()
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "$maxReps",
                                                maxLines = 1,
                                                softWrap = false,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) colors.onAccentFill else colors.textSecondary
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            // Count warm-up sets in volume
                            WorkoutSettingToggle(
                                title = s.countWarmupInVolumeTitle,
                                description = s.countWarmupInVolumeSubtitle,
                                isChecked = settings.calculations.includeWarmupInVolume,
                                onCheckedChange = { chk ->
                                    settingsRepository.update {
                                        it.copy(calculations = it.calculations.copy(includeWarmupInVolume = chk))
                                    }
                                    coroutineScope.launch(Dispatchers.Default) {
                                        workoutRepository?.recomputeDerivedStats()
                                    }
                                }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(24.dp))) }
            }
        }
    }
}

@Composable
private fun WorkoutSettingToggle(
    title: String,
    description: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalKumaColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary
                )
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.accentText,
                checkedTrackColor = colors.accentText.copy(alpha = 0.35f)
            )
        )
    }
}

@Composable
private fun UnitsSettingsPage(
    settingsRepository: SettingsRepository,
    onNavigateBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.selectUnitsTitle,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = KumaTheme.metrics.screenHorizontalPadding, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Weight (kg / lbs)
                UnitOptionGroup(
                    title = s.weightUnitTitle,
                    options = listOf(WeightUnit.KG to s.unitKg, WeightUnit.LB to s.unitLb),
                    selected = settings.units.weightUnit,
                    onSelect = { unit ->
                        settingsRepository.update {
                            it.copy(units = it.units.copy(weightUnit = unit))
                        }
                    }
                )

                // Body Measurements (cm / in)
                UnitOptionGroup(
                    title = s.sizeUnitTitle,
                    options = listOf(BodyMeasurementUnit.CM to s.sizeUnitCm, BodyMeasurementUnit.IN to s.sizeUnitIn),
                    selected = settings.units.bodyMeasurementUnit,
                    onSelect = { unit ->
                        settingsRepository.update {
                            it.copy(units = it.units.copy(bodyMeasurementUnit = unit))
                        }
                    }
                )

                // Date Format
                UnitOptionGroup(
                    title = s.dateFormatTitle,
                    options = listOf(
                        DateFormatPreference.SYSTEM to s.dateFormatAutoLabel,
                        DateFormatPreference.DMY to s.dateFormatDmyLabel,
                        DateFormatPreference.MDY to s.dateFormatMdyLabel,
                        DateFormatPreference.YMD to s.dateFormatYmdLabel
                    ),
                    selected = settings.units.dateFormat,
                    onSelect = { pref ->
                        settingsRepository.update {
                            it.copy(units = it.units.copy(dateFormat = pref))
                        }
                    }
                )

                Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(12.dp)))
            }
        }
    }
}

@Composable
fun <T> UnitOptionGroup(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalKumaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { (option, label) ->
                val isSelected = option == selected
                val segmentWeight = label.length.coerceAtLeast(10).toFloat()
                Box(
                    modifier = Modifier
                        .weight(segmentWeight)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) colors.accentFill else Color.Transparent
                        )
                        .clickable { onSelect(option) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    KumaFitText(
                        text = label,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        minFontSize = 8.5.sp,
                        preventMidWordBreak = true,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.onAccentFill else colors.textSecondary
                        )
                    )
                }
            }
        }
    }
}

/**
 * Language Settings Page
 */
@Composable
private fun LanguageSettingsPage(
    settingsRepository: SettingsRepository,
    onNavigateBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.languageSettingsRow,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(
                    Triple(AppLanguage.SYSTEM, s.systemLanguageTitle, s.systemLanguageSubtitle),
                    Triple(AppLanguage.ID, s.indonesianLanguage, s.indonesianLanguageSubtitle),
                    Triple(AppLanguage.EN, s.englishLanguage, s.englishLanguageSubtitle)
                ).forEach { (lang, title, desc) ->
                    val isSelected = settings.appearance.language == lang
                    KumaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                settingsRepository.update {
                                    it.copy(appearance = it.appearance.copy(language = lang))
                                }
                            },
                        borderColor = if (isSelected) colors.accentText else colors.border
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) colors.accentText else colors.textPrimary
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = colors.accentText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(12.dp)))
            }
        }
    }
}

@Composable
private fun ThemeSettingsPage(
    settingsRepository: SettingsRepository,
    onOpenWidgetAppearance: () -> Unit = {},
    onNavigateBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.selectThemeTitle,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(
                    Pair(AppTheme.SYSTEM, s.themeSystem),
                    Pair(AppTheme.DARK, s.themeDark),
                    Pair(AppTheme.LIGHT, s.themeLight)
                ).forEach { (theme, label) ->
                    val isSelected = settings.appearance.theme == theme
                    KumaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                settingsRepository.update {
                                    it.copy(appearance = it.appearance.copy(theme = theme))
                                }
                            },
                        borderColor = if (isSelected) colors.accentText else colors.border
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.accentText else colors.textPrimary
                                )
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = colors.accentText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                val dynamicSupported = remember {
                    com.bearbones.kumalift.core.designsystem.isPlatformDynamicColorSupported()
                }
                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AppearanceSwitchRow(
                            title = s.dynamicColorTitle,
                            subtitle = if (dynamicSupported) s.dynamicColorSubtitle else s.dynamicColorUnavailableSubtitle,
                            checked = settings.appearance.dynamicColor && dynamicSupported,
                            enabled = dynamicSupported,
                            onCheckedChange = { enabled ->
                                settingsRepository.update {
                                    it.copy(appearance = it.appearance.copy(dynamicColor = enabled))
                                }
                            }
                        )
                        SettingsDivider()
                        AppearanceSwitchRow(
                            title = s.highContrastTitle,
                            subtitle = s.highContrastSubtitle,
                            checked = settings.appearance.highContrast,
                            onCheckedChange = { enabled ->
                                settingsRepository.update {
                                    it.copy(appearance = it.appearance.copy(highContrast = enabled))
                                }
                            }
                        )
                        SettingsDivider()
                        AppearanceSwitchRow(
                            title = s.reduceMotionTitle,
                            subtitle = s.reduceMotionSubtitle,
                            checked = settings.appearance.reduceMotion,
                            onCheckedChange = { enabled ->
                                settingsRepository.update {
                                    it.copy(appearance = it.appearance.copy(reduceMotion = enabled))
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    SettingsNavigationRow(
                        icon = Icons.Default.Palette,
                        title = s.widgetAppearanceMenuTitle,
                        subtitle = if (settings.appearance.widgetGlassStyle == com.bearbones.kumalift.domain.model.WidgetGlassStyle.CLEAR) {
                            s.widgetGlassClearTitle
                        } else {
                            s.widgetGlassFrostedTitle
                        },
                        onClick = onOpenWidgetAppearance
                    )
                }

                Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(12.dp)))
            }
        }
    }
}

@Composable
private fun AppearanceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalKumaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) colors.textPrimary else colors.textSecondary
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary
                )
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccentFill,
                checkedTrackColor = colors.accentFill
            )
        )
    }
}

@Composable
private fun WidgetAppearanceSettingsPage(
    settingsRepository: SettingsRepository,
    onNavigateBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsState()
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()
    val selectedStyle = settings.appearance.widgetGlassStyle
    val isClear = selectedStyle == com.bearbones.kumalift.domain.model.WidgetGlassStyle.CLEAR

    val dynamicSupported = remember {
        com.bearbones.kumalift.core.designsystem.isPlatformDynamicColorSupported()
    }
    var hasWallpaperAccess by remember {
        mutableStateOf(com.bearbones.kumalift.core.widget.hasWidgetWallpaperPermission())
    }
    val requestWallpaperPermission = com.bearbones.kumalift.core.widget.rememberWidgetWallpaperPermissionLauncher { granted ->
        hasWallpaperAccess = granted
    }
    val platformDynamicDark = if (dynamicSupported && settings.appearance.dynamicColor) {
        com.bearbones.kumalift.core.designsystem.rememberPlatformDynamicColorScheme(isDark = true)
    } else {
        null
    }
    val previewAccent = platformDynamicDark?.primary ?: com.bearbones.kumalift.core.designsystem.DarkColors.accentFill

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.widgetAppearanceMenuTitle,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Dark Glass preview stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    com.bearbones.kumalift.core.designsystem.DarkColors.supersetBadge.copy(alpha = 0.72f),
                                    com.bearbones.kumalift.core.designsystem.DarkColors.info.copy(alpha = 0.78f),
                                    com.bearbones.kumalift.core.designsystem.DarkColors.canvas
                                )
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val glassAlpha = if (isClear) 0.14f else 0.44f
                    val rimTopAlpha = if (isClear) 0.90f else 0.72f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp)
                            .background(
                                color = com.bearbones.kumalift.core.designsystem.DarkColors.canvas.copy(alpha = glassAlpha),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .border(
                                width = 1.2.dp,
                                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = rimTopAlpha),
                                        Color.White.copy(alpha = 0.14f),
                                        Color.White.copy(alpha = 0.48f)
                                    )
                                ),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${s.widgetWeeklyProgressTitle} · ${s.widgetWeeklySessionsSummary(3, 4)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = previewAccent,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = s.routinePushDayTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = com.bearbones.kumalift.core.designsystem.DarkColors.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = s.widgetLatestPrLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = com.bearbones.kumalift.core.designsystem.DarkColors.textPrimary.copy(alpha = 0.80f)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color.White.copy(alpha = if (isClear) 0.18f else 0.24f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FitnessCenter,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(previewAccent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = s.widgetGlassEffectHeader,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                )

                listOf(
                    Triple(
                        com.bearbones.kumalift.domain.model.WidgetGlassStyle.FROSTED,
                        s.widgetGlassFrostedTitle,
                        s.widgetGlassFrostedSubtitle
                    ),
                    Triple(
                        com.bearbones.kumalift.domain.model.WidgetGlassStyle.CLEAR,
                        s.widgetGlassClearTitle,
                        s.widgetGlassClearSubtitle
                    )
                ).forEach { (style, title, subtitle) ->
                    val isSelected = selectedStyle == style
                    KumaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                settingsRepository.update {
                                    it.copy(appearance = it.appearance.copy(widgetGlassStyle = style))
                                }
                                if (!hasWallpaperAccess) {
                                    requestWallpaperPermission()
                                }
                                com.bearbones.kumalift.core.widget.KumaWidgetNotifier.notifyWidgetDataChanged()
                            },
                        borderColor = if (isSelected) colors.accentText else colors.border
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.accentText else colors.textPrimary
                                    )
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.textSecondary
                                    )
                                )
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = colors.accentText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                KumaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = s.widgetBehaviorInfoTitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        )
                        Text(
                            text = s.widgetBehaviorInfoBody,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.textSecondary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(rememberKumaBottomScrollClearance(12.dp)))
            }
        }
    }
}

/**
 * Export & Import Data Page with real full-fidelity backup, CSV export,
 * Merge/Replace restore, Safety Snapshot, and Danger Zone.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ExportImportDataPage(
    settingsRepository: SettingsRepository,
    databaseRepo: com.bearbones.kumalift.data.local.KumaDatabaseRepository? = null,
    secretStore: AiSecretStore? = null,
    onDataMutated: (resetToOnboarding: Boolean) -> Unit = {},
    onNavigateBack: () -> Unit
) {
    val colors = LocalKumaColors.current
    val settings by settingsRepository.settings.collectAsState()
    val s = LocalStrings.current
    val backupManager = remember(databaseRepo) {
        databaseRepo?.let {
            DataBackupManager(
                databaseRepo = it,
                soundFileExists = { path -> com.bearbones.kumalift.core.sound.PlatformSoundPlayer.customSoundFileExists(path) }
            )
        }
    }

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsSuccess by remember { mutableStateOf(false) }
    var statusSeq by remember { mutableStateOf(0) }
    fun postStatus(message: String?, success: Boolean = false) {
        statusIsSuccess = success
        statusSeq++
        statusMessage = message
    }
    var pendingImportContent by remember { mutableStateOf<String?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var isRunningBackupNow by remember { mutableStateOf(false) }
    var isDataOperationRunning by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    var pendingImportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var showPasswordPromptDialog by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var showSetPasswordExportDialog by remember { mutableStateOf(false) }
    var exportPasswordInput by remember { mutableStateOf("") }
    var showDuplicateBackupDialog by remember { mutableStateOf(false) }
    var duplicateBackupInfo by remember { mutableStateOf("") }
    var pendingExportHash by remember { mutableStateOf<String?>(null) }
    var pendingExportFileName by remember { mutableStateOf<String?>(null) }

    val checkDuplicateBeforeManualBackup: (() -> Unit) -> Unit = { onProceed ->
        if (backupManager == null) {
            onProceed()
        } else {
            coroutineScope.launch {
                val (isSame, synced) = try {
                    withContext(kumaIoDispatcher) {
                        val same = backupManager.isSameDataBackedUpToday(settings)
                        val meta = if (same) backupManager.resolveLatestBackupMetadata(settings) else settings
                        same to meta
                    }
                } catch (_: com.bearbones.kumalift.core.backup.BackupException) {
                    false to settings
                }
                if (isSame) {
                    if ((synced.dataBackup.lastBackupEpochMs ?: 0L) > (settings.dataBackup.lastBackupEpochMs ?: 0L)) {
                        settingsRepository.update { cur -> cur.copy(dataBackup = synced.dataBackup) }
                    }
                    val epoch = synced.dataBackup.lastBackupEpochMs ?: currentEpochMillis()
                    val fileSuffix = synced.dataBackup.lastBackupFileName?.let { " ($it)" } ?: ""
                    duplicateBackupInfo = formatEpochToDateString(
                        epochMs = epoch,
                        language = settings.appearance.language,
                        pref = settings.units.dateFormat
                    ) + fileSuffix
                    showDuplicateBackupDialog = true
                } else {
                    onProceed()
                }
            }
        }
    }

    val exportBytesLauncher = rememberDataExportBytesLauncher(strings = s) { success, msg ->
        postStatus(msg, success = success)
        if (success) {
            val capturedPendingHash = pendingExportHash
            val fileName = pendingExportFileName
            coroutineScope.launch {
                val hash = capturedPendingHash ?: withContext(kumaIoDispatcher) { backupManager?.computeContentHash(settings) }
                settingsRepository.update {
                    it.copy(
                        dataBackup = it.dataBackup.copy(
                            lastBackupEpochMs = currentEpochMillis(),
                            lastBackupResultSuccess = true,
                            lastBackupResultError = null,
                            lastBackupFileName = fileName ?: it.dataBackup.lastBackupFileName,
                            lastBackupContentHash = hash
                        )
                    )
                }
            }
        }
        pendingExportHash = null
        pendingExportFileName = null
    }

    val importBytesLauncher = rememberDataImportBytesLauncher { bytes ->
        if (bytes != null) {
            val inspection = BackupCrypto.inspectFile(bytes)
            if (inspection.type == BackupFileType.PASSWORD_ENCRYPTED) {
                pendingImportBytes = bytes
                passwordInput = ""
                showPasswordPromptDialog = true
            } else {
                coroutineScope.launch {
                    val unpackResult = withContext(Dispatchers.Default) {
                        backupManager?.unpackBackupPayload(bytes)
                    }
                    if (unpackResult?.isSuccess == true) {
                        pendingImportContent = unpackResult.getOrNull()
                    } else {
                        val err = unpackResult?.exceptionOrNull()
                        postStatus(
                            when (err) {
                                is com.bearbones.kumalift.core.backup.BackupException -> err.errorCode.localizedMessage(s)
                                is UnsupportedOperationException -> s.backupErrorUnsupportedFormat
                                else -> s.failedToRestoreBackup
                            }
                        )
                    }
                }
            }
        } else {
            postStatus(s.importCancelledOrNoFile)
        }
    }

    val folderPickerLauncher = rememberFolderPickerLauncher { uri, name ->
        if (uri != null) {
            settingsRepository.update { current ->
                current.copy(
                    dataBackup = current.dataBackup.copy(
                        autoBackupEnabled = true,
                        autoBackupFolderUri = uri,
                        autoBackupFolderName = name ?: "Backup Folder",
                        lastBackupResultError = null
                    )
                )
            }
            postStatus(s.backupFolderConfiguredSuccess, success = true)
        } else {
            if (settings.dataBackup.autoBackupFolderUri == null) {
                settingsRepository.update { current ->
                    current.copy(
                        dataBackup = current.dataBackup.copy(autoBackupEnabled = false)
                    )
                }
            }
        }
    }

    val csvExportLauncher = rememberDataExportLauncher(
        strings = s,
        mimeType = "text/csv",
        successMessage = s.csvFileSavedSuccess
    ) { success, msg ->
        postStatus(msg, success = success)
    }

    val diagnosticLogExportLauncher = rememberDataExportLauncher(
        strings = s,
        mimeType = "text/plain"
    ) { success, msg ->
        postStatus(msg, success = success)
    }

    val exportLauncher = rememberDataExportLauncher(strings = s) { success, msg ->
        postStatus(msg, success = success)
        if (success) {
            val capturedPendingHash = pendingExportHash
            val fileName = pendingExportFileName
            coroutineScope.launch {
                val hash = capturedPendingHash ?: withContext(kumaIoDispatcher) { backupManager?.computeContentHash(settings) }
                settingsRepository.update {
                    it.copy(
                        dataBackup = it.dataBackup.copy(
                            lastBackupEpochMs = currentEpochMillis(),
                            lastBackupResultSuccess = true,
                            lastBackupResultError = null,
                            lastBackupFileName = fileName ?: it.dataBackup.lastBackupFileName,
                            lastBackupContentHash = hash
                        )
                    )
                }
            }
        }
        pendingExportHash = null
        pendingExportFileName = null
    }

    val storageUsage by produceState<StorageUsage?>(initialValue = null, backupManager, settings, statusMessage) {
        value = withContext(kumaIoDispatcher) {
            backupManager?.getStorageUsage(settings)
        }
    }

    if (isDataOperationRunning || isRunningBackupNow) {
        Dialog(
            onDismissRequest = {},
            properties = androidx.compose.ui.window.DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                KumaLoadingIndicator(
                    size = 76.dp,
                    contentDescription = if (isRunningBackupNow) s.autoBackupRunNow else s.restoreFromBackupTitle
                )
            }
        }
    }

    if (showDuplicateBackupDialog) {
        KumaAlertDialog(
            onDismissRequest = { showDuplicateBackupDialog = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = s.duplicateBackupDialogTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            },
            text = {
                Text(
                    text = s.duplicateBackupDialogBody(duplicateBackupInfo),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.textSecondary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = { showDuplicateBackupDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    ),
                    shape = PillShape
                ) {
                    Text(
                        text = s.done,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    // Dialog for Restore: Merge vs Replace (symmetrical full-width stacked actions)
    if (pendingImportContent != null) {
        Dialog(onDismissRequest = { pendingImportContent = null }) {
            KumaDialogEntrance {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = s.restoreDataDialogTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                    Text(
                        text = s.restoreDataDialogBody,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.textSecondary
                        )
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = {
                                if (isDataOperationRunning) return@Button
                                val content = pendingImportContent ?: return@Button
                                pendingImportContent = null
                                isDataOperationRunning = true
                                coroutineScope.launch {
                                    try {
                                        var restoredSettings: UserSettings? = null
                                        val result = withContext(Dispatchers.Default) {
                                            DataBackupManager.backupMutex.withLock {
                                                backupManager?.importBackup(
                                                    jsonString = content,
                                                    mode = ImportMode.MERGE,
                                                    currentSettings = settings,
                                                    strings = s,
                                                    onSettingsRestored = { restoredSettings = it }
                                                )
                                            }
                                        }
                                        restoredSettings?.let { settingsRepository.save(it) }
                                        if (result?.success == true) {
                                            onDataMutated(false)
                                        }
                                        postStatus(result?.message ?: s.failedToMergeBackup, success = result?.success == true)
                                    } finally {
                                        isDataOperationRunning = false
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentFill,
                                contentColor = colors.onAccentFill
                            )
                        ) {
                            KumaFitText(
                                text = s.mergeButton,
                                maxLines = 2,
                                minFontSize = 11.sp,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Button(
                            onClick = {
                                if (isDataOperationRunning) return@Button
                                val content = pendingImportContent ?: return@Button
                                pendingImportContent = null
                                isDataOperationRunning = true
                                coroutineScope.launch {
                                    try {
                                        var restoredSettings: UserSettings? = null
                                        val result = withContext(Dispatchers.Default) {
                                            DataBackupManager.backupMutex.withLock {
                                                backupManager?.importBackup(
                                                    jsonString = content,
                                                    mode = ImportMode.REPLACE,
                                                    currentSettings = settings,
                                                    strings = s,
                                                    onSettingsRestored = { restoredSettings = it }
                                                )
                                            }
                                        }
                                        restoredSettings?.let { settingsRepository.save(it) }
                                        if (result?.success == true) {
                                            onDataMutated(false)
                                        }
                                        postStatus(result?.message ?: s.failedToRestoreBackup, success = result?.success == true)
                                    } finally {
                                        isDataOperationRunning = false
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = PillShape,
                            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.errorTint,
                                contentColor = colors.error
                            )
                        ) {
                            KumaFitText(
                                text = s.replaceFullButton,
                                maxLines = 2,
                                minFontSize = 11.sp,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        TextButton(
                            onClick = { pendingImportContent = null },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = PillShape
                        ) {
                            Text(
                                text = s.cancel,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary)
                            )
                        }
                    }
                }
            }
            }
        }
    }

    // Dialog for Prompting Password on Encrypted Backup Import
    if (showPasswordPromptDialog && pendingImportBytes != null) {
        KumaAlertDialog(
            onDismissRequest = {
                showPasswordPromptDialog = false
                pendingImportBytes = null
            },
            modifier = Modifier.imePadding(),
            containerColor = colors.surface,
            title = {
                Text(
                    text = s.restoreFromBackupTitle,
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
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = s.enterPasswordPrompt,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text(s.passwordFieldLabel, style = MaterialTheme.typography.labelMedium) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bytes = pendingImportBytes!!
                        val pass = passwordInput.trim()
                        showPasswordPromptDialog = false
                        pendingImportBytes = null
                        passwordInput = ""
                        coroutineScope.launch {
                            val unpackResult = withContext(Dispatchers.Default) {
                                backupManager?.unpackBackupPayload(bytes, pass)
                            }
                            if (unpackResult?.isSuccess == true) {
                                pendingImportContent = unpackResult.getOrNull()
                            } else {
                                val err = unpackResult?.exceptionOrNull()
                                postStatus(
                                    when (err) {
                                        is com.bearbones.kumalift.core.backup.BackupException -> err.errorCode.localizedMessage(s)
                                        is UnsupportedOperationException -> s.backupErrorUnsupportedFormat
                                        else -> BackupErrorCode.WRONG_PASSWORD_OR_CORRUPTED.localizedMessage(s)
                                    }
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentFill)
                ) {
                    Text(s.done, color = colors.onAccentFill, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPasswordPromptDialog = false
                    pendingImportBytes = null
                }) {
                    Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
                }
            }
        )
    }

    // Dialog for Setting Password on Encrypted Backup Export
    if (showSetPasswordExportDialog) {
        KumaAlertDialog(
            onDismissRequest = { showSetPasswordExportDialog = false },
            modifier = Modifier.imePadding(),
            containerColor = colors.surface,
            title = {
                Text(
                    text = s.encryptBackupsTitle,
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
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = s.backupPasswordWarning,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.warning)
                    )
                    OutlinedTextField(
                        value = exportPasswordInput,
                        onValueChange = { exportPasswordInput = it },
                        label = { Text(s.passwordFieldLabel, style = MaterialTheme.typography.labelMedium) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pass = exportPasswordInput.trim()
                        showSetPasswordExportDialog = false
                        exportPasswordInput = ""
                        if (pass.isNotEmpty() && backupManager != null) {
                            coroutineScope.launch {
                                try {
                                    val (hash, encryptedBytes) = withContext(Dispatchers.Default) {
                                        DataBackupManager.backupMutex.withLock {
                                            backupManager.preparePackageAndHash(settings, pass)
                                        }
                                    }
                                    val now = currentEpochMillis()
                                    val fileName = "KumaLift_Encrypted_$now.kumalift"
                                    pendingExportHash = hash
                                    pendingExportFileName = fileName
                                    exportBytesLauncher(fileName, "application/octet-stream", encryptedBytes)
                                } catch (_: com.bearbones.kumalift.core.backup.BackupException) {
                                    postStatus(s.backupErrorMediaProcessing)
                                } catch (_: UnsupportedOperationException) {
                                    postStatus(s.backupErrorUnsupportedFormat)
                                }
                            }
                        }
                    },
                    enabled = exportPasswordInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentFill)
                ) {
                    Text(s.save, color = colors.onAccentFill, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSetPasswordExportDialog = false }) {
                    Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
                }
            }
        )
    }

    // Confirmation: Clear Workout History Only
    if (showClearHistoryDialog) {
        KumaAlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = s.clearHistoryConfirmTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = KumaColors.ErrorRed)
                )
            },
            text = {
                Text(
                    text = s.clearHistoryDialogBody,
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isDataOperationRunning) return@Button
                        showClearHistoryDialog = false
                        isDataOperationRunning = true
                        coroutineScope.launch {
                            try {
                                withContext(Dispatchers.Default) {
                                    DataBackupManager.backupMutex.withLock {
                                        databaseRepo?.clearWorkoutHistoryOnly()
                                    }
                                }
                                onDataMutated(false)
                                postStatus(s.workoutHistoryClearedSuccess)
                            } finally {
                                isDataOperationRunning = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error)
                ) {
                    Text(s.deleteHistoryButton, color = colors.onError, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
                }
            }
        )
    }

    // Confirmation: Delete All Data
    if (showDeleteAllDialog) {
        KumaAlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = s.deleteAllDataConfirmTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = KumaColors.ErrorRed)
                )
            },
            text = {
                Text(
                    text = s.deleteAllDataDialogBody,
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isDataOperationRunning) return@Button
                        showDeleteAllDialog = false
                        isDataOperationRunning = true
                        coroutineScope.launch {
                            try {
                                secretStore?.clearGeminiApiKey()
                                withContext(kumaIoDispatcher) {
                                    DataBackupManager.backupMutex.withLock {
                                        databaseRepo?.wipeAllUserData()
                                        clearPlatformUserArtifacts()
                                    }
                                }
                                settingsRepository.save(UserSettings())
                                onDataMutated(true)
                                postStatus(s.allDataDeletedSuccess)
                            } finally {
                                isDataOperationRunning = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error)
                ) {
                    Text(s.deleteEverythingButton, color = colors.onError, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text(s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.exportImportSettingsRow,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = KumaTheme.metrics.screenHorizontalPadding),
                contentPadding = PaddingValues(top = 20.dp, bottom = rememberKumaBottomScrollClearance(24.dp)),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section: Local Folder Auto-Backup
                item {
                    Text(
                        text = s.autoBackupHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accentText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 1. Master Toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Storage,
                                        contentDescription = null,
                                        tint = colors.accentText
                                    )
                                    Column {
                                        Text(
                                            text = s.autoBackupToFolderTitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary
                                            )
                                        )
                                        Text(
                                            text = s.autoBackupToFolderSubtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.TextMuted)
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.dataBackup.autoBackupEnabled,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (settings.dataBackup.autoBackupFolderUri.isNullOrBlank()) {
                                                folderPickerLauncher()
                                            } else {
                                                settingsRepository.update { current ->
                                                    current.copy(
                                                        dataBackup = current.dataBackup.copy(
                                                            autoBackupEnabled = true
                                                        )
                                                    )
                                                }
                                            }
                                        } else {
                                            settingsRepository.update { current ->
                                                current.copy(
                                                    dataBackup = current.dataBackup.copy(
                                                        autoBackupEnabled = false
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.accentText,
                                        checkedTrackColor = colors.accentText.copy(alpha = 0.35f)
                                    )
                                )
                            }

                            SettingsDivider()

                            // 2. Destination Folder Selector Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { folderPickerLauncher() }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = colors.accentText
                                    )
                                    Column {
                                        Text(
                                            text = s.autoBackupFolderLabel,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary
                                            )
                                        )
                                        Text(
                                            text = settings.dataBackup.autoBackupFolderName
                                                ?: s.autoBackupNoFolderSelected,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = if (settings.dataBackup.autoBackupFolderName != null)
                                                    colors.textSecondary else colors.warning
                                            )
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceVariant)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = s.autoBackupSelectFolder,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.accentText,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }

                            // 3. Frequency & Retention Settings
                            KumaAnimatedVisibility(visible = settings.dataBackup.autoBackupEnabled) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                SettingsDivider()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = colors.accentText
                                        )
                                        Text(
                                            text = s.autoBackupFrequencyLabel,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textPrimary
                                            )
                                        )
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            BackupFrequency.DAILY,
                                            BackupFrequency.WEEKLY,
                                            BackupFrequency.MONTHLY
                                        ).forEach { freq ->
                                            val label = freq.label(s)
                                            val isSelected = settings.dataBackup.autoBackupFrequency == freq
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isSelected) colors.accentFill else colors.surfaceVariant
                                                    )
                                                    .clickable {
                                                        settingsRepository.update { current ->
                                                            current.copy(
                                                                dataBackup = current.dataBackup.copy(
                                                                    autoBackupFrequency = freq
                                                                )
                                                            )
                                                        }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = if (isSelected) colors.onAccentFill else colors.textPrimary,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                SettingsDivider()
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FilterList,
                                            contentDescription = null,
                                            tint = colors.accentText
                                        )
                                        Text(
                                            text = s.autoBackupKeepLastLabel,
                                            maxLines = 2,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textPrimary
                                            )
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(3, 5, 10).forEach { count ->
                                            val isSelected = settings.dataBackup.autoBackupKeepLast == count
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isSelected) colors.accentFill else colors.surfaceVariant
                                                    )
                                                    .clickable {
                                                        settingsRepository.update { current ->
                                                            current.copy(
                                                                dataBackup = current.dataBackup.copy(
                                                                    autoBackupKeepLast = count
                                                                )
                                                            )
                                                        }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "$count",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = if (isSelected) colors.onAccentFill else colors.textPrimary,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                }
                            }

                            SettingsDivider()

                            // 4. "Backup Now" Action Button
                            SettingsNavigationRow(
                                icon = Icons.Default.PlayArrow,
                                title = if (isRunningBackupNow) s.autoBackupRunNow + "..." else s.autoBackupRunNow,
                                subtitle = if (settings.dataBackup.autoBackupFolderUri.isNullOrBlank()) {
                                    s.backupNowChooseLocationSubtitle
                                } else {
                                    settings.dataBackup.autoBackupFolderName ?: s.autoBackupFolderLabel
                                },
                                onClick = {
                                    if (databaseRepo != null) {
                                        if (settings.dataBackup.autoBackupFolderUri.isNullOrBlank()) {
                                            folderPickerLauncher()
                                        } else {
                                            checkDuplicateBeforeManualBackup {
                                                coroutineScope.launch {
                                                    isRunningBackupNow = true
                                                    val result = AutoBackupService.runBackupNow(databaseRepo, settings)
                                                    isRunningBackupNow = false
                                                    if (result.success) {
                                                        val syncedDb = databaseRepo.loadUserSettings()?.dataBackup
                                                        if (syncedDb != null) {
                                                            settingsRepository.update { cur -> cur.copy(dataBackup = syncedDb) }
                                                        }
                                                        if (result.skippedDuplicate) {
                                                            val epoch = syncedDb?.lastBackupEpochMs ?: settings.dataBackup.lastBackupEpochMs ?: currentEpochMillis()
                                                            val fileSuffix = result.fileName?.let { " ($it)" } ?: ""
                                                            duplicateBackupInfo = formatEpochToDateString(
                                                                epochMs = epoch,
                                                                language = settings.appearance.language,
                                                                pref = settings.units.dateFormat
                                                            ) + fileSuffix
                                                            showDuplicateBackupDialog = true
                                                        } else {
                                                            postStatus(s.autoBackupStatusOk(result.fileName ?: ""), success = true)
                                                        }
                                                    } else {
                                                        val code = result.errorCode ?: BackupErrorCode.fromCode(result.errorMessage)
                                                        postStatus(s.autoBackupStatusFailed(code.localizedMessage(s)))
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        postStatus(s.databaseRepoUnavailable)
                                    }
                                }
                            )

                            SettingsDivider()

                            // 5. Status line: "Last backup: Today 03:00 (Success)" or "Failed: Folder not found" or "Never"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val lastEpoch = settings.dataBackup.lastBackupEpochMs
                                val lastSuccess = settings.dataBackup.lastBackupResultSuccess
                                val lastFileName = settings.dataBackup.lastBackupFileName

                                Text(
                                    text = s.lastBackupTitle,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.textSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Text(
                                    text = when {
                                        lastEpoch == null -> s.never
                                        lastSuccess == true -> s.autoBackupStatusOk(
                                            formatEpochToDateString(
                                                epochMs = lastEpoch,
                                                language = settings.appearance.language,
                                                pref = settings.units.dateFormat
                                            ) + (lastFileName?.let { " ($it)" } ?: "")
                                        )
                                        lastSuccess == false -> s.autoBackupStatusFailed(
                                            settings.dataBackup.localizedError(s) ?: s.backupErrorFolderInaccessible
                                        )
                                        else -> formatEpochToDateString(
                                            epochMs = lastEpoch,
                                            language = settings.appearance.language,
                                            pref = settings.units.dateFormat
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = when (lastSuccess) {
                                            true -> colors.recoveryFresh
                                            false -> colors.error
                                            null -> colors.accentText
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }

                // Section 1: Backup & Restore Actions
                item {
                    Text(
                        text = s.backupRestoreLocalHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accentText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = s.manualExportGoogleDriveNote,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colors.textSecondary
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AppearanceSwitchRow(
                                title = s.includeProgressPhotosBackupTitle,
                                subtitle = s.includeProgressPhotosBackupSubtitle,
                                checked = settings.dataBackup.includeProgressPhotosInBackup,
                                onCheckedChange = { checked ->
                                    settingsRepository.update {
                                        it.copy(
                                            dataBackup = it.dataBackup.copy(
                                                includeProgressPhotosInBackup = checked
                                            )
                                        )
                                    }
                                }
                            )
                            SettingsDivider()
                            SettingsNavigationRow(
                                icon = Icons.Default.FileDownload,
                                title = s.exportBackupJsonTitle,
                                subtitle = s.exportBackupJsonSubtitle,
                                onClick = {
                                    if (backupManager != null) {
                                        if (isDataOperationRunning) return@SettingsNavigationRow
                                        checkDuplicateBeforeManualBackup {
                                            isDataOperationRunning = true
                                            coroutineScope.launch {
                                                try {
                                                    val (jsonPayload, contentHash) = withContext(Dispatchers.Default) {
                                                        DataBackupManager.backupMutex.withLock {
                                                            backupManager.exportJson(settings) to backupManager.computeContentHash(settings)
                                                        }
                                                    }
                                                    val now = currentEpochMillis()
                                                    val fileName = "kumalift_backup_$now.json"
                                                    pendingExportHash = contentHash
                                                    pendingExportFileName = fileName
                                                    exportLauncher(fileName, jsonPayload)
                                                } catch (_: com.bearbones.kumalift.core.backup.BackupException) {
                                                    postStatus(s.backupErrorMediaProcessing)
                                                } finally {
                                                    isDataOperationRunning = false
                                                }
                                            }
                                        }
                                    } else {
                                        postStatus(s.databaseRepoUnavailable)
                                    }
                                }
                            )
                            SettingsDivider()
                            SettingsNavigationRow(
                                icon = Icons.Default.EnhancedEncryption,
                                title = s.encryptBackupsTitle,
                                subtitle = s.encryptBackupsSubtitle,
                                onClick = {
                                    if (backupManager != null) {
                                        checkDuplicateBeforeManualBackup {
                                            exportPasswordInput = ""
                                            showSetPasswordExportDialog = true
                                        }
                                    } else {
                                        postStatus(s.databaseRepoUnavailable)
                                    }
                                }
                            )
                            SettingsDivider()
                            SettingsNavigationRow(
                                icon = Icons.Default.FileUpload,
                                title = s.restoreFromBackupTitle,
                                subtitle = s.restoreFromBackupSubtitle,
                                onClick = {
                                    importBytesLauncher()
                                }
                            )
                            SettingsDivider()
                            SettingsNavigationRow(
                                icon = Icons.Default.Restore,
                                title = s.restoreSafetySnapshotTitle,
                                subtitle = s.restoreSafetySnapshotSub,
                                onClick = {
                                    if (backupManager != null && !isDataOperationRunning) {
                                        isDataOperationRunning = true
                                        coroutineScope.launch {
                                            try {
                                                var restoredSettings: UserSettings? = null
                                                val result = withContext(Dispatchers.Default) {
                                                    DataBackupManager.backupMutex.withLock {
                                                        backupManager.restoreSafetySnapshot(
                                                            currentSettings = settings,
                                                            strings = s
                                                        ) { restoredSettings = it }
                                                    }
                                                }
                                                restoredSettings?.let { settingsRepository.save(it) }
                                                if (result.success) {
                                                    onDataMutated(false)
                                                }
                                                postStatus(result.message, success = result.success)
                                            } finally {
                                                isDataOperationRunning = false
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Section 2: CSV Data Export
                item {
                    Text(
                        text = s.csvExportHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsNavigationRow(
                                icon = Icons.Default.FileDownload,
                                title = s.exportWorkoutsCsvTitle,
                                subtitle = s.exportWorkoutsCsvSubtitle,
                                onClick = {
                                    if (backupManager != null && !isDataOperationRunning) {
                                        isDataOperationRunning = true
                                        coroutineScope.launch {
                                            try {
                                                val csvBundle = withContext(Dispatchers.Default) {
                                                    DataBackupManager.backupMutex.withLock {
                                                        backupManager.exportCombinedCsv(settings)
                                                    }
                                                }
                                                val now = currentEpochMillis()
                                                csvExportLauncher("kumalift_export_$now.csv", csvBundle)
                                            } catch (_: com.bearbones.kumalift.core.backup.BackupException) {
                                                postStatus(s.backupErrorMediaProcessing)
                                            } finally {
                                                isDataOperationRunning = false
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Section 3: Diagnostic Logging
                item {
                    Text(
                        text = s.diagnosticLogHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.localLoggingTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = s.localLoggingSubtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = colors.textSecondary
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = settings.security.localLogging,
                                    onCheckedChange = { checked: Boolean ->
                                        settingsRepository.update { curr ->
                                            curr.copy(security = curr.security.copy(localLogging = checked))
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.accentText,
                                        checkedTrackColor = colors.accentText.copy(alpha = 0.35f)
                                    )
                                )
                            }
                            KumaAnimatedVisibility(visible = settings.security.localLogging) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    SettingsDivider()
                                    SettingsNavigationRow(
                                        icon = Icons.Default.FileDownload,
                                        title = s.exportDiagnosticLogTitle,
                                        subtitle = "${s.exportDiagnosticLogSubtitle} (${s.diagnosticLogEntriesCount(KumaLogger.logCount())})",
                                        onClick = {
                                            val logs = KumaLogger.getLogs()
                                            if (logs.isNotBlank()) {
                                                val now = currentEpochMillis()
                                                diagnosticLogExportLauncher("kumalift_diagnostic_$now.log", logs)
                                            } else {
                                                postStatus(s.noDiagnosticLogsYet)
                                            }
                                        }
                                    )
                                    SettingsDivider()
                                    var showClearDiagnosticLogDialog by remember { mutableStateOf(false) }
                                    if (showClearDiagnosticLogDialog) {
                                        KumaDeleteConfirmationDialog(
                                            title = s.clearDiagnosticLogConfirmTitle,
                                            message = s.clearDiagnosticLogConfirmMessage,
                                            confirmText = s.delete,
                                            cancelText = s.cancel,
                                            onConfirm = {
                                                showClearDiagnosticLogDialog = false
                                                KumaLogger.clear()
                                                postStatus(s.diagnosticLogCleared)
                                            },
                                            onDismiss = { showClearDiagnosticLogDialog = false }
                                        )
                                    }
                                    SettingsNavigationRow(
                                        icon = Icons.Default.DeleteForever,
                                        title = s.clearDiagnosticLogTitle,
                                        subtitle = s.clearDiagnosticLogSubtitle,
                                        onClick = { showClearDiagnosticLogDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 4: Read-only Data Metrics
                item {
                    Text(
                        text = s.storageStatusHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.storageUsedTitle,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = storageUsage?.let {
                                        s.storageUsedSubtitle(it.workoutsCount, it.setsCount)
                                    } ?: "—",
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End,
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                )
                            }
                        }
                    }
                }

                // Status Message Toast Banner
                item {
                    var lastStatus by remember { mutableStateOf("") }
                    if (statusMessage != null) {
                        lastStatus = statusMessage!!
                    }
                    val bannerColor = if (statusIsSuccess) colors.accentText else colors.error
                    KumaAnimatedVisibility(visible = statusMessage != null) {
                        KumaCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = bannerColor
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (statusIsSuccess) {
                                    KumaLottie(
                                        asset = KumaLottieAsset.SYNC_DONE,
                                        modifier = Modifier.size(38.dp),
                                        isPlaying = true,
                                        loop = false,
                                        restartKey = statusSeq,
                                        contentDescription = null
                                    )
                                }
                                Text(
                                    text = statusMessage ?: lastStatus,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = bannerColor,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Section 4: Danger Zone
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = s.dangerZoneGroupTitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KumaColors.ErrorRed,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    KumaCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = KumaColors.ErrorRed.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsNavigationRow(
                                icon = Icons.Default.History,
                                title = s.clearWorkoutHistoryTitle,
                                subtitle = s.clearWorkoutHistorySubtitle,
                                onClick = { showClearHistoryDialog = true }
                            )
                            SettingsDivider()
                            SettingsNavigationRow(
                                icon = Icons.Default.DeleteForever,
                                title = s.deleteAllDataActionTitle,
                                subtitle = s.deleteAllDataActionSubtitle,
                                onClick = { showDeleteAllDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KumaInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val colors = LocalKumaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = colors.textPrimary
                ),
                cursorBrush = SolidColor(colors.accentText),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    if (value.isBlank()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textSecondary.copy(alpha = 0.5f)
                            )
                        )
                    }
                    innerTextField()
                }
            )
        }
    }
}

@Composable
private fun AboutSettingsPage(
    onNavigateBack: () -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = s.aboutTitle,
                backContentDescription = s.back,
                onNavigateBack = onNavigateBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = KumaTheme.metrics.screenHorizontalPadding),
                contentPadding = PaddingValues(top = 20.dp, bottom = rememberKumaBottomScrollClearance(24.dp)),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KumaLogoMark(modifier = Modifier.size(56.dp))
                        Text(
                            text = "KumaLift",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.textPrimary
                            )
                        )
                    }
                }

                item {
                    Text(
                        text = s.mediaAttributionHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = s.exerciseMediaAttributionTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = s.exerciseMediaAttributionBody,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = s.openSourceLicensesHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    KumaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.Top
                        ) {
                            val licenses = listOf(
                                "exercises-dataset" to "Hasan Eyldrm · MIT",
                                "Compose Multiplatform" to "JetBrains / Google · Apache 2.0",
                                "SQLDelight" to "Cash App · Apache 2.0",
                                "Coil" to "Coil-kt Contributors · Apache 2.0"
                            )
                            licenses.forEachIndexed { index, (lib, lic) ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = lib,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
                                        )
                                    )
                                    Text(
                                        text = lic,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = colors.textSecondary
                                        )
                                    )
                                }
                                if (index < licenses.lastIndex) {
                                    SettingsDivider()
                                }
                            }
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = com.bearbones.kumalift.core.util.getFormattedAppVersion(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.textSecondary.copy(alpha = 0.6f),
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPermissionWarningCard(
    title: String,
    body: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(KumaColors.SurfaceContainer)
            .border(1.dp, KumaColors.ErrorRed.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = KumaColors.ErrorRed,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accentFill)
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.onAccentFill,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}
