package com.bearbones.kumalift.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.bearbones.kumalift.domain.share.ShareAccentPreset
import kotlin.math.max
import kotlin.math.min

data class ShareCardPalette(
    val background: Color,
    val backgroundSecondary: Color,
    val cardSurface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val isDark: Boolean
)

object ShareTokens {
    fun resolveAccentColor(preset: ShareAccentPreset): Color = when (preset) {
        ShareAccentPreset.LIME -> DarkColors.accentFill
        ShareAccentPreset.WHITE -> Color(0xFFFFFFFF)
        ShareAccentPreset.BLUE -> DarkColors.info
        ShareAccentPreset.AMBER -> DarkColors.warning
        ShareAccentPreset.CORAL -> DarkColors.error
    }

    fun resolveOnAccentColor(preset: ShareAccentPreset): Color = when (preset) {
        ShareAccentPreset.LIME,
        ShareAccentPreset.WHITE,
        ShareAccentPreset.BLUE,
        ShareAccentPreset.AMBER -> Color(0xFF0C0E12)
        ShareAccentPreset.CORAL -> Color(0xFFFFFFFF)
    }

    fun resolveOnAccentColor(accentColor: Color): Color =
        if (accentColor.luminance() > 0.42f) Color(0xFF0C0E12) else Color(0xFFFFFFFF)

    fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
    }

    fun darkWorkoutPalette(
        accentColor: Color,
        solidBackgroundColor: Color? = null
    ): ShareCardPalette {
        val bg = solidBackgroundColor ?: DarkColors.canvas
        val isLightSolidBg = solidBackgroundColor != null &&
            solidBackgroundColor.alpha >= 0.45f &&
            solidBackgroundColor.luminance() > 0.50f
        return ShareCardPalette(
            background = bg,
            backgroundSecondary = Color(0xFF161B24),
            cardSurface = if (isLightSolidBg) Color(0xFF111827).copy(alpha = 0.08f) else DarkColors.surface.copy(alpha = 0.88f),
            border = if (isLightSolidBg) Color(0xFF111827).copy(alpha = 0.16f) else DarkColors.border,
            textPrimary = if (isLightSolidBg) Color(0xFF0C0E12) else Color(0xFFFFFFFF),
            textSecondary = if (isLightSolidBg) Color(0xFF374151) else Color(0xFFD1D5DB),
            accent = accentColor,
            onAccent = resolveOnAccentColor(accentColor),
            isDark = !isLightSolidBg
        )
    }

    fun darkWorkoutPalette(accentPreset: ShareAccentPreset): ShareCardPalette =
        darkWorkoutPalette(accentColor = resolveAccentColor(accentPreset), solidBackgroundColor = null)

    fun darkProgramPalette(accentPreset: ShareAccentPreset): ShareCardPalette = ShareCardPalette(
        background = DarkColors.canvas,
        backgroundSecondary = DarkColors.surface,
        cardSurface = DarkColors.surfaceVariant,
        border = DarkColors.border,
        textPrimary = DarkColors.textPrimary,
        textSecondary = DarkColors.textSecondary,
        accent = resolveAccentColor(accentPreset),
        onAccent = resolveOnAccentColor(accentPreset),
        isDark = true
    )

    fun cleanLightProgramPalette(accentPreset: ShareAccentPreset): ShareCardPalette {
        val accent = when (accentPreset) {
            ShareAccentPreset.LIME -> Color(0xFF2563EB)
            ShareAccentPreset.WHITE -> Color(0xFF111827)
            ShareAccentPreset.BLUE -> Color(0xFF2563EB)
            ShareAccentPreset.AMBER -> Color(0xFFD97706)
            ShareAccentPreset.CORAL -> Color(0xFFDC2626)
        }
        return ShareCardPalette(
            background = Color(0xFFFFFFFF),
            backgroundSecondary = Color(0xFFF8FAFC),
            cardSurface = Color(0xFFF3F4F6),
            border = Color(0xFFE5E7EB),
            textPrimary = Color(0xFF111827),
            textSecondary = Color(0xFF6B7280),
            accent = accent,
            onAccent = Color(0xFFFFFFFF),
            isDark = false
        )
    }
}
