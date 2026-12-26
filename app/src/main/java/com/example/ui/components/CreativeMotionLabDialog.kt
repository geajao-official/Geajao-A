package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AquaMint
import com.example.ui.theme.IceMintBg
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SeafoamSoft
import com.example.ui.theme.TealAbyss
import com.example.ui.theme.TealLagoon
import com.example.ui.theme.TealOcean

private data class FxItemMeta(val number: String, val label: String, val subtitle: String)

private val CREATIVE_FX_LIST = listOf(
    FxItemMeta("01", "Shatter", "Tap hero to shatter into sharp uneven glass shards under 1.5s."),
    FxItemMeta("02", "Silk", "Sheet of luminous silk drifts gently and folds under your finger."),
    FxItemMeta("03", "Flashlight", "Dark room illuminated by a soft radial light beam following touch."),
    FxItemMeta("04", "Pour", "Drag to pour brand-colored liquid with wavy surface & ice cubes."),
    FxItemMeta("05", "Ripple", "Tap anywhere on water to launch smooth fading aqua ripples."),
    FxItemMeta("06", "Trails", "Tap to stack rotated cadet campus postcards cycling through 10 items."),
    FxItemMeta("07", "Sunset", "Slide from daylight to sunset to starry night with shifting headlines."),
    FxItemMeta("08", "Eyes", "Chunky 3D letters tilt toward your touch while eyes follow along."),
    FxItemMeta("09", "Book", "Slide to curl and flip page 01 smoothly into page 02."),
    FxItemMeta("10", "Glass", "Drag the refracting glass bubble over text with liquid-glass buttons.")
)

/**
 * Simple, mobile-friendly Creative Motion FX Lab featuring all 10 interactive effects
 * plus an automatic & manual Reduce Motion accessibility switch.
 */
@Composable
fun CreativeMotionLabDialog(
    onDismiss: () -> Unit
) {
    val prefersReducedMotion = rememberPrefersReducedMotion()
    var selectedFx by remember { mutableIntStateOf(0) }
    val meta = CREATIVE_FX_LIST[selectedFx]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .widthIn(max = 520.dp)
                .testTag("creative_motion_lab_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, AquaMint.copy(alpha = 0.65f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .background(Brush.horizontalGradient(listOf(TealAbyss, TealOcean, TealLagoon)))
                ) {
                    AuroraWaveRibbon(darkMode = true)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AquaMint, modifier = Modifier.size(26.dp))
                            Column {
                                Text("Motion FX Lab", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = IceMintBg)
                                Text("10 mobile interactive effects", style = MaterialTheme.typography.labelSmall, color = SeafoamSoft)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_motion_lab_button")) {
                            Icon(Icons.Default.Close, contentDescription = "Close Motion FX Lab", tint = IceMintBg)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Accessibility: Reduce Motion toggle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (prefersReducedMotion) SeafoamSoft.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reduce Motion", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (prefersReducedMotion) "Still versions active" else "Full animations active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SquashToggleSwitch(
                                checked = prefersReducedMotion,
                                onCheckedChange = { MotionPreferences.setManualReduceMotion(it) },
                                modifier = Modifier.testTag("motion_lab_reduce_motion_toggle")
                            )
                        }
                    }

                    // Scrollable pill selector 01..10
                    TabPillGlideRow(
                        options = CREATIVE_FX_LIST.map { "${it.number} ${it.label}" },
                        selectedIndex = selectedFx,
                        onSelect = { selectedFx = it },
                        scrollable = true,
                        testTagPrefix = "fx_tab"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(8.dp), color = TealOcean) {
                            Text(
                                text = meta.number,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = IceMintBg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = meta.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedContent(
                        targetState = selectedFx,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "fx_stage_swap"
                    ) { idx ->
                        when (idx) {
                            0 -> GlassShatterStage(prefersReducedMotion)
                            1 -> SilkPageStage(prefersReducedMotion)
                            2 -> FlashlightStage(prefersReducedMotion)
                            3 -> PourScrollStage(prefersReducedMotion)
                            4 -> PondRippleStage(prefersReducedMotion)
                            5 -> PhotoTrailStage(prefersReducedMotion)
                            6 -> SunsetScrollStage(prefersReducedMotion)
                            7 -> FollowTextStage(prefersReducedMotion)
                            8 -> BookFlipStage(prefersReducedMotion)
                            else -> LiquidGlassStage(prefersReducedMotion)
                        }
                    }

                    // Quick Next / Prev navigation buttons styled in Liquid Glass
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassPillButton(
                            text = "Prev",
                            onClick = { selectedFx = (selectedFx - 1 + CREATIVE_FX_LIST.size) % CREATIVE_FX_LIST.size },
                            darkGlass = false,
                            modifier = Modifier.weight(1f).testTag("fx_prev_button")
                        )
                        LiquidGlassPillButton(
                            text = "Next Effect",
                            onClick = { selectedFx = (selectedFx + 1) % CREATIVE_FX_LIST.size },
                            darkGlass = true,
                            modifier = Modifier.weight(1f).testTag("fx_next_button")
                        )
                    }
                }
            }
        }
    }
}
