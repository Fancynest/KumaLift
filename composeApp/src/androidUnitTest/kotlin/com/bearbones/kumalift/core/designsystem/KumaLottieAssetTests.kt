package com.bearbones.kumalift.core.designsystem

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KumaLottieAssetTests {

    private fun resolveAssetFile(relativeAssetPath: String): File {
        val moduleRelative = File("src/androidMain/assets/$relativeAssetPath")
        if (moduleRelative.exists()) return moduleRelative
        return File("composeApp/src/androidMain/assets/$relativeAssetPath")
    }

    @Test
    fun checkmarkAssetFollowsLottieConstraintsAndNeutralPalette() {
        val discovered = assertAssetValid(KumaLottieAsset.CHECKMARK)
        assertTrue("check_fill" in discovered, "Expected check_fill KeyPath target")
        assertTrue("check_stroke" in discovered, "Expected check_stroke KeyPath target")
    }

    @Test
    fun prBurstAndStreakPawsAssetsFollowConstraintsAndTokenKeys() {
        val prTokens = assertAssetValid(KumaLottieAsset.PR_BURST)
        assertTrue("kuma_accent_fill" in prTokens, "Expected kuma_accent_fill KeyPath target in PR_BURST")
        assertTrue("kuma_accent_stroke" in prTokens, "Expected kuma_accent_stroke KeyPath target in PR_BURST")
        assertTrue(prTokens.all { it == "kuma_accent_fill" || it == "kuma_accent_stroke" }, "Unexpected token in PR_BURST: $prTokens")

        val pawTokens = assertAssetValid(KumaLottieAsset.STREAK_PAWS)
        assertTrue("kuma_accent_fill" in pawTokens, "Expected kuma_accent_fill KeyPath target in STREAK_PAWS")
        assertTrue(pawTokens.all { it == "kuma_accent_fill" }, "Unexpected token in STREAK_PAWS: $pawTokens")
    }

    @Test
    fun loadingAndRestBreathAssetsFollowConstraintsAndTokenKeys() {
        val loadingAllowed = setOf(
            "kuma_accent_fill",
            "kuma_steel_fill",
            "kuma_steel_stroke",
            "kuma_on_accent_fill",
            "kuma_on_accent_stroke",
            "kuma_canvas_fill",
            "kuma_canvas_stroke"
        )
        val loadingTokens = assertAssetValid(KumaLottieAsset.LOADING)
        assertTrue("kuma_accent_fill" in loadingTokens, "Expected kuma_accent_fill in LOADING")
        assertTrue("kuma_steel_stroke" in loadingTokens, "Expected kuma_steel_stroke in LOADING")
        assertTrue(loadingTokens.all { it in loadingAllowed }, "Unexpected token in LOADING: $loadingTokens")

        val breathTokens = assertAssetValid(KumaLottieAsset.REST_BREATH)
        assertTrue("kuma_accent_stroke" in breathTokens, "Expected kuma_accent_stroke in REST_BREATH")
        assertTrue(breathTokens.all { it == "kuma_accent_stroke" }, "Unexpected token in REST_BREATH: $breathTokens")
    }

    @Test
    fun onboardingStepAssetsFollowConstraintsAndEditorialTokens() {
        val editorialAllowed = setOf(
            "kuma_surface_fill",
            "kuma_border_stroke",
            "kuma_accent_fill",
            "kuma_accent_stroke",
            "kuma_text_fill",
            "kuma_text_stroke",
            "kuma_muted_fill"
        )
        val onboardingSpecs = listOf(
            KumaLottieAsset.ONBOARDING_LANGUAGE to setOf("kuma_surface_fill", "kuma_accent_fill", "kuma_accent_stroke", "kuma_text_stroke"),
            KumaLottieAsset.ONBOARDING_GOAL to setOf("kuma_surface_fill", "kuma_accent_fill", "kuma_accent_stroke", "kuma_text_stroke"),
            KumaLottieAsset.ONBOARDING_DAYS to setOf("kuma_surface_fill", "kuma_accent_fill", "kuma_accent_stroke", "kuma_text_fill"),
            KumaLottieAsset.ONBOARDING_LEVEL to setOf("kuma_surface_fill", "kuma_accent_fill", "kuma_accent_stroke", "kuma_text_stroke")
        )
        for ((asset, required) in onboardingSpecs) {
            val tokens = assertAssetValid(asset)
            for (req in required) {
                assertTrue(req in tokens, "Expected $req in ${asset.name}, got $tokens")
            }
            assertTrue(tokens.all { it in editorialAllowed }, "Unexpected token in ${asset.name}: $tokens")
        }
    }

    @Test
    fun tierBadgeAssetFollowsConstraintsAndTokenKeys() {
        val allowed = setOf(
            "kuma_accent_fill",
            "kuma_on_accent_fill",
            "kuma_on_accent_stroke"
        )
        val tokens = assertAssetValid(KumaLottieAsset.TIER_BADGE)
        assertTrue("kuma_accent_fill" in tokens, "Expected kuma_accent_fill in TIER_BADGE")
        assertTrue("kuma_on_accent_fill" in tokens, "Expected kuma_on_accent_fill in TIER_BADGE")
        assertTrue("kuma_on_accent_stroke" in tokens, "Expected kuma_on_accent_stroke in TIER_BADGE")
        assertTrue(tokens.all { it in allowed }, "Unexpected token in TIER_BADGE: $tokens")
    }

    @Test
    fun editorialExtraAssetsFollowConstraintsAndTokenKeys() {
        val editorialAllowed = setOf(
            "kuma_surface_fill",
            "kuma_border_stroke",
            "kuma_accent_fill",
            "kuma_accent_stroke",
            "kuma_text_fill",
            "kuma_text_stroke",
            "kuma_muted_fill"
        )
        val extras = listOf(
            KumaLottieAsset.WORKOUT_COMPLETE to setOf("kuma_surface_fill", "kuma_accent_stroke", "kuma_text_stroke"),
            KumaLottieAsset.AI_THINKING to setOf("kuma_surface_fill", "kuma_accent_stroke", "kuma_accent_fill"),
            KumaLottieAsset.AI_HERO to setOf("kuma_surface_fill", "kuma_accent_stroke", "kuma_accent_fill"),
            KumaLottieAsset.PHOTOS_EMPTY to setOf("kuma_surface_fill", "kuma_accent_fill", "kuma_text_stroke"),
            KumaLottieAsset.SYNC_DONE to setOf("kuma_surface_fill", "kuma_accent_stroke", "kuma_text_stroke")
        )
        for ((asset, required) in extras) {
            val tokens = assertAssetValid(asset)
            for (req in required) {
                assertTrue(req in tokens, "Expected $req in ${asset.name}, got $tokens")
            }
            assertTrue(tokens.all { it in editorialAllowed }, "Unexpected token in ${asset.name}: $tokens")
        }
    }

    private fun assertAssetValid(asset: KumaLottieAsset): Set<String> {
        val file = resolveAssetFile(asset.assetPath)
        assertTrue(file.exists(), "Missing Lottie asset at ${file.absolutePath}")
        val root = Json.parseToJsonElement(file.readText()).jsonObject
        return validateLottieJson(root, assetName = asset.assetPath)
    }

    private fun validateLottieJson(root: JsonObject, assetName: String): Set<String> {
        assertEquals(60, root["fr"]?.jsonPrimitive?.int, "$assetName must target 60fps")
        val ip = root["ip"]?.jsonPrimitive?.int ?: 0
        val op = root["op"]?.jsonPrimitive?.int ?: 0
        assertTrue(op > ip, "$assetName must have op ($op) > ip ($ip)")
        assertTrue(root["assets"]?.jsonArray?.isEmpty() == true, "$assetName must not bundle bitmap/external assets")

        val layers = root["layers"]?.jsonArray.orEmpty()
        assertTrue(layers.isNotEmpty(), "$assetName must contain at least one layer")

        val paintNames = mutableSetOf<String>()
        fun walk(node: JsonElement) {
            when (node) {
                is JsonArray -> node.forEach(::walk)
                is JsonObject -> {
                    assertTrue("masksProperties" !in node, "$assetName must not use masks")
                    assertTrue("tt" !in node, "$assetName must not use track mattes")
                    assertTrue("ef" !in node, "$assetName must not use effects")
                    val expr = node["x"]
                    assertTrue(
                        expr == null || !(expr is JsonPrimitive && expr.isString),
                        "$assetName must not use expressions"
                    )

                    val ty = node["ty"]?.jsonPrimitive?.content
                    if (ty != null && node["ty"]?.jsonPrimitive?.isString == true) {
                        val keys = node.keys.toList()
                        val tyIdx = keys.indexOf("ty")
                        val nmIdx = keys.indexOf("nm")
                        assertTrue(
                            tyIdx == 0 || (tyIdx == 1 && keys[0] == "d"),
                            "$assetName content item ($ty) must place 'ty' before other keys for lottie-android ContentModelParser; keys=$keys"
                        )
                        if (nmIdx >= 0) {
                            assertTrue(
                                tyIdx < nmIdx,
                                "$assetName content item ($ty) must place 'ty' before 'nm'"
                            )
                        }
                    }
                    if ("shapes" in node && ty != null) {
                        assertTrue(ty == "4", "$assetName layer has unsupported ty=$ty (only shape layers ty=4 allowed)")
                    }
                    assertTrue(ty != "rp", "$assetName must not use repeaters")

                    if (ty == "fl" || ty == "st") {
                        val name = node["nm"]?.jsonPrimitive?.content.orEmpty()
                        assertTrue(name.isNotBlank(), "$assetName fill/stroke missing nm for KeyPath targeting")
                        paintNames += name

                        val colorProp = node["c"]?.jsonObject
                        assertEquals(0, colorProp?.get("a")?.jsonPrimitive?.int, "$assetName paint '$name' color must be static")
                        val rgba = colorProp?.get("k")?.jsonArray.orEmpty().map { it.jsonPrimitive.double }
                        assertEquals(4, rgba.size, "$assetName paint '$name' color must be RGBA")
                        listOf(0.5, 0.5, 0.5, 1.0).forEachIndexed { idx, expected ->
                            assertTrue(
                                abs(rgba[idx] - expected) < 1e-3,
                                "$assetName paint '$name' color[$idx]=${rgba[idx]} must be neutral placeholder $expected"
                            )
                        }
                    }

                    node.values.forEach(::walk)
                }
                else -> Unit
            }
        }
        walk(root)
        return paintNames
    }
}
