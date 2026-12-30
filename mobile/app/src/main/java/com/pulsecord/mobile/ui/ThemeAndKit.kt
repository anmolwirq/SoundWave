package com.pulsecord.mobile.ui

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsecord.mobile.data.FastImageCache
import com.pulsecord.mobile.data.MusicItem
import com.pulsecord.mobile.data.MusicKind
import com.pulsecord.mobile.data.Track

/**
 * SoundWave Mobile — Pure OLED Black + iOS 26 Liquid Glass Design System.
 */
object PulseColors {
    val Background = Color(0xFF000000)
    val BackgroundElevated = Color(0xFF0E0E12)
    val Surface = Color(0xFF16161C)
    val ChipFill = Color(0xFF1A1A20)
    val GlassFillTop = Color(0xB82E2E36)
    val GlassFillBottom = Color(0xD414141A)
    val GlassBorder = Color(0x30FFFFFF)
    val GlassSpecular = Color(0x40FFFFFF)
    val BorderHairline = Color(0x1CFFFFFF)

    val Accent = Color(0xFFFA2D48)
    val AccentSoft = Color(0xFFFF4D66)
    val ReplayRed = Color(0xFFD92638)
    val Mint = Color(0xFF34D399)
    val Blue = Color(0xFF60A5FA)
    val Amber = Color(0xFFFBBF24)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9E9EA7)
    val TextMuted = Color(0xFF6E6E78)
}

object AppleSprings {
    val Ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val Press = spring<Float>(dampingRatio = 0.72f, stiffness = 460f)
    val Sheet = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
    val Pill = spring<Float>(dampingRatio = 0.78f, stiffness = 360f)
}

enum class FocusAnimStyle(val label: String, val description: String) {
    SPRING("Smooth Spring", "Fluid spring physics with an organic settle."),
    SNAPPY("Snappy Bounce", "Lively pop and fast touch feedback."),
    FLUID("Fluid Glide", "Calm cubic-bezier glide with zero bounce."),
    MINIMAL("Minimal", "Fast, crisp transitions.");

    fun focusFloatSpec(): AnimationSpec<Float> = when (this) {
        SPRING -> spring(dampingRatio = 0.72f, stiffness = 330f)
        SNAPPY -> spring(dampingRatio = 0.56f, stiffness = 450f)
        FLUID -> tween(durationMillis = 280, easing = AppleSprings.Ease)
        MINIMAL -> tween(durationMillis = 120, easing = FastOutSlowInEasing)
    }

    fun screenDurationMs(): Int = when (this) {
        SPRING -> 220
        SNAPPY -> 180
        FLUID -> 260
        MINIMAL -> 120
    }

    companion object {
        fun fromKey(key: String?): FocusAnimStyle =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: SPRING
    }
}

val LocalFocusAnimStyle = compositionLocalOf { FocusAnimStyle.SPRING }

enum class AppAppearance(val label: String, val description: String) {
    PURE_BLACK("Pure Black", "True OLED #000000 black for max contrast."),
    ARTWORK("Artwork", "Dark obsidian softly tinted by the active artwork."),
    MIDNIGHT("Midnight", "A deep serene navy gradient backdrop.");

    companion object {
        fun fromKey(key: String?): AppAppearance =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: PURE_BLACK
    }
}

/** Authentic Liquid Glass pill surface with deep readable frosting, specular rim, and soft shadow. */
fun Modifier.liquidGlassSurface(
    shape: Shape = CircleShape,
    elevation: Dp = 20.dp,
    alphaBoost: Float = 1f,
): Modifier = this
    .shadow(elevation, shape, ambientColor = Color.Black, spotColor = Color.Black)
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF2B2B34).copy(alpha = (0.91f * alphaBoost).coerceAtMost(0.96f)),
                Color(0xFF14141A).copy(alpha = (0.95f * alphaBoost).coerceAtMost(0.98f)),
                Color(0xFF1C1C24).copy(alpha = (0.93f * alphaBoost).coerceAtMost(0.97f)),
            ),
        ),
        shape = shape,
    )
    .border(
        width = 0.85.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.36f),
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.24f),
            ),
        ),
        shape = shape,
    )

/** Subtle spring press-scale for tactile cards & buttons. */
@Composable
fun Modifier.springClickable(
    enabled: Boolean = true,
    scaleDown: Float = 0.96f,
    haptic: Boolean = false,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = AppleSprings.Press,
        label = "pressScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = {
                if (haptic) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        )
}

/** Iconic 3-arc SoundWave emblem used in the Home logo, Radio mix cards, and Mood cards. */
@Composable
fun SoundWaveEmblem(
    color: Color = Color.White,
    strokeWidthDp: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = strokeWidthDp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)

        // Bottom arc (widest)
        val p1 = Path().apply {
            moveTo(w * 0.08f, h * 0.72f)
            quadraticTo(w * 0.50f, h * 0.96f, w * 0.92f, h * 0.72f)
        }
        // Middle arc
        val p2 = Path().apply {
            moveTo(w * 0.14f, h * 0.45f)
            quadraticTo(w * 0.50f, h * 0.67f, w * 0.86f, h * 0.45f)
        }
        // Top arc (narrowest)
        val p3 = Path().apply {
            moveTo(w * 0.22f, h * 0.19f)
            quadraticTo(w * 0.50f, h * 0.39f, w * 0.78f, h * 0.19f)
        }
        drawPath(p1, color = color, style = stroke)
        drawPath(p2, color = color, style = stroke)
        drawPath(p3, color = color, style = stroke)
    }
}

/** Top-right circular glass Settings/Profile button matching every screen header. */
@Composable
fun TopCircleGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .liquidGlassSurface(CircleShape, elevation = 10.dp, alphaBoost = 0.85f)
            .springClickable(scaleDown = 0.90f, haptic = true, onClick = onClick),
    ) {
        Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = "Settings",
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Large bold page header matching Explore / Radio / Library / Search references. */
@Composable
fun LargeScreenHeader(
    title: String,
    onOpenSettings: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
    ) {
        Text(
            text = title,
            color = PulseColors.TextPrimary,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.9).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
            Spacer(Modifier.width(8.dp))
        }
        TopCircleGlassButton(onClick = onOpenSettings)
    }
}

/** Full-screen adaptive app backdrop (defaults to crisp true OLED Black). */
@Composable
fun AppleAuraBackdrop(
    artworkUrl: String?,
    appearance: AppAppearance = AppAppearance.PURE_BLACK,
    intensity: Float = 0.28f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    var palette by remember(artworkUrl) {
        mutableStateOf(artworkUrl?.let { FastImageCache.getCachedPalette(it) })
    }
    LaunchedEffect(artworkUrl) {
        if (palette == null && !artworkUrl.isNullOrBlank() && appearance == AppAppearance.ARTWORK) {
            if (FastImageCache.findAnyCached(artworkUrl) == null) {
                FastImageCache.load(artworkUrl, 280)
            }
            palette = FastImageCache.getCachedPalette(artworkUrl)
        }
    }

    val targetPrimary = if (palette != null) Color(palette!!.first) else Color(0xFF281A38)
    val primary by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "mobileAura",
    )

    val topColor by animateColorAsState(
        targetValue = when (appearance) {
            AppAppearance.PURE_BLACK -> Color.Black
            AppAppearance.ARTWORK -> lerp(Color(0xFF0A0A10), primary, intensity.coerceIn(0f, 0.42f))
            AppAppearance.MIDNIGHT -> Color(0xFF102044)
        },
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "auraTop",
    )
    val bottomColor by animateColorAsState(
        targetValue = when (appearance) {
            AppAppearance.PURE_BLACK -> Color.Black
            AppAppearance.ARTWORK -> Color(0xFF020204)
            AppAppearance.MIDNIGHT -> Color(0xFF040812)
        },
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "auraBottom",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                if (appearance == AppAppearance.PURE_BLACK && topColor == Color.Black) {
                    drawRect(Color.Black)
                } else {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to topColor,
                            0.42f to lerp(topColor, bottomColor, 0.72f),
                            1f to bottomColor,
                        )
                    )
                }
            },
        content = content,
    )
}

/** Atmospheric blurred artwork backdrop for Now Playing & Album Detail screens. */
@Composable
fun BlurredArtworkBackdrop(
    artworkUrl: String?,
    appearance: AppAppearance = AppAppearance.ARTWORK,
    scrimAlpha: Float = 0.46f,
    modifier: Modifier = Modifier,
) {
    var bmp by remember(artworkUrl) {
        mutableStateOf(artworkUrl?.let { FastImageCache.getCachedBlurredBackdrop(it) })
    }
    LaunchedEffect(artworkUrl) {
        if (bmp == null && !artworkUrl.isNullOrBlank()) {
            bmp = FastImageCache.loadBlurredBackdrop(artworkUrl)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                when (appearance) {
                    AppAppearance.MIDNIGHT -> Color(0xFF081229)
                    else -> Color(0xFF040406)
                }
            )
    ) {
        val current = bmp?.takeIf { !it.isRecycled }
        if (current != null) {
            val img = remember(current) { current.asImageBitmap() }
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (appearance == AppAppearance.PURE_BLACK) 0.56f else 0.85f },
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = scrimAlpha * 0.65f),
                            0.55f to Color.Black.copy(alpha = scrimAlpha),
                            1f to Color.Black.copy(alpha = (scrimAlpha + 0.36f).coerceAtMost(0.94f)),
                        )
                    )
            )
        }
    }
}

/** Smooth pixel-baked rounded network image via FastImageCache. */
@Composable
fun NetImage(
    url: String,
    maxPx: Int,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    iconSize: Dp = 26.dp,
    targetWidth: Dp = Dp.Unspecified,
    targetHeight: Dp = Dp.Unspecified,
) {
    val density = LocalDensity.current
    val dstW = remember(density, targetWidth, maxPx) {
        if (targetWidth != Dp.Unspecified) {
            with(density) { targetWidth.roundToPx() }.coerceIn(1, 960)
        } else {
            maxPx.coerceIn(1, 960)
        }
    }
    val dstH = remember(density, targetHeight, dstW, maxPx) {
        if (targetHeight != Dp.Unspecified) {
            with(density) { targetHeight.roundToPx() }.coerceIn(1, 960)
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

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (imgBmp != null) {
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

@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    fill: Color = Color(0xFF141418),
    borderColor: Color = PulseColors.BorderHairline,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill, shape)
            .border(0.75.dp, borderColor, shape),
        content = content,
    )
}

@Composable
fun BadgePill(
    text: String,
    modifier: Modifier = Modifier,
    bgColor: Color = Color(0x66000000),
    textColor: Color = Color.White,
) {
    Box(
        modifier = modifier
            .background(bgColor, RoundedCornerShape(6.dp))
            .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp,
            maxLines = 1,
        )
    }
}

/** Crisp Apple Music section header with optional chevron arrow (>). */
@Composable
fun SectionHeader(
    title: String,
    subtitle: String = "",
    showChevron: Boolean = false,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .then(
                if (onAction != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onAction,
                ) else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = PulseColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = PulseColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.45).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showChevron) {
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = PulseColors.TextSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** Tall portrait editorial card for Home "Top Picks for You" & Radio "Your Mixes". */
@Composable
fun TopPickPortraitCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    artworkUrl: String,
    fallbackGradient: List<Color> = listOf(Color(0xFFFF5F6D), Color(0xFFFF9A44)),
    width: Dp = 232.dp,
    height: Dp = 304.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(Brush.linearGradient(fallbackGradient))
            .border(0.6.dp, Color.White.copy(alpha = 0.14f), shape)
            .springClickable(scaleDown = 0.965f, haptic = true, onClick = onClick),
    ) {
        if (artworkUrl.isNotBlank()) {
            NetImage(
                url = artworkUrl,
                maxPx = 640,
                targetWidth = width,
                targetHeight = height,
                shape = shape,
                iconSize = 48.dp,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.48f to Color.Black.copy(alpha = 0.08f),
                        0.72f to Color.Black.copy(alpha = 0.62f),
                        1f to Color.Black.copy(alpha = 0.88f),
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            if (eyebrow.isNotBlank()) {
                Text(
                    text = eyebrow,
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 24.sp,
                letterSpacing = (-0.3).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Crisp square card matching Albums & singles, Forgotten favorites, Your daily discover, etc. */
@Composable
fun SquareMediaCard(
    title: String,
    subtitle: String,
    artworkUrl: String,
    badge: String = "",
    size: Dp = 160.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(size)
            .springClickable(scaleDown = 0.955f, haptic = true, onClick = onClick),
    ) {
        Box(modifier = Modifier.size(size)) {
            NetImage(
                url = artworkUrl,
                maxPx = 420,
                targetWidth = size,
                targetHeight = size,
                shape = RoundedCornerShape(12.dp),
                iconSize = 32.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
            )
            if (badge.isNotBlank()) {
                BadgePill(
                    text = badge,
                    bgColor = Color(0xAA000000),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp),
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = title,
            color = PulseColors.TextPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.15).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                color = PulseColors.TextSecondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Wide 16:10 card for Music Videos / Live Sessions shelves. */
@Composable
fun WideVideoCard(
    title: String,
    subtitle: String,
    artworkUrl: String,
    width: Dp = 232.dp,
    height: Dp = 144.dp,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(width)
            .springClickable(scaleDown = 0.96f, haptic = true, onClick = onClick),
    ) {
        NetImage(
            url = artworkUrl,
            maxPx = 520,
            targetWidth = width,
            targetHeight = height,
            shape = RoundedCornerShape(12.dp),
            iconSize = 32.dp,
            modifier = Modifier
                .width(width)
                .height(height)
                .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = title,
            color = PulseColors.TextPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = PulseColors.TextSecondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Circular card for Artists on shelves & search results. */
@Composable
fun ArtistCircleCard(
    name: String,
    subtitle: String = "Artist",
    artworkUrl: String,
    size: Dp = 132.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(size)
            .springClickable(scaleDown = 0.95f, haptic = true, onClick = onClick),
    ) {
        NetImage(
            url = artworkUrl,
            maxPx = 360,
            targetWidth = size,
            targetHeight = size,
            shape = RoundedCornerShape(percent = 50),
            iconSize = 30.dp,
            modifier = Modifier
                .size(size)
                .border(0.75.dp, Color.White.copy(alpha = 0.12f), CircleShape),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = name,
            color = PulseColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = PulseColors.TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Polymorphic card for YT Music shelf items. */
@Composable
fun MusicItemShelfCard(
    item: MusicItem,
    onClick: () -> Unit,
    size: Dp = 160.dp,
) {
    if (item.kind == MusicKind.ARTIST) {
        ArtistCircleCard(
            name = item.title,
            subtitle = item.subtitle.ifBlank { "Artist" },
            artworkUrl = item.artworkUrl,
            size = size - 16.dp,
            onClick = onClick,
        )
    } else {
        SquareMediaCard(
            title = item.title,
            subtitle = item.subtitle,
            artworkUrl = item.artworkUrl,
            badge = if (item.kind == MusicKind.ALBUM) "" else "",
            size = size,
            onClick = onClick,
        )
    }
}

/** Compact 4-row column row matching Recents / Listen again / Song mixes / Trending! */
@Composable
fun CompactSongRow(
    title: String,
    subtitle: String,
    artworkUrl: String,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 2.dp),
    ) {
        Box(modifier = Modifier.size(48.dp)) {
            NetImage(
                url = artworkUrl,
                maxPx = 160,
                targetWidth = 48.dp,
                targetHeight = 48.dp,
                shape = RoundedCornerShape(8.dp),
                iconSize = 18.dp,
                modifier = Modifier.fillMaxSize(),
            )
            if (isCurrent) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.56f)),
                ) {
                    MiniEqualizer(isPlaying = isPlaying, color = PulseColors.Accent)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isCurrent) PulseColors.AccentSoft else PulseColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.15).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                color = PulseColors.TextSecondary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = { onMoreClick?.invoke() ?: onClick() },
            modifier = Modifier.size(32.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More",
                tint = PulseColors.TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Vibrant flat-color "Find Your Mood" card matching reference screenshot #8! */
@Composable
fun MoodColorSquareCard(
    label: String,
    bgColor: Color,
    iconType: Int,
    size: Dp = 152.dp,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(size)
            .springClickable(scaleDown = 0.95f, haptic = true, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .background(bgColor),
        ) {
            // Subtle top-right SoundWave wave badge
            SoundWaveEmblem(
                color = Color.White.copy(alpha = 0.85f),
                strokeWidthDp = 2.2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(width = 22.dp, height = 14.dp),
            )
            // Minimalist white outline emblem matching Feel Good / Relax / Energy
            Canvas(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(86.dp),
            ) {
                val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                val w = this.size.width
                val h = this.size.height
                when (iconType % 4) {
                    0 -> {
                        // Four-point sparkle star (Feel Good)
                        val p = Path().apply {
                            moveTo(w * 0.5f, h * 0.04f)
                            quadraticTo(w * 0.52f, h * 0.48f, w * 0.96f, h * 0.5f)
                            quadraticTo(w * 0.52f, h * 0.52f, w * 0.5f, h * 0.96f)
                            quadraticTo(w * 0.48f, h * 0.52f, w * 0.04f, h * 0.5f)
                            quadraticTo(w * 0.48f, h * 0.48f, w * 0.5f, h * 0.04f)
                            close()
                        }
                        drawPath(p, color = Color.White.copy(alpha = 0.78f), style = stroke)
                    }
                    1 -> {
                        // Stacked zen stones / ovals (Relax)
                        drawOval(Color.White.copy(alpha = 0.78f), Offset(w * 0.24f, h * 0.14f), Size(w * 0.52f, h * 0.22f), style = stroke)
                        drawOval(Color.White.copy(alpha = 0.78f), Offset(w * 0.14f, h * 0.36f), Size(w * 0.72f, h * 0.26f), style = stroke)
                        drawOval(Color.White.copy(alpha = 0.78f), Offset(w * 0.06f, h * 0.62f), Size(w * 0.88f, h * 0.26f), style = stroke)
                    }
                    2 -> {
                        // Concentric pulse rings (Focus / Deep)
                        drawCircle(Color.White.copy(alpha = 0.78f), radius = w * 0.18f, style = stroke)
                        drawCircle(Color.White.copy(alpha = 0.65f), radius = w * 0.33f, style = stroke)
                        drawCircle(Color.White.copy(alpha = 0.48f), radius = w * 0.46f, style = stroke)
                    }
                    else -> {
                        // Energy wave bars
                        drawLine(Color.White.copy(alpha = 0.78f), Offset(w * 0.16f, h * 0.65f), Offset(w * 0.16f, h * 0.35f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = 0.85f), Offset(w * 0.38f, h * 0.84f), Offset(w * 0.38f, h * 0.16f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = 0.85f), Offset(w * 0.62f, h * 0.76f), Offset(w * 0.62f, h * 0.24f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = 0.78f), Offset(w * 0.84f, h * 0.62f), Offset(w * 0.84f, h * 0.38f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = label,
            color = PulseColors.TextPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** 2-column Explore & Search mood card (smooth tinted gradient, optional artwork blend). */
@Composable
fun ExploreMoodCard(
    label: String,
    accentColor: Color,
    artworkUrl: String = "",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val bgBrush = if (artworkUrl.isNotBlank()) {
        Brush.horizontalGradient(
            0f to accentColor.copy(alpha = 0.94f),
            0.22f to accentColor.copy(alpha = 0.86f),
            0.34f to accentColor.copy(alpha = 0.42f),
            1f to accentColor.copy(alpha = 0.20f),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.92f),
                lerp(accentColor, Color(0xFF0A0A0E), 0.56f),
            ),
        )
    }
    Box(
        modifier = modifier
            .height(94.dp)
            .clip(shape)
            .background(bgBrush)
            .border(0.6.dp, Color.White.copy(alpha = 0.14f), shape)
            .springClickable(scaleDown = 0.96f, haptic = true, onClick = onClick),
    ) {
        if (artworkUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .fillMaxHeight()
                    .align(Alignment.CenterEnd),
            ) {
                NetImage(
                    url = artworkUrl,
                    maxPx = 300,
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.42f },
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to accentColor.copy(alpha = 0.72f),
                                0.35f to accentColor.copy(alpha = 0.22f),
                                1f to Color.Black.copy(alpha = 0.38f),
                            )
                        )
                )
            }
        }
        Text(
            text = label,
            color = Color.White,
            style = androidx.compose.ui.text.TextStyle(
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color.Black.copy(alpha = 0.55f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 6f,
                ),
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 11.dp, end = 8.dp),
        )
    }
}

/** 3-column glossy Radio Station Mix card matching reference screenshot #1! */
@Composable
fun RadioMixBadgeCard(
    title: String,
    colors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(116.dp)
            .clip(shape)
            .background(
                Brush.radialGradient(
                    colors = colors,
                    center = Offset(120f, 80f),
                    radius = 280f,
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.10f))
                ),
                shape = shape,
            )
            .springClickable(scaleDown = 0.94f, haptic = true, onClick = onClick),
    ) {
        // Subtle glossy highlight across upper-half
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.55f)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
        )
        SoundWaveEmblem(
            color = Color.White,
            strokeWidthDp = 4.2.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 14.dp)
                .size(width = 48.dp, height = 34.dp),
        )
        Text(
            text = title,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
        )
    }
}

/** Clean touchable song row for Search, Library, Album Detail, and Queue. */
@Composable
fun TrackListRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    indexNumber: Int? = null,
    isLiked: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    showArtwork: Boolean = true,
) {
    val bgColor = if (isCurrent) Color.White.copy(alpha = 0.08f) else Color.Transparent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (indexNumber != null && !showArtwork) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.width(26.dp)) {
                if (isCurrent) {
                    MiniEqualizer(isPlaying = isPlaying, color = PulseColors.Accent)
                } else {
                    Text(
                        text = indexNumber.toString(),
                        color = PulseColors.TextMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
        }

        if (showArtwork) {
            Box(modifier = Modifier.size(48.dp)) {
                NetImage(
                    url = track.artworkUrl,
                    maxPx = 180,
                    targetWidth = 48.dp,
                    targetHeight = 48.dp,
                    shape = RoundedCornerShape(9.dp),
                    iconSize = 20.dp,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isCurrent) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color.Black.copy(alpha = 0.56f)),
                    ) {
                        MiniEqualizer(isPlaying = isPlaying, color = PulseColors.Accent)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) PulseColors.AccentSoft else PulseColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(1.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val sub = buildString {
                    append(track.artist.ifBlank { track.source.label })
                    if (track.album.isNotBlank() && !track.album.equals(track.title, ignoreCase = true)) {
                        append(" · ")
                        append(track.album)
                    }
                }
                Text(
                    text = sub,
                    color = PulseColors.TextSecondary,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (track.isLive) {
                    BadgePill("LIVE", bgColor = PulseColors.Accent.copy(alpha = 0.85f))
                } else if (track.formatBadge.contains("FLAC", ignoreCase = true)) {
                    BadgePill("FLAC", bgColor = Color(0xFF1E3A5F))
                }
            }
        }

        if (onToggleLike != null) {
            IconButton(onClick = onToggleLike, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) PulseColors.Accent else PulseColors.TextMuted,
                    modifier = Modifier.size(19.dp),
                )
            }
        } else if (track.durationMs > 0L && !track.isLive && onMoreClick == null) {
            Text(
                text = formatTime(track.durationMs),
                color = PulseColors.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        if (onMoreClick != null) {
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More",
                    tint = PulseColors.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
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
        modifier = modifier.height(14.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (h in listOf(if (isPlaying) b1 else 0.35f, if (isPlaying) b2 else 0.6f, if (isPlaying) b3 else 0.4f)) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(14.dp)
                    .graphicsLayer {
                        scaleY = h
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}
