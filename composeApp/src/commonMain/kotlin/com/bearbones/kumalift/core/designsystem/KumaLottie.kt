package com.bearbones.kumalift.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Enumerates every bundled Lottie animation asset cleanly inside commonMain so screens never reference
 * raw asset paths or platform Lottie APIs directly.
 */
enum class KumaLottieAsset(
    val assetPath: String,
    val defaultLoop: Boolean,
    val restProgress: Float
) {
    CHECKMARK("lottie/kuma_check.json", defaultLoop = false, restProgress = 1f),
    PR_BURST("lottie/kuma_pr_burst.json", defaultLoop = false, restProgress = 1f),
    LOADING("lottie/kuma_loading.json", defaultLoop = true, restProgress = 0f),
    ONBOARDING_HERO("lottie/kuma_onboarding_hero.json", defaultLoop = false, restProgress = 1f),
    REST_BREATH("lottie/kuma_rest_breath.json", defaultLoop = true, restProgress = 0f),
    STREAK_PAWS("lottie/kuma_streak_paws.json", defaultLoop = false, restProgress = 1f),
    TIER_BADGE("lottie/kuma_tier_badge.json", defaultLoop = false, restProgress = 1f),
    WORKOUT_COMPLETE("lottie/kuma_workout_complete.json", defaultLoop = false, restProgress = 1f),
    AI_THINKING("lottie/kuma_ai_thinking.json", defaultLoop = true, restProgress = 0f),
    AI_HERO("lottie/kuma_ai_hero.json", defaultLoop = false, restProgress = 1f),
    PHOTOS_EMPTY("lottie/kuma_photos_empty.json", defaultLoop = false, restProgress = 1f),
    SYNC_DONE("lottie/kuma_sync_done.json", defaultLoop = false, restProgress = 1f)
}

/**
 * Tracks unchecked-to-checked transitions synchronously during composition so pre-completed rows
 * settle without replaying on initial bind while user check actions animate from frame 0.
 */
internal class KumaCompletionTriggerState(initial: Boolean) {
    var previous: Boolean = initial
        private set
    var playCount: Int = 0
        private set

    fun sync(isCompleted: Boolean): Int {
        if (previous != isCompleted) {
            if (!previous && isCompleted) {
                playCount += 1
            }
            previous = isCompleted
        }
        return playCount
    }
}

/**
 * Shared multiplatform Lottie entry point.
 * Android delegates to lottie-compose with dynamic [KumaColors] binding and centralized reduced-motion
 * gating; iOS and reduced-motion configurations render the static semantic fallback directly.
 */
@Composable
expect fun KumaLottie(
    asset: KumaLottieAsset,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    loop: Boolean = asset.defaultLoop,
    restartKey: Any? = Unit,
    contentDescription: String? = null,
    onComplete: (() -> Unit)? = null
)

internal fun Modifier.kumaLottieSemantics(contentDescription: String?): Modifier {
    return if (contentDescription != null) {
        semantics { this.contentDescription = contentDescription }
    } else {
        this
    }
}

internal fun shouldPlayRestTimerBreathingGlow(
    isVisible: Boolean,
    isRunning: Boolean,
    isCompleted: Boolean
): Boolean = isVisible && isRunning && !isCompleted

/**
 * Shared compact looping loading indicator (~64–96dp) that falls back to a static/platform
 * indicator automatically when reduced motion or non-Lottie platforms are active.
 */
@Composable
fun KumaLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    isPlaying: Boolean = true,
    contentDescription: String? = null
) {
    KumaLottie(
        asset = KumaLottieAsset.LOADING,
        modifier = modifier.size(size),
        isPlaying = isPlaying,
        loop = true,
        contentDescription = contentDescription
    )
}

/**
 * Empty-state animated gym emblem unified onto [KumaLottieAsset.LOADING].
 * Preserves a static barbell emblem matching [KumaLottieAsset.LOADING] when reduced motion is
 * active instead of showing a spinner or the retired bear icon.
 */
@Composable
fun KumaEmptyStateBear(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    contentDescription: String? = null
) {
    if (LocalKumaReducedMotion.current) {
        StaticBarbellEmblem(
            modifier = modifier.size(size).kumaLottieSemantics(contentDescription),
            colors = KumaTheme.colors
        )
        return
    }
    KumaLoadingIndicator(
        modifier = modifier,
        size = size,
        isPlaying = true,
        contentDescription = contentDescription
    )
}

/**
 * Ambient breathing ring placed behind native countdown rings strictly while the timer runs.
 */
@Composable
fun KumaRestTimerBreathGlow(
    isVisible: Boolean,
    isRunning: Boolean,
    isCompleted: Boolean,
    modifier: Modifier = Modifier.size(46.dp)
) {
    if (shouldPlayRestTimerBreathingGlow(isVisible, isRunning, isCompleted)) {
        KumaLottie(
            asset = KumaLottieAsset.REST_BREATH,
            modifier = modifier,
            isPlaying = true,
            loop = true
        )
    }
}

@Composable
internal fun KumaLottieFallback(
    asset: KumaLottieAsset,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val colors = KumaTheme.colors
    val semanticsModifier = modifier.kumaLottieSemantics(contentDescription)

    when (asset) {
        KumaLottieAsset.CHECKMARK -> {
            Box(
                modifier = semanticsModifier
                    .clip(CircleShape)
                    .background(colors.accentFill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.onAccentFill,
                    modifier = Modifier.fillMaxSize(0.62f)
                )
            }
        }

        KumaLottieAsset.LOADING -> {
            Box(
                modifier = semanticsModifier,
                contentAlignment = Alignment.Center
            ) {
                if (LocalKumaReducedMotion.current) {
                    StaticBarbellEmblem(
                        modifier = Modifier.fillMaxSize(),
                        colors = colors
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        color = if (colors.isDark) colors.accentFill else colors.accentChart,
                        trackColor = (if (colors.isDark) colors.accentFill else colors.accentChart).copy(alpha = 0.22f),
                        strokeWidth = 3.dp
                    )
                }
            }
        }

        KumaLottieAsset.PR_BURST,
        KumaLottieAsset.REST_BREATH,
        KumaLottieAsset.STREAK_PAWS -> {
            // Pure decorative overlays collapse to 0dp when reduced-motion or static fallback is active.
            Spacer(modifier = Modifier.size(0.dp).kumaLottieSemantics(contentDescription))
        }

        KumaLottieAsset.ONBOARDING_HERO -> {
            StaticBearEmblem(modifier = semanticsModifier, colors = colors)
        }

        KumaLottieAsset.TIER_BADGE -> {
            StaticOlympicPlateEmblem(modifier = semanticsModifier, colors = colors)
        }

        KumaLottieAsset.WORKOUT_COMPLETE -> {
            val editorialAccent = if (colors.isDark) colors.accentFill else colors.accentChart
            Box(
                modifier = semanticsModifier
                    .clip(CircleShape)
                    .background(colors.surfaceVariant)
                    .border(2.5.dp, editorialAccent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.fillMaxSize(0.52f)
                )
            }
        }

        KumaLottieAsset.AI_THINKING -> {
            StaticAiThinkingEmblem(modifier = semanticsModifier, colors = colors)
        }

        KumaLottieAsset.AI_HERO -> {
            StaticAiHeroBubbleEmblem(modifier = semanticsModifier, colors = colors)
        }

        KumaLottieAsset.PHOTOS_EMPTY -> {
            val borderStroke = if (colors.isDark) colors.surfaceBright else colors.border
            val editorialAccent = if (colors.isDark) colors.accentFill else colors.accentChart
            Box(
                modifier = semanticsModifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceVariant)
                    .border(1.5.dp, borderStroke, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = editorialAccent,
                    modifier = Modifier.fillMaxSize(0.48f)
                )
            }
        }

        KumaLottieAsset.SYNC_DONE -> {
            StaticSyncShieldEmblem(modifier = semanticsModifier, colors = colors)
        }
    }
}

@Composable
private fun StaticAiThinkingEmblem(
    modifier: Modifier,
    colors: KumaColors
) {
    val borderStroke = if (colors.isDark) colors.surfaceBright else colors.border
    val editorialAccent = if (colors.isDark) colors.accentFill else colors.accentChart
    Canvas(modifier = modifier) {
        val s = size.minDimension / 240f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(colors.surfaceVariant, radius = 74f * s, center = center)
        drawCircle(borderStroke, radius = 74f * s, center = center, style = Stroke(width = 5.5f * s))
        drawArc(
            color = editorialAccent,
            startAngle = -75f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(center.x - 74f * s, center.y - 74f * s),
            size = Size(148f * s, 148f * s),
            style = Stroke(width = 5.5f * s, cap = StrokeCap.Round)
        )
        val specs = listOf(
            Triple(-30f, 38f, colors.textPrimary),
            Triple(-10f, 58f, editorialAccent),
            Triple(10f, 48f, colors.textPrimary),
            Triple(30f, 32f, colors.textSecondary)
        )
        val r = CornerRadius(5f * s, 5f * s)
        for ((dx, h, col) in specs) {
            drawRoundRect(
                color = col,
                topLeft = Offset(center.x + (dx - 5.2f) * s, center.y - (h / 2f) * s),
                size = Size(10.5f * s, h * s),
                cornerRadius = r
            )
        }
    }
}

@Composable
private fun StaticAiHeroBubbleEmblem(
    modifier: Modifier,
    colors: KumaColors
) {
    val borderStroke = if (colors.isDark) colors.surfaceBright else colors.border
    Canvas(modifier = modifier) {
        val s = size.minDimension / 240f
        val ox = (size.width - 240f * s) / 2f
        val oy = (size.height - 240f * s) / 2f
        val bubble = Path().apply {
            moveTo(ox + 72f * s, oy + 52f * s)
            lineTo(ox + 168f * s, oy + 52f * s)
            cubicTo(ox + 184f * s, oy + 52f * s, ox + 196f * s, oy + 64f * s, ox + 196f * s, oy + 80f * s)
            lineTo(ox + 196f * s, oy + 136f * s)
            cubicTo(ox + 196f * s, oy + 152f * s, ox + 184f * s, oy + 164f * s, ox + 168f * s, oy + 164f * s)
            lineTo(ox + 86f * s, oy + 164f * s)
            cubicTo(ox + 75f * s, oy + 174f * s, ox + 59f * s, oy + 183f * s, ox + 49f * s, oy + 185f * s)
            cubicTo(ox + 54f * s, oy + 175f * s, ox + 56f * s, oy + 166f * s, ox + 56f * s, oy + 159f * s)
            cubicTo(ox + 47f * s, oy + 153f * s, ox + 44f * s, oy + 145f * s, ox + 44f * s, oy + 136f * s)
            lineTo(ox + 44f * s, oy + 80f * s)
            cubicTo(ox + 44f * s, oy + 64f * s, ox + 56f * s, oy + 52f * s, ox + 72f * s, oy + 52f * s)
            close()
        }
        val editorialAccent = if (colors.isDark) colors.accentFill else colors.accentChart
        drawPath(bubble, color = colors.surfaceVariant)
        drawPath(bubble, color = borderStroke, style = Stroke(width = 4.5f * s))
        drawCircle(editorialAccent, radius = 9f * s, center = Offset(ox + 79f * s, oy + 93f * s))
        val r = CornerRadius(6f * s, 6f * s)
        drawRoundRect(
            color = colors.textPrimary,
            topLeft = Offset(ox + 104f * s, oy + 87f * s),
            size = Size(64f * s, 12f * s),
            cornerRadius = r
        )
        drawRoundRect(
            color = colors.textSecondary,
            topLeft = Offset(ox + 67f * s, oy + 116f * s),
            size = Size(92f * s, 12f * s),
            cornerRadius = r
        )
    }
}

@Composable
private fun StaticSyncShieldEmblem(
    modifier: Modifier,
    colors: KumaColors
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.minDimension / 240f
            val ox = (size.width - 240f * s) / 2f
            val oy = (size.height - 240f * s) / 2f
            val shield = Path().apply {
                moveTo(ox + 120f * s, oy + 42f * s)
                cubicTo(ox + 142f * s, oy + 49f * s, ox + 162f * s, oy + 55f * s, ox + 178f * s, oy + 58f * s)
                cubicTo(ox + 182f * s, oy + 59f * s, ox + 184f * s, oy + 62f * s, ox + 184f * s, oy + 67f * s)
                lineTo(ox + 184f * s, oy + 116f * s)
                cubicTo(ox + 184f * s, oy + 156f * s, ox + 155f * s, oy + 184f * s, ox + 120f * s, oy + 198f * s)
                cubicTo(ox + 85f * s, oy + 184f * s, ox + 56f * s, oy + 156f * s, ox + 56f * s, oy + 116f * s)
                lineTo(ox + 56f * s, oy + 67f * s)
                cubicTo(ox + 56f * s, oy + 62f * s, ox + 58f * s, oy + 59f * s, ox + 62f * s, oy + 58f * s)
                cubicTo(ox + 78f * s, oy + 55f * s, ox + 98f * s, oy + 49f * s, ox + 120f * s, oy + 42f * s)
                close()
            }
            val editorialAccent = if (colors.isDark) colors.accentFill else colors.accentChart
            drawPath(shield, color = colors.surfaceVariant)
            drawPath(
                shield,
                color = editorialAccent,
                style = Stroke(width = 6.5f * s, join = StrokeJoin.Round)
            )
        }
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.fillMaxSize(0.42f)
        )
    }
}

@Composable
private fun StaticBarbellEmblem(
    modifier: Modifier,
    colors: KumaColors
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 240f
        val ox = (size.width - 240f * s) / 2f
        val oy = (size.height - 240f * s) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
        val radius = CornerRadius(4f * s, 4f * s)

        // Bar shaft
        drawLine(
            color = colors.textPrimary,
            start = p(36f, 120f),
            end = p(204f, 120f),
            strokeWidth = 8.5f * s,
            cap = StrokeCap.Round
        )
        // Outer collars
        drawRoundRect(
            color = colors.textPrimary,
            topLeft = p(49f, 99f),
            size = Size(9f * s, 42f * s),
            cornerRadius = radius
        )
        drawRoundRect(
            color = colors.textPrimary,
            topLeft = p(182f, 99f),
            size = Size(9f * s, 42f * s),
            cornerRadius = radius
        )
        // Inner accent plates
        drawRoundRect(
            color = colors.accentFill,
            topLeft = p(64f, 76f),
            size = Size(18f * s, 88f * s),
            cornerRadius = radius
        )
        drawRoundRect(
            color = colors.accentFill,
            topLeft = p(158f, 76f),
            size = Size(18f * s, 88f * s),
            cornerRadius = radius
        )
    }
}

@Composable
private fun StaticBearEmblem(
    modifier: Modifier,
    colors: KumaColors
) {
    val contrastInk = if (colors.isDark) colors.onAccentFill else colors.textPrimary
    val muzzleTint = if (colors.isDark) colors.textPrimary else colors.surface
    Canvas(modifier = modifier) {
        val s = size.minDimension / 240f
        val ox = (size.width - 240f * s) / 2f
        val oy = (size.height - 240f * s) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)

        // Ears
        drawCircle(colors.accentFill, radius = 24f * s, center = p(64f, 64f))
        drawCircle(colors.accentFill, radius = 24f * s, center = p(176f, 64f))
        drawCircle(contrastInk, radius = 12f * s, center = p(66f, 66f))
        drawCircle(contrastInk, radius = 12f * s, center = p(174f, 66f))

        // Rounded head
        drawOval(
            color = colors.accentFill,
            topLeft = p(36f, 46f),
            size = Size(168f * s, 152f * s)
        )
        // Contrasting muzzle oval
        drawOval(
            color = muzzleTint,
            topLeft = p(86f, 120f),
            size = Size(68f * s, 68f * s)
        )
        // Brows
        drawLine(contrastInk, p(64f, 93f), p(95f, 100f), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
        drawLine(contrastInk, p(176f, 93f), p(145f, 100f), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
        // Eyes
        drawOval(contrastInk, topLeft = p(72.5f, 101.5f), size = Size(17f * s, 19f * s))
        drawOval(contrastInk, topLeft = p(150.5f, 101.5f), size = Size(17f * s, 19f * s))
        drawCircle(muzzleTint, radius = 2.6f * s, center = p(83.8f, 108.2f))
        drawCircle(muzzleTint, radius = 2.6f * s, center = p(161.8f, 108.2f))
        // Nose & composed mouth
        drawOval(contrastInk, topLeft = p(103f, 131f), size = Size(34f * s, 24f * s))
        drawLine(contrastInk, p(120f, 153f), p(120f, 169f), strokeWidth = 5f * s, cap = StrokeCap.Round)
        drawLine(contrastInk, p(107f, 169f), p(133f, 169f), strokeWidth = 5f * s, cap = StrokeCap.Round)
    }
}

@Composable
private fun StaticOlympicPlateEmblem(
    modifier: Modifier,
    colors: KumaColors
) {
    val contrastInk = if (colors.isDark) colors.onAccentFill else colors.textPrimary
    Canvas(modifier = modifier) {
        val s = size.minDimension / 240f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(colors.accentFill, radius = 90f * s, center = center)
        drawCircle(contrastInk, radius = 77f * s, center = center, style = Stroke(width = 5.5f * s))
        drawArc(
            color = contrastInk,
            startAngle = -34f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = Offset(center.x - 56f * s, center.y - 56f * s),
            size = Size(112f * s, 112f * s),
            style = Stroke(width = 13f * s, cap = StrokeCap.Round)
        )
        drawArc(
            color = contrastInk,
            startAngle = 146f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = Offset(center.x - 56f * s, center.y - 56f * s),
            size = Size(112f * s, 112f * s),
            style = Stroke(width = 13f * s, cap = StrokeCap.Round)
        )
        drawCircle(contrastInk, radius = 23f * s, center = center, style = Stroke(width = 5f * s))
        drawCircle(contrastInk, radius = 13f * s, center = center)
    }
}
