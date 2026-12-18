package com.bearbones.kumalift.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Global Reduced Motion signal combining OS accessibility preference and app appearance setting.
 */
val LocalKumaReducedMotion = staticCompositionLocalOf { false }

/**
 * Coordinates root-space bounds of trigger buttons/cards for reversible origin-based container transitions.
 */
data class KumaOriginBounds(
    val rect: Rect,
    val cornerRadius: Dp = 24.dp,
    val tintColor: Color? = null
)

class KumaOriginRegistry {
    private val activeOrigins = mutableStateMapOf<Any, KumaOriginBounds>()

    fun record(key: Any, bounds: KumaOriginBounds) {
        if (bounds.rect.width > 0f && bounds.rect.height > 0f) {
            activeOrigins[key] = bounds
        }
    }

    fun get(key: Any): KumaOriginBounds? = activeOrigins[key]

    fun clear(key: Any) {
        activeOrigins.remove(key)
    }
}

val LocalKumaOriginRegistry = staticCompositionLocalOf { KumaOriginRegistry() }

object KumaOriginKeys {
    const val SETTINGS = "kuma_origin_settings"
    const val AI_CHAT = "kuma_origin_ai_chat"
    const val ACTIVE_LOGGER = "kuma_origin_active_logger"
    const val SUMMARY = "kuma_origin_summary"
    const val PROGRESS_PHOTOS = "kuma_origin_progress_photos"
    const val ME_AVATAR = "kuma_origin_me_avatar"
    const val ME_HISTORY = "kuma_origin_me_history"
}

/**
 * Captures the element's root-space bounds locally and records them into [LocalKumaOriginRegistry]
 * strictly on pointer press-down so off-screen pager pages never overwrite the active tab's origin.
 */
@Composable
fun Modifier.kumaOriginSource(
    originKey: Any,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null
): Modifier {
    val registry = LocalKumaOriginRegistry.current
    val boundsHolder = remember(originKey) {
        object {
            var rect: Rect? = null
        }
    }
    return this
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                val rect = coords.boundsInRoot()
                if (rect.width > 0f && rect.height > 0f) {
                    boundsHolder.rect = rect
                }
            }
        }
        .pointerInput(originKey, cornerRadius, tintColor) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.any { it.pressed && !it.previousPressed }) {
                        boundsHolder.rect?.let { rect ->
                            registry.record(originKey, KumaOriginBounds(rect, cornerRadius, tintColor))
                        }
                    }
                }
            }
        }
}

expect fun isSystemReducedMotionEnabled(): Boolean

@Composable
expect fun rememberSystemReducedMotion(): Boolean

/**
 * Centralized iOS-inspired motion tokens and Reduced-Motion-aware transition helpers.
 */
object KumaMotion {
    // Durations (ms)
    const val DurationMicro = 120       // press feedback
    const val DurationSmall = 220       // small transitions (fade, expand/collapse)
    const val DurationMedium = 300      // sheets, dialogs
    const val DurationExpressive = 700  // rare celebratory moments
    const val DurationAmbientLoop = 2000 // slow ambient loops only

    // Easing
    val EaseOut = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)   // entrances, responses
    val EaseIn  = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)   // exits
    val EaseInOut = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)    // ambient loops only

    // Springs (critically damped — no cartoon bounce)
    val SpringSnappy = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
    val SpringDrag   = spring<Float>(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)

    // Stagger
    const val StaggerStepMs = 30
    const val StaggerMaxItems = 8

    /** Smooth deceleration curve akin to UIKit / CoreAnimation fluid timing. */
    val EaseOutQuint = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseInOutStandard = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

    fun <T> expressiveSpatialSpring() = spring<T>(
        dampingRatio = 0.88f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> expressiveEffectsSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> tactilePressSpring() = spring<T>(
        dampingRatio = 0.86f,
        stiffness = 620f
    )

    fun <T> morphContainerSpring() = spring<T>(
        dampingRatio = 0.90f,
        stiffness = 440f
    )

    @Composable
    fun <T> spatialSpec(
        dampingRatio: Float = 0.88f,
        stiffness: Float = Spring.StiffnessMediumLow
    ): FiniteAnimationSpec<T> {
        return if (LocalKumaReducedMotion.current) {
            snap()
        } else {
            spring(dampingRatio = dampingRatio, stiffness = stiffness)
        }
    }

    @Composable
    fun <T> snappySpec(): AnimationSpec<T> {
        return if (LocalKumaReducedMotion.current) {
            snap()
        } else {
            tactilePressSpring()
        }
    }

    @Composable
    fun <T> effectsSpec(durationMillis: Int = 200): FiniteAnimationSpec<T> {
        return if (LocalKumaReducedMotion.current) {
            snap()
        } else {
            tween(durationMillis = durationMillis, easing = EaseOutQuint)
        }
    }

    @Composable
    fun chartProgressSpec(): FiniteAnimationSpec<Float> {
        return if (LocalKumaReducedMotion.current) {
            snap()
        } else {
            tween(durationMillis = 520, easing = EaseOutQuint)
        }
    }

    @Composable
    fun colorSpec(reducedMotion: Boolean = LocalKumaReducedMotion.current): FiniteAnimationSpec<Color> {
        return if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = 180, easing = EaseOutQuint)
        }
    }

    /** Clean material-style fade-through switch for inline metric blocks and empty states. */
    fun fadeThrough(reducedMotion: Boolean): ContentTransform {
        return if (reducedMotion) {
            fadeIn(tween(90)) togetherWith fadeOut(tween(70))
        } else {
            fadeIn(tween(220, easing = EaseOutQuint)) togetherWith
                fadeOut(tween(150, easing = EaseOutQuint))
        }
    }

    /** iOS-style lateral push/pop navigation transition with subtle underlay parallax. */
    fun pushTransform(forward: Boolean, reducedMotion: Boolean): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(110)) togetherWith fadeOut(tween(80))
        }
        val enterDur = 320
        val exitDur = 260
        return if (forward) {
            (slideInHorizontally(tween(enterDur, easing = EaseOutQuint)) { (it * 0.25f).roundToInt() } +
                fadeIn(tween(220, easing = EaseOutQuint))) togetherWith
                (slideOutHorizontally(tween(exitDur, easing = EaseOutQuint)) { -(it * 0.08f).roundToInt() } +
                    fadeOut(tween(180)))
        } else {
            (slideInHorizontally(tween(enterDur, easing = EaseOutQuint)) { -(it * 0.08f).roundToInt() } +
                fadeIn(tween(220, easing = EaseOutQuint))) togetherWith
                (slideOutHorizontally(tween(exitDur, easing = EaseOutQuint)) { (it * 0.25f).roundToInt() } +
                    fadeOut(tween(180)))
        }
    }

    /** Subtle directional switch transition for inline view tabs or steps. */
    fun subtleStepTransform(forward: Boolean, reducedMotion: Boolean): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(100)) togetherWith fadeOut(tween(80))
        }
        val sign = if (forward) 1 else -1
        return (slideInHorizontally(tween(260, easing = EaseOutQuint)) { sign * (it * 0.12f).roundToInt() } +
            fadeIn(tween(220, easing = EaseOutQuint))) togetherWith
            (slideOutHorizontally(tween(200, easing = EaseOutQuint)) { -sign * (it * 0.08f).roundToInt() } +
                fadeOut(tween(140)))
    }

    /** Vertical modal sheet / full-screen overlay enter-exit transform. */
    fun overlayTransform(
        isVertical: Boolean,
        isEntering: Boolean,
        isExitingToRoot: Boolean,
        reducedMotion: Boolean
    ): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(110)) togetherWith fadeOut(tween(80))
        }
        return when {
            isEntering -> {
                val enter = if (isVertical) {
                    slideInVertically(tween(340, easing = EaseOutQuint)) { it / 5 } +
                        fadeIn(tween(240, easing = EaseOutQuint))
                } else {
                    slideInHorizontally(tween(320, easing = EaseOutQuint)) { it / 4 } +
                        fadeIn(tween(220, easing = EaseOutQuint))
                }
                enter togetherWith fadeOut(tween(160))
            }
            isExitingToRoot -> {
                val exit = if (isVertical) {
                    slideOutVertically(tween(260, easing = EaseOutQuint)) { it / 5 } +
                        fadeOut(tween(200))
                } else {
                    slideOutHorizontally(tween(260, easing = EaseOutQuint)) { it / 4 } +
                        fadeOut(tween(190))
                }
                fadeIn(tween(180, easing = EaseOutQuint)) togetherWith exit
            }
            else -> {
                (slideInHorizontally(tween(300, easing = EaseOutQuint)) { it / 5 } +
                    fadeIn(tween(200, easing = EaseOutQuint))) togetherWith
                    (slideOutHorizontally(tween(220, easing = EaseOutQuint)) { -it / 8 } +
                        fadeOut(tween(160)))
            }
        }
    }

    fun expandFadeEnter(reducedMotion: Boolean, expandFrom: Alignment.Vertical = Alignment.Top): EnterTransition {
        return if (reducedMotion) {
            fadeIn(tween(100))
        } else {
            fadeIn(tween(210, easing = EaseOutQuint)) +
                expandVertically(tween(240, easing = EaseOutQuint), expandFrom = expandFrom)
        }
    }

    fun shrinkFadeExit(reducedMotion: Boolean, shrinkTowards: Alignment.Vertical = Alignment.Top): ExitTransition {
        return if (reducedMotion) {
            fadeOut(tween(80))
        } else {
            fadeOut(tween(160)) +
                shrinkVertically(tween(200, easing = EaseOutQuint), shrinkTowards = shrinkTowards)
        }
    }

    /** Distance-scaled duration for synchronized tab-click and droplet glide. */
    fun tabGlideDurationMillis(slotDistance: Float): Int {
        if (slotDistance <= 0f) return 0
        val firstSlot = slotDistance.coerceAtMost(1f)
        val extraSlots = (slotDistance - 1f).coerceIn(0f, 3f)
        return (200f + firstSlot * 120f + extraSlots * 40f).roundToInt()
    }
}

@Composable
fun KumaAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    expandFrom: Alignment.Vertical = Alignment.Top,
    content: @Composable AnimatedVisibilityScope.() -> Unit
) {
    val reducedMotion = LocalKumaReducedMotion.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = KumaMotion.expandFadeEnter(reducedMotion, expandFrom),
        exit = KumaMotion.shrinkFadeExit(reducedMotion, expandFrom),
        content = content
    )
}

/**
 * Wraps custom `Dialog` / `BasicAlertDialog` card content with a cohesive iOS spring reveal
 * anchored optionally to an origin element in [LocalKumaOriginRegistry].
 */
@Composable
fun KumaDialogEntrance(
    modifier: Modifier = Modifier,
    originKey: Any? = null,
    content: @Composable () -> Unit
) {
    KumaDialogHost(
        onDismiss = {},
        modifier = modifier,
        originKey = originKey,
        content = { _ -> content() }
    )
}

/**
 * Wraps dialog card content with reversible origin-aware spring enter & exit.
 * Call `requestClose()` inside cancel/close/scrim handlers to play the reverse exit animation cleanly.
 */
@Composable
fun KumaDialogHost(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    originKey: Any? = null,
    content: @Composable (requestClose: () -> Unit) -> Unit
) {
    val reducedMotion = LocalKumaReducedMotion.current
    val originRegistry = LocalKumaOriginRegistry.current
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    var pendingDismiss by remember { mutableStateOf(false) }

    val requestClose: () -> Unit = remember(onDismiss) {
        {
            if (!pendingDismiss) {
                pendingDismiss = true
                visibleState.targetState = false
            }
        }
    }

    LaunchedEffect(visibleState.isIdle, visibleState.currentState, pendingDismiss) {
        if (pendingDismiss && visibleState.isIdle && !visibleState.currentState) {
            onDismiss()
        }
    }

    val originBounds = remember(originKey) { originKey?.let { originRegistry.get(it) } }
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val pivot = if (originBounds != null && maxWidth > 0.dp && maxHeight > 0.dp) {
            val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            TransformOrigin(
                pivotFractionX = (originBounds.rect.center.x / wPx).coerceIn(0.08f, 0.92f),
                pivotFractionY = (originBounds.rect.center.y / hPx).coerceIn(0.08f, 0.92f)
            )
        } else {
            TransformOrigin.Center
        }
        val initialDialogScale = if (originBounds != null) 0.84f else 0.94f

        AnimatedVisibility(
            visibleState = visibleState,
            enter = if (reducedMotion) {
                fadeIn(tween(110))
            } else {
                scaleIn(
                    initialScale = initialDialogScale,
                    transformOrigin = pivot,
                    animationSpec = KumaMotion.morphContainerSpring()
                ) + fadeIn(tween(180, easing = KumaMotion.EaseOutQuint))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(80))
            } else {
                scaleOut(
                    targetScale = initialDialogScale,
                    transformOrigin = pivot,
                    animationSpec = tween(145, easing = KumaMotion.EaseOutQuint)
                ) + fadeOut(tween(120))
            }
        ) {
            content(requestClose)
        }
    }
}

private class OriginRevealShape(
    private val rect: Rect,
    private val cornerRadiusPx: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val safeRight = rect.right.coerceAtLeast(rect.left + 1f)
        val safeBottom = rect.bottom.coerceAtLeast(rect.top + 1f)
        val safeRadius = cornerRadiusPx.coerceAtLeast(0f)
        return Outline.Rounded(
            RoundRect(
                left = rect.left,
                top = rect.top,
                right = safeRight,
                bottom = safeBottom,
                cornerRadius = CornerRadius(safeRadius, safeRadius)
            )
        )
    }
}

/**
 * Full-container reversible origin-based container transform host.
 * Expands out from the trigger bounds recorded in [LocalKumaOriginRegistry] and reverses cleanly
 * back to those exact coordinates on close.
 */
@Composable
fun <T : Any> KumaOriginOverlayHost(
    targetState: T?,
    modifier: Modifier = Modifier,
    originKeyFor: (T) -> Any = { it },
    isVerticalFallback: (T) -> Boolean = { false },
    onBackdropProgressChanged: ((Float) -> Unit)? = null,
    content: @Composable (T) -> Unit
) {
    val reducedMotion = LocalKumaReducedMotion.current
    val colors = LocalKumaColors.current
    val originRegistry = LocalKumaOriginRegistry.current
    val density = LocalDensity.current

    var mountedItem by remember { mutableStateOf<T?>(targetState) }
    var activeOrigin by remember { mutableStateOf<KumaOriginBounds?>(null) }
    var verticalFallback by remember { mutableStateOf(false) }
    val revealProgress = remember { Animatable(if (targetState != null) 1f else 0f) }

    LaunchedEffect(targetState) {
        val prevMounted = mountedItem
        if (targetState != null) {
            if (prevMounted == null) {
                activeOrigin = originRegistry.get(originKeyFor(targetState))
                verticalFallback = isVerticalFallback(targetState)
                mountedItem = targetState
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = if (reducedMotion) tween(110) else KumaMotion.morphContainerSpring()
                )
            } else {
                if (prevMounted != targetState) {
                    activeOrigin = null
                    verticalFallback = isVerticalFallback(targetState)
                    mountedItem = targetState
                }
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = if (reducedMotion) tween(100) else KumaMotion.morphContainerSpring()
                )
            }
        } else if (prevMounted != null) {
            // Re-read origin bounds if still anchored, fallback to cached entry bounds
            activeOrigin = originRegistry.get(originKeyFor(prevMounted)) ?: activeOrigin
            verticalFallback = isVerticalFallback(prevMounted)
            revealProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (reducedMotion) {
                    tween(90)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 435f)
                }
            )
            mountedItem = null
            activeOrigin = null
        }
    }

    LaunchedEffect(onBackdropProgressChanged) {
        snapshotFlow { revealProgress.value }.collect { value ->
            onBackdropProgressChanged?.invoke(value.coerceIn(0f, 1f))
        }
    }

    val item = mountedItem ?: return
    val p = revealProgress.value.coerceIn(0f, 1f)
    if (p <= 0.001f && targetState == null) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val origin = activeOrigin

        // Depth scrim behind expanding container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f * p))
        )

        val shellModifier = when {
            reducedMotion -> Modifier.fillMaxSize().graphicsLayer { alpha = p }
            origin != null -> {
                val originRect = origin.rect
                val originCornerPx = with(density) { origin.cornerRadius.toPx() }
                val curRect = Rect(
                    left = lerp(originRect.left, 0f, p),
                    top = lerp(originRect.top, 0f, p),
                    right = lerp(originRect.right, wPx, p),
                    bottom = lerp(originRect.bottom, hPx, p)
                )
                val curRadiusPx = lerp(originCornerPx, 0f, p)
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        clip = true
                        shape = OriginRevealShape(curRect, curRadiusPx)
                    }
            }
            verticalFallback -> Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = (1f - p) * hPx * 0.16f
                    val s = lerp(0.965f, 1f, p)
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
            else -> Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = (1f - p) * wPx * 0.22f
                    val s = lerp(0.98f, 1f, p)
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
        }

        val innerTransformModifier = if (!reducedMotion && origin != null) {
            val pivotX = (origin.rect.center.x / wPx).coerceIn(0.06f, 0.94f)
            val pivotY = (origin.rect.center.y / hPx).coerceIn(0.06f, 0.94f)
            val contentScale = lerp(0.84f, 1f, p)
            val contentAlpha = ((p - 0.06f) / 0.42f).coerceIn(0f, 1f)
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(pivotX, pivotY)
                    scaleX = contentScale
                    scaleY = contentScale
                    alpha = contentAlpha
                }
        } else {
            Modifier.fillMaxSize()
        }

        val originBlendFraction = if (origin != null && !reducedMotion) {
            (1f - (p / 0.30f)).coerceIn(0f, 1f)
        } else {
            0f
        }
        val shellColor = if (originBlendFraction > 0f) {
            lerpColor(colors.canvas, origin?.tintColor ?: colors.surface, originBlendFraction)
        } else {
            colors.canvas
        }

        Box(
            modifier = shellModifier.background(shellColor)
        ) {
            Box(modifier = innerTransformModifier) {
                AnimatedContent(
                    targetState = item,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        KumaMotion.pushTransform(
                            forward = !isVerticalFallback(this.targetState),
                            reducedMotion = reducedMotion
                        )
                    }
                ) { activeOverlay ->
                    content(activeOverlay)
                }
            }
        }
    }
}

/**
 * Crossfades cleanly with a subtle micro-slide when metric KPIs, titles, or summary captions update.
 */
@Composable
fun <T> KumaAnimatedMetricContent(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    val reducedMotion = LocalKumaReducedMotion.current
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(90)) togetherWith fadeOut(tween(70))
            } else {
                (fadeIn(tween(190, easing = KumaMotion.EaseOutQuint)) +
                    slideInVertically(tween(200, easing = KumaMotion.EaseOutQuint)) { it / 5 }) togetherWith
                    (fadeOut(tween(120)) +
                        slideOutVertically(tween(130)) { -it / 6 })
            }
        }
    ) { state ->
        content(state)
    }
}

/**
 * Animates a ModalBottomSheet sliding cleanly down before invoking [onDismiss].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberSheetDismissHandler(
    sheetState: SheetState,
    onDismiss: () -> Unit
): () -> Unit {
    val scope = rememberCoroutineScope()
    return remember(sheetState, onDismiss) {
        {
            scope.launch {
                runCatching { sheetState.hide() }
            }.invokeOnCompletion {
                onDismiss()
            }
        }
    }
}
