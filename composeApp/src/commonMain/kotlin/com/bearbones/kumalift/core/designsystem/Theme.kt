package com.bearbones.kumalift.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.bearbones.kumalift.domain.model.AppTheme

object KumaTheme {
    val colors: KumaColors
        @Composable
        get() = LocalKumaColors.current

    val typography: KumaCustomTypography
        @Composable
        get() = LocalKumaCustomTypography.current
}

private fun KumaColors.toMaterialColorScheme() = if (isDark) {
    darkColorScheme(
        primary = accentFill,
        onPrimary = onAccentFill,
        primaryContainer = accentTint,
        onPrimaryContainer = accentText,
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
    theme: AppTheme = AppTheme.DARK,
    highContrast: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // Editorial design system enforces dark-only single-accent theme
    val resolvedColors = remember(highContrast) {
        if (highContrast) DarkColors.toHighContrast() else DarkColors
    }
    val materialScheme = remember(resolvedColors) {
        resolvedColors.toMaterialColorScheme()
    }

    val spaceGrotesk = rememberSpaceGroteskFontFamily()
    val inter = rememberInterFontFamily()
    val typography = remember(spaceGrotesk, inter) {
        createKumaTypography(spaceGrotesk, inter)
    }
    val customTypography = remember(spaceGrotesk, inter) {
        createKumaCustomTypography(spaceGrotesk, inter)
    }

    CompositionLocalProvider(
        LocalKumaColors provides resolvedColors,
        LocalKumaCustomTypography provides customTypography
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
