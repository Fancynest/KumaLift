package com.bearbones.kumalift.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

@Composable
expect fun rememberPlatformDynamicColorScheme(isDark: Boolean): ColorScheme?

expect fun isPlatformDynamicColorSupported(): Boolean
