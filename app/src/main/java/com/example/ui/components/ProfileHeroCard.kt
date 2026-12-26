package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CadetProfile
import com.example.ui.theme.AquaMint
import com.example.ui.theme.BurgundyDepth
import com.example.ui.theme.CrimsonRegal
import com.example.ui.theme.IceMintBg
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SeafoamSoft
import com.example.ui.theme.TealAbyss
import com.example.ui.theme.TealLagoon
import com.example.ui.theme.TealOcean
import kotlin.math.roundToInt

data class ProfileCompletionInfo(
    val completed: Int,
    val total: Int,
    val nextHint: String
) {
    val fraction: Float get() = if (total > 0) (completed.toFloat() / total).coerceIn(0f, 1f) else 0f
    val percent: Int get() = (fraction * 100f).roundToInt()
}

fun computeProfileCompletion(
    displayName: String,
    cadetNumber: String,
    batchYear: String,
    bio: String,
    avatarBase64: String,
    idCardBase64: String
): ProfileCompletionInfo {
    val checks = listOf(
        displayName.isNotBlank() to "Add your full name",
        cadetNumber.isNotBlank() to "Add your cadet number",
        batchYear.isNotBlank() to "Add your batch / intake",
        bio.isNotBlank() to "Write a short bio",
        avatarBase64.isNotBlank() to "Upload a profile photo",
        idCardBase64.isNotBlank() to "Upload or generate your ID card"
    )
    val completed = checks.count { it.first }
    val nextHint = checks.firstOrNull { !it.first }?.second ?: "Profile complete"
    return ProfileCompletionInfo(completed = completed, total = checks.size, nextHint = nextHint)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileHeroCard(
    profile: CadetProfile?,
    displayName: String,
    cadetNumber: String,
    batchYear: String,
    selectedCollege: String,
    selectedCadetStatus: String,
    bio: String,
    avatarBase64: String,
    idCardBase64: String,
    effectiveUserBadges: List<String>,
    mukhoshLogoBase64: String,
    isUploadingAvatar: Boolean,
    onPickAvatar: () -> Unit,
    onOpenDistrictMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completion = computeProfileCompletion(
        displayName = displayName,
        cadetNumber = cadetNumber,
        batchYear = batchYear,
        bio = bio,
        avatarBase64 = avatarBase64,
        idCardBase64 = idCardBase64
    )
    val animatedProgress by animateFloatAsState(
        targetValue = completion.fraction,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "profile_completion_progress"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Atmospheric forest-green hero banner with burgundy crest accent and overlapping avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(TealAbyss, TealOcean, TealLagoon, AquaMint)
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawCircle(
                            color = SeafoamSoft.copy(alpha = 0.14f),
                            radius = h * 1.1f,
                            center = Offset(w * 0.14f, h * 0.25f)
                        )
                        drawCircle(
                            color = IceMintBg.copy(alpha = 0.18f),
                            radius = h * 0.85f,
                            center = Offset(w * 0.88f, h * 0.15f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = AquaMint.copy(alpha = 0.20f),
                            radius = h * 0.50f,
                            center = Offset(w * 0.88f, h * 0.90f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BurgundyDepth.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, CrimsonRegal.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = selectedCollege.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = IceMintBg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Overlapping avatar with camera action badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CadetAvatarCircle(
                            displayName = displayName.ifBlank { "Cadet" },
                            badge = profile?.primaryBadge ?: "Cadet",
                            size = 88.dp,
                            avatarBase64 = avatarBase64
                        )
                    }

                    // Accessible camera badge overlay on avatar corner
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isUploadingAvatar) TealOcean else TealLagoon)
                            .clickable(enabled = !isUploadingAvatar, onClick = onPickAvatar)
                            .semantics { contentDescription = "Change profile photo" }
                            .testTag("profile_avatar_camera_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUploadingAvatar) {
                            CircularProgressIndicator(
                                color = IceMintBg,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = TealAbyss,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = displayName.ifBlank { "Unnamed Cadet" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val subtitle = buildList {
                        if (cadetNumber.isNotBlank()) add("#$cadetNumber")
                        if (batchYear.isNotBlank()) add("Batch $batchYear")
                        add(selectedCadetStatus)
                    }.joinToString(" • ")
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CadetRoleBadgePill(
                        badge = profile?.primaryBadge ?: "Cadet",
                        additionalBadges = (effectiveUserBadges + (profile?.badges ?: emptyList())).distinct()
                    )
                    VerificationStatusChip(status = profile?.verificationStatus ?: "PENDING")
                }

                if (bio.isNotBlank()) {
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }

                // 3-tile Cadet Identity Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileStatTile(
                        label = "COLLEGE",
                        value = selectedCollege.ifBlank { "—" },
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatTile(
                        label = "BATCH",
                        value = batchYear.ifBlank { "—" },
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatTile(
                        label = "STATUS",
                        value = (profile?.verificationStatus ?: "PENDING").take(8),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Profile Completion Progress Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_completion_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (completion.completed == completion.total) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Complete",
                                        tint = TealLagoon,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = completion.nextHint,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${completion.completed}/${completion.total} • ${completion.percent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(listOf(TealOcean, TealLagoon, AquaMint))
                                    )
                            )
                        }
                    }
                }

                // Quick action pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickAvatar,
                        enabled = !isUploadingAvatar,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_upload_avatar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Upload Profile Photo",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isUploadingAvatar -> "Uploading..."
                                avatarBase64.isNotBlank() -> "Change Photo"
                                else -> "Upload Photo"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenDistrictMap,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_open_district_map_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "District Map",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (profile?.isLocationShared == true && !profile.currentDistrict.isNullOrBlank()) {
                                profile.currentDistrict
                            } else {
                                "District Map"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                MadeByMukhoshBadge(mukhoshLogoBase64 = mukhoshLogoBase64)
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun ProfileStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProfileSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
