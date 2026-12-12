package com.bearbones.kumalift.core.media

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import com.bearbones.kumalift.core.designsystem.KumaAlertDialog
import com.bearbones.kumalift.core.designsystem.KumaDialogHost
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
import com.bearbones.kumalift.core.designsystem.KumaDialogEntrance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bearbones.kumalift.core.designsystem.DarkColors
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.localization.LocalStrings

@Composable
fun ProfilePhotoCropDialog(
    imageUri: String,
    onCancel: () -> Unit,
    onConfirm: (adjustedUri: String) -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    var isSaving by remember { mutableStateOf(false) }
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val viewportPx = with(LocalDensity.current) { 200.dp.toPx() }
    val cropAvatar = rememberProfileAvatarCropper()

    KumaAlertDialog(
        onDismissRequest = { if (!isSaving) onCancel() },
        containerColor = KumaColors.SurfaceContainerLow,
        title = {
            Text(
                text = s.adjustPhotoTitle,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = s.adjustPhotoDescription,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Circular Crop Viewport Frame
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                        .border(2.dp, colors.accentText, CircleShape)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                offsetX = (offsetX + pan.x).coerceIn(-150f * scale, 150f * scale)
                                offsetY = (offsetY + pan.y).coerceIn(-150f * scale, 150f * scale)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    ) {
                        ProfileAvatarMedia(
                            avatarUri = imageUri,
                            fallbackInitial = "A",
                            modifier = Modifier.fillMaxSize(),
                            maxResolutionPx = 1024
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Zoom Slider
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.zoomLabel,
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 1f..4f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accentText,
                            activeTrackColor = colors.accentFill
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${((scale * 10).toInt() / 10.0)}×",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isSaving) {
                        isSaving = true
                        scope.launch {
                            val croppedUri = try {
                                cropAvatar(imageUri, viewportPx, scale, offsetX, offsetY)
                            } catch (_: Exception) {
                                imageUri
                            }
                            isSaving = false
                            onConfirm(croppedUri)
                        }
                    }
                },
                enabled = !isSaving,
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
            TextButton(
                onClick = { if (!isSaving) onCancel() },
                enabled = !isSaving
            ) {
                Text(text = s.cancel, style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
            }
        }
    )
}

@Composable
fun ProfilePhotoPreviewDialog(
    avatarUri: String?,
    fallbackInitial: String,
    originKey: Any? = null,
    onDismiss: () -> Unit,
    onChangePicture: () -> Unit
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    val previewShape = RoundedCornerShape(24.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        PlatformFullScreenDialogEffect()
        KumaDialogHost(
            onDismiss = onDismiss,
            originKey = originKey
        ) { requestClose ->
            Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = requestClose
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.profileTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = DarkColors.textPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    val (closeInteraction, closeScale) = rememberKumaPressScale(targetScale = 0.90f)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .kumaScale(closeScale)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable(
                                interactionSource = closeInteraction,
                                indication = null,
                                onClick = requestClose
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = s.close,
                            tint = DarkColors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val previewSide = minOf(maxWidth, maxHeight).coerceAtLeast(120.dp)
                    Box(
                        modifier = Modifier
                            .size(previewSide)
                            .clip(previewShape)
                            .background(DarkColors.surface)
                            .border(1.dp, Color.White.copy(alpha = 0.16f), previewShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = nextScale
                                    if (nextScale <= 1.02f) {
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        val bound = 220f * nextScale
                                        offsetX = (offsetX + pan.x).coerceIn(-bound, bound)
                                        offsetY = (offsetY + pan.y).coerceIn(-bound, bound)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offsetX
                                    translationY = offsetY
                                }
                        ) {
                            ProfileAvatarMedia(
                                avatarUri = avatarUri,
                                fallbackInitial = fallbackInitial,
                                modifier = Modifier.fillMaxSize(),
                                maxResolutionPx = 1024,
                                clipShape = previewShape
                            )
                        }
                    }
                }

                val (btnInteraction, btnScale) = rememberKumaPressScale(targetScale = 0.96f)
                Button(
                    onClick = onChangePicture,
                    interactionSource = btnInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .kumaScale(btnScale),
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentFill,
                        contentColor = colors.onAccentFill
                    )
                ) {
                    Text(
                        text = s.changePictureButton,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
        }
    }
}
