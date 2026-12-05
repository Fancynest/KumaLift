package com.bearbones.kumalift.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

actual fun currentGlassRenderTier(): GlassRenderTier = GlassRenderTier.SCRIM_HIGHLIGHT_FALLBACK

actual fun Modifier.liquidGlassBackdropEffect(
    cornerRadius: Dp,
    saturationBoost: Float
): Modifier = this

actual fun Modifier.softGlassShadow(
    cornerRadius: Dp,
    shadowColor: Color,
    blurRadius: Dp,
    offsetY: Dp
): Modifier = drawBehind {
    val radiusPx = cornerRadius.toPx()
    val yOff = offsetY.toPx()
    drawRoundRect(
        color = shadowColor.copy(alpha = shadowColor.alpha * 0.45f),
        topLeft = Offset(0f, yOff * 0.5f),
        size = size,
        cornerRadius = CornerRadius(radiusPx, radiusPx)
    )
}
