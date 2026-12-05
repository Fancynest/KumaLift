package com.bearbones.kumalift.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

enum class GlassRenderTier {
    AGSL_REFRACTION_AND_BLUR,
    ANDROID_RENDEREFFECT_SATURATION,
    SCRIM_HIGHLIGHT_FALLBACK
}

expect fun currentGlassRenderTier(): GlassRenderTier

expect fun Modifier.liquidGlassBackdropEffect(
    cornerRadius: Dp,
    saturationBoost: Float = 1.35f
): Modifier

expect fun Modifier.softGlassShadow(
    cornerRadius: Dp,
    shadowColor: Color,
    blurRadius: Dp,
    offsetY: Dp
): Modifier
