package com.bearbones.kumalift.core.designsystem

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

enum class KumaWidthTier {
    ULTRA_COMPACT, // < 345dp (e.g., Android Display Size = Large or very small screens)
    COMPACT,       // 345dp..<395dp (e.g., 360dp phones at Standard display size)
    MEDIUM,        // 395dp..<460dp (standard larger phones)
    EXPANDED       // >= 460dp (Display Size = Small on big phones / foldables / tablets)
}

@Immutable
data class KumaLayoutMetrics(
    val viewportWidthDp: Dp,
    val widthTier: KumaWidthTier,
    val largeTypeScale: Float,
    val bodyTypeScale: Float,
    val screenHorizontalPadding: Dp,
    val sectionSpacing: Dp,
    val cardPadding: Dp,
    val smallGap: Dp,
    val mediumGap: Dp,
    val avatarSizeLarge: Dp,
    val thumbnailSize: Dp,
    val navBarOuterHorizontalPadding: Dp,
    val sectionLetterSpacingEm: Float,
    val compactHorizontalPadding: Dp
) {
    val isUltraCompact: Boolean get() = widthTier == KumaWidthTier.ULTRA_COMPACT
    val isCompactOrNarrower: Boolean get() =
        widthTier == KumaWidthTier.ULTRA_COMPACT || widthTier == KumaWidthTier.COMPACT

    companion object {
        fun forWidth(widthDp: Dp): KumaLayoutMetrics {
            val w = widthDp.value.coerceAtLeast(240f)
            val tier = when {
                w < 345f -> KumaWidthTier.ULTRA_COMPACT
                w < 395f -> KumaWidthTier.COMPACT
                w < 460f -> KumaWidthTier.MEDIUM
                else -> KumaWidthTier.EXPANDED
            }
            val largeScale = (w / 400f).coerceIn(0.82f, 1.0f)
            val bodyScale = (0.90f + 0.10f * ((w - 320f) / 80f).coerceIn(0f, 1f))
            return when (tier) {
                KumaWidthTier.ULTRA_COMPACT -> KumaLayoutMetrics(
                    viewportWidthDp = widthDp,
                    widthTier = tier,
                    largeTypeScale = largeScale,
                    bodyTypeScale = bodyScale,
                    screenHorizontalPadding = 14.dp,
                    sectionSpacing = 18.dp,
                    cardPadding = 12.dp,
                    smallGap = 6.dp,
                    mediumGap = 10.dp,
                    avatarSizeLarge = 62.dp,
                    thumbnailSize = 44.dp,
                    navBarOuterHorizontalPadding = 10.dp,
                    sectionLetterSpacingEm = 0.06f,
                    compactHorizontalPadding = 8.dp
                )
                KumaWidthTier.COMPACT -> KumaLayoutMetrics(
                    viewportWidthDp = widthDp,
                    widthTier = tier,
                    largeTypeScale = largeScale,
                    bodyTypeScale = bodyScale,
                    screenHorizontalPadding = 16.dp,
                    sectionSpacing = 22.dp,
                    cardPadding = 14.dp,
                    smallGap = 8.dp,
                    mediumGap = 14.dp,
                    avatarSizeLarge = 72.dp,
                    thumbnailSize = 50.dp,
                    navBarOuterHorizontalPadding = 12.dp,
                    sectionLetterSpacingEm = 0.10f,
                    compactHorizontalPadding = 10.dp
                )
                KumaWidthTier.MEDIUM -> KumaLayoutMetrics(
                    viewportWidthDp = widthDp,
                    widthTier = tier,
                    largeTypeScale = largeScale,
                    bodyTypeScale = bodyScale,
                    screenHorizontalPadding = 20.dp,
                    sectionSpacing = 26.dp,
                    cardPadding = 16.dp,
                    smallGap = 8.dp,
                    mediumGap = 18.dp,
                    avatarSizeLarge = 84.dp,
                    thumbnailSize = 56.dp,
                    navBarOuterHorizontalPadding = 16.dp,
                    sectionLetterSpacingEm = 0.14f,
                    compactHorizontalPadding = 12.dp
                )
                KumaWidthTier.EXPANDED -> KumaLayoutMetrics(
                    viewportWidthDp = widthDp,
                    widthTier = tier,
                    largeTypeScale = 1.0f,
                    bodyTypeScale = 1.0f,
                    screenHorizontalPadding = if (w >= 520f) 24.dp else 20.dp,
                    sectionSpacing = 26.dp,
                    cardPadding = 16.dp,
                    smallGap = 10.dp,
                    mediumGap = 18.dp,
                    avatarSizeLarge = 84.dp,
                    thumbnailSize = 56.dp,
                    navBarOuterHorizontalPadding = 16.dp,
                    sectionLetterSpacingEm = 0.14f,
                    compactHorizontalPadding = 14.dp
                )
            }
        }
    }
}

val LocalKumaLayoutMetrics = staticCompositionLocalOf {
    KumaLayoutMetrics.forWidth(400.dp)
}

internal fun TextStyle.scaledBy(factor: Float): TextStyle {
    if (factor >= 0.999f) return this
    val scaledSize = if (fontSize.isSp) (fontSize.value * factor).sp else fontSize
    val scaledLine = if (lineHeight.isSp) (lineHeight.value * factor).sp else lineHeight
    return copy(fontSize = scaledSize, lineHeight = scaledLine)
}

internal fun Typography.scaleForMetrics(metrics: KumaLayoutMetrics): Typography {
    val ls = metrics.largeTypeScale
    val bs = metrics.bodyTypeScale
    if (ls >= 0.999f && bs >= 0.999f) return this
    return copy(
        displayLarge = displayLarge.scaledBy(ls),
        displayMedium = displayMedium.scaledBy(ls),
        displaySmall = displaySmall.scaledBy(ls),
        headlineLarge = headlineLarge.scaledBy(ls),
        headlineMedium = headlineMedium.scaledBy(ls),
        headlineSmall = headlineSmall.scaledBy(ls),
        titleLarge = titleLarge.scaledBy(ls),
        titleMedium = titleMedium.scaledBy(bs),
        titleSmall = titleSmall.scaledBy(bs),
        bodyLarge = bodyLarge.scaledBy(bs),
        bodyMedium = bodyMedium.scaledBy(bs),
        bodySmall = bodySmall.scaledBy(bs),
        labelLarge = labelLarge.scaledBy(bs),
        labelMedium = labelMedium.scaledBy(bs),
        labelSmall = labelSmall.scaledBy(bs)
    )
}

internal fun KumaCustomTypography.scaleForMetrics(metrics: KumaLayoutMetrics): KumaCustomTypography {
    val ls = metrics.largeTypeScale
    val bs = metrics.bodyTypeScale
    val trackingEm = metrics.sectionLetterSpacingEm.em
    val baseSection = if (sectionLabel.letterSpacing.isEm && sectionLabel.letterSpacing.value > metrics.sectionLetterSpacingEm) {
        sectionLabel.copy(letterSpacing = trackingEm)
    } else {
        sectionLabel
    }
    return copy(
        displayHero = displayHero.scaledBy(ls),
        brandLogo = brandLogo.scaledBy(ls),
        sectionLabel = baseSection.scaledBy(bs),
        exerciseName = exerciseName.scaledBy(bs),
        workoutTitle = workoutTitle.scaledBy(ls),
        statNumber64 = statNumber64.scaledBy(ls),
        statNumberHero = statNumberHero.scaledBy(ls),
        statNumberLarge = statNumberLarge.scaledBy(ls),
        statNumber30 = statNumber30.scaledBy(ls),
        statNumberMedium = statNumberMedium.scaledBy(ls),
        statNumberSmall = statNumberSmall.scaledBy(bs),
        statUnit = statUnit.scaledBy(bs),
        ctaButton = ctaButton.scaledBy(bs),
        tagLabel = tagLabel.scaledBy(bs),
        navLabel = navLabel.scaledBy(bs),
        timerNumber = timerNumber.scaledBy(ls)
    )
}

private val whitespaceSplitRegex = Regex("\\s+")

private class FittedTextLayoutHolder {
    var mainResult: TextLayoutResult? = null
    var trailingResult: TextLayoutResult? = null
    var mainOffset: Offset = Offset.Zero
    var trailingOffset: Offset = Offset.Zero
}

private data class ComputedFitLayout(
    val width: Int,
    val height: Int,
    val mainResult: TextLayoutResult,
    val trailingResult: TextLayoutResult?,
    val mainOffset: Offset,
    val trailingOffset: Offset
)

/**
 * Renders text that dynamically fits within its available bounded width by first
 * relaxing decorative letter-spacing and then stepping fontSize down smoothly down
 * to [minFontSize] (preventing mid-word breaks such as "WORKOUT\nS" on compact displays).
 * Implemented directly over [Layout] + [MeasurePolicy] so intrinsic size queries
 * (e.g. inside `IntrinsicSize.Min`/`Max` rows) work cleanly without SubcomposeLayout.
 */
@Composable
fun KumaFitText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    minFontSize: TextUnit = 8.5.sp,
    preventMidWordBreak: Boolean = true,
    allowTighterTracking: Boolean = true,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    trailingText: String? = null,
    trailingStyle: TextStyle? = null,
    trailingGap: Dp = 4.dp,
    trailingBottomOffset: Dp = 3.dp
) {
    val resolvedColor = color.takeOrElse {
        style.color.takeOrElse { LocalContentColor.current }
    }
    val baseStyle = style.copy(
        color = resolvedColor,
        textAlign = textAlign ?: style.textAlign
    )
    val effectiveTrailing = trailingText?.takeIf { it.isNotBlank() }
    val resolvedTrailingColor = (trailingStyle?.color ?: Color.Unspecified).takeOrElse { resolvedColor }
    val baseTrailingStyle = (trailingStyle ?: baseStyle).copy(color = resolvedTrailingColor)

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val gapPx = with(density) { trailingGap.roundToPx() }
    val bottomOffsetPx = with(density) { trailingBottomOffset.roundToPx() }
    val holder = remember { FittedTextLayoutHolder() }
    val accessibilityText = remember(text, effectiveTrailing) {
        if (effectiveTrailing == null) text else "$text $effectiveTrailing"
    }
    val drawToken = remember(
        text,
        baseStyle,
        effectiveTrailing,
        baseTrailingStyle,
        gapPx,
        bottomOffsetPx,
        maxLines,
        minFontSize,
        preventMidWordBreak,
        allowTighterTracking,
        overflow,
        layoutDirection,
        density.density,
        density.fontScale
    ) { Any() }

    fun computeLayout(
        availableWidthPx: Int,
        minWidthPx: Int,
        minHeightPx: Int,
        maxHeightPx: Int
    ): ComputedFitLayout {
        val hasBound = availableWidthPx != Constraints.Infinity && availableWidthPx > 0
        if (effectiveTrailing == null) {
            val fittedStyle = if (!hasBound || text.isBlank()) {
                baseStyle
            } else {
                computeFittedStyle(
                    text = text,
                    baseStyle = baseStyle,
                    maxWidthPx = availableWidthPx,
                    maxLines = maxLines,
                    minFontSize = minFontSize,
                    preventMidWordBreak = preventMidWordBreak,
                    allowTighterTracking = allowTighterTracking,
                    measure = { textToMeasure, candidate, lines, wrap, widthPx ->
                        textMeasurer.measure(
                            text = AnnotatedString(textToMeasure),
                            style = candidate,
                            maxLines = lines,
                            softWrap = wrap,
                            overflow = TextOverflow.Clip,
                            constraints = Constraints(maxWidth = widthPx),
                            layoutDirection = layoutDirection
                        )
                    }
                )
            }
            val mainRes = textMeasurer.measure(
                text = AnnotatedString(text),
                style = fittedStyle,
                maxLines = maxLines,
                softWrap = maxLines > 1,
                overflow = overflow,
                constraints = Constraints(maxWidth = availableWidthPx),
                layoutDirection = layoutDirection
            )
            val layoutWidth = mainRes.size.width.coerceIn(minWidthPx, availableWidthPx)
            val startX = resolveHorizontalOffset(layoutWidth, mainRes.size.width, baseStyle.textAlign, layoutDirection)
            return ComputedFitLayout(
                width = layoutWidth,
                height = mainRes.size.height.coerceIn(minHeightPx, maxHeightPx),
                mainResult = mainRes,
                trailingResult = null,
                mainOffset = Offset(startX, 0f),
                trailingOffset = Offset.Zero
            )
        }

        // Combined primary + trailing text (e.g., BigStat value + unit) scaled together cleanly
        var mainCandStyle = baseStyle
        var trailCandStyle = baseTrailingStyle
        var mainRes: TextLayoutResult
        var trailRes: TextLayoutResult

        if (!hasBound || text.isBlank()) {
            mainRes = textMeasurer.measure(
                text = AnnotatedString(text),
                style = mainCandStyle,
                maxLines = 1,
                softWrap = false,
                constraints = Constraints(maxWidth = Constraints.Infinity),
                layoutDirection = layoutDirection
            )
            trailRes = textMeasurer.measure(
                text = AnnotatedString(effectiveTrailing),
                style = trailCandStyle,
                maxLines = 1,
                softWrap = false,
                constraints = Constraints(maxWidth = Constraints.Infinity),
                layoutDirection = layoutDirection
            )
        } else {
            val startSp = if (baseStyle.fontSize.isSp) baseStyle.fontSize.value else 16f
            val minSp = if (minFontSize.isSp) minFontSize.value.coerceAtMost(startSp) else 8.5f
            val minRatio = (minSp / startSp).coerceIn(0.3f, 1.0f)
            var ratio = 1.0f
            while (true) {
                mainCandStyle = baseStyle.scaledBy(ratio)
                trailCandStyle = baseTrailingStyle.scaledBy(ratio)
                mainRes = textMeasurer.measure(
                    text = AnnotatedString(text),
                    style = mainCandStyle,
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(maxWidth = Constraints.Infinity),
                    layoutDirection = layoutDirection
                )
                trailRes = textMeasurer.measure(
                    text = AnnotatedString(effectiveTrailing),
                    style = trailCandStyle,
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(maxWidth = Constraints.Infinity),
                    layoutDirection = layoutDirection
                )
                if (mainRes.size.width + gapPx + trailRes.size.width <= availableWidthPx || ratio <= minRatio + 0.001f) {
                    break
                }
                ratio = (ratio * 0.88f).coerceAtLeast(minRatio)
            }
            if (mainRes.size.width + gapPx + trailRes.size.width > availableWidthPx) {
                val allowedMainW = (availableWidthPx - gapPx - trailRes.size.width).coerceAtLeast(1)
                mainRes = textMeasurer.measure(
                    text = AnnotatedString(text),
                    style = mainCandStyle,
                    maxLines = 1,
                    softWrap = false,
                    overflow = overflow,
                    constraints = Constraints(maxWidth = allowedMainW),
                    layoutDirection = layoutDirection
                )
            }
        }

        val contentWidth = mainRes.size.width + gapPx + trailRes.size.width
        val contentHeight = maxOf(mainRes.size.height, trailRes.size.height)
        val layoutWidth = contentWidth.coerceIn(minWidthPx, availableWidthPx)
        val layoutHeight = contentHeight.coerceIn(minHeightPx, maxHeightPx)
        val startX = resolveHorizontalOffset(layoutWidth, contentWidth, baseStyle.textAlign, layoutDirection)
        val mainY = 0f
        val trailY = (layoutHeight - trailRes.size.height - bottomOffsetPx).toFloat().coerceAtLeast(0f)
        return ComputedFitLayout(
            width = layoutWidth,
            height = layoutHeight,
            mainResult = mainRes,
            trailingResult = trailRes,
            mainOffset = Offset(startX, mainY),
            trailingOffset = Offset(startX + mainRes.size.width + gapPx, trailY)
        )
    }

    val measurePolicy = remember(
        text,
        baseStyle,
        effectiveTrailing,
        baseTrailingStyle,
        gapPx,
        bottomOffsetPx,
        maxLines,
        minFontSize,
        preventMidWordBreak,
        allowTighterTracking,
        overflow,
        textMeasurer,
        layoutDirection,
        density.density,
        density.fontScale
    ) {
        object : MeasurePolicy {
            override fun MeasureScope.measure(
                measurables: List<Measurable>,
                constraints: Constraints
            ): MeasureResult {
                val maxW = if (constraints.hasBoundedWidth) {
                    constraints.maxWidth.coerceAtLeast(1)
                } else {
                    Constraints.Infinity
                }
                val computed = computeLayout(
                    availableWidthPx = maxW,
                    minWidthPx = constraints.minWidth,
                    minHeightPx = constraints.minHeight,
                    maxHeightPx = constraints.maxHeight
                )
                holder.mainResult = computed.mainResult
                holder.trailingResult = computed.trailingResult
                holder.mainOffset = computed.mainOffset
                holder.trailingOffset = computed.trailingOffset
                return layout(
                    width = computed.width,
                    height = computed.height,
                    alignmentLines = mapOf(
                        FirstBaseline to computed.mainResult.firstBaseline.roundToInt(),
                        LastBaseline to computed.mainResult.lastBaseline.roundToInt()
                    )
                ) {}
            }

            override fun IntrinsicMeasureScope.minIntrinsicWidth(
                measurables: List<IntrinsicMeasurable>,
                height: Int
            ): Int {
                val startSp = if (baseStyle.fontSize.isSp) baseStyle.fontSize.value else 14f
                val minSp = if (minFontSize.isSp) minFontSize.value.coerceAtMost(startSp) else startSp
                val ratio = (minSp / startSp).coerceIn(0.3f, 1.0f)
                val minMainW = textMeasurer.measure(
                    text = AnnotatedString(text),
                    style = baseStyle.scaledBy(ratio),
                    maxLines = maxLines,
                    softWrap = maxLines > 1,
                    constraints = Constraints(),
                    layoutDirection = layoutDirection
                ).size.width
                val minTrailW = if (effectiveTrailing != null) {
                    gapPx + textMeasurer.measure(
                        text = AnnotatedString(effectiveTrailing),
                        style = baseTrailingStyle.scaledBy(ratio),
                        maxLines = 1,
                        softWrap = false,
                        constraints = Constraints(),
                        layoutDirection = layoutDirection
                    ).size.width
                } else 0
                return minMainW + minTrailW
            }

            override fun IntrinsicMeasureScope.maxIntrinsicWidth(
                measurables: List<IntrinsicMeasurable>,
                height: Int
            ): Int = computeLayout(
                availableWidthPx = Constraints.Infinity,
                minWidthPx = 0,
                minHeightPx = 0,
                maxHeightPx = Constraints.Infinity
            ).width

            override fun IntrinsicMeasureScope.minIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int
            ): Int {
                val boundedW = if (width == Constraints.Infinity || width <= 0) Constraints.Infinity else width
                return computeLayout(
                    availableWidthPx = boundedW,
                    minWidthPx = 0,
                    minHeightPx = 0,
                    maxHeightPx = Constraints.Infinity
                ).height
            }

            override fun IntrinsicMeasureScope.maxIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int
            ): Int = minIntrinsicHeight(measurables, width)
        }
    }

    Layout(
        modifier = modifier
            .semantics { this.text = AnnotatedString(accessibilityText) }
            .drawBehind {
                drawToken.hashCode()
                val main = holder.mainResult ?: return@drawBehind
                drawText(textLayoutResult = main, topLeft = holder.mainOffset)
                holder.trailingResult?.let { trailing ->
                    drawText(textLayoutResult = trailing, topLeft = holder.trailingOffset)
                }
            },
        measurePolicy = measurePolicy
    )
}

private fun resolveHorizontalOffset(
    layoutWidth: Int,
    contentWidth: Int,
    textAlign: TextAlign,
    layoutDirection: LayoutDirection
): Float = when {
    textAlign == TextAlign.Center -> ((layoutWidth - contentWidth) / 2f).coerceAtLeast(0f)
    textAlign == TextAlign.Right ||
        (textAlign == TextAlign.End && layoutDirection == LayoutDirection.Ltr) ||
        (textAlign == TextAlign.Start && layoutDirection == LayoutDirection.Rtl) ->
        (layoutWidth - contentWidth).toFloat().coerceAtLeast(0f)
    else -> 0f
}

private fun computeFittedStyle(
    text: String,
    baseStyle: TextStyle,
    maxWidthPx: Int,
    maxLines: Int,
    minFontSize: TextUnit,
    preventMidWordBreak: Boolean,
    allowTighterTracking: Boolean,
    measure: (
        textToMeasure: String,
        candidate: TextStyle,
        lines: Int,
        wrap: Boolean,
        widthPx: Int
    ) -> androidx.compose.ui.text.TextLayoutResult
): TextStyle {
    val words = if (preventMidWordBreak && maxLines > 1) {
        text.trim().split(whitespaceSplitRegex).filter { it.isNotEmpty() }
    } else {
        emptyList()
    }

    fun fits(candidate: TextStyle): Boolean {
        if (maxLines == 1) {
            val unbounded = measure(text, candidate, 1, false, Constraints.Infinity)
            return !unbounded.didOverflowWidth && unbounded.size.width <= maxWidthPx
        }
        val fullRes = measure(text, candidate, maxLines, true, maxWidthPx)
        if (fullRes.hasVisualOverflow) return false
        for (word in words) {
            val wordRes = measure(word, candidate, 1, false, Constraints.Infinity)
            if (wordRes.didOverflowWidth || wordRes.size.width > maxWidthPx) return false
        }
        return true
    }

    if (fits(baseStyle)) return baseStyle

    var current = baseStyle
    if (allowTighterTracking) {
        val shrunk = when {
            current.letterSpacing.isEm && current.letterSpacing.value > 0.02f -> current.copy(letterSpacing = 0.02.em)
            current.letterSpacing.isSp && current.letterSpacing.value > 0.1f -> current.copy(letterSpacing = 0.sp)
            else -> current
        }
        if (shrunk !== current) {
            current = shrunk
            if (fits(current)) return current
        }
    }

    if (!current.fontSize.isSp || !minFontSize.isSp) return current
    val startSp = current.fontSize.value
    val minSp = minFontSize.value.coerceAtMost(startSp)
    if (startSp <= minSp) return current

    val origLineSp = if (current.lineHeight.isSp) current.lineHeight.value else null
    var factor = 0.92f
    repeat(12) {
        val nextSp = (startSp * factor).coerceAtLeast(minSp)
        val nextLine = origLineSp?.let { (it * (nextSp / startSp)).sp } ?: current.lineHeight
        val candidate = current.copy(fontSize = nextSp.sp, lineHeight = nextLine)
        if (fits(candidate) || nextSp <= minSp) {
            return candidate
        }
        factor *= 0.92f
    }
    val finalLine = origLineSp?.let { (it * (minSp / startSp)).sp } ?: current.lineHeight
    return current.copy(fontSize = minSp.sp, lineHeight = finalLine)
}
