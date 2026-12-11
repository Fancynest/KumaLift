package com.bearbones.kumalift.core.widget

import androidx.compose.runtime.Composable

expect object KumaWidgetNotifier {
    fun notifyWidgetDataChanged()
}

expect fun hasWidgetWallpaperPermission(): Boolean

@Composable
expect fun rememberWidgetWallpaperPermissionLauncher(onResult: (Boolean) -> Unit): () -> Unit
