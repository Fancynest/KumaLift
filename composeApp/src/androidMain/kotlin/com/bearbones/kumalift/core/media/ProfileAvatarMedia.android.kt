package com.bearbones.kumalift.core.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import java.io.File

@Composable
actual fun ProfileAvatarMedia(
    avatarUri: String?,
    fallbackInitial: String,
    modifier: Modifier,
    maxResolutionPx: Int,
    clipShape: Shape
) {
    val colors = LocalKumaColors.current
    val context = LocalContext.current

    val cleanPath = avatarUri?.removePrefix("file://")
    val file = remember(cleanPath) {
        if (!cleanPath.isNullOrBlank()) File(cleanPath) else null
    }
    val isValid = file != null && file.exists() && file.length() > 0L

    if (!isValid) {
        AvatarInitialFallback(fallbackInitial, modifier, colors.accentText, colors.surfaceVariant, clipShape)
        return
    }

    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(file)
            .size(maxResolutionPx, maxResolutionPx)
            .allowHardware(true)
            .crossfade(true)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(clipShape),
        loading = {
            AvatarInitialFallback(fallbackInitial, Modifier.fillMaxSize(), colors.accentText, colors.surfaceVariant, clipShape)
        },
        error = {
            AvatarInitialFallback(fallbackInitial, Modifier.fillMaxSize(), colors.accentText, colors.surfaceVariant, clipShape)
        }
    )
}

@Composable
private fun AvatarInitialFallback(
    initial: String,
    modifier: Modifier,
    accentColor: Color,
    backgroundColor: Color,
    clipShape: Shape = CircleShape
) {
    Box(
        modifier = modifier
            .background(backgroundColor, clipShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial.take(1).ifBlank { "K" }.uppercase(),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
        )
    }
}

@Composable
actual fun PlatformFullScreenDialogEffect() {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        var cur: Any? = view
        var foundWindow: android.view.Window? = null
        while (cur != null) {
            if (cur is androidx.compose.ui.window.DialogWindowProvider) {
                foundWindow = cur.window
                break
            }
            cur = (cur as? android.view.View)?.parent
        }
        val window = foundWindow ?: return@SideEffect
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setLayout(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )
        @Suppress("DEPRECATION")
        window.apply {
            statusBarColor = android.graphics.Color.TRANSPARENT
            navigationBarColor = android.graphics.Color.TRANSPARENT
            addFlags(
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
            )
            clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        window.attributes = android.view.WindowManager.LayoutParams().apply {
            copyFrom(window.attributes)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)?.apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        androidx.core.view.ViewCompat.requestApplyInsets(window.decorView)
    }
}
