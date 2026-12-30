package com.pulsecord.tv.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Compact zero-dependency QR Code generator (ISO/IEC 18004, Byte Mode, EC Level L).
 * Supports Versions 1–4 (up to 78 ASCII bytes — plenty for any LAN URL like http://192.168.1.3:8090).
 * Keeps PulseCord TV lean (~2.4 MB) without pulling in ZXing.
 */
@Composable
fun TvQrCode(
    content: String,
    size: Dp = 188.dp,
    modifier: Modifier = Modifier,
) {
    val matrix = remember(content) { QrEncoder.encode(content) }
    Canvas(
        modifier = modifier
            .size(size)
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(18.dp),
    ) {
        val n = matrix.size
        if (n == 0) return@Canvas
        val cell = this.size.width / n
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell + 0.5f, cell + 0.5f),
                    )
                }
            }
        }
    }
}

private object QrEncoder {
    // Version -> (totalCodewords, ecCodewordsPerBlock, alignmentCenter)
    private data class VersionSpec(val version: Int, val size: Int, val dataCw: Int, val ecCw: Int, val align: Int?)

    private val specs = listOf(
        VersionSpec(1, 21, 19, 7, null),
        VersionSpec(2, 25, 34, 10, 18),
        VersionSpec(3, 29, 55, 15, 22),
        VersionSpec(4, 33, 80, 20, 26),
    )

    // Precomputed GF(256) exp/log tables with primitive polynomial 0x11d
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11d
        }
        for (i in 255 until 512) gfExp[i] = gfExp[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else gfExp[gfLog[a] + gfLog[b]]

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var g = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(g.size + 1)
            val root = gfExp[i]
            for (j in g.indices) {
                next[j] = next[j] xor g[j]
                next[j + 1] = next[j + 1] xor gfMul(g[j], root)
            }
            g = next
        }
        return g
    }

    private fun rsEncode(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val rem = IntArray(ecLen)
        for (byte in data) {
            val factor = byte xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            for (j in 0 until ecLen) {
                rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return rem
    }

    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = specs.firstOrNull { bytes.size + 2 <= it.dataCw } ?: specs.last()
        val payload = if (bytes.size + 2 <= spec.dataCw) bytes else bytes.copyOf(spec.dataCw - 2)

        // Build Byte-mode bit stream (0100 + 8-bit length + bytes + terminator + pad)
        val bits = ArrayList<Int>(spec.dataCw * 8)
        fun push(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits += (value ushr i) and 1
        }
        push(0b0100, 4)
        push(payload.size, 8)
        for (b in payload) push(b.toInt() and 0xFF, 8)
        val maxBits = spec.dataCw * 8
        repeat(minOf(4, maxBits - bits.size)) { bits += 0 }
        while (bits.size % 8 != 0) bits += 0

        val dataCw = IntArray(spec.dataCw)
        var idx = 0
        var bi = 0
        while (bi < bits.size && idx < spec.dataCw) {
            var v = 0
            for (k in 0 until 8) v = (v shl 1) or bits[bi++]
            dataCw[idx++] = v
        }
        var pad = 0xEC
        while (idx < spec.dataCw) {
            dataCw[idx++] = pad
            pad = if (pad == 0xEC) 0x11 else 0xEC
        }

        val ecCw = rsEncode(dataCw, spec.ecCw)
        val allCw = IntArray(dataCw.size + ecCw.size)
        System.arraycopy(dataCw, 0, allCw, 0, dataCw.size)
        System.arraycopy(ecCw, 0, allCw, dataCw.size, ecCw.size)

        val n = spec.size
        val m = Array(n) { BooleanArray(n) }
        val reserved = Array(n) { BooleanArray(n) }

        fun setMod(r: Int, c: Int, v: Boolean, isRes: Boolean = true) {
            if (r in 0 until n && c in 0 until n) {
                m[r][c] = v
                if (isRes) reserved[r][c] = true
            }
        }

        // Finder patterns + separators
        fun placeFinder(r0: Int, c0: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = r0 + dr
                    val c = c0 + dc
                    if (r !in 0 until n || c !in 0 until n) continue
                    val inBox = dr in 0..6 && dc in 0..6
                    val dark = inBox && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    setMod(r, c, dark)
                }
            }
        }
        placeFinder(0, 0)
        placeFinder(0, n - 7)
        placeFinder(n - 7, 0)

        // Timing patterns
        for (i in 8 until n - 8) {
            val dark = i % 2 == 0
            setMod(6, i, dark)
            setMod(i, 6, dark)
        }

        // Alignment pattern (Versions 2–4)
        spec.align?.let { ac ->
            for (dr in -2..2) {
                for (dc in -2..2) {
                    val dark = dr == -2 || dr == 2 || dc == -2 || dc == 2 || (dr == 0 && dc == 0)
                    setMod(ac + dr, ac + dc, dark)
                }
            }
        }

        // Dark module
        setMod(n - 8, 8, true)

        // Reserve format info strips
        for (i in 0..8) {
            if (!reserved[8][i]) setMod(8, i, false)
            if (!reserved[i][8]) setMod(i, 8, false)
        }
        for (i in 0..7) {
            setMod(8, n - 1 - i, false)
            setMod(n - 1 - i, 8, false)
        }

        // Place data bits in zigzag columns with mask 0 ((r + c) % 2 == 0)
        var bitIdx = 0
        val totalBits = allCw.size * 8
        var col = n - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until n) {
                val r = if (upward) n - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (reserved[r][c]) continue
                    val rawBit = if (bitIdx < totalBits) {
                        val cw = allCw[bitIdx ushr 3]
                        ((cw ushr (7 - (bitIdx and 7))) and 1) == 1
                    } else false
                    bitIdx++
                    val masked = if ((r + c) % 2 == 0) !rawBit else rawBit
                    m[r][c] = masked
                }
            }
            col -= 2
            upward = !upward
        }

        // Format info for EC Level L (01) + Mask 0 (000) -> BCH + XOR 0x5412 = 0x77C4
        val fmt = 0x77C4
        for (i in 0..14) {
            val bit = ((fmt ushr (14 - i)) and 1) == 1
            // Around top-left finder
            when {
                i < 6 -> m[8][i] = bit
                i == 6 -> m[8][7] = bit
                i == 7 -> m[8][8] = bit
                i == 8 -> m[7][8] = bit
                else -> m[14 - i][8] = bit
            }
            // Split across bottom-left & top-right
            if (i < 7) {
                m[n - 1 - i][8] = bit
            } else {
                m[8][n - 8 + (i - 7)] = bit
            }
        }
        return m
    }
}
