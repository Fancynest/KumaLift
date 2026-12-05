package com.bearbones.kumalift.core.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import com.bearbones.kumalift.core.designsystem.LocalKumaColors

@Composable
actual fun ProfileAvatarMedia(
    avatarUri: String?,
    fallbackInitial: String,
    modifier: Modifier,
    maxResolutionPx: Int,
    clipShape: Shape
) {
    val colors = LocalKumaColors.current
    Box(
        modifier = modifier
            .background(colors.surfaceVariant, clipShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = fallbackInitial.take(1).ifBlank { "K" }.uppercase(),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = colors.accentText
            )
        )
    }
}

@Composable
actual fun PlatformFullScreenDialogEffect() = Unit
