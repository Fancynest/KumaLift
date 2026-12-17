package com.bearbones.kumalift.core.designsystem

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

/**
 * Hardware steel, machined flange, lock collar, and cylindrical bumper plate color tokens
 * for the interactive Barbell / EZ Bar / Loadable Dumbbell visualizer.
 */
object BarbellVisualTokens {
    val SteelStops: Array<Pair<Float, Color>> = arrayOf(
        0.00f to Color(0xFF475569),
        0.18f to Color(0xFFCBD5E1),
        0.34f to Color(0xFFF8FAFC),
        0.60f to Color(0xFF94A3B8),
        0.88f to Color(0xFF475569),
        1.00f to Color(0xFF1E293B)
    )

    val FlangeStops: Array<Pair<Float, Color>> = arrayOf(
        0.00f to Color(0xFF334155),
        0.28f to Color(0xFFE2E8F0),
        0.56f to Color(0xFF94A3B8),
        1.00f to Color(0xFF1E293B)
    )

    val CollarStops: Array<Pair<Float, Color>> = arrayOf(
        0.00f to Color(0xFF374151),
        0.35f to Color(0xFF6B7280),
        1.00f to Color(0xFF111827)
    )

    val DumbbellGripStops: Array<Pair<Float, Color>> = arrayOf(
        0.00f to Color(0xFF1E293B),
        0.30f to Color(0xFF64748B),
        0.62f to Color(0xFF334155),
        1.00f to Color(0xFF0F172A)
    )

    val BrassStops: Array<Pair<Float, Color>> = arrayOf(
        0.00f to Color(0xFF92400E),
        0.35f to Color(0xFFFDE68A),
        1.00f to Color(0xFF78350F)
    )

    val FloorShadow = Color(0x56000000)
    val PinSlotDark = Color(0xA60F172A)
    val KnurlTickDark = Color(0x750F172A)
    val AngledKnurlDark = Color(0x571E293B)
    val SleeveRidgeDark = Color(0x381E293B)
    val GripShadow = Color(0x47000000)
    val ShaftShadow = Color(0x40000000)
    val EzShadow = Color(0x42000000)
    val EzRimSteel = Color(0xFF334155)
    val EzMidSteel = Color(0xFF94A3B8)
    val EzSpecularSteel = Color(0xFFE2E8F0)
    val EzHighlightSteel = Color(0xD9F8FAFC)
    val FlangeHighlight = Color(0x61FFFFFF)
    val FlangeInnerEdge = Color(0x590F172A)
    val GripHighlight = Color(0x59E2E8F0)
    val ShaftHighlight = Color(0x8CFFFFFF)
    val BlackShadow = Color(0xFF000000)
    val HubOverlayDark = Color(0xFF0F172A)
    val CollarStrokeDark = Color(0xFF0F172A)
    val CollarRecessSlate = Color(0xFF475569)
    val CollarBandSlate = Color(0xFF334155)
    val CollarSeamLight = Color(0x8C94A3B8)
    val CamStrokeDark = Color(0xFF7C2D12)

    data class PlateCylinderPalette(
        val baseColor: Color,
        val shadeColor: Color,
        val highlightColor: Color,
        val height: Float,
        val width: Float
    )

    private val Red25 = PlateCylinderPalette(Color(0xFFDC2626), Color(0xFF991B1B), Color(0xFFFCA5A5), 74f, 13f)
    private val Blue20 = PlateCylinderPalette(Color(0xFF2563EB), Color(0xFF1E3A8A), Color(0xFF93C5FD), 74f, 12f)
    private val Yellow15 = PlateCylinderPalette(Color(0xFFEAB308), Color(0xFFA16207), Color(0xFFFEF08A), 64f, 10.5f)
    private val Green10 = PlateCylinderPalette(Color(0xFF16A34A), Color(0xFF14532D), Color(0xFF86EFAC), 54f, 9.5f)
    private val White5 = PlateCylinderPalette(Color(0xFFF1F5F9), Color(0xFF94A3B8), Color(0xFFFFFFFF), 43f, 8f)
    private val Charcoal2_5 = PlateCylinderPalette(Color(0xFF334155), Color(0xFF0F172A), Color(0xFF64748B), 35f, 6.8f)
    private val Silver1_25 = PlateCylinderPalette(Color(0xFF9CA3AF), Color(0xFF4B5563), Color(0xFFE5E7EB), 28f, 5.8f)
    private val Micro0_5 = PlateCylinderPalette(Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFFF8FAFC), 22f, 5f)

    fun plateSpec(weight: Double, isLb: Boolean): PlateCylinderPalette {
        fun approx(target: Double) = abs(weight - target) < 0.05
        return when {
            (!isLb && approx(25.0)) -> Red25
            (!isLb && approx(20.0)) || (isLb && approx(45.0)) -> Blue20
            (!isLb && approx(15.0)) || (isLb && approx(35.0)) -> Yellow15
            (!isLb && approx(10.0)) || (isLb && approx(25.0)) -> Green10
            (!isLb && approx(5.0)) || (isLb && approx(10.0)) -> White5
            (!isLb && approx(2.5)) || (isLb && approx(5.0)) -> Charcoal2_5
            (!isLb && approx(1.25)) || (isLb && approx(2.5)) -> Silver1_25
            (!isLb && approx(0.5)) || (isLb && approx(1.25)) -> Micro0_5
            else -> {
                val eqKg = (if (isLb) weight / 2.20462 else weight).toFloat()
                PlateCylinderPalette(
                    baseColor = Color(0xFF94A3B8),
                    shadeColor = Color(0xFF475569),
                    highlightColor = Color(0xFFE2E8F0),
                    height = (24.5f + eqKg * 3.4f).coerceIn(20f, 74f),
                    width = (5.0f + eqKg * 0.45f).coerceIn(5.0f, 13f)
                )
            }
        }
    }
}
