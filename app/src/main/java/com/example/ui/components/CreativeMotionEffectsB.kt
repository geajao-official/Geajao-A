package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AquaMint
import com.example.ui.theme.IceMintBg
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SeafoamSoft
import com.example.ui.theme.TealAbyss
import com.example.ui.theme.TealLagoon
import com.example.ui.theme.TealOcean
import kotlin.math.roundToInt

// 06. PHOTO TRAIL (Mobile tap cycles through 10 cadet campus cards)
@Composable
fun PhotoTrailStage(reducedMotion: Boolean) {
    data class DroppedCard(val key: Long, val item: PhotoTrailItem, val xFrac: Float, val yFrac: Float, val angleDeg: Float)
    val stack = remember { mutableStateListOf<DroppedCard>() }
    var nextIndex by remember { mutableIntStateOf(0) }

    val density = LocalDensity.current
    val cardWidthDp = 118.dp
    val cardHeightDp = 132.dp
    val cardWidthPx = with(density) { cardWidthDp.toPx() }
    val cardHeightPx = with(density) { cardHeightDp.toPx() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF10240F), TealAbyss)))
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val item = PHOTO_TRAIL_DECK[nextIndex % PHOTO_TRAIL_DECK.size]
                    val angle = if (reducedMotion) 0f else ((nextIndex % 5) - 2) * 6.5f
                    stack.add(
                        DroppedCard(
                            key = System.nanoTime(),
                            item = item,
                            xFrac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0.15f, 0.85f),
                            yFrac = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0.2f, 0.8f),
                            angleDeg = angle
                        )
                    )
                    if (stack.size > 6) stack.removeAt(0)
                    nextIndex += 1
                    StartupSoundEngine.playInteraction(InteractionSoundKind.TAB)
                }
            }
            .testTag("fx_photo_trail_stage"),
        contentAlignment = Alignment.Center
    ) {
        val stageWidthPx = constraints.maxWidth.toFloat()
        val stageHeightPx = constraints.maxHeight.toFloat()
        if (stack.isEmpty()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AquaMint, modifier = Modifier.size(34.dp))
                Text("TAP ANYWHERE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = IceMintBg, letterSpacing = 2.sp)
                Text("Cycles through 10 cadet campus cards", style = MaterialTheme.typography.labelSmall, color = SeafoamSoft)
            }
        }
        stack.forEachIndexed { idx, card ->
            val fadeAlpha = ((idx + 1).toFloat() / stack.size.coerceAtLeast(1)).coerceIn(0.35f, 1f)
            val maxX = (stageWidthPx - cardWidthPx).coerceAtLeast(0f)
            val maxY = (stageHeightPx - cardHeightPx).coerceAtLeast(0f)
            val targetX = (card.xFrac * stageWidthPx - cardWidthPx / 2f).coerceIn(0f, maxX).roundToInt()
            val targetY = (card.yFrac * stageHeightPx - cardHeightPx / 2f).coerceIn(0f, maxY).roundToInt()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = IceMintBg,
                border = BorderStroke(2.dp, Color.White),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(x = targetX, y = targetY) }
                    .size(width = cardWidthDp, height = cardHeightDp)
                    .graphicsLayer {
                        rotationZ = card.angleDeg
                        alpha = fadeAlpha
                    }
            ) {
                Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Brush.linearGradient(listOf(card.item.colorA, card.item.colorB))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("#${card.item.id}", style = MaterialTheme.typography.titleLarge, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.ExtraBold, color = IceMintBg)
                    }
                    Column {
                        Text(card.item.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TealAbyss, maxLines = 1)
                        Text(card.item.caption, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = TealOcean, maxLines = 1)
                    }
                }
            }
        }
    }
}

// 07. SUNSET SCROLL
@Composable
fun SunsetScrollStage(reducedMotion: Boolean) {
    var scrollPos by remember { mutableFloatStateOf(if (reducedMotion) 0.55f else 0.12f) }
    val sky = interpolateSunsetSky(scrollPos)
    val stars = remember {
        List(28) { i -> Triple(((i * 37 + 11) % 100) / 100f, ((i * 53 + 7) % 62) / 100f, 1.2f + (i % 3) * 0.7f) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(sky.topColor, sky.bottomColor)))
                .testTag("fx_sunset_scroll_stage"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Twinkling stars fading in at night
                if (sky.starAlpha > 0.02f) {
                    stars.forEach { (sx, sy, sr) ->
                        drawCircle(color = IceMintBg.copy(alpha = sky.starAlpha * 0.9f), radius = sr.dp.toPx(), center = Offset(sx * w, sy * h))
                    }
                }
                // Sinking sun / rising moon orb
                drawCircle(
                    color = sky.sunColor,
                    radius = 28.dp.toPx(),
                    center = Offset(w * 0.5f, h * sky.sunYFrac)
                )
                // Distant silhouette hills
                val hill = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.78f)
                    lineTo(w * 0.28f, h * 0.66f)
                    lineTo(w * 0.60f, h * 0.80f)
                    lineTo(w * 0.84f, h * 0.68f)
                    lineTo(w, h * 0.76f)
                    lineTo(w, h)
                    close()
                }
                drawPath(path = hill, color = Color(0xFF10240F).copy(alpha = 0.86f))
            }
            Text(
                text = sky.headline,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (scrollPos > 0.48f) IceMintBg else TealAbyss,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Day", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily)
            Slider(
                value = scrollPos,
                onValueChange = { scrollPos = it },
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).testTag("fx_sunset_slider"),
                colors = SliderDefaults.colors(thumbColor = TealOcean, activeTrackColor = AquaMint)
            )
            Text("Night", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily)
        }
    }
}

// 08. FOLLOW TEXT (Big 3D letters + eyes on 'O' tracking taps/drags)
@Composable
fun FollowTextStage(reducedMotion: Boolean) {
    var touchPos by remember { mutableStateOf<Offset?>(null) }
    var stageSize by remember { mutableStateOf(Offset(320f, 260f)) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(TealAbyss, TealOcean)))
            .pointerInput(reducedMotion) {
                if (reducedMotion) return@pointerInput
                detectDragGestures { change, _ ->
                    change.consume()
                    stageSize = Offset(size.width.toFloat(), size.height.toFloat())
                    touchPos = change.position
                }
            }
            .pointerInput(reducedMotion) {
                if (reducedMotion) return@pointerInput
                detectTapGestures { pos ->
                    stageSize = Offset(size.width.toFloat(), size.height.toFloat())
                    touchPos = pos
                    StartupSoundEngine.playInteraction(InteractionSoundKind.CLICK)
                }
            }
            .testTag("fx_follow_text_stage"),
        contentAlignment = Alignment.Center
    ) {
        val tiltX = if (reducedMotion || touchPos == null) 0f else ((touchPos!!.x / stageSize.x.coerceAtLeast(1f)) - 0.5f) * 28f
        val tiltY = if (reducedMotion || touchPos == null) 0f else ((touchPos!!.y / stageSize.y.coerceAtLeast(1f)) - 0.5f) * -22f
        val pupilOff = computeEyePupilOffset(touchPos, Offset(stageSize.x * 0.72f, stageSize.y * 0.5f), 8f)

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer {
                    rotationY = tiltX
                    rotationX = tiltY
                    cameraDistance = 12f * density
                }
            ) {
                listOf("G", "E", "A", "J", "A").forEach { ch ->
                    Box {
                        Text(
                            text = ch,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Black,
                            color = TealAbyss,
                            modifier = Modifier.offset(x = 3.dp, y = 4.dp)
                        )
                        Text(
                            text = ch,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Black,
                            color = IceMintBg
                        )
                    }
                }
                // Letter 'O' with playful tracking eyes
                Surface(
                    shape = CircleShape,
                    color = AquaMint,
                    border = BorderStroke(3.dp, TealAbyss),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(48.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(2) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(pupilOff.x.roundToInt(), pupilOff.y.roundToInt()) }
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(TealAbyss)
                                )
                            }
                        }
                    }
                }
            }
            Text(
                if (reducedMotion) "Still 3D type" else "Tap or drag anywhere — the eyes follow you!",
                style = MaterialTheme.typography.labelSmall,
                color = SeafoamSoft
            )
        }
    }
}

// 09. BOOK FLIP (Page curl & 3D flip tied to scroll slider)
@Composable
fun BookFlipStage(reducedMotion: Boolean) {
    var turnProgress by remember { mutableFloatStateOf(0f) }
    val angle = computeBookFlipAngle(turnProgress)
    val showingBack = turnProgress > 0.5f

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(TealAbyss.copy(alpha = 0.25f))
                .testTag("fx_book_flip_stage"),
            contentAlignment = Alignment.Center
        ) {
            // Underneath Page 02
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = IceMintBg,
                border = BorderStroke(1.5.dp, TealLagoon),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .height(198.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("CHAPTER 02", style = MaterialTheme.typography.labelMedium, fontFamily = JetBrainsMonoFontFamily, color = TealLagoon)
                    Text("New Horizon", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = TealAbyss)
                    Text("Scroll back to turn the page right back.", style = MaterialTheme.typography.bodySmall, color = TealOcean, textAlign = TextAlign.Center)
                }
            }

            // Flipping top Page 01
            if (turnProgress < 0.99f) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (showingBack) SeafoamSoft else TealOcean,
                    border = BorderStroke(1.5.dp, AquaMint),
                    shadowElevation = (8f * (1f - kotlin.math.abs(turnProgress - 0.5f) * 2f)).dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .height(198.dp)
                        .graphicsLayer {
                            rotationY = if (reducedMotion) 0f else angle
                            cameraDistance = 14f * density
                            alpha = if (reducedMotion) (1f - turnProgress).coerceIn(0f, 1f) else if (showingBack) 0.22f else 1f
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("CHAPTER 01", style = MaterialTheme.typography.labelMedium, fontFamily = JetBrainsMonoFontFamily, color = AquaMint)
                        Text("Turn the Page", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = IceMintBg)
                        Text("Smooth shadow & curl flip", style = MaterialTheme.typography.bodySmall, color = SeafoamSoft)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("P1", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily)
            Slider(
                value = turnProgress,
                onValueChange = { turnProgress = it },
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).testTag("fx_book_slider"),
                colors = SliderDefaults.colors(thumbColor = TealOcean, activeTrackColor = TealLagoon)
            )
            Text("P2", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily)
        }
    }
}

// 10. LIQUID GLASS (Draggable refracting glass lens bubble + glass buttons)
@Composable
fun LiquidGlassStage(reducedMotion: Boolean) {
    var lensCenter by remember { mutableStateOf(Offset(0.5f, 0.48f)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(TealAbyss, TealOcean, TealLagoon)))
                .pointerInput(reducedMotion) {
                    if (reducedMotion) return@pointerInput
                    detectDragGestures { change, _ ->
                        change.consume()
                        lensCenter = Offset(
                            (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.14f, 0.86f),
                            (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0.20f, 0.80f)
                        )
                    }
                }
                .testTag("fx_liquid_glass_stage"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("LIQUID", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = IceMintBg, letterSpacing = 4.sp)
                Text("GLASS LENS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SeafoamSoft, letterSpacing = 3.sp)
            }
            // Glass refraction bubble with specular highlight rim
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = lensCenter.x * size.width
                val cy = lensCenter.y * size.height
                val r = 46.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f), AquaMint.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(cx - r * 0.25f, cy - r * 0.28f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.82f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawArc(
                    color = IceMintBg.copy(alpha = 0.90f),
                    startAngle = 205f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.78f, cy - r * 0.78f),
                    size = androidx.compose.ui.geometry.Size(r * 1.56f, r * 1.56f),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiquidGlassPillButton(
                text = "Glass Light",
                icon = Icons.Default.AutoAwesome,
                onClick = {},
                darkGlass = false,
                modifier = Modifier.weight(1f)
            )
            LiquidGlassPillButton(
                text = "Glass Deep",
                icon = Icons.Default.AutoAwesome,
                onClick = {},
                darkGlass = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
