package com.bearbones.kumalift.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
expect fun rememberPlatformDynamicColorScheme(isDark: Boolean): ColorScheme?

expect fun isPlatformDynamicColorSupported(): Boolean

@Composable
expect fun PlatformSystemBarsEffect(isDark: Boolean, canvasColor: Color)
