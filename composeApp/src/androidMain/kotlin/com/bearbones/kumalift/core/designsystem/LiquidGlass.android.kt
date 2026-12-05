package com.bearbones.kumalift.core.designsystem

import android.graphics.BlurMaskFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

private const val LIQUID_GLASS_AGSL = """
    uniform shader content;
    uniform float2 resolution;
    uniform float cornerRadius;
    uniform float saturationBoost;

    float sdRoundedBox(float2 p, float2 halfSize, float r) {
        float2 q = abs(p) - halfSize + float2(r);
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    }

    half4 main(float2 fragCoord) {
        float2 safeRes = max(resolution, float2(1.0, 1.0));
        float2 halfSize = safeRes * 0.5;
        float2 centered = fragCoord - halfSize;
        float r = clamp(cornerRadius, 1.0, min(halfSize.x, halfSize.y));
        float dist = sdRoundedBox(centered, halfSize, r);

        // Edge refraction band concentrated near outer pill rim (dist in [-band..0])
        float band = min(halfSize.y * 0.42, 26.0);
        float edgeMask = smoothstep(-band, 0.0, dist);
        float2 normal = normalize(centered + float2(0.0001, 0.0001));
        float refractPx = edgeMask * 5.0;
        float2 sampleCoord = clamp(fragCoord - normal * refractPx, float2(0.5), safeRes - float2(0.5));

        half4 col = content.eval(sampleCoord);

        // Subtle saturation boost on backdrop glass
        float luma = dot(col.rgb, half3(0.2126, 0.7152, 0.0722));
        half3 saturated = clamp(mix(half3(luma), col.rgb, saturationBoost), 0.0, 1.0);
        return half4(saturated, col.a);
    }
"""

actual fun currentGlassRenderTier(): GlassRenderTier = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> GlassRenderTier.AGSL_REFRACTION_AND_BLUR
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2 -> GlassRenderTier.ANDROID_RENDEREFFECT_SATURATION
    else -> GlassRenderTier.SCRIM_HIGHLIGHT_FALLBACK
}

actual fun Modifier.liquidGlassBackdropEffect(
    cornerRadius: Dp,
    saturationBoost: Float
): Modifier = composed {
    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadius.toPx() }
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            val shader = remember { RuntimeShader(LIQUID_GLASS_AGSL) }
            graphicsLayer {
                shader.setFloatUniform(
                    "resolution",
                    size.width.coerceAtLeast(1f),
                    size.height.coerceAtLeast(1f)
                )
                shader.setFloatUniform("cornerRadius", cornerPx)
                shader.setFloatUniform("saturationBoost", saturationBoost)
                renderEffect = AndroidRenderEffect
                    .createRuntimeShaderEffect(shader, "content")
                    .asComposeRenderEffect()
            }
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val satMatrix = remember(saturationBoost) {
                ColorMatrix().apply { setSaturation(saturationBoost) }
            }
            val effect = remember(satMatrix) {
                AndroidRenderEffect
                    .createColorFilterEffect(ColorMatrixColorFilter(satMatrix))
                    .asComposeRenderEffect()
            }
            graphicsLayer {
                renderEffect = effect
            }
        }
        else -> this
    }
}

actual fun Modifier.softGlassShadow(
    cornerRadius: Dp,
    shadowColor: Color,
    blurRadius: Dp,
    offsetY: Dp
): Modifier = composed {
    val density = LocalDensity.current
    val radiusPx = with(density) { cornerRadius.toPx() }
    val blurPx = with(density) { blurRadius.toPx() }.coerceAtLeast(1f)
    val offsetYPx = with(density) { offsetY.toPx() }
    val frameworkPaint = remember(shadowColor, blurPx) {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = shadowColor.toArgb()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
        }
    }
    drawBehind {
        drawIntoCanvas { canvas ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                canvas.nativeCanvas.drawRoundRect(
                    0f,
                    offsetYPx,
                    size.width,
                    size.height + offsetYPx,
                    radiusPx,
                    radiusPx,
                    frameworkPaint
                )
            } else {
                drawRoundRect(
                    color = shadowColor.copy(alpha = 0.35f),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, offsetYPx * 0.5f),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx, radiusPx)
                )
            }
        }
    }
}
