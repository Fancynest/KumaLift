package com.bearbones.kumalift.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

@Composable
actual fun rememberPlatformDynamicColorScheme(isDark: Boolean): ColorScheme? = null

actual fun isPlatformDynamicColorSupported(): Boolean = false
