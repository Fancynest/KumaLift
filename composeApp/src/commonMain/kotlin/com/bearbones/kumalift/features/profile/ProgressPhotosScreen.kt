package com.bearbones.kumalift.features.profile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.graphics.graphicsLayer
import com.bearbones.kumalift.core.designsystem.KumaAnimatedVisibility
import com.bearbones.kumalift.core.designsystem.KumaLottie
import com.bearbones.kumalift.core.designsystem.KumaLottieAsset
import com.bearbones.kumalift.core.designsystem.KumaMotion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaBadge
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaDialog
import com.bearbones.kumalift.core.designsystem.KumaDeleteConfirmationDialog
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaLogoMark
import com.bearbones.kumalift.core.designsystem.KumaTheme
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaKeyboardAvoidance
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaBottomScrollClearance
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.media.ProgressPhotoImage
import com.bearbones.kumalift.core.media.ShareImageExporter
import com.bearbones.kumalift.core.media.ShareSaveStatus
import com.bearbones.kumalift.core.media.deleteProgressPhotoFile
import com.bearbones.kumalift.core.media.openAppPermissionSettings
import com.bearbones.kumalift.core.media.rememberProgressPhotoMediaLaunchers
import com.bearbones.kumalift.core.media.shareProgressPhotoWithSummary
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.core.util.IdGenerator
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.UnitConverters
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.data.repository.ProgressPhotoRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.BodyMeasurementUnit
import com.bearbones.kumalift.domain.model.FitnessHistoryOrganizer
import com.bearbones.kumalift.domain.model.ProgressPhotoEntry
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.groupProgressPhotosByMonth
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ProgressPhotosViewTab {
    TIMELINE,
    COMPARE
}

@Composable
fun ProgressPhotosScreen(
    progressPhotoRepository: ProgressPhotoRepository,
    settingsRepository: SettingsRepository,
    onNavigateBack: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val photos by progressPhotoRepository.photos.collectAsState()
    val settings by settingsRepository.settings.collectAsState()

    val weightUnit = settings.units.weightUnit
    val lengthUnit = settings.units.bodyMeasurementUnit
    val language = settings.appearance.language

    var activeTab by rememberSaveable { mutableStateOf(ProgressPhotosViewTab.TIMELINE) }
    var pendingNewPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedDetailPhotoId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedDetailPhoto = remember(selectedDetailPhotoId, photos) {
        selectedDetailPhotoId?.let { id -> photos.firstOrNull { it.id == id } }
    }
    var photoPendingDelete by remember { mutableStateOf<ProgressPhotoEntry?>(null) }
    var showCameraPermissionDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val referenced = photos.map { it.imagePath }.toSet()
        withContext(Dispatchers.IO) {
            com.bearbones.kumalift.core.media.cleanupOrphanProgressPhotoFiles(
                referencedPaths = referenced,
                excludePath = pendingNewPhotoPath
            )
        }
    }

    val mediaLaunchers = rememberProgressPhotoMediaLaunchers(
        onPhotoReady = { savedPath -> pendingNewPhotoPath = savedPath },
        onCameraPermissionDenied = { showCameraPermissionDialog = true }
    )

    KumaBackHandler(enabled = true) {
        when {
            photoPendingDelete != null -> photoPendingDelete = null
            selectedDetailPhoto != null -> selectedDetailPhotoId = null
            pendingNewPhotoPath != null -> {
                deleteProgressPhotoFile(pendingNewPhotoPath)
                pendingNewPhotoPath = null
            }
            showCameraPermissionDialog -> showCameraPermissionDialog = false
            else -> onNavigateBack()
        }
    }

    val monthlyGroups = remember(photos) { groupProgressPhotosByMonth(photos) }
    val expandedMonths = remember { mutableStateMapOf<String, Boolean>() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KumaColors.CanvasLowest)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KumaColors.SurfaceDim)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KumaColors.SurfaceContainer)
                        .clickable(onClick = onNavigateBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.back,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = s.progressPhotosTitle,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp,
                    bottom = rememberKumaBottomScrollClearance(24.dp)
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Privacy Indicator Banner
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(KumaColors.SurfaceContainerLow)
                            .border(1.dp, KumaColors.BorderDefault, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = colors.accentText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = s.progressPhotosPrivacyBanner,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }

                // Capture & Gallery Actions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { mediaLaunchers.launchCamera() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentFill,
                                contentColor = colors.onAccentFill
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            KumaFitText(
                                text = s.takePhotoAction,
                                maxLines = 1,
                                minFontSize = 10.sp,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        OutlinedButton(
                            onClick = { mediaLaunchers.launchGallery() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            KumaFitText(
                                text = s.chooseFromGalleryAction,
                                maxLines = 1,
                                minFontSize = 10.sp,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // View Switcher (Timeline / Before & After)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PillShape)
                            .background(KumaColors.SurfaceContainer)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ProgressTabPill(
                            title = s.timelinePhotosTab,
                            selected = activeTab == ProgressPhotosViewTab.TIMELINE,
                            onClick = { activeTab = ProgressPhotosViewTab.TIMELINE },
                            modifier = Modifier.weight(1f)
                        )
                        ProgressTabPill(
                            title = s.comparePhotosTab,
                            selected = activeTab == ProgressPhotosViewTab.COMPARE,
                            onClick = { activeTab = ProgressPhotosViewTab.COMPARE },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (activeTab == ProgressPhotosViewTab.TIMELINE) {
                    if (photos.isEmpty()) {
                        item {
                            KumaCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = KumaColors.SurfaceContainerLow,
                                cornerRadius = 18.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    KumaLottie(
                                        asset = KumaLottieAsset.PHOTOS_EMPTY,
                                        modifier = Modifier.size(88.dp),
                                        isPlaying = true,
                                        loop = false,
                                        contentDescription = s.progressPhotosEmptyTitle
                                    )
                                    Text(
                                        text = s.progressPhotosEmptyTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = s.progressPhotosEmptyBody,
                                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(monthlyGroups, key = { it.key }) { group ->
                            val isExpanded = expandedMonths[group.key] ?: false
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KumaColors.SurfaceContainer)
                                        .clickable { expandedMonths[group.key] = !isExpanded }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = FitnessHistoryOrganizer.formatMonthYearHeader(group.year, group.monthNumber, s),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary
                                            )
                                        )
                                        Text(
                                            text = s.progressPhotosDashboardSubtitle(group.photos.size),
                                            style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                                        )
                                    }
                                    val chevronRotation = animateFloatAsState(
                                        targetValue = if (isExpanded) 180f else 0f,
                                        animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.88f, stiffness = 500f)
                                    ).value
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                                    )
                                }

                                KumaAnimatedVisibility(visible = isExpanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        group.photos.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                pair.forEach { entry ->
                                                    ProgressPhotoGridCard(
                                                        entry = entry,
                                                        weightUnit = weightUnit,
                                                        language = language,
                                                        s = s,
                                                        onClick = { selectedDetailPhotoId = entry.id },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                if (pair.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        ProgressPhotoComparisonSection(
                            photos = photos,
                            weightUnit = weightUnit,
                            language = language,
                            s = s
                        )
                    }
                }

            }
        }
    }

    pendingNewPhotoPath?.let { path ->
        AddProgressPhotoDetailsDialog(
            imagePath = path,
            defaultBodyweightKg = settings.profile.bodyweightKg,
            weightUnit = weightUnit,
            lengthUnit = lengthUnit,
            language = language,
            onDismiss = {
                deleteProgressPhotoFile(path)
                pendingNewPhotoPath = null
            },
            onSave = { entry ->
                progressPhotoRepository.addPhoto(entry)
                pendingNewPhotoPath = null
            }
        )
    }

    selectedDetailPhoto?.let { detail ->
        ProgressPhotoDetailDialog(
            entry = detail,
            weightUnit = weightUnit,
            lengthUnit = lengthUnit,
            language = language,
            onDismiss = { selectedDetailPhotoId = null },
            onDeleteRequest = { photoPendingDelete = detail }
        )
    }

    photoPendingDelete?.let { target ->
        KumaDeleteConfirmationDialog(
            title = s.progressPhotoDeleteTitle,
            message = s.progressPhotoDeleteMessage,
            confirmText = s.delete,
            cancelText = s.cancel,
            onConfirm = {
                progressPhotoRepository.deletePhoto(target.id)
                photoPendingDelete = null
                if (selectedDetailPhotoId == target.id) {
                    selectedDetailPhotoId = null
                }
            },
            onDismiss = { photoPendingDelete = null }
        )
    }

    if (showCameraPermissionDialog) {
        KumaAlertDialog(
            onDismissRequest = { showCameraPermissionDialog = false },
            containerColor = KumaColors.SurfaceDim,
            title = {
                Text(
                    text = s.cameraPermissionDeniedTitle,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = s.cameraPermissionDeniedMessage,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCameraPermissionDialog = false
                        openAppPermissionSettings()
                    }
                ) {
                    Text(s.openSettingsAction, color = colors.accentText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCameraPermissionDialog = false
                        mediaLaunchers.launchGallery()
                    }
                ) {
                    Text(s.chooseFromGalleryAction, color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProgressTabPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    val reducedMotion = LocalKumaReducedMotion.current
    val (interactionSource, pressScale) = rememberKumaPressScale(targetScale = 0.95f)
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accentFill else KumaColors.SurfaceContainer,
        animationSpec = KumaMotion.colorSpec(reducedMotion)
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.onAccentFill else colors.textSecondary,
        animationSpec = KumaMotion.colorSpec(reducedMotion)
    )
    Box(
        modifier = modifier
            .kumaScale(pressScale)
            .clip(PillShape)
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        KumaFitText(
            text = title,
            maxLines = 1,
            minFontSize = 9.5.sp,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        )
    }
}

@Composable
private fun ProgressPhotoGridCard(
    entry: ProgressPhotoEntry,
    weightUnit: WeightUnit,
    language: AppLanguage,
    s: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    KumaCard(
        modifier = modifier.clickable(onClick = onClick),
        backgroundColor = KumaColors.SurfaceContainer,
        cornerRadius = 16.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.8f)
            ) {
                ProgressPhotoImage(
                    imagePath = entry.imagePath,
                    contentDescription = entry.note.ifBlank { s.progressPhotosTitle },
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(KumaColors.CanvasLowest.copy(alpha = 0.72f))
                        .padding(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = s.privateOnlyBadge,
                        tint = colors.accentText,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = FitnessHistoryOrganizer.formatFullDateWithYear(entry.capturedDateEpochMs, "", s),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
                entry.bodyweightKg?.let { kg ->
                    val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
                    val formatted = NumberFormatUtils.formatDecimal(
                        UnitConverters.toDisplayWeight(kg, weightUnit),
                        language,
                        decimals = 1,
                        trimTrailingZeros = true
                    )
                    Text(
                        text = "$formatted $unitLabel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accentText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgressPhotoComparisonSection(
    photos: List<ProgressPhotoEntry>,
    weightUnit: WeightUnit,
    language: AppLanguage,
    s: AppStrings
) {
    val colors = LocalKumaColors.current
    if (photos.size < 2) {
        KumaCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = KumaColors.SurfaceContainerLow,
            cornerRadius = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Compare,
                    contentDescription = null,
                    tint = colors.accentText,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = s.progressPhotoNeedTwoCompare,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary),
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val ascending = remember(photos) { photos.sortedBy { it.capturedDateEpochMs } }
    var beforeId by remember(ascending) { mutableStateOf(ascending.first().id) }
    var afterId by remember(ascending) { mutableStateOf(ascending.last().id) }

    val beforePhoto = ascending.firstOrNull { it.id == beforeId } ?: ascending.first()
    val afterPhoto = ascending.firstOrNull { it.id == afterId } ?: ascending.last()
    val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
    var activePickerTarget by remember { mutableStateOf<Int?>(null) } // 0 = Before, 1 = After
    val scope = rememberCoroutineScope()
    val exportGraphicsLayer = rememberGraphicsLayer()
    var exportStatusMsg by remember { mutableStateOf<String?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    val elapsedDays = (abs(afterPhoto.capturedDateEpochMs - beforePhoto.capturedDateEpochMs) / 86_400_000L).toInt()
    val bwBefore = beforePhoto.bodyweightKg
    val bwAfter = afterPhoto.bodyweightKg
    var isFullFrame by remember { mutableStateOf(false) }
    var isAdjustingFrame by remember { mutableStateOf(false) }
    var beforeTransform by remember(beforePhoto.id) { mutableStateOf(PhotoFrameTransform()) }
    var afterTransform by remember(afterPhoto.id) { mutableStateOf(PhotoFrameTransform()) }
    var previewBoxSize by remember { mutableStateOf(IntSize.Zero) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Compact framing controls: Full/Fill + Adjust + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(PillShape)
                    .background(KumaColors.SurfaceContainer)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(false to s.progressPhotoFillFrameLabel, true to s.progressPhotoFullFrameLabel).forEach { (full, label) ->
                    val sel = isFullFrame == full
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(if (sel) colors.accentFill else Color.Transparent)
                            .clickable { isFullFrame = full }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (sel) colors.onAccentFill else colors.textSecondary
                            )
                        )
                    }
                }
            }

            FilterChip(
                selected = isAdjustingFrame,
                onClick = { isAdjustingFrame = !isAdjustingFrame },
                label = {
                    Text(
                        text = s.progressPhotoAdjustFrameLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.accentTint,
                    selectedLabelColor = colors.accentTextOnTint,
                    containerColor = KumaColors.SurfaceContainer,
                    labelColor = colors.textSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isAdjustingFrame,
                    borderColor = colors.border,
                    selectedBorderColor = colors.accentFill
                ),
                shape = PillShape
            )

            if (beforeTransform.isModified || afterTransform.isModified) {
                TextButton(
                    onClick = {
                        beforeTransform = PhotoFrameTransform()
                        afterTransform = PhotoFrameTransform()
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = s.progressPhotoResetFrameLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accentText,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        KumaCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = KumaColors.SurfaceContainer,
            cornerRadius = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ComparisonSideCard(
                        badgeText = s.progressPhotoBeforeLabel,
                        entry = beforePhoto,
                        weightUnit = weightUnit,
                        language = language,
                        s = s,
                        isFullFrame = isFullFrame,
                        isAdjustingFrame = isAdjustingFrame,
                        transform = beforeTransform,
                        onTransformChange = { beforeTransform = it },
                        onImageBoxSizeChanged = { previewBoxSize = it },
                        onClick = { if (!isAdjustingFrame) activePickerTarget = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    ComparisonSideCard(
                        badgeText = s.progressPhotoAfterLabel,
                        entry = afterPhoto,
                        weightUnit = weightUnit,
                        language = language,
                        s = s,
                        isFullFrame = isFullFrame,
                        isAdjustingFrame = isAdjustingFrame,
                        transform = afterTransform,
                        onTransformChange = { afterTransform = it },
                        onImageBoxSizeChanged = { previewBoxSize = it },
                        onClick = { if (!isAdjustingFrame) activePickerTarget = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Elapsed Days & Weight Summary
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KumaBadge(text = s.daysElapsedLabel(elapsedDays), isPr = false)
                    if (bwBefore != null && bwAfter != null) {
                        val dispDelta = UnitConverters.toDisplayWeight(bwAfter - bwBefore, weightUnit)
                        val sign = if (dispDelta > 0.0) "+" else ""
                        val formattedDelta = NumberFormatUtils.formatDecimal(dispDelta, language, decimals = 1, trimTrailingZeros = true)
                        KumaBadge(text = "${s.progressPhotoWeightLabel}: $sign$formattedDelta $unitLabel", isPr = true)
                    }
                }
            }
        }

        // Off-screen 4:5 export card recorded cleanly without interactive labels
        Box(
            modifier = Modifier
                .alpha(0f)
                .layout { measurable, _ ->
                    val wPx = 390.dp.roundToPx()
                    val hPx = 488.dp.roundToPx()
                    val placeable = measurable.measure(Constraints.fixed(wPx, hPx))
                    layout(0, 0) {
                        placeable.place(0, 0)
                    }
                }
                .drawWithContent {
                    exportGraphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                }
        ) {
            BeforeAfterExportCard(
                beforePhoto = beforePhoto,
                afterPhoto = afterPhoto,
                elapsedDays = elapsedDays,
                weightUnit = weightUnit,
                language = language,
                s = s,
                isFullFrame = isFullFrame,
                beforeTransform = beforeTransform,
                afterTransform = afterTransform,
                previewBoxSize = previewBoxSize,
                modifier = Modifier.fillMaxSize()
            )
        }

        OutlinedButton(
            onClick = {
                if (isExporting) return@OutlinedButton
                isExporting = true
                scope.launch {
                    try {
                        val bmp = exportGraphicsLayer.toImageBitmap()
                        val status = ShareImageExporter.saveBitmapToGallery(bmp, "kumalift_progress")
                        exportStatusMsg = when (status) {
                            ShareSaveStatus.SUCCESS -> s.shareSavedToGalleryToast
                            ShareSaveStatus.ERROR_UNSUPPORTED -> s.shareUnsupportedOsToast
                            ShareSaveStatus.ERROR_WRITE -> s.shareFailedToast
                        }
                    } finally {
                        isExporting = false
                    }
                }
            },
            enabled = !isExporting,
            shape = PillShape,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = s.shareDownloadPngButton,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            )
        }

        exportStatusMsg?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall.copy(color = colors.accentText),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }

    activePickerTarget?.let { target ->
        val isBefore = target == 0
        val selectedId = if (isBefore) beforePhoto.id else afterPhoto.id
        ProgressPhotoPickerBottomSheet(
            title = if (isBefore) s.progressPhotoSelectOlderLabel else s.progressPhotoSelectNewerLabel,
            photos = ascending.asReversed(),
            selectedPhotoId = selectedId,
            strings = s,
            onSelect = { chosen ->
                if (isBefore) beforeId = chosen.id else afterId = chosen.id
                activePickerTarget = null
            },
            onDismiss = { activePickerTarget = null }
        )
    }
}

private data class PhotoFrameTransform(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    val isModified: Boolean
        get() = scale != 1f || offsetX != 0f || offsetY != 0f
}

@Composable
private fun BeforeAfterExportCard(
    beforePhoto: ProgressPhotoEntry,
    afterPhoto: ProgressPhotoEntry,
    elapsedDays: Int,
    weightUnit: WeightUnit,
    language: AppLanguage,
    s: AppStrings,
    isFullFrame: Boolean,
    beforeTransform: PhotoFrameTransform,
    afterTransform: PhotoFrameTransform,
    previewBoxSize: IntSize,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg

    Column(
        modifier = modifier
            .background(KumaColors.SurfaceDim)
            .border(1.dp, colors.border, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header with real KumaLift logo + progression pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                KumaLogoMark(
                    modifier = Modifier.size(20.dp),
                    accentColor = colors.accentFill,
                    darkColor = colors.onAccentFill
                )
                Text(
                    text = s.appName,
                    style = KumaTheme.typography.brandLogo.copy(
                        fontSize = 14.sp,
                        color = colors.textPrimary
                    )
                )
            }
            KumaBadge(text = s.daysElapsedLabel(elapsedDays), isPr = false)
        }

        // Before & After 2-column comparison matching preview aspectRatio(0.65f)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(
                Triple(s.progressPhotoBeforeLabel, beforePhoto, beforeTransform to false),
                Triple(s.progressPhotoAfterLabel, afterPhoto, afterTransform to true)
            ).forEach { (badgeLabel, entry, meta) ->
                val (tf, isAfter) = meta
                var exportBoxSize by remember { mutableStateOf(IntSize.Zero) }
                val ratioX = if (previewBoxSize.width > 0 && exportBoxSize.width > 0) {
                    exportBoxSize.width.toFloat() / previewBoxSize.width.toFloat()
                } else 1f
                val ratioY = if (previewBoxSize.height > 0 && exportBoxSize.height > 0) {
                    exportBoxSize.height.toFloat() / previewBoxSize.height.toFloat()
                } else 1f

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(KumaColors.SurfaceContainer)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.65f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KumaColors.SurfaceDim)
                            .onSizeChanged { exportBoxSize = it }
                    ) {
                        ProgressPhotoImage(
                            imagePath = entry.imagePath,
                            contentDescription = badgeLabel,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = tf.scale
                                    scaleY = tf.scale
                                    translationX = tf.offsetX * ratioX
                                    translationY = tf.offsetY * ratioY
                                },
                            contentScale = if (isFullFrame) ContentScale.Fit else ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            KumaBadge(text = badgeLabel, isPr = isAfter)
                        }
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = FitnessHistoryOrganizer.formatFullDateWithYear(entry.capturedDateEpochMs, "", s),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        )
                        entry.bodyweightKg?.let { kg ->
                            val formatted = NumberFormatUtils.formatDecimal(
                                UnitConverters.toDisplayWeight(kg, weightUnit),
                                language,
                                decimals = 1,
                                trimTrailingZeros = true
                            )
                            Text(
                                text = "$formatted $unitLabel",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.accentText,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    fontSize = 12.sp
                                )
                            )
                        }
                    }
                }
            }
        }

        // Clean Footer
        val bwBefore = beforePhoto.bodyweightKg
        val bwAfter = afterPhoto.bodyweightKg
        if (bwBefore != null && bwAfter != null) {
            val dispDelta = UnitConverters.toDisplayWeight(bwAfter - bwBefore, weightUnit)
            val sign = if (dispDelta > 0.0) "+" else ""
            val formattedDelta = NumberFormatUtils.formatDecimal(dispDelta, language, decimals = 1, trimTrailingZeros = true)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.border)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.progressPhotoWeightLabel,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = "$sign$formattedDelta $unitLabel",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgressPhotoPickerBottomSheet(
    title: String,
    photos: List<ProgressPhotoEntry>,
    selectedPhotoId: String,
    strings: AppStrings,
    onSelect: (ProgressPhotoEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalKumaColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeZone = remember { TimeZone.currentSystemDefault() }
    val groupedByDate = remember(photos) {
        photos.groupBy { entry ->
            FitnessHistoryOrganizer.formatFullDateWithYear(entry.capturedDateEpochMs, "", strings)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KumaColors.SurfaceDim,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                groupedByDate.forEach { (dateLabel, dayPhotos) ->
                    item(key = "header_$dateLabel") {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary
                            )
                        )
                    }
                    val rows = dayPhotos.chunked(3)
                    items(rows.size, key = { rIdx -> "${dateLabel}_$rIdx" }) { rIdx ->
                        val rowItems = rows[rIdx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { photo ->
                                val isSelected = photo.id == selectedPhotoId
                                val ldt = Instant.fromEpochMilliseconds(photo.capturedDateEpochMs)
                                    .toLocalDateTime(timeZone)
                                val timeText = "${ldt.hour.toString().padStart(2, '0')}:${ldt.minute.toString().padStart(2, '0')}"
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.8f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) colors.accentFill else colors.border,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelect(photo) }
                                ) {
                                    ProgressPhotoImage(
                                        imagePath = photo.imagePath,
                                        contentDescription = "$dateLabel $timeText",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(KumaColors.SurfaceDim.copy(alpha = 0.78f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = timeText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp
                                            )
                                        )
                                    }
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(colors.accentFill),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = colors.onAccentFill,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonSideCard(
    badgeText: String,
    entry: ProgressPhotoEntry,
    weightUnit: WeightUnit,
    language: AppLanguage,
    s: AppStrings,
    isFullFrame: Boolean,
    isAdjustingFrame: Boolean,
    transform: PhotoFrameTransform,
    onTransformChange: (PhotoFrameTransform) -> Unit,
    onImageBoxSizeChanged: (IntSize) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(KumaColors.SurfaceDim)
            .clickable(enabled = !isAdjustingFrame, onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            KumaBadge(text = badgeText, isPr = badgeText == s.progressPhotoAfterLabel)
            if (!isAdjustingFrame) {
                Text(
                    text = s.progressPhotoChangePhotoLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.accentText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    )
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.65f)
                .clip(RoundedCornerShape(10.dp))
                .background(KumaColors.SurfaceContainer)
                .then(
                    if (isAdjustingFrame) Modifier.border(1.dp, colors.accentFill, RoundedCornerShape(10.dp))
                    else Modifier
                )
                .onSizeChanged(onImageBoxSizeChanged)
                .then(
                    if (isAdjustingFrame) {
                        Modifier.pointerInput(entry.id) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (transform.scale * zoom).coerceIn(1f, 3f)
                                val maxPanX = size.width * (nextScale - 1f) * 0.5f + size.width * 0.25f
                                val maxPanY = size.height * (nextScale - 1f) * 0.5f + size.height * 0.25f
                                onTransformChange(
                                    transform.copy(
                                        scale = nextScale,
                                        offsetX = (transform.offsetX + pan.x).coerceIn(-maxPanX, maxPanX),
                                        offsetY = (transform.offsetY + pan.y).coerceIn(-maxPanY, maxPanY)
                                    )
                                )
                            }
                        }
                    } else Modifier
                )
        ) {
            ProgressPhotoImage(
                imagePath = entry.imagePath,
                contentDescription = badgeText,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = transform.scale
                        scaleY = transform.scale
                        translationX = transform.offsetX
                        translationY = transform.offsetY
                    },
                contentScale = if (isFullFrame) ContentScale.Fit else ContentScale.Crop
            )
        }
        Text(
            text = FitnessHistoryOrganizer.formatFullDateWithYear(entry.capturedDateEpochMs, "", s),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        )
        entry.bodyweightKg?.let { kg ->
            val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
            val formatted = NumberFormatUtils.formatDecimal(
                UnitConverters.toDisplayWeight(kg, weightUnit),
                language,
                decimals = 1,
                trimTrailingZeros = true
            )
            Text(
                text = "$formatted $unitLabel",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.accentText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddProgressPhotoDetailsDialog(
    imagePath: String,
    defaultBodyweightKg: Double?,
    weightUnit: WeightUnit,
    lengthUnit: BodyMeasurementUnit = BodyMeasurementUnit.CM,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (ProgressPhotoEntry) -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
    val lengthLabel = if (lengthUnit == BodyMeasurementUnit.IN) s.sizeUnitIn else s.sizeUnitCm

    val timeZone = remember { TimeZone.currentSystemDefault() }
    val today = remember { Clock.System.now().toLocalDateTime(timeZone).date }
    var selectedDate by remember { mutableStateOf(today) }
    var showDatePicker by remember { mutableStateOf(false) }
    val daysAgo = selectedDate.daysUntil(today).coerceAtLeast(0)
    var weightText by remember(defaultBodyweightKg, weightUnit) {
        mutableStateOf(
            defaultBodyweightKg?.let { kg ->
                NumberFormatUtils.formatDecimal(
                    UnitConverters.toDisplayWeight(kg, weightUnit),
                    language,
                    decimals = 1,
                    trimTrailingZeros = true
                )
            }.orEmpty()
        )
    }
    var waistText by remember { mutableStateOf("") }
    var chestText by remember { mutableStateOf("") }
    var armsText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    KumaDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) { requestClose ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = KumaColors.SurfaceDim,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kumaKeyboardAvoidance()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.addProgressPhotoDetailsTitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary
                        )
                    )
                    IconButton(onClick = requestClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = s.close,
                            tint = colors.textSecondary
                        )
                    }
                }

                ProgressPhotoImage(
                    imagePath = imagePath,
                    contentDescription = s.addProgressPhotoDetailsTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )

                Text(
                    text = s.progressPhotoDateOffsetLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 7, 30, 90).forEach { presetDays ->
                        val labelText = if (presetDays == 0) {
                            s.progressPhotoDateTodayOption
                        } else {
                            s.daysElapsedLabel(presetDays)
                        }
                        KumaProgressFilterChip(
                            selected = daysAgo == presetDays,
                            onClick = { selectedDate = today.minus(presetDays, DateTimeUnit.DAY) },
                            labelText = labelText
                        )
                    }
                }

                val formattedSelectedDate = remember(selectedDate, language) {
                    val monthShort = s.monthNamesFull.getOrElse(selectedDate.monthNumber - 1) { "" }.take(3)
                    if (monthShort.isNotBlank()) {
                        "${selectedDate.dayOfMonth} $monthShort ${selectedDate.year}"
                    } else {
                        "${selectedDate.dayOfMonth}/${selectedDate.monthNumber}/${selectedDate.year}"
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KumaColors.SurfaceContainerHigh)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = s.progressPhotoDatePickDaysAgoHint,
                        tint = colors.accentText,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.progressPhotoDatePickDaysAgoHint,
                            style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                        )
                        Text(
                            text = formattedSelectedDate,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        )
                    }
                    KumaBadge(
                        text = if (daysAgo == 0) s.progressPhotoDateTodayOption else s.daysElapsedLabel(daysAgo),
                        backgroundColor = colors.accentTint,
                        contentColor = colors.accentTextOnTint
                    )
                }

                if (showDatePicker) {
                    val pickerState = rememberDatePickerState(
                        initialSelectedDateMillis = selectedDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                        selectableDates = object : SelectableDates {
                            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                                val date = Instant.fromEpochMilliseconds(utcTimeMillis)
                                    .toLocalDateTime(TimeZone.UTC).date
                                return date <= today
                            }
                        }
                    )
                    DatePickerDialog(
                        onDismissRequest = { showDatePicker = false },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    pickerState.selectedDateMillis?.let { millis ->
                                        selectedDate = Instant.fromEpochMilliseconds(millis)
                                            .toLocalDateTime(TimeZone.UTC).date
                                    }
                                    showDatePicker = false
                                }
                            ) {
                                Text(s.done, color = colors.accentText, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDatePicker = false }) {
                                Text(s.cancel, color = colors.textSecondary)
                            }
                        },
                        colors = DatePickerDefaults.colors(containerColor = KumaColors.SurfaceDim)
                    ) {
                        DatePicker(
                            state = pickerState,
                            colors = DatePickerDefaults.colors(
                                containerColor = KumaColors.SurfaceDim,
                                titleContentColor = colors.textSecondary,
                                headlineContentColor = colors.textPrimary,
                                weekdayContentColor = colors.textSecondary,
                                subheadContentColor = colors.textSecondary,
                                yearContentColor = colors.textPrimary,
                                currentYearContentColor = colors.accentText,
                                selectedYearContentColor = colors.onAccentFill,
                                selectedYearContainerColor = colors.accentFill,
                                dayContentColor = colors.textPrimary,
                                disabledDayContentColor = colors.textSubtle.copy(alpha = 0.4f),
                                selectedDayContentColor = colors.onAccentFill,
                                selectedDayContainerColor = colors.accentFill,
                                todayContentColor = colors.accentText,
                                todayDateBorderColor = colors.accentText
                            )
                        )
                    }
                }

                NumericMetricInputField(
                    label = "${s.bodyWeightMeasureLabel} ($unitLabel)",
                    value = weightText,
                    onValueChange = { weightText = it },
                    keyboardType = KeyboardType.Decimal
                )

                val bodyFields = listOf(
                    Triple("${s.waistMeasurementLabel} ($lengthLabel)", waistText) { v: String -> waistText = v },
                    Triple("${s.chestMeasurementLabel} ($lengthLabel)", chestText) { v: String -> chestText = v },
                    Triple("${s.armsMeasurementLabel} ($lengthLabel)", armsText) { v: String -> armsText = v }
                )
                val cols = if (KumaTheme.metrics.isCompactOrNarrower) 2 else 3
                bodyFields.chunked(cols).forEach { rowFields ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowFields.forEach { (fieldLabel, fieldValue, onFieldChange) ->
                            NumericMetricInputField(
                                label = fieldLabel,
                                value = fieldValue,
                                onValueChange = onFieldChange,
                                modifier = Modifier.weight(1f),
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(300) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(s.readinessNotesLabel) },
                    placeholder = { Text(s.progressPhotoNotesHint) },
                    shape = RoundedCornerShape(12.dp),
                    colors = progressDialogInputColors()
                )

                Button(
                    onClick = {
                        val now = currentEpochMillis()
                        val capturedAt = if (selectedDate == today) {
                            now
                        } else {
                            (selectedDate.atStartOfDayIn(timeZone).toEpochMilliseconds() + 12 * 3_600_000L)
                                .coerceIn(1L, now)
                        }
                        val parsedBwKg = NumberFormatUtils.parseDecimalInput(weightText)
                            ?.takeIf { it.isFinite() && it in 10.0..1000.0 }
                            ?.let { UnitConverters.toStorageWeightKg(it, weightUnit) }
                        val entry = ProgressPhotoEntry(
                            id = IdGenerator.progressPhotoId(),
                            imagePath = imagePath,
                            capturedDateEpochMs = capturedAt,
                            bodyweightKg = parsedBwKg,
                            waistCm = NumberFormatUtils.parseDecimalInput(waistText)
                                ?.takeIf { it.isFinite() }
                                ?.let { UnitConverters.toStorageLengthCm(it, lengthUnit) }
                                ?.takeIf { it in 20.0..300.0 },
                            chestCm = NumberFormatUtils.parseDecimalInput(chestText)
                                ?.takeIf { it.isFinite() }
                                ?.let { UnitConverters.toStorageLengthCm(it, lengthUnit) }
                                ?.takeIf { it in 20.0..300.0 },
                            armsCm = NumberFormatUtils.parseDecimalInput(armsText)
                                ?.takeIf { it.isFinite() }
                                ?.let { UnitConverters.toStorageLengthCm(it, lengthUnit) }
                                ?.takeIf { it in 10.0..150.0 },
                            note = noteText.trim(),
                            isPrivate = true,
                            createdAtEpochMs = now
                        )
                        onSave(entry)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    )
                ) {
                    Text(
                        text = s.progressPhotoSaveAction,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun KumaProgressFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    labelText: String,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified
) {
    val colors = LocalKumaColors.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = labelText,
                fontSize = fontSize,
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

@Composable
private fun progressDialogInputColors() = LocalKumaColors.current.let { colors ->
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedContainerColor = colors.surfaceVariant,
        unfocusedContainerColor = colors.surfaceVariant,
        focusedBorderColor = colors.accentFill,
        unfocusedBorderColor = colors.border,
        focusedLabelColor = colors.accentText,
        unfocusedLabelColor = colors.textSecondary,
        focusedPlaceholderColor = colors.textSubtle,
        unfocusedPlaceholderColor = colors.textSubtle,
        cursorColor = colors.accentText
    )
}

@Composable
private fun NumericMetricInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardType: KeyboardType = KeyboardType.Decimal
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        shape = RoundedCornerShape(12.dp),
        colors = progressDialogInputColors()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgressPhotoDetailDialog(
    entry: ProgressPhotoEntry,
    weightUnit: WeightUnit,
    lengthUnit: BodyMeasurementUnit = BodyMeasurementUnit.CM,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current
    val unitLabel = if (weightUnit == WeightUnit.LB) s.unitLb else s.unitKg
    val lengthLabel = if (lengthUnit == BodyMeasurementUnit.IN) s.sizeUnitIn else s.sizeUnitCm
    val fullDate = FitnessHistoryOrganizer.formatFullDateWithYear(entry.capturedDateEpochMs, "", s, includeDayOfWeek = true)

    KumaDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) { requestClose ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = KumaColors.SurfaceDim,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fullDate,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = s.privateOnlyBadge,
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.accentText)
                            )
                        }
                    }
                    IconButton(onClick = requestClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = s.close,
                            tint = colors.textSecondary
                        )
                    }
                }

                ProgressPhotoImage(
                    imagePath = entry.imagePath,
                    contentDescription = fullDate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.8f)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Fit
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entry.bodyweightKg?.let { kg ->
                        val disp = NumberFormatUtils.formatDecimal(
                            UnitConverters.toDisplayWeight(kg, weightUnit),
                            language,
                            decimals = 1,
                            trimTrailingZeros = true
                        )
                        KumaBadge(text = "${s.bodyWeightMeasureLabel}: $disp $unitLabel", isPr = true)
                    }
                    entry.waistCm?.let { v ->
                        val d = NumberFormatUtils.formatDecimal(UnitConverters.toDisplayLength(v, lengthUnit), language, decimals = 1, trimTrailingZeros = true)
                        KumaBadge(text = "${s.waistMeasurementLabel}: $d $lengthLabel", isPr = false)
                    }
                    entry.chestCm?.let { v ->
                        val d = NumberFormatUtils.formatDecimal(UnitConverters.toDisplayLength(v, lengthUnit), language, decimals = 1, trimTrailingZeros = true)
                        KumaBadge(text = "${s.chestMeasurementLabel}: $d $lengthLabel", isPr = false)
                    }
                    entry.armsCm?.let { v ->
                        val d = NumberFormatUtils.formatDecimal(UnitConverters.toDisplayLength(v, lengthUnit), language, decimals = 1, trimTrailingZeros = true)
                        KumaBadge(text = "${s.armsMeasurementLabel}: $d $lengthLabel", isPr = false)
                    }
                }

                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDeleteRequest,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        KumaFitText(
                            text = s.delete,
                            maxLines = 1,
                            minFontSize = 10.sp,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.error,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Button(
                        onClick = {
                            val summary = buildString {
                                append("$fullDate — ${s.appName}")
                                entry.bodyweightKg?.let { kg ->
                                    val disp = NumberFormatUtils.formatDecimal(
                                        UnitConverters.toDisplayWeight(kg, weightUnit),
                                        language,
                                        decimals = 1,
                                        trimTrailingZeros = true
                                    )
                                    append("\n${s.bodyWeightMeasureLabel}: $disp $unitLabel")
                                }
                                if (entry.note.isNotBlank()) {
                                    append("\n${entry.note}")
                                }
                            }
                            shareProgressPhotoWithSummary(entry.imagePath, summary, s.progressPhotoShareAction)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentFill,
                            contentColor = colors.onAccentFill
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        KumaFitText(
                            text = s.progressPhotoShareAction,
                            maxLines = 1,
                            minFontSize = 10.sp,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
