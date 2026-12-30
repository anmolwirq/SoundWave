package com.pulsecord.tv.ui

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.pulsecord.tv.data.FastImageCache
import com.pulsecord.tv.data.MusicItem
import com.pulsecord.tv.data.MusicKind
import com.pulsecord.tv.data.Track

/**
 * Apple Music on tvOS — Liquid Glass Design Tokens
 * Engineered for crisp obsidian contrast, multi-layer specular glass rims,
 * soft ambient shadows, and silky 60fps animations on Android TV (zero RenderEffect blur cost).
 */
object PulseColors {
    val Background = Color(0xFF000000)         // Pure obsidian true black
    val VignetteCenter = Color(0xFF0C0C12)     // Barely perceptible ambient center
    val BackgroundElevated = Color(0xFF141418)
    val Surface = Color(0xFF16161B)
    val SurfaceGlass = Color(0x18FFFFFF)
    val SurfaceGlassStrong = Color(0x2AFFFFFF)

    // Liquid Glass Dock & Pill Stack
    val DockFill = Color(0x94202024)           // rgba(32, 32, 36, 0.58)
    val DockFillBottom = Color(0xB8141418)
    val DockBorder = Color(0x29FFFFFF)         // rgba(255, 255, 255, 0.16)
    val DockTopBevel = Color(0x38FFFFFF)       // rgba(255, 255, 255, 0.22)
    val DockBottomShade = Color(0x59000000)    // rgba(0, 0, 0, 0.35)

    val PillFill = Color(0x38FFFFFF)           // rgba(255, 255, 255, 0.22)
    val PillBorder = Color(0x59FFFFFF)         // rgba(255, 255, 255, 0.35)
    val PillTopBevel = Color(0x73FFFFFF)       // rgba(255, 255, 255, 0.45)
    val SidebarPillFill = Color(0x24FFFFFF)    // rgba(255, 255, 255, 0.14)

    val BorderHairline = Color(0x1FFFFFFF)
    val FocusBorder = Color(0x59FFFFFF)
    val Accent = Color(0xFFFA2D48)             // Apple Music signature red-pink
    val AccentSoft = Color(0xFFFF4D66)
    val Mint = Color(0xFF34D399)
    val Blue = Color(0xFF60A5FA)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0x94FFFFFF)      // rgba(255, 255, 255, 0.58)
    val TextMuted = Color(0x8CFFFFFF)          // rgba(255, 255, 255, 0.55)
}

/** Exact tvOS Liquid Glass Spring & Easing Presets (velvet 60fps glide). */
object AppleSprings {
    val SlidePill = spring<Float>(dampingRatio = 0.72f, stiffness = 340f)
    val SlidePillDp = spring<Dp>(dampingRatio = 0.72f, stiffness = 340f)
    val Focus = spring<Float>(dampingRatio = 0.72f, stiffness = 330f)
    val FocusDp = spring<Dp>(dampingRatio = 0.72f, stiffness = 330f)
    val Artwork = spring<Float>(dampingRatio = 0.74f, stiffness = 240f)
    val Pill = spring<Float>(dampingRatio = 0.72f, stiffness = 340f)
    val ScreenEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    // High-impulse tvOS list-item & focus overshoot curve: cubic-bezier(0.34, 1.35, 0.68, 1)
    val ListImpulse = CubicBezierEasing(0.34f, 1.35f, 0.68f, 1f)
}

/** User-configurable app-wide focus animation presets (persisted in Settings -> Appearance). */
enum class FocusAnimStyle(val label: String, val description: String) {
    SPRING(
        label = "Smooth Spring",
        description = "Silky tvOS spring physics with a gentle, organic settle.",
    ),
    SNAPPY(
        label = "Snappy Bounce",
        description = "Lively overshoot pop and quicker focus response.",
    ),
    FLUID(
        label = "Fluid Glide",
        description = "Calm cubic-bezier glide with zero bounce.",
    ),
    MINIMAL(
        label = "Minimal",
        description = "Fast, subtle transitions for instant D-pad feel.",
    );

    fun focusFloatSpec(): AnimationSpec<Float> = when (this) {
        SPRING -> spring(dampingRatio = 0.72f, stiffness = 330f)
        SNAPPY -> spring(dampingRatio = 0.56f, stiffness = 450f)
        FLUID -> tween(durationMillis = 320, easing = AppleSprings.ScreenEase)
        MINIMAL -> tween(durationMillis = 120, easing = FastOutSlowInEasing)
    }

    fun focusDpSpec(): AnimationSpec<Dp> = when (this) {
        SPRING -> spring(dampingRatio = 0.72f, stiffness = 330f)
        SNAPPY -> spring(dampingRatio = 0.56f, stiffness = 450f)
        FLUID -> tween(durationMillis = 320, easing = AppleSprings.ScreenEase)
        MINIMAL -> tween(durationMillis = 120, easing = FastOutSlowInEasing)
    }

    fun pillSpec(): AnimationSpec<Float> = when (this) {
        SPRING -> spring(dampingRatio = 0.74f, stiffness = 340f)
        SNAPPY -> spring(dampingRatio = 0.60f, stiffness = 430f)
        FLUID -> tween(durationMillis = 320, easing = AppleSprings.ScreenEase)
        MINIMAL -> tween(durationMillis = 140, easing = FastOutSlowInEasing)
    }

    fun screenDurationMs(): Int = when (this) {
        SPRING -> 240
        SNAPPY -> 200
        FLUID -> 280
        MINIMAL -> 120
    }

    companion object {
        fun fromKey(key: String?): FocusAnimStyle =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: SPRING
    }
}

val LocalFocusAnimStyle = compositionLocalOf { FocusAnimStyle.SPRING }

/** User-configurable app background appearance (Settings -> Appearance). */
enum class AppAppearance(val label: String, val description: String) {
    ARTWORK(
        label = "Artwork",
        description = "Dark, softly tinted by the artwork of what's playing.",
    ),
    MIDNIGHT(
        label = "Midnight",
        description = "A deep navy background.",
    ),
    PURE_BLACK(
        label = "Pure Black",
        description = "True black, for OLED screens.",
    );

    companion object {
        fun fromKey(key: String?): AppAppearance =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: ARTWORK
    }
}

/**
 * Full-screen app backdrop honoring user-selected Appearance:
 * - ARTWORK: Dark base softly tinted by the currently playing / focused artwork
 * - MIDNIGHT: Deep serene navy gradient
 * - PURE_BLACK: True OLED #000000 black
 */
@Composable
fun AppleAuraBackdrop(
    artworkUrl: String?,
    animateDrift: Boolean = false,
    intensity: Float = 0.22f,
    appearance: AppAppearance = AppAppearance.ARTWORK,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    var palette by remember(artworkUrl) {
        mutableStateOf(artworkUrl?.let { FastImageCache.getCachedPalette(it) })
    }
    LaunchedEffect(artworkUrl) {
        if (palette == null && !artworkUrl.isNullOrBlank()) {
            if (FastImageCache.findAnyCached(artworkUrl) == null) {
                FastImageCache.load(artworkUrl, 280)
            }
            palette = FastImageCache.getCachedPalette(artworkUrl)
        }
    }

    val targetPrimary = if (palette != null) Color(palette!!.first) else Color(0xFF1F1A2E)

    val primary by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "aura1",
    )

    val rawCenter = when (appearance) {
        AppAppearance.ARTWORK -> lerp(Color(0xFF0E0E14), primary, intensity.coerceIn(0f, 0.42f))
        AppAppearance.MIDNIGHT -> Color(0xFF122147)
        AppAppearance.PURE_BLACK -> Color.Black
    }
    val rawEdge = when (appearance) {
        AppAppearance.ARTWORK -> Color(0xFF040406)
        AppAppearance.MIDNIGHT -> Color(0xFF060C1C)
        AppAppearance.PURE_BLACK -> Color.Black
    }

    val centerColor by animateColorAsState(
        targetValue = rawCenter,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "auraCenter",
    )
    val edgeColor by animateColorAsState(
        targetValue = rawEdge,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "auraEdge",
    )

    val drift = if (animateDrift && appearance == AppAppearance.ARTWORK) {
        val inf = rememberInfiniteTransition(label = "auraDrift")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "driftX",
        ).value
    } else 0.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                if (appearance == AppAppearance.PURE_BLACK && centerColor == Color.Black && edgeColor == Color.Black) {
                    drawRect(Color.Black)
                } else {
                    val cx = size.width * (0.36f + (drift - 0.5f) * 0.14f)
                    val cy = size.height * 0.24f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(centerColor, edgeColor),
                            center = Offset(cx, cy),
                            radius = size.maxDimension * 0.72f,
                        )
                    )
                }
            },
        content = content,
    )
}

/**
 * Full-screen Apple Music tvOS animated 4-color ambient mesh gradient backdrop (Now Playing).
 */
@Composable
fun AppleMeshBackdrop(
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    var mesh by remember(artworkUrl) {
        mutableStateOf(artworkUrl?.let { FastImageCache.getCachedMesh(it) })
    }
    LaunchedEffect(artworkUrl) {
        if (mesh == null && !artworkUrl.isNullOrBlank()) {
            FastImageCache.load(artworkUrl, 300)
            mesh = FastImageCache.getCachedMesh(artworkUrl)
        }
    }

    val targets = remember(mesh) {
        if (mesh != null && mesh!!.size >= 4) {
            mesh!!.map { Color(it) }
        } else {
            listOf(
                Color(0xFF8E1835),
                Color(0xFF1F2B78),
                Color(0xFF5A1862),
                Color(0xFF0E4B5C),
            )
        }
    }

    val c0 by animateColorAsState(targets[0], tween(750, easing = FastOutSlowInEasing), label = "m0")
    val c1 by animateColorAsState(targets[1], tween(750, easing = FastOutSlowInEasing), label = "m1")
    val c2 by animateColorAsState(targets[2], tween(750, easing = FastOutSlowInEasing), label = "m2")
    val c3 by animateColorAsState(targets[3], tween(750, easing = FastOutSlowInEasing), label = "m3")

    val inf = rememberInfiniteTransition(label = "meshDrift")
    val p1 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "mp1",
    )
    val p2 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(23_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "mp2",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val base = lerp(lerp(c0, c1, 0.5f), lerp(c2, c3, 0.5f), 0.5f)
                drawRect(lerp(base, Color.Black, 0.66f))

                val w = size.width
                val h = size.height
                val r = size.maxDimension * 0.72f

                val o0 = Offset(w * (0.14f + p1 * 0.18f), h * (0.16f + p2 * 0.16f))
                val o1 = Offset(w * (0.86f - p2 * 0.18f), h * (0.18f + p1 * 0.18f))
                val o2 = Offset(w * (0.18f + p2 * 0.20f), h * (0.84f - p1 * 0.16f))
                val o3 = Offset(w * (0.84f - p1 * 0.18f), h * (0.82f - p2 * 0.16f))

                drawCircle(Brush.radialGradient(listOf(c0.copy(alpha = 0.80f), Color.Transparent), o0, r), r, o0)
                drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = 0.72f), Color.Transparent), o1, r), r, o1)
                drawCircle(Brush.radialGradient(listOf(c2.copy(alpha = 0.74f), Color.Transparent), o2, r), r, o2)
                drawCircle(Brush.radialGradient(listOf(c3.copy(alpha = 0.68f), Color.Transparent), o3, r), r, o3)

                drawRect(Color.Black.copy(alpha = 0.28f))
            },
        content = content,
    )
}

/**
 * Offscreen pre-rendered pure-black Gaussian shadow sprite cache.
 * Computes BlurMaskFilter ONCE per unique shape/blur ratio into a tiny bitmap (<=128px).
 * Drawing a shadow then costs a single hardware-filtered GPU quad (~0.2ms) instead of a
 * heavy per-frame BlurMaskFilter pass (~97ms on Android TV GPUs!).
 */
private object ShadowSpriteCache {
    data class Entry(val image: ImageBitmap, val padRatioX: Float, val padRatioY: Float)

    private val cache = ConcurrentHashMap<String, Entry>()

    fun getOrCreate(wPx: Float, hPx: Float, cornerPx: Float, blurPx: Float): Entry {
        val aspectKey = ((wPx / hPx.coerceAtLeast(1f)) * 20).toInt()
        val cornerKey = ((cornerPx / wPx.coerceAtLeast(1f)) * 40).toInt()
        val blurKey = ((blurPx / hPx.coerceAtLeast(1f)) * 32).toInt()
        val key = "${aspectKey}_${cornerKey}_${blurKey}"
        cache[key]?.let { return it }

        val maxSide = 112f
        val scale = if (wPx >= hPx) maxSide / wPx.coerceAtLeast(1f) else maxSide / hPx.coerceAtLeast(1f)
        val bodyW = (wPx * scale).coerceAtLeast(14f)
        val bodyH = (hPx * scale).coerceAtLeast(14f)
        val bl = (blurPx * scale).coerceAtLeast(1.5f)
        val pad = (bl * 2.4f).coerceAtLeast(6f)
        val bmpW = (bodyW + pad * 2f).toInt().coerceAtLeast(28)
        val bmpH = (bodyH + pad * 2f).toInt().coerceAtLeast(28)
        val cr = (cornerPx * scale).coerceAtLeast(1f)

        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            maskFilter = BlurMaskFilter(bl, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawRoundRect(pad, pad, pad + bodyW, pad + bodyH, cr, cr, paint)
        val entry = Entry(
            image = bmp.asImageBitmap(),
            padRatioX = pad / bodyW,
            padRatioY = pad / bodyH,
        )
        cache[key] = entry
        return entry
    }
}

/**
 * 60fps pure-black Gaussian feathered drop shadow (cached GPU sprite — zero per-frame blur!).
 * Uses alphaProvider lambda so drawWithCache NEVER re-executes during focus/fade animations.
 */
fun Modifier.softDropShadow(
    color: Color = Color.Black,
    alpha: Float = 0.72f,
    cornerRadius: Dp = 14.dp,
    blurRadius: Dp = 18.dp,
    offsetY: Dp = 8.dp,
    spread: Dp = 0.dp,
    alphaProvider: (() -> Float)? = null,
): Modifier = this.drawWithCache {
    val blurPx = blurRadius.toPx().coerceAtLeast(1f)
    val dyPx = offsetY.toPx()
    val spPx = spread.toPx()
    val bodyW = (size.width + spPx * 2f).coerceAtLeast(1f)
    val bodyH = (size.height + spPx * 2f).coerceAtLeast(1f)
    val crPx = cornerRadius.toPx() + spPx.coerceAtLeast(0f) * 0.5f
    val entry = ShadowSpriteCache.getOrCreate(bodyW, bodyH, crPx, blurPx)
    val padX = bodyW * entry.padRatioX
    val padY = bodyH * entry.padRatioY
    val dstOffset = IntOffset((-spPx - padX).toInt(), (dyPx - spPx - padY).toInt())
    val dstSize = IntSize((bodyW + padX * 2f).toInt().coerceAtLeast(1), (bodyH + padY * 2f).toInt().coerceAtLeast(1))
    onDrawBehind {
        val a = (alphaProvider?.invoke() ?: alpha).coerceIn(0f, 1f)
        if (a <= 0.01f) return@onDrawBehind
        drawImage(
            image = entry.image,
            dstOffset = dstOffset,
            dstSize = dstSize,
            alpha = a,
        )
    }
}

/**
 * Multi-layer Liquid Glass surface decorator (zero GPU RenderEffect thrashing!).
 * Renders:
 *  - Real feathered Gaussian ambient drop shadow underneath
 *  - Frosted translucent vertical gradient fill
 *  - Soft inner top specular highlight & faint bottom depth shade
 *  - Subtle outer hairline rim
 */
fun Modifier.liquidGlassChrome(
    cornerRadius: Dp,
    fillTop: Color = PulseColors.DockFill,
    fillBottom: Color = PulseColors.DockFillBottom,
    borderColor: Color = PulseColors.DockBorder,
    topHighlight: Color = PulseColors.DockTopBevel,
    bottomShadow: Color = PulseColors.DockBottomShade,
    borderWidth: Dp = 1.dp,
    shadowAlpha: Float = 0.65f,
    shadowSpread: Dp = 14.dp,
): Modifier = this
    .softDropShadow(
        color = Color.Black,
        alpha = shadowAlpha,
        cornerRadius = cornerRadius,
        blurRadius = shadowSpread,
        offsetY = 6.dp,
    )
    .clip(RoundedCornerShape(cornerRadius))
    .background(
        brush = Brush.verticalGradient(colors = listOf(fillTop, fillBottom)),
        shape = RoundedCornerShape(cornerRadius),
    )
    .drawWithContent {
        drawContent()
        val bw = borderWidth.toPx()
        val cr = cornerRadius.toPx()
        // Soft inner top specular highlight
        drawRoundRect(
            brush = Brush.verticalGradient(
                0.0f to topHighlight.copy(alpha = (topHighlight.alpha * 0.72f).coerceAtMost(0.28f)),
                0.16f to topHighlight.copy(alpha = 0.06f),
                0.42f to Color.Transparent,
            ),
            topLeft = Offset(bw, bw),
            size = Size((size.width - bw * 2).coerceAtLeast(0f), (size.height - bw * 2).coerceAtLeast(0f)),
            cornerRadius = CornerRadius((cr - bw).coerceAtLeast(0f), (cr - bw).coerceAtLeast(0f)),
        )
        // Faint bottom inner depth shade
        drawRoundRect(
            brush = Brush.verticalGradient(
                0.78f to Color.Transparent,
                1.0f to bottomShadow.copy(alpha = 0.24f),
            ),
            cornerRadius = CornerRadius(cr, cr),
        )
        // Subtle outer glass rim (only when requested)
        if (borderColor.alpha > 0.01f && borderWidth > 0.dp) {
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(bw * 0.5f, bw * 0.5f),
                size = Size((size.width - bw).coerceAtLeast(0f), (size.height - bw).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = bw),
            )
        }
    }

/** Shared Liquid Glass focusable surface (silky spring scale + lift). */
@Composable
fun TvFocusable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    containerColor: Color = PulseColors.SurfaceGlass,
    focusedColor: Color = PulseColors.SurfaceGlassStrong,
    focusedBorderColor: Color = Color.Transparent,
    idleBorderColor: Color = Color.Transparent,
    scaleOnFocus: Float = 1.055f,
    liftOnFocus: Dp = 2.dp,
    onFocused: () -> Unit = {},
    content: @Composable BoxScope.(Boolean) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale by animateFloatAsState(
        targetValue = if (focused) scaleOnFocus else 1f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "focusScale",
    )
    val liftY by animateDpAsState(
        targetValue = if (focused) -liftOnFocus else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "focusLift",
    )
    val bg by animateColorAsState(
        targetValue = if (focused) focusedColor else containerColor,
        animationSpec = tween(170, easing = AppleSprings.ScreenEase),
        label = "focusBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (focused) focusedBorderColor else idleBorderColor,
        animationSpec = tween(170, easing = AppleSprings.ScreenEase),
        label = "focusBorder",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = liftY.toPx()
            }
            .clip(shape)
            .background(bg, shape)
            .border(
                border = BorderStroke(if (focused) 1.dp else 0.75.dp, borderColor),
                shape = shape,
            )
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        content(focused)
    }
}

@Composable
fun NetImage(
    url: String,
    maxPx: Int,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    iconSize: Dp = 28.dp,
    targetWidth: Dp = Dp.Unspecified,
    targetHeight: Dp = Dp.Unspecified,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val dstW = remember(density, targetWidth, maxPx) {
        if (targetWidth != Dp.Unspecified) {
            with(density) { targetWidth.roundToPx() }.coerceIn(1, 720)
        } else {
            maxPx.coerceIn(1, 720)
        }
    }
    val dstH = remember(density, targetHeight, dstW, maxPx) {
        if (targetHeight != Dp.Unspecified) {
            with(density) { targetHeight.roundToPx() }.coerceIn(1, 720)
        } else {
            dstW
        }
    }
    val crPx = remember(density, shape, dstW, dstH) {
        val sz = Size(dstW.toFloat(), dstH.toFloat())
        shape.topStart.toPx(sz, density).coerceIn(0f, minOf(dstW, dstH) * 0.5f)
    }

    var bmp by remember(url, maxPx, dstW, dstH, crPx) {
        mutableStateOf<Bitmap?>(FastImageCache.getCachedRounded(url, maxPx, dstW, dstH, crPx))
    }
    LaunchedEffect(url, maxPx, dstW, dstH, crPx) {
        if (bmp == null && url.isNotBlank()) {
            bmp = FastImageCache.loadRounded(url, maxPx, dstW, dstH, crPx)
        }
    }

    val currentBmp = bmp?.takeIf { !it.isRecycled }
    val imgBmp = remember(currentBmp) { currentBmp?.asImageBitmap() }

    // Lightweight Box (NO BoxWithConstraints / SubcomposeLayout!) -> silky 60fps horizontal scrolling!
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (imgBmp != null) {
            // Single plain GPU textured quad whose 4 corners are literally alpha=0 in pixel memory.
            // Zero RenderNode outline clip, zero BitmapShader at draw time, zero sharp-corner flicker!
            Image(
                bitmap = imgBmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRoundRect(
                            color = PulseColors.Surface,
                            cornerRadius = CornerRadius(crPx, crPx),
                        )
                    },
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = PulseColors.TextMuted.copy(alpha = 0.6f),
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

/** High-contrast dark-scrimmed glass badge pill. */
@Composable
fun BadgePill(
    text: String,
    color: Color = PulseColors.Mint,
    modifier: Modifier = Modifier,
    scrim: Color = Color(0xBA0A0A0E),
) {
    if (text.isBlank()) return
    Box(
        modifier = modifier
            .background(scrim, RoundedCornerShape(6.dp))
            .border(0.75.dp, color.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
fun TrackCard(
    track: Track,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    modifier: Modifier = Modifier,
    width: Dp = 132.dp,
    cornerRadius: Dp = 12.dp,
    showBadge: Boolean = false,
) {
    ParallaxArtworkCard(
        title = track.title,
        subtitle = track.artist,
        artworkUrl = track.artworkUrl,
        badgeText = if (showBadge) track.formatBadge else "",
        badgeColor = when {
            track.formatBadge.contains("FLAC") -> PulseColors.Mint
            track.formatBadge == "YT" -> PulseColors.AccentSoft
            else -> Color.White
        },
        isCircle = false,
        onClick = onClick,
        onFocused = onFocused,
        modifier = modifier,
        width = width,
        cornerRadius = cornerRadius,
    )
}

@Composable
fun MusicItemCard(
    item: MusicItem,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    modifier: Modifier = Modifier,
    itemFocusRequester: FocusRequester? = null,
    width: Dp = 132.dp,
    cornerRadius: Dp = 12.dp,
    showBadge: Boolean = false,
    aspectRatio: Float = 1f,
) {
    ParallaxArtworkCard(
        title = item.title,
        subtitle = item.subtitle,
        artworkUrl = item.artworkUrl,
        badgeText = if (showBadge) when (item.kind) {
            MusicKind.ALBUM -> "ALBUM"
            MusicKind.PLAYLIST -> "PLAYLIST"
            MusicKind.ARTIST -> "ARTIST"
            MusicKind.SONG -> "YT"
        } else "",
        badgeColor = when (item.kind) {
            MusicKind.ALBUM -> PulseColors.Mint
            MusicKind.PLAYLIST -> PulseColors.Blue
            MusicKind.ARTIST -> Color.White
            MusicKind.SONG -> PulseColors.AccentSoft
        },
        isCircle = item.kind == MusicKind.ARTIST,
        onClick = onClick,
        onFocused = onFocused,
        modifier = modifier,
        itemFocusRequester = itemFocusRequester,
        width = width,
        cornerRadius = cornerRadius,
        aspectRatio = aspectRatio,
    )
}

/**
 * Shared 60fps Apple TV / tvOS Liquid Glass artwork card:
 * - Scale 1.07f focused / 1.0f unfocused
 * - Shift upward translateY(-3.dp) (~-6px @ 1080p)
 * - Deep diffused ambient shadow on focus
 * - Specular edge sheen (1px rgba(255,255,255,0.35)) + diagonal glass reflection + upper radial glint
 * - Text shifts down gently (+4.dp) and brightens to #FFFFFF when focused
 */
@Composable
fun ParallaxArtworkCard(
    title: String,
    subtitle: String,
    artworkUrl: String,
    badgeText: String = "",
    badgeColor: Color = Color.White,
    isCircle: Boolean = false,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    modifier: Modifier = Modifier,
    itemFocusRequester: FocusRequester? = null,
    width: Dp = 132.dp,
    cornerRadius: Dp = 12.dp,
    aspectRatio: Float = 1f,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    // Defer animation State reads strictly to draw/graphicsLayer phases -> ZERO per-frame recomposition!
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.06f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "cardScale",
    )
    val liftY = animateDpAsState(
        targetValue = if (focused) (-3).dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "cardLift",
    )
    val textDropY = animateDpAsState(
        targetValue = if (focused) 4.dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "cardTextDrop",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.90f else 0.0f,
        animationSpec = tween(240, easing = AppleSprings.ScreenEase),
        label = "cardShadowAlpha",
    )
    val titleAlpha = animateFloatAsState(
        targetValue = if (focused) 1.0f else 0.90f,
        animationSpec = tween(200, easing = AppleSprings.ScreenEase),
        label = "cardTitleAlpha",
    )
    val subAlpha = animateFloatAsState(
        targetValue = if (focused) 0.80f else 0.58f,
        animationSpec = tween(200, easing = AppleSprings.ScreenEase),
        label = "cardSubAlpha",
    )
    val artworkShape = remember(isCircle, cornerRadius) {
        if (isCircle) RoundedCornerShape(percent = 50) else RoundedCornerShape(cornerRadius)
    }

    // No alpha < 1f offscreen HardwareLayer toggle on the Column -> eliminates 1-frame snap on focus!
    Column(
        modifier = modifier
            .width(width)
            .zIndex(if (focused) 2f else 0f)
            .then(if (itemFocusRequester != null) Modifier.focusRequester(itemFocusRequester) else Modifier)
            .onFocusChanged { fs ->
                focused = fs.isFocused
                if (fs.isFocused) onFocused()
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                    translationY = liftY.value.toPx()
                }
                .softDropShadow(
                    color = Color.Black,
                    cornerRadius = cornerRadius,
                    blurRadius = 18.dp,
                    offsetY = 9.dp,
                    spread = 1.dp,
                    alphaProvider = { 0.88f * shadowAlpha.value },
                ),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val targetH = remember(width, aspectRatio) { width / aspectRatio }
                NetImage(
                    url = artworkUrl,
                    maxPx = if (aspectRatio > 1.2f) 420 else 320,
                    shape = artworkShape,
                    targetWidth = width,
                    targetHeight = targetH,
                    modifier = Modifier.fillMaxSize(),
                )
                if (badgeText.isNotBlank() && !isCircle) {
                    BadgePill(
                        text = badgeText,
                        color = badgeColor,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Column(
            modifier = Modifier.graphicsLayer { translationY = textDropY.value.toPx() },
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .height(15.dp)
                    .graphicsLayer { alpha = titleAlpha.value },
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                color = Color.White,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .height(14.dp)
                    .graphicsLayer { alpha = subAlpha.value },
            )
        }
    }
}

/**
 * HOME Row 1 — Tall Rounded Mix Portrait Card ("Top Picks for You")
 * - Full-bleed rich artwork / abstract mesh gradient backdrop
 * - Subtle top-left Apple Music–style branding eyebrow
 * - Bottom frosted glass info footer (~26% height) with hairline top border
 */
@Composable
fun MixPortraitCard(
    brandTag: String,
    title: String,
    subtitle: String,
    artworkUrl: String,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    fallbackColors: Pair<Color, Color> = Color(0xFF8E1835) to Color(0xFF28123C),
    modifier: Modifier = Modifier,
    itemFocusRequester: FocusRequester? = null,
    width: Dp = 192.dp,
    cardHeight: Dp = 224.dp,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    var palette by remember(artworkUrl) {
        mutableStateOf(artworkUrl.takeIf { it.isNotBlank() }?.let { FastImageCache.getCachedPalette(it) })
    }
    LaunchedEffect(artworkUrl) {
        if (palette == null && artworkUrl.isNotBlank()) {
            FastImageCache.load(artworkUrl, 360)
            palette = FastImageCache.getCachedPalette(artworkUrl)
        }
    }

    val tintA = if (palette != null) Color(palette!!.first) else fallbackColors.first
    val tintB = if (palette != null) Color(palette!!.second) else fallbackColors.second

    val animStyle = LocalFocusAnimStyle.current
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.06f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "mixScale",
    )
    val liftY = animateDpAsState(
        targetValue = if (focused) (-3).dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "mixLift",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.92f else 0.32f,
        animationSpec = tween(240, easing = AppleSprings.ScreenEase),
        label = "mixShadow",
    )
    val cr = 14.dp
    val cardShape = remember { RoundedCornerShape(cr) }

    Box(
        modifier = modifier
            .width(width)
            .height(cardHeight)
            .zIndex(if (focused) 2f else 0f)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
                translationY = liftY.value.toPx()
            }
            .softDropShadow(
                color = Color.Black,
                cornerRadius = cr,
                blurRadius = 20.dp,
                offsetY = 10.dp,
                spread = 1.dp,
                alphaProvider = { 0.90f * shadowAlpha.value },
            )
            .then(if (itemFocusRequester != null) Modifier.focusRequester(itemFocusRequester) else Modifier)
            .onFocusChanged { fs ->
                focused = fs.isFocused
                if (fs.isFocused) onFocused()
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(tintA, tintB),
                        start = Offset(0f, 0f),
                        end = Offset(400f, 520f),
                    ),
                    shape = cardShape,
                ),
        ) {
        // Full-bleed artwork (shares maxPx=360 with palette fetch -> zero double download!)
        NetImage(
            url = artworkUrl,
            maxPx = 360,
            shape = cardShape,
            targetWidth = width,
            targetHeight = cardHeight,
            modifier = Modifier.fillMaxSize(),
            iconSize = 48.dp,
        )

        // Top subtle vignette for crisp mini brand badge legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.TopCenter)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.48f), Color.Transparent),
                    ),
                    shape = RoundedCornerShape(topStart = cr, topEnd = cr),
                ),
        )

        // Top-left mini branding mark
        if (brandTag.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = brandTag,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp,
                )
            }
        }

        // Bottom Frosted Info Footer (~26% height, translucent tinted glass + top hairline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight * 0.28f)
                .align(Alignment.BottomCenter)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(tintA, Color(0xFF0A0A0E), 0.56f).copy(alpha = 0.84f),
                            lerp(tintB, Color(0xFF060609), 0.66f).copy(alpha = 0.94f),
                        )
                    ),
                    shape = RoundedCornerShape(bottomStart = cr, bottomEnd = cr),
                )
                .drawWithContent {
                    drawContent()
                    // Hairline top specular divider (1px rgba(255,255,255,0.14))
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f),
                        start = Offset(0f, 0.5f),
                        end = Offset(size.width, 0.5f),
                        strokeWidth = 1f,
                    )
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        }
    }
}

/**
 * EXPLORE Row 1 — Featured Editorial Hero Card
 * - Eyebrow, Title & Subtitle rendered ABOVE the card (Apple Music tvOS "New" layout)
 * - Uses balanced 1.42f ratio so square album covers keep faces & logos intact without heavy cropping
 * - Deferred graphicsLayer spring scale/lift + metadata lift & contrast shift (zero per-frame recomposition!)
 */
@Composable
fun WideHeroCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    artworkUrl: String,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    modifier: Modifier = Modifier,
    itemFocusRequester: FocusRequester? = null,
    width: Dp = 236.dp,
    aspectRatio: Float = 1.42f,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.065f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "heroScale",
    )
    val liftY = animateDpAsState(
        targetValue = if (focused) (-2).dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "heroLift",
    )
    val textLiftY = animateDpAsState(
        targetValue = if (focused) (-4.5).dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "heroTextLift",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.90f else 0f,
        animationSpec = tween(220, easing = AppleSprings.ScreenEase),
        label = "heroShadow",
    )
    val eyebrowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.90f else 0.50f,
        animationSpec = tween(190, easing = AppleSprings.ScreenEase),
        label = "heroEyebrowAlpha",
    )
    val titleAlpha = animateFloatAsState(
        targetValue = if (focused) 1.0f else 0.80f,
        animationSpec = tween(190, easing = AppleSprings.ScreenEase),
        label = "heroTitleAlpha",
    )
    val subAlpha = animateFloatAsState(
        targetValue = if (focused) 0.84f else 0.50f,
        animationSpec = tween(190, easing = AppleSprings.ScreenEase),
        label = "heroSubAlpha",
    )
    val cr = 13.dp
    val cardShape = remember { RoundedCornerShape(cr) }
    val heroHeight = remember(width, aspectRatio) { width / aspectRatio }

    Column(
        modifier = modifier
            .width(width)
            .zIndex(if (focused) 2f else 0f),
    ) {
        // Metadata strictly ABOVE the card; lifts cleanly away from scaling artwork on focus!
        Column(
            modifier = Modifier.graphicsLayer { translationY = textLiftY.value.toPx() },
        ) {
            Text(
                text = eyebrow.uppercase(),
                color = Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = eyebrowAlpha.value },
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = titleAlpha.value },
            )
            Text(
                text = subtitle,
                color = Color.White,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = subAlpha.value },
            )
        }
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                    translationY = liftY.value.toPx()
                }
                .softDropShadow(
                    color = Color.Black,
                    cornerRadius = cr,
                    blurRadius = 20.dp,
                    offsetY = 10.dp,
                    spread = 1.dp,
                    alphaProvider = { shadowAlpha.value },
                )
                .then(if (itemFocusRequester != null) Modifier.focusRequester(itemFocusRequester) else Modifier)
                .onFocusChanged { fs ->
                    focused = fs.isFocused
                    if (fs.isFocused) onFocused()
                }
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                NetImage(
                    url = artworkUrl,
                    maxPx = 480,
                    shape = cardShape,
                    targetWidth = width,
                    targetHeight = heroHeight,
                    modifier = Modifier.fillMaxSize(),
                    iconSize = 40.dp,
                )
                // Subtle bottom gradient inside image for rich visual weight
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f)),
                            ),
                            shape = RoundedCornerShape(bottomStart = cr, bottomEnd = cr),
                        ),
                )
            }
        }
    }
}

/** Apple Music capsule pill button (Liquid Glass finish). */
@Composable
fun TvActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = PulseColors.Accent,
    filled: Boolean = false,
) {
    TvFocusable(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(percent = 50),
        containerColor = if (filled) accent else Color(0x20FFFFFF),
        focusedColor = Color.White,
        focusedBorderColor = Color.Transparent,
        idleBorderColor = Color.Transparent,
        scaleOnFocus = 1.055f,
        liftOnFocus = 2.dp,
    ) { focused ->
        Text(
            text = label,
            color = if (focused) Color(0xFF101014) else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** Live 3-bar animated Apple Music equalizer. */
@Composable
fun MiniEqualizer(
    isPlaying: Boolean,
    color: Color = PulseColors.Accent,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "eq")
    val b1 by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq1",
    )
    val b2 by inf.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq2",
    )
    val b3 by inf.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq3",
    )

    Row(
        modifier = modifier.height(12.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (h in listOf(if (isPlaying) b1 else 0.35f, if (isPlaying) b2 else 0.6f, if (isPlaying) b3 else 0.4f)) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(12.dp)
                    .graphicsLayer {
                        scaleY = h
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    }
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/** Backwards-compatible alias used by RadioScreen. */
@Composable
fun EditorialPortraitCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    artworkUrl: String,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    fallbackColor: Color = Color(0xFF3E3550),
    modifier: Modifier = Modifier,
    width: Dp = 192.dp,
    cardHeight: Dp = 224.dp,
) {
    MixPortraitCard(
        brandTag = eyebrow,
        title = title,
        subtitle = subtitle,
        artworkUrl = artworkUrl,
        onClick = onClick,
        onFocused = onFocused,
        fallbackColors = fallbackColor to Color(0xFF141022),
        modifier = modifier,
        width = width,
        cardHeight = cardHeight,
    )
}

fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
