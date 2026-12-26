package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.weather.RegionalWeather
import com.example.data.weather.WeatherCondition
import com.example.data.weather.WeatherPreferences
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

fun weatherConditionIcon(condition: WeatherCondition): ImageVector = when (condition) {
    WeatherCondition.RAIN -> Icons.Default.WaterDrop
    WeatherCondition.SUNNY_WARM -> Icons.Default.WbSunny
    WeatherCondition.HAZY -> Icons.Default.Cloud
    WeatherCondition.COLD -> Icons.Default.AcUnit
    WeatherCondition.CLEAR_CALM -> Icons.Default.Grain
}

fun weatherConditionAccent(condition: WeatherCondition, isDark: Boolean): Color = when (condition) {
    WeatherCondition.RAIN -> if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
    WeatherCondition.SUNNY_WARM -> if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706)
    WeatherCondition.HAZY -> if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
    WeatherCondition.COLD -> if (isDark) Color(0xFF67E8F9) else Color(0xFF0284C7)
    WeatherCondition.CLEAR_CALM -> if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
}

private data class ParticleSeed(
    val xFrac: Float,
    val yFrac: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float,
    val swayPhase: Float
)

/**
 * Lightweight animated atmospheric overlay drawn behind/over content without intercepting touches.
 */
@Composable
fun WeatherEffectsOverlay(
    condition: WeatherCondition,
    isDark: Boolean,
    enabled: Boolean,
    isForegroundLayer: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    if (isForegroundLayer && condition != WeatherCondition.RAIN && condition != WeatherCondition.COLD) return

    val reducedMotion = rememberPrefersReducedMotion()
    val effectIntensity by WeatherPreferences.effectIntensity.collectAsStateWithLifecycle()
    val overlayAlpha = effectIntensity.coerceIn(0.3f, 1.0f)

    // Static lightweight tint when reduced motion is enabled or calm clear sky is active
    if (reducedMotion || condition == WeatherCondition.CLEAR_CALM) {
        if (isForegroundLayer) return
        val tintColor = when (condition) {
            WeatherCondition.RAIN -> if (isDark) Color(0xFF0A2239) else Color(0xFF60A5FA)
            WeatherCondition.SUNNY_WARM -> Color(0xFFFDE047)
            WeatherCondition.HAZY -> if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
            WeatherCondition.COLD -> if (isDark) Color(0xFF0E7490) else Color(0xFFBAE6FD)
            WeatherCondition.CLEAR_CALM -> if (isDark) Color(0xFF1E3A8A) else Color(0xFFDBEAFE)
        }
        val staticAlpha = (if (isDark) 0.22f else 0.16f) * overlayAlpha
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(tintColor.copy(alpha = staticAlpha), Color.Transparent),
                    endY = size.height * 0.55f
                )
            )
        }
        return
    }

    val particles = remember(condition, isForegroundLayer) {
        val rng = Random(condition.ordinal * 7919 + if (isForegroundLayer) 1337 else 42)
        val count = when (condition) {
            WeatherCondition.RAIN -> if (isForegroundLayer) 14 else 28
            WeatherCondition.COLD -> if (isForegroundLayer) 6 else 18
            WeatherCondition.SUNNY_WARM -> 10
            WeatherCondition.HAZY -> 6
            WeatherCondition.CLEAR_CALM -> 0
        }
        List(count) {
            ParticleSeed(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                speed = 0.65f + rng.nextFloat() * 0.9f,
                size = rng.nextFloat(),
                alpha = 0.30f + rng.nextFloat() * 0.55f,
                swayPhase = rng.nextFloat() * 6.28f
            )
        }
    }

    val glassDroplets = remember(isForegroundLayer) {
        if (!isForegroundLayer) emptyList()
        else {
            val rng = Random(90210)
            List(6) {
                ParticleSeed(
                    xFrac = 0.04f + rng.nextFloat() * 0.92f,
                    yFrac = rng.nextFloat(),
                    speed = 0.06f + rng.nextFloat() * 0.14f,
                    size = rng.nextFloat(),
                    alpha = 0.40f + rng.nextFloat() * 0.40f,
                    swayPhase = rng.nextFloat() * 6.28f
                )
            }
        }
    }

    val rippleSeeds = remember {
        val rng = Random(4242)
        List(4) {
            ParticleSeed(
                xFrac = 0.06f + rng.nextFloat() * 0.88f,
                yFrac = rng.nextFloat(),
                speed = 0.7f + rng.nextFloat() * 0.8f,
                size = rng.nextFloat(),
                alpha = 0.45f + rng.nextFloat() * 0.4f,
                swayPhase = rng.nextFloat()
            )
        }
    }

    val reusablePath = remember { Path() }
    val transition = rememberInfiniteTransition(label = "weather_anim_$isForegroundLayer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (condition) {
                    WeatherCondition.RAIN -> 2800
                    WeatherCondition.COLD -> 10000
                    WeatherCondition.SUNNY_WARM -> 12000
                    WeatherCondition.HAZY -> 16000
                    WeatherCondition.CLEAR_CALM -> 12000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "weather_progress_$isForegroundLayer"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (condition) {
            WeatherCondition.RAIN -> {
                val poolHeight = (h * 0.085f).coerceIn(58f, 120f)
                val poolTopY = h - poolHeight

                if (!isForegroundLayer) {
                    // Stormy overcast sky tint at top
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                (if (isDark) Color(0xFF0A2239) else Color(0xFF60A5FA))
                                    .copy(alpha = if (isDark) 0.42f else 0.24f),
                                (if (isDark) Color(0xFF0C2D48) else Color(0xFF93C5FD))
                                    .copy(alpha = if (isDark) 0.16f else 0.08f),
                                Color.Transparent
                            ),
                            endY = h * 0.65f
                        )
                    )

                    // Dense background rain sheets
                    val bgDropColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
                    particles.forEach { p ->
                        val cycle = (p.yFrac + progress * p.speed * 2f) % 1f
                        val x = ((p.xFrac - cycle * 0.12f) % 1f + 1f) % 1f * w
                        val y = cycle * (h + 50f) - 25f
                        val len = 24f + p.size * 30f
                        drawLine(
                            color = bgDropColor.copy(alpha = p.alpha * (if (isDark) 0.36f else 0.24f)),
                            start = Offset(x, y),
                            end = Offset(x - len * 0.18f, y + len),
                            strokeWidth = 1.6f + p.size * 1.2f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Bottom rainwater pool surface (gentle undulating water line)
                    reusablePath.reset()
                    reusablePath.moveTo(0f, h)
                    reusablePath.lineTo(0f, poolTopY)
                    val waveSteps = 10
                    for (i in 0..waveSteps) {
                        val x = w * (i.toFloat() / waveSteps)
                        val wave = sin(progress * 6.28318f * 2f + i * 0.85f) * 5f
                        reusablePath.lineTo(x, poolTopY + wave)
                    }
                    reusablePath.lineTo(w, h)
                    reusablePath.close()
                    drawPath(
                        path = reusablePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                (if (isDark) Color(0xFF38BDF8) else Color(0xFF3B82F6))
                                    .copy(alpha = if (isDark) 0.26f else 0.22f),
                                (if (isDark) Color(0xFF0284C7) else Color(0xFF1D4ED8))
                                    .copy(alpha = if (isDark) 0.42f else 0.32f)
                            ),
                            startY = poolTopY - 8f,
                            endY = h
                        )
                    )
                } else {
                    // Foreground crisp raindrops falling over cards & screen
                    val fgDropColor = if (isDark) Color(0xFFE0F2FE) else Color(0xFF2563EB)
                    particles.forEach { p ->
                        val cycle = (p.yFrac + progress * p.speed * 2.2f) % 1f
                        val x = ((p.xFrac - cycle * 0.14f) % 1f + 1f) % 1f * w
                        val y = cycle * (poolTopY + 20f) - 20f
                        val len = 28f + p.size * 34f
                        drawLine(
                            color = fgDropColor.copy(alpha = p.alpha * (if (isDark) 0.34f else 0.26f)),
                            start = Offset(x, y),
                            end = Offset(x - len * 0.20f, y + len),
                            strokeWidth = 2.0f + p.size * 1.4f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Rainwater droplets clinging & sliding down the screen glass
                    val dropletFill = if (isDark) Color(0xFFBAE6FD) else Color(0xFF60A5FA)
                    val highlightColor = Color.White
                    glassDroplets.forEach { d ->
                        val yCycle = (d.yFrac + progress * d.speed * 2f) % 1f
                        val wobble = sin(progress * 6.28318f + d.swayPhase) * 4f
                        val dx = (d.xFrac * w + wobble).coerceIn(12f, w - 12f)
                        val dy = yCycle * (poolTopY - 12f)
                        val r = 4.2f + d.size * 5.2f

                        // Thin wet water trail behind trickling droplet (solid tint avoids per-frame Brush alloc)
                        val trailLen = 28f + d.size * 50f
                        drawLine(
                            color = dropletFill.copy(alpha = d.alpha * 0.16f),
                            start = Offset(dx, (dy - trailLen).coerceAtLeast(0f)),
                            end = Offset(dx, dy),
                            strokeWidth = r * 0.55f,
                            cap = StrokeCap.Round
                        )

                        // Translucent water droplet body
                        drawOval(
                            color = dropletFill.copy(alpha = d.alpha * (if (isDark) 0.34f else 0.30f)),
                            topLeft = Offset(dx - r * 0.85f, dy - r * 1.15f),
                            size = Size(r * 1.7f, r * 2.2f)
                        )
                        // Outer water meniscus rim
                        drawOval(
                            color = (if (isDark) Color(0xFFE0F2FE) else Color(0xFF1D4ED8))
                                .copy(alpha = d.alpha * 0.36f),
                            topLeft = Offset(dx - r * 0.85f, dy - r * 1.15f),
                            size = Size(r * 1.7f, r * 2.2f),
                            style = Stroke(width = 1.2f)
                        )
                        // Bright specular light glint
                        drawCircle(
                            color = highlightColor.copy(alpha = d.alpha * 0.72f),
                            radius = r * 0.28f,
                            center = Offset(dx - r * 0.28f, dy - r * 0.38f)
                        )
                    }

                    // Bottom rainwater surface sheen + expanding splash ripples
                    val waterRippleColor = if (isDark) Color(0xFFE0F2FE) else Color(0xFFFFFFFF)
                    reusablePath.reset()
                    val waveSteps = 10
                    for (i in 0..waveSteps) {
                        val x = w * (i.toFloat() / waveSteps)
                        val wave = sin(progress * 6.28318f * 2f + i * 0.85f) * 5f
                        if (i == 0) reusablePath.moveTo(x, poolTopY + wave) else reusablePath.lineTo(x, poolTopY + wave)
                    }
                    drawPath(
                        path = reusablePath,
                        color = (if (isDark) Color(0xFF7DD3FC) else Color(0xFF93C5FD)).copy(alpha = 0.45f),
                        style = Stroke(width = 2.2f)
                    )

                    rippleSeeds.forEach { rp ->
                        val rCycle = (rp.swayPhase + progress * rp.speed * 2f) % 1f
                        val cx = rp.xFrac * w
                        val cy = poolTopY + 12f + rp.yFrac * (poolHeight - 24f).coerceAtLeast(16f)
                        val rx = 8f + rCycle * (36f + rp.size * 26f)
                        val ry = rx * 0.26f
                        val rAlpha = (1f - rCycle) * rp.alpha * (if (isDark) 0.55f else 0.60f)

                        drawOval(
                            color = waterRippleColor.copy(alpha = rAlpha),
                            topLeft = Offset(cx - rx, cy - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = 1.8f)
                        )
                        // Small splash droplets jumping up right after impact
                        if (rCycle < 0.35f) {
                            val jump = sin((rCycle / 0.35f) * Math.PI).toFloat() * (14f + rp.size * 12f)
                            val spread = (rCycle / 0.35f) * 14f
                            val sAlpha = (1f - rCycle / 0.35f) * 0.65f
                            drawCircle(
                                color = waterRippleColor.copy(alpha = sAlpha),
                                radius = 2.6f,
                                center = Offset(cx - spread, cy - jump)
                            )
                            drawCircle(
                                color = waterRippleColor.copy(alpha = sAlpha),
                                radius = 2.4f,
                                center = Offset(cx + spread * 0.9f, cy - jump * 0.85f)
                            )
                        }
                    }
                }
            }

            WeatherCondition.SUNNY_WARM -> {
                val sunCenter = Offset(w * 0.90f, h * 0.06f)
                // Radiant warm golden sun glow in top-right corner
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFDE047).copy(alpha = if (isDark) 0.22f else 0.30f),
                            Color(0xFFFDBA74).copy(alpha = if (isDark) 0.10f else 0.15f),
                            Color.Transparent
                        ),
                        center = sunCenter,
                        radius = w * 0.85f
                    ),
                    center = sunCenter,
                    radius = w * 0.85f
                )
                // Gentle breathing sun rays
                val rayPulse = 0.07f + 0.03f * sin(progress * 6.28318f)
                for (i in 0 until 6) {
                    val angle = Math.toRadians((105 + i * 16).toDouble() + sin((progress * 6.28318f + i).toDouble()) * 3.0)
                    val endX = sunCenter.x + (cos(angle) * w * 0.72f).toFloat()
                    val endY = sunCenter.y + (sin(angle) * h * 0.45f).toFloat()
                    drawLine(
                        color = Color(0xFFF59E0B).copy(alpha = if (isDark) rayPulse * 0.7f else rayPulse),
                        start = sunCenter,
                        end = Offset(endX, endY),
                        strokeWidth = 22f,
                        cap = StrokeCap.Round
                    )
                }
                // Warm floating sunlit dust motes
                val moteColor = if (isDark) Color(0xFFFDE68A) else Color(0xFFF59E0B)
                particles.forEach { p ->
                    val y = ((p.yFrac - progress * p.speed * 0.25f) % 1f + 1f) % 1f * h
                    val x = (p.xFrac * w + sin(progress * 6.28318f + p.swayPhase) * 20f).coerceIn(0f, w)
                    drawCircle(
                        color = moteColor.copy(alpha = p.alpha * (if (isDark) 0.22f else 0.18f)),
                        radius = 3f + p.size * 5f,
                        center = Offset(x, y)
                    )
                }
            }

            WeatherCondition.HAZY -> {
                // Soft overall mist veil
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            (if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)).copy(alpha = if (isDark) 0.24f else 0.26f),
                            (if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)).copy(alpha = if (isDark) 0.10f else 0.14f),
                            (if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)).copy(alpha = if (isDark) 0.18f else 0.22f)
                        )
                    )
                )
                // Drifting layered fog clouds
                val mistColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFFFFFFFF)
                particles.forEachIndexed { idx, p ->
                    val drift = sin(progress * 6.28318f + p.swayPhase) * (w * 0.16f)
                    val cx = p.xFrac * w + drift
                    val cy = (idx / particles.size.toFloat()) * h * 0.85f + h * 0.08f
                    val radius = w * (0.28f + p.size * 0.26f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                mistColor.copy(alpha = if (isDark) 0.08f else 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = radius
                        ),
                        center = Offset(cx, cy),
                        radius = radius
                    )
                }
            }

            WeatherCondition.COLD -> {
                // Crisp frosty glacial top vignette
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            (if (isDark) Color(0xFF0E7490) else Color(0xFFBAE6FD)).copy(alpha = if (isDark) 0.26f else 0.28f),
                            Color.Transparent,
                            (if (isDark) Color(0xFF155E75) else Color(0xFFE0F2FE)).copy(alpha = if (isDark) 0.14f else 0.20f)
                        )
                    )
                )
                // Falling softly swaying snowflakes & frost crystals
                val flakeColor = if (isDark) Color(0xFFE0F2FE) else Color(0xFF38BDF8)
                particles.forEach { p ->
                    val y = (p.yFrac + progress * p.speed) % 1f * (h + 24f) - 12f
                    val x = (p.xFrac * w + sin(progress * 6.28318f * 1.5f + p.swayPhase) * 26f + w) % w
                    val r = 2.5f + p.size * 4.2f
                    drawCircle(
                        color = flakeColor.copy(alpha = p.alpha * (if (isDark) 0.50f else 0.40f)),
                        radius = r,
                        center = Offset(x, y)
                    )
                    if (p.size > 0.55f) {
                        val arm = r * 1.45f
                        val c = Color.White.copy(alpha = p.alpha * (if (isDark) 0.45f else 0.55f))
                        drawLine(c, Offset(x - arm, y), Offset(x + arm, y), strokeWidth = 1.1f)
                        drawLine(c, Offset(x, y - arm), Offset(x, y + arm), strokeWidth = 1.1f)
                    }
                }
            }

            WeatherCondition.CLEAR_CALM -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            (if (isDark) Color(0xFF1E3A8A) else Color(0xFFDBEAFE)).copy(alpha = if (isDark) 0.18f else 0.16f),
                            Color.Transparent
                        ),
                        endY = h * 0.4f
                    )
                )
            }
        }
    }
}

/**
 * Compact live regional weather pill shown on the Feed screen.
 */
@Composable
fun FeedWeatherPill(
    weather: RegionalWeather?,
    activeCondition: WeatherCondition,
    isManualOverride: Boolean,
    isEffectsEnabled: Boolean,
    isLoading: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = weatherConditionAccent(activeCondition, isDark)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("feed_weather_pill"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.85f else 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Box(
                        modifier = Modifier.padding(7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = accent
                            )
                        } else {
                            Icon(
                                imageVector = weatherConditionIcon(activeCondition),
                                contentDescription = activeCondition.displayLabel,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (weather != null) {
                                "${weather.temperatureC.roundToInt()}°C • ${weather.regionName}"
                            } else {
                                "Local Weather"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isManualOverride) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "Custom",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append(activeCondition.displayLabel)
                            if (weather != null && !isManualOverride) {
                                append(" • Humidity ${weather.humidityPct}%")
                            }
                            if (!isEffectsEnabled) append(" • Effects Off")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = accent.copy(alpha = 0.12f)
            ) {
                Text(
                    text = if (isEffectsEnabled) "Live Sky" else "Off",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherEffectControlDialog(
    weather: RegionalWeather?,
    activeCondition: WeatherCondition,
    overrideCondition: WeatherCondition?,
    isEffectsEnabled: Boolean,
    isLoading: Boolean,
    isDark: Boolean,
    onToggleEffects: (Boolean) -> Unit,
    onSelectOverride: (WeatherCondition?) -> Unit,
    onRefreshLiveWeather: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = weatherConditionAccent(activeCondition, isDark)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = weatherConditionIcon(activeCondition),
                contentDescription = activeCondition.displayLabel,
                tint = accent
            )
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = weather?.regionName?.let { "$it Weather" } ?: "Regional Weather",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onRefreshLiveWeather,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("weather_dialog_refresh_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Weather"
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (weather != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${weather.temperatureC.roundToInt()}°C",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = "Feels like ${weather.apparentTempC.roundToInt()}°C • ${weather.condition.displayLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Humidity ${weather.humidityPct}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Wind ${weather.windKmh.roundToInt()} km/h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Weather Theme & Effects",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Adapt colors and live sky animations",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SquashToggleSwitch(
                        checked = isEffectsEnabled,
                        onCheckedChange = onToggleEffects,
                        modifier = Modifier.testTag("weather_effects_toggle_switch")
                    )
                }

                if (isEffectsEnabled) {
                    val dialogContext = LocalContext.current
                    val intensity by WeatherPreferences.effectIntensity.collectAsStateWithLifecycle()
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Rain & Effect Intensity",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        VelocityTiltSlider(
                            value = intensity,
                            onValueChange = { WeatherPreferences.setEffectIntensity(dialogContext, it) },
                            valueRange = 0.3f..1.5f,
                            labelFormatter = { "${(it * 100).roundToInt()}%" }
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Sky Effect Mode",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = overrideCondition == null,
                        onClick = { onSelectOverride(null) },
                        label = { Text("Auto (Live)") },
                        modifier = Modifier.testTag("weather_mode_auto")
                    )
                    listOf(
                        WeatherCondition.RAIN,
                        WeatherCondition.SUNNY_WARM,
                        WeatherCondition.HAZY,
                        WeatherCondition.COLD
                    ).forEach { mode ->
                        FilterChip(
                            selected = overrideCondition == mode,
                            onClick = { onSelectOverride(mode) },
                            leadingIcon = {
                                Icon(
                                    imageVector = weatherConditionIcon(mode),
                                    contentDescription = mode.displayLabel,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(mode.shortLabel) },
                            modifier = Modifier.testTag("weather_mode_${mode.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.width(1.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
