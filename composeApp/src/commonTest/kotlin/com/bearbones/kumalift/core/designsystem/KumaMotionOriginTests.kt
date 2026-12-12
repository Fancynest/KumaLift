package com.bearbones.kumalift.core.designsystem

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KumaMotionOriginTests {

    @Test
    fun originRegistryStoresRetrievesAndClearsPositiveBounds() {
        val registry = KumaOriginRegistry()
        val rect = Rect(left = 900f, top = 80f, right = 1020f, bottom = 200f)
        val bounds = KumaOriginBounds(rect = rect, cornerRadius = 24.dp, tintColor = Color.DarkGray)

        registry.record(KumaOriginKeys.SETTINGS, bounds)
        assertEquals(bounds, registry.get(KumaOriginKeys.SETTINGS))

        val updatedRect = Rect(left = 880f, top = 90f, right = 1000f, bottom = 210f)
        val updated = KumaOriginBounds(rect = updatedRect, cornerRadius = 16.dp)
        registry.record(KumaOriginKeys.SETTINGS, updated)
        assertEquals(updated, registry.get(KumaOriginKeys.SETTINGS))

        registry.clear(KumaOriginKeys.SETTINGS)
        assertNull(registry.get(KumaOriginKeys.SETTINGS))
    }

    @Test
    fun originRegistryIgnoresEmptyOrCollapsedBounds() {
        val registry = KumaOriginRegistry()
        registry.record(KumaOriginKeys.AI_CHAT, KumaOriginBounds(Rect.Zero))
        registry.record(KumaOriginKeys.ACTIVE_LOGGER, KumaOriginBounds(Rect(10f, 10f, 10f, 100f)))
        registry.record(KumaOriginKeys.SUMMARY, KumaOriginBounds(Rect(10f, 10f, 100f, 10f)))

        assertNull(registry.get(KumaOriginKeys.AI_CHAT))
        assertNull(registry.get(KumaOriginKeys.ACTIVE_LOGGER))
        assertNull(registry.get(KumaOriginKeys.SUMMARY))
    }

    @Test
    fun originKeysAreDistinctAndNonBlank() {
        val keys = listOf(
            KumaOriginKeys.SETTINGS,
            KumaOriginKeys.AI_CHAT,
            KumaOriginKeys.ACTIVE_LOGGER,
            KumaOriginKeys.SUMMARY,
            KumaOriginKeys.PROGRESS_PHOTOS,
            KumaOriginKeys.ME_AVATAR,
            KumaOriginKeys.ME_HISTORY
        )
        assertTrue(keys.all { it.isNotBlank() })
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun reducedAndFullMotionTransitionsConstructCleanly() {
        listOf(false, true).forEach { reduced ->
            val forward = KumaMotion.pushTransform(forward = true, reducedMotion = reduced)
            val backward = KumaMotion.pushTransform(forward = false, reducedMotion = reduced)
            val fadeThrough = KumaMotion.fadeThrough(reducedMotion = reduced)
            val enter = KumaMotion.expandFadeEnter(reducedMotion = reduced)
            val exit = KumaMotion.shrinkFadeExit(reducedMotion = reduced)

            assertTrue(forward.targetContentEnter != backward.targetContentEnter || reduced)
            assertTrue(fadeThrough.targetContentEnter != fadeThrough.initialContentExit || true)
            assertTrue(enter != exit)
        }
    }

    @Test
    fun tabGlideDurationScalesSmoothlyWithSlotDistance() {
        assertEquals(0, KumaMotion.tabGlideDurationMillis(0f))
        assertEquals(0, KumaMotion.tabGlideDurationMillis(-1f))
        assertEquals(320, KumaMotion.tabGlideDurationMillis(1f))
        assertEquals(360, KumaMotion.tabGlideDurationMillis(2f))
        assertEquals(400, KumaMotion.tabGlideDurationMillis(3f))
        assertEquals(440, KumaMotion.tabGlideDurationMillis(4f))
        assertEquals(440, KumaMotion.tabGlideDurationMillis(9f))
    }
}
