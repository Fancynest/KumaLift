package com.bearbones.kumalift.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.LottieDynamicProperties
import com.airbnb.lottie.compose.LottieDynamicProperty
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay

private val prewarmedLottieAssets = AtomicBoolean(false)

@Composable
actual fun KumaLottie(
    asset: KumaLottieAsset,
    modifier: Modifier,
    isPlaying: Boolean,
    loop: Boolean,
    restartKey: Any?,
    contentDescription: String?,
    onComplete: (() -> Unit)?
) {
    // Enforce reduced motion centrally in the shared Android wrapper (never per call-site).
    if (KumaTheme.reducedMotion || LocalInspectionMode.current) {
        KumaLottieFallback(
            asset = asset,
            modifier = modifier,
            contentDescription = contentDescription
        )
        return
    }

    val colors = KumaTheme.colors
    val context = LocalContext.current
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset(asset.assetPath))
    val animatable = rememberLottieAnimatable()
    val latestOnComplete by rememberUpdatedState(onComplete)
    val dynamicProperties = rememberKumaDynamicProperties(asset = asset, colors = colors)

    // Staggered off-main-thread warm-up after startup settles so cold launch hits zero extra GC/CPU contention.
    LaunchedEffect(Unit) {
        if (!prewarmedLottieAssets.get()) {
            delay(1_800L)
            if (prewarmedLottieAssets.compareAndSet(false, true)) {
                val appContext = context.applicationContext
                KumaLottieAsset.entries.forEach { entry ->
                    if (entry != asset) {
                        LottieCompositionFactory.fromAsset(appContext, entry.assetPath)
                        delay(120L)
                    }
                }
            }
        }
    }

    LaunchedEffect(composition, isPlaying, loop, restartKey, asset) {
        val comp = composition ?: return@LaunchedEffect
        if (!isPlaying) {
            animatable.snapTo(composition = comp, progress = asset.restProgress)
        } else if (loop) {
            animatable.animate(
                composition = comp,
                iterations = LottieConstants.IterateForever,
                initialProgress = 0f,
                continueFromPreviousAnimate = false
            )
        } else {
            animatable.animate(
                composition = comp,
                iterations = 1,
                initialProgress = 0f,
                continueFromPreviousAnimate = false
            )
            latestOnComplete?.invoke()
        }
    }

    val semanticsModifier = modifier.kumaLottieSemantics(contentDescription)
    val loadedComposition = composition
    if (loadedComposition == null) {
        if (!isPlaying && asset.restProgress > 0f) {
            KumaLottieFallback(
                asset = asset,
                modifier = modifier,
                contentDescription = contentDescription
            )
        } else {
            Box(modifier = semanticsModifier)
        }
        return
    }

    LottieAnimation(
        composition = loadedComposition,
        progress = { animatable.progress },
        dynamicProperties = dynamicProperties,
        clipToCompositionBounds = when (asset) {
            KumaLottieAsset.PR_BURST,
            KumaLottieAsset.REST_BREATH,
            KumaLottieAsset.STREAK_PAWS,
            KumaLottieAsset.TIER_BADGE,
            KumaLottieAsset.WORKOUT_COMPLETE,
            KumaLottieAsset.SYNC_DONE -> false
            else -> true
        },
        modifier = semanticsModifier
    )
}

/**
 * Keys on resolved integer palette tokens so live Dark/Light/HighContrast/Dynamic theme switches
 * rebuild [LottieDynamicProperties] immediately with zero stale colors.
 * Airbnb KeyPath matches exact token names or full-segment `*`/`**` (never partial globs like `foo_*`).
 */
@Composable
private fun rememberKumaDynamicProperties(
    asset: KumaLottieAsset,
    colors: KumaColors
): LottieDynamicProperties {
    val accent = colors.accentFill.toArgb()
    val editorialAccent = (if (colors.isDark) colors.accentFill else colors.accentChart).toArgb()
    val onAccent = colors.onAccentFill.toArgb()
    val contrastInk = if (colors.isDark) onAccent else colors.textPrimary.toArgb()
    val muzzle = if (colors.isDark) colors.textPrimary.toArgb() else colors.surface.toArgb()
    val steel = colors.textPrimary.toArgb()
    val canvas = colors.canvas.toArgb()
    val surface = colors.surfaceVariant.toArgb()
    val border = if (colors.isDark) colors.surfaceBright.toArgb() else colors.border.toArgb()
    val text = colors.textPrimary.toArgb()
    val muted = colors.textSecondary.toArgb()

    return key(asset, accent, editorialAccent, onAccent, contrastInk, muzzle, steel, canvas, surface, border, text, muted) {
        val list = buildList<LottieDynamicProperty<*>> {
            when (asset) {
                KumaLottieAsset.CHECKMARK -> {
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, accent, "**", "check_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, onAccent, "**", "check_stroke"))
                }

                KumaLottieAsset.PR_BURST -> {
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, editorialAccent, "**", "kuma_accent_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, editorialAccent, "**", "kuma_accent_fill"))
                }

                KumaLottieAsset.LOADING -> {
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, editorialAccent, "**", "kuma_accent_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, steel, "**", "kuma_steel_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, steel, "**", "kuma_steel_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, contrastInk, "**", "kuma_on_accent_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, contrastInk, "**", "kuma_on_accent_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, canvas, "**", "kuma_canvas_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, canvas, "**", "kuma_canvas_stroke"))
                }

                KumaLottieAsset.ONBOARDING_HERO -> {
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, editorialAccent, "**", "kuma_accent_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, editorialAccent, "**", "kuma_accent_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, contrastInk, "**", "kuma_on_accent_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, contrastInk, "**", "kuma_on_accent_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, muzzle, "**", "kuma_muzzle_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, muzzle, "**", "kuma_muzzle_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, steel, "**", "kuma_steel_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, canvas, "**", "kuma_canvas_fill"))
                }

                KumaLottieAsset.REST_BREATH -> {
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, accent, "**", "kuma_accent_stroke"))
                }

                KumaLottieAsset.STREAK_PAWS -> {
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, accent, "**", "kuma_accent_fill"))
                }

                KumaLottieAsset.TIER_BADGE -> {
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, accent, "**", "kuma_accent_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, contrastInk, "**", "kuma_on_accent_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, contrastInk, "**", "kuma_on_accent_stroke"))
                }

                KumaLottieAsset.WORKOUT_COMPLETE,
                KumaLottieAsset.AI_THINKING,
                KumaLottieAsset.AI_HERO,
                KumaLottieAsset.PHOTOS_EMPTY,
                KumaLottieAsset.SYNC_DONE -> {
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, surface, "**", "kuma_surface_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, border, "**", "kuma_border_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, editorialAccent, "**", "kuma_accent_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, editorialAccent, "**", "kuma_accent_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, text, "**", "kuma_text_fill"))
                    add(rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, text, "**", "kuma_text_stroke"))
                    add(rememberLottieDynamicProperty(LottieProperty.COLOR, muted, "**", "kuma_muted_fill"))
                }
            }
        }
        rememberLottieDynamicProperties(*list.toTypedArray())
    }
}
