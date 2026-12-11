package com.bearbones.kumalift.core.designsystem

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bearbones.kumalift.core.timer.AndroidAppProvider

actual fun isSystemReducedMotionEnabled(): Boolean {
    val ctx = AndroidAppProvider.appContext ?: return false
    return readSystemReducedMotion(ctx)
}

@Composable
actual fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    var reduced by remember(context) { mutableStateOf(readSystemReducedMotion(context)) }
    LifecycleResumeEffect(context) {
        reduced = readSystemReducedMotion(context)
        onPauseOrDispose {}
    }
    return reduced
}

private fun readSystemReducedMotion(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)
}
