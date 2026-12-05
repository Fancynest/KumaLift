package com.bearbones.kumalift.core.media

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/**
 * Renders a profile avatar from local persistent storage.
 * If avatarUri is null, blank, or missing, renders a fallback with the athlete's initials.
 */
@Composable
expect fun ProfileAvatarMedia(
    avatarUri: String?,
    fallbackInitial: String,
    modifier: Modifier = Modifier,
    maxResolutionPx: Int = 256,
    clipShape: Shape = CircleShape
)

/**
 * Configures an edge-to-edge full-screen Compose Dialog window on platforms that
 * otherwise inset or float dialog frames inside the system bars.
 */
@Composable
expect fun PlatformFullScreenDialogEffect()
