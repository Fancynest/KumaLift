package com.bearbones.kumalift.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kumalift.composeapp.generated.resources.Res
import kumalift.composeapp.generated.resources.inter_bold
import kumalift.composeapp.generated.resources.inter_medium
import kumalift.composeapp.generated.resources.inter_regular
import kumalift.composeapp.generated.resources.inter_semibold
import kumalift.composeapp.generated.resources.space_grotesk_bold
import kumalift.composeapp.generated.resources.space_grotesk_medium
import org.jetbrains.compose.resources.Font

@Composable
actual fun rememberSpaceGroteskFontFamily(): FontFamily {
    return FontFamily(
        Font(Res.font.space_grotesk_medium, FontWeight.Normal),
        Font(Res.font.space_grotesk_medium, FontWeight.Medium),
        Font(Res.font.space_grotesk_bold, FontWeight.SemiBold),
        Font(Res.font.space_grotesk_bold, FontWeight.Bold),
        Font(Res.font.space_grotesk_bold, FontWeight.ExtraBold)
    )
}

@Composable
actual fun rememberInterFontFamily(): FontFamily {
    return FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
        Font(Res.font.inter_bold, FontWeight.Bold)
    )
}
