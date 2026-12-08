package com.bearbones.kumalift.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KumaResponsiveMetricsTests {

    @Test
    fun widthTiersMatchDisplaySizeViewports() {
        val largeDisplayPhone = KumaLayoutMetrics.forWidth(320.dp)
        assertEquals(KumaWidthTier.ULTRA_COMPACT, largeDisplayPhone.widthTier)
        assertTrue(largeDisplayPhone.isUltraCompact)
        assertTrue(largeDisplayPhone.isCompactOrNarrower)

        val standardDisplayPhone = KumaLayoutMetrics.forWidth(360.dp)
        assertEquals(KumaWidthTier.COMPACT, standardDisplayPhone.widthTier)
        assertFalse(standardDisplayPhone.isUltraCompact)
        assertTrue(standardDisplayPhone.isCompactOrNarrower)

        val mediumPhone = KumaLayoutMetrics.forWidth(411.dp)
        assertEquals(KumaWidthTier.MEDIUM, mediumPhone.widthTier)
        assertFalse(mediumPhone.isCompactOrNarrower)

        val smallDisplayLargePhone = KumaLayoutMetrics.forWidth(480.dp)
        assertEquals(KumaWidthTier.EXPANDED, smallDisplayLargePhone.widthTier)
        assertFalse(smallDisplayLargePhone.isCompactOrNarrower)
    }

    @Test
    fun widthTierBoundariesClassifyAccurately() {
        assertEquals(KumaWidthTier.ULTRA_COMPACT, KumaLayoutMetrics.forWidth(344.dp).widthTier)
        assertEquals(KumaWidthTier.COMPACT, KumaLayoutMetrics.forWidth(345.dp).widthTier)
        assertEquals(KumaWidthTier.COMPACT, KumaLayoutMetrics.forWidth(394.dp).widthTier)
        assertEquals(KumaWidthTier.MEDIUM, KumaLayoutMetrics.forWidth(395.dp).widthTier)
        assertEquals(KumaWidthTier.MEDIUM, KumaLayoutMetrics.forWidth(459.dp).widthTier)
        assertEquals(KumaWidthTier.EXPANDED, KumaLayoutMetrics.forWidth(460.dp).widthTier)
    }

    @Test
    fun layoutMetricsScaleMonotonicallyAcrossDisplaySizes() {
        val ultra = KumaLayoutMetrics.forWidth(320.dp)
        val compact = KumaLayoutMetrics.forWidth(360.dp)
        val medium = KumaLayoutMetrics.forWidth(411.dp)
        val expanded = KumaLayoutMetrics.forWidth(520.dp)

        assertTrue(ultra.screenHorizontalPadding < compact.screenHorizontalPadding)
        assertTrue(compact.screenHorizontalPadding < medium.screenHorizontalPadding)
        assertTrue(medium.screenHorizontalPadding < expanded.screenHorizontalPadding)

        assertTrue(ultra.avatarSizeLarge < compact.avatarSizeLarge)
        assertTrue(compact.avatarSizeLarge < medium.avatarSizeLarge)

        assertTrue(ultra.thumbnailSize < compact.thumbnailSize)
        assertTrue(compact.thumbnailSize < medium.thumbnailSize)

        assertTrue(ultra.sectionLetterSpacingEm < compact.sectionLetterSpacingEm)
        assertTrue(compact.sectionLetterSpacingEm < medium.sectionLetterSpacingEm)

        assertTrue(ultra.largeTypeScale <= compact.largeTypeScale)
        assertTrue(compact.largeTypeScale <= medium.largeTypeScale)
        assertEquals(1.0f, expanded.largeTypeScale)
        assertEquals(1.0f, expanded.bodyTypeScale)
    }

    @Test
    fun textStyleAndTypographyScaleProportionally() {
        val sample = TextStyle(fontSize = 20.sp, lineHeight = 28.sp)
        val unchanged = sample.scaledBy(1.0f)
        assertEquals(20.sp, unchanged.fontSize)

        val compactMetrics = KumaLayoutMetrics.forWidth(360.dp)
        val scaledTypography = Typography(
            headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 40.sp),
            bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp)
        ).scaleForMetrics(compactMetrics)

        assertEquals(32f * compactMetrics.largeTypeScale, scaledTypography.headlineLarge.fontSize.value, 0.01f)
        assertEquals(14f * compactMetrics.bodyTypeScale, scaledTypography.bodyMedium.fontSize.value, 0.01f)
    }
}
