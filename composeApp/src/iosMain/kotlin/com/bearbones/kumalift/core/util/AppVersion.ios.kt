package com.bearbones.kumalift.core.util

import platform.Foundation.NSBundle

actual fun getAppVersionName(): String {
    val version = NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String
    return version?.takeIf { it.isNotBlank() } ?: "1.0.13"
}
