package com.scope.app.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scope.app.ui.theme.ScopeColors
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Native Jetpack Compose port of OpenBlast's iOS 26 Liquid Glass Blueprint.
 *
 * Implements the 4 core optical physics secrets:
 * 1. Circular Meniscus Equation: g(h) = 1 - sqrt(1 - h^2) computed per-pixel in AGSL (API 33+)
 *    and geometrically across the bevel for API 26-32 fallback.
 * 2. 1:1 Pixel-Matched Geometry via Compose drawWithCache (equivalent to ResizeObserver).
 * 3. Crisp translucent glass volume (color-mix dark material @ 52% + top sheen gradient, never muddy).
 * 4. 4-Layer Specular Rim:
 *    - Top-left bright specular lip (#ffffff99)
 *    - Bottom-right secondary bounce rim (#ffffff4d)
 *    - Hairline dark outer meniscus (#00000033)
 *    - Inner volume glow (#ffffff14)
 *    + optional subtle RGB chromatic dispersion edge (OpenBlast [1.0, 0.93, 0.86] prism glint).
 */
private const val LIQUID_MENISCUS_AGSL = """
uniform float2 uSize;
uniform float uRadius;
uniform float uBevel;
uniform float uChromatic;
uniform float4 uTint;

float sdRoundRect(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - (halfSize - float2(r));
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float r = clamp(uRadius, 0.0, min(halfSize.x, halfSize.y));
    float b = max(1.0, min(uBevel, min(halfSize.x, halfSize.y)));

    float2 p = fragCoord - halfSize;
    float distFromEdge = -sdRoundRect(p, halfSize, r);
    if (distFromEdge < 0.0) {
        return half4(0.0);
    }

    // Normal approximation from rounded rect SDF
    float2 q = abs(p) - (halfSize - float2(r));
    float2 n = float2(0.0);
    if (q.x > 0.0 && q.y > 0.0) {
        n = normalize(q) * sign(p);
    } else if (q.x > q.y) {
        n = float2(sign(p.x), 0.0);
    } else {
        n = float2(0.0, sign(p.y));
    }

    // Secret #1: True Circular Meniscus Equation g = 1 - sqrt(1 - h^2)
    float h = clamp(1.0 - distFromEdge / b, 0.0, 1.0);
    float g = 1.0 - sqrt(max(0.0, 1.0 - h * h));

    // Directional top-left key light + bottom-right secondary bounce
    float2 lightDir = normalize(float2(-0.72, -0.69));
    float ndotl = dot(n, lightDir);
    float topLeftSpec = pow(max(0.0, ndotl), 1.6) * g;
    float botRightSpec = pow(max(0.0, -ndotl), 2.1) * g * 0.52;

    // Subtle top volume sheen (linear-gradient(#ffffff1a, #0000 45%))
    float v = clamp(fragCoord.y / max(1.0, uSize.y), 0.0, 1.0);
    float topWash = max(0.0, 1.0 - v / 0.45) * 0.11;

    // Inner glass thickness glow
    float innerGlow = pow(g, 1.8) * 0.095;

    // Crisp rim highlight very close to border
    float edgeLip = smoothstep(2.2, 0.0, distFromEdge);
    float lipAlpha = edgeLip * (0.38 * max(0.0, ndotl) + 0.18 * max(0.0, -ndotl) + 0.07);

    // Optional ultra-subtle RGB chromatic prism glint along curved bevel
    float prismR = 0.0;
    float prismG = 0.0;
    float prismB = 0.0;
    if (uChromatic > 0.5) {
        float prismBand = smoothstep(0.0, 0.25, h) * smoothstep(1.0, 0.65, h);
        float side = smoothstep(0.25, 0.9, abs(n.x)) * (1.0 - 0.35 * abs(n.y));
        float amt = prismBand * side * 0.18;
        prismR = amt * max(0.0, -n.x + 0.2);
        prismG = amt * 0.55;
        prismB = amt * max(0.0, n.x + 0.2);
    }

    float3 baseCol = uTint.rgb;
    float baseA = uTint.a;
    float3 lightCol = float3(1.0) * (topLeftSpec * 0.28 + botRightSpec * 0.22 + topWash + innerGlow + lipAlpha)
                    + float3(prismR * 1.0, prismG * 0.93, prismB * 1.0);

    float outA = clamp(baseA + topLeftSpec * 0.16 + botRightSpec * 0.10 + topWash * 0.7 + lipAlpha * 0.95 + (prismR + prismG + prismB) * 0.45, 0.0, 1.0);
    float3 outRgb = baseCol * baseA + lightCol;
    return half4(outRgb, outA);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidShader(): RuntimeShader? {
    return try {
        RuntimeShader(LIQUID_MENISCUS_AGSL)
    } catch (_: Throwable) {
        null
    }
}

/**
 * Pure Kotlin circular meniscus falloff: g = 1 - sqrt(1 - h^2)
 */
fun circularMeniscus(distFromEdgePx: Float, bevelPx: Float): Float {
    val h = (1f - distFromEdgePx / bevelPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
    return 1f - sqrt((1f - h * h).coerceAtLeast(0f))
}

/**
 * Applies the complete OpenBlast iOS 26 Liquid Glass material to any Compose container.
 * Uses a real AGSL RuntimeShader for pixel-exact circular meniscus optics on Android 13+,
 * paired with our 4-layer specular rim & shadow across all Android versions (API 26–35).
 */
fun Modifier.liquidGlass(
    cornerRadius: Dp = 24.dp,
    bevel: Dp = 22.dp,
    tintColor: Color = ScopeColors.GlassMaterialBg,
    accentColor: Color? = null,
    chromatic: Boolean = false,
    elevation: Dp = 14.dp,
    rimAlphaScale: Float = 1f
): Modifier = composed {
    val shape = RoundedCornerShape(cornerRadius)
    val agslShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) createLiquidShader() else null
    }

    this
        .then(
            if (elevation > 0.dp) {
                Modifier.shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = ScopeColors.GlassShadow,
                    spotColor = (accentColor ?: Color.Black).copy(alpha = 0.42f),
                    clip = false
                )
            } else Modifier
        )
        .drawWithCache {
            val w = size.width
            val h = size.height
            val rPx = min(cornerRadius.toPx(), min(w / 2f, h / 2f))
            val bevelPx = min(bevel.toPx(), min(w / 2f, h / 2f)).coerceAtLeast(1f)
            val cr = CornerRadius(rPx, rPx)
            val clipRounded = Path().apply {
                addRoundRect(RoundRect(0f, 0f, w, h, cr))
            }

            // Prepare 1:1 pixel-matched AGSL meniscus shader brush when supported (API 33+)
            val shaderBrush = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null) {
                try {
                    agslShader.setFloatUniform("uSize", w, h)
                    agslShader.setFloatUniform("uRadius", rPx)
                    agslShader.setFloatUniform("uBevel", bevelPx)
                    agslShader.setFloatUniform("uChromatic", if (chromatic) 1f else 0f)
                    agslShader.setFloatUniform("uTint", tintColor.red, tintColor.green, tintColor.blue, tintColor.alpha)
                    ShaderBrush(agslShader)
                } catch (_: Throwable) {
                    null
                }
            } else null

            val fallbackTopWash = Brush.verticalGradient(
                0f to ScopeColors.GlassTopWash.copy(alpha = 0.14f * rimAlphaScale),
                0.45f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.08f)
            )

            // 4-Layer Specular Rim brushes (Dark Mode blueprint)
            val primaryRimBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.60f * rimAlphaScale), // Top-left bright specular lip (#fff9)
                    Color.White.copy(alpha = 0.10f * rimAlphaScale),
                    Color.White.copy(alpha = 0.05f * rimAlphaScale),
                    Color.White.copy(alpha = 0.30f * rimAlphaScale)  // Bottom-right secondary bounce (#ffffff4d)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )

            val prismRimBrush = if (chromatic) {
                Brush.linearGradient(
                    colors = listOf(
                        ScopeColors.GlassPrismRose.copy(alpha = 0.35f * rimAlphaScale),
                        Color.Transparent,
                        ScopeColors.GlassPrismMint.copy(alpha = 0.25f * rimAlphaScale),
                        ScopeColors.GlassPrismBlue.copy(alpha = 0.35f * rimAlphaScale)
                    ),
                    start = Offset(w, 0f),
                    end = Offset(0f, h)
                )
            } else null

            val accentWashBrush = accentColor?.let { ac ->
                Brush.radialGradient(
                    colors = listOf(ac.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.12f),
                    radius = min(w, h) * 1.4f
                )
            }

            val topEdgeHighlight = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.52f * rimAlphaScale),
                    Color.White.copy(alpha = 0.22f * rimAlphaScale),
                    Color.Transparent
                ),
                startX = rPx * 0.4f,
                endX = w - rPx * 0.4f
            )

            onDrawBehind {
                clipPath(clipRounded) {
                    if (shaderBrush != null) {
                        drawRect(brush = shaderBrush)
                    } else {
                        // Crisp translucent fallback (API 26–32)
                        drawRect(color = tintColor)
                        drawRect(brush = fallbackTopWash)
                        // Subtle inner thickness meniscus glow using circular profile
                        val bands = 4
                        for (i in 0 until bands) {
                            val dist = (i.toFloat() / bands) * (bevelPx * 0.65f)
                            val g = circularMeniscus(dist, bevelPx)
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.045f * g * rimAlphaScale),
                                topLeft = Offset(dist, dist),
                                size = Size((w - dist * 2f).coerceAtLeast(0f), (h - dist * 2f).coerceAtLeast(0f)),
                                cornerRadius = CornerRadius((rPx - dist).coerceAtLeast(0f)),
                                style = Stroke(width = 2.5f)
                            )
                        }
                    }

                    // Subject / theme accent caustic glow inside glass
                    accentWashBrush?.let { drawRect(brush = it) }

                    // Top meniscus specular streak (wet glass tube effect)
                    drawLine(
                        brush = topEdgeHighlight,
                        start = Offset(rPx * 0.35f, 1.2.dp.toPx()),
                        end = Offset(w - rPx * 0.35f, 1.2.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )

                    // Optional chromatic RGB prism glint
                    prismRimBrush?.let {
                        drawRoundRect(
                            brush = it,
                            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                            size = Size((w - 2.dp.toPx()).coerceAtLeast(0f), (h - 2.dp.toPx()).coerceAtLeast(0f)),
                            cornerRadius = CornerRadius((rPx - 1.dp.toPx()).coerceAtLeast(0f)),
                            style = Stroke(width = 1.3.dp.toPx())
                        )
                    }
                }

                // Hairline dark outer meniscus (inset 0 0 0 0.5px #00000033)
                drawRoundRect(
                    color = ScopeColors.GlassRimOuterHairline,
                    topLeft = Offset(0f, 0f),
                    size = Size(w, h),
                    cornerRadius = cr,
                    style = Stroke(width = 0.6.dp.toPx())
                )

                // Main 4-layer specular rim (top-left bright lip + bottom-right bounce)
                drawRoundRect(
                    brush = primaryRimBrush,
                    topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
                    size = Size((w - 1.dp.toPx()).coerceAtLeast(0f), (h - 1.dp.toPx()).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius((rPx - 0.5.dp.toPx()).coerceAtLeast(0f)),
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }
        }
}

/**
 * Rich, smoothly drifting obsidian mesh backdrop so every Liquid Glass panel, dock,
 * and card has subtle luminous color gradients behind it to catch and refract.
 */
@Composable
fun LiquidGlassAmbientBackdrop(
    modifier: Modifier = Modifier,
    dimmed: Boolean = false
) {
    val inf = rememberInfiniteTransition(label = "glassBackdrop")
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "drift"
    )
    val alphaScale = if (dimmed) 0.25f else 1f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val d = size.maxDimension

        // Obsidian deep base
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF040712), Color(0xFF020409), Color(0xFF050612))
            )
        )

        // Primary Indigo-Sapphire orb (top-left)
        val c1 = Offset(w * (0.12f + drift * 0.08f), h * (0.09f + drift * 0.05f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF4338CA).copy(alpha = 0.34f * alphaScale), Color(0xFF1E1B4B).copy(alpha = 0.14f * alphaScale), Color.Transparent),
                center = c1,
                radius = d * 0.58f
            ),
            center = c1,
            radius = d * 0.58f
        )

        // Vivid Violet-Amethyst orb (bottom-right)
        val c2 = Offset(w * (0.90f - drift * 0.07f), h * (0.86f - drift * 0.06f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF7E22CE).copy(alpha = 0.28f * alphaScale), Color(0xFF3B0764).copy(alpha = 0.10f * alphaScale), Color.Transparent),
                center = c2,
                radius = d * 0.54f
            ),
            center = c2,
            radius = d * 0.54f
        )

        // Crisp Cyan-Teal optical accent (mid-right) so floating glass catches cool highlights
        val c3 = Offset(w * (0.86f - drift * 0.04f), h * (0.34f + drift * 0.08f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0284C7).copy(alpha = 0.24f * alphaScale), Color.Transparent),
                center = c3,
                radius = d * 0.40f
            ),
            center = c3,
            radius = d * 0.40f
        )

        // Soft Emerald hint near bottom-left to light up the floating dock
        val c4 = Offset(w * (0.16f + drift * 0.05f), h * (0.76f + drift * 0.04f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0D9488).copy(alpha = 0.18f * alphaScale), Color.Transparent),
                center = c4,
                radius = d * 0.36f
            ),
            center = c4,
            radius = d * 0.36f
        )
    }
}
