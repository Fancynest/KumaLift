package com.bearbones.kumalift.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class GlassRenderTier {
    AGSL_REFRACTION_AND_BLUR,
    ANDROID_RENDEREFFECT_SATURATION,
    SCRIM_HIGHLIGHT_FALLBACK
}

internal fun buildLiquidGlassShaderSource(useSkslTypes: Boolean): String {
    val f2 = if (useSkslTypes) "vec2" else "float2"
    val h3 = if (useSkslTypes) "vec3" else "half3"
    val h4 = if (useSkslTypes) "vec4" else "half4"
    return """
        uniform shader content;
        uniform $f2 resolution;
        uniform float cornerRadius;
        uniform float refractionHeight;
        uniform float refractionAmount;
        uniform float dispersion;
        uniform float saturationBoost;
        uniform $f2 lightDir;
        uniform float specularStrength;
        uniform float isDark;
        uniform float centerZoom;

        float sdRoundedBox($f2 p, $f2 halfSize, float r) {
            $f2 b = max(halfSize - $f2(r), $f2(0.0));
            $f2 q = abs(p) - b;
            return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        }

        $h4 main($f2 fragCoord) {
            $f2 safeRes = max(resolution, $f2(2.0, 2.0));
            $f2 halfSize = safeRes * 0.5;
            $f2 centered = fragCoord - halfSize;
            float minHalf = min(halfSize.x, halfSize.y);
            float r = clamp(cornerRadius, 1.0, max(1.0, minHalf));
            float dist = sdRoundedBox(centered, halfSize, r);

            // True outward SDF gradient normal along straight edges and rounded caps
            float gx = sdRoundedBox(centered + $f2(1.0, 0.0), halfSize, r) - sdRoundedBox(centered - $f2(1.0, 0.0), halfSize, r);
            float gy = sdRoundedBox(centered + $f2(0.0, 1.0), halfSize, r) - sdRoundedBox(centered - $f2(0.0, 1.0), halfSize, r);
            $f2 grad = $f2(gx, gy);
            float gradLen = length(grad);
            $f2 normal = (gradLen > 0.0001) ? (grad / gradLen) : $f2(0.0, -1.0);

            // Smooth quartic-circular optical meniscus (crisp plateau, clean outer rim bending without space folding)
            float bevel = clamp(refractionHeight, 4.0, max(4.0, minHalf * 0.85));
            float depth = max(-dist, 0.0);
            float t = clamp(1.0 - (depth / bevel), 0.0, 1.0);
            float lensCurve = pow(t, 2.25);

            // Inward bevel refraction + gentle dome magnification (capped relative to bevel & half-size)
            float safeAmount = min(max(refractionAmount, 0.0), min(minHalf * 0.52, bevel * 1.15));
            $f2 disp = -normal * (lensCurve * safeAmount) - centered * clamp(centerZoom, 0.0, 0.30);
            float chrom = clamp(dispersion, 0.0, 0.35) * pow(t, 1.80) * 0.45;
            $f2 minBound = $f2(0.5, 0.5);
            $f2 maxBound = safeRes - $f2(0.5, 0.5);

            $f2 uvG = clamp(fragCoord + disp, minBound, maxBound);
            $f2 uvR = clamp(fragCoord + disp * (1.0 - chrom), minBound, maxBound);
            $f2 uvB = clamp(fragCoord + disp * (1.0 + chrom), minBound, maxBound);

            $h4 sampleG = content.eval(uvG);
            $h4 sampleR = content.eval(uvR);
            $h4 sampleB = content.eval(uvB);

            // Blend subtle optical dispersion onto cohesive center sample so edges stay prismatic, not neon
            float centerLuma = dot(sampleG.rgb, $h3(0.2126, 0.7152, 0.0722));
            $h3 vibrantCenter = clamp(mix($h3(centerLuma), sampleG.rgb, saturationBoost), 0.0, 1.0);
            $h3 splitRgb = $h3(sampleR.r, sampleG.g, sampleB.b);
            float splitLuma = dot(splitRgb, $h3(0.2126, 0.7152, 0.0722));
            $h3 vibrantSplit = clamp(mix($h3(splitLuma), splitRgb, mix(1.0, saturationBoost, 0.5)), 0.0, 1.0);
            $h3 vibrant = mix(vibrantCenter, vibrantSplit, 0.55 + 0.45 * pow(t, 1.6));

            // Tight optical Fresnel edge highlight + cool/warm prismatic rim glint + opposite caustic bounce
            float lLen = length(lightDir);
            $f2 lDir = (lLen > 0.0001) ? (lightDir / lLen) : $f2(-0.35, -0.94);
            float primaryRim = max(dot(normal, lDir), 0.0);
            float causticRim = max(dot(normal, -lDir), 0.0);
            float rimTight = pow(t, 6.2);
            float fineLip = smoothstep(-max(2.5, bevel * 0.16), 0.0, dist);
            float spec = ((0.14 + 0.86 * primaryRim) * rimTight + 0.38 * causticRim * pow(t, 7.0) + 0.48 * fineLip * primaryRim) * specularStrength;
            $h3 rimTint = $h3(1.0 + 0.08 * chrom, 1.0, 1.0 + 0.14 * chrom);
            $h3 lit = clamp(vibrant + $h3(spec) * rimTint, 0.0, 1.0);

            return $h4(lit, sampleG.a);
        }
    """.trimIndent()
}

expect fun currentGlassRenderTier(): GlassRenderTier

@Composable
expect fun rememberLiquidGlassLightDirection(): State<Offset>

expect fun Modifier.liquidGlassBackdropEffect(
    cornerRadius: Dp,
    saturationBoost: Float = 1.48f,
    refractionHeight: Dp = 18.dp,
    refractionAmount: Dp = 36.dp,
    dispersion: Float = 0.28f,
    specularStrength: Float = 0.22f,
    lightOffsetX: Float = -0.32f,
    lightOffsetY: Float = -0.94f,
    centerZoom: Float = 0.045f
): Modifier

expect fun Modifier.softGlassShadow(
    cornerRadius: Dp,
    shadowColor: Color,
    blurRadius: Dp,
    offsetY: Dp
): Modifier
