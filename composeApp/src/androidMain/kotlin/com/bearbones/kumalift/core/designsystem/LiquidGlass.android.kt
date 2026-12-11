package com.bearbones.kumalift.core.designsystem

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.abs
import kotlin.math.hypot

private val LIQUID_GLASS_AGSL by lazy { buildLiquidGlassShaderSource(useSkslTypes = false) }

actual fun currentGlassRenderTier(): GlassRenderTier = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> GlassRenderTier.AGSL_REFRACTION_AND_BLUR
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> GlassRenderTier.ANDROID_RENDEREFFECT_SATURATION
    else -> GlassRenderTier.SCRIM_HIGHLIGHT_FALLBACK
}

@Composable
actual fun rememberLiquidGlassLightDirection(): State<Offset> {
    val lightState = remember { mutableStateOf(Offset(-0.32f, -0.94f)) }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return lightState

    val context = LocalContext.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val sensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }
    if (sensorManager == null || sensor == null) return lightState

    LifecycleResumeEffect(sensorManager, sensor) {
        var smoothX = -0.32f
        var smoothY = -0.94f
        var lastEmittedX = smoothX
        var lastEmittedY = smoothY
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = (event.values[0] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
                val gy = (event.values[1] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
                val targetX = -0.30f - gx * 0.85f
                val targetY = -0.85f + gy * 0.45f
                val mag = hypot(targetX, targetY).coerceAtLeast(0.001f)
                smoothX += ((targetX / mag) - smoothX) * 0.14f
                smoothY += ((targetY / mag) - smoothY) * 0.14f
                if (abs(smoothX - lastEmittedX) > 0.01f || abs(smoothY - lastEmittedY) > 0.01f) {
                    lastEmittedX = smoothX
                    lastEmittedY = smoothY
                    lightState.value = Offset(smoothX, smoothY)
                }
            }

            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onPauseOrDispose {
            sensorManager.unregisterListener(listener)
        }
    }
    return lightState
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
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            val shader = remember { RuntimeShader(LIQUID_GLASS_AGSL) }
            graphicsLayer {
                shader.setFloatUniform(
                    "resolution",
                    size.width.coerceAtLeast(2f),
                    size.height.coerceAtLeast(2f)
                )
                shader.setFloatUniform("cornerRadius", cornerPx)
                shader.setFloatUniform("refractionHeight", refHeightPx)
                shader.setFloatUniform("refractionAmount", refAmountPx)
                shader.setFloatUniform("dispersion", dispersion)
                shader.setFloatUniform("saturationBoost", saturationBoost)
                shader.setFloatUniform("lightDir", lightOffsetX, lightOffsetY)
                shader.setFloatUniform("specularStrength", specularStrength)
                shader.setFloatUniform("isDark", if (isDark) 1f else 0f)
                shader.setFloatUniform("centerZoom", centerZoom)
                renderEffect = AndroidRenderEffect
                    .createRuntimeShaderEffect(shader, "content")
                    .asComposeRenderEffect()
            }
        }
        else -> {
            val topSheenAlpha = if (isDark) 0.14f else 0.36f
            val bottomBounceAlpha = if (isDark) 0.06f else 0.16f
            val sheenTint = if (isDark) Color.White else Color.White
            drawWithContent {
                drawContent()
                val cr = CornerRadius(cornerPx, cornerPx)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to sheenTint.copy(alpha = topSheenAlpha),
                        0.38f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to sheenTint.copy(alpha = bottomBounceAlpha)
                    ),
                    cornerRadius = cr
                )
            }
        }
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
                    topLeft = Offset(0f, offsetYPx * 0.5f),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx, radiusPx)
                )
            }
        }
    }
}
