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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AquaMint
import com.example.ui.theme.IceMintBg
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SeafoamSoft
import com.example.ui.theme.TealAbyss
import com.example.ui.theme.TealLagoon
import com.example.ui.theme.TealOcean
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 01. GLASS SHATTER
@Composable
fun GlassShatterStage(reducedMotion: Boolean) {
    val scope = rememberCoroutineScope()
    val shards = remember { generateGlassShards() }
    val progress = remember { Animatable(0f) }
    var shattered by remember { mutableStateOf(false) }

    fun triggerShatter() {
        if (reducedMotion) {
            shattered = !shattered
            StartupSoundEngine.playInteraction(InteractionSoundKind.CLICK)
            return
        }
        scope.launch {
            if (!shattered) {
                shattered = true
                StartupSoundEngine.playMusicalNote(1046.5, 0.22)
                progress.snapTo(0f)
                progress.animateTo(1f, tween(durationMillis = 1250, easing = FastOutSlowInEasing))
            } else {
                shattered = false
                progress.snapTo(0f)
                StartupSoundEngine.playInteraction(InteractionSoundKind.TOGGLE_ON)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF10240F), TealAbyss, TealOcean)))
                .clickable { triggerShatter() }
                .testTag("fx_glass_shatter_stage"),
            contentAlignment = Alignment.Center
        ) {
            // Revealed section underneath
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AquaMint, modifier = Modifier.size(36.dp))
                Text("BROKEN OPEN", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = IceMintBg, letterSpacing = 2.sp)
                Text(
                    "Sharp uneven shards clear the way for what comes next.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SeafoamSoft,
                    textAlign = TextAlign.Center
                )
            }

            // Glass hero pane that shatters into shards
            val p = if (reducedMotion) (if (shattered) 1f else 0f) else progress.value
            if (p < 0.99f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    shards.forEach { shard ->
                        val tf = computeShardTransform(shard, p)
                        val cx = (shard.centerXFrac + tf.dxFrac) * w
                        val cy = (shard.centerYFrac + tf.dyFrac) * h
                        val path = Path().apply {
                            shard.points.forEachIndexed { i, (px, py) ->
                                val x = (px + tf.dxFrac) * w
                                val y = (py + tf.dyFrac) * h
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            close()
                        }
                        rotate(degrees = tf.rotationDeg, pivot = Offset(cx, cy)) {
                            drawPath(path = path, color = shard.tint.copy(alpha = tf.alpha * 0.92f))
                            drawPath(path = path, color = IceMintBg.copy(alpha = tf.alpha * 0.65f), style = Stroke(width = 1.6.dp.toPx()))
                        }
                    }
                }
                if (p < 0.06f) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TAP TO SHATTER", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = IceMintBg, letterSpacing = 2.sp)
                        Text("Under 1.5s glass burst", style = MaterialTheme.typography.labelSmall, color = SeafoamSoft)
                    }
                }
            }
        }
        LiquidGlassPillButton(
            text = if (shattered) "Rebuild Glass" else "Shatter Hero",
            icon = Icons.Default.Refresh,
            onClick = { triggerShatter() },
            darkGlass = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// 02. SILK PAGE
@Composable
fun SilkPageStage(reducedMotion: Boolean) {
    val transition = rememberInfiniteTransition(label = "silk_drift")
    val autoPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "silk_phase"
    )
    var touchX by remember { mutableFloatStateOf(0.5f) }
    var pull by remember { mutableFloatStateOf(0f) }
    val phase = if (reducedMotion) 0.6f else autoPhase

    LaunchedEffect(pull) {
        if (pull > 0.01f && !reducedMotion) {
            delay(80L)
            pull = (pull * 0.88f).let { if (it < 0.04f) 0f else it }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(TealAbyss, TealOcean)))
            .pointerInput(reducedMotion) {
                if (reducedMotion) return@pointerInput
                detectDragGestures(
                    onDrag = { change, _ ->
                        change.consume()
                        touchX = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        pull = 1f
                    }
                )
            }
            .testTag("fx_silk_page_stage"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val ribbons = 10
            val colors = listOf(TealAbyss, TealOcean, TealLagoon, AquaMint, SeafoamSoft, IceMintBg)
            for (r in 0 until ribbons) {
                val baseY = h * (0.14f + r * 0.085f)
                val path = Path()
                val steps = 30
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = w * t
                    val disp = silkWaveY(t, phase + r * 0.45f, touchX, pull)
                    val y = baseY + disp * (h * 0.065f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.lineTo(w, h)
                path.lineTo(0f, h)
                path.close()
                drawPath(
                    path = path,
                    color = colors[r % colors.size].copy(alpha = 0.28f + (r * 0.04f))
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
            Text("SILK FABRIC", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = IceMintBg, letterSpacing = 2.5.sp)
            Text(
                if (reducedMotion) "Still preview (Reduce Motion)" else "Drag to fold • drifts on its own",
                style = MaterialTheme.typography.labelSmall,
                color = SeafoamSoft
            )
        }
    }
}

// 03. FLASHLIGHT MODE
@Composable
fun FlashlightStage(reducedMotion: Boolean) {
    val transition = rememberInfiniteTransition(label = "flashlight_sweep")
    val autoX by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flashlight_x"
    )
    var userSpot by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF001C1C))
            .pointerInput(reducedMotion) {
                detectDragGestures(
                    onDragEnd = { userSpot = null },
                    onDrag = { change, _ ->
                        change.consume()
                        userSpot = Offset(
                            (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                            (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        )
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    userSpot = Offset(
                        (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                        (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    )
                }
            }
            .testTag("fx_flashlight_stage"),
        contentAlignment = Alignment.Center
    ) {
        // Hidden bright teal room underneath
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Text("SECRET CADET HALL", style = MaterialTheme.typography.labelMedium, fontFamily = JetBrainsMonoFontFamily, color = AquaMint, letterSpacing = 1.5.sp)
            Text("DISCOVER THE HIDDEN", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = IceMintBg, textAlign = TextAlign.Center)
            Text("Drag your finger or tap to shine the beam.", style = MaterialTheme.typography.bodySmall, color = SeafoamSoft, textAlign = TextAlign.Center)
        }

        // Fast native radial mask beam overlay (zero offscreen saveLayer!)
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = if (userSpot != null) {
                    Offset(userSpot!!.x * size.width, userSpot!!.y * size.height)
                } else {
                    Offset(autoX * size.width, size.height * 0.5f)
                }
                val radius = size.minDimension * 0.52f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF001A1A).copy(alpha = 0.65f),
                            Color(0xFF001111).copy(alpha = 0.96f)
                        ),
                        center = center,
                        radius = radius
                    )
                )
                drawCircle(
                    color = AquaMint.copy(alpha = 0.35f),
                    radius = radius * 0.58f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
    }
}

// 04. POUR SCROLL
@Composable
fun PourScrollStage(reducedMotion: Boolean) {
    var fillLevel by remember { mutableFloatStateOf(0.58f) }
    val transition = rememberInfiniteTransition(label = "pour_wave")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "pour_phase"
    )
    val effectivePhase = if (reducedMotion) 0f else wavePhase

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(IceMintBg)
                .testTag("fx_pour_scroll_stage"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val surfaceY = h * (1f - fillLevel.coerceIn(0.05f, 0.96f))

                // Pouring stream from the top
                if (fillLevel > 0.06f && fillLevel < 0.95f) {
                    drawRect(
                        color = TealLagoon.copy(alpha = 0.65f),
                        topLeft = Offset(w * 0.46f, 0f),
                        size = Size(w * 0.08f, surfaceY + 8f)
                    )
                }

                // Liquid body with wavy surface
                val liquidPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, surfaceY)
                    val steps = 28
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val y = surfaceY + sin(t * PI * 3.0 + effectivePhase).toFloat() * (if (reducedMotion) 0f else 10.dp.toPx())
                        lineTo(w * t, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = liquidPath,
                    brush = Brush.verticalGradient(listOf(AquaMint, TealLagoon, TealOcean, TealAbyss), startY = surfaceY, endY = h)
                )

                // Floating translucent ice cubes
                listOf(0.24f to -12f, 0.56f to 9f, 0.78f to -7f).forEachIndexed { idx, (fx, tilt) ->
                    val bob = if (reducedMotion) 0f else sin(effectivePhase + idx * 1.4f) * 5.dp.toPx()
                    val cx = w * fx
                    val cy = surfaceY + 8.dp.toPx() + bob
                    rotate(degrees = tilt + (if (reducedMotion) 0f else sin(effectivePhase + idx) * 5f), pivot = Offset(cx, cy)) {
                        drawRoundRect(
                            color = IceMintBg.copy(alpha = 0.72f),
                            topLeft = Offset(cx - 14.dp.toPx(), cy - 11.dp.toPx()),
                            size = Size(28.dp.toPx(), 22.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
            }
            Text(
                text = "PURE REFRESH",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                color = if (fillLevel > 0.52f) IceMintBg else TealAbyss
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Pour", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily)
            Slider(
                value = fillLevel,
                onValueChange = { fillLevel = it },
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).testTag("fx_pour_slider"),
                colors = SliderDefaults.colors(thumbColor = TealOcean, activeTrackColor = TealLagoon)
            )
            Text("${(fillLevel * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily)
        }
    }
}

// 05. POND RIPPLE
@Composable
fun PondRippleStage(reducedMotion: Boolean) {
    data class Ripple(val id: Long, val xFrac: Float, val yFrac: Float, val createdMs: Long)
    val ripples = remember { mutableStateListOf<Ripple>() }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val hasRipples = ripples.isNotEmpty()
    LaunchedEffect(reducedMotion, hasRipples) {
        if (reducedMotion || !hasRipples) return@LaunchedEffect
        while (ripples.isNotEmpty()) {
            val tick = System.currentTimeMillis()
            nowMs = tick
            ripples.removeAll { tick - it.createdMs > 1800L }
            if (ripples.isNotEmpty()) delay(32L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.radialGradient(listOf(TealLagoon, TealOcean, TealAbyss)))
            .pointerInput(reducedMotion) {
                detectTapGestures { pos ->
                    StartupSoundEngine.playMusicalNote(659.25, 0.14)
                    if (!reducedMotion) {
                        val tapMs = System.currentTimeMillis()
                        nowMs = tapMs
                        ripples.add(
                            Ripple(
                                id = System.nanoTime(),
                                xFrac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                yFrac = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                                createdMs = tapMs
                            )
                        )
                    }
                }
            }
            .testTag("fx_pond_ripple_stage"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            ripples.forEach { r ->
                val age = ((nowMs - r.createdMs) / 1600f).coerceIn(0f, 1f)
                val center = Offset(r.xFrac * size.width, r.yFrac * size.height)
                for (ring in 0..2) {
                    val lag = (age - ring * 0.16f).coerceIn(0f, 1f)
                    if (lag > 0f) {
                        drawCircle(
                            color = SeafoamSoft.copy(alpha = (1f - lag) * 0.72f),
                            radius = lag * size.minDimension * 0.62f,
                            center = center,
                            style = Stroke(width = (3.dp.toPx() * (1f - lag * 0.5f)))
                        )
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TAP THE WATER", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = IceMintBg, letterSpacing = 2.sp)
            Text(
                if (reducedMotion) "Still mode enabled" else "Concentric aqua ripples fade smoothly",
                style = MaterialTheme.typography.labelSmall,
                color = SeafoamSoft
            )
        }
    }
}
