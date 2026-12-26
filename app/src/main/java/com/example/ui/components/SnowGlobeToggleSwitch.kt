package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ---------------------------------------------------------------------------
// SNOW GLOBE TOGGLE
// Pixel-art cottage diorama inside a clay pill; a clear glass marble rolls
// across magnifying the scene (1.32x).
//   ON  (checked = true):  Day -> Golden Hour pause -> Night (stars, moon, lit cottage, fireflies)
//   OFF (checked = false): Night -> Dawn pause -> Day (clouds, dandelions, bright meadow)
// ---------------------------------------------------------------------------
internal object SnowGlobeConstants {
    const val STAGE_W = 360f
    const val STAGE_H = 220f
    const val WIN_W = 300f
    const val WIN_H = 130f
    const val SW = 120
    const val SH = 52
    const val PX = WIN_W / SW // 2.5 design px per scene px
    const val R = 56f
    const val MAG = 1.32f
    const val DUR_MS = 1250f
    const val P1 = 0.20f
    const val P2 = 0.70f
    const val N1 = 0.42f
    const val N2 = 0.52f
}

internal object SnowGlobePhysics {
    fun easeOutCubic(x: Float): Float = 1f - (1f - x.coerceIn(0f, 1f)).pow(3)

    fun easeInOutCubic(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f).pow(3) / 2f
    }

    /** Marble horizontal progress along the window (0..1), slowing during the middle act. */
    fun posOf(pRaw: Float): Float {
        val p = pRaw.coerceIn(0f, 1f)
        val p1 = SnowGlobeConstants.P1
        val p2 = SnowGlobeConstants.P2
        if (p < p1) return 0.46f * easeInOutCubic(p / p1)
        if (p < p2) return 0.46f + 0.08f * ((p - p1) / (p2 - p1))
        return 0.54f + 0.46f * easeInOutCubic((p - p2) / (1f - p2))
    }

    /** Time of day: 0 = day, ~0.47 = golden hour / dawn, 1 = night. */
    fun dayOf(pRaw: Float): Float {
        val p = pRaw.coerceIn(0f, 1f)
        val p1 = SnowGlobeConstants.P1
        val p2 = SnowGlobeConstants.P2
        val n1 = SnowGlobeConstants.N1
        val n2 = SnowGlobeConstants.N2
        if (p < p1) return n1 * easeInOutCubic(p / p1)
        if (p < p2) return n1 + (n2 - n1) * ((p - p1) / (p2 - p1))
        return n2 + (1f - n2) * easeInOutCubic((p - p2) / (1f - p2))
    }

    /** Intensity (0..1) of the middle golden hour / dawn act. */
    fun midAmount(pRaw: Float): Float {
        val p = pRaw.coerceIn(0f, 1f)
        val enter = ((p - 0.10f) / 0.14f).coerceIn(0f, 1f)
        val exit = ((0.80f - p) / 0.14f).coerceIn(0f, 1f)
        return enter * exit
    }
}

private data class Rgb(val r: Float, val g: Float, val b: Float)

private fun hexRgb(hex: Int): Rgb = Rgb(
    r = ((hex shr 16) and 0xFF).toFloat(),
    g = ((hex shr 8) and 0xFF).toFloat(),
    b = (hex and 0xFF).toFloat()
)

private fun mixRgb(a: Rgb, b: Rgb, t: Float): Rgb {
    val c = t.coerceIn(0f, 1f)
    return Rgb(a.r + (b.r - a.r) * c, a.g + (b.g - a.g) * c, a.b + (b.b - a.b) * c)
}

private fun triRgb(day: Rgb, dusk: Rgb, night: Rgb, x: Float): Rgb =
    if (x < 0.5f) mixRgb(day, dusk, x * 2f) else mixRgb(dusk, night, (x - 0.5f) * 2f)

private fun gradRgb(stops: Array<Rgb>, fRaw: Float): Rgb {
    val f = fRaw.coerceIn(0f, 1f)
    val s = stops.size - 1
    val scaled = f * s
    val i = min(s - 1, floor(scaled).toInt())
    return mixRgb(stops[i], stops[i + 1], scaled - i)
}

private fun Rgb.toComposeColor(alpha: Float = 1f): Color = Color(
    red = (r.roundToInt().coerceIn(0, 255)) / 255f,
    green = (g.roundToInt().coerceIn(0, 255)) / 255f,
    blue = (b.roundToInt().coerceIn(0, 255)) / 255f,
    alpha = alpha.coerceIn(0f, 1f)
)

private fun Rgb.toArgb(): Int = AndroidColor.rgb(
    r.roundToInt().coerceIn(0, 255),
    g.roundToInt().coerceIn(0, 255),
    b.roundToInt().coerceIn(0, 255)
)

private fun blendArgb(dst: Int, src: Int, alphaRaw: Float): Int {
    val a = alphaRaw.coerceIn(0f, 1f)
    if (a <= 0.001f) return dst
    if (a >= 0.999f) return src
    val inv = 1f - a
    val r = (((dst shr 16) and 0xFF) * inv + ((src shr 16) and 0xFF) * a).roundToInt().coerceIn(0, 255)
    val g = (((dst shr 8) and 0xFF) * inv + ((src shr 8) and 0xFF) * a).roundToInt().coerceIn(0, 255)
    val b = ((dst and 0xFF) * inv + (src and 0xFF) * a).roundToInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

private fun overlayArgb(dst: Int, src: Int, alphaRaw: Float): Int {
    val a = alphaRaw.coerceIn(0f, 1f)
    if (a <= 0.001f) return dst
    fun ov(dc: Int, sc: Int): Int {
        val d = dc / 255f
        val s = sc / 255f
        val res = if (d < 0.5f) 2f * d * s else 1f - 2f * (1f - d) * (1f - s)
        return ((d * (1f - a) + res * a) * 255f).roundToInt().coerceIn(0, 255)
    }
    val r = ov((dst shr 16) and 0xFF, (src shr 16) and 0xFF)
    val g = ov((dst shr 8) and 0xFF, (src shr 8) and 0xFF)
    val b = ov(dst and 0xFF, src and 0xFF)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

private class PalTriplet(dayHex: Int, duskHex: Int, nightHex: Int) {
    val day = hexRgb(dayHex)
    val dusk = hexRgb(duskHex)
    val night = hexRgb(nightHex)
    fun sample(n: Float): Rgb = triRgb(day, dusk, night, n)
}

private data class SgStar(val x: Int, val y: Int, val ph: Float, val sp: Float, val warm: Boolean)
private data class SgBird(val dx: Int, val y: Int, val ph: Float)
private data class SgPt(val x: Int, val y: Int, val puff: Boolean = false)
private data class SgFly(val x: Float, val y: Float, val idx: Int)

private object SnowGlobePalette {
    val grass = PalTriplet(0x8CC66A, 0xA39050, 0x18264C)
    val grass2 = PalTriplet(0x74B050, 0x857A40, 0x0F1A3A)
    val tuft = PalTriplet(0x5C9A3E, 0x6A5A30, 0x24346A)
    val mtn = PalTriplet(0xA8B3DC, 0x8A6898, 0x1C265A)
    val mtnHi = PalTriplet(0xC4CCEB, 0xB08AA8, 0x5464AA)
    val path = PalTriplet(0xE0CC98, 0xCF9E6C, 0x2B3264)
    val wall = PalTriplet(0xF5F2EA, 0xEFC6A2, 0x46528A)
    val wallLine = PalTriplet(0xDCD8CE, 0xD6A888, 0x313A66)
    val roof = PalTriplet(0x3F66BC, 0x4A4890, 0x2C3878)
    val roofLine = PalTriplet(0x30519C, 0x3A3878, 0x1C2658)
    val chim = PalTriplet(0xB8664A, 0xA85240, 0x3A2A44)
    val frame = PalTriplet(0x2F57AB, 0x3A3F86, 0x222B56)
    val glass = PalTriplet(0xD7EDF9, 0xFFD0A0, 0x2A3466)
    val door = PalTriplet(0x2B3F7C, 0x2A2F66, 0x151B3C)
    val fence = PalTriplet(0xCC9C60, 0xB8784A, 0x3D3F66)
    val fenceHi = PalTriplet(0xE2B67A, 0xD09060, 0x4A4C74)
    val bench = PalTriplet(0x8C5C34, 0x7A4A2A, 0x282A46)
    val hair = PalTriplet(0x2A2030, 0x2A2030, 0x14142A)
    val skin = PalTriplet(0xF2C9A2, 0xE8A882, 0x5C5E88)
    val shirt = PalTriplet(0xFFFFFF, 0xFFD9BC, 0x7C84AE)
    val pants = PalTriplet(0x3256A8, 0x3A3A80, 0x1C2352)
    val trunk = PalTriplet(0x7A5232, 0x6A4028, 0x141A36)
    val trunkLo = PalTriplet(0x5C3C24, 0x4E2E1E, 0x0C1028)
    val leaf = PalTriplet(0x4F8C3A, 0x5C6A30, 0x0A1030)
    val leafHi = PalTriplet(0x78B24E, 0x8C8A40, 0x4A66C0)
    val leafLo = PalTriplet(0x3A6A2C, 0x3A4628, 0x080D2E)
    val cloud = PalTriplet(0xFFFFFF, 0xFFB9A4, 0x3A4270)
    val stone = PalTriplet(0xB8B4AA, 0xA89080, 0x3A3E60)
    val sun = PalTriplet(0xFFF4B8, 0xFF9548, 0xFF5A3A)

    val skyDay = arrayOf(hexRgb(0x7FBFE8), hexRgb(0xA8D6F2), hexRgb(0xC8E8F8))
    val skyGold = arrayOf(hexRgb(0x4A3A7A), hexRgb(0xA8558A), hexRgb(0xE8706A), hexRgb(0xFF9F5A), hexRgb(0xFFD27E))
    val skyDawn = arrayOf(hexRgb(0x3E4886), hexRgb(0x9A78B4), hexRgb(0xEE9FB2), hexRgb(0xFFBFA8), hexRgb(0xFFE2C4))
    val skyNight = arrayOf(hexRgb(0x0A0F2E), hexRgb(0x1F2B68), hexRgb(0x3B4B94))

    val silh = hexRgb(0x2B1B2E)
    val bezDay = hexRgb(0xEAE7DF)
    val bezNight = hexRgb(0x2A2E41)
    val bezGold = hexRgb(0xE2C3A2)
    val bezDawn = hexRgb(0xDDC0C4)

    val birds = listOf(
        SgBird(0, 13, 0f),
        SgBird(8, 17, 1.7f),
        SgBird(15, 11, 3.1f)
    )
    val sparkles = listOf(SgPt(44, 6), SgPt(72, 11), SgPt(116, 4))

    // Deterministic seeded sprinkles matching snowglobe.js
    private class Mulberry32(private var seed: Int) {
        fun next(): Float {
            seed += 0x6D2B79F5
            var t = seed
            t = (t xor (t ushr 15)) * (t or 1)
            t = t xor (t + ((t xor (t ushr 7)) * (t or 61)))
            return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL) / 4294967296f
        }
    }

    private val starsGen: List<SgStar>
    val tufts: List<SgPt>
    val dands: List<SgPt>
    val flies: List<SgFly>

    init {
        val rng = Mulberry32(7)
        starsGen = buildList {
            repeat(30) {
                val x = (rng.next() * SnowGlobeConstants.SW).toInt()
                val y = 1 + (rng.next() * 25).toInt()
                val ph = rng.next() * 6.28f
                val sp = 0.6f + rng.next() * 1.2f
                val warm = rng.next() < 0.3f
                if (hypot((x - 18).toDouble(), (y - 8).toDouble()) > 7.0 && !(x > 90 && x < 111 && y > 11)) {
                    add(SgStar(x, y, ph, sp, warm))
                }
            }
        }
        tufts = List(34) {
            SgPt(
                x = (rng.next() * SnowGlobeConstants.SW).toInt(),
                y = 41 + (rng.next() * 11).toInt()
            )
        }
        dands = List(12) {
            SgPt(
                x = 62 + (rng.next() * 56).toInt(),
                y = 45 + (rng.next() * 6).toInt(),
                puff = rng.next() < 0.3f
            )
        }
        flies = List(7) { i ->
            SgFly(
                x = 60f + rng.next() * 56f,
                y = 30f + rng.next() * 16f,
                idx = i
            )
        }
    }

    val stars: List<SgStar> get() = starsGen

    fun hM(x: Int): Int = (29.0 + 2.5 * sin(x * 0.08 + 0.5) + 1.5 * sin(x * 0.21)).roundToInt()
    fun hH(x: Int): Int = (36.0 + 1.4 * sin(x * 0.11 + 2.0) + 0.8 * sin(x * 0.30)).roundToInt()
}

private class SnowGlobeRenderer(initialChecked: Boolean) {
    val sw = SnowGlobeConstants.SW
    val sh = SnowGlobeConstants.SH
    val pixels = IntArray(sw * sh)
    val bitmap: Bitmap = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
    val skyRows = IntArray(40)

    var p: Float = if (initialChecked) 1f else 0f
    var target: Float = if (initialChecked) 1f else 0f
    var dir: Float = if (initialChecked) 1f else -1f
    var dw: Float = if (initialChecked) 0f else 1f // 0 = golden hour, 1 = dawn
    var elapsedMs: Double = 0.0
    var settleTailMs: Float = 0f

    var curAlpha: Float = 1f

    fun setTarget(checked: Boolean, instant: Boolean) {
        dir = if (checked) 1f else -1f
        target = if (checked) 1f else 0f
        if (instant) {
            p = target
            dw = if (checked) 0f else 1f
            settleTailMs = 0f
            renderScene()
        } else {
            settleTailMs = 0f
        }
    }

    fun step(dtMs: Float): Boolean {
        val dt = dtMs.coerceIn(1f, 64f)
        elapsedMs += dt
        if (p != target) {
            val delta = dt / SnowGlobeConstants.DUR_MS
            p = if (target > p) min(target, p + delta) else max(target, p - delta)
        } else if (settleTailMs > 0f) {
            settleTailMs = max(0f, settleTailMs - dt)
        }
        val targetDw = if (dir > 0f) 0f else 1f
        dw += (targetDw - dw) * (1.0 - exp(-dt / 220.0)).toFloat()
        renderScene()
        return p == target && abs(dw - targetDw) < 0.01f && settleTailMs <= 0f
    }

    private fun fillRect(x: Int, y: Int, w: Int, h: Int, argb: Int) {
        val a = curAlpha
        if (a <= 0.001f || w <= 0 || h <= 0) return
        val x0 = max(0, x)
        val y0 = max(0, y)
        val x1 = min(sw, x + w)
        val y1 = min(sh, y + h)
        if (x0 >= x1 || y0 >= y1) return
        if (a >= 0.999f) {
            val opaque = argb or (0xFF shl 24)
            for (py in y0 until y1) {
                val row = py * sw
                for (px in x0 until x1) {
                    pixels[row + px] = opaque
                }
            }
        } else {
            for (py in y0 until y1) {
                val row = py * sw
                for (px in x0 until x1) {
                    pixels[row + px] = blendArgb(pixels[row + px], argb, a)
                }
            }
        }
    }

    private fun fillDisc(cx: Int, cy: Int, rr: Int, argb: Int) {
        val rrSq = (rr + 0.4f) * (rr + 0.4f)
        for (dy in -rr..rr) {
            val rem = rrSq - dy * dy
            if (rem >= 0f) {
                val hw = floor(sqrt(rem)).toInt()
                fillRect(cx - hw, cy + dy, hw * 2 + 1, 1, argb)
            }
        }
    }

    private fun fillOverlay(argb: Int, alpha: Float) {
        for (i in pixels.indices) {
            pixels[i] = overlayArgb(pixels[i], argb, alpha)
        }
    }

    fun renderScene() {
        val n = SnowGlobePhysics.dayOf(p)
        val mid = SnowGlobePhysics.midAmount(p)
        val u = if (dir > 0f) p else 1f - p
        val birdT = ((u - SnowGlobeConstants.P1 + 0.06f) / (SnowGlobeConstants.P2 - SnowGlobeConstants.P1 + 0.08f)).coerceIn(0f, 1f)
        val t = elapsedMs

        val kGrass = SnowGlobePalette.grass.sample(n).toArgb()
        val kGrass2 = SnowGlobePalette.grass2.sample(n).toArgb()
        val kTuft = SnowGlobePalette.tuft.sample(n).toArgb()
        val kMtn = SnowGlobePalette.mtn.sample(n).toArgb()
        val kMtnHi = SnowGlobePalette.mtnHi.sample(n).toArgb()
        val kPath = SnowGlobePalette.path.sample(n).toArgb()
        val kWall = SnowGlobePalette.wall.sample(n).toArgb()
        val kWallLine = SnowGlobePalette.wallLine.sample(n).toArgb()
        val kRoof = SnowGlobePalette.roof.sample(n).toArgb()
        val kRoofLine = SnowGlobePalette.roofLine.sample(n).toArgb()
        val kChim = SnowGlobePalette.chim.sample(n).toArgb()
        val kFrame = SnowGlobePalette.frame.sample(n).toArgb()
        val kGlass = SnowGlobePalette.glass.sample(n).toArgb()
        val kDoor = SnowGlobePalette.door.sample(n).toArgb()
        val kFence = SnowGlobePalette.fence.sample(n).toArgb()
        val kFenceHi = SnowGlobePalette.fenceHi.sample(n).toArgb()
        val kTrunk = SnowGlobePalette.trunk.sample(n).toArgb()
        val kTrunkLo = SnowGlobePalette.trunkLo.sample(n).toArgb()
        val kLeaf = SnowGlobePalette.leaf.sample(n).toArgb()
        val kLeafHi = SnowGlobePalette.leafHi.sample(n).toArgb()
        val kLeafLo = SnowGlobePalette.leafLo.sample(n).toArgb()
        val kCloud = SnowGlobePalette.cloud.sample(n).toArgb()
        val kStone = SnowGlobePalette.stone.sample(n).toArgb()

        // Silhouette figure & bench during golden hour / dawn
        val silhAmt = mid * 0.85f
        val kHair = mixRgb(SnowGlobePalette.hair.sample(n), SnowGlobePalette.silh, silhAmt).toArgb()
        val kSkin = mixRgb(SnowGlobePalette.skin.sample(n), SnowGlobePalette.silh, silhAmt).toArgb()
        val kShirt = mixRgb(SnowGlobePalette.shirt.sample(n), SnowGlobePalette.silh, silhAmt).toArgb()
        val kPants = mixRgb(SnowGlobePalette.pants.sample(n), SnowGlobePalette.silh, silhAmt).toArgb()
        val kBench = mixRgb(SnowGlobePalette.bench.sample(n), SnowGlobePalette.silh, silhAmt).toArgb()

        // 1. Banded & dithered sky (day -> golden hour / dawn -> night)
        curAlpha = 1f
        for (y in 0 until 40) {
            val f = min(1f, (y / 4) / 9f)
            val dusk = mixRgb(gradRgb(SnowGlobePalette.skyGold, f), gradRgb(SnowGlobePalette.skyDawn, f), dw)
            skyRows[y] = triRgb(gradRgb(SnowGlobePalette.skyDay, f), dusk, gradRgb(SnowGlobePalette.skyNight, f), n).toArgb()
        }
        for (y in 0 until 40) {
            fillRect(0, y, sw, 1, skyRows[y])
            if (y % 4 == 3 && y + 1 < 40) {
                val nextCol = skyRows[y + 1]
                var x = (y shr 2) and 1
                while (x < sw) {
                    pixels[y * sw + x] = nextCol
                    x += 2
                }
            }
        }

        // 2. Stars + cross sparkles at night
        val starAlpha = ((n - 0.60f) / 0.30f).coerceIn(0f, 1f)
        if (starAlpha > 0f) {
            for (s in SnowGlobePalette.stars) {
                curAlpha = starAlpha * (0.5f + 0.5f * sin(t * 0.0025 * s.sp + s.ph).toFloat())
                fillRect(s.x, s.y, 1, 1, if (s.warm) 0xFFF1C0 else 0xEEF2FF)
            }
            SnowGlobePalette.sparkles.forEachIndexed { i, s ->
                val tw = 0.5f + 0.5f * sin(t * 0.002 + i * 2.1).toFloat()
                curAlpha = starAlpha
                fillRect(s.x, s.y, 1, 1, 0xFFFFFF)
                curAlpha = starAlpha * tw * 0.8f
                fillRect(s.x - 1, s.y, 1, 1, 0xDFE6FF)
                fillRect(s.x + 1, s.y, 1, 1, 0xDFE6FF)
                fillRect(s.x, s.y - 1, 1, 1, 0xDFE6FF)
                fillRect(s.x, s.y + 1, 1, 1, 0xDFE6FF)
                curAlpha = starAlpha * tw * 0.35f
                fillRect(s.x - 2, s.y, 1, 1, 0xDFE6FF)
                fillRect(s.x + 2, s.y, 1, 1, 0xDFE6FF)
                fillRect(s.x, s.y - 2, 1, 1, 0xDFE6FF)
                fillRect(s.x, s.y + 2, 1, 1, 0xDFE6FF)
            }
        }

        // 3. Rising moon
        val moonAlpha = ((n - 0.55f) / 0.35f).coerceIn(0f, 1f)
        if (moonAlpha > 0f) {
            val my = (8f + (1f - SnowGlobePhysics.easeOutCubic(moonAlpha)) * 9f).roundToInt()
            curAlpha = moonAlpha * 0.10f; fillDisc(18, my, 9, 0xDFE4FF)
            curAlpha = moonAlpha * 0.16f; fillDisc(18, my, 6, 0xEEF0FF)
            curAlpha = moonAlpha; fillDisc(18, my, 4, 0xF6F1DC)
            curAlpha = moonAlpha * 0.80f
            fillRect(16, my - 1, 2, 1, 0xDDD5B8)
            fillRect(19, my + 1, 1, 2, 0xDDD5B8)
            fillRect(17, my + 2, 1, 1, 0xDDD5B8)
        }

        // 4. Setting / rising sun pausing on the mountain ridge
        if (n < 0.64f) {
            val n1 = SnowGlobeConstants.N1
            val n2 = SnowGlobeConstants.N2
            val sx = (94f - SnowGlobePhysics.easeInOutCubic((n / n1).coerceIn(0f, 1f)) * 26f - ((n - n1) / 0.2f).coerceIn(0f, 1f) * 3f).roundToInt()
            val ridge = SnowGlobePalette.hM(sx)
            val sy = when {
                n < n1 -> (7f + (ridge - 4 - 7) * SnowGlobePhysics.easeInOutCubic(n / n1)).roundToInt()
                n < n2 -> (ridge - 5 + ((n - n1) / (n2 - n1)) * 3f).roundToInt()
                else -> (ridge - 2 + ((n - n2) / (0.62f - n2)) * 8f).roundToInt()
            }
            val sc = mixRgb(SnowGlobePalette.sun.sample(n), hexRgb(0xFFB07A), dw * 0.5f).toArgb()
            if (mid > 0f) {
                curAlpha = 0.12f * mid; fillDisc(sx, sy, 15, 0xFFD890)
                curAlpha = 0.20f * mid; fillDisc(sx, sy, 10, 0xFFC874)
                val horizCol = if (dw > 0.5f) 0xFFD2C0 else 0xFFD08A
                for (y in (ridge - 4) until (ridge + 2)) {
                    curAlpha = mid * (0.22f - abs(y - ridge + 1) * 0.04f)
                    fillRect(0, y, sw, 1, horizCol)
                }
            }
            curAlpha = 0.18f + 0.20f * (n / n1).coerceIn(0f, 1f); fillDisc(sx, sy, 8, sc)
            curAlpha = 0.30f + 0.20f * (n / n1).coerceIn(0f, 1f); fillDisc(sx, sy, 6, sc)
            curAlpha = 1f; fillDisc(sx, sy, 4 + mid.roundToInt(), sc)
            if (mid > 0f) {
                curAlpha = mid; fillDisc(sx, sy, 3, if (dw > 0.5f) 0xFFF0D8 else 0xFFF2B8)
                curAlpha = mid * 0.9f; fillDisc(sx, sy, 1, 0xFFFFFF)
            }
            curAlpha = 0.70f; fillRect(sx - 2, sy - 2, 2, 1, 0xFFFBE6)
        }

        // 5. Birds flapping across golden / dawn sky
        if (mid > 0.02f) {
            val birdCol = if (dw > 0.5f) 0x4A3256 else 0x3A1F3A
            curAlpha = mid * 0.9f
            for (b in SnowGlobePalette.birds) {
                val x = (128f - birdT * 150f + b.dx).roundToInt()
                val y = (b.y + sin(t * 0.003 + b.ph) * 1.2).roundToInt()
                val up = floor(t / 150.0 + b.ph).toInt() % 2 == 0
                if (up) {
                    fillRect(x - 2, y - 1, 1, 1, birdCol)
                    fillRect(x - 1, y, 1, 1, birdCol)
                    fillRect(x, y + 1, 1, 1, birdCol)
                    fillRect(x + 1, y, 1, 1, birdCol)
                    fillRect(x + 2, y - 1, 1, 1, birdCol)
                } else {
                    fillRect(x - 2, y + 1, 1, 1, birdCol)
                    fillRect(x - 1, y, 1, 1, birdCol)
                    fillRect(x, y + 1, 1, 1, birdCol)
                    fillRect(x + 1, y, 1, 1, birdCol)
                    fillRect(x + 2, y + 1, 1, 1, birdCol)
                }
            }
            curAlpha = 1f
        }

        // 6. Drifting clouds
        val cloudAlpha = 1f - ((n - 0.30f) / 0.35f).coerceIn(0f, 1f)
        if (cloudAlpha > 0f) {
            curAlpha = cloudAlpha
            val d = t * 0.0011
            val c1 = (((10.0 + d) % 150.0) - 16.0).roundToInt()
            val c2 = (((74.0 + d * 0.7) % 150.0) - 16.0).roundToInt()
            fillRect(c1 + 2, 8, 6, 1, kCloud); fillRect(c1, 9, 11, 2, kCloud); fillRect(c1 + 1, 11, 9, 1, kCloud)
            fillRect(c2 + 1, 16, 4, 1, kCloud); fillRect(c2, 17, 8, 1, kCloud); fillRect(c2 + 2, 18, 5, 1, kCloud)
            curAlpha = 1f
        }

        // 7. Mountains + hills + meadow + path
        for (x in 0 until sw) {
            val h = SnowGlobePalette.hM(x)
            fillRect(x, h, 1, 1, kMtnHi)
            fillRect(x, h + 1, 1, 42 - h, kMtn)
        }
        for (x in 0 until sw) {
            val h = SnowGlobePalette.hH(x)
            fillRect(x, h, 1, sh - h, kGrass)
        }
        fillRect(0, 45, sw, sh - 45, kGrass2)
        for (x in 0 until sw step 2) fillRect(x, 44, 1, 1, kGrass2)
        for (tf in SnowGlobePalette.tufts) fillRect(tf.x, tf.y, 1, 1, kTuft)
        fillRect(17, 44, 9, 2, kPath)
        fillRect(24, 45, 10, 2, kPath)
        fillRect(32, 46, 18, 2, kPath)
        fillRect(48, 47, 6, 1, kPath)

        // Long golden-hour ground shadows
        if (mid > 0f) {
            val shCol = 0x3A2238
            curAlpha = 0.34f * mid; fillRect(58, 44, 42, 1, shCol); fillRect(62, 45, 36, 1, shCol)
            curAlpha = 0.26f * mid; fillRect(14, 44, 58, 1, shCol)
            curAlpha = 0.30f * mid; fillRect(30, 46, 28, 1, shCol); fillRect(34, 47, 20, 1, shCol)
            curAlpha = 1f
        }

        // 8. Pixel cottage
        fillRect(26, 13, 3, 7, kChim)
        fillRect(25, 12, 5, 1, kChim)
        fillRect(8, 27, 24, 17, kWall)
        for (y in 29 until 44 step 3) fillRect(8, y, 24, 1, kWallLine)
        for (y in 14 until 28) {
            val hw = (1f + (y - 14) * 1.08f).roundToInt()
            fillRect(20 - hw, y, hw * 2 + 1, 1, if ((y - 14) % 3 == 2) kRoofLine else kRoof)
        }
        fillRect(4, 27, 33, 1, kRoofLine)

        val lit = n > 0.80f
        fun drawWin(x: Int, y: Int, w: Int, h: Int, bright: Boolean) {
            if (lit) {
                curAlpha = 0.16f; fillRect(x - 3, y - 3, w + 6, h + 6, 0xFFBF60)
                curAlpha = 0.30f; fillRect(x - 1, y - 1, w + 2, h + 2, 0xFFC870)
                curAlpha = 1f
            }
            fillRect(x, y, w, h, kFrame)
            fillRect(x + 1, y + 1, w - 2, h - 2, if (lit) (if (bright) 0xFFC65A else 0xF5B04C) else kGlass)
            if (lit) fillRect(x + 1, y + 1, w - 2, 1, 0xFFF0B6) else fillRect(x + 1, y + 1, 1, 1, 0xFFFFFF)
            fillRect(x + (w shr 1), y + 1, 1, h - 2, kFrame)
        }
        drawWin(19, 19, 4, 4, false)
        drawWin(10, 31, 6, 5, true)
        drawWin(24, 31, 6, 5, false)
        fillRect(17, 35, 6, 9, kFrame)
        fillRect(18, 36, 4, 8, kDoor)
        fillRect(21, 40, 1, 1, 0xE0B84A)
        fillRect(16, 43, 8, 1, kStone)

        // Warm window light spill onto the night yard
        if (lit) {
            for (y in 44 until sh) {
                val i = y - 44
                curAlpha = 0.13f - i * 0.008f
                fillRect((9f - i * 0.8f).roundToInt(), y, (18f + i * 2.0f).roundToInt(), 1, 0xFFB24A)
                curAlpha = 0.16f - i * 0.012f
                fillRect((12f - i * 0.4f).roundToInt(), y, (10f + i * 1.0f).roundToInt(), 1, 0xFFD27A)
            }
            curAlpha = 1f
        }

        // 9. Fence, bench, and figure
        for (x in 36..72 step 4) {
            fillRect(x, 38, 1, 6, kFence)
            fillRect(x, 38, 1, 1, kFenceHi)
        }
        fillRect(36, 39, 37, 1, kFence)
        fillRect(36, 42, 37, 1, kFence)
        fillRect(46, 40, 12, 1, kBench); fillRect(46, 41, 1, 2, kBench); fillRect(57, 41, 1, 2, kBench)
        fillRect(45, 43, 14, 1, kBench); fillRect(46, 44, 1, 2, kBench); fillRect(57, 44, 1, 2, kBench)
        fillRect(50, 36, 3, 1, kHair); fillRect(50, 37, 1, 2, kHair); fillRect(51, 37, 2, 2, kSkin)
        fillRect(50, 39, 3, 4, kShirt); fillRect(50, 43, 4, 1, kPants); fillRect(53, 44, 1, 2, kPants)
        fillRect(53, 46, 2, 1, kHair)

        // 10. Tree with textured pixel canopy
        fillRect(99, 31, 3, 14, kTrunk); fillRect(101, 31, 1, 14, kTrunkLo)
        fillRect(98, 44, 5, 1, kTrunk); fillRect(97, 36, 2, 1, kTrunk); fillRect(102, 34, 2, 1, kTrunk)
        for (y in 9 until 37) {
            for (x in 85 until 116) {
                val inside = hypot((x - 100).toDouble(), (y - 25).toDouble()) <= 8.4 ||
                    hypot((x - 94).toDouble(), (y - 28).toDouble()) <= 5.0 ||
                    hypot((x - 106).toDouble(), (y - 28).toDouble()) <= 5.0 ||
                    hypot((x - 100).toDouble(), (y - 18).toDouble()) <= 5.3
                if (!inside) continue
                val v = (x - 93) + (y - 17) +
                    5.0 * sin(x * 0.95) * sin(y * 1.15 + 1.0) +
                    ((x + y) and 1) * 3 -
                    if (n > 0.5f) 4 else 0
                pixels[y * sw + x] = (if (v < 7.0) kLeafHi else if (v > 19.0) kLeafLo else kLeaf) or (0xFF shl 24)
            }
        }

        // Golden-hour / dawn warm rim light & overlay tint
        if (mid > 0.02f) {
            curAlpha = mid
            fillRect(53, 37, 1, 2, 0xFFB868)
            fillRect(53, 39, 1, 4, 0xFFA858)
            fillRect(57, 40, 1, 1, 0xFFB060)
            fillOverlay(if (dw > 0.5f) 0xFF8AA0 else 0xFF9A3C, 0.42f * mid)
            curAlpha = 1f
        }

        // 11. Dandelions by day, fireflies by night
        val dandAlpha = 1f - (n * 1.6f).coerceIn(0f, 1f)
        if (dandAlpha > 0f) {
            curAlpha = dandAlpha
            for (d in SnowGlobePalette.dands) {
                fillRect(d.x, d.y, 1, 1, if (d.puff) 0xFFFFFF else 0xFFE14D)
            }
        }
        val flyAlpha = ((n - 0.78f) / 0.22f).coerceIn(0f, 1f)
        if (flyAlpha > 0f) {
            for (f in SnowGlobePalette.flies) {
                val x = (f.x + 3.0 * sin(t * 0.0011 + f.idx)).roundToInt()
                val y = (f.y + 2.0 * sin(t * 0.0017 + f.idx * 2.0)).roundToInt()
                val a = flyAlpha * (0.35f + 0.65f * max(0f, sin(t * 0.004 + f.idx * 1.3).toFloat()))
                curAlpha = a * 0.30f; fillRect(x - 1, y, 3, 1, 0xD8FF7A); fillRect(x, y - 1, 1, 3, 0xD8FF7A)
                curAlpha = a; fillRect(x, y, 1, 1, 0xF2FFB0)
            }
        }
        curAlpha = 1f

        bitmap.setPixels(pixels, 0, sw, 0, 0, sw, sh)
    }
}

/**
 * Pixel-art Snow Globe toggle switch rendered natively with Jetpack Compose Canvas.
 * Rolls a magnifying glass marble across a cottage diorama through Golden Hour (ON) and Dawn (OFF).
 */
@Composable
fun SnowGlobeToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    playSound: Boolean = true,
    width: Dp = 80.dp,
    height: Dp = 49.dp
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()
    val renderer = remember {
        SnowGlobeRenderer(checked).also { it.renderScene() }
    }
    val imageBitmap = remember(renderer) { renderer.bitmap.asImageBitmap() }
    var frameTick by remember { mutableLongStateOf(0L) }
    val latestOnCheckedChange by rememberUpdatedState(onCheckedChange)

    LaunchedEffect(checked, reducedMotion) {
        renderer.setTarget(checked, instant = reducedMotion)
        if (reducedMotion) {
            frameTick += 1L
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            val done = withFrameNanos { nanos ->
                val dtMs = if (lastNanos == 0L) 16.6f else ((nanos - lastNanos) / 1_000_000f).coerceIn(1f, 64f)
                lastNanos = nanos
                val settled = renderer.step(dtMs)
                frameTick += 1L
                settled
            }
            if (done) break
        }
    }

    val bezelPath = remember { Path() }
    val winPath = remember { Path() }
    val marblePath = remember { Path() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(width)
            .height(height)
            .alpha(if (enabled) 1f else 0.52f)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (playSound) {
                        StartupSoundEngine.playInteraction(
                            if (next) InteractionSoundKind.TOGGLE_ON else InteractionSoundKind.TOGGLE_OFF
                        )
                    }
                    latestOnCheckedChange(next)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.width(width).height(height)) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            val scaleFactor = min(
                size.width / SnowGlobeConstants.STAGE_W,
                size.height / SnowGlobeConstants.STAGE_H
            )
            val tx = (size.width - SnowGlobeConstants.STAGE_W * scaleFactor) / 2f
            val ty = (size.height - SnowGlobeConstants.STAGE_H * scaleFactor) / 2f

            withTransform({
                translate(left = tx, top = ty)
                scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero)
            }) {
                drawSnowGlobeStage(
                    renderer = renderer,
                    imageBitmap = imageBitmap,
                    bezelPath = bezelPath,
                    winPath = winPath,
                    marblePath = marblePath
                )
            }
        }
    }
}

private fun DrawScope.drawSnowGlobeStage(
    renderer: SnowGlobeRenderer,
    imageBitmap: androidx.compose.ui.graphics.ImageBitmap,
    bezelPath: Path,
    winPath: Path,
    marblePath: Path
) {
    val p = renderer.p
    val n = SnowGlobePhysics.dayOf(p)
    val mid = SnowGlobePhysics.midAmount(p)
    val dw = renderer.dw
    val lit = n > 0.80f
    val pos = SnowGlobePhysics.posOf(p)

    // Clay bezel color shifts Day -> Golden Hour / Dawn -> Night
    val bezRgb = mixRgb(
        mixRgb(SnowGlobePalette.bezDay, SnowGlobePalette.bezNight, n),
        mixRgb(SnowGlobePalette.bezGold, SnowGlobePalette.bezDawn, dw),
        mid * 0.75f
    )
    val hlAlpha = 0.90f + (0.16f - 0.90f) * n
    val glowAlpha = if (lit) 0.72f else mid * 0.50f

    // 1. Warm bottom glow at night / golden hour
    if (glowAlpha > 0.02f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFA840).copy(alpha = glowAlpha),
                    Color(0xFFFF8C28).copy(alpha = glowAlpha * 0.25f),
                    Color.Transparent
                ),
                center = Offset(180f, 190f),
                radius = 132f
            ),
            topLeft = Offset(48f, 148f),
            size = Size(264f, 70f)
        )
    }

    // 2. Soft drop shadow beneath the clay bezel
    drawRoundRect(
        color = Color(0xFF1E1810).copy(alpha = 0.28f + 0.22f * n),
        topLeft = Offset(19f, 44f),
        size = Size(322f, 158f),
        cornerRadius = CornerRadius(79f, 79f)
    )

    // 3. Clay pill bezel (330x160 at 15,30)
    bezelPath.reset()
    bezelPath.addRoundRect(RoundRect(Rect(15f, 30f, 345f, 190f), CornerRadius(80f, 80f)))
    drawPath(path = bezelPath, color = bezRgb.toComposeColor())
    // Top inner highlight
    drawRoundRect(
        color = Color.White.copy(alpha = hlAlpha * 0.58f),
        topLeft = Offset(17f, 32f),
        size = Size(326f, 156f),
        cornerRadius = CornerRadius(78f, 78f),
        style = Stroke(width = 2.6f)
    )
    // Lower warm amber bounce rim at night
    if (lit) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.78f to Color.Transparent,
                    1.0f to Color(0xFFFFBA60).copy(alpha = 0.72f)
                ),
                startY = 30f,
                endY = 190f
            ),
            topLeft = Offset(16f, 31f),
            size = Size(328f, 158f),
            cornerRadius = CornerRadius(79f, 79f),
            style = Stroke(width = 3.2f)
        )
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.16f + 0.20f * n),
        topLeft = Offset(15f, 30f),
        size = Size(330f, 160f),
        cornerRadius = CornerRadius(80f, 80f),
        style = Stroke(width = 1.6f)
    )

    // 4. Inner pixel-art diorama window (300x130 at 30,45)
    winPath.reset()
    winPath.addRoundRect(RoundRect(Rect(30f, 45f, 330f, 175f), CornerRadius(65f, 65f)))
    clipPath(winPath) {
        drawImage(
            image = imageBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(SnowGlobeConstants.SW, SnowGlobeConstants.SH),
            dstOffset = IntOffset(30, 45),
            dstSize = IntSize(SnowGlobeConstants.WIN_W.toInt(), SnowGlobeConstants.WIN_H.toInt()),
            filterQuality = FilterQuality.None
        )

        // 5. Rolling magnifying glass marble
        val r = SnowGlobeConstants.R
        val cx = 30f + (9f + r) + (SnowGlobeConstants.WIN_W - 18f - r * 2f) * pos
        val cy = 45f + SnowGlobeConstants.WIN_H / 2f

        // Contact shadow
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.28f to Color.Black.copy(alpha = 0.34f),
                    1.0f to Color.Transparent
                ),
                center = Offset(cx + 5f, cy + 14f),
                radius = r * 1.1f
            ),
            radius = r * 1.1f,
            center = Offset(cx + 5f, cy + 14f)
        )

        marblePath.reset()
        marblePath.addOval(Rect(cx - r, cy - r, cx + r, cy + r))
        clipPath(marblePath) {
            // Magnified 1.32x pixel-art slice directly under the marble!
            val halfSrc = r / (SnowGlobeConstants.PX * SnowGlobeConstants.MAG)
            val srcCx = (cx - 30f) / SnowGlobeConstants.PX
            val srcCy = (cy - 45f) / SnowGlobeConstants.PX
            val srcLeft = (srcCx - halfSrc).roundToInt().coerceIn(0, SnowGlobeConstants.SW - 1)
            val srcTop = (srcCy - halfSrc).roundToInt().coerceIn(0, SnowGlobeConstants.SH - 1)
            val srcSide = (halfSrc * 2f).roundToInt().coerceAtLeast(1)
            val clampedW = min(srcSide, SnowGlobeConstants.SW - srcLeft)
            val clampedH = min(srcSide, SnowGlobeConstants.SH - srcTop)

            drawImage(
                image = imageBitmap,
                srcOffset = IntOffset(srcLeft, srcTop),
                srcSize = IntSize(clampedW, clampedH),
                dstOffset = IntOffset((cx - r).roundToInt(), (cy - r).roundToInt()),
                dstSize = IntSize((r * 2f).roundToInt(), (r * 2f).roundToInt()),
                filterQuality = FilterQuality.None
            )

            // Spherical glass body shading: edge darkening
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.76f to Color(0xFF0E122E).copy(alpha = 0.12f),
                        1.0f to Color(0xFF080A1E).copy(alpha = 0.52f)
                    ),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )

            // Upper-left bright sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.28f - n * 0.08f),
                        0.55f to Color.Transparent
                    ),
                    center = Offset(cx - r * 0.38f, cy - r * 0.46f),
                    radius = r * 1.05f
                ),
                radius = r,
                center = Offset(cx, cy)
            )

            // Warm caustic light bounce lower-right
            val causticColor = when {
                lit -> Color(0xFFFFD68C).copy(alpha = 0.44f)
                mid > 0.3f -> Color(0xFFFFC478).copy(alpha = 0.50f)
                else -> Color(0xFFFFFCEC).copy(alpha = 0.42f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(0.0f to causticColor, 1.0f to Color.Transparent),
                    center = Offset(cx + r * 0.44f, cy + r * 0.52f),
                    radius = r * 0.6f
                ),
                radius = r,
                center = Offset(cx, cy)
            )
        }

        // Marble rim highlight + crescent specular arcs + sparkle dot
        drawCircle(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.85f),
                    0.5f to Color.White.copy(alpha = 0.10f),
                    1.0f to Color.White.copy(alpha = 0.42f)
                ),
                startY = cy - r,
                endY = cy + r
            ),
            radius = r - 0.8f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.7f)
        )
        val arcRad = r * 0.84f
        drawArc(
            color = Color.White.copy(alpha = 0.62f),
            startAngle = 191f,
            sweepAngle = 61f,
            useCenter = false,
            topLeft = Offset(cx - arcRad, cy - arcRad),
            size = Size(arcRad * 2f, arcRad * 2f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color.White.copy(alpha = 0.92f),
            startAngle = 202f,
            sweepAngle = 32f,
            useCenter = false,
            topLeft = Offset(cx - arcRad, cy - arcRad),
            size = Size(arcRad * 2f, arcRad * 2f),
            style = Stroke(width = 2.5f, cap = StrokeCap.Round)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = 2.8f,
            center = Offset(cx + r * 0.5f, cy - r * 0.56f)
        )
        val lowerRad = r * 0.9f
        drawArc(
            color = Color.White.copy(alpha = 0.30f),
            startAngle = 22f,
            sweepAngle = 46f,
            useCenter = false,
            topLeft = Offset(cx - lowerRad, cy - lowerRad),
            size = Size(lowerRad * 2f, lowerRad * 2f),
            style = Stroke(width = 2f, cap = StrokeCap.Round)
        )

        // Recessed window inner lip shadow
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Black.copy(alpha = 0.40f),
                    0.18f to Color.Transparent,
                    0.88f to Color.Transparent,
                    1.0f to Color.White.copy(alpha = 0.16f)
                ),
                startY = 45f,
                endY = 175f
            ),
            topLeft = Offset(30f, 45f),
            size = Size(SnowGlobeConstants.WIN_W, SnowGlobeConstants.WIN_H),
            cornerRadius = CornerRadius(65f, 65f)
        )
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.30f),
            topLeft = Offset(30f, 45f),
            size = Size(SnowGlobeConstants.WIN_W, SnowGlobeConstants.WIN_H),
            cornerRadius = CornerRadius(65f, 65f),
            style = Stroke(width = 1.8f)
        )
    }
}
