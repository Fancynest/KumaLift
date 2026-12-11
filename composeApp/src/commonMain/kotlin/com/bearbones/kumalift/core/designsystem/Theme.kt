package com.bearbones.kumalift.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bearbones.kumalift.domain.model.AppTheme

object KumaTheme {
    val colors: KumaColors
        @Composable
        get() = LocalKumaColors.current

    val typography: KumaCustomTypography
        @Composable
        get() = LocalKumaCustomTypography.current

    val metrics: KumaLayoutMetrics
        @Composable
        get() = LocalKumaLayoutMetrics.current

    val reducedMotion: Boolean
        @Composable
        get() = LocalKumaReducedMotion.current
}

private fun KumaColors.toMaterialColorScheme() = if (isDark) {
    darkColorScheme(
        primary = accentFill,
        onPrimary = onAccentFill,
        primaryContainer = accentTint,
        onPrimaryContainer = accentTextOnTint,
        secondary = surfaceVariant,
        onSecondary = textPrimary,
        secondaryContainer = surfaceBright,
        onSecondaryContainer = textSecondary,
        background = canvas,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textSecondary,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = canvas,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceVariant,
        surfaceContainerHigh = surfaceVariant,
        surfaceContainerHighest = surfaceBright,
        outline = border,
        outlineVariant = border,
        error = error,
        onError = onError
    )
} else {
    lightColorScheme(
        primary = accentText,
        onPrimary = onError,
        primaryContainer = accentTint,
        onPrimaryContainer = accentTextOnTint,
        secondary = surfaceVariant,
        onSecondary = textPrimary,
        secondaryContainer = surfaceBright,
        onSecondaryContainer = textSecondary,
        background = canvas,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textSecondary,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = canvas,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceVariant,
        surfaceContainerHigh = surfaceVariant,
        surfaceContainerHighest = surfaceBright,
        outline = border,
        outlineVariant = border,
        error = error,
        onError = onError
    )
}

@Composable
fun KumaLiftTheme(
    theme: AppTheme = AppTheme.SYSTEM,
    highContrast: Boolean = false,
    dynamicColor: Boolean = false,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (theme) {
        AppTheme.DARK -> true
        AppTheme.LIGHT -> false
        AppTheme.SYSTEM -> systemDark
    }
    val dynamicScheme = if (dynamicColor) rememberPlatformDynamicColorScheme(isDark) else null

    val baseColors = if (isDark) DarkColors else LightColors
    val dynamicApplied = if (dynamicScheme != null) baseColors.withDynamicScheme(dynamicScheme) else baseColors
    val resolvedColors = remember(dynamicApplied, highContrast) {
        if (highContrast) dynamicApplied.toHighContrast() else dynamicApplied
    }
    val materialScheme = remember(resolvedColors, dynamicScheme) {
        dynamicScheme?.copy(surfaceTint = Color.Transparent)
            ?: resolvedColors.toMaterialColorScheme()
    }

    PlatformSystemBarsEffect(isDark = resolvedColors.isDark, canvasColor = resolvedColors.canvas)
    val effectiveReducedMotion = reduceMotion || rememberSystemReducedMotion()

    val spaceGrotesk = rememberSpaceGroteskFontFamily()
    val inter = rememberInterFontFamily()
    val baseTypography = remember(spaceGrotesk, inter) {
        createKumaTypography(spaceGrotesk, inter)
    }
    val baseCustomTypography = remember(spaceGrotesk, inter) {
        createKumaCustomTypography(spaceGrotesk, inter)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val layoutMetrics = remember(maxWidth) { KumaLayoutMetrics.forWidth(maxWidth) }
        val typography = remember(baseTypography, layoutMetrics) {
            baseTypography.scaleForMetrics(layoutMetrics)
        }
        val customTypography = remember(baseCustomTypography, layoutMetrics) {
            baseCustomTypography.scaleForMetrics(layoutMetrics)
        }

        CompositionLocalProvider(
            LocalKumaColors provides resolvedColors,
            LocalKumaCustomTypography provides customTypography,
            LocalKumaLayoutMetrics provides layoutMetrics,
            LocalKumaReducedMotion provides effectiveReducedMotion
        ) {
            MaterialTheme(
                colorScheme = materialScheme,
                typography = typography,
                shapes = KumaShapes
            ) {
                androidx.compose.material3.ProvideTextStyle(value = typography.bodyMedium) {
                    content()
                }
            }
        }
    }
}
