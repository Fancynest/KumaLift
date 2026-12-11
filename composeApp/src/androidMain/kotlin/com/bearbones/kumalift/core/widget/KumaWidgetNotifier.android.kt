package com.bearbones.kumalift.core.widget

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.bearbones.kumalift.core.timer.AndroidAppProvider
import com.bearbones.kumalift.widget.KumaWidgetSyncBus
import com.bearbones.kumalift.widget.KumaWidgetUpdateHelper
import com.bearbones.kumalift.widget.KumaWidgetWallpaper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

actual object KumaWidgetNotifier {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private var isUpdating = false
    private var pendingFollowUp = false

    actual fun notifyWidgetDataChanged() {
        // Immediately notify active in-process Glance sessions (<1 frame)
        KumaWidgetSyncBus.bump()

        val context = AndroidAppProvider.appContext ?: return
        val shouldStart = synchronized(lock) {
            if (isUpdating) {
                pendingFollowUp = true
                false
            } else {
                isUpdating = true
                pendingFollowUp = false
                true
            }
        }
        if (!shouldStart) return

        scope.launch {
            while (true) {
                try {
                    KumaWidgetUpdateHelper.refreshAll(context)
                } catch (_: Throwable) {
                }
                val again = synchronized(lock) {
                    if (pendingFollowUp) {
                        pendingFollowUp = false
                        true
                    } else {
                        isUpdating = false
                        false
                    }
                }
                if (!again) break
            }
        }
    }
}

actual fun hasWidgetWallpaperPermission(): Boolean {
    val context = AndroidAppProvider.appContext ?: return true
    return KumaWidgetWallpaper.hasWallpaperAccess(context)
}

@Composable
actual fun rememberWidgetWallpaperPermissionLauncher(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current.applicationContext
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            KumaWidgetNotifier.notifyWidgetDataChanged()
        }
        onResult(granted)
    }
    return remember(context, launcher) {
        {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2 &&
                !KumaWidgetWallpaper.hasWallpaperAccess(context)
            ) {
                launcher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            } else {
                onResult(true)
            }
        }
    }
}
