package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.crypto.TacticalCryptoEngine
import com.example.data.model.GeajaoConstants
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberHonor
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonHonor
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GeajaoBlueContainer
import com.example.ui.theme.GeajaoBluePrimary
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletModerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CadetRoleBadgePill(
    badge: String,
    modifier: Modifier = Modifier,
    additionalBadges: List<String> = emptyList()
) {
    val effectiveBadges = remember(badge, additionalBadges) {
        val raw = (additionalBadges + badge.split(","))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        val hasVerifiedRole = raw.any { it != GeajaoConstants.BADGE_UNVERIFIED }
        val filtered = if (hasVerifiedRole) {
            raw.filter { it != GeajaoConstants.BADGE_UNVERIFIED }
        } else {
            raw
        }
        val order = listOf(
            GeajaoConstants.BADGE_ADMIN,
            GeajaoConstants.BADGE_MODERATOR,
            GeajaoConstants.BADGE_BEST_PLAYER,
            GeajaoConstants.BADGE_EX_CADET,
            GeajaoConstants.BADGE_CADET,
            GeajaoConstants.BADGE_UNVERIFIED
        )
        filtered.sortedBy { b -> order.indexOf(b).let { if (it == -1) 99 else it } }
            .ifEmpty { listOf(GeajaoConstants.BADGE_CADET) }
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        effectiveBadges.forEach { singleBadge ->
            SingleRoleBadgePill(badge = singleBadge)
        }
    }
}

@Composable
private fun SingleRoleBadgePill(
    badge: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (bgColor, fgColor, icon) = when (badge) {
        GeajaoConstants.BADGE_ADMIN -> Triple(
            if (isDark) Color(0xFF2B010B) else CrimsonContainer,
            if (isDark) Color(0xFFFCA5A5) else CrimsonHonor,
            Icons.Default.AdminPanelSettings
        )
        GeajaoConstants.BADGE_MODERATOR -> Triple(
            if (isDark) Color(0xFF2E1447) else VioletContainer,
            if (isDark) Color(0xFFC4B5FD) else VioletModerator,
            Icons.Default.GppGood
        )
        GeajaoConstants.BADGE_BEST_PLAYER -> Triple(
            if (isDark) Color(0xFF422C06) else Color(0xFFFEF3C7),
            if (isDark) Color(0xFFFDE047) else Color(0xFFB45309),
            Icons.Default.EmojiEvents
        )
        GeajaoConstants.BADGE_EX_CADET -> Triple(
            if (isDark) Color(0xFF3A2A0A) else AmberContainer,
            if (isDark) Color(0xFFFCD34D) else AmberHonor,
            Icons.Default.MilitaryTech
        )
        GeajaoConstants.BADGE_CADET -> Triple(
            if (isDark) Color(0xFF093528) else GeajaoBlueContainer,
            if (isDark) Color(0xFF6EE7B7) else GeajaoBluePrimary,
            Icons.Default.VerifiedUser
        )
        else -> Triple(
            if (isDark) Color(0xFF1E293B) else CyanContainer,
            if (isDark) Color(0xFF7DD3FC) else CyanTactical,
            Icons.Default.Shield
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = badge,
                tint = fgColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = badge.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VerificationStatusChip(
    status: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (bg, fg, label) = when (status) {
        GeajaoConstants.STATUS_APPROVED -> Triple(
            if (isDark) Color(0xFF093528) else EmeraldContainer,
            if (isDark) Color(0xFF6EE7B7) else EmeraldVerified,
            "VERIFIED"
        )
        GeajaoConstants.STATUS_REJECTED -> Triple(
            if (isDark) Color(0xFF3F1218) else CrimsonContainer,
            if (isDark) Color(0xFFFCA5A5) else CrimsonHonor,
            "REJECTED"
        )
        else -> Triple(
            if (isDark) Color(0xFF3A2A0A) else AmberContainer,
            if (isDark) Color(0xFFFCD34D) else AmberHonor,
            "PENDING"
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun CadetAvatarCircle(
    displayName: String,
    badge: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    avatarBase64: String = ""
) {
    val initials = remember(displayName) {
        displayName.trim().split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifEmpty { "CD" }
    }
    val primaryToken = remember(badge) {
        badge.split(",").map { it.trim() }.firstOrNull().orEmpty()
    }
    val ringColor = when (primaryToken) {
        GeajaoConstants.BADGE_ADMIN -> CrimsonHonor
        GeajaoConstants.BADGE_MODERATOR -> VioletModerator
        GeajaoConstants.BADGE_EX_CADET -> AmberHonor
        GeajaoConstants.BADGE_CADET -> GeajaoBluePrimary
        else -> CyanTactical
    }

    val avatarBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = avatarBase64
    ) {
        value = if (avatarBase64.isBlank()) {
            null
        } else {
            withContext(Dispatchers.Default) {
                TacticalCryptoEngine.decodeBase64DataUriToBitmap(avatarBase64)?.asImageBitmap()
            }
        }
    }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = ringColor.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, ringColor.copy(alpha = 0.65f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap!!,
                    contentDescription = "$displayName profile photo",
                    modifier = Modifier
                        .matchParentSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = ringColor
                )
            }
        }
    }
}

@Composable
fun Base64ImagePreview(
    dataUri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val imageBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = dataUri
    ) {
        value = if (dataUri.isBlank()) {
            null
        } else {
            withContext(Dispatchers.Default) {
                TacticalCryptoEngine.decodeBase64DataUriToBitmap(dataUri)?.asImageBitmap()
            }
        }
    }
    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap!!,
            contentDescription = contentDescription,
            modifier = modifier.clip(RoundedCornerShape(12.dp)),
            contentScale = contentScale
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (dataUri.isBlank()) "No ID Image Attached" else "Loading Image...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
