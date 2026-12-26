package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.GeajaoConstants
import com.example.ui.theme.BrassGold
import com.example.ui.theme.GeajaoBluePrimary
import com.example.ui.theme.GeajaoSkyAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Generates and plays the customizable brand startup chime and tactile button interaction sounds
 * using native PCM AudioTrack. Zero external audio asset files required; fails silently in
 * headless tests/emulators without audio hardware.
 */
object StartupSoundEngine {
    const val SAMPLE_RATE = 44100
    const val DURATION_SECONDS = 1.65

    private val soundScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + Dispatchers.IO
    )
    private val lastInteractionEpochMs = java.util.concurrent.atomic.AtomicLong(0L)

    fun generateStartupChimePcm(
        sampleRate: Int = SAMPLE_RATE,
        volume: Float = 1f,
        style: AppSoundStyle = AppSoundStyle.CHIME
    ): ShortArray {
        val totalSamples = (sampleRate * DURATION_SECONDS).toInt()
        val pcm = ShortArray(totalSamples)
        val vol = volume.coerceIn(0f, 1f).toDouble()
        if (vol <= 0.001) return pcm

        data class Tone(val freq: Double, val startSec: Double, val decay: Double, val amp: Double)
        val tones = when (style) {
            AppSoundStyle.CHIME -> listOf(
                Tone(130.81, 0.00, 1.35, 0.24),
                Tone(261.63, 0.04, 1.25, 0.16),
                Tone(392.00, 0.14, 1.10, 0.14),
                Tone(523.25, 0.26, 0.95, 0.17),
                Tone(659.25, 0.39, 0.90, 0.15),
                Tone(783.99, 0.52, 0.85, 0.16),
                Tone(1046.50, 0.66, 0.82, 0.11)
            )
            AppSoundStyle.COSMIC -> listOf(
                Tone(110.00, 0.00, 1.50, 0.22),
                Tone(164.81, 0.08, 1.35, 0.16),
                Tone(246.94, 0.20, 1.20, 0.15),
                Tone(329.63, 0.34, 1.05, 0.16),
                Tone(493.88, 0.48, 0.95, 0.15),
                Tone(739.99, 0.62, 0.90, 0.13)
            )
            AppSoundStyle.SOFT -> listOf(
                Tone(196.00, 0.00, 1.10, 0.18),
                Tone(293.66, 0.12, 1.00, 0.15),
                Tone(392.00, 0.25, 0.92, 0.14),
                Tone(493.88, 0.40, 0.85, 0.12),
                Tone(587.33, 0.55, 0.80, 0.10)
            )
            AppSoundStyle.CRISP -> listOf(
                Tone(261.63, 0.00, 0.72, 0.19),
                Tone(523.25, 0.08, 0.65, 0.17),
                Tone(783.99, 0.17, 0.58, 0.16),
                Tone(1046.50, 0.27, 0.55, 0.15),
                Tone(1318.51, 0.38, 0.52, 0.11)
            )
        }
        val harmonicMix = when (style) {
            AppSoundStyle.SOFT -> 0.05
            AppSoundStyle.COSMIC -> 0.24
            AppSoundStyle.CRISP -> 0.28
            AppSoundStyle.CHIME -> 0.18
        }

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for (tone in tones) {
                val dt = t - tone.startSec
                if (dt >= 0.0) {
                    val attack = (dt / 0.025).coerceAtMost(1.0)
                    val env = attack * exp(-dt / tone.decay)
                    val wave = sin(2.0 * PI * tone.freq * dt) +
                        harmonicMix * sin(2.0 * PI * tone.freq * 2.0 * dt) * exp(-dt / 0.35)
                    sample += wave * env * tone.amp
                }
            }
            val tail = ((DURATION_SECONDS - t) / 0.12).coerceIn(0.0, 1.0)
            val clamped = (sample * tail * vol).coerceIn(-0.95, 0.95)
            pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    fun generateInteractionPcm(
        kind: InteractionSoundKind = InteractionSoundKind.CLICK,
        sampleRate: Int = SAMPLE_RATE,
        volume: Float = 1f,
        style: AppSoundStyle = AppSoundStyle.CHIME
    ): ShortArray {
        val durationSec = when (kind) {
            InteractionSoundKind.CONFIRM -> 0.16
            InteractionSoundKind.TOGGLE_ON, InteractionSoundKind.TOGGLE_OFF -> 0.095
            InteractionSoundKind.TAB -> 0.075
            InteractionSoundKind.CLICK -> 0.055
        }
        val totalSamples = (sampleRate * durationSec).toInt()
        val pcm = ShortArray(totalSamples)
        val vol = volume.coerceIn(0f, 1f).toDouble()
        if (vol <= 0.001) return pcm

        val basePitch = when (style) {
            AppSoundStyle.CHIME -> 1.0
            AppSoundStyle.COSMIC -> 0.86
            AppSoundStyle.SOFT -> 0.78
            AppSoundStyle.CRISP -> 1.24
        }
        val (fStart, fEnd) = when (kind) {
            InteractionSoundKind.CLICK -> (620.0 * basePitch) to (420.0 * basePitch)
            InteractionSoundKind.TAB -> (520.0 * basePitch) to (740.0 * basePitch)
            InteractionSoundKind.TOGGLE_ON -> (460.0 * basePitch) to (840.0 * basePitch)
            InteractionSoundKind.TOGGLE_OFF -> (720.0 * basePitch) to (380.0 * basePitch)
            InteractionSoundKind.CONFIRM -> (587.33 * basePitch) to (880.0 * basePitch)
        }
        val decaySec = when (kind) {
            InteractionSoundKind.CONFIRM -> 0.07
            InteractionSoundKind.CLICK -> 0.022
            else -> 0.036
        }

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val frac = (t / durationSec).coerceIn(0.0, 1.0)
            val freq = fStart + (fEnd - fStart) * frac
            val attack = (t / 0.004).coerceAtMost(1.0)
            val env = attack * exp(-t / decaySec)
            val tone = sin(2.0 * PI * freq * t) +
                if (kind == InteractionSoundKind.CONFIRM) 0.25 * sin(2.0 * PI * (fEnd * 1.5) * t) * exp(-t / 0.05) else 0.0
            val tail = ((durationSec - t) / 0.012).coerceIn(0.0, 1.0)
            val clamped = (tone * env * tail * 0.42 * vol).coerceIn(-0.90, 0.90)
            pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    private val _lastAudioPulseMs = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val lastAudioPulseMs: kotlinx.coroutines.flow.StateFlow<Long> = _lastAudioPulseMs

    fun notifyAudioPulse() {
        _lastAudioPulseMs.value = System.currentTimeMillis()
    }

    fun generateMusicalNotePcm(
        freqHz: Double,
        durationSec: Double = 0.28,
        sampleRate: Int = SAMPLE_RATE,
        volume: Float = 1f,
        style: AppSoundStyle = AppSoundStyle.CHIME
    ): ShortArray {
        val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val pcm = ShortArray(totalSamples)
        val vol = volume.coerceIn(0f, 1f).toDouble()
        if (vol <= 0.001 || freqHz <= 0.0) return pcm

        val harmonicMix = when (style) {
            AppSoundStyle.SOFT -> 0.08
            AppSoundStyle.COSMIC -> 0.28
            AppSoundStyle.CRISP -> 0.34
            AppSoundStyle.CHIME -> 0.20
        }
        val decay = when (style) {
            AppSoundStyle.CRISP -> durationSec * 0.38
            AppSoundStyle.COSMIC -> durationSec * 0.72
            else -> durationSec * 0.55
        }
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val attack = (t / 0.008).coerceAtMost(1.0)
            val env = attack * exp(-t / decay)
            val wave = sin(2.0 * PI * freqHz * t) +
                harmonicMix * sin(2.0 * PI * freqHz * 2.0 * t) * exp(-t / (decay * 0.55))
            val tail = ((durationSec - t) / 0.025).coerceIn(0.0, 1.0)
            val clamped = (wave * env * tail * 0.52 * vol).coerceIn(-0.92, 0.92)
            pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    fun playMusicalNote(freqHz: Double, durationSec: Double = 0.28, forcePreview: Boolean = false) {
        val effVol = if (forcePreview) {
            if (AudioPreferences.isMuted) 0f else AudioPreferences.masterVolume
        } else {
            AudioPreferences.effectiveButtonVolume()
        }
        if (effVol <= 0.01f) return
        notifyAudioPulse()
        val style = AudioPreferences.soundStyle
        soundScope.launch {
            val pcm = generateMusicalNotePcm(
                freqHz = freqHz,
                durationSec = durationSec,
                sampleRate = SAMPLE_RATE,
                volume = effVol,
                style = style
            )
            playStaticPcm(pcm, (durationSec * 1000).toLong() + 60L)
        }
    }

    suspend fun playChime(forcePreview: Boolean = false) = withContext(Dispatchers.IO) {
        val effVol = if (forcePreview) {
            if (AudioPreferences.isMuted) 0f else AudioPreferences.masterVolume
        } else {
            AudioPreferences.effectiveStartupVolume()
        }
        if (effVol <= 0.01f) return@withContext
        notifyAudioPulse()
        val pcm = generateStartupChimePcm(
            sampleRate = SAMPLE_RATE,
            volume = effVol,
            style = AudioPreferences.soundStyle
        )
        playStaticPcm(pcm, (DURATION_SECONDS * 1000).toLong() + 120L)
    }

    fun playInteraction(kind: InteractionSoundKind = InteractionSoundKind.CLICK, forcePreview: Boolean = false) {
        val effVol = if (forcePreview) {
            if (AudioPreferences.isMuted) 0f else AudioPreferences.masterVolume
        } else {
            AudioPreferences.effectiveButtonVolume()
        }
        if (effVol <= 0.01f) return

        val now = System.currentTimeMillis()
        val prev = lastInteractionEpochMs.get()
        if (!forcePreview && now - prev < 48L) return
        lastInteractionEpochMs.set(now)
        notifyAudioPulse()

        val style = AudioPreferences.soundStyle
        soundScope.launch {
            val pcm = generateInteractionPcm(
                kind = kind,
                sampleRate = SAMPLE_RATE,
                volume = effVol,
                style = style
            )
            playStaticPcm(pcm, 200L)
        }
    }

    private suspend fun playStaticPcm(pcm: ShortArray, holdMs: Long) {
        var track: AudioTrack? = null
        try {
            val minBuffer = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSizeBytes = maxOf(minBuffer, pcm.size * 2)
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSizeBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            delay(holdMs)
        } catch (_: Throwable) {
            // Silently ignore on devices/tests without audio output hardware
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }
}

/**
 * Full-screen animated brand splash overlay shown when the app opens.
 * Displays the user's Geajao logo with a directional light sweep, name title,
 * MUKHOSH Shapla footer signature, ambient pulsing rings, and synchronized chime audio.
 */
@Composable
fun GeajaoStartupSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.82f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val mukhoshAlpha = remember { Animatable(0f) }
    val sweepProgress = remember { Animatable(-0.6f) }
    val barProgress = remember { Animatable(0f) }
    val glowPulse = remember { Animatable(0.55f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect

        // Trigger synchronized brand chime sound effect right after first frame commits
        launch {
            delay(140L)
            StartupSoundEngine.playChime()
        }

        // Ambient aura glow
        launch {
            glowPulse.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            glowPulse.animateTo(0.75f, tween(900, easing = FastOutSlowInEasing))
        }

        // Logo spring reveal
        launch { logoAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }

        // Directional highlight shimmer wave across logo wordmark
        launch {
            delay(220L)
            sweepProgress.animateTo(1.6f, tween(1150, easing = FastOutSlowInEasing))
        }

        // App name + tagline slide in
        launch {
            delay(260L)
            titleAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            delay(260L)
            titleOffsetY.animateTo(
                0f,
                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            )
        }

        // Made By MUKHOSH signature
        launch {
            delay(540L)
            mukhoshAlpha.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        }

        // Progress hairline across 2.1s
        barProgress.animateTo(1f, tween(2150, easing = LinearEasing))
        delay(180L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(420, easing = FastOutSlowInEasing))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF020612))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onFinished() }
                .testTag("geajao_startup_splash_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Animated deep-space asteroid field & meteor streaks behind startup logo
            AsteroidFieldBackground(intensity = 1f)

            // Subtle radial blue-gold ambient glow behind the crisp black/white wordmark
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.45f)
                val radius = size.minDimension * 0.58f * glowPulse.value
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GeajaoBluePrimary.copy(alpha = 0.28f * glowPulse.value),
                            GeajaoSkyAccent.copy(alpha = 0.12f * glowPulse.value),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Exact Geajao uploaded logo with directional light shimmer wave
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .drawWithContent {
                            drawContent()
                            val p = sweepProgress.value
                            if (p in -0.5f..1.5f) {
                                val xStart = size.width * p
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            GeajaoSkyAccent.copy(alpha = 0.30f),
                                            Color.White.copy(alpha = 0.38f),
                                            Color.Transparent
                                        ),
                                        start = Offset(xStart - size.width * 0.32f, 0f),
                                        end = Offset(xStart + size.width * 0.18f, size.height)
                                    )
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.geajao_logo_brand),
                        contentDescription = "Geajao Logo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                // Title & Subtitle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = titleAlpha.value
                        translationY = titleOffsetY.value
                    }
                ) {
                    Text(
                        text = "GEAJAO",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 6.sp
                    )
                    Text(
                        text = "Cadet & Ex-Cadet Network",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodyMedium,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Sleek loading progress bar
                Box(
                    modifier = Modifier
                        .width(156.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barProgress.value.coerceIn(0f, 1f))
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(GeajaoBluePrimary, GeajaoSkyAccent, BrassGold)
                                )
                            )
                    )
                }
            }

            // Bottom MUKHOSH signature featuring the exact uploaded Shapla logo
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 44.dp)
                    .alpha(mukhoshAlpha.value)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mukhosh_logo_brand),
                            contentDescription = "MUKHOSH Logo",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(1.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Text(
                        text = GeajaoConstants.MADE_BY_MUKHOSH_TAG,
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
