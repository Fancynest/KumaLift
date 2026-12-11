package com.bearbones.kumalift.core.widget

import androidx.compose.runtime.Composable

actual object KumaWidgetNotifier {
    actual fun notifyWidgetDataChanged() = Unit
}

actual fun hasWidgetWallpaperPermission(): Boolean = true

@Composable
actual fun rememberWidgetWallpaperPermissionLauncher(onResult: (Boolean) -> Unit): () -> Unit =
    { onResult(true) }
