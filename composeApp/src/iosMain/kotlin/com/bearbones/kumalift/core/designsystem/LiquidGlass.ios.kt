package com.bearbones.kumalift.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

private val LIQUID_GLASS_SKSL by lazy { buildLiquidGlassShaderSource(useSkslTypes = true) }

actual fun currentGlassRenderTier(): GlassRenderTier = GlassRenderTier.AGSL_REFRACTION_AND_BLUR

@Composable
actual fun rememberLiquidGlassLightDirection(): State<Offset> = remember {
    mutableStateOf(Offset(-0.32f, -0.94f))
}

actual fun Modifier.liquidGlassBackdropEffect(
    cornerRadius: Dp,
    saturationBoost: Float,
    refractionHeight: Dp,
    refractionAmount: Dp,
    dispersion: Float,
    specularStrength: Float,
    lightOffsetX: Float,
    lightOffsetY: Float,
    centerZoom: Float
): Modifier = composed {
    val density = LocalDensity.current
    val isDark = LocalKumaColors.current.isDark
    val cornerPx = with(density) { cornerRadius.toPx() }
    val refHeightPx = with(density) { refractionHeight.toPx() }
    val refAmountPx = with(density) { refractionAmount.toPx() }
    val runtimeEffect = remember {
        runCatching { RuntimeEffect.makeForShader(LIQUID_GLASS_SKSL) }.getOrNull()
    } ?: return@composed this
    val builder = remember(runtimeEffect) { RuntimeShaderBuilder(runtimeEffect) }

    graphicsLayer {
        builder.uniform("resolution", size.width.coerceAtLeast(2f), size.height.coerceAtLeast(2f))
        builder.uniform("cornerRadius", cornerPx)
        builder.uniform("refractionHeight", refHeightPx)
        builder.uniform("refractionAmount", refAmountPx)
        builder.uniform("dispersion", dispersion)
        builder.uniform("saturationBoost", saturationBoost)
        builder.uniform("lightDir", lightOffsetX, lightOffsetY)
        builder.uniform("specularStrength", specularStrength)
        builder.uniform("isDark", if (isDark) 1f else 0f)
        builder.uniform("centerZoom", centerZoom)
        renderEffect = ImageFilter.makeRuntimeShader(
            runtimeShaderBuilder = builder,
            shaderName = "content",
            input = null
        ).asComposeRenderEffect()
    }
}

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
