package com.soundwave.mobile.ui

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.soundwave.mobile.data.Track
import com.soundwave.mobile.viewmodel.TvTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Custom SF-style solid rounded vector icons matching the SoundWave dock reference:
 * - Home: solid rounded pentagon house (no door cutout, no chimney)
 * - Browse/Explore: 4 solid rounded squares in a tight 2×2 grid
 * - Radio: center dot + 3 symmetric curved broadcast wave arcs on each side
 * - Library: stacked album card with 2 centered receding bars above
 * - Search: crisp bold ring + rounded 45° handle
 */
private object DockIcons {
    val Home: ImageVector by lazy {
        ImageVector.Builder(
            name = "DockHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.White)) {
                // Apex (rounded peak) -> right roof slope -> right rounded eave -> straight wall -> rounded bottom-right -> base -> rounded bottom-left -> left wall -> left rounded eave
                moveTo(10.65f, 3.65f)
                quadTo(12f, 2.55f, 13.35f, 3.65f)
                lineTo(19.15f, 8.45f)
                quadTo(20.15f, 9.28f, 20.15f, 10.60f)
                lineTo(20.15f, 18.60f)
                quadTo(20.15f, 20.85f, 17.90f, 20.85f)
                lineTo(6.10f, 20.85f)
                quadTo(3.85f, 20.85f, 3.85f, 18.60f)
                lineTo(3.85f, 10.60f)
                quadTo(3.85f, 9.28f, 4.85f, 8.45f)
                close()
            }
        }.build()
    }

    val Explore: ImageVector by lazy {
        ImageVector.Builder(
            name = "DockExplore",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            fun addRoundedRect(left: Float, top: Float, size: Float, r: Float) {
                val right = left + size
                val bottom = top + size
                path(fill = SolidColor(Color.White)) {
                    moveTo(left + r, top)
                    lineTo(right - r, top)
                    quadTo(right, top, right, top + r)
                    lineTo(right, bottom - r)
                    quadTo(right, bottom, right - r, bottom)
                    lineTo(left + r, bottom)
                    quadTo(left, bottom, left, bottom - r)
                    lineTo(left, top + r)
                    quadTo(left, top, left + r, top)
                    close()
                }
            }
            val start = 2.8f
            val tile = 7.9f
            val gap = 2.6f
            val radius = 1.95f
            addRoundedRect(start, start, tile, radius)
            addRoundedRect(start + tile + gap, start, tile, radius)
            addRoundedRect(start, start + tile + gap, tile, radius)
            addRoundedRect(start + tile + gap, start + tile + gap, tile, radius)
        }.build()
    }

    val Radio: ImageVector by lazy {
        ImageVector.Builder(
            name = "DockRadio",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            val cx = 12f
            val cy = 12f
            val dotR = 1.65f
            // Center broadcast dot
            path(fill = SolidColor(Color.White)) {
                moveTo(cx + dotR, cy)
                arcTo(dotR, dotR, 0f, isMoreThanHalf = false, isPositiveArc = true, cx - dotR, cy)
                arcTo(dotR, dotR, 0f, isMoreThanHalf = false, isPositiveArc = true, cx + dotR, cy)
                close()
            }
            // Symmetric curved arcs: inner, middle, outer
            val waves = listOf(
                4.45f to 37.0,
                7.30f to 40.5,
                10.15f to 43.0,
            )
            for ((r, halfDeg) in waves) {
                val rad = Math.toRadians(halfDeg)
                val dx = (r * cos(rad)).toFloat()
                val dy = (r * sin(rad)).toFloat()
                path(
                    stroke = SolidColor(Color.White),
                    strokeLineWidth = 1.65f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    // Right arc: top-right to bottom-right
                    moveTo(cx + dx, cy - dy)
                    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx + dx, cy + dy)
                    // Left arc: bottom-left to top-left
                    moveTo(cx - dx, cy + dy)
                    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx - dx, cy - dy)
                }
            }
        }.build()
    }

    val Library: ImageVector by lazy {
        ImageVector.Builder(
            name = "DockLibrary",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            fun addRoundedBox(left: Float, top: Float, right: Float, bottom: Float, r: Float) {
                path(fill = SolidColor(Color.White)) {
                    moveTo(left + r, top)
                    lineTo(right - r, top)
                    quadTo(right, top, right, top + r)
                    lineTo(right, bottom - r)
                    quadTo(right, bottom, right - r, bottom)
                    lineTo(left + r, bottom)
                    quadTo(left, bottom, left, bottom - r)
                    lineTo(left, top + r)
                    quadTo(left, top, left + r, top)
                    close()
                }
            }
            // Top thin bar (furthest sleeve)
            addRoundedBox(left = 8.4f, top = 2.6f, right = 15.6f, bottom = 4.0f, r = 0.7f)
            // Middle bar (second sleeve)
            addRoundedBox(left = 6.5f, top = 5.3f, right = 17.5f, bottom = 6.9f, r = 0.8f)
            // Front solid rounded album card
            addRoundedBox(left = 4.6f, top = 8.2f, right = 19.4f, bottom = 21.0f, r = 2.35f)
        }.build()
    }

    val Search: ImageVector by lazy {
        ImageVector.Builder(
            name = "DockSearch",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            val cx = 10.55f
            val cy = 10.55f
            val r = 6.35f
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(cx + r, cy)
                arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx - r, cy)
                arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx + r, cy)
                close()
                moveTo(15.25f, 15.25f)
                lineTo(20.65f, 20.65f)
            }
        }.build()
    }
}

/**
 * Primary 3 spacious tabs inside the left Liquid Glass capsule (Radio merged into Explore!):
 * Home · Explore · Library  +  detached circular Search button
 */
data class GlassDockTab(
    val tab: TvTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

val PrimaryGlassTabs = listOf(
    GlassDockTab(TvTab.LISTEN_NOW, "Home", DockIcons.Home, DockIcons.Home),
    GlassDockTab(TvTab.BROWSE, "Explore", DockIcons.Explore, DockIcons.Explore),
    GlassDockTab(TvTab.LIBRARY, "Library", DockIcons.Library, DockIcons.Library),
)

private val DockActiveCoralRed = Color(0xFFFF453A)
private val DockInactiveMutedGrey = Color.White.copy(alpha = 0.62f)
private val DockSmokedGlassColor = Color(0xFF202022)

/**
 * True Optical Backdrop Chromatic Dispersion Shader (Android 13+ / API 33+):
 * - Samples the ACTUAL live dock content/artwork directly underneath the lifted pill
 * - Emits ONLY the subtle RGB chromatic fringe difference strictly inside the outer ~18% curved rim
 *   (NEVER draws an un-smoked bright copy of background cards over the dock!)
 * - Center ~82% stays completely clear & sharp; fades cleanly to 0 at rest.
 */
private const val BACKDROP_DISPERSION_AGSL = """
    uniform shader content;
    uniform float2 uLensCenter;
    uniform float2 uLensHalfSize;
    uniform float uLensRadius;
    uniform float uDispPx;
    uniform float uChroma;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    float2 sdNormal(float2 p, float2 b, float r) {
        float eps = 1.0;
        float dx = sdRoundedBox(p + float2(eps, 0.0), b, r) - sdRoundedBox(p - float2(eps, 0.0), b, r);
        float dy = sdRoundedBox(p + float2(0.0, eps), b, r) - sdRoundedBox(p - float2(0.0, eps), b, r);
        float len = max(length(float2(dx, dy)), 0.0001);
        return float2(dx, dy) / len;
    }

    half4 main(float2 fragCoord) {
        float2 p = fragCoord - uLensCenter;
        float d = sdRoundedBox(p, uLensHalfSize, uLensRadius);
        float alpha = 1.0 - smoothstep(-0.9, 0.9, d);
        if (alpha <= 0.002 || uChroma <= 0.005) {
            return half4(0.0);
        }

        // Strict outer 16%–22% thick curved meniscus band (center stays crisp & crystal-clear!)
        float rimWidth = max(uLensHalfSize.y * 0.42, 12.0);
        float rimMask = pow(clamp(1.0 - (-d / rimWidth), 0.0, 1.0), 1.85);
        if (rimMask <= 0.004) {
            return half4(0.0);
        }

        float2 n = sdNormal(p, uLensHalfSize, uLensRadius);
        float disp = uDispPx * rimMask;
        float2 shift = float2(-disp * 0.60, 0.0) + n * (disp * 0.65);

        half4 sR = content.eval(fragCoord + shift);
        half4 sG = content.eval(fragCoord);
        half4 sB = content.eval(fragCoord - shift);

        // Emit optical chromatic fringe tint strictly along curved thick glass walls
        half3 diff = abs(half3(sR.r, sG.g, sB.b) - sG.rgb);
        float energy = clamp(max(diff.r, max(diff.g, diff.b)) * 3.6, 0.0, 1.0);
        float outA = rimMask * uChroma * (0.20 + energy * 0.52) * alpha;
        half3 prism = half3(sR.r, sG.g, sB.b);
        return half4(prism * outA, outA);
    }
"""

/**
 * Refined iOS 27 Optical Liquid Glass Lens Shader (Android 13+ / API 33+):
 * - NO solid orange/blue painted border stroke!
 * - True edge-only RGB channel separation on coral-red icons crossing the outer ~18% rim
 * - Crisp angled white specular sheen (0.45 top-left -> 0f center) shifting with pill offset
 * - Razor-thin ~0.75dp crisp white specular rim + proper premultiplied SRC_OVER translucency
 */
private const val LIQUID_LENS_AGSL = """
    uniform shader content;
    uniform float2 uLensCenter;
    uniform float2 uLensHalfSize;
    uniform float uLensRadius;
    uniform float uInflate;
    uniform float uChroma;
    uniform float uDispPx;
    uniform float uSheenShift;
    uniform float uMagnify;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    float2 sdNormal(float2 p, float2 b, float r) {
        float eps = 1.0;
        float dx = sdRoundedBox(p + float2(eps, 0.0), b, r) - sdRoundedBox(p - float2(eps, 0.0), b, r);
        float dy = sdRoundedBox(p + float2(0.0, eps), b, r) - sdRoundedBox(p - float2(0.0, eps), b, r);
        float len = max(length(float2(dx, dy)), 0.0001);
        return float2(dx, dy) / len;
    }

    half4 main(float2 fragCoord) {
        float2 p = fragCoord - uLensCenter;
        float d = sdRoundedBox(p, uLensHalfSize, uLensRadius);

        // Crisp anti-aliased pill mask
        float alpha = 1.0 - smoothstep(-0.9, 0.9, d);
        if (alpha <= 0.002) {
            return half4(0.0);
        }

        // Strict outer ~18% curved edge band for optical chromatic splitting (center 82% stays crystal-sharp!)
        float rimWidth = max(uLensHalfSize.y * 0.36, 10.0);
        float rimMask = pow(clamp(1.0 - (-d / rimWidth), 0.0, 1.0), 1.85);
        float2 n = sdNormal(p, uLensHalfSize, uLensRadius);

        // Very gentle optical lensing (1.04f max) keeping dual-layer clipping cleanly aligned
        float2 magP = p / mix(1.0, uMagnify, uInflate);
        float2 baseUv = uLensCenter + magP - n * (rimMask * uInflate * 1.4);

        // Velocity-scaled optical RGB separation strictly near outer curved rim (0px at rest!)
        float disp = uDispPx * rimMask;
        float2 shift = float2(-disp * 0.65, 0.0) + n * (disp * 0.55);
        half4 sR = content.eval(baseUv + shift);
        half4 sG = content.eval(baseUv);
        half4 sB = content.eval(baseUv - shift);

        half3 iconRgb = half3(sR.r, sG.g, sB.b);
        float iconA = max(max(sR.a, sG.a), sB.a);

        // Resting = airy subtle cool frost capsule matching reference bottom photo
        // Lifted = crystal-clear optical thick-glass lens matching reference top photo
        half3 glassPremul = mix(half3(0.075, 0.085, 0.105), half3(0.08, 0.085, 0.095), uInflate);
        float glassA = mix(0.20, 0.12, uInflate);

        // Crisp angled white specular sheen (top-left -> fades softly across center)
        float2 localN = (p + float2(uSheenShift, 0.0)) / max(uLensHalfSize, float2(1.0));
        float sheenCoord = clamp(1.0 - ((localN.x + 1.0) * 0.45 + (localN.y + 1.0) * 0.55), 0.0, 1.0);
        float sheenA = pow(sheenCoord, 2.2) * 0.34 * uInflate;
        half3 sheenPremul = half3(sheenA);

        // Crisp bright white Fresnel meniscus rim (subtle at rest, thick polished glass edge when lifted!)
        float rimLine = 1.0 - smoothstep(0.0, mix(1.4, 2.1, uInflate), abs(d + 0.85));
        float topBotLight = smoothstep(0.10, 0.96, abs(n.y)) * 0.65 + 0.35;
        float rimAlpha = rimLine * mix(0.16, 0.68 * topBotLight, uInflate);
        half3 rimPremul = half3(rimAlpha);

        // Delicate chromatic glint inside the curved left/right meniscus wall when lifted
        float endGlint = (1.0 - smoothstep(0.0, 3.6, abs(d + 2.0))) * uInflate * uChroma * smoothstep(0.35, 0.95, abs(n.x));
        half3 warmEdge = half3(1.0, 0.62, 0.28);
        half3 coolEdge = half3(0.32, 0.80, 1.0);
        half3 meniscusRgb = mix(warmEdge, coolEdge, smoothstep(-0.6, 0.6, n.x)) * (endGlint * 0.26);

        half3 shellRgb = glassPremul + sheenPremul + rimPremul + meniscusRgb;
        float shellA = clamp(glassA + sheenA + rimAlpha + endGlint * 0.22, 0.0, 1.0);

        // Proper premultiplied SRC_OVER: crisp coral-red icon over clear translucent glass shell
        float iconSrcA = clamp(iconA, 0.0, 1.0);
        half3 finalRgb = iconRgb + shellRgb * (1.0 - iconSrcA);
        float finalA = iconSrcA + shellA * (1.0 - iconSrcA);

        return half4(finalRgb * alpha, finalA * alpha);
    }
"""

/**
 * Authentic iOS 27 / OriginOS 7 Content-Driven Liquid Glass Shader (Android 13+ / API 33+):
 * - ZERO fake flat white dome glare or milky chrome washes!
 * - Ultra-clear see-through optical center so text & artwork underneath stay crisply legible
 * - True edge refraction & internal reflection sampling the ACTUAL content directly beneath the dock:
 *   • Over pure black -> sleek dark stealth glass (no artificial white haze)
 *   • Over colorful cards / white text -> real colors & text bend, mirror, and shimmer inside the curved glass walls!
 */
private const val CHROME_GLASS_AGSL = """
    uniform shader content;
    uniform float2 uSize;
    uniform float uCornerRadius;
    uniform float uBezelWidth;
    uniform float uTintAlpha;
    uniform float uRefractStrength;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    float2 sdNormal(float2 p, float2 b, float r) {
        float eps = 1.0;
        float dx = sdRoundedBox(p + float2(eps, 0.0), b, r) - sdRoundedBox(p - float2(eps, 0.0), b, r);
        float dy = sdRoundedBox(p + float2(0.0, eps), b, r) - sdRoundedBox(p - float2(0.0, eps), b, r);
        float len = max(length(float2(dx, dy)), 0.0001);
        return float2(dx, dy) / len;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = uSize * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
        float d = sdRoundedBox(p, halfSize, r);

        float aaMask = 1.0 - smoothstep(-1.0, 0.8, d);
        if (aaMask <= 0.002) {
            return half4(0.0);
        }

        // Depth inside the curved glass rim (1.0 at exact edge, 0.0 in flat see-through center)
        float bezel = 1.0 - smoothstep(0.0, max(uBezelWidth, 1.0), -d);
        float curve = bezel * bezel;
        float2 n = sdNormal(p, halfSize, r);

        // 1. Primary optical lens refraction bending the content directly underneath tightly along the curved rim
        float2 uv = fragCoord - n * (curve * uRefractStrength);
        // Subtle prismatic RGB dispersion right at the outermost glass curvature (colored by underlying pixels!)
        float edgeDisp = curve * curve * 2.2;
        half4 sR = content.eval(clamp(uv + n * edgeDisp, float2(0.0), uSize));
        half4 sG = content.eval(clamp(uv, float2(0.0), uSize));
        half4 sB = content.eval(clamp(uv - n * edgeDisp, float2(0.0), uSize));
        half3 glassRgb = half3(sR.r, sG.g, sB.b);

        // 2. Internal edge reflection mirroring the ACTUAL text / colors right below/beside the glass wall!
        float2 reflectUv = fragCoord + n * (bezel * 14.0);
        half3 reflectedContent = content.eval(clamp(reflectUv, float2(0.0), uSize)).rgb;
        float reflectMask = pow(bezel, 1.95) * 0.64;
        glassRgb = mix(glassRgb, reflectedContent * 1.18, reflectMask);

        // Ultra-clear lightly tinted glass (matches reference Photos dock — flowers & text clearly visible!)
        glassRgb = mix(glassRgb, half3(0.10, 0.105, 0.12), uTintAlpha);

        // 3. Content-lit refractive edge catch (glows with real colors beneath!)
        float outerLip = 1.0 - smoothstep(0.0, 1.8, abs(d + 0.9));
        float luma = dot(reflectedContent, half3(0.299, 0.587, 0.114));
        half3 edgeCaustic = (reflectedContent * 1.50 + half3(0.08, 0.08, 0.09)) * outerLip * (0.42 + luma * 0.72);
        glassRgb += edgeCaustic;

        return half4(glassRgb * aaMask, aaMask);
    }
"""

/**
 * See-through Liquid Glass Chrome pill surface:
 * - Android 13+ (API 33+): Real AGSL 3D curved chrome bevel refraction over lightly blurred live backdrop!
 * - Android 12 (API 31–32): Light live RenderEffect blur + chrome specular gradient rim.
 * - Android 8–11: Clean translucent chrome glass fallback.
 */
@Composable
fun LiquidGlassPill(
    backdropLayer: GraphicsLayer?,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier,
    backdropOriginY: Float = 0f,
    isPreBlurred: Boolean = false,
    blurRadius: Dp = 6.5.dp,
    tintAlpha: Float = 0.10f,
    bezelWidth: Dp = 12.dp,
    refractStrength: Float = 13f,
    elevation: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    var rootOffset by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(Size.Zero) }
    val supportsAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && backdropLayer != null
    val supportsLiveBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropLayer != null

    val chromeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(CHROME_GLASS_AGSL)
        } else null
    }

    val blurEffect = remember(blurRadius, density, isPreBlurred) {
        if (!isPreBlurred && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val radiusPx = with(density) { blurRadius.toPx() }.coerceAtLeast(1f)
            val satMatrix = ColorMatrix().apply { setSaturation(1.65f) }
            val satEff = AndroidRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(satMatrix))
            val blurEff = AndroidRenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            AndroidRenderEffect.createChainEffect(blurEff, satEff)
        } else null
    }

    // Cache Compose RenderEffect so scrolling NEVER reallocates RuntimeShaderEffect per frame!
    val cornerPx = if (shape == CircleShape) {
        minOf(boxSize.width, boxSize.height) * 0.5f
    } else {
        with(density) { 20.dp.toPx() }
    }
    val bezelPx = with(density) { bezelWidth.toPx() }
    val cachedChromeEffect = remember(
        supportsAgsl, chromeShader, blurEffect, isPreBlurred,
        boxSize.width.roundToInt(), boxSize.height.roundToInt(),
        cornerPx.roundToInt(), bezelPx.roundToInt(), tintAlpha, refractStrength,
    ) {
        if (supportsAgsl && chromeShader != null && boxSize.width > 1f && boxSize.height > 1f) {
            chromeShader.setFloatUniform("uSize", boxSize.width, boxSize.height)
            chromeShader.setFloatUniform("uCornerRadius", cornerPx)
            chromeShader.setFloatUniform("uBezelWidth", bezelPx)
            chromeShader.setFloatUniform("uTintAlpha", tintAlpha)
            chromeShader.setFloatUniform("uRefractStrength", refractStrength)
            val chromeEff = AndroidRenderEffect.createRuntimeShaderEffect(chromeShader, "content")
            if (isPreBlurred || blurEffect == null) {
                chromeEff.asComposeRenderEffect()
            } else {
                AndroidRenderEffect.createChainEffect(chromeEff, blurEffect).asComposeRenderEffect()
            }
        } else null
    }

    val cachedBlurCompose = remember(supportsLiveBlur, blurEffect, isPreBlurred) {
        if (supportsLiveBlur && !isPreBlurred && blurEffect != null) blurEffect.asComposeRenderEffect() else null
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.65f),
            )
            .clip(shape)
            .onGloballyPositioned { coords ->
                val newOff = coords.positionInRoot()
                val newSz = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
                if (abs(newOff.x - rootOffset.x) > 0.5f || abs(newOff.y - rootOffset.y) > 0.5f) {
                    rootOffset = newOff
                }
                if (abs(newSz.width - boxSize.width) > 0.5f || abs(newSz.height - boxSize.height) > 0.5f) {
                    boxSize = newSz
                }
            },
    ) {
        if (cachedChromeEffect != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        renderEffect = cachedChromeEffect
                    }
                    .drawBehind {
                        translate(left = -rootOffset.x, top = -(rootOffset.y - backdropOriginY)) {
                            drawLayer(backdropLayer!!)
                        }
                    },
            )
        } else if (isPreBlurred && backdropLayer != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        translate(left = -rootOffset.x, top = -(rootOffset.y - backdropOriginY)) {
                            drawLayer(backdropLayer)
                        }
                    },
            )
        } else if (cachedBlurCompose != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        renderEffect = cachedBlurCompose
                    }
                    .drawBehind {
                        translate(left = -rootOffset.x, top = -(rootOffset.y - backdropOriginY)) {
                            drawLayer(backdropLayer!!)
                        }
                    },
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(DockSmokedGlassColor.copy(alpha = 0.46f)),
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(DockSmokedGlassColor.copy(alpha = 0.72f)),
            )
        }

        // Razor-thin crisp specular border catching real glass top/bottom edges
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.34f),
                        0.48f to Color.White.copy(alpha = 0.10f),
                        1f to Color.White.copy(alpha = 0.24f),
                    ),
                    shape = shape,
                ),
        )

        content()
    }
}

/**
 * Complete OriginOS 7 Clock / iOS 27 Liquid Glass Bottom Navigation Dock Host:
 * - Left primary 4-tab capsule with interactive drag-scrubbing AGSL chromatic glass droplet lens
 *   that literally inflates over the top/bottom edges of the dock, bends/refracts icons & labels
 *   across its curved rim, splits red accent vs grey base seamlessly, and rubber-bands at edges!
 * - Right detached 64dp Search circle morphing into a full-width Liquid Glass search bar.
 * - Stacked 54dp Liquid Glass Mini-Player directly above the dock.
 * - Scroll-minimized compact single-row state.
 */
/** Reusable public SoundWave iOS 27 Liquid Glass bottom navigation dock entry point. */
@Composable
fun SoundWaveLiquidDock(
    backdropLayer: GraphicsLayer?,
    backdropOriginY: Float = 0f,
    isPreBlurred: Boolean = false,
    activeTab: TvTab,
    currentTrack: Track?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    isCollapsed: Boolean,
    isSearchExpanded: Boolean,
    searchQuery: String,
    hideMiniArt: Boolean = false,
    onMiniPlayerBounds: (Rect) -> Unit = {},
    onMiniArtBounds: (Rect) -> Unit = {},
    onSelectTab: (TvTab) -> Unit,
    onExpandDock: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onVoiceHint: () -> Unit,
    modifier: Modifier = Modifier,
) = Ios27LiquidGlassDockHost(
    backdropLayer = backdropLayer,
    backdropOriginY = backdropOriginY,
    isPreBlurred = isPreBlurred,
    activeTab = activeTab,
    currentTrack = currentTrack,
    isPlaying = isPlaying,
    isBuffering = isBuffering,
    positionMs = positionMs,
    durationMs = durationMs,
    isCollapsed = isCollapsed,
    isSearchExpanded = isSearchExpanded,
    searchQuery = searchQuery,
    hideMiniArt = hideMiniArt,
    onMiniPlayerBounds = onMiniPlayerBounds,
    onMiniArtBounds = onMiniArtBounds,
    onSelectTab = onSelectTab,
    onExpandDock = onExpandDock,
    onOpenNowPlaying = onOpenNowPlaying,
    onTogglePlay = onTogglePlay,
    onSkipNext = onSkipNext,
    onOpenSearch = onOpenSearch,
    onCloseSearch = onCloseSearch,
    onSearchQueryChange = onSearchQueryChange,
    onSearchSubmit = onSearchSubmit,
    onVoiceHint = onVoiceHint,
    modifier = modifier,
)

@Composable
fun Ios27LiquidGlassDockHost(
    backdropLayer: GraphicsLayer?,
    backdropOriginY: Float = 0f,
    isPreBlurred: Boolean = false,
    activeTab: TvTab,
    currentTrack: Track?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    isCollapsed: Boolean,
    isSearchExpanded: Boolean,
    searchQuery: String,
    hideMiniArt: Boolean = false,
    onMiniPlayerBounds: (Rect) -> Unit = {},
    onMiniArtBounds: (Rect) -> Unit = {},
    onSelectTab: (TvTab) -> Unit,
    onExpandDock: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onVoiceHint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Single continuous spring driving the connected EXPANDED (0f) <-> MINIMIZED (1f) morph!
    val collapseT by animateFloatAsState(
        targetValue = if (isCollapsed && !isSearchExpanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 310f),
        label = "dockCollapseT",
    )
    val clampedT = collapseT.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer { clip = false },
    ) {
        AnimatedContent(
            targetState = isSearchExpanded,
            transitionSpec = {
                (fadeIn(tween(190)) + scaleIn(
                    initialScale = 0.95f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
                )) togetherWith (fadeOut(tween(140)) + scaleOut(
                    targetScale = 0.95f,
                    animationSpec = tween(140),
                ))
            },
            label = "originOsSearchMorph",
            modifier = Modifier.graphicsLayer { clip = false },
        ) { searchMode ->
            if (searchMode) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { clip = false },
                ) {
                    if (currentTrack != null) {
                        LiquidGlassMiniPlayer(
                            backdropLayer = backdropLayer,
                            backdropOriginY = backdropOriginY,
                            isPreBlurred = isPreBlurred,
                            track = currentTrack,
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            height = 56.dp,
                            cornerRadius = 20.dp,
                            nextVisibility = 1f,
                            hideArtwork = hideMiniArt,
                            onBounds = onMiniPlayerBounds,
                            onArtBounds = onMiniArtBounds,
                            onOpen = onOpenNowPlaying,
                            onTogglePlay = onTogglePlay,
                            onSkipNext = onSkipNext,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    MorphedGlassSearchBar(
                        backdropLayer = backdropLayer,
                        backdropOriginY = backdropOriginY,
                        isPreBlurred = isPreBlurred,
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSubmit = onSearchSubmit,
                        onVoiceClick = onVoiceHint,
                        onDismiss = onCloseSearch,
                    )
                }
            } else {
                val activeEntry = PrimaryGlassTabs.firstOrNull { it.tab == activeTab }
                    ?: PrimaryGlassTabs.first()
                val hasTrack = currentTrack != null
                val totalH = if (hasTrack) 134.dp else 66.dp
                val gap = 10.dp

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(totalH)
                        .graphicsLayer { clip = false },
                ) {
                    val fullW = maxWidth
                    val searchSize = lerp(66.dp, 50.dp, clampedT).coerceAtLeast(48.dp)
                    val leftCircleTargetW = 50.dp
                    val expandedTabW = (fullW - 66.dp - gap).coerceAtLeast(160.dp)
                    val leftPillW = lerp(expandedTabW, leftCircleTargetW, clampedT).coerceAtLeast(48.dp)
                    val leftPillH = lerp(66.dp, 50.dp, clampedT).coerceAtLeast(48.dp)
                    val leftPillY = (totalH - leftPillH).coerceAtLeast(0.dp)
                    val searchX = (fullW - searchSize).coerceAtLeast(0.dp)
                    val searchY = (totalH - searchSize).coerceAtLeast(0.dp)

                    val tabsFullAlpha = (1f - clampedT * 1.85f).coerceIn(0f, 1f)
                    val compactTabAlpha = ((clampedT - 0.14f) / 0.45f).coerceIn(0f, 1f)

                    // 1. Left Primary Tab Capsule — continuously morphs into the 50dp Active Tab Circle!
                    if (tabsFullAlpha > 0.01f) {
                        OriginOsLiquidLensTabCapsule(
                            backdropLayer = backdropLayer,
                            backdropOriginY = backdropOriginY,
                            isPreBlurred = isPreBlurred,
                            activeTab = activeTab,
                            onSelectTab = onSelectTab,
                            modifier = Modifier
                                .padding(top = leftPillY)
                                .width(leftPillW)
                                .height(leftPillH)
                                .graphicsLayer {
                                    clip = false
                                    alpha = tabsFullAlpha
                                    val s = 1f - clampedT * 0.08f
                                    scaleX = s
                                    scaleY = s
                                },
                        )
                    }

                    if (compactTabAlpha > 0.01f) {
                        LiquidGlassPill(
                            backdropLayer = backdropLayer,
                            backdropOriginY = backdropOriginY,
                            isPreBlurred = isPreBlurred,
                            shape = CircleShape,
                            blurRadius = 14.dp,
                            tintAlpha = 0.44f,
                            bezelWidth = 12.dp,
                            refractStrength = 10f,
                            elevation = 18.dp,
                            modifier = Modifier
                                .padding(top = leftPillY)
                                .width(leftPillW)
                                .height(leftPillH)
                                .graphicsLayer {
                                    alpha = compactTabAlpha
                                    val s = 0.88f + compactTabAlpha * 0.12f
                                    scaleX = s
                                    scaleY = s
                                }
                                .springClickable(
                                    scaleDown = 0.90f,
                                    haptic = true,
                                    onClick = onExpandDock,
                                ),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = activeEntry.selectedIcon,
                                    contentDescription = "Expand dock",
                                    tint = DockActiveCoralRed,
                                    modifier = Modifier.size(23.dp),
                                )
                            }
                        }
                    }

                    // 2. Stacked Mini-Player — drops straight down into the center slot between [Active ○] & [Search ○]!
                    if (currentTrack != null) {
                        val miniExpandedW = fullW
                        val miniCompactW = (fullW - leftCircleTargetW - 50.dp - gap * 2).coerceAtLeast(100.dp)
                        val miniX = lerp(0.dp, leftCircleTargetW + gap, clampedT).coerceAtLeast(0.dp)
                        val miniW = lerp(miniExpandedW, miniCompactW, clampedT).coerceAtLeast(100.dp)
                        val miniH = lerp(56.dp, 50.dp, clampedT).coerceAtLeast(44.dp)
                        val miniY = lerp(0.dp, totalH - 50.dp, clampedT).coerceAtLeast(0.dp)
                        val miniCorner = lerp(20.dp, 25.dp, clampedT).coerceAtLeast(0.dp)
                        val nextVis = (1f - clampedT * 1.95f).coerceIn(0f, 1f)

                        LiquidGlassMiniPlayer(
                            backdropLayer = backdropLayer,
                            backdropOriginY = backdropOriginY,
                            isPreBlurred = isPreBlurred,
                            track = currentTrack,
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            height = miniH,
                            cornerRadius = miniCorner,
                            nextVisibility = nextVis,
                            hideArtwork = hideMiniArt,
                            onBounds = onMiniPlayerBounds,
                            onArtBounds = onMiniArtBounds,
                            onOpen = onOpenNowPlaying,
                            onTogglePlay = onTogglePlay,
                            onSkipNext = onSkipNext,
                            modifier = Modifier
                                .padding(start = miniX, top = miniY)
                                .width(miniW),
                        )
                    }

                    // 3. Right Detached Search Circle — stays right-anchored & smoothly shrinks 64dp <-> 50dp!
                    DetachedSearchCircle(
                        backdropLayer = backdropLayer,
                        backdropOriginY = backdropOriginY,
                        isPreBlurred = isPreBlurred,
                        isActive = activeTab == TvTab.SEARCH,
                        iconSize = lerp(25.dp, 22.dp, clampedT),
                        onClick = onOpenSearch,
                        modifier = Modifier
                            .padding(start = searchX, top = searchY)
                            .size(searchSize),
                    )
                }
            }
        }
    }
}

/**
 * The signature OriginOS 7 Clock / iOS 27 Chromatic Liquid Glass Lens Tab Capsule:
 * - Press & hold anywhere to inflate the floating glass droplet ABOVE & BELOW the dock pill!
 * - Slide horizontally across Home / Browse / Radio / Library with live magnification,
 *   convex edge refraction, prismatic RGB chromatic fringe, and rubber-band overscroll!
 * - Tap any tab to trigger a snappy inflated lens glide straight onto that tab!
 */
@Composable
private fun OriginOsLiquidLensTabCapsule(
    backdropLayer: GraphicsLayer?,
    backdropOriginY: Float = 0f,
    isPreBlurred: Boolean = false,
    activeTab: TvTab,
    onSelectTab: (TvTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val tabCount = PrimaryGlassTabs.size
    val activeIdx = PrimaryGlassTabs.indexOfFirst { it.tab == activeTab }.coerceAtLeast(0)
    val hasPrimaryActive = PrimaryGlassTabs.any { it.tab == activeTab }

    // Keep latest state accessible inside a non-restarting pointerInput(Unit) so taps NEVER drop mid-animation!
    val latestActiveIdx by rememberUpdatedState(activeIdx)
    val latestHasPrimary by rememberUpdatedState(hasPrimaryActive)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestDockWidthPx = remember { mutableFloatStateOf(1f) }

    // Dual-edge liquid spring physics (leading edge snappy 0.72/520f, trailing edge elastic 0.62/280f!)
    val leftEdgeTab = remember { Animatable(activeIdx.toFloat()) }
    val rightEdgeTab = remember { Animatable(activeIdx.toFloat()) }
    val fingerTabPos = remember { mutableFloatStateOf(activeIdx.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var fingerMoved by remember { mutableStateOf(false) }
    var isTransitInflated by remember { mutableStateOf(false) }
    var lastHapticTab by remember { mutableIntStateOf(activeIdx) }
    var settleJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val dragSpeedTabPerSec = remember { mutableFloatStateOf(0f) }

    // 1:1 finger-locked leading edge + silky elastic trailing edge while actively dragging horizontally!
    LaunchedEffect(isDragging, fingerMoved) {
        if (isDragging && fingerMoved) {
            var lastNanos = withFrameNanos { it }
            while (isDragging && fingerMoved) {
                val nowNanos = withFrameNanos { it }
                val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nowNanos
                val target = fingerTabPos.floatValue
                val curCenter = (leftEdgeTab.value + rightEdgeTab.value) * 0.5f
                val follow = 1f - exp(-dt * 15.5f)
                if (target >= curCenter) {
                    // Dragging right: right edge locked 1:1 to finger, left edge glides elastically behind
                    rightEdgeTab.snapTo(target)
                    val nextLeft = leftEdgeTab.value + (target - leftEdgeTab.value) * follow
                    leftEdgeTab.snapTo(nextLeft)
                } else {
                    // Dragging left: left edge locked 1:1 to finger, right edge glides elastically behind
                    leftEdgeTab.snapTo(target)
                    val nextRight = rightEdgeTab.value + (target - rightEdgeTab.value) * follow
                    rightEdgeTab.snapTo(nextRight)
                }
            }
        }
    }

    fun launchDualEdges(targetTab: Float, clearOnFinish: Boolean = false) {
        val center = (leftEdgeTab.value + rightEdgeTab.value) * 0.5f
        val movingRight = targetTab >= center
        val leadingSpec = spring<Float>(dampingRatio = 0.72f, stiffness = 520f)
        val trailingSpec = spring<Float>(dampingRatio = 0.62f, stiffness = 280f)
        settleJob?.cancel()
        settleJob = scope.launch {
            val leftAnim = launch {
                leftEdgeTab.animateTo(targetTab, if (movingRight) trailingSpec else leadingSpec)
            }
            val rightAnim = launch {
                rightEdgeTab.animateTo(targetTab, if (movingRight) leadingSpec else trailingSpec)
            }
            leftAnim.join()
            rightAnim.join()
            if (clearOnFinish) {
                isDragging = false
                delay(55L)
                isTransitInflated = false
            }
        }
    }

    // Sync animated dual-edge lens ONLY when activeTab changes externally while completely idle
    LaunchedEffect(activeIdx, hasPrimaryActive) {
        val curCenter = (leftEdgeTab.value + rightEdgeTab.value) * 0.5f
        if (!isDragging && !isTransitInflated && hasPrimaryActive && abs(curCenter - activeIdx.toFloat()) > 0.02f) {
            isTransitInflated = true
            launchDualEdges(activeIdx.toFloat(), clearOnFinish = true)
        }
    }

    // 0f = snug resting horizontal pill, 1f = subtly lifted sleek glass pill
    val inflateTarget = if (isDragging || isTransitInflated) 1f else 0f
    val inflate by animateFloatAsState(
        targetValue = inflateTarget,
        animationSpec = spring(
            dampingRatio = if (inflateTarget > 0.5f) 0.66f else 0.74f,
            stiffness = if (inflateTarget > 0.5f) 400f else 320f,
        ),
        label = "lensInflate",
    )

    val centerTabPos = (leftEdgeTab.value + rightEdgeTab.value) * 0.5f
    val edgeSpread = abs(rightEdgeTab.value - leftEdgeTab.value)

    // Subtle whole-dock squash/stretch during rubber-band overscroll (kept tiny so it never shifts past bezel!)
    val overscrollNorm = when {
        centerTabPos < 0f -> centerTabPos
        centerTabPos > (tabCount - 1).toFloat() -> centerTabPos - (tabCount - 1).toFloat()
        else -> 0f
    }
    val dockShiftXPx = with(density) { (overscrollNorm * 8f).dp.toPx() }
    val dockScale = 1f + inflate * 0.010f

    // Dedicated GraphicsLayer holding all 4 coral-red icons/labels + AGSL shaders
    val accentTabsLayer = rememberGraphicsLayer()
    val lastRecordedKey = remember { mutableLongStateOf(-1L) }
    val lensOverlayRootOffset = remember { mutableStateOf(Offset.Zero) }
    val supportsAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val dispersionShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(BACKDROP_DISPERSION_AGSL)
        } else null
    }
    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(LIQUID_LENS_AGSL)
        } else null
    }

    // Live chromatic intensity tied directly to pill lift & drag velocity:
    // rest = 0f, pressed/held = ~0.40f, dragging/fast switch -> peaks at 1.0f!
    val edgeVel = maxOf(abs(leftEdgeTab.velocity), abs(rightEdgeTab.velocity), dragSpeedTabPerSec.floatValue)
    val velNorm = (edgeVel / 6.5f).coerceIn(0f, 1f)
    val spreadNorm = (edgeSpread / 0.85f).coerceIn(0f, 1f)
    val rawChroma = if (isDragging || isTransitInflated) {
        (0.40f + 0.60f * maxOf(velNorm, spreadNorm)).coerceIn(0f, 1f)
    } else {
        (inflate * 0.40f + velNorm * 0.45f).coerceIn(0f, 1f)
    }
    val chromaIntensity by animateFloatAsState(
        targetValue = rawChroma,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "chromaIntensity",
    )
    val dispPx = chromaIntensity * 2.8f // 0px rest -> ~1.1px held -> ~2.8px fast drag!

    // Generous overhang margin for reference Photos-style wide lifted lens!
    val overhangY = 18.dp
    val overhangX = 28.dp
    val overhangYPx = with(density) { overhangY.toPx() }
    val overhangXPx = with(density) { overhangX.toPx() }
    val dockHeight = 66.dp
    val dockHeightPx = with(density) { dockHeight.toPx() }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                clip = false
                translationX = dockShiftXPx
                scaleX = dockScale
                scaleY = dockScale
            },
    ) {
        val dockWidthDp = maxWidth
        val dockWidthPx = with(density) { dockWidthDp.toPx() }.coerceAtLeast(1f)
        latestDockWidthPx.floatValue = dockWidthPx
        val tabWidthPx = dockWidthPx / tabCount
        val fullNodeH = dockHeightPx + overhangYPx * 2f

        // Spacious 3-tab horizontal capsule matching exact Photos reference proportions!
        // Resting: ~88dp × 57dp inside 66dp outer dock. Lifted: ~108dp × 76dp (+5dp top/bottom lift, kisses edge ~5dp)!
        val centerY = fullNodeH * 0.5f
        val restHalfW = tabWidthPx * 0.455f
        val activeHalfW = tabWidthPx * 0.56f
        val stretchExtra = (edgeSpread * tabWidthPx * 0.18f).coerceAtMost(tabWidthPx * 0.14f)
        val rawHalfW = restHalfW + (activeHalfW - restHalfW) * inflate + stretchExtra

        val edgeAllow = with(density) { 5.dp.toPx() } * inflate
        val minWall = with(density) { 4.dp.toPx() } - edgeAllow
        val maxWall = dockWidthPx - with(density) { 4.dp.toPx() } + edgeAllow
        val unclampedCenterLocal = (centerTabPos + 0.5f) * tabWidthPx
        val clampedHalfW = rawHalfW.coerceAtMost((maxWall - minWall) * 0.5f)
        val pillLeftLocal = (unclampedCenterLocal - clampedHalfW).coerceIn(minWall, maxWall - clampedHalfW * 2f)
        val pillRightLocal = (pillLeftLocal + clampedHalfW * 2f).coerceAtMost(maxWall)
        val halfW = (pillRightLocal - pillLeftLocal) * 0.5f
        val rawCenterX = overhangXPx + pillLeftLocal + halfW

        val restHalfH = with(density) { 28.5.dp.toPx() }  // 57dp flush inside 66dp outer capsule
        val activeHalfH = with(density) { 38.dp.toPx() }  // 76dp (+5dp lift above & below — matches Photos ref!)
        val stretchSquash = (edgeSpread * 1.4f).coerceAtMost(2.2f)
        val halfH = (restHalfH + (activeHalfH - restHalfH) * inflate - stretchSquash).coerceAtLeast(restHalfH * 0.92f)
        val radius = halfH

        // Subtle horizontal shift of the angled white specular sheen as the pill glides
        val normPos = (centerTabPos / (tabCount - 1).coerceAtLeast(1).toFloat()) - 0.5f
        val sheenShiftPx = normPos * with(density) { 18.dp.toPx() }

        // Exact shared cutout rect relative to the dock itself (identical for DstOut AND AGSL clip!)
        val cutLeft = (rawCenterX - overhangXPx) - halfW
        val cutTop = (dockHeightPx * 0.5f) - halfH
        val cutW = halfW * 2f
        val cutH = halfH * 2f

        // 1. Ultra-clear meniscus Liquid Glass outer capsule (matching reference Photos bottom shot!)
        LiquidGlassPill(
            backdropLayer = backdropLayer,
            backdropOriginY = backdropOriginY,
            isPreBlurred = isPreBlurred,
            shape = CircleShape,
            blurRadius = 4.2.dp,
            tintAlpha = 0.14f,
            bezelWidth = 17.dp,
            refractStrength = 22f,
            elevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(dockHeight),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (hasPrimaryActive) {
                            drawRoundRect(
                                color = Color.Black,
                                topLeft = Offset(cutLeft, cutTop),
                                size = Size(cutW, cutH),
                                cornerRadius = CornerRadius(radius, radius),
                                blendMode = BlendMode.DstOut,
                            )
                        }
                    },
            ) {
                TabsIconRow(
                    tint = DockInactiveMutedGrey,
                    filledIdx = -1,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // 2. True Optical Backdrop Chromatic Dispersion Layer (API 33+, active strictly when lifted/moving!)
        if (hasPrimaryActive && supportsAgsl && dispersionShader != null && backdropLayer != null && chromaIntensity > 0.01f) {
            Box(
                modifier = Modifier
                    .requiredOversizedCentered(dockWidthDp + overhangX * 2, dockHeight + overhangY * 2)
                    .onGloballyPositioned { coords ->
                        val off = coords.positionInRoot()
                        if (abs(off.x - lensOverlayRootOffset.value.x) > 0.5f ||
                            abs(off.y - lensOverlayRootOffset.value.y) > 0.5f
                        ) {
                            lensOverlayRootOffset.value = off
                        }
                    }
                    .graphicsLayer {
                        clip = false
                        dispersionShader.setFloatUniform("uLensCenter", rawCenterX, centerY)
                        dispersionShader.setFloatUniform("uLensHalfSize", halfW, halfH)
                        dispersionShader.setFloatUniform("uLensRadius", radius)
                        dispersionShader.setFloatUniform("uDispPx", dispPx)
                        dispersionShader.setFloatUniform("uChroma", chromaIntensity)
                        renderEffect = AndroidRenderEffect
                            .createRuntimeShaderEffect(dispersionShader, "content")
                            .asComposeRenderEffect()
                    }
                    .drawBehind {
                        val rootOff = lensOverlayRootOffset.value
                        translate(left = -rootOff.x, top = -(rootOff.y - backdropOriginY)) {
                            drawLayer(backdropLayer)
                        }
                    },
            )
        }

        // 3. Floating Unclipped AGSL Liquid Glass Horizontal Pill Overlay (pixel-locked FontWeight/size!)
        if (hasPrimaryActive) {
            if (supportsAgsl && runtimeShader != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .requiredOversizedCentered(dockWidthDp + overhangX * 2, dockHeight + overhangY * 2)
                        .graphicsLayer {
                            clip = false
                            runtimeShader.setFloatUniform("uLensCenter", rawCenterX, centerY)
                            runtimeShader.setFloatUniform("uLensHalfSize", halfW, halfH)
                            runtimeShader.setFloatUniform("uLensRadius", radius)
                            runtimeShader.setFloatUniform("uInflate", inflate.coerceIn(0f, 1.15f))
                            runtimeShader.setFloatUniform("uChroma", chromaIntensity)
                            runtimeShader.setFloatUniform("uDispPx", dispPx)
                            runtimeShader.setFloatUniform("uSheenShift", sheenShiftPx)
                            runtimeShader.setFloatUniform("uMagnify", 1.04f)
                            renderEffect = AndroidRenderEffect
                                .createRuntimeShaderEffect(runtimeShader, "content")
                                .asComposeRenderEffect()
                        }
                        .drawWithContent {
                            val activeRounded = centerTabPos.roundToInt()
                            val key = (activeRounded.toLong() shl 32) xor dockWidthPx.roundToInt().toLong()
                            val animating = isDragging || isTransitInflated || edgeVel > 0.01f
                            if (animating || key != lastRecordedKey.longValue) {
                                lastRecordedKey.longValue = key
                                accentTabsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                            }
                            drawLayer(accentTabsLayer)
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .width(dockWidthDp)
                            .height(dockHeight),
                    ) {
                        TabsIconRow(
                            tint = DockActiveCoralRed,
                            filledIdx = centerTabPos.roundToInt().coerceIn(0, tabCount - 1),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            } else {
                // API 31–32 / Pre-13 Fallback: two ultra-soft offset inner rim glows + 0.75dp white specular highlight
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dockHeight)
                        .graphicsLayer { clip = false }
                        .drawWithContent {
                            val path = androidx.compose.ui.graphics.Path().apply {
                                addRoundRect(
                                    androidx.compose.ui.geometry.RoundRect(
                                        cutLeft, cutTop, cutLeft + cutW, cutTop + cutH,
                                        CornerRadius(radius, radius),
                                    )
                                )
                            }
                            clipPath(path) {
                                drawRect(
                                    color = Color.White.copy(alpha = 0.06f + 0.04f * inflate),
                                    topLeft = Offset(cutLeft, cutTop),
                                    size = Size(cutW, cutH),
                                )
                                // Angled white specular sheen (0.45 top-left -> 0f center)
                                drawRect(
                                    brush = Brush.linearGradient(
                                        0f to Color.White.copy(alpha = 0.45f * inflate),
                                        0.55f to Color.Transparent,
                                        start = Offset(cutLeft + sheenShiftPx, cutTop),
                                        end = Offset(cutLeft + cutW * 0.65f + sheenShiftPx, cutTop + cutH * 0.7f),
                                    ),
                                    topLeft = Offset(cutLeft, cutTop),
                                    size = Size(cutW, cutH),
                                )
                                this@drawWithContent.drawContent()
                            }
                            val glowA = 0.25f * inflate
                            if (glowA > 0.01f) {
                                // Opposing ultra-soft chromatic edge glows (strictly driven by liftProgress!)
                                drawRoundRect(
                                    color = Color(0xFFFF8050).copy(alpha = glowA),
                                    topLeft = Offset(cutLeft - 1.dp.toPx(), cutTop),
                                    size = Size(cutW, cutH),
                                    cornerRadius = CornerRadius(radius, radius),
                                    style = Stroke(width = 0.85.dp.toPx()),
                                )
                                drawRoundRect(
                                    color = Color(0xFF4CC9FF).copy(alpha = glowA),
                                    topLeft = Offset(cutLeft + 1.dp.toPx(), cutTop),
                                    size = Size(cutW, cutH),
                                    cornerRadius = CornerRadius(radius, radius),
                                    style = Stroke(width = 0.85.dp.toPx()),
                                )
                            }
                            // Crisp 0.75dp white top specular highlight
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    0f to Color.White.copy(alpha = 0.14f + 0.41f * inflate),
                                    1f to Color.White.copy(alpha = 0.05f + 0.10f * inflate),
                                ),
                                topLeft = Offset(cutLeft, cutTop),
                                size = Size(cutW, cutH),
                                cornerRadius = CornerRadius(radius, radius),
                                style = Stroke(width = 0.75.dp.toPx()),
                            )
                        },
                ) {
                    TabsIconRow(
                        tint = DockActiveCoralRed,
                        filledIdx = centerTabPos.roundToInt().coerceIn(0, tabCount - 1),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // 4. Rock-solid non-restarting gesture handler (key = Unit!) with true 1:1 finger tracking!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(dockHeight + 8.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        settleJob?.cancel()

                        val startX = down.position.x
                        val w = latestDockWidthPx.floatValue.coerceAtLeast(1f)
                        val tw = w / tabCount
                        isDragging = true
                        isTransitInflated = true
                        fingerMoved = false
                        dragSpeedTabPerSec.floatValue = 0f

                        fun xToTabPos(x: Float): Float {
                            val raw = (x / tw) - 0.5f
                            return raw.coerceIn(-0.08f, (tabCount - 1).toFloat() + 0.08f)
                        }

                        var moved = false
                        var lastX = startX
                        var lastT = down.uptimeMillis
                        val initialTarget = xToTabPos(startX)
                        fingerTabPos.floatValue = initialTarget
                        lastHapticTab = latestActiveIdx
                        // Quick spring glide straight onto initial touch point if user taps a new tab
                        launchDualEdges(initialTarget)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val x = change.position.x
                            val dt = (change.uptimeMillis - lastT).coerceAtLeast(1L).toFloat() / 1000f
                            val dxTab = abs(x - lastX) / tw
                            dragSpeedTabPerSec.floatValue = (dxTab / dt).coerceIn(0f, 12f)
                            if (!moved && abs(x - startX) > 6f) {
                                moved = true
                                settleJob?.cancel()
                                fingerMoved = true
                            }
                            lastX = x
                            lastT = change.uptimeMillis

                            val mapped = xToTabPos(x)
                            fingerTabPos.floatValue = mapped
                            val hoveredIdx = mapped.roundToInt().coerceIn(0, tabCount - 1)
                            if (hoveredIdx != lastHapticTab) {
                                lastHapticTab = hoveredIdx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            change.consume()
                        }

                        val targetIdx = if (moved) {
                            xToTabPos(lastX).roundToInt().coerceIn(0, tabCount - 1)
                        } else {
                            ((startX / tw).toInt()).coerceIn(0, tabCount - 1)
                        }

                        fingerMoved = false
                        dragSpeedTabPerSec.floatValue = 0f
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (targetIdx != latestActiveIdx || !latestHasPrimary) {
                            latestOnSelectTab(PrimaryGlassTabs[targetIdx].tab)
                        }
                        launchDualEdges(targetIdx.toFloat(), clearOnFinish = true)
                    }
                },
        )
    }
}

/** Measures an overlay at exact oversized dimensions centered over its parent without affecting layout. */
private fun Modifier.requiredOversizedCentered(width: Dp, height: Dp): Modifier =
    this.layout { measurable, _ ->
        val w = width.roundToPx().coerceAtLeast(1)
        val h = height.roundToPx().coerceAtLeast(1)
        val placeable = measurable.measure(Constraints.fixed(w, h))
        layout(0, 0) {
            placeable.place(-w / 2, -h / 2)
        }
    }

@Composable
private fun TabsIconRow(
    tint: Color,
    filledIdx: Int,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        PrimaryGlassTabs.forEachIndexed { idx, entry ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                val isSelected = idx == filledIdx
                Icon(
                    imageVector = if (isSelected) entry.selectedIcon else entry.unselectedIcon,
                    contentDescription = entry.label,
                    tint = tint,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.label,
                    color = tint,
                    fontSize = 11.5.sp,
                    fontWeight = fontWeight,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Right Detached Circular Search Button (`TabRole.search`). */
@Composable
private fun DetachedSearchCircle(
    backdropLayer: GraphicsLayer?,
    backdropOriginY: Float = 0f,
    isPreBlurred: Boolean = false,
    isActive: Boolean,
    iconSize: Dp = 26.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchPop by animateFloatAsState(
        targetValue = if (isActive) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "searchPop",
    )
    val searchRot by animateFloatAsState(
        targetValue = if (isActive) -12f else 0f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 360f),
        label = "searchRot",
    )
    LiquidGlassPill(
        backdropLayer = backdropLayer,
        backdropOriginY = backdropOriginY,
        isPreBlurred = isPreBlurred,
        shape = CircleShape,
        blurRadius = 4.2.dp,
        tintAlpha = 0.14f,
        bezelWidth = 16.dp,
        refractStrength = 20f,
        elevation = 20.dp,
        modifier = modifier.springClickable(scaleDown = 0.90f, haptic = true, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isActive) {
                        Modifier.background(Color.White.copy(alpha = 0.14f), CircleShape)
                    } else Modifier,
                ),
        ) {
            Icon(
                imageVector = DockIcons.Search,
                contentDescription = "Search",
                tint = if (isActive) DockActiveCoralRed else Color.White.copy(alpha = 0.90f),
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = searchPop
                        scaleY = searchPop
                        rotationZ = searchRot
                    },
            )
        }
    }
}

/** Full-width Morphed Liquid Glass Search Bar when Search circle is tapped. */
@Composable
private fun MorphedGlassSearchBar(
    backdropLayer: GraphicsLayer?,
    backdropOriginY: Float = 0f,
    isPreBlurred: Boolean = false,
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onVoiceClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        delay(80L)
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        LiquidGlassPill(
            backdropLayer = backdropLayer,
            backdropOriginY = backdropOriginY,
            isPreBlurred = isPreBlurred,
            shape = CircleShape,
            blurRadius = 14.dp,
            tintAlpha = 0.46f,
            elevation = 20.dp,
            modifier = Modifier
                .weight(1f)
                .height(54.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 4.dp),
            ) {
                Icon(
                    imageVector = DockIcons.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Artists, Songs, Lyrics, and More",
                            color = Color.White.copy(alpha = 0.66f),
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(PulseColors.Accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            focusManager.clearFocus()
                            onSubmit()
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }
                IconButton(
                    onClick = if (query.isNotEmpty()) ({ onQueryChange("") }) else onVoiceClick,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (query.isNotEmpty()) Icons.Rounded.Close else Icons.Rounded.Mic,
                        contentDescription = if (query.isNotEmpty()) "Clear" else "Voice search",
                        tint = Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        LiquidGlassPill(
            backdropLayer = backdropLayer,
            backdropOriginY = backdropOriginY,
            isPreBlurred = isPreBlurred,
            shape = CircleShape,
            blurRadius = 14.dp,
            tintAlpha = 0.46f,
            elevation = 18.dp,
            modifier = Modifier
                .size(54.dp)
                .springClickable(scaleDown = 0.90f, haptic = true) {
                    focusManager.clearFocus()
                    onDismiss()
                },
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close search",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/**
 * Stacked Liquid Glass Mini-Player (`54dp` height, `20dp` radius, `38x38dp` artwork,
 * marquee title, tactile Play/Pause & Next buttons).
 */
@Composable
fun LiquidGlassMiniPlayer(
    backdropLayer: GraphicsLayer?,
    backdropOriginY: Float = 0f,
    isPreBlurred: Boolean = false,
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    height: Dp = 56.dp,
    cornerRadius: Dp = 20.dp,
    nextVisibility: Float = 1f,
    hideArtwork: Boolean = false,
    onBounds: (Rect) -> Unit = {},
    onArtBounds: (Rect) -> Unit = {},
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeCorner = cornerRadius.coerceAtLeast(0.dp)
    val shape = RoundedCornerShape(safeCorner)
    val progress = if (durationMs > 0L && !track.isLive) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val clampedNext = nextVisibility.coerceIn(0f, 1f)
    val artSize = lerp(34.dp, 38.dp, clampedNext)
    val skipNudge = remember { Animatable(0f) }
    val skipScope = rememberCoroutineScope()
    val lastBoundsRef = remember { mutableStateOf<Rect?>(null) }
    val lastArtBoundsRef = remember { mutableStateOf<Rect?>(null) }

    LiquidGlassPill(
        backdropLayer = backdropLayer,
        backdropOriginY = backdropOriginY,
        isPreBlurred = isPreBlurred,
        shape = shape,
        blurRadius = 4.5.dp,
        tintAlpha = 0.18f,
        bezelWidth = 14.dp,
        refractStrength = 18f,
        elevation = 18.dp,
        modifier = modifier
            .height(height.coerceAtLeast(40.dp))
            .onGloballyPositioned { coords ->
                val b = coords.boundsInRoot()
                val prev = lastBoundsRef.value
                if (prev == null || abs(b.left - prev.left) > 1f || abs(b.top - prev.top) > 1f ||
                    abs(b.width - prev.width) > 1f || abs(b.height - prev.height) > 1f
                ) {
                    lastBoundsRef.value = b
                    onBounds(b)
                }
            }
            .springClickable(scaleDown = 0.975f, haptic = true, onClick = onOpen),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = lerp(6.dp, 8.dp, clampedNext), end = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(artSize)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInRoot()
                            val prev = lastArtBoundsRef.value
                            if (prev == null || abs(b.left - prev.left) > 1f || abs(b.top - prev.top) > 1f ||
                                abs(b.width - prev.width) > 1f || abs(b.height - prev.height) > 1f
                            ) {
                                lastArtBoundsRef.value = b
                                onArtBounds(b)
                            }
                        }
                        .graphicsLayer { alpha = if (hideArtwork) 0f else 1f },
                ) {
                    NetImage(
                        url = track.artworkUrl,
                        maxPx = 160,
                        targetWidth = 38.dp,
                        targetHeight = 38.dp,
                        shape = RoundedCornerShape(8.dp),
                        iconSize = 18.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp)),
                    )
                }
                Spacer(Modifier.width(lerp(8.dp, 10.dp, clampedNext)))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Text(
                        text = track.artist.ifBlank { track.source.label },
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isBuffering) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp)) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .springClickable(scaleDown = 0.86f, haptic = true, onClick = onTogglePlay),
                    ) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = {
                                (fadeIn(tween(130)) + scaleIn(
                                    initialScale = 0.62f,
                                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f),
                                )) togetherWith (fadeOut(tween(90)) + scaleOut(
                                    targetScale = 0.62f,
                                    animationSpec = tween(90),
                                ))
                            },
                            label = "miniPlayMorph",
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                    }
                }

                if (clampedNext > 0.02f) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(38.dp * clampedNext)
                            .height(38.dp)
                            .graphicsLayer {
                                alpha = clampedNext
                                val s = 0.6f + clampedNext * 0.4f
                                scaleX = s
                                scaleY = s
                                translationX = skipNudge.value
                            }
                            .springClickable(scaleDown = 0.86f, haptic = true) {
                                skipScope.launch {
                                    skipNudge.snapTo(0f)
                                    skipNudge.animateTo(12f, tween(85))
                                    skipNudge.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 420f))
                                }
                                onSkipNext()
                            },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = "Next track",
                            tint = Color.White.copy(alpha = 0.94f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Draw-phase hairline progress bar (zero layout passes per playback tick!)
            if (progress > 0f && clampedNext > 0.05f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(3.dp)
                        .graphicsLayer { alpha = clampedNext }
                        .drawBehind {
                            val barH = 1.8.dp.toPx()
                            val y = (size.height - barH) * 0.5f
                            val r = CornerRadius(barH * 0.5f, barH * 0.5f)
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.14f),
                                topLeft = Offset(0f, y),
                                size = Size(size.width, barH),
                                cornerRadius = r,
                            )
                            val fillW = (size.width * progress).coerceIn(0f, size.width)
                            if (fillW > 0f) {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.86f),
                                    topLeft = Offset(0f, y),
                                    size = Size(fillW, barH),
                                    cornerRadius = r,
                                )
                                if (isPlaying) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.95f),
                                        radius = 2.2.dp.toPx(),
                                        center = Offset(fillW, size.height * 0.5f),
                                    )
                                }
                            }
                        },
                )
            }
        }
    }
}
