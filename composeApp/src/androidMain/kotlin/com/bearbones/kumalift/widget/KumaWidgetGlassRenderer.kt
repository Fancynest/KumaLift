package com.bearbones.kumalift.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.util.LruCache
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import com.bearbones.kumalift.domain.model.WidgetGlassStyle
import kotlin.math.roundToInt

/**
 * Renders crisp Dark Liquid Glass cards (Frosted or Clear Crystal) and Control Center circular
 * action discs for KumaLift's Android Glance Home Screen Widget at exact 1:1 aspect ratio.
 */
object KumaWidgetGlassRenderer {

    private val bitmapCache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    fun renderGlassCardBitmap(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        cornerDp: Float,
        @ColorInt surfaceTintArgb: Int,
        isDark: Boolean,
        isHighContrast: Boolean,
        glassStyle: WidgetGlassStyle,
        backdrop: Bitmap? = null,
        backdropKey: Int = 0
    ): Bitmap {
        val safeW = widthDp.coerceAtLeast(32)
        val safeH = heightDp.coerceAtLeast(32)
        val key = "card5_${safeW}_${safeH}_${cornerDp}_${surfaceTintArgb}_${isDark}_${isHighContrast}_${glassStyle.name}_${if (backdrop != null) backdropKey else 0}"
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val scale = resolveBitmapScale(context, safeW, safeH, maxEdgePx = 520f)
        val pxW = (safeW * scale).roundToInt().coerceAtLeast(16)
        val pxH = (safeH * scale).roundToInt().coerceAtLeast(16)

        // Zero internal shadow bleed so widget fits launcher bounds edge-to-edge without gray halo
        val strokeInset = 0.75f * scale
        val rect = RectF(strokeInset, strokeInset, pxW - strokeInset, pxH - strokeInset)
        val cornerPx = (cornerDp * scale).coerceAtMost(minOf(rect.width(), rect.height()) * 0.45f)
        val isClear = glassStyle == WidgetGlassStyle.CLEAR

        val bitmap = Bitmap.createBitmap(pxW, pxH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Clipped ultra-clean Liquid Glass body (no muddy flat gray fog)
        val clipPath = Path().apply { addRoundRect(rect, cornerPx, cornerPx, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)

        // Minimal cool dark tint so underlying colors/text stay legible yet crystal transparent
        if (backdrop != null && !backdrop.isRecycled) {
            // Real wallpaper backdrop: bilinear upscale of a tiny bitmap = soft blur, plus saturation boost
            val srcAspect = rect.width() / rect.height()
            val bw = backdrop.width.toFloat()
            val bh = backdrop.height.toFloat()
            val cropH = minOf(bh, bw / srcAspect)
            val cropW = cropH * srcAspect
            val left = (bw - cropW) / 2f
            val top = (bh - cropH) / 2f
            val src = android.graphics.Rect(left.toInt(), top.toInt(), (left + cropW).toInt(), (top + cropH).toInt())
            val bdPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(
                    android.graphics.ColorMatrix().apply { setSaturation(if (isClear) 1.25f else 1.4f) }
                )
            }
            canvas.drawBitmap(backdrop, src, rect, bdPaint)
        }
        val hasBackdrop = backdrop != null && !backdrop.isRecycled
        val tintAlpha = when {
            isHighContrast && isClear -> 64
            isHighContrast -> 108
            hasBackdrop && isClear -> 40
            hasBackdrop -> 84
            isClear -> 12
            else -> 44
        }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(surfaceTintArgb, tintAlpha)
        }
        canvas.drawRect(rect, basePaint)

        // Luminous top-left crystal sheen fading cleanly across center (matches mockup sheen)
        val topLeftWhiteAlpha = if (isClear) 18 else 32
        val centerWhiteAlpha = if (isClear) 0 else 8
        val bottomRightWhiteAlpha = if (isClear) 10 else 18
        val bodySheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb(topLeftWhiteAlpha, 240, 248, 255),
                    Color.argb(centerWhiteAlpha, 230, 242, 255),
                    Color.argb(bottomRightWhiteAlpha, 240, 248, 255)
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, bodySheenPaint)

        // Delicate top edge meniscus reflection
        val topGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.centerX(),
                rect.top,
                rect.centerX(),
                rect.top + rect.height() * 0.28f,
                intArrayOf(
                    Color.argb(if (isClear) 14 else 22, 255, 255, 255),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, topGlowPaint)
        canvas.restore()

        // 2. Razor-sharp unblurred dual-arc Fresnel specular rim (225 deg top-left & 45 deg caustic)
        val fresnelStrokeWidth = (if (isHighContrast) 1.4f else 1.15f) * scale
        val fresnelRimRect = RectF(rect).apply {
            inset(fresnelStrokeWidth * 0.45f, fresnelStrokeWidth * 0.45f)
        }
        val fresnelRadius = (cornerPx - fresnelStrokeWidth * 0.45f).coerceAtLeast(2f)
        val fresnelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = fresnelStrokeWidth
            shader = createFresnelSweepShader(
                rect = fresnelRimRect,
                topLeftAlpha = if (isClear) 242 else 225,
                bottomRightAlpha = if (isClear) 172 else 150,
                midAlpha = if (isClear) 68 else 78,
                deadZoneAlpha = if (isClear) 16 else 22,
                tintColor = Color.WHITE
            )
        }
        canvas.drawRoundRect(fresnelRimRect, fresnelRadius, fresnelRadius, fresnelPaint)

        bitmapCache.put(key, bitmap)
        return bitmap
    }

    /** Clean frosted glass circle disc matching inactive Control Center toggle in reference. */
    fun renderGlassCircleBitmap(
        context: Context,
        sizeDp: Int,
        isHighContrast: Boolean,
        glassStyle: WidgetGlassStyle
    ): Bitmap {
        val safe = sizeDp.coerceAtLeast(24)
        val isClear = glassStyle == WidgetGlassStyle.CLEAR
        val key = "cc_glass3_${safe}_${isHighContrast}_${glassStyle.name}"
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val scale = resolveBitmapScale(context, safe, safe, maxEdgePx = 220f)
        val px = (safe * scale).roundToInt().coerceAtLeast(24)
        val radius = px / 2f

        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val alpha = when {
            isHighContrast -> 82
            isClear -> 48
            else -> 60
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 255, 255, 255)
        }
        canvas.drawCircle(radius, radius, radius - 0.5f * scale, paint)

        // Subtle crisp glass rim so circle reads as dimensional glass even over dark OLED wallpapers
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.85f * scale
            shader = LinearGradient(
                0f,
                0f,
                px.toFloat(),
                px.toFloat(),
                intArrayOf(
                    Color.argb(if (isClear) 140 else 95, 255, 255, 255),
                    Color.argb(24, 255, 255, 255),
                    Color.argb(if (isClear) 90 else 60, 255, 255, 255)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(radius, radius, radius - 0.9f * scale, rimPaint)

        bitmapCache.put(key, bitmap)
        return bitmap
    }

    /** Clean solid vivid accent circle matching active Control Center button in reference. */
    fun renderAccentCircleBitmap(
        context: Context,
        sizeDp: Int,
        @ColorInt accentArgb: Int
    ): Bitmap {
        val safe = sizeDp.coerceAtLeast(24)
        val key = "cc_accent_${safe}_$accentArgb"
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val scale = resolveBitmapScale(context, safe, safe, maxEdgePx = 220f)
        val px = (safe * scale).roundToInt().coerceAtLeast(24)
        val radius = px / 2f

        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(accentArgb, 255)
        }
        canvas.drawCircle(radius, radius, radius - 0.5f * scale, paint)

        bitmapCache.put(key, bitmap)
        return bitmap
    }

    /** Renders a circular day indicator dot (completed check circle, today outline ring, or muted rest dot). */
    fun renderWeeklyDotBitmap(
        context: Context,
        sizeDp: Int,
        isCompleted: Boolean,
        isToday: Boolean,
        @ColorInt accentArgb: Int
    ): Bitmap {
        val safe = sizeDp.coerceAtLeast(16)
        val key = "dot2_${safe}_${isCompleted}_${isToday}_$accentArgb"
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val scale = resolveBitmapScale(context, safe, safe, maxEdgePx = 140f)
        val px = (safe * scale).roundToInt().coerceAtLeast(16)
        val c = px / 2f
        val r = c - 1.2f * scale

        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        when {
            isCompleted -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(accentArgb, 255)
                }
                canvas.drawCircle(c, c, r, fill)
                val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.0f * scale
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    color = Color.WHITE
                }
                val p = Path().apply {
                    moveTo(c - r * 0.34f, c + r * 0.02f)
                    lineTo(c - r * 0.08f, c + r * 0.30f)
                    lineTo(c + r * 0.38f, c - r * 0.26f)
                }
                canvas.drawPath(p, checkPaint)
            }
            isToday -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(accentArgb, 42)
                }
                canvas.drawCircle(c, c, r, fill)
                val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f * scale
                    color = ColorUtils.setAlphaComponent(accentArgb, 255)
                }
                canvas.drawCircle(c, c, r - 0.8f * scale, ring)
                val centerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                }
                canvas.drawCircle(c, c, r * 0.18f, centerDot)
            }
            else -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(46, 255, 255, 255)
                }
                canvas.drawCircle(c, c, r, fill)
                val centerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(150, 255, 255, 255)
                }
                canvas.drawCircle(c, c, r * 0.14f, centerDot)
            }
        }

        bitmapCache.put(key, bitmap)
        return bitmap
    }

    fun renderGlassProgressBarBitmap(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        fraction: Float,
        @ColorInt accentArgb: Int
    ): Bitmap {
        val safeW = widthDp.coerceAtLeast(40)
        val safeH = heightDp.coerceAtLeast(6)
        val pctBucket = (fraction.coerceIn(0f, 1f) * 100f).roundToInt()
        val key = "prog3_${safeW}_${safeH}_${pctBucket}_$accentArgb"
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val scale = resolveBitmapScale(context, safeW, safeH, maxEdgePx = 460f)
        val pxW = (safeW * scale).roundToInt().coerceAtLeast(24)
        val pxH = (safeH * scale).roundToInt().coerceAtLeast(8)
        val pad = 0.8f * scale
        val trackRect = RectF(pad, pad, pxW - pad, pxH - pad)
        val radius = trackRect.height() / 2f

        val bitmap = Bitmap.createBitmap(pxW, pxH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(56, 255, 255, 255)
        }
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

        val clamped = pctBucket / 100f
        if (clamped > 0f) {
            val minFillWidth = trackRect.height()
            val fillWidth = maxOf(minFillWidth, trackRect.width() * clamped).coerceAtMost(trackRect.width())
            val fillRect = RectF(trackRect.left, trackRect.top, trackRect.left + fillWidth, trackRect.bottom)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(accentArgb, 255)
            }
            canvas.drawRoundRect(fillRect, radius, radius, fillPaint)
        }

        bitmapCache.put(key, bitmap)
        return bitmap
    }

    private fun resolveBitmapScale(context: Context, widthDp: Int, heightDp: Int, maxEdgePx: Float): Float {
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 2.5f)
        val maxDp = maxOf(widthDp, heightDp, 1).toFloat()
        return minOf(density, maxEdgePx / maxDp)
    }

    private fun createFresnelSweepShader(
        rect: RectF,
        topLeftAlpha: Int,
        bottomRightAlpha: Int,
        midAlpha: Int,
        deadZoneAlpha: Int,
        @ColorInt tintColor: Int
    ): Shader {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val cRight = ColorUtils.setAlphaComponent(tintColor, midAlpha)
        val cBottomRight = ColorUtils.setAlphaComponent(tintColor, bottomRightAlpha)
        val cBottom = ColorUtils.setAlphaComponent(tintColor, midAlpha)
        val cBottomLeft = ColorUtils.setAlphaComponent(tintColor, deadZoneAlpha)
        val cLeft = ColorUtils.setAlphaComponent(tintColor, midAlpha)
        val cTopLeft = ColorUtils.setAlphaComponent(tintColor, topLeftAlpha)
        val cTop = ColorUtils.setAlphaComponent(tintColor, midAlpha)
        val cTopRight = ColorUtils.setAlphaComponent(tintColor, deadZoneAlpha)

        val shader = SweepGradient(
            cx,
            cy,
            intArrayOf(
                cRight,
                cBottomRight,
                cBottom,
                cBottomLeft,
                cLeft,
                cTopLeft,
                cTop,
                cTopRight,
                cRight
            ),
            floatArrayOf(0f, 0.125f, 0.25f, 0.375f, 0.5f, 0.625f, 0.75f, 0.875f, 1f)
        )
        val maxSide = maxOf(rect.width(), rect.height(), 1f)
        val matrix = Matrix()
        matrix.setScale(rect.width() / maxSide, rect.height() / maxSide, cx, cy)
        shader.setLocalMatrix(matrix)
        return shader
    }
}
