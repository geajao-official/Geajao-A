package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.GeajaoBluePrimary
import com.example.ui.theme.GeajaoSkyAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class StarSeed(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val phase: Float,
    val brightness: Float
)

private data class AsteroidSeed(
    val startX: Float,
    val startY: Float,
    val speedX: Float,
    val speedY: Float,
    val radiusFrac: Float,
    val baseRotationDeg: Float,
    val spinSpeed: Float,
    val vertices: List<Float>,
    val tint: Color
)

private data class MeteorSeed(
    val startX: Float,
    val startY: Float,
    val speed: Float,
    val lengthFrac: Float,
    val phaseOffset: Float
)

/**
 * Lightweight deep-space asteroid field animated purely on a single Canvas pass.
 * Avoids CompositingStrategy.Offscreen / BlendMode saveLayers so SurfaceSyncGroup commits quickly.
 */
@Composable
fun AsteroidFieldBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val stars = remember {
        List(72) { i ->
            val h1 = ((i * 73 + 19) % 97) / 97f
            val h2 = ((i * 41 + 37) % 89) / 89f
            val h3 = ((i * 17 + 7) % 53) / 53f
            StarSeed(
                xFrac = h1,
                yFrac = h2,
                radiusDp = 0.8f + (i % 4) * 0.55f,
                phase = h3 * (2f * PI.toFloat()),
                brightness = 0.35f + (i % 5) * 0.14f
            )
        }
    }

    val asteroids = remember {
        val tints = listOf(
            Color(0xFF6B778C),
            Color(0xFF566277),
            Color(0xFF7B8597),
            Color(0xFF4C576B),
            Color(0xFF8B7F73)
        )
        List(9) { idx ->
            val vertexCount = 7 + (idx % 3)
            val radii = List(vertexCount) { v ->
                0.76f + (((idx * 13 + v * 29) % 19) / 19f) * 0.32f
            }
            AsteroidSeed(
                startX = ((idx * 31 + 11) % 100) / 100f,
                startY = ((idx * 47 + 23) % 100) / 100f,
                speedX = 0.08f + (idx % 4) * 0.035f,
                speedY = 0.045f + (idx % 3) * 0.025f,
                radiusFrac = 0.022f + (idx % 4) * 0.011f,
                baseRotationDeg = idx * 41f,
                spinSpeed = if (idx % 2 == 0) 1f else -1f,
                vertices = radii,
                tint = tints[idx % tints.size]
            )
        }
    }

    val meteors = remember {
        listOf(
            MeteorSeed(0.15f, 0.05f, 1.4f, 0.14f, 0.0f),
            MeteorSeed(0.68f, 0.02f, 1.2f, 0.18f, 0.38f),
            MeteorSeed(0.40f, 0.12f, 1.6f, 0.12f, 0.72f)
        )
    }

    val transition = rememberInfiniteTransition(label = "asteroid_field_motion")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "asteroid_drift"
    )
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_twinkle"
    )

    val rockPath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF020612),
                        Color(0xFF061026),
                        Color(0xFF0A1733),
                        Color(0xFF030714)
                    )
                )
            )
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Deep nebula soft glow accents
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GeajaoBluePrimary.copy(alpha = 0.18f * intensity),
                    Color.Transparent
                ),
                center = Offset(w * 0.25f, h * 0.22f),
                radius = size.minDimension * 0.65f
            ),
            center = Offset(w * 0.25f, h * 0.22f),
            radius = size.minDimension * 0.65f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GeajaoSkyAccent.copy(alpha = 0.10f * intensity),
                    Color.Transparent
                ),
                center = Offset(w * 0.80f, h * 0.72f),
                radius = size.minDimension * 0.55f
            ),
            center = Offset(w * 0.80f, h * 0.72f),
            radius = size.minDimension * 0.55f
        )

        // Twinkling starfield
        stars.forEach { s ->
            val pulse = 0.55f + 0.45f * sin(twinkle + s.phase)
            val alpha = (s.brightness * pulse * intensity).coerceIn(0.08f, 0.95f)
            drawCircle(
                color = Color(0xFFE6F1FF).copy(alpha = alpha),
                radius = s.radiusDp.dp.toPx(),
                center = Offset(s.xFrac * w, s.yFrac * h)
            )
        }

        // Periodic meteor streaks
        meteors.forEach { m ->
            val cycle = (drift * 3f + m.phaseOffset) % 1f
            if (cycle < 0.28f) {
                val progress = cycle / 0.28f
                val headX = (m.startX + progress * 0.48f) * w
                val headY = (m.startY + progress * 0.30f) * h
                val tailLen = size.minDimension * m.lengthFrac
                val tailX = headX - tailLen * 0.85f
                val tailY = headY - tailLen * 0.53f
                val streakAlpha = sin(progress * PI.toFloat()).coerceIn(0f, 1f) * 0.75f * intensity
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            GeajaoSkyAccent.copy(alpha = streakAlpha * 0.7f),
                            Color.White.copy(alpha = streakAlpha)
                        ),
                        start = Offset(tailX, tailY),
                        end = Offset(headX, headY)
                    ),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY),
                    strokeWidth = 2.2.dp.toPx()
                )
            }
        }

        // Faceted rotating drifting asteroids
        asteroids.forEach { a ->
            val rawX = (a.startX + drift * a.speedX * 4f) % 1.28f - 0.14f
            val rawY = (a.startY + drift * a.speedY * 4f) % 1.28f - 0.14f
            val cx = rawX * w
            val cy = rawY * h
            val baseR = size.minDimension * a.radiusFrac
            val rotDeg = a.baseRotationDeg + drift * 360f * a.spinSpeed

            rotate(degrees = rotDeg, pivot = Offset(cx, cy)) {
                rockPath.reset()
                val n = a.vertices.size
                for (i in 0 until n) {
                    val angle = (2.0 * PI * i) / n
                    val r = baseR * a.vertices[i]
                    val px = cx + (cos(angle) * r).toFloat()
                    val py = cy + (sin(angle) * r).toFloat()
                    if (i == 0) rockPath.moveTo(px, py) else rockPath.lineTo(px, py)
                }
                rockPath.close()

                // Soft atmospheric trail behind moving asteroid
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            GeajaoSkyAccent.copy(alpha = 0.16f * intensity)
                        ),
                        start = Offset(cx - baseR * 2.5f, cy - baseR * 1.4f),
                        end = Offset(cx, cy)
                    ),
                    start = Offset(cx - baseR * 2.5f, cy - baseR * 1.4f),
                    end = Offset(cx, cy),
                    strokeWidth = (baseR * 0.42f).coerceAtLeast(2f)
                )

                // Main rocky polygon body
                drawPath(
                    path = rockPath,
                    color = a.tint.copy(alpha = 0.90f * intensity)
                )
                // Sunlit rim highlight
                drawPath(
                    path = rockPath,
                    color = Color(0xFFD6E4FF).copy(alpha = 0.30f * intensity),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                // Subtle crater dots
                drawCircle(
                    color = Color(0xFF1A2233).copy(alpha = 0.45f * intensity),
                    radius = baseR * 0.22f,
                    center = Offset(cx - baseR * 0.22f, cy - baseR * 0.16f)
                )
                drawCircle(
                    color = Color(0xFF1A2233).copy(alpha = 0.32f * intensity),
                    radius = baseR * 0.14f,
                    center = Offset(cx + baseR * 0.26f, cy + baseR * 0.20f)
                )
            }
        }
    }
}

/**
 * Post-login animated Earth arrival transition:
 * Space stars recede above while a glowing curved blue Earth horizon with rotating
 * stylized continents and soft clouds rises smoothly, then fades into the live app.
 */
@Composable
fun EarthArrivalOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val riseProgress = remember { Animatable(0f) }
    val globeSpin = remember { Animatable(0f) }
    val badgeAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    val starPoints = remember {
        List(50) { i ->
            val x = ((i * 67 + 13) % 100) / 100f
            val y = ((i * 39 + 7) % 68) / 100f
            val r = 0.9f + (i % 3) * 0.5f
            Triple(x, y, r)
        }
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        riseProgress.snapTo(0f)
        globeSpin.snapTo(0f)
        badgeAlpha.snapTo(0f)
        overlayAlpha.snapTo(1f)

        launch {
            riseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
            )
        }
        launch {
            globeSpin.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
            )
        }
        launch {
            delay(200L)
            badgeAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        }
        delay(1700L)
        overlayAlpha.animateTo(0f, tween(480, easing = FastOutSlowInEasing))
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(380))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = overlayAlpha.value }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onFinished() }
                .testTag("earth_arrival_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF020714),
                                Color(0xFF071B3B),
                                Color(0xFF0E3A78),
                                Color(0xFF1D6CE0)
                            )
                        )
                    )
            ) {
                val w = size.width
                val h = size.height
                val p = riseProgress.value
                val spin = globeSpin.value

                // Upper space stars receding gently
                val starAlpha = (1f - p * 0.45f).coerceIn(0.25f, 1f)
                starPoints.forEach { (sx, sy, sr) ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.75f * starAlpha),
                        radius = sr.dp.toPx(),
                        center = Offset(sx * w, (sy - p * 0.08f).coerceAtLeast(0f) * h)
                    )
                }

                // Glowing blue atmospheric halo behind Earth horizon
                val earthRadius = w * 1.18f
                val earthCenterY = h * (1.28f - p * 0.24f) + earthRadius * 0.56f
                val center = Offset(w / 2f, earthCenterY)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF60C8FF).copy(alpha = 0.65f),
                            Color(0xFF2584FF).copy(alpha = 0.30f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = earthRadius * 1.18f
                    ),
                    center = center,
                    radius = earthRadius * 1.18f
                )

                // Planet Earth ocean body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF39A8FF),
                            Color(0xFF1565D8),
                            Color(0xFF0A2E72)
                        ),
                        center = Offset(w * 0.36f, earthCenterY - earthRadius * 0.55f),
                        radius = earthRadius * 1.45f
                    ),
                    center = center,
                    radius = earthRadius
                )

                // Stylized drifting emerald continents & cloud bands moving across horizon
                val driftShift = spin * w * 0.22f
                val continentColor = Color(0xFF34D399).copy(alpha = 0.38f)
                val cloudColor = Color.White.copy(alpha = 0.28f)
                val surfaceTop = earthCenterY - earthRadius

                drawCircle(
                    color = continentColor,
                    radius = earthRadius * 0.22f,
                    center = Offset(w * 0.30f + driftShift * 0.8f, surfaceTop + earthRadius * 0.26f)
                )
                drawCircle(
                    color = continentColor,
                    radius = earthRadius * 0.16f,
                    center = Offset(w * 0.68f + driftShift * 0.6f, surfaceTop + earthRadius * 0.30f)
                )
                drawCircle(
                    color = continentColor,
                    radius = earthRadius * 0.13f,
                    center = Offset(w * 0.50f + driftShift * 0.9f, surfaceTop + earthRadius * 0.18f)
                )

                drawCircle(
                    color = cloudColor,
                    radius = earthRadius * 0.18f,
                    center = Offset(w * 0.18f + driftShift * 1.3f, surfaceTop + earthRadius * 0.14f)
                )
                drawCircle(
                    color = cloudColor,
                    radius = earthRadius * 0.21f,
                    center = Offset(w * 0.82f - driftShift * 0.5f, surfaceTop + earthRadius * 0.16f)
                )

                // Crisp atmospheric blue-white rim arc
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFC4F1FF).copy(alpha = 0.90f),
                            GeajaoSkyAccent.copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        startY = surfaceTop,
                        endY = surfaceTop + earthRadius * 0.35f
                    ),
                    center = center,
                    radius = earthRadius,
                    style = Stroke(width = 4.dp.toPx())
                )
            }

            // Welcome badge floating over Earth horizon
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 120.dp, start = 28.dp, end = 28.dp)
                    .graphicsLayer {
                        alpha = badgeAlpha.value
                        translationY = (1f - badgeAlpha.value) * 24f
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1A56DB).copy(alpha = 0.35f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = "Entering Earth",
                            tint = Color(0xFFBAE6FD),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Text(
                    text = "WELCOME TO EARTH",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Entered Geajao Cadet Network",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD6EEFF),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Crisp animated startup overlay shown whenever a user opens the E-Tournaments menu.
 * Fast ~1.3s duration, tap-to-skip, zero Offscreen saveLayer allocations.
 */
@Composable
fun ETournamentsIntroOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val emblemScale = remember { Animatable(0.65f) }
    val ringScale = remember { Animatable(0.4f) }
    val textAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }
    val containerAlpha = remember { Animatable(1f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        emblemScale.snapTo(0.65f)
        ringScale.snapTo(0.4f)
        textAlpha.snapTo(0f)
        barProgress.snapTo(0f)
        containerAlpha.snapTo(1f)

        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            ringScale.animateTo(1.55f, tween(950, easing = FastOutSlowInEasing))
        }
        launch {
            delay(140L)
            textAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        launch {
            barProgress.animateTo(1f, tween(1150, easing = LinearEasing))
        }
        delay(1180L)
        containerAlpha.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(260))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = containerAlpha.value }
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2B010B),
                            Color(0xFF1B3B1A),
                            Color(0xFF2E5D2C)
                        )
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onFinished() }
                .testTag("etournaments_intro_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Radial pulse ring + subtle diagonal sheen lines
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.44f)
                val maxR = size.minDimension * 0.45f * ringScale.value
                drawCircle(
                    color = GeajaoSkyAccent.copy(alpha = (0.34f * (1.6f - ringScale.value)).coerceIn(0f, 0.34f)),
                    radius = maxR,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyanTactical.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.42f
                    ),
                    center = center,
                    radius = size.minDimension * 0.42f
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .size(88.dp)
                        .graphicsLayer {
                            scaleX = emblemScale.value
                            scaleY = emblemScale.value
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = "E-Tournaments Arena",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.alpha(textAlpha.value)
                ) {
                    Text(
                        text = "E-TOURNAMENTS",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 3.sp,
                        color = Color.White
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Free Fire • FC Mobile • E-Football",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFBAE6FD),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "INTER-CADET ARENA",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = BrassGold,
                        letterSpacing = 1.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barProgress.value.coerceIn(0f, 1f))
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.White, GeajaoSkyAccent, BrassGold)
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Animated startup overlay displayed whenever a user enters the Encrypted Chat menu.
 * Renders expanding signal waves, pulsing encrypted shield emblem, floating chat bubble dots,
 * and a sleek bottom progress bar with tap-to-skip support. Zero offscreen saveLayers.
 */
@Composable
fun ChatIntroOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val shieldScale = remember { Animatable(0.62f) }
    val waveProgress = remember { Animatable(0f) }
    val dotsProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }
    val containerAlpha = remember { Animatable(1f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        shieldScale.snapTo(0.62f)
        waveProgress.snapTo(0f)
        dotsProgress.snapTo(0f)
        textAlpha.snapTo(0f)
        barProgress.snapTo(0f)
        containerAlpha.snapTo(1f)

        launch {
            shieldScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            waveProgress.animateTo(1f, tween(1050, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180L)
            dotsProgress.animateTo(1f, tween(760, easing = LinearEasing))
        }
        launch {
            delay(130L)
            textAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
        }
        launch {
            barProgress.animateTo(1f, tween(1120, easing = LinearEasing))
        }
        delay(1150L)
        containerAlpha.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(240))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = containerAlpha.value }
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF10240F),
                            Color(0xFF1B3B1A),
                            Color(0xFF2E5D2C)
                        )
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onFinished() }
                .testTag("chat_intro_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Dual concentric encrypted signal rings & ambient glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.43f)
                val w1 = waveProgress.value
                val w2 = (waveProgress.value - 0.25f).coerceIn(0f, 1f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF10B981).copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.45f
                    ),
                    center = center,
                    radius = size.minDimension * 0.45f
                )
                drawCircle(
                    color = Color(0xFF34D399).copy(alpha = (0.45f * (1f - w1)).coerceIn(0f, 0.45f)),
                    radius = size.minDimension * (0.14f + 0.36f * w1),
                    center = center,
                    style = Stroke(width = 2.6.dp.toPx())
                )
                if (w2 > 0f) {
                    drawCircle(
                        color = CyanTactical.copy(alpha = (0.40f * (1f - w2)).coerceIn(0f, 0.40f)),
                        radius = size.minDimension * (0.14f + 0.30f * w2),
                        center = center,
                        style = Stroke(width = 2.0.dp.toPx())
                    )
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.22f),
                    modifier = Modifier
                        .size(88.dp)
                        .graphicsLayer {
                            scaleX = shieldScale.value
                            scaleY = shieldScale.value
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.EnhancedEncryption,
                            contentDescription = "Encrypted Chat",
                            tint = Color(0xFFD1FAE5),
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                // Animated typing/signal dots pill
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.alpha(textAlpha.value)
                ) {
                    repeat(3) { idx ->
                        val phase = ((dotsProgress.value * 3f) - idx).coerceIn(0f, 1f)
                        val bounce = sin(phase * PI).toFloat()
                        Box(
                            modifier = Modifier
                                .size((7f + bounce * 3f).dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == 1) CyanTactical else Color(0xFF6EE7B7)
                                )
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.alpha(textAlpha.value)
                ) {
                    Text(
                        text = "ENCRYPTED COMMS",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.8.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "AES-256-GCM • Friends Only",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFA7F3D0),
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "END-TO-END SECURED CHANNEL",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = Color(0xFF67E8F9),
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barProgress.value.coerceIn(0f, 1f))
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF34D399), CyanTactical, Color.White)
                                )
                            )
                    )
                }
            }
        }
    }
}
