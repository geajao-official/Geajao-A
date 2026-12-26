package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AquaMint
import com.example.ui.theme.BurgundyDepth
import com.example.ui.theme.CrimsonRegal
import com.example.ui.theme.IceMintBg
import com.example.ui.theme.SeafoamSoft
import com.example.ui.theme.TealAbyss
import com.example.ui.theme.TealLagoon
import com.example.ui.theme.TealOcean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure deterministic helper returning normalized waveform bar height in 0f..1f for tests and drawing.
 */
fun computeWaveformBarAmplitude(
    barIndex: Int,
    barCount: Int,
    phaseRad: Float,
    amplitudeScale: Float,
    style: AppSoundStyle = AppSoundStyle.CHIME,
    burstEnergy: Float = 0f,
    isMuted: Boolean = false
): Float {
    if (barCount <= 0) return 0.08f
    if (isMuted) return 0.08f
    val center = (barCount - 1) / 2f
    val distNorm = if (center > 0f) abs(barIndex - center) / center else 0f
    // Symmetric bell envelope so center bars dance taller like real voice/audio energy
    val envelope = (1f - distNorm * 0.52f).coerceIn(0.32f, 1f)
    val freqFactor = when (style) {
        AppSoundStyle.CHIME -> 0.62f
        AppSoundStyle.COSMIC -> 0.36f
        AppSoundStyle.SOFT -> 0.44f
        AppSoundStyle.CRISP -> 0.88f
    }
    val speedFactor = when (style) {
        AppSoundStyle.CHIME -> 1.0f
        AppSoundStyle.COSMIC -> 0.75f
        AppSoundStyle.SOFT -> 0.68f
        AppSoundStyle.CRISP -> 1.45f
    }
    val w1 = 0.5f + 0.5f * sin(phaseRad * speedFactor + barIndex * freqFactor)
    val w2 = 0.5f + 0.5f * cos(phaseRad * 1.37f * speedFactor - barIndex * (freqFactor * 0.68f))
    val base = (0.16f + 0.56f * (w1 * 0.65f + w2 * 0.35f) + 0.30f * burstEnergy.coerceIn(0f, 1f))
    return (base * envelope * amplitudeScale.coerceIn(0.05f, 1.2f)).coerceIn(0.08f, 1f)
}

/**
 * Animated multi-bar + flowing ribbon audio waveform visualizer themed in the
 * #1B3B1A → #2E5D2C → #5B8F43 → #8FCF6A → #C7E9A5 → #F3FBE6 palette.
 * Reacts smoothly to mute state, volume, sound style, and live audio bursts.
 * Uses zero offscreen saveLayers for silky streaming emulator performance.
 */
@Composable
fun AnimatedAudioWaveformVisualizer(
    modifier: Modifier = Modifier,
    barCount: Int = 24,
    isActive: Boolean = true,
    isMuted: Boolean = false,
    amplitudeScale: Float = 0.8f,
    soundStyle: AppSoundStyle = AppSoundStyle.CHIME,
    pulseTimestampMs: Long = 0L,
    height: Dp = 64.dp,
    darkBackdrop: Boolean = true,
    testTagName: String = "audio_waveform_visualizer"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive && !isMuted) 2100 else 4400,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform_phase_rad"
    )

    val burst = remember { Animatable(0f) }
    LaunchedEffect(pulseTimestampMs) {
        if (pulseTimestampMs > 0L && !isMuted) {
            burst.snapTo(1f)
            burst.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        }
    }

    val containerBg = if (darkBackdrop) {
        Brush.verticalGradient(
            colors = listOf(
                TealAbyss.copy(alpha = 0.92f),
                Color(0xFF132B12).copy(alpha = 0.94f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                IceMintBg,
                SeafoamSoft.copy(alpha = 0.45f)
            )
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(containerBg)
            .testTag(testTagName)
    ) {
        val w = size.width
        val h = size.height
        val centerY = h / 2f
        val safeScale = when {
            isMuted -> 0.08f
            !isActive -> amplitudeScale * 0.24f
            else -> amplitudeScale
        }

        // Subtle flowing background sine ribbon
        val wavePath = Path()
        val ribbonSteps = 42
        for (i in 0..ribbonSteps) {
            val t = i.toFloat() / ribbonSteps
            val x = w * t
            val env = sin(t * PI).toFloat()
            val yOff = sin(t * PI * 3.0 + phase).toFloat() *
                (h * 0.26f) * env * (0.28f + 0.72f * safeScale) * (1f + 0.3f * burst.value)
            val y = centerY + yOff
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }
        drawPath(
            path = wavePath,
            color = if (isMuted) CrimsonRegal.copy(alpha = 0.55f) else AquaMint.copy(alpha = if (darkBackdrop) 0.35f else 0.45f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Glowing center baseline hairline
        drawLine(
            color = if (darkBackdrop) SeafoamSoft.copy(alpha = 0.18f) else TealOcean.copy(alpha = 0.18f),
            start = Offset(12.dp.toPx(), centerY),
            end = Offset(w - 12.dp.toPx(), centerY),
            strokeWidth = 1.dp.toPx()
        )

        // Multi-bar mirrored spectrum equalizer
        val padH = 14.dp.toPx()
        val usableW = (w - padH * 2f).coerceAtLeast(10f)
        val slotW = usableW / barCount.coerceAtLeast(1)
        val barW = (slotW * 0.56f).coerceIn(2.5.dp.toPx(), 7.dp.toPx())
        val maxBarH = (h * 0.78f).coerceAtLeast(8f)

        val barBrush = if (isMuted) {
            Brush.verticalGradient(listOf(CrimsonRegal, BurgundyDepth))
        } else if (darkBackdrop) {
            Brush.verticalGradient(listOf(IceMintBg, SeafoamSoft, AquaMint, TealLagoon))
        } else {
            Brush.verticalGradient(listOf(TealAbyss, TealOcean, TealLagoon, AquaMint))
        }

        for (i in 0 until barCount) {
            val amp = computeWaveformBarAmplitude(
                barIndex = i,
                barCount = barCount,
                phaseRad = phase,
                amplitudeScale = safeScale,
                style = soundStyle,
                burstEnergy = burst.value,
                isMuted = isMuted
            )
            val barH = (maxBarH * amp).coerceAtLeast(4.dp.toPx())
            val x = padH + i * slotW + (slotW - barW) / 2f
            val y = centerY - barH / 2f

            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Radial circular pulsing audio wave halo designed to wrap the caller avatar in
 * Voice & Video Call HUDs using the teal-aqua-mint gradient palette.
 */
@Composable
fun CircularCallWaveformHalo(
    isActive: Boolean,
    isMuted: Boolean,
    isRinging: Boolean,
    modifier: Modifier = Modifier,
    spokeCount: Int = 32
) {
    val infiniteTransition = rememberInfiniteTransition(label = "call_halo")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isRinging) 1300 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "call_halo_phase"
    )
    val ripple by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "call_halo_ripple"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val minDim = size.minDimension
        val innerR = minDim * 0.34f
        val maxSpike = minDim * 0.14f

        // Expanding soft mint sonar ring
        if (isActive && !isMuted) {
            drawCircle(
                color = AquaMint.copy(alpha = (0.45f * (1f - ripple)).coerceIn(0f, 0.45f)),
                radius = innerR + minDim * 0.16f * ripple,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Radial audio bars around the avatar circumference
        val baseColor = if (isMuted) Color(0xFF5D8F8C) else AquaMint
        val tipColor = if (isMuted) Color(0xFF3E6A67) else SeafoamSoft
        for (i in 0 until spokeCount) {
            val angle = (2.0 * PI * i / spokeCount)
            val amp = computeWaveformBarAmplitude(
                barIndex = i,
                barCount = spokeCount,
                phaseRad = phase,
                amplitudeScale = when {
                    isMuted -> 0.1f
                    isRinging -> 0.92f
                    else -> 0.78f
                },
                style = if (isRinging) AppSoundStyle.CRISP else AppSoundStyle.COSMIC,
                isMuted = isMuted
            )
            val spikeLen = maxSpike * amp + 3.dp.toPx()
            val start = Offset(
                cx + (cos(angle) * innerR).toFloat(),
                cy + (sin(angle) * innerR).toFloat()
            )
            val end = Offset(
                cx + (cos(angle) * (innerR + spikeLen)).toFloat(),
                cy + (sin(angle) * (innerR + spikeLen)).toFloat()
            )
            drawLine(
                color = if (i % 2 == 0) baseColor else tipColor,
                start = start,
                end = end,
                strokeWidth = 2.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Ambient flowing teal-to-aqua aurora ribbon backdrop to make key banners & cards feel alive.
 */
@Composable
fun AuroraWaveRibbon(
    modifier: Modifier = Modifier,
    darkMode: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "aurora_wave")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_shift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        fun drawRibbon(freq: Double, ampFrac: Float, yFrac: Float, phaseMul: Float, color: Color) {
            val path = Path().apply {
                moveTo(0f, h)
                val steps = 28
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = w * t
                    val y = h * yFrac + sin(t * PI * freq + shift * phaseMul).toFloat() * (h * ampFrac)
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(path = path, color = color)
        }

        drawRibbon(
            freq = 1.8,
            ampFrac = 0.14f,
            yFrac = 0.62f,
            phaseMul = 1f,
            color = if (darkMode) TealLagoon.copy(alpha = 0.28f) else SeafoamSoft.copy(alpha = 0.50f)
        )
        drawRibbon(
            freq = 2.4,
            ampFrac = 0.10f,
            yFrac = 0.74f,
            phaseMul = -1.25f,
            color = if (darkMode) AquaMint.copy(alpha = 0.24f) else AquaMint.copy(alpha = 0.28f)
        )
    }
}
