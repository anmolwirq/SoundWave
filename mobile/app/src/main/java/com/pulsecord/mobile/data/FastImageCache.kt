package com.pulsecord.mobile.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.util.LruCache
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Ultra-lean bitmap cache engineered for 1.8 GB RAM Androids.
 * - Strict 12 MB memory cap
 * - RGB_565 decoding cuts bitmap memory in half vs ARGB_8888
 * - Downsamples to target card pixels (no 3000x3000 album art allocations!)
 * - Extracts a subtle dominant accent color for the static radial gradient backdrop
 */
object FastImageCache {
    private const val MAX_CACHE_BYTES = 12 * 1024 * 1024
    private const val MAX_ROUNDED_BYTES = 18 * 1024 * 1024

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    // Pixel-baked ARGB_8888 bitmaps with transparent (alpha=0) anti-aliased rounded corners.
    // Physically incapable of flashing sharp 90° corners on any GPU / RenderNode / spring frame.
    private val roundedCache = object : LruCache<String, Bitmap>(MAX_ROUNDED_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val accentCache = ConcurrentHashMap<String, Pair<Int, Int>>()
    private val meshCache = ConcurrentHashMap<String, List<Int>>()
    private val blurredBackdropCache = object : LruCache<String, Bitmap>(4) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<Bitmap?>>()

    fun getCached(url: String, maxPx: Int): Bitmap? {
        if (url.isBlank()) return null
        return cache.get("$url|$maxPx")
    }

    /** Reuses an already-decoded bitmap for the same URL across sizes to avoid double downloads. */
    fun findAnyCached(url: String): Bitmap? {
        if (url.isBlank()) return null
        for (px in intArrayOf(360, 420, 320, 540, 280, 128)) {
            cache.get("$url|$px")?.takeIf { !it.isRecycled }?.let { return it }
        }
        return null
    }

    fun getCachedAccent(url: String): Int? = accentCache[url]?.first

    fun getCachedPalette(url: String): Pair<Int, Int>? = accentCache[url]

    fun getCachedMesh(url: String): List<Int>? = meshCache[url]

    fun getCachedBlurredBackdrop(url: String): Bitmap? {
        if (url.isBlank()) return null
        return blurredBackdropCache.get(url)?.takeIf { !it.isRecycled }
    }

    /**
     * Generates a silky, heavily blurred 16:9 ambient artwork backdrop (64x36, ~9 KB each!)
     * using a 3-pass separable box blur on Dispatchers.IO. Draws on device GPU as ONE single textured quad
     * — exact Apple Music tvOS atmospheric background at zero runtime blur cost!
     */
    suspend fun loadBlurredBackdrop(url: String): Bitmap? {
        if (url.isBlank()) return null
        blurredBackdropCache.get(url)?.takeIf { !it.isRecycled }?.let { return it }
        val src = findAnyCached(url) ?: load(url, 320) ?: return null
        return withContext(Dispatchers.IO) {
            blurredBackdropCache.get(url)?.takeIf { !it.isRecycled }?.let { return@withContext it }
            try {
                if (src.isRecycled) return@withContext null
                val w = 64
                val h = 36
                val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                val bw = src.width.toFloat().coerceAtLeast(1f)
                val bh = src.height.toFloat().coerceAtLeast(1f)
                val scale = maxOf(w / bw, h / bh)
                val dx = (w - bw * scale) * 0.5f
                val dy = (h - bh * scale) * 0.5f
                val matrix = Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(dx, dy)
                }
                val paint = Paint(Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(src, matrix, paint)

                val px = IntArray(w * h)
                out.getPixels(px, 0, w, 0, 0, w, h)
                val tmp = IntArray(w * h)
                // 3-pass separable box blur -> approximates true wide Gaussian blur at 1080p
                boxBlurPass(px, tmp, w, h, radius = 6, horizontal = true)
                boxBlurPass(tmp, px, w, h, radius = 5, horizontal = false)
                boxBlurPass(px, tmp, w, h, radius = 5, horizontal = true)
                boxBlurPass(tmp, px, w, h, radius = 4, horizontal = false)

                // Slight vibrancy boost so crimson / amber / indigo halos glow richly like tvOS
                val hsv = FloatArray(3)
                for (i in px.indices) {
                    Color.colorToHSV(px[i], hsv)
                    hsv[1] = (hsv[1] * 1.24f).coerceIn(0f, 0.92f)
                    hsv[2] = (hsv[2] * 0.92f).coerceIn(0.08f, 0.88f)
                    px[i] = Color.HSVToColor(hsv)
                }
                out.setPixels(px, 0, w, 0, 0, w, h)
                blurredBackdropCache.put(url, out)
                out
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun boxBlurPass(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int, horizontal: Boolean) {
        val count = radius * 2 + 1
        if (horizontal) {
            for (y in 0 until h) {
                val row = y * w
                var r = 0; var g = 0; var b = 0
                for (k in -radius..radius) {
                    val c = src[row + k.coerceIn(0, w - 1)]
                    r += Color.red(c); g += Color.green(c); b += Color.blue(c)
                }
                for (x in 0 until w) {
                    dst[row + x] = Color.rgb(r / count, g / count, b / count)
                    val rem = src[row + (x - radius).coerceIn(0, w - 1)]
                    val add = src[row + (x + radius + 1).coerceIn(0, w - 1)]
                    r += Color.red(add) - Color.red(rem)
                    g += Color.green(add) - Color.green(rem)
                    b += Color.blue(add) - Color.blue(rem)
                }
            }
        } else {
            for (x in 0 until w) {
                var r = 0; var g = 0; var b = 0
                for (k in -radius..radius) {
                    val c = src[k.coerceIn(0, h - 1) * w + x]
                    r += Color.red(c); g += Color.green(c); b += Color.blue(c)
                }
                for (y in 0 until h) {
                    dst[y * w + x] = Color.rgb(r / count, g / count, b / count)
                    val rem = src[(y - radius).coerceIn(0, h - 1) * w + x]
                    val add = src[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                    r += Color.red(add) - Color.red(rem)
                    g += Color.green(add) - Color.green(rem)
                    b += Color.blue(add) - Color.blue(rem)
                }
            }
        }
    }

    fun clear() {
        cache.evictAll()
        roundedCache.evictAll()
        blurredBackdropCache.evictAll()
        accentCache.clear()
        meshCache.clear()
    }

    fun cacheSizeMb(): Float = (cache.size() + roundedCache.size()) / (1024f * 1024f)

    private fun roundedKey(url: String, maxPx: Int, dstW: Int, dstH: Int, cornerPx: Float): String {
        val cr = cornerPx.roundToInt().coerceAtLeast(0)
        return "$url|$maxPx|${dstW}x${dstH}|$cr"
    }

    fun getCachedRounded(url: String, maxPx: Int, dstW: Int, dstH: Int, cornerPx: Float): Bitmap? {
        if (url.isBlank() || dstW <= 0 || dstH <= 0) return null
        return roundedCache.get(roundedKey(url, maxPx, dstW, dstH, cornerPx))?.takeIf { !it.isRecycled }
    }

    suspend fun loadRounded(url: String, maxPx: Int, dstW: Int, dstH: Int, cornerPx: Float): Bitmap? {
        if (url.isBlank() || dstW <= 0 || dstH <= 0) return null
        val rKey = roundedKey(url, maxPx, dstW, dstH, cornerPx)
        roundedCache.get(rKey)?.takeIf { !it.isRecycled }?.let { return it }

        val src = load(url, maxPx) ?: return null
        if (src.isRecycled) return null

        return withContext(Dispatchers.IO) {
            roundedCache.get(rKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }
            try {
                if (src.isRecycled) return@withContext null
                val outW = dstW.coerceIn(1, 720)
                val outH = dstH.coerceIn(1, 720)
                val scaleOut = minOf(outW.toFloat() / dstW.coerceAtLeast(1), outH.toFloat() / dstH.coerceAtLeast(1))
                val cr = (cornerPx * scaleOut).coerceIn(0f, minOf(outW, outH) * 0.5f)

                val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(Color.TRANSPARENT)

                val bw = src.width.toFloat().coerceAtLeast(1f)
                val bh = src.height.toFloat().coerceAtLeast(1f)
                val cropScale = maxOf(outW / bw, outH / bh)
                val dx = (outW - bw * cropScale) * 0.5f
                val dy = (outH - bh * cropScale) * 0.5f
                val matrix = Matrix().apply {
                    setScale(cropScale, cropScale)
                    postTranslate(dx, dy)
                }
                val shader = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                    setLocalMatrix(matrix)
                }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    this.shader = shader
                }
                canvas.drawRoundRect(0f, 0f, outW.toFloat(), outH.toFloat(), cr, cr, paint)
                roundedCache.put(rKey, out)
                out
            } catch (_: Throwable) {
                null
            }
        }
    }

    suspend fun load(url: String, maxPx: Int): Bitmap? {
        if (url.isBlank()) return null
        val key = "$url|$maxPx"
        cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val mine = CompletableDeferred<Bitmap?>()
        val existing = inFlight.putIfAbsent(key, mine)
        if (existing != null) {
            return existing.await()?.takeIf { !it.isRecycled }
        }

        var result: Bitmap? = null
        return try {
            withContext(Dispatchers.IO) {
                cache.get(key)?.takeIf { !it.isRecycled }?.let {
                    result = it
                    return@withContext it
                }
                val req = Request.Builder().url(url).build()
                val bytes = Network.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val body = resp.body ?: return@withContext null
                    val contentLen = body.contentLength()
                    if (contentLen > 6 * 1024 * 1024) return@withContext null
                    body.bytes()
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sample = 1
                val largest = max(bounds.outWidth, bounds.outHeight)
                while (largest / sample > maxPx * 2) sample *= 2

                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    ?: return@withContext null

                // Downscale once more if still noticeably bigger than requested maxPx
                val finalBmp = if (max(decoded.width, decoded.height) > (maxPx * 1.4f).toInt()) {
                    val scale = maxPx.toFloat() / max(decoded.width, decoded.height)
                    val w = max(1, (decoded.width * scale).toInt())
                    val h = max(1, (decoded.height * scale).toInt())
                    Bitmap.createScaledBitmap(decoded, w, h, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                if (!accentCache.containsKey(url)) {
                    accentCache[url] = extractPalette(finalBmp)
                }
                if (!meshCache.containsKey(url)) {
                    meshCache[url] = extractMeshColors(finalBmp)
                }
                cache.put(key, finalBmp)
                result = finalBmp
                finalBmp
            }
        } catch (_: Throwable) {
            null
        } finally {
            inFlight.remove(key, mine)
            mine.complete(result)
        }
    }

    /**
     * Extracts a primary + secondary harmonious accent pair from a tiny 16x16 downsample
     * for Apple Music-style ambient fluid gradients (zero runtime blur shaders!).
     */
    private fun extractPalette(bmp: Bitmap): Pair<Int, Int> {
        val small = Bitmap.createScaledBitmap(bmp, 16, 16, false)
        var r1 = 0L; var g1 = 0L; var b1 = 0L; var w1 = 0L
        var r2 = 0L; var g2 = 0L; var b2 = 0L; var w2 = 0L
        val hsv = FloatArray(3)

        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                val c = small.getPixel(x, y)
                Color.colorToHSV(c, hsv)
                val sat = hsv[1]
                val valB = hsv[2]
                if (valB in 0.14f..0.96f) {
                    val w = (1 + (sat * 9).toInt()).toLong()
                    if (x + y < small.width) {
                        r1 += Color.red(c) * w; g1 += Color.green(c) * w; b1 += Color.blue(c) * w; w1 += w
                    } else {
                        r2 += Color.red(c) * w; g2 += Color.green(c) * w; b2 += Color.blue(c) * w; w2 += w
                    }
                }
            }
        }
        if (small !== bmp) small.recycle()

        fun finish(rSum: Long, gSum: Long, bSum: Long, weight: Long, fallback: Int): Int {
            if (weight == 0L) return fallback
            val r = (rSum / weight).toInt().coerceIn(0, 255)
            val g = (gSum / weight).toInt().coerceIn(0, 255)
            val b = (bSum / weight).toInt().coerceIn(0, 255)
            Color.RGBToHSV(r, g, b, hsv)
            hsv[1] = hsv[1].coerceIn(0.42f, 0.85f)
            hsv[2] = hsv[2].coerceIn(0.32f, 0.62f)
            return Color.HSVToColor(hsv)
        }

        val primary = finish(r1, g1, b1, w1, Color.rgb(122, 26, 44))
        val secondary = finish(r2, g2, b2, w2, Color.rgb(42, 34, 88))
        return primary to secondary
    }

    /**
     * Extracts 4 vibrant harmonious quadrant colors from a 16x16 downsample
     * for Apple Music tvOS animated mesh gradients (never flat brown/grey!).
     */
    private fun extractMeshColors(bmp: Bitmap): List<Int> {
        val small = Bitmap.createScaledBitmap(bmp, 16, 16, false)
        val r = LongArray(4)
        val g = LongArray(4)
        val b = LongArray(4)
        val w = LongArray(4)
        val hsv = FloatArray(3)

        for (y in 0 until small.height) {
            val qy = if (y < 8) 0 else 2
            for (x in 0 until small.width) {
                val q = qy + if (x < 8) 0 else 1
                val c = small.getPixel(x, y)
                Color.colorToHSV(c, hsv)
                val sat = hsv[1]
                val valB = hsv[2]
                if (valB in 0.10f..0.98f) {
                    val weight = (1 + (sat * 12).toInt() + (valB * 3).toInt()).toLong()
                    r[q] += Color.red(c) * weight
                    g[q] += Color.green(c) * weight
                    b[q] += Color.blue(c) * weight
                    w[q] += weight
                }
            }
        }
        if (small !== bmp) small.recycle()

        val fallbacks = intArrayOf(
            Color.rgb(186, 42, 72),
            Color.rgb(58, 72, 168),
            Color.rgb(138, 48, 128),
            Color.rgb(36, 112, 134),
        )
        return (0..3).map { q ->
            if (w[q] == 0L) {
                fallbacks[q]
            } else {
                val rr = (r[q] / w[q]).toInt().coerceIn(0, 255)
                val gg = (g[q] / w[q]).toInt().coerceIn(0, 255)
                val bb = (b[q] / w[q]).toInt().coerceIn(0, 255)
                Color.RGBToHSV(rr, gg, bb, hsv)
                // Rich, deep vibrant tones (no flat washed-out mauve/pink!)
                if (hsv[1] > 0.08f) {
                    hsv[1] = hsv[1].coerceIn(0.55f, 0.94f)
                    hsv[2] = hsv[2].coerceIn(0.28f, 0.62f)
                } else {
                    hsv[1] = 0.28f
                    hsv[2] = hsv[2].coerceIn(0.20f, 0.42f)
                }
                Color.HSVToColor(hsv)
            }
        }
    }
}
