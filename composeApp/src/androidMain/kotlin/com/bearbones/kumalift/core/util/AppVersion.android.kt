package com.bearbones.kumalift.core.util

import android.os.Build
import com.bearbones.kumalift.core.timer.AndroidAppProvider

actual fun getAppVersionName(): String {
    val context = AndroidAppProvider.appContext ?: return "1.0.10"
    return try {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        info.versionName?.takeIf { it.isNotBlank() } ?: "1.0.10"
    } catch (_: Throwable) {
        "1.0.10"
    }
}
