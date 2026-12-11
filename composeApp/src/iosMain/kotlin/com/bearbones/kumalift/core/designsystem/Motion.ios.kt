package com.bearbones.kumalift.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

actual fun isSystemReducedMotionEnabled(): Boolean {
    return UIAccessibilityIsReduceMotionEnabled()
}

@Composable
actual fun rememberSystemReducedMotion(): Boolean {
    var reduced by remember { mutableStateOf(UIAccessibilityIsReduceMotionEnabled()) }
    LifecycleResumeEffect(Unit) {
        reduced = UIAccessibilityIsReduceMotionEnabled()
        onPauseOrDispose {}
    }
    return reduced
}
