package com.bearbones.kumalift.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
actual fun rememberPlatformDynamicColorScheme(isDark: Boolean): ColorScheme? = null

actual fun isPlatformDynamicColorSupported(): Boolean = false

@Composable
actual fun PlatformSystemBarsEffect(isDark: Boolean, canvasColor: Color) = Unit
