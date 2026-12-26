package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GeajaoConstants
import com.example.ui.theme.AquaMint
import com.example.ui.theme.IceMintBg
import com.example.ui.theme.TealAbyss
import com.example.ui.theme.TealLagoon
import com.example.ui.theme.TealOcean

/**
 * Clean, balanced 2-option segmented selector for Cadet vs Ex-cadet status.
 * Replaces awkward "a) Cadet / b) Ex-cadet" chips with equal-width animated pills.
 */
@Composable
fun CadetStatusSegmentedSelector(
    selectedStatus: String,
    onSelectStatus: (String) -> Unit,
    cadetTestTag: String = "status_chip_cadet",
    exCadetTestTag: String = "status_chip_ex_cadet",
    modifier: Modifier = Modifier
) {
    val options = listOf(
        Triple(GeajaoConstants.BADGE_CADET, Icons.Default.School, cadetTestTag),
        Triple(GeajaoConstants.BADGE_EX_CADET, Icons.Default.MilitaryTech, exCadetTestTag)
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (label, icon, tag) ->
                val isSelected = selectedStatus == label
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) TealOcean else Color.Transparent,
                    animationSpec = tween(220),
                    label = "cadet_status_bg_$label"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) AquaMint.copy(alpha = 0.72f) else Color.Transparent,
                    animationSpec = tween(220),
                    label = "cadet_status_border_$label"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) IceMintBg else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(220),
                    label = "cadet_status_fg_$label"
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (!isSelected) {
                                StartupSoundEngine.playInteraction(InteractionSoundKind.TAB)
                                onSelectStatus(label)
                            }
                        }
                        .testTag(tag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle else icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Symmetrical uniform grid selector for Cadet Colleges (4 columns x 3 rows for 12 colleges).
 * Eliminates ugly "1) ... 12)" numbering and orphan wrapped chips.
 */
@Composable
fun CadetCollegeGridSelector(
    selectedCollege: String,
    onSelectCollege: (String) -> Unit,
    colleges: List<String> = GeajaoConstants.CADET_COLLEGES,
    columns: Int = 4,
    gridTestTag: String = "college_selector_grid",
    chipTestTagPrefix: String = "college_chip_",
    modifier: Modifier = Modifier
) {
    val rows = colleges.chunked(columns.coerceAtLeast(1))
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(gridTestTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { college ->
                    val isSelected = selectedCollege == college
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            TealOcean
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        },
                        animationSpec = tween(200),
                        label = "college_bg_$college"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            AquaMint
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        },
                        animationSpec = tween(200),
                        label = "college_border_$college"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            IceMintBg
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        animationSpec = tween(200),
                        label = "college_text_$college"
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (!isSelected) {
                                    StartupSoundEngine.playInteraction(InteractionSoundKind.CLICK)
                                    onSelectCollege(college)
                                }
                            }
                            .testTag("$chipTestTagPrefix$college")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = college,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = textColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
                // Fill trailing slots cleanly so rows remain strictly symmetrical
                repeat((columns - rowItems.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Uniform 5-tile weather mode strip (Auto + Rain + Warm + Hazy + Cold) with icons above short labels.
 */
@Composable
fun WeatherMoodTileStrip(
    selectedCondition: com.example.data.weather.WeatherCondition?,
    onSelectCondition: (com.example.data.weather.WeatherCondition?) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = listOf(
        null to "Auto",
        com.example.data.weather.WeatherCondition.RAIN to com.example.data.weather.WeatherCondition.RAIN.shortLabel,
        com.example.data.weather.WeatherCondition.SUNNY_WARM to com.example.data.weather.WeatherCondition.SUNNY_WARM.shortLabel,
        com.example.data.weather.WeatherCondition.HAZY to com.example.data.weather.WeatherCondition.HAZY.shortLabel,
        com.example.data.weather.WeatherCondition.COLD to com.example.data.weather.WeatherCondition.COLD.shortLabel
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        entries.forEach { (condition, label) ->
            val isSelected = selectedCondition == condition
            val tag = if (condition == null) "profile_weather_auto" else "profile_weather_${condition.name.lowercase()}"
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) TealOcean else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
                animationSpec = tween(200),
                label = "weather_bg_$tag"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) AquaMint else MaterialTheme.colorScheme.outline.copy(alpha = 0.40f),
                animationSpec = tween(200),
                label = "weather_border_$tag"
            )
            val fgColor by animateColorAsState(
                targetValue = if (isSelected) IceMintBg else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(200),
                label = "weather_fg_$tag"
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        StartupSoundEngine.playInteraction(InteractionSoundKind.CLICK)
                        onSelectCondition(condition)
                    }
                    .testTag(tag)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (condition == null) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (isSelected) AquaMint else TealLagoon.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) TealAbyss else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        Icon(
                            imageVector = weatherConditionIcon(condition),
                            contentDescription = condition.displayLabel,
                            tint = fgColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = fgColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
