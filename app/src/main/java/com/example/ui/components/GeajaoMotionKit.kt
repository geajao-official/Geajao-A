package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.CrimsonHonor
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GeajaoBluePrimary
import com.example.ui.theme.GeajaoSkyAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// 01. TOGGLE SWITCH (SNOW GLOBE PIXEL DIORAMA)
// Delegates every toggle in the app to SnowGlobeToggleSwitch: a clear glass
// marble rolls across a pixel-art cottage through Golden Hour (ON) and Dawn (OFF).
// ---------------------------------------------------------------------------
@Composable
fun SquashToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") activeColor: Color = MaterialTheme.colorScheme.primary,
    @Suppress("UNUSED_PARAMETER") inactiveColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    @Suppress("UNUSED_PARAMETER") thumbColor: Color = Color.White,
    playSound: Boolean = true
) {
    SnowGlobeToggleSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        playSound = playSound
    )
}

// ---------------------------------------------------------------------------
// 02. HOLD TO CONFIRM
// Destructive "Hold to delete" button with smooth left-to-right progress fill
// while pressed; releasing before 100% drains smoothly back to 0%.
// ---------------------------------------------------------------------------
@Composable
fun HoldToConfirmDeleteButton(
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Hold to delete",
    holdDurationMs: Int = 1150,
    containerColor: Color = CrimsonHonor.copy(alpha = 0.14f),
    fillColor: Color = CrimsonHonor,
    contentColor: Color = CrimsonHonor
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val progress = remember { Animatable(0f) }
    var isPressing by remember { mutableStateOf(false) }
    var confirmed by remember { mutableStateOf(false) }

    val pct = (progress.value * 100).roundToInt()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, fillColor.copy(alpha = 0.55f)),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .pointerInput(holdDurationMs, confirmed) {
                detectTapGestures(
                    onPress = {
                        if (confirmed) return@detectTapGestures
                        isPressing = true
                        val fillJob = scope.launch {
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = ((1f - progress.value) * holdDurationMs).roundToInt().coerceAtLeast(120),
                                    easing = LinearEasing
                                )
                            )
                            if (progress.value >= 0.99f) {
                                confirmed = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                StartupSoundEngine.playInteraction(InteractionSoundKind.CONFIRM)
                                onConfirmed()
                                delay(260L)
                                confirmed = false
                                progress.snapTo(0f)
                            }
                        }
                        tryAwaitRelease()
                        isPressing = false
                        if (!confirmed && progress.value < 0.99f) {
                            fillJob.cancel()
                            scope.launch {
                                progress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                )
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Smooth left-to-right progress fill
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                    .background(fillColor)
            )
            val effectiveContent = if (progress.value > 0.45f) Color.White else contentColor
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (confirmed) Icons.Default.Check else Icons.Default.Delete,
                    contentDescription = label,
                    tint = effectiveContent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        confirmed -> "Deleted"
                        isPressing -> "Keep holding • $pct%"
                        else -> label
                    },
                    color = effectiveContent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 03. MAGNETIC BUTTON
// Primary CTA button that subtly leans toward hover/touch pointer while the
// inner text/icon label translates further for tactile 2-layer parallax.
// ---------------------------------------------------------------------------
@Composable
fun MagneticCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    leadingContent: (@Composable () -> Unit)? = null
) {
    var targetX by remember { mutableFloatStateOf(0f) }
    var targetY by remember { mutableFloatStateOf(0f) }
    var isPressed by remember { mutableStateOf(false) }

    val bodyX by animateFloatAsState(
        targetValue = targetX * 0.14f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "magnetic_body_x"
    )
    val bodyY by animateFloatAsState(
        targetValue = targetY * 0.14f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "magnetic_body_y"
    )
    val labelX by animateFloatAsState(
        targetValue = targetX * 0.28f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMediumLow),
        label = "magnetic_label_x"
    )
    val labelY by animateFloatAsState(
        targetValue = targetY * 0.28f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMediumLow),
        label = "magnetic_label_y"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "magnetic_press_scale"
    )

    Box(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                translationX = bodyX
                translationY = bodyY
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(if (enabled) 4.dp else 0.dp, shape)
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.45f))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        when (event.type) {
                            PointerEventType.Enter, PointerEventType.Move -> {
                                targetX = ((change.position.x - cx).coerceIn(-64f, 64f))
                                targetY = ((change.position.y - cy).coerceIn(-40f, 40f))
                            }
                            PointerEventType.Press -> {
                                isPressed = true
                                targetX = ((change.position.x - cx).coerceIn(-64f, 64f))
                                targetY = ((change.position.y - cy).coerceIn(-40f, 40f))
                            }
                            PointerEventType.Release, PointerEventType.Exit -> {
                                isPressed = false
                                targetX = 0f
                                targetY = 0f
                            }
                        }
                    }
                }
            }
            .clickable(enabled = enabled) {
                StartupSoundEngine.playInteraction(InteractionSoundKind.CLICK)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .graphicsLayer {
                    translationX = labelX
                    translationY = labelY
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = contentColor,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 04. TAB PILL GLIDE
// Segmented tab bar where the active indicator's leading edge accelerates and
// stretches forward first while the trailing edge catches up with spring easing.
// ---------------------------------------------------------------------------
@Composable
fun TabPillGlideRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    activeContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    testTagPrefix: String = "glide_tab"
) {
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() } // index -> (leftPx, widthPx)
    var prevIndex by remember { mutableStateOf(selectedIndex) }
    val movingRight = selectedIndex >= prevIndex

    LaunchedEffect(selectedIndex) {
        prevIndex = selectedIndex
    }

    val targetBounds = bounds[selectedIndex]
    val targetLeftPx = targetBounds?.first ?: 0f
    val targetRightPx = targetBounds?.let { it.first + it.second } ?: 0f

    val leftEdgePx by animateFloatAsState(
        targetValue = targetLeftPx,
        animationSpec = spring(
            dampingRatio = if (movingRight) 0.78f else 0.68f,
            stiffness = if (movingRight) 220f else 620f // Trailing lags, leading stretches!
        ),
        label = "tab_glide_left"
    )
    val rightEdgePx by animateFloatAsState(
        targetValue = targetRightPx,
        animationSpec = spring(
            dampingRatio = if (movingRight) 0.68f else 0.78f,
            stiffness = if (movingRight) 620f else 220f // Leading jumps forward first!
        ),
        label = "tab_glide_right"
    )

    val rowScroll = rememberScrollState()
    val scrollModifier = if (scrollable) {
        Modifier.horizontalScroll(rowScroll)
    } else {
        Modifier.fillMaxWidth()
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Box(
            modifier = scrollModifier.padding(4.dp)
        ) {
            // Sliding pill indicator behind the text labels
            if (targetBounds != null && rightEdgePx > leftEdgePx) {
                val pillLeftDp = with(density) { leftEdgePx.toDp() }
                val pillWidthDp = with(density) { (rightEdgePx - leftEdgePx).coerceAtLeast(24f).toDp() }
                Box(
                    modifier = Modifier
                        .offset(x = pillLeftDp)
                        .width(pillWidthDp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(activeColor)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                options.forEachIndexed { idx, label ->
                    val isSelected = idx == selectedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) activeContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "tab_glide_text_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .then(if (!scrollable) Modifier.weight(1f) else Modifier)
                            .height(38.dp)
                            .onGloballyPositioned { coords ->
                                bounds[idx] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                StartupSoundEngine.playInteraction(InteractionSoundKind.TAB)
                                onSelect(idx)
                            }
                            .padding(horizontal = 14.dp)
                            .testTag("${testTagPrefix}_${idx}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 05. SKELETON HANDOFF
// Directional shimmer mask where the moving highlight wave itself
// progressively reveals the live card underneath (zero instant swap!).
// ---------------------------------------------------------------------------
@Composable
fun SkeletonHandoffContainer(
    isLoading: Boolean,
    skeletonContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    animateOnEnter: Boolean = false,
    liveContent: @Composable () -> Unit
) {
    val revealProgress = remember { Animatable(if (isLoading || animateOnEnter) 0f else 1f) }
    val shimmerTransition = rememberInfiniteTransition(label = "skeleton_wave")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_wave_offset"
    )

    LaunchedEffect(isLoading) {
        if (isLoading) {
            revealProgress.snapTo(0f)
        } else {
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(modifier = modifier) {
        if (revealProgress.value < 1f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = (1f - revealProgress.value * 0.9f).coerceIn(0f, 1f) }
                    .drawWithContent {
                        drawContent()
                        val x = size.width * shimmerOffset
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                start = Offset(x - size.width * 0.25f, 0f),
                                end = Offset(x + size.width * 0.25f, size.height)
                            )
                        )
                    }
            ) {
                skeletonContent()
            }
        }

        if (revealProgress.value > 0f) {
            val reveal = revealProgress.value
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        if (reveal >= 0.999f) {
                            drawContent()
                        } else {
                            val waveEdge = (size.width * reveal).coerceIn(0f, size.width)
                            clipRect(left = 0f, top = 0f, right = waveEdge, bottom = size.height) {
                                this@drawWithContent.drawContent()
                            }
                            // Moving bright shimmer wave crest leading the live content reveal
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        GeajaoSkyAccent.copy(alpha = 0.28f),
                                        Color.White.copy(alpha = 0.34f),
                                        Color.Transparent
                                    ),
                                    startX = (waveEdge - size.width * 0.14f).coerceAtLeast(0f),
                                    endX = (waveEdge + size.width * 0.08f).coerceAtMost(size.width)
                                )
                            )
                        }
                    }
            ) {
                liveContent()
            }
        }
    }
}

@Composable
fun GeajaoShimmerCardSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 128.dp
) {
    val barColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(barColor)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .width(128.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor)
                    )
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(9.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor.copy(alpha = 0.7f))
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor.copy(alpha = 0.75f))
            )
        }
    }
}

@Composable
fun GeajaoShimmerFeedSkeleton(count: Int = 3) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(count) {
            GeajaoShimmerCardSkeleton()
        }
    }
}

// ---------------------------------------------------------------------------
// 06. BUTTON TO PROGRESS
// Morphs the "Upload" pill button vertically into a sleek horizontal progress
// bar with a live 0-100% fill counter, then smoothly morphs back into an
// "Open file" pill on completion.
// ---------------------------------------------------------------------------
enum class MorphUploadState { IDLE, UPLOADING, COMPLETED }

@Composable
fun MorphingUploadProgressButton(
    state: MorphUploadState,
    progress: Float,
    onIdleClick: () -> Unit,
    onCompletedClick: () -> Unit,
    modifier: Modifier = Modifier,
    idleLabel: String = "Upload ID",
    completedLabel: String = "Open file"
) {
    val heightDp by animateDpAsState(
        targetValue = if (state == MorphUploadState.UPLOADING) 26.dp else 48.dp,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
        label = "morph_height"
    )
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(180, easing = LinearEasing),
        label = "morph_progress"
    )
    val containerColor by animateColorAsState(
        targetValue = when (state) {
            MorphUploadState.IDLE -> MaterialTheme.colorScheme.primary
            MorphUploadState.UPLOADING -> MaterialTheme.colorScheme.surfaceVariant
            MorphUploadState.COMPLETED -> EmeraldVerified
        },
        animationSpec = tween(250),
        label = "morph_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp)
                .clip(CircleShape)
                .clickable(enabled = state != MorphUploadState.UPLOADING) {
                    if (state == MorphUploadState.IDLE) onIdleClick() else onCompletedClick()
                }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state == MorphUploadState.UPLOADING) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .fillMaxWidth(smoothProgress)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(GeajaoBluePrimary, GeajaoSkyAccent)
                                )
                            )
                    )
                    Text(
                        text = "${(smoothProgress * 100).roundToInt()}%",
                        color = if (smoothProgress > 0.52f) Color.White else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = if (state == MorphUploadState.COMPLETED) Icons.Default.FolderOpen else Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state == MorphUploadState.COMPLETED) completedLabel else idleLabel,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 07. ORIGIN-AWARE MENU
// Scales smoothly out of the exact corner of the clicked trigger button
// (TransformOrigin pinned to the anchor corner) and collapses back into it.
// ---------------------------------------------------------------------------
@Composable
fun OriginAwareDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    origin: TransformOrigin = TransformOrigin(1f, 0f), // Top-right corner of trigger
    content: @Composable ColumnScope.() -> Unit
) {
    val alignment = when {
        origin.pivotFractionX >= 0.5f && origin.pivotFractionY < 0.5f -> Alignment.TopEnd
        origin.pivotFractionX < 0.5f && origin.pivotFractionY < 0.5f -> Alignment.TopStart
        origin.pivotFractionX >= 0.5f -> Alignment.BottomEnd
        else -> Alignment.BottomStart
    }
    if (expanded) {
        val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
        Popup(
            alignment = alignment,
            offset = IntOffset(0, 128),
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(
                focusable = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = true,
                clippingEnabled = true
            )
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = scaleIn(
                    initialScale = 0.25f,
                    transformOrigin = origin,
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(150)),
                exit = scaleOut(
                    targetScale = 0.25f,
                    transformOrigin = origin,
                    animationSpec = tween(140, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(120))
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = modifier
                        .padding(horizontal = 8.dp)
                        .widthIn(min = 216.dp, max = 264.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        content = content
                    )
                }
            }
        }
    }
}

/**
 * In-window corner-origin animated menu overlay (zero extra ViewRootImpl / Popup window).
 * Smoothly scales out of the exact anchor corner on open and collapses back in on dismiss,
 * avoiding Android edge-to-edge WindowInsets errors (`showInsets(2, false)`).
 */
@Composable
fun OriginAwareMenuOverlay(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    origin: TransformOrigin = TransformOrigin(1f, 0f),
    content: @Composable ColumnScope.() -> Unit
) {
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = expanded
    if (transitionState.currentState || transitionState.targetState || !transitionState.isIdle) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
        ) {
            AnimatedVisibility(
                visibleState = transitionState,
                enter = scaleIn(
                    initialScale = 0.22f,
                    transformOrigin = origin,
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(150)),
                exit = scaleOut(
                    targetScale = 0.22f,
                    transformOrigin = origin,
                    animationSpec = tween(150, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(130)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .widthIn(min = 216.dp, max = 264.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        content = content
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 08. SEARCH EXPAND
// Starts as a compact magnifying-glass button that unrolls smoothly into a
// full pill search input with a shortcut badge while sliding the icon neatly left.
// ---------------------------------------------------------------------------
@Composable
fun ExpandingSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search posts or #mentions...",
    shortcutLabel: String = "#",
    onExpandedChanged: (Boolean) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(query.isNotBlank()) }
    LaunchedEffect(expanded) { onExpandedChanged(expanded) }

    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
    val borderColor by animateColorAsState(
        targetValue = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(220),
        label = "search_border_color"
    )

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(enabled = !expanded) { expanded = true }
    ) {
        Row(
            modifier = Modifier
                .animateContentSizeSpring()
                .padding(horizontal = if (expanded) 12.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (expanded) 28.dp else 48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !expanded) { expanded = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandHorizontally(
                    spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(180)),
                exit = shrinkHorizontally(tween(180)) + fadeOut(tween(120))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("feed_search_input")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = shortcutLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (query.isNotEmpty()) {
                                onQueryChange("")
                            } else {
                                expanded = false
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (query.isNotEmpty()) "Clear search" else "Collapse search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.animateContentSizeSpring(): Modifier =
    this.animateContentSize(
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        )
    )

// ---------------------------------------------------------------------------
// 09. VELOCITY TILT
// Slider with floating value tooltip bubble above thumb that dynamically
// tilts/rotates proportionally to horizontal drag velocity and springs upright.
// ---------------------------------------------------------------------------
@Composable
fun VelocityTiltSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    labelFormatter: (Float) -> String = { "${(it * 100).roundToInt()}%" },
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    var isDragging by remember { mutableStateOf(false) }
    var targetTiltDeg by remember { mutableFloatStateOf(0f) }
    var lastEventTime by remember { mutableLongStateOf(0L) }

    val smoothTilt by animateFloatAsState(
        targetValue = if (isDragging) targetTiltDeg else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "velocity_tilt_deg"
    )
    val bubbleScale by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "velocity_bubble_scale"
    )
    val bubbleAlpha by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0.85f,
        animationSpec = tween(160),
        label = "velocity_bubble_alpha"
    )

    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
        .coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp)
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        lastEventTime = System.currentTimeMillis()
                        targetTiltDeg = 0f
                    },
                    onDragEnd = {
                        isDragging = false
                        targetTiltDeg = 0f
                    },
                    onDragCancel = {
                        isDragging = false
                        targetTiltDeg = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                        val span = valueRange.endInclusive - valueRange.start
                        val nextFraction = ((change.position.x / widthPx)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + nextFraction * span)

                        val now = System.currentTimeMillis()
                        val dt = (now - lastEventTime).coerceAtLeast(8L).toFloat()
                        lastEventTime = now
                        val velocityPxPerSec = (dragAmount / dt) * 1000f
                        targetTiltDeg = (velocityPxPerSec / 65f).coerceIn(-22f, 22f)
                    }
                )
            }
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val widthPx = size.width.toFloat().coerceAtLeast(1f)
                    val span = valueRange.endInclusive - valueRange.start
                    val nextFraction = (offset.x / widthPx).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + nextFraction * span)
                }
            }
    ) {
        val trackWidthDp = maxWidth - 24.dp
        val thumbCenterDp = 12.dp + trackWidthDp * fraction

        // Floating tooltip bubble above the slider thumb with velocity-driven tilt
        Box(
            modifier = Modifier
                .offset(x = (thumbCenterDp - 28.dp).coerceIn(0.dp, (maxWidth - 56.dp).coerceAtLeast(0.dp)))
                .width(56.dp)
                .graphicsLayer {
                    rotationZ = smoothTilt
                    scaleX = bubbleScale
                    scaleY = bubbleScale
                    alpha = bubbleAlpha
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor,
                shadowElevation = 4.dp
            ) {
                Text(
                    text = labelFormatter(value),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Track & thumb
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .fillMaxWidth()
                .height(24.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .padding(horizontal = 12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Box(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .width(trackWidthDp * fraction)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Box(
                modifier = Modifier
                    .offset(x = thumbCenterDp - 12.dp)
                    .size(24.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 10. LIQUID HEART
// Favorite heart icon that fills from bottom to top like liquid in a glass,
// complete with a subtle sloshing wave before settling solid.
// ---------------------------------------------------------------------------
@Composable
fun LiquidHeartButton(
    liked: Boolean,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    liquidColor: Color = CrimsonHonor,
    outlineColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val fillLevel = remember { Animatable(if (liked) 1f else 0f) }
    val wavePhase = remember { Animatable(0f) }
    val waveAmp = remember { Animatable(0f) }
    val popScale = remember { Animatable(1f) }

    LaunchedEffect(liked) {
        val target = if (liked) 1f else 0f
        if (fillLevel.value != target) {
            launch {
                popScale.animateTo(1.22f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh))
                popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            launch {
                waveAmp.snapTo(1f)
                wavePhase.snapTo(0f)
                wavePhase.animateTo(
                    targetValue = (PI * 4.0).toFloat(),
                    animationSpec = tween(durationMillis = 720, easing = LinearEasing)
                )
                waveAmp.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
            }
            fillLevel.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = if (liked) 580 else 360,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                StartupSoundEngine.playInteraction(
                    if (!liked) InteractionSoundKind.TOGGLE_ON else InteractionSoundKind.CLICK
                )
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Canvas(
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                }
        ) {
            val w = size.width
            val h = size.height
            val heartPath = Path().apply {
                moveTo(w * 0.5f, h * 0.88f)
                cubicTo(w * 0.14f, h * 0.62f, w * 0.04f, h * 0.34f, w * 0.24f, h * 0.19f)
                cubicTo(w * 0.37f, h * 0.09f, w * 0.48f, h * 0.20f, w * 0.5f, h * 0.28f)
                cubicTo(w * 0.52f, h * 0.20f, w * 0.63f, h * 0.09f, w * 0.76f, h * 0.19f)
                cubicTo(w * 0.96f, h * 0.34f, w * 0.86f, h * 0.62f, w * 0.5f, h * 0.88f)
                close()
            }

            // Clip rising sloshing liquid inside the heart silhouette
            if (fillLevel.value > 0.01f) {
                clipPath(heartPath) {
                    val topY = h * (1f - fillLevel.value * 1.08f)
                    val ampPx = h * 0.11f * waveAmp.value * (1f - kotlin.math.abs(fillLevel.value - 0.55f)).coerceAtLeast(0.25f)
                    val wavePath = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, topY)
                        val steps = 20
                        for (s in 0..steps) {
                            val t = s.toFloat() / steps
                            val x = w * t
                            val y = topY + sin(t * PI * 2.0 + wavePhase.value).toFloat() * ampPx
                            lineTo(x, y)
                        }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(path = wavePath, color = liquidColor)
                }
            }

            // Crisp heart outline
            drawPath(
                path = heartPath,
                color = if (liked || fillLevel.value > 0.5f) liquidColor else outlineColor,
                style = Stroke(width = 1.9.dp.toPx())
            )
        }

        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (liked) FontWeight.Bold else FontWeight.Medium,
            color = if (liked) liquidColor else outlineColor,
            maxLines = 1,
            softWrap = false
        )
    }
}
