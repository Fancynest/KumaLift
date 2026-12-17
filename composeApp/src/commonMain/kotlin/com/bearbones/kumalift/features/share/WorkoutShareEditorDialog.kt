package com.bearbones.kumalift.features.share

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.bearbones.kumalift.core.designsystem.KumaDialogEntrance
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.ShareTokens
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.media.ShareImageExporter
import com.bearbones.kumalift.core.media.ShareSaveStatus
import com.bearbones.kumalift.core.media.openAppPermissionSettings
import com.bearbones.kumalift.core.media.rememberSharePhotoMediaLaunchers
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.domain.model.ShareCustomStyleSlot
import com.bearbones.kumalift.domain.model.ShareItemOffset
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.share.BuiltInShareTemplates
import com.bearbones.kumalift.domain.share.MAX_WORKOUT_SHARE_STATS
import com.bearbones.kumalift.domain.share.ShareAccentPreset
import com.bearbones.kumalift.domain.share.ShareAspectRatio
import com.bearbones.kumalift.domain.share.ShareBackgroundMode
import com.bearbones.kumalift.domain.share.ShareCardTemplateStyle
import com.bearbones.kumalift.domain.share.ShareLayoutKeys
import com.bearbones.kumalift.domain.share.WorkoutShareStatsBuilder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ShareControlTab {
    DATA,
    BACKGROUND,
    STYLE
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun WorkoutShareEditorDialog(
    workout: Workout,
    workoutRepository: WorkoutRepository?,
    settingsRepository: SettingsRepository?,
    personalRecordRepository: PersonalRecordRepository? = null,
    allowSessionSwitching: Boolean = false,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val scope = rememberCoroutineScope()
    val settings = settingsRepository?.settings?.collectAsState()?.value ?: UserSettings()
    val completedWorkouts = workoutRepository?.completedWorkouts?.collectAsState()?.value ?: emptyList()
    val allPersonalRecords = personalRecordRepository?.personalRecords?.collectAsState()?.value ?: emptyList()

    var activeWorkoutId by remember(workout.id) { mutableStateOf(workout.id) }
    val activeWorkout = remember(activeWorkoutId, workout, completedWorkouts) {
        completedWorkouts.firstOrNull { it.id == activeWorkoutId } ?: workout
    }
    var activeTab by remember { mutableStateOf(ShareControlTab.DATA) }

    var selectedPhotoPath by remember { mutableStateOf<String?>(null) }
    var decodedPhoto by remember { mutableStateOf<ImageBitmap?>(null) }
    var photoScale by remember { mutableStateOf(1f) }
    var photoOffsetX by remember { mutableStateOf(0f) }
    var photoOffsetY by remember { mutableStateOf(0f) }

    var aspectRatio by remember { mutableStateOf(ShareAspectRatio.PORTRAIT) }
    var templateStyle by remember { mutableStateOf(ShareCardTemplateStyle.HEVY_CLASSIC) }
    var noPhotoBackground by remember { mutableStateOf(ShareBackgroundMode.GRADIENT) }
    var accentPreset by remember { mutableStateOf(ShareAccentPreset.LIME) }
    var solidBgArgb by remember(settings.share.customSolidBackgroundArgb) {
        mutableStateOf(settings.share.customSolidBackgroundArgb)
    }
    var accentArgb by remember(settings.share.customAccentArgb) {
        mutableStateOf(settings.share.customAccentArgb)
    }
    var customStyleSlots by remember(settings.share.customStyleSlots) {
        mutableStateOf(settings.share.customStyleSlots)
    }
    var activeCustomSlotIndex by remember { mutableStateOf<Int?>(null) }
    var slotModalIndex by remember { mutableStateOf<Int?>(null) }
    var slotModalName by remember { mutableStateOf("") }
    var selectedStatIds by remember(settings.share.selectedWorkoutStatIds) {
        mutableStateOf(
            WorkoutShareStatsBuilder.sanitizeSelectedStatIds(settings.share.selectedWorkoutStatIds)
        )
    }
    var customItemPositions by remember(settings.share.customItemPositions) {
        mutableStateOf(settings.share.customItemPositions)
    }
    var customItemScales by remember(settings.share.customItemScales) {
        mutableStateOf(settings.share.customItemScales)
    }
    var showBrandWatermark by remember(settings.share.showBrandWatermark) {
        mutableStateOf(settings.share.showBrandWatermark)
    }
    var selectedItemKey by remember { mutableStateOf<String?>(null) }

    var isExporting by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    val showFeedback: (String) -> Unit = { msg -> feedbackMessage = msg }
    var showCameraDeniedDialog by remember { mutableStateOf(false) }

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            delay(2200L)
            feedbackMessage = null
        }
    }

    val mediaLaunchers = rememberSharePhotoMediaLaunchers(
        onPhotoReady = { newPath ->
            val oldPath = selectedPhotoPath
            if (oldPath != null && oldPath != newPath) {
                ShareImageExporter.deleteTempSharePhoto(oldPath)
            }
            selectedPhotoPath = newPath
            photoScale = 1f
            photoOffsetX = 0f
            photoOffsetY = 0f
            feedbackMessage = null
        },
        onCameraPermissionDenied = { showCameraDeniedDialog = true }
    )

    LaunchedEffect(selectedPhotoPath) {
        val path = selectedPhotoPath
        decodedPhoto = if (!path.isNullOrBlank()) {
            ShareImageExporter.decodeSharePhotoBitmap(path)
        } else {
            null
        }
    }

    DisposableEffect(Unit) {
        onDispose { ShareImageExporter.deleteTempSharePhoto(selectedPhotoPath) }
    }

    val shareData = remember(activeWorkout, completedWorkouts, settings, allPersonalRecords, s) {
        WorkoutShareStatsBuilder.build(
            workout = activeWorkout,
            completedWorkouts = completedWorkouts,
            settings = settings,
            s = s,
            personalRecords = allPersonalRecords
        )
    }

    val visibleStats = remember(selectedStatIds, shareData.candidates) {
        val byId = shareData.candidates.associateBy { it.id }
        selectedStatIds.mapNotNull { byId[it] }.take(MAX_WORKOUT_SHARE_STATS)
    }

    val effectiveBgMode = if (decodedPhoto != null) ShareBackgroundMode.PHOTO else noPhotoBackground
    val template = remember(templateStyle, aspectRatio, effectiveBgMode, accentPreset) {
        BuiltInShareTemplates.workoutTemplate(
            style = templateStyle,
            aspectRatio = aspectRatio,
            backgroundMode = effectiveBgMode,
            accentPreset = accentPreset
        )
    }

    val athleteTag = remember(settings.profile.username, settings.profile.name) {
        val u = settings.profile.username.trim().trimStart('@')
        when {
            u.isNotBlank() -> "@$u"
            settings.profile.name.isNotBlank() -> settings.profile.name.trim()
            else -> ""
        }
    }

    val captureController = rememberShareCaptureController()

    val saveCardToGallery: (Boolean, String, String) -> Unit = { transparentOnly, fileNamePrefix, successMsg ->
        scope.launch {
            isExporting = true
            try {
                val bmp = captureController.captureBitmap(transparentOnly = transparentOnly)
                val status = if (bmp != null) {
                    ShareImageExporter.saveBitmapToGallery(bmp, fileNamePrefix)
                } else {
                    ShareSaveStatus.ERROR_WRITE
                }
                val msg = when (status) {
                    ShareSaveStatus.SUCCESS -> successMsg
                    ShareSaveStatus.ERROR_UNSUPPORTED -> s.shareUnsupportedOsToast
                    ShareSaveStatus.ERROR_WRITE -> s.shareFailedToast
                }
                showFeedback(msg)
            } finally {
                isExporting = false
            }
        }
    }

    fun persistShareSettings(
        nextStatIds: List<String> = selectedStatIds,
        nextPositions: Map<String, ShareItemOffset> = customItemPositions,
        nextScales: Map<String, Float> = customItemScales,
        nextWatermark: Boolean = showBrandWatermark,
        nextSolidBgArgb: Long = solidBgArgb,
        nextAccentArgb: Long = accentArgb,
        nextCustomSlots: List<ShareCustomStyleSlot> = customStyleSlots
    ) {
        selectedStatIds = nextStatIds
        customItemPositions = nextPositions
        customItemScales = nextScales
        showBrandWatermark = nextWatermark
        solidBgArgb = nextSolidBgArgb
        accentArgb = nextAccentArgb
        customStyleSlots = nextCustomSlots
        settingsRepository?.update { cur ->
            cur.copy(
                share = cur.share.copy(
                    selectedWorkoutStatIds = nextStatIds,
                    customItemPositions = nextPositions,
                    customItemScales = nextScales,
                    showBrandWatermark = nextWatermark,
                    customSolidBackgroundArgb = nextSolidBgArgb,
                    customAccentArgb = nextAccentArgb,
                    customStyleSlots = nextCustomSlots
                )
            )
        }
    }

    fun applyCustomStyleSlot(slot: ShareCustomStyleSlot) {
        val parsedStyle = ShareCardTemplateStyle.entries.firstOrNull { it.name == slot.templateStyleName }
            ?: ShareCardTemplateStyle.HEVY_CLASSIC
        val parsedRatio = ShareAspectRatio.entries.firstOrNull { it.name == slot.aspectRatioName }
            ?: ShareAspectRatio.PORTRAIT
        val parsedBgMode = ShareBackgroundMode.entries.firstOrNull {
            it.name == slot.backgroundModeName && it != ShareBackgroundMode.PHOTO && it != ShareBackgroundMode.TRANSPARENT
        } ?: ShareBackgroundMode.SOLID_COLOR
        val sanitizedStats = WorkoutShareStatsBuilder.sanitizeSelectedStatIds(slot.selectedWorkoutStatIds)

        templateStyle = parsedStyle
        aspectRatio = parsedRatio
        noPhotoBackground = parsedBgMode
        activeCustomSlotIndex = slot.slotIndex
        selectedItemKey = null
        persistShareSettings(
            nextStatIds = sanitizedStats,
            nextPositions = slot.customItemPositions,
            nextScales = slot.customItemScales,
            nextWatermark = slot.showBrandWatermark,
            nextSolidBgArgb = slot.solidBackgroundColorArgb,
            nextAccentArgb = slot.accentColorArgb
        )
    }

    fun saveCustomStyleSlot(slotIndex: Int, rawName: String) {
        val resolvedName = rawName.trim().ifBlank { s.shareCustomStyleDefaultName(slotIndex + 1) }
        val newSlot = ShareCustomStyleSlot(
            slotIndex = slotIndex,
            name = resolvedName,
            templateStyleName = templateStyle.name,
            aspectRatioName = aspectRatio.name,
            backgroundModeName = noPhotoBackground.name,
            solidBackgroundColorArgb = solidBgArgb,
            accentColorArgb = accentArgb,
            selectedWorkoutStatIds = selectedStatIds,
            customItemPositions = customItemPositions,
            customItemScales = customItemScales,
            showBrandWatermark = showBrandWatermark
        )
        val updatedSlots = (customStyleSlots.filterNot { it.slotIndex == slotIndex } + newSlot)
            .sortedBy { it.slotIndex }
        activeCustomSlotIndex = slotIndex
        persistShareSettings(nextCustomSlots = updatedSlots)
    }

    val editingSlotIdx = slotModalIndex
    if (editingSlotIdx != null) {
        val existingSlot = customStyleSlots.firstOrNull { it.slotIndex == editingSlotIdx }
        AlertDialog(
            onDismissRequest = { slotModalIndex = null },
            modifier = Modifier.imePadding(),
            containerColor = KumaColors.SurfaceDim,
            title = {
                Text(
                    text = if (existingSlot == null) s.shareSaveCustomStyleTitle else s.shareManageCustomStyleTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = slotModalName,
                        onValueChange = { slotModalName = it.take(24) },
                        singleLine = true,
                        label = { Text(s.shareCustomStyleNameLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (existingSlot != null) {
                        OutlinedButton(
                            onClick = {
                                saveCustomStyleSlot(editingSlotIdx, slotModalName)
                                slotModalIndex = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, colors.accentText.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = s.shareUpdateCustomStyleAction,
                                color = colors.accentText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = {
                                val remaining = customStyleSlots.filterNot { it.slotIndex == editingSlotIdx }
                                if (activeCustomSlotIndex == editingSlotIdx) {
                                    activeCustomSlotIndex = null
                                }
                                persistShareSettings(nextCustomSlots = remaining)
                                slotModalIndex = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.shareDeleteCustomStyleAction,
                                color = colors.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (existingSlot == null) {
                            saveCustomStyleSlot(editingSlotIdx, slotModalName)
                        } else {
                            val updatedName = slotModalName.trim().ifBlank { existingSlot.name }
                            val updatedSlot = existingSlot.copy(name = updatedName)
                            val updatedSlots = (customStyleSlots.filterNot { it.slotIndex == editingSlotIdx } + updatedSlot)
                                .sortedBy { it.slotIndex }
                            persistShareSettings(nextCustomSlots = updatedSlots)
                        }
                        slotModalIndex = null
                    }
                ) {
                    Text(s.save, color = colors.accentText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { slotModalIndex = null }) {
                    Text(s.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    if (showCameraDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showCameraDeniedDialog = false },
            containerColor = KumaColors.SurfaceDim,
            title = {
                Text(
                    text = s.cameraPermissionDeniedTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            },
            text = {
                Text(
                    text = s.cameraPermissionDeniedMessage,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCameraDeniedDialog = false
                        openAppPermissionSettings()
                    }
                ) {
                    Text(s.openSettingsAction, color = colors.accentText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraDeniedDialog = false }) {
                    Text(s.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        KumaDialogEntrance {
            Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KumaColors.CanvasLowest)
        ) {
            // 1. Minimal Huawei Health-style Top Bar: Back | Preview | Save | Share
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KumaColors.CanvasLowest)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.back,
                        tint = colors.textPrimary
                    )
                }
                Text(
                    text = s.sharePreviewTitle,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
                IconButton(
                    enabled = !isExporting,
                    onClick = { saveCardToGallery(false, "kumalift_workout", s.shareSavedToGalleryToast) }
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = s.shareSaveToGalleryButton,
                        tint = colors.textPrimary
                    )
                }
                IconButton(
                    enabled = !isExporting,
                    onClick = {
                        scope.launch {
                            isExporting = true
                            try {
                                val bmp = captureController.captureBitmap(transparentOnly = false)
                                val ok = if (bmp != null) {
                                    ShareImageExporter.shareBitmap(bmp, "kumalift_workout", s.shareWorkoutCardTitle)
                                } else {
                                    false
                                }
                                if (!ok) {
                                    showFeedback(s.shareFailedToast)
                                }
                            } finally {
                                isExporting = false
                            }
                        }
                    }
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.accentText
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = s.shareExportToAppsButton,
                            tint = colors.accentText
                        )
                    }
                }
            }

            // Optional session selector strip when opened from Profile
            if (allowSessionSwitching && completedWorkouts.size > 1) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(completedWorkouts, key = { it.id }) { session ->
                        val isCur = session.id == activeWorkout.id
                        FilterChip(
                            selected = isCur,
                            onClick = { activeWorkoutId = session.id },
                            label = {
                                Text(
                                    text = session.title.ifBlank { s.workoutCompletedTitle },
                                    maxLines = 1,
                                    fontSize = 11.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surfaceVariant,
                                labelColor = colors.textSecondary,
                                selectedContainerColor = colors.accentTint,
                                selectedLabelColor = colors.accentTextOnTint
                            )
                        )
                    }
                }
            }

            // 2. Fixed Upper Live Preview Stage (with drag-and-drop items + empty-area photo pan/zoom)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .then(
                            if (decodedPhoto != null) {
                                Modifier.pointerInput(selectedPhotoPath) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (photoScale * zoom).coerceIn(1f, 4f)
                                        photoScale = nextScale
                                        val maxPan = (nextScale - 1f) * 480f
                                        photoOffsetX = (photoOffsetX + pan.x * 1.6f).coerceIn(-maxPan, maxPan)
                                        photoOffsetY = (photoOffsetY + pan.y * 1.6f).coerceIn(-maxPan, maxPan)
                                    }
                                }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    SharePreviewStage(
                        aspectRatio = aspectRatio,
                        controller = captureController,
                        maxPreviewHeightDp = null
                    ) { isTransparentExport ->
                        WorkoutShareCardContent(
                            data = shareData,
                            visibleStats = visibleStats,
                            template = template,
                            templateStyle = templateStyle,
                            backgroundMode = effectiveBgMode,
                            accentPreset = accentPreset,
                            photoBitmap = decodedPhoto,
                            photoScale = photoScale,
                            photoOffsetX = photoOffsetX,
                            photoOffsetY = photoOffsetY,
                            athleteTag = athleteTag,
                            showBrandWatermark = showBrandWatermark,
                            itemPositions = customItemPositions,
                            itemScales = customItemScales,
                            activeDragKey = null,
                            selectedItemKey = selectedItemKey,
                            isTransparentExport = isTransparentExport,
                            isExportingRender = captureController.isExportingRender,
                            solidBackgroundColor = Color(solidBgArgb),
                            accentColor = Color(accentArgb),
                            onSelectItem = { selectedItemKey = it },
                            onDragItem = { key, nextPos ->
                                customItemPositions = customItemPositions.toMutableMap().apply {
                                    put(key, nextPos)
                                }
                            },
                            onDragEnd = { key, finalPos ->
                                val nextMap = customItemPositions.toMutableMap().apply {
                                    put(key, finalPos)
                                }
                                persistShareSettings(nextPositions = nextMap)
                            }
                        )
                    }
                }

                // Inline auto-dismissing toast banner inside preview stage
                val currentFeedback = feedbackMessage
                androidx.compose.animation.AnimatedVisibility(
                    visible = currentFeedback != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    if (currentFeedback != null) {
                        Row(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(KumaColors.SurfaceDim.copy(alpha = 0.96f))
                                .border(1.dp, colors.border, PillShape)
                                .clickable {
                                    feedbackMessage = null
                                }
                                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = currentFeedback,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            IconButton(
                                onClick = {
                                    feedbackMessage = null
                                },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = s.shareDismissNotice,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact Element Selector & Size / Position Bar (preserves spacious Preview Stage)
            val activeKey = selectedItemKey
            val defaults = remember(templateStyle, selectedStatIds) {
                ShareLayoutKeys.defaultPositions(
                    style = templateStyle,
                    visibleStatIds = selectedStatIds
                )
            }
            var showElementPickerMenu by remember { mutableStateOf(false) }
            val selectableElements = remember(visibleStats, showBrandWatermark, s) {
                buildList {
                    visibleStats.forEach { add(it.id to it.label) }
                    add(ShareLayoutKeys.WORKOUT_TITLE to s.shareItemTitleLabel)
                    if (showBrandWatermark) {
                        add(ShareLayoutKeys.BRAND_MARK to s.shareItemWatermarkLabel)
                    }
                }
            }
            val activeLabel = selectableElements.firstOrNull { it.first == activeKey }?.second ?: s.edit

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp)
            ) {
                if (activeKey != null) {
                    val currentScale = (customItemScales[activeKey] ?: 1f).coerceIn(0.5f, 2.0f)
                    val currentPos = customItemPositions[activeKey] ?: defaults[activeKey] ?: ShareItemOffset(0.5f, 0.5f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant.copy(alpha = 0.72f))
                            .border(1.dp, colors.accentTint, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Row 1: Element Switcher Dropdown + Size Slider + 100% + Done
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .background(colors.accentTint)
                                        .clickable { showElementPickerMenu = true }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "$activeLabel ${(currentScale * 100).roundToInt()}%",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.accentTextOnTint,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = colors.accentTextOnTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val next = (currentScale - 0.1f).coerceIn(0.5f, 2.0f)
                                    customItemScales = customItemScales.toMutableMap().apply { put(activeKey, next) }
                                    persistShareSettings(nextScales = customItemScales)
                                },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(14.dp))
                            }
                            Slider(
                                value = currentScale,
                                onValueChange = { nextScale ->
                                    customItemScales = customItemScales.toMutableMap().apply {
                                        put(activeKey, nextScale.coerceIn(0.5f, 2.0f))
                                    }
                                },
                                onValueChangeFinished = {
                                    persistShareSettings(nextScales = customItemScales)
                                },
                                valueRange = 0.5f..2.0f,
                                modifier = Modifier.weight(1f).height(24.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.accentFill,
                                    activeTrackColor = colors.accentFill,
                                    inactiveTrackColor = colors.surfaceVariant
                                )
                            )
                            IconButton(
                                onClick = {
                                    val next = (currentScale + 0.1f).coerceIn(0.5f, 2.0f)
                                    customItemScales = customItemScales.toMutableMap().apply { put(activeKey, next) }
                                    persistShareSettings(nextScales = customItemScales)
                                },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(14.dp))
                            }
                            IconButton(
                                onClick = { selectedItemKey = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = s.done, tint = colors.accentText, modifier = Modifier.size(16.dp))
                            }
                        }

                        // Row 2: Nudge Arrows [<-][^][v][->] + Align Presets + Reset Item
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                listOf(
                                    Icons.AutoMirrored.Filled.ArrowBack to (-0.03f to 0f),
                                    Icons.Default.ArrowUpward to (0f to -0.03f),
                                    Icons.Default.ArrowDownward to (0f to 0.03f),
                                    Icons.AutoMirrored.Filled.ArrowForward to (0.03f to 0f)
                                ).forEach { (icon, delta) ->
                                    IconButton(
                                        onClick = {
                                            val next = ShareLayoutKeys.clampOffset(
                                                currentPos.x + delta.first,
                                                currentPos.y + delta.second
                                            )
                                            customItemPositions = customItemPositions.toMutableMap().apply { put(activeKey, next) }
                                            persistShareSettings(nextPositions = customItemPositions)
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(icon, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    s.shareAlignTopAction to ShareLayoutKeys.clampOffset(currentPos.x, 0.08f),
                                    s.shareAlignCenterAction to ShareLayoutKeys.clampOffset(0.5f, 0.5f),
                                    s.shareAlignBottomAction to ShareLayoutKeys.clampOffset(currentPos.x, 0.90f)
                                ).forEach { (alignLabel, targetOffset) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .background(KumaColors.CanvasLowest)
                                            .clickable {
                                                customItemPositions = customItemPositions.toMutableMap().apply { put(activeKey, targetOffset) }
                                                persistShareSettings(nextPositions = customItemPositions)
                                            }
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(alignLabel, fontSize = 10.sp, color = colors.textSecondary)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val nextScales = customItemScales.toMutableMap().apply { remove(activeKey) }
                                        val nextPositions = customItemPositions.toMutableMap().apply { remove(activeKey) }
                                        persistShareSettings(nextPositions = nextPositions, nextScales = nextScales)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = s.shareResetItemAction,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(colors.surfaceVariant)
                                .border(1.dp, colors.border, PillShape)
                                .clickable { showElementPickerMenu = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = s.edit,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accentText
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = s.shareItemTapHint,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary, fontSize = 11.sp)
                        )
                        if (customItemPositions.isNotEmpty() || customItemScales.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    selectedItemKey = null
                                    persistShareSettings(nextPositions = emptyMap(), nextScales = emptyMap())
                                    feedbackMessage = null
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = colors.accentText
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(s.shareResetLayoutAction, color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                DropdownMenu(
                    expanded = showElementPickerMenu,
                    onDismissRequest = { showElementPickerMenu = false },
                    containerColor = KumaColors.SurfaceDim
                ) {
                    selectableElements.forEach { (key, label) ->
                        val isCur = key == activeKey
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    fontWeight = if (isCur) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCur) colors.accentText else colors.textPrimary,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                selectedItemKey = key
                                showElementPickerMenu = false
                            },
                            trailingIcon = if (isCur) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = colors.accentText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }
            }

            // 3. Lower Rounded Control Deck with 3 Huawei Health-style Sub-Tabs: Data | Background | Style
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = KumaColors.SurfaceDim,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    // 3 Sub-Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ShareControlTab.DATA to s.shareTabData,
                            ShareControlTab.BACKGROUND to s.shareTabBackground,
                            ShareControlTab.STYLE to s.shareTabStyle
                        ).forEach { (tab, label) ->
                            val isSelected = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(PillShape)
                                    .background(if (isSelected) colors.surfaceVariant else KumaColors.CanvasLowest)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) colors.accentText.copy(alpha = 0.5f) else colors.border,
                                        shape = PillShape
                                    )
                                    .clickable { activeTab = tab }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.accentText else colors.textSecondary
                                    )
                                )
                            }
                        }
                    }

                    // Tab Body (bounded height, scrollable internally without shifting Preview)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(205.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (activeTab) {
                            ShareControlTab.DATA -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        SectionTitle(s.shareStatsSectionTitle)
                                    }
                                    Text(
                                        text = s.shareStatsSelectedCount(selectedStatIds.size, MAX_WORKOUT_SHARE_STATS),
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.accentText,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                // 4-column circular icon grid (matches video's Workout data picker!)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    maxItemsInEachRow = 4,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val selectedSet = selectedStatIds.toSet()
                                    shareData.candidates.forEach { stat ->
                                        val isActive = selectedSet.contains(stat.id)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    if (!isActive && selectedStatIds.size >= MAX_WORKOUT_SHARE_STATS) {
                                                        showFeedback(s.shareMaxStatsReachedNotice(MAX_WORKOUT_SHARE_STATS))
                                                    } else {
                                                        feedbackMessage = null
                                                        val nextIds = WorkoutShareStatsBuilder.toggleStatSelection(
                                                            currentIds = selectedStatIds,
                                                            targetId = stat.id
                                                        )
                                                        persistShareSettings(nextStatIds = nextIds)
                                                    }
                                                }
                                                .padding(vertical = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isActive) colors.accentFill else colors.surfaceVariant)
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (isActive) colors.accentFill else colors.border,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = stat.iconKey.toVector(),
                                                    contentDescription = stat.label,
                                                    tint = if (isActive) colors.onAccentFill else colors.textSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Text(
                                                text = stat.label,
                                                maxLines = 2,
                                                textAlign = TextAlign.Center,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    lineHeight = 12.sp,
                                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isActive) colors.textPrimary else colors.textSecondary
                                                )
                                            )
                                        }
                                    }
                                }

                                // Brand watermark toggle + Transparent template download
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.shareBrandWatermarkToggle,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary)
                                    )
                                    Switch(
                                        checked = showBrandWatermark,
                                        onCheckedChange = { persistShareSettings(nextWatermark = it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = colors.onAccentFill,
                                            checkedTrackColor = colors.accentFill
                                        )
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (!isExporting) {
                                            saveCardToGallery(true, "kumalift_template", s.shareTemplateSavedToast)
                                        }
                                    },
                                    enabled = !isExporting,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.accentText.copy(alpha = 0.55f))
                                ) {
                                    Icon(Icons.Default.LayersClear, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.accentText)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = s.shareDownloadBlankTemplateButton,
                                        color = colors.accentText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            ShareControlTab.BACKGROUND -> {
                                val selectNoPhotoBackground: (ShareBackgroundMode) -> Unit = { mode ->
                                    ShareImageExporter.deleteTempSharePhoto(selectedPhotoPath)
                                    selectedPhotoPath = null
                                    decodedPhoto = null
                                    noPhotoBackground = mode
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BgOptionTile(
                                        label = s.takePhotoAction,
                                        icon = Icons.Default.CameraAlt,
                                        isSelected = false,
                                        modifier = Modifier.weight(1f),
                                        onClick = { mediaLaunchers.launchCamera() }
                                    )
                                    BgOptionTile(
                                        label = s.chooseFromGalleryAction,
                                        icon = Icons.Default.PhotoLibrary,
                                        isSelected = decodedPhoto != null,
                                        previewBitmap = decodedPhoto,
                                        modifier = Modifier.weight(1f),
                                        onClick = { mediaLaunchers.launchGallery() }
                                    )
                                    BgOptionTile(
                                        label = s.shareBackgroundSolid,
                                        icon = Icons.Default.LayersClear,
                                        isSelected = decodedPhoto == null && noPhotoBackground == ShareBackgroundMode.SOLID_COLOR,
                                        previewColor = Color(solidBgArgb),
                                        modifier = Modifier.weight(1f),
                                        onClick = { selectNoPhotoBackground(ShareBackgroundMode.SOLID_COLOR) }
                                    )
                                    BgOptionTile(
                                        label = s.shareBackgroundGradient,
                                        icon = Icons.Default.Gradient,
                                        isSelected = decodedPhoto == null && noPhotoBackground == ShareBackgroundMode.GRADIENT,
                                        modifier = Modifier.weight(1f),
                                        useGradientPreview = true,
                                        onClick = { selectNoPhotoBackground(ShareBackgroundMode.GRADIENT) }
                                    )
                                }

                                if (decodedPhoto == null && noPhotoBackground == ShareBackgroundMode.SOLID_COLOR) {
                                    SectionTitle(s.shareSolidColorSection)
                                    ShareColorPickerPanel(
                                        colorArgb = solidBgArgb,
                                        includeAlpha = true,
                                        onColorChanged = { solidBgArgb = it },
                                        onColorCommitted = { persistShareSettings(nextSolidBgArgb = it) }
                                    )
                                } else if (decodedPhoto != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = s.sharePanZoomHint,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                                        )
                                        TextButton(
                                            onClick = {
                                                photoScale = 1f
                                                photoOffsetX = 0f
                                                photoOffsetY = 0f
                                            }
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.accentText)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(s.shareResetPhotoPosition, color = colors.accentText, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }

                            ShareControlTab.STYLE -> {
                                SectionTitle(s.shareTemplateStyleSection)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        listOf(
                                            ShareCardTemplateStyle.HEVY_CLASSIC to s.shareTemplateHevyClassic,
                                            ShareCardTemplateStyle.BOLD_CENTER to s.shareTemplateBoldCenter,
                                            ShareCardTemplateStyle.MINIMAL_CORNER to s.shareTemplateMinimalCorner
                                        ).forEach { (styleOpt, label) ->
                                            val isSelected = activeCustomSlotIndex == null && templateStyle == styleOpt
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSelected) colors.accentTint else colors.surfaceVariant)
                                                    .border(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = if (isSelected) colors.accentText else colors.border,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable {
                                                        activeCustomSlotIndex = null
                                                        templateStyle = styleOpt
                                                        // Apply template's preset item placements smoothly
                                                        persistShareSettings(nextPositions = emptyMap())
                                                    }
                                                    .padding(horizontal = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) colors.accentText else colors.textPrimary
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        (0..2).forEach { slotIdx ->
                                            val slot = customStyleSlots.firstOrNull { it.slotIndex == slotIdx }
                                            val isSelected = activeCustomSlotIndex == slotIdx
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSelected) colors.accentTint else colors.surfaceVariant)
                                                    .border(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = if (isSelected) colors.accentText else colors.border,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .combinedClickable(
                                                        onClick = {
                                                            if (slot == null) {
                                                                slotModalName = s.shareCustomStyleDefaultName(slotIdx + 1)
                                                                slotModalIndex = slotIdx
                                                            } else if (isSelected) {
                                                                slotModalName = slot.name
                                                                slotModalIndex = slotIdx
                                                            } else {
                                                                applyCustomStyleSlot(slot)
                                                            }
                                                        },
                                                        onLongClick = {
                                                            if (slot != null) {
                                                                slotModalName = slot.name
                                                                slotModalIndex = slotIdx
                                                            }
                                                        }
                                                    )
                                                    .padding(horizontal = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (slot == null) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = s.shareSaveCustomStyleTitle,
                                                        tint = colors.textSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                } else {
                                                    Text(
                                                        text = slot.name,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSelected) colors.accentText else colors.textPrimary
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                SectionTitle(s.shareAspectRatioSection)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        ShareAspectRatio.SQUARE to s.shareAspectSquare,
                                        ShareAspectRatio.PORTRAIT to s.shareAspectPortrait,
                                        ShareAspectRatio.STORY to s.shareAspectStory
                                    ).forEach { (ratio, label) ->
                                        ShareSelectorChip(
                                            selected = aspectRatio == ratio,
                                            label = label,
                                            onClick = { aspectRatio = ratio }
                                        )
                                    }
                                }

                                SectionTitle(s.shareAccentColorSection)
                                ShareColorPickerPanel(
                                    colorArgb = accentArgb,
                                    includeAlpha = false,
                                    onColorChanged = { accentArgb = it },
                                    onColorCommitted = { persistShareSettings(nextAccentArgb = it) }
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

@Composable
private fun BgOptionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    previewBitmap: ImageBitmap? = null,
    previewColor: Color? = null,
    useGradientPreview: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.85f)
                .clip(RoundedCornerShape(12.dp))
                .then(
                    when {
                        useGradientPreview -> Modifier.background(
                            Brush.verticalGradient(listOf(colors.surfaceVariant, KumaColors.CanvasLowest))
                        )
                        previewColor != null -> Modifier.background(previewColor)
                        else -> Modifier.background(colors.surfaceVariant)
                    }
                )
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.accentText else colors.border,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val iconTint = when {
                    previewColor != null && previewColor.alpha > 0.45f -> ShareTokens.resolveOnAccentColor(previewColor)
                    isSelected -> colors.accentText
                    else -> colors.textSecondary
                }
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(colors.accentFill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = colors.onAccentFill,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                color = if (isSelected) colors.accentText else colors.textSecondary,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        )
    }
}

@Composable
internal fun SectionTitle(text: String) {
    val colors = LocalKumaColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
    )
}

@Composable
internal fun ShareSelectorChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    val colors = LocalKumaColors.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surfaceVariant,
            labelColor = colors.textPrimary,
            selectedContainerColor = colors.accentTint,
            selectedLabelColor = colors.accentTextOnTint
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.border,
            selectedBorderColor = colors.accentText
        )
    )
}
