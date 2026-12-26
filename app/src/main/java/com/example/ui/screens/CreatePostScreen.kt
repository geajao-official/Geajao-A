package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CadetProfile
import com.example.data.model.GeajaoConstants
import com.example.ui.components.CadetAvatarCircle
import com.example.ui.components.CadetRoleBadgePill
import com.example.ui.components.MagneticCtaButton
import com.example.ui.theme.geajaoPrimaryBlueGradient

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePostScreen(
    currentProfile: CadetProfile?,
    effectiveUserBadges: List<String>,
    allCadets: List<CadetProfile>,
    onPublishPost: (
        content: String,
        category: String,
        targetCollege: String,
        targetIntake: String,
        targetCadetStatus: String
    ) -> Unit,
    onCancel: () -> Unit
) {
    val myCollege = currentProfile?.cadetCollege ?: GeajaoConstants.CADET_COLLEGES.first()
    val myIntake = currentProfile?.batchYear.orEmpty().ifBlank { "Intake" }
    val myStatus = currentProfile?.cadetStatusBadge ?: GeajaoConstants.BADGE_CADET

    var content by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(GeajaoConstants.FEED_TRENDING_TAGS.first()) }
    var selectedCollege by remember(myCollege) { mutableStateOf(myCollege) }
    var selectedIntake by remember(myIntake) { mutableStateOf(if (myIntake == "Intake") "" else myIntake) }
    var selectedStatus by remember(myStatus) { mutableStateOf(myStatus) }

    val availableBadges = remember(currentProfile, effectiveUserBadges) {
        (effectiveUserBadges + (currentProfile?.allEffectiveBadges ?: emptyList()))
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty { listOf(GeajaoConstants.BADGE_CADET) }
    }

    // Build dynamic #mention suggestions (cadets, colleges, intakes, statuses, topics)
    val mentionPool = remember(allCadets, myCollege, myIntake) {
        val cadetHandles = allCadets
            .map { it.displayName.trim().replace(Regex("\\s+"), "_") }
            .filter { it.isNotBlank() }
            .distinct()
            .take(16)
        val batchHandles = allCadets
            .map { it.batchYear.trim().replace(Regex("\\s+"), "") }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
        (GeajaoConstants.CADET_COLLEGES +
            listOf("Cadet", "Ex-cadet") +
            GeajaoConstants.FEED_TRENDING_TAGS +
            batchHandles +
            cadetHandles).distinct()
    }

    val activeHashQuery = remember(content) {
        val lastToken = content.substringAfterLast(' ').substringAfterLast('\n')
        if (lastToken.startsWith("#")) lastToken.removePrefix("#") else null
    }

    val filteredMentions = remember(activeHashQuery, mentionPool) {
        if (activeHashQuery == null) {
            mentionPool.take(12)
        } else {
            val q = activeHashQuery.lowercase()
            mentionPool.filter { it.lowercase().contains(q) }.take(12)
        }
    }

    val detectedMentions = remember(content) {
        GeajaoConstants.extractHashMentions(content)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("create_post_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Blue Gradient Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(geajaoPrimaryBlueGradient())
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier.testTag("create_post_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Feed",
                                tint = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "Create Post",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Use # to mention cadets, colleges, or topics",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        // Composer Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Author header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CadetAvatarCircle(
                            displayName = currentProfile?.displayName ?: "Cadet",
                            badge = availableBadges.firstOrNull() ?: GeajaoConstants.BADGE_CADET,
                            size = 46.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentProfile?.displayName?.ifBlank { "Cadet" } ?: "Cadet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            CadetRoleBadgePill(
                                badge = currentProfile?.primaryBadge ?: GeajaoConstants.BADGE_CADET,
                                additionalBadges = availableBadges
                            )
                        }
                    }

                    // Main Text Field
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        placeholder = {
                            Text("What would you like to share? Type # to mention (e.g. #CCR, #Cadet, #FreeFire)...")
                        },
                        minLines = 5,
                        maxLines = 10,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_post_content_input")
                    )

                    // Live # mention suggestions bar
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AlternateEmail,
                                contentDescription = "Mentions",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (activeHashQuery != null) {
                                    "Tap to insert mention matching #$activeHashQuery"
                                } else {
                                    "Quick #Mentions"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filteredMentions.forEach { token ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .clickable {
                                            content = if (activeHashQuery != null) {
                                                val prefix = content.dropLast(activeHashQuery.length + 1)
                                                "$prefix#$token "
                                            } else {
                                                val sep = if (content.isBlank() || content.endsWith(" ") || content.endsWith("\n")) "" else " "
                                                "$content$sep#$token "
                                            }
                                        }
                                        .testTag("mention_chip_${token.lowercase()}")
                                ) {
                                    Text(
                                        text = "#$token",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        if (detectedMentions.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Tagged:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                detectedMentions.forEach { m ->
                                    Text(
                                        text = "#$m",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Category / Topic Tag
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tag,
                            contentDescription = "Topic",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Topic Tag",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GeajaoConstants.FEED_TRENDING_TAGS.forEach { tag ->
                            FilterChip(
                                selected = selectedCategory == tag,
                                onClick = { selectedCategory = tag },
                                label = { Text("#$tag") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("post_category_chip_${tag.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Sorting Metadata: College, Intake, Cadet / Ex-cadet
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "Post Audience & Sorting",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Sort & Audience Info (College, Intake, Status)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GeajaoConstants.CADET_COLLEGES.forEach { college ->
                            FilterChip(
                                selected = selectedCollege == college,
                                onClick = { selectedCollege = college },
                                label = { Text(college) },
                                modifier = Modifier.testTag("post_college_chip_$college")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = selectedIntake,
                        onValueChange = { selectedIntake = it },
                        label = { Text("Intake / Batch (e.g. 52nd, 2020)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_intake_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(GeajaoConstants.BADGE_CADET, GeajaoConstants.BADGE_EX_CADET).forEach { status ->
                            FilterChip(
                                selected = selectedStatus == status,
                                onClick = { selectedStatus = status },
                                label = { Text(status) },
                                modifier = Modifier.testTag("post_status_chip_${status.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    MagneticCtaButton(
                        text = "Publish Post",
                        icon = Icons.AutoMirrored.Filled.Send,
                        onClick = {
                            onPublishPost(
                                content.trim(),
                                selectedCategory,
                                selectedCollege,
                                selectedIntake.trim(),
                                selectedStatus
                            )
                        },
                        enabled = content.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_post_submit_button")
                    )
                }
            }
        }
    }
}
