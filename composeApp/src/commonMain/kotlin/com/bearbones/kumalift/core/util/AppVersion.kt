package com.bearbones.kumalift.core.util

expect fun getAppVersionName(): String

fun getFormattedAppVersion(): String = "v${getAppVersionName()}"
