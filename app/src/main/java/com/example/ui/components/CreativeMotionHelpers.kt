package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AquaMint
import com.example.ui.theme.IceMintBg
import com.example.ui.theme.SeafoamSoft
import com.example.ui.theme.TealAbyss
import com.example.ui.theme.TealLagoon
import com.example.ui.theme.TealOcean
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Accessibility-first motion preference tracker.
 * Reads Android's system ANIMATOR_DURATION_SCALE and allows manual override inside the FX Lab.
 */
object MotionPreferences {
    private val _manualReduceMotion = MutableStateFlow<Boolean?>(null)
    val manualReduceMotionFlow: StateFlow<Boolean?> = _manualReduceMotion.asStateFlow()

    fun setManualReduceMotion(enabled: Boolean?) {
        _manualReduceMotion.value = enabled
    }

    fun isSystemReduceMotionEnabled(context: Context?): Boolean {
        if (context == null) return false
        return try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale <= 0.01f
        } catch (_: Throwable) {
            false
        }
    }

    fun resolveReduceMotion(systemReduced: Boolean, manualOverride: Boolean?): Boolean =
        manualOverride ?: systemReduced
}

@Composable
fun rememberPrefersReducedMotion(): Boolean {
    val context = LocalContext.current
    val systemReduced = remember(context) { MotionPreferences.isSystemReduceMotionEnabled(context) }
    val manualOverride by MotionPreferences.manualReduceMotionFlow.collectAsStateWithLifecycle()
    return MotionPreferences.resolveReduceMotion(systemReduced, manualOverride)
}

// --- 01. Glass Shatter Math ---
data class ShatterShard(
    val id: Int,
    val centerXFrac: Float,
    val centerYFrac: Float,
    val points: List<Pair<Float, Float>>, // relative offsets in fraction of width/height
    val vx: Float,
    val vy: Float,
    val spinDeg: Float,
    val tint: Color
)

data class ShardTransform(
    val dxFrac: Float,
    val dyFrac: Float,
    val rotationDeg: Float,
    val alpha: Float
)

fun generateGlassShards(): List<ShatterShard> {
    val palette = listOf(TealAbyss, TealOcean, TealLagoon, AquaMint, SeafoamSoft, IceMintBg)
    // Sharp uneven radial triangular/quad shards radiating from impact center (0.5, 0.5)
    val ring = listOf(
        Triple(0.0f, 0.0f, listOf(0.0f to 0.0f, 0.36f to 0.0f, 0.14f to 0.32f)),
        Triple(0.36f, 0.0f, listOf(0.36f to 0.0f, 0.72f to 0.0f, 0.54f to 0.38f, 0.14f to 0.32f)),
        Triple(0.72f, 0.0f, listOf(0.72f to 0.0f, 1.0f to 0.0f, 1.0f to 0.42f, 0.54f to 0.38f)),
        Triple(0.0f, 0.32f, listOf(0.0f to 0.0f, 0.14f to 0.32f, 0.24f to 0.68f, 0.0f to 0.62f)),
        Triple(0.54f, 0.38f, listOf(0.14f to 0.32f, 0.54f to 0.38f, 0.48f to 0.72f, 0.24f to 0.68f)),
        Triple(1.0f, 0.42f, listOf(0.54f to 0.38f, 1.0f to 0.42f, 1.0f to 0.78f, 0.64f to 0.74f)),
        Triple(0.0f, 0.62f, listOf(0.0f to 0.62f, 0.24f to 0.68f, 0.34f to 1.0f, 0.0f to 1.0f)),
        Triple(0.48f, 0.72f, listOf(0.24f to 0.68f, 0.48f to 0.72f, 0.68f to 1.0f, 0.34f to 1.0f)),
        Triple(0.64f, 0.74f, listOf(0.48f to 0.72f, 0.64f to 0.74f, 1.0f to 0.78f, 1.0f to 1.0f, 0.68f to 1.0f)),
        Triple(0.5f, 0.5f, listOf(0.54f to 0.38f, 0.64f to 0.74f, 0.48f to 0.72f))
    )
    return ring.mapIndexed { idx, (_, _, pts) ->
        val cx = pts.map { it.first }.average().toFloat()
        val cy = pts.map { it.second }.average().toFloat()
        val outX = (cx - 0.5f) * 1.65f + (if (idx % 2 == 0) 0.14f else -0.14f)
        val outY = (cy - 0.5f) * 0.9f - 0.22f
        val spin = (if (idx % 2 == 0) 1f else -1f) * (28f + (idx * 13) % 48)
        ShatterShard(
            id = idx,
            centerXFrac = cx,
            centerYFrac = cy,
            points = pts,
            vx = outX,
            vy = outY,
            spinDeg = spin,
            tint = palette[idx % palette.size]
        )
    }
}

fun computeShardTransform(shard: ShatterShard, progress: Float): ShardTransform {
    val p = progress.coerceIn(0f, 1f)
    // Outward impulse + gentle gravity drop under 1.5s
    val dx = shard.vx * p
    val dy = shard.vy * p + (p * p * 1.15f)
    val rot = shard.spinDeg * p
    val alpha = (1f - (p * p * 1.08f)).coerceIn(0f, 1f)
    return ShardTransform(dxFrac = dx, dyFrac = dy, rotationDeg = rot, alpha = alpha)
}

// --- 06. Photo Trail Deck (10 curated campus/cadet postcards) ---
data class PhotoTrailItem(val id: Int, val label: String, val caption: String, val colorA: Color, val colorB: Color)

val PHOTO_TRAIL_DECK: List<PhotoTrailItem> = listOf(
    PhotoTrailItem(1, "CCR Dawn", "Morning PT mist", TealAbyss, TealOcean),
    PhotoTrailItem(2, "BCC Breeze", "Riverbank echo", TealOcean, TealLagoon),
    PhotoTrailItem(3, "PCC Parade", "Crisp drill line", TealLagoon, AquaMint),
    PhotoTrailItem(4, "RCC Grounds", "Evening chai walk", TealAbyss, TealLagoon),
    PhotoTrailItem(5, "MCC Lights", "Night study hall", Color(0xFF142E13), TealOcean),
    PhotoTrailItem(6, "FCC Arch", "Heritage campus", TealOcean, AquaMint),
    PhotoTrailItem(7, "JCC Fields", "Matchday energy", TealLagoon, SeafoamSoft),
    PhotoTrailItem(8, "SCC Hills", "Horizon lookout", Color(0xFF234721), AquaMint),
    PhotoTrailItem(9, "CCC Squad", "Batch brotherhood", TealAbyss, SeafoamSoft),
    PhotoTrailItem(10, "Geajao Night", "Stars over campus", Color(0xFF0E1F0D), TealLagoon)
)

// --- 07. Sunset Scroll Palette Interpolation ---
data class SunsetSkyState(
    val topColor: Color,
    val bottomColor: Color,
    val sunColor: Color,
    val sunYFrac: Float,
    val starAlpha: Float,
    val headline: String
)

fun interpolateSunsetSky(progress: Float): SunsetSkyState {
    val p = progress.coerceIn(0f, 1f)
    return if (p < 0.5f) {
        val t = p / 0.5f
        SunsetSkyState(
            topColor = lerp(Color(0xFF8FCF6A), Color(0xFF2E5D2C), t),
            bottomColor = lerp(Color(0xFFF3FBE6), Color(0xFFFFB86C), t),
            sunColor = lerp(Color(0xFFFFF5CC), Color(0xFFFF9248), t),
            sunYFrac = 0.24f + t * 0.36f,
            starAlpha = 0f,
            headline = if (t < 0.55f) "Catch the bright horizon." else "Stay for the last light."
        )
    } else {
        val t = (p - 0.5f) / 0.5f
        SunsetSkyState(
            topColor = lerp(Color(0xFF2E5D2C), Color(0xFF0E1F0D), t),
            bottomColor = lerp(Color(0xFFFFB86C), Color(0xFF1B3B1A), t),
            sunColor = lerp(Color(0xFFFF9248), Color(0xFFC7E9A5), t),
            sunYFrac = 0.60f + t * 0.34f,
            starAlpha = t.coerceIn(0f, 1f),
            headline = if (t < 0.45f) "Stay for the last light." else "Then stay for the stars."
        )
    }
}

// --- 08. Follow Text Eye Pupil Tracking ---
fun computeEyePupilOffset(touch: Offset?, eyeCenter: Offset, maxOffsetPx: Float): Offset {
    if (touch == null) return Offset.Zero
    val dx = touch.x - eyeCenter.x
    val dy = touch.y - eyeCenter.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (dist < 1f) return Offset.Zero
    val clamped = dist.coerceAtMost(maxOffsetPx)
    return Offset(dx / dist * clamped, dy / dist * clamped)
}

// --- 09. Book Flip Angle Mapping ---
fun computeBookFlipAngle(progress: Float): Float =
    -180f * progress.coerceIn(0f, 1f)

// --- 10. Silk Displacement Helper ---
fun silkWaveY(xNorm: Float, phase: Float, touchXNorm: Float, pullStrength: Float): Float {
    val dist = (xNorm - touchXNorm)
    val gaussian = kotlin.math.exp(-(dist * dist * 16f).toDouble()).toFloat()
    return sin(xNorm * 8f + phase) * (0.28f + 0.72f * pullStrength * gaussian)
}

/**
 * Reusable Liquid Glass pill button with subtle translucent fill, bright top specular rim,
 * and teal-aqua sheen that keeps labels effortlessly readable.
 */
@Composable
fun LiquidGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    darkGlass: Boolean = false
) {
    val bgBrush = if (darkGlass) {
        Brush.verticalGradient(
            colors = listOf(
                TealLagoon.copy(alpha = 0.62f),
                TealAbyss.copy(alpha = 0.78f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                IceMintBg.copy(alpha = 0.72f),
                SeafoamSoft.copy(alpha = 0.68f)
            )
        )
    }
    val rimColor = if (darkGlass) SeafoamSoft.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.95f)
    val fgColor = if (darkGlass) IceMintBg else TealAbyss

    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable {
                StartupSoundEngine.playInteraction(InteractionSoundKind.CLICK)
                onClick()
            },
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, rimColor),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
