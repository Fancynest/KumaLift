package com.bearbones.kumalift.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.util.NumberFormatUtils
import com.bearbones.kumalift.core.util.resolveIsEnglish
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.DateFormatPreference
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToLong

data class KumaSessionBarItem(
    val valueDisplay: Double,
    val compactValueLabel: String,
    val xLabel: String,
    val detailSummary: String
)

@Composable
fun KumaSessionBarChart(
    bars: List<KumaSessionBarItem>,
    avgDisplay: Double,
    selectedIndex: Int,
    onSelectBar: (Int) -> Unit,
    language: AppLanguage
) {
    if (bars.isEmpty()) return
    val colors = LocalKumaColors.current
    val count = bars.size
    val maxVal = (bars.maxOfOrNull { it.valueDisplay.takeIf { v -> v.isFinite() && v >= 0.0 } ?: 0.0 } ?: 0.0)
    val yMax = if (maxVal <= 0.0) 2.0 else maxVal * 1.2
    val safeAvg = avgDisplay.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    val avgFraction = (safeAvg / yMax).toFloat().coerceIn(0f, 1f)

    val plotHeight = 140.dp
    val topLabelArea = 24.dp
    val bottomBaselinePad = 6.dp
    val horizontalSlotPadding = when {
        count <= 1 -> 0.dp
        count == 2 -> 28.dp
        count == 3 -> 12.dp
        else -> 4.dp
    }

    val accentColor = colors.accentChart
    val gridColor = colors.border
    val avgLineColor = colors.accentText.copy(alpha = 0.72f)
    val zeroLabel = NumberFormatUtils.formatIntegerWithSeparators(0L, language)
    val yAxisWidth = if (KumaTheme.metrics.isUltraCompact) 38.dp else 44.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(plotHeight),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .width(yAxisWidth)
                    .fillMaxHeight()
                    .padding(top = topLabelArea - 8.dp, bottom = bottomBaselinePad - 2.dp, end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                ChartAxisTickText(formatCompactChartValue(yMax, language))
                ChartAxisTickText(formatCompactChartValue(yMax / 2.0, language))
                ChartAxisTickText(zeroLabel)
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(bottom = bottomBaselinePad)
            ) {
                val barPlotHeight = (this.maxHeight - topLabelArea).coerceAtLeast(1.dp)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val topPx = topLabelArea.toPx()
                    val usableHeightPx = (size.height - topPx).coerceAtLeast(1f)
                    val gridDash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))

                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val gy = topPx + frac * usableHeightPx
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (frac < 1f) gridDash else null
                        )
                    }

                    val avgY = topPx + (1f - avgFraction) * usableHeightPx
                    drawLine(
                        color = avgLineColor,
                        start = Offset(0f, avgY),
                        end = Offset(size.width, avgY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalSlotPadding),
                    verticalAlignment = Alignment.Bottom
                ) {
                    val chartHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                    bars.forEachIndexed { idx, item ->
                        val active = idx == selectedIndex
                        val safeValue = item.valueDisplay.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
                        val targetFraction = if (safeValue > 0.0) {
                            (safeValue / yMax).toFloat().coerceIn(0.06f, 1f)
                        } else 0f
                        val heightFraction = androidx.compose.animation.core.animateFloatAsState(
                            targetValue = targetFraction,
                            animationSpec = KumaMotion.spatialSpec()
                        ).value
                        val barColor = androidx.compose.animation.animateColorAsState(
                            targetValue = if (active) accentColor else colors.chartSeriesMuted,
                            animationSpec = KumaMotion.effectsSpec(180)
                        ).value
                        val barDp = (barPlotHeight * heightFraction).coerceAtLeast(if (safeValue > 0.0) 6.dp else 0.dp)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = LocalIndication.current
                                ) {
                                    chartHaptic.performHapticFeedback(
                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                    )
                                    onSelectBar(idx)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            KumaFitText(
                                text = item.compactValueLabel,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                minFontSize = 7.5.sp,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) colors.accentText else colors.textSecondary
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height(barDp)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = yAxisWidth + horizontalSlotPadding, end = horizontalSlotPadding)
        ) {
            bars.forEachIndexed { idx, item ->
                val active = idx == selectedIndex
                val (labelInteraction, labelScale) = rememberKumaPressScale(targetScale = 0.94f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .kumaScale(labelScale)
                        .clickable(
                            interactionSource = labelInteraction,
                            indication = LocalIndication.current
                        ) { onSelectBar(idx) },
                    contentAlignment = Alignment.TopCenter
                ) {
                    KumaFitText(
                        text = item.xLabel,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        minFontSize = 8.sp,
                        preventMidWordBreak = true,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontFeatureSettings = "tnum",
                            color = if (active) colors.accentText else colors.textSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ChartAxisTickText(label: String) {
    KumaFitText(
        text = label,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.End,
        maxLines = 1,
        minFontSize = 7.5.sp,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            fontFeatureSettings = "tnum",
            color = LocalKumaColors.current.textSecondary
        )
    )
}

fun formatCompactChartValue(value: Double, language: AppLanguage): String {
    return if (value >= 10_000.0) {
        NumberFormatUtils.formatDecimal(value / 1000.0, language, decimals = 1, trimTrailingZeros = true) + "k"
    } else {
        NumberFormatUtils.formatIntegerWithSeparators(value.roundToLong(), language)
    }
}

fun formatIntegerChartValue(value: Double, language: AppLanguage): String =
    NumberFormatUtils.formatIntegerWithSeparators(value.roundToLong(), language)

fun buildDistinctChartDateLabels(
    epochs: List<Long>,
    fallbacks: List<String>,
    pref: DateFormatPreference,
    language: AppLanguage,
    todayFallback: String
): List<String> {
    val baseDates = epochs.mapIndexed { idx, epoch ->
        if (epoch <= 0L) {
            fallbacks.getOrNull(idx)?.trim()?.takeIf { it.isNotBlank() }?.take(6) ?: todayFallback
        } else {
            val ldt = Instant.fromEpochMilliseconds(epoch).toLocalDateTime(TimeZone.currentSystemDefault())
            val d = ldt.dayOfMonth.toString().padStart(2, '0')
            val m = ldt.monthNumber.toString().padStart(2, '0')
            val resolved = if (pref == DateFormatPreference.SYSTEM) {
                if (resolveIsEnglish(language)) DateFormatPreference.MDY else DateFormatPreference.DMY
            } else {
                pref
            }
            when (resolved) {
                DateFormatPreference.MDY -> "$m/$d"
                DateFormatPreference.YMD -> "$m-$d"
                DateFormatPreference.DMY, DateFormatPreference.SYSTEM -> "$d/$m"
            }
        }
    }

    val counts = baseDates.groupingBy { it }.eachCount()
    val seenPerDate = mutableMapOf<String, Int>()
    return baseDates.mapIndexed { idx, dateStr ->
        if ((counts[dateStr] ?: 0) <= 1) {
            dateStr
        } else {
            val epoch = epochs[idx]
            if (epoch > 0L) {
                val ldt = Instant.fromEpochMilliseconds(epoch).toLocalDateTime(TimeZone.currentSystemDefault())
                val hh = ldt.hour.toString().padStart(2, '0')
                val mm = ldt.minute.toString().padStart(2, '0')
                "$hh:$mm"
            } else {
                val n = (seenPerDate[dateStr] ?: 0) + 1
                seenPerDate[dateStr] = n
                "$dateStr #$n"
            }
        }
    }
}
