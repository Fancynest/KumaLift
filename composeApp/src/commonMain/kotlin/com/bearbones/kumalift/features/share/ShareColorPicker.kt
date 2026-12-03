package com.bearbones.kumalift.features.share

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.DarkColors
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.domain.share.formatHexColor
import com.bearbones.kumalift.domain.share.parseHexArgb
import com.bearbones.kumalift.domain.share.rgbToHsv
import kotlin.math.roundToInt

/**
 * Reusable interactive HSV + Hex + optional Opacity color picker for Share editor customization.
 */
@Composable
fun ShareColorPickerPanel(
    colorArgb: Long,
    includeAlpha: Boolean,
    onColorChanged: (Long) -> Unit,
    onColorCommitted: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKumaColors.current
    val s = LocalStrings.current
    val focusManager = LocalFocusManager.current

    val initialColor = Color(colorArgb)
    val initialHsv = rgbToHsv(initialColor.red, initialColor.green, initialColor.blue)
    var hue by remember { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember { mutableFloatStateOf(initialHsv.second) }
    var value by remember { mutableFloatStateOf(initialHsv.third) }
    var alpha by remember { mutableFloatStateOf(if (includeAlpha) initialColor.alpha else 1f) }
    var lastEmittedArgb by remember { mutableStateOf(colorArgb) }
    var hexText by remember { mutableStateOf(formatHexColor(colorArgb, includeAlpha = false)) }

    // Sync local HSV state only when colorArgb changes from an external source (e.g. applying a custom slot)
    LaunchedEffect(colorArgb, includeAlpha) {
        if (colorArgb != lastEmittedArgb) {
            val c = Color(colorArgb)
            val hsv = rgbToHsv(c.red, c.green, c.blue)
            hue = hsv.first
            saturation = hsv.second
            value = hsv.third
            alpha = if (includeAlpha) c.alpha else 1f
            hexText = formatHexColor(colorArgb, includeAlpha = false)
            lastEmittedArgb = colorArgb
        }
    }

    fun buildArgb(h: Float = hue, sat: Float = saturation, v: Float = value, a: Float = alpha): Long {
        val safeAlpha = if (includeAlpha) a.coerceIn(0f, 1f) else 1f
        return Color.hsv(
            hue = h.coerceIn(0f, 360f) % 360f,
            saturation = sat.coerceIn(0f, 1f),
            value = v.coerceIn(0f, 1f),
            alpha = safeAlpha
        ).toArgb().toLong() and 0xFFFFFFFFL
    }

    fun emitLive(nextArgb: Long, updateHexField: Boolean = true) {
        lastEmittedArgb = nextArgb
        if (updateHexField) {
            hexText = formatHexColor(nextArgb, includeAlpha = false)
        }
        onColorChanged(nextArgb)
    }

    val latestOnCommitted by rememberUpdatedState(onColorCommitted)

    val currentColor = Color(buildArgb())

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Preview swatch + Hex code input + Opacity readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, colors.borderStrong, CircleShape)
            ) {
                if (includeAlpha) {
                    CheckerboardBackground(Modifier.fillMaxSize())
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(currentColor)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(KumaColors.CanvasLowest)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = s.shareHexColorLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                )
                BasicTextField(
                    value = hexText,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().take(9)
                        hexText = cleaned
                        parseHexArgb(cleaned, fallbackAlpha = if (includeAlpha) alpha else 1f)?.let { parsed ->
                            val forced = if (includeAlpha) parsed else (parsed or 0xFF000000L)
                            val c = Color(forced)
                            val hsv = rgbToHsv(c.red, c.green, c.blue)
                            hue = hsv.first
                            saturation = hsv.second
                            value = hsv.third
                            if (includeAlpha) alpha = c.alpha
                            emitLive(forced, updateHexField = false)
                            latestOnCommitted(forced)
                        }
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(colors.accentText),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            hexText = formatHexColor(lastEmittedArgb, includeAlpha = false)
                            focusManager.clearFocus()
                        }
                    ),
                    textStyle = MaterialTheme.typography.labelMedium.copy(
                        color = colors.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            if (includeAlpha) {
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.border, PillShape)
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${s.shareOpacityLabel} ${(alpha * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }

        // 2D Saturation / Value interactive box
        val pureHueColor = Color.hsv(hue.coerceIn(0f, 360f) % 360f, 1f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                .pointerInput(includeAlpha) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        fun updateAt(pos: Offset) {
                            saturation = (pos.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            value = 1f - (pos.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            emitLive(buildArgb())
                        }
                        updateAt(down.position)
                        drag(down.id) { change ->
                            change.consume()
                            updateAt(change.position)
                        }
                        latestOnCommitted(buildArgb())
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)))
                drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val handleX = (saturation * size.width).coerceIn(0f, size.width)
                val handleY = ((1f - value) * size.height).coerceIn(0f, size.height)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.65f),
                    radius = 9.dp.toPx(),
                    center = Offset(handleX, handleY),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 7.dp.toPx(),
                    center = Offset(handleX, handleY),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Hue Spectrum Slider
        val hueStops = remember {
            listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(PillShape)
                .border(1.dp, colors.border, PillShape)
                .pointerInput(includeAlpha) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        fun updateHue(pos: Offset) {
                            val ratio = (pos.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            hue = (ratio * 359.9f).coerceIn(0f, 359.9f)
                            emitLive(buildArgb())
                        }
                        updateHue(down.position)
                        drag(down.id) { change ->
                            change.consume()
                            updateHue(change.position)
                        }
                        latestOnCommitted(buildArgb())
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = Brush.horizontalGradient(hueStops))
                val knobX = ((hue / 360f) * size.width).coerceIn(size.height / 2f, size.width - size.height / 2f)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.55f),
                    radius = size.height / 2f - 1.dp.toPx(),
                    center = Offset(knobX, size.height / 2f),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = size.height / 2f - 2.dp.toPx(),
                    center = Offset(knobX, size.height / 2f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Optional Opacity Slider (Solid Background)
        if (includeAlpha) {
            val opaqueBase = Color.hsv(hue.coerceIn(0f, 360f) % 360f, saturation, value, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(PillShape)
                    .border(1.dp, colors.border, PillShape)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            fun updateAlpha(pos: Offset) {
                                alpha = (pos.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                emitLive(buildArgb())
                            }
                            updateAlpha(down.position)
                            drag(down.id) { change ->
                                change.consume()
                                updateAlpha(change.position)
                            }
                            latestOnCommitted(buildArgb())
                        }
                    }
            ) {
                CheckerboardBackground(Modifier.fillMaxSize())
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(brush = Brush.horizontalGradient(listOf(Color.Transparent, opaqueBase)))
                    val knobX = (alpha * size.width).coerceIn(size.height / 2f, size.width - size.height / 2f)
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.55f),
                        radius = size.height / 2f - 1.dp.toPx(),
                        center = Offset(knobX, size.height / 2f),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = size.height / 2f - 2.dp.toPx(),
                        center = Offset(knobX, size.height / 2f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckerboardBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = 6.dp.toPx().coerceAtLeast(4f)
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        val light = DarkColors.surfaceBright
        val dark = DarkColors.surface
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) light else dark,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
    }
}
