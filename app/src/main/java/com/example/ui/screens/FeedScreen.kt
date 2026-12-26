package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.model.CadetProfile
import com.example.data.model.FeedPost
import com.example.data.model.Friendship
import com.example.data.model.GeajaoConstants
import com.example.data.model.PostComment
import com.example.data.model.UiState
import com.example.ui.components.CadetAvatarCircle
import com.example.ui.components.CadetRoleBadgePill
import com.example.ui.components.VerificationStatusChip
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GeajaoBluePrimary
import com.example.ui.theme.geajaoCardTintGradient
import com.example.ui.theme.geajaoPrimaryBlueGradient
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.weather.RegionalWeatherService
import com.example.data.weather.WeatherCondition
import com.example.data.weather.WeatherPreferences
import com.example.ui.components.ExpandingSearchPill
import com.example.ui.components.FeedWeatherPill
import com.example.ui.components.GeajaoShimmerFeedSkeleton
import com.example.ui.components.HoldToConfirmDeleteButton
import com.example.ui.components.LiquidHeartButton
import com.example.ui.components.SkeletonHandoffContainer
import com.example.ui.components.TabPillGlideRow
import com.example.ui.components.WeatherEffectControlDialog
import com.example.ui.components.WeatherEffectsOverlay
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoveryFeedScreen(
    currentUserId: String,
    currentProfile: CadetProfile?,
    effectiveUserBadges: List<String> = emptyList(),
    bestPlayerUids: Set<String> = emptySet(),
    canModeratePosts: Boolean = false,
    allCadetsState: UiState<List<CadetProfile>>,
    friendshipsState: UiState<List<Friendship>>,
    feedPostsState: UiState<List<FeedPost>>,
    activeCommentPostId: String? = null,
    activePostComments: List<PostComment> = emptyList(),
    selectedFeedTab: String,
    onSelectFeedTab: (String) -> Unit,
    onOpenCreatePost: () -> Unit = {},
    onToggleSalute: (FeedPost) -> Unit,
    onDeletePost: (FeedPost) -> Unit = {},
    onOpenComments: (String?) -> Unit = {},
    onAddComment: (FeedPost, String) -> Unit = { _, _ -> },
    onDeleteComment: (FeedPost, String) -> Unit = { _, _ -> },
    onSharePostInternally: (
        post: FeedPost,
        targetCollege: String,
        targetIntake: String,
        targetCadetStatus: String,
        note: String
    ) -> Unit = { _, _, _, _, _ -> },
    onRecordExternalShare: (FeedPost) -> Unit = {},
    onAcceptFriendRequest: (Friendship) -> Unit,
    onRemoveOrDeclineFriend: (Friendship) -> Unit,
    onOpenFriendsPage: () -> Unit = {}
) {
    val context = LocalContext.current

    var showFilters by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCollegeFilter by remember { mutableStateOf("ALL") }
    var selectedIntakeFilter by remember { mutableStateOf("ALL") }
    var selectedStatusFilter by remember { mutableStateOf("All") }
    var selectedTagFilter by remember { mutableStateOf("ALL") }

    var postPendingDelete by remember { mutableStateOf<FeedPost?>(null) }
    var postForShareDialog by remember { mutableStateOf<FeedPost?>(null) }
    var showWeatherDialog by remember { mutableStateOf(false) }

    val weatherScope = rememberCoroutineScope()
    val isDarkMode by ThemePreferences.isDarkModeFlow.collectAsStateWithLifecycle()
    val liveWeather by WeatherPreferences.currentWeather.collectAsStateWithLifecycle()
    val overrideWeather by WeatherPreferences.overrideCondition.collectAsStateWithLifecycle()
    val isWeatherEffectsEnabled by WeatherPreferences.isWeatherEffectsEnabled.collectAsStateWithLifecycle()
    val isWeatherLoading by WeatherPreferences.isLoading.collectAsStateWithLifecycle()
    val activeWeatherCondition = overrideWeather ?: liveWeather?.condition ?: WeatherCondition.CLEAR_CALM

    val friendships = (friendshipsState as? UiState.Success)?.data ?: emptyList()
    val acceptedFriendUids = remember(friendships, currentUserId) {
        friendships.filter { it.isAccepted }
            .map { it.otherUid(currentUserId) }
            .toSet()
    }
    val incomingRequests = remember(friendships, currentUserId) {
        friendships.filter { !it.isAccepted && it.receiverId == currentUserId }
    }

    val allCadets = (allCadetsState as? UiState.Success)?.data ?: emptyList()
    val cadetByUid = remember(allCadets) {
        allCadets.associateBy { it.userId.ifBlank { it.id } }
    }

    val allPosts = (feedPostsState as? UiState.Success)?.data ?: emptyList()
    val availableIntakes = remember(allCadets, allPosts) {
        (allCadets.map { it.batchYear.trim() } +
            allPosts.map { it.authorIntake.ifBlank { it.authorBatch.substringAfter("•", "").trim() } })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    val myBadgesList = remember(currentProfile, effectiveUserBadges) {
        (effectiveUserBadges + (currentProfile?.allEffectiveBadges ?: emptyList()))
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty { listOf(GeajaoConstants.BADGE_CADET) }
    }
    val myCollege = currentProfile?.cadetCollege ?: "CCR"
    val myIntake = currentProfile?.batchYear.orEmpty()

    val activeFiltersCount = listOf(
        selectedCollegeFilter != "ALL",
        selectedIntakeFilter != "ALL",
        selectedStatusFilter != "All",
        selectedTagFilter != "ALL",
        searchQuery.isNotBlank()
    ).count { it }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Atmospheric regional weather backdrop behind feed content
        WeatherEffectsOverlay(
            condition = activeWeatherCondition,
            isDark = isDarkMode,
            enabled = isWeatherEffectsEnabled,
            isForegroundLayer = false
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .testTag("discovery_feed_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 0. Live Regional Weather Pill (Rain / Sunny Warm / Hazy / Cold)
            item {
                FeedWeatherPill(
                    weather = liveWeather,
                    activeCondition = activeWeatherCondition,
                    isManualOverride = overrideWeather != null,
                    isEffectsEnabled = isWeatherEffectsEnabled,
                    isLoading = isWeatherLoading,
                    isDark = isDarkMode,
                    onClick = { showWeatherDialog = true }
                )
            }

            // 1. Simple Slim Badges Strip + One-Bar Post Function
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feed_my_identity_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Compact single-bar post button
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onOpenCreatePost() }
                        .testTag("feed_open_create_post_prompt"),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CadetAvatarCircle(
                                displayName = currentProfile?.displayName ?: "Cadet",
                                badge = myBadgesList.firstOrNull() ?: GeajaoConstants.BADGE_CADET,
                                size = 30.dp,
                                avatarBase64 = currentProfile?.avatarImageBase64.orEmpty()
                            )
                            Text(
                                text = "Write a post...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(50))
                                .background(geajaoPrimaryBlueGradient()),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "New Post",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Compact wrapping badges row so user can always see every badge clearly
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feed_my_badges_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CadetRoleBadgePill(
                        badge = currentProfile?.primaryBadge ?: GeajaoConstants.BADGE_CADET,
                        additionalBadges = myBadgesList
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = buildString {
                                append(myCollege)
                                if (myIntake.isNotBlank()) append(" • $myIntake")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 2. Incoming Friend Requests Banner (only when present)
        if (incomingRequests.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Friend Requests (${incomingRequests.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        incomingRequests.forEach { req ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = req.requesterName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onAcceptFriendRequest(req) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("accept_friend_${req.requesterId}")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = "Accept", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Accept")
                                    }
                                    IconButton(
                                        onClick = { onRemoveOrDeclineFriend(req) },
                                        modifier = Modifier.testTag("decline_friend_${req.requesterId}")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Decline")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Simple Search, Sort & Filter Bar (Intake, College, Cadet / Ex-cadet, #Mentions)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            ExpandingSearchPill(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "Search posts or #mentions...",
                                shortcutLabel = "#"
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (showFilters || activeFiltersCount > 0) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (activeFiltersCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { showFilters = !showFilters }
                                .testTag("feed_toggle_filters_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = "Sort and Filter",
                                    tint = if (activeFiltersCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 04. Tab Pill Glide: leading edge stretches forward first, trailing catches up
                    val sortLabels = remember(acceptedFriendUids.size) {
                        GeajaoConstants.FEED_SORT_OPTIONS.map { tab ->
                            if (tab == "Friends") "Friends (${acceptedFriendUids.size})" else tab
                        }
                    }
                    val selectedSortIndex = GeajaoConstants.FEED_SORT_OPTIONS.indexOf(selectedFeedTab).coerceAtLeast(0)
                    TabPillGlideRow(
                        options = sortLabels,
                        selectedIndex = selectedSortIndex,
                        onSelect = { idx -> onSelectFeedTab(GeajaoConstants.FEED_SORT_OPTIONS[idx]) },
                        scrollable = true,
                        testTagPrefix = "feed_tab_glide"
                    )

                    // Active filter summary + reset
                    if (activeFiltersCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (selectedCollegeFilter != "ALL") {
                                    ActiveFilterChip(label = selectedCollegeFilter) { selectedCollegeFilter = "ALL" }
                                }
                                if (selectedIntakeFilter != "ALL") {
                                    ActiveFilterChip(label = "Intake: $selectedIntakeFilter") { selectedIntakeFilter = "ALL" }
                                }
                                if (selectedStatusFilter != "All") {
                                    ActiveFilterChip(label = selectedStatusFilter) { selectedStatusFilter = "All" }
                                }
                                if (selectedTagFilter != "ALL") {
                                    ActiveFilterChip(label = "#$selectedTagFilter") { selectedTagFilter = "ALL" }
                                }
                            }
                            TextButton(
                                onClick = {
                                    selectedCollegeFilter = "ALL"
                                    selectedIntakeFilter = "ALL"
                                    selectedStatusFilter = "All"
                                    selectedTagFilter = "ALL"
                                    searchQuery = ""
                                },
                                modifier = Modifier.testTag("reset_feed_filters_button")
                            ) {
                                Text("Reset")
                            }
                        }
                    }

                    // Expandable sorting & filtering panel: College, Intake, Cadet/Ex-cadet, Tags
                    if (showFilters) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "Filter by Status (Cadet / Ex-cadet)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GeajaoConstants.STATUS_FILTER_OPTIONS.forEach { st ->
                                FilterChip(
                                    selected = selectedStatusFilter == st,
                                    onClick = { selectedStatusFilter = st },
                                    label = { Text(st) },
                                    modifier = Modifier.testTag("feed_status_filter_${st.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "Filter by College (CCR – JGCC)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedCollegeFilter == "ALL",
                                onClick = { selectedCollegeFilter = "ALL" },
                                label = { Text("All") },
                                modifier = Modifier.testTag("feed_college_filter_ALL")
                            )
                            GeajaoConstants.CADET_COLLEGES.forEach { college ->
                                FilterChip(
                                    selected = selectedCollegeFilter == college,
                                    onClick = {
                                        selectedCollegeFilter = if (selectedCollegeFilter == college) "ALL" else college
                                    },
                                    label = { Text(college) },
                                    modifier = Modifier.testTag("feed_college_filter_$college")
                                )
                            }
                        }

                        if (availableIntakes.isNotEmpty()) {
                            Text(
                                text = "Filter by Intake / Batch",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedIntakeFilter == "ALL",
                                    onClick = { selectedIntakeFilter = "ALL" },
                                    label = { Text("All Intakes") }
                                )
                                availableIntakes.forEach { intake ->
                                    FilterChip(
                                        selected = selectedIntakeFilter.equals(intake, ignoreCase = true),
                                        onClick = {
                                            selectedIntakeFilter = if (selectedIntakeFilter.equals(intake, ignoreCase = true)) "ALL" else intake
                                        },
                                        label = { Text(intake) }
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Filter by #Tag",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedTagFilter == "ALL",
                                onClick = { selectedTagFilter = "ALL" },
                                label = { Text("All Tags") }
                            )
                            GeajaoConstants.FEED_TRENDING_TAGS.forEach { tag ->
                                FilterChip(
                                    selected = selectedTagFilter.equals(tag, ignoreCase = true),
                                    onClick = {
                                        selectedTagFilter = if (selectedTagFilter.equals(tag, ignoreCase = true)) "ALL" else tag
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(13.dp))
                                    },
                                    label = { Text("#$tag") }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Posts Stream
        when (feedPostsState) {
            is UiState.Loading -> {
                item {
                    GeajaoShimmerFeedSkeleton(count = 3)
                }
            }
            is UiState.Error -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = feedPostsState.message,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            is UiState.Success -> {
                val baseSorted = when (selectedFeedTab) {
                    "Trending" -> feedPostsState.data.sortedByDescending {
                        (it.likesCount * 3L) + (it.commentsCount * 4L) + (it.sharesCount * 5L) + it.viewsCount
                    }
                    "Most Commented" -> feedPostsState.data.sortedByDescending { it.commentsCount }
                    "Most Shared" -> feedPostsState.data.sortedByDescending { it.sharesCount }
                    "Friends" -> feedPostsState.data.filter { post ->
                        acceptedFriendUids.contains(post.authorId) || post.authorId == currentUserId
                    }
                    else -> feedPostsState.data.sortedByDescending { it.createdAt?.seconds ?: 0L }
                }

                val q = searchQuery.trim().removePrefix("#").lowercase()
                val displayedPosts = baseSorted.filter { post ->
                    val authorProfile = cadetByUid[post.authorId]
                    val resolvedCollege = post.authorCollege.ifBlank {
                        authorProfile?.cadetCollege
                            ?: GeajaoConstants.normalizeCadetCollege(post.authorBatch.substringBefore("•").trim())
                    }
                    val resolvedIntake = post.authorIntake.ifBlank {
                        authorProfile?.batchYear.orEmpty().ifBlank {
                            post.authorBatch.substringAfter("•", "").trim()
                        }
                    }
                    val resolvedStatus = post.authorCadetStatus.ifBlank {
                        when {
                            post.authorBadge.contains(GeajaoConstants.BADGE_EX_CADET, ignoreCase = true) -> GeajaoConstants.BADGE_EX_CADET
                            authorProfile?.cadetStatusBadge == GeajaoConstants.BADGE_EX_CADET -> GeajaoConstants.BADGE_EX_CADET
                            else -> GeajaoConstants.BADGE_CADET
                        }
                    }

                    val matchesCollege = selectedCollegeFilter == "ALL" ||
                        resolvedCollege.equals(selectedCollegeFilter, ignoreCase = true) ||
                        post.content.contains("#$selectedCollegeFilter", ignoreCase = true)

                    val matchesIntake = selectedIntakeFilter == "ALL" ||
                        resolvedIntake.equals(selectedIntakeFilter, ignoreCase = true) ||
                        post.content.contains("#$selectedIntakeFilter", ignoreCase = true)

                    val matchesStatus = selectedStatusFilter == "All" ||
                        resolvedStatus.equals(selectedStatusFilter, ignoreCase = true) ||
                        post.authorBadge.contains(selectedStatusFilter, ignoreCase = true)

                    val matchesTag = selectedTagFilter == "ALL" ||
                        post.category.equals(selectedTagFilter, ignoreCase = true) ||
                        post.mentions.any { it.equals(selectedTagFilter, ignoreCase = true) } ||
                        post.content.contains("#$selectedTagFilter", ignoreCase = true)

                    val matchesQuery = q.isBlank() ||
                        post.content.lowercase().contains(q) ||
                        post.authorName.lowercase().contains(q) ||
                        resolvedCollege.lowercase().contains(q) ||
                        resolvedIntake.lowercase().contains(q) ||
                        post.category.lowercase().contains(q)

                    matchesCollege && matchesIntake && matchesStatus && matchesTag && matchesQuery
                }

                if (displayedPosts.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Group,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "No matching posts yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap the + button below to create a post or adjust your filters.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (selectedFeedTab == "Friends") {
                                    OutlinedButton(onClick = onOpenFriendsPage) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Find Friends")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(displayedPosts, key = { it.id }) { post ->
                        val authorProfile = if (post.authorId == currentUserId) currentProfile else cadetByUid[post.authorId]
                        val authorAllBadges = remember(post.authorId, post.authorBadge, authorProfile, myBadgesList, currentUserId, bestPlayerUids) {
                            val base = if (post.authorId == currentUserId) {
                                (myBadgesList + post.authorBadge.split(",")).map { it.trim() }.filter { it.isNotBlank() }
                            } else {
                                (authorProfile?.allEffectiveBadges.orEmpty() + post.authorBadge.split(","))
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                            }
                            if (bestPlayerUids.contains(post.authorId)) {
                                (base + GeajaoConstants.BADGE_BEST_PLAYER).distinct()
                            } else {
                                base.distinct()
                            }
                        }
                        val resolvedCollege = post.authorCollege.ifBlank {
                            authorProfile?.cadetCollege
                                ?: GeajaoConstants.normalizeCadetCollege(post.authorBatch.substringBefore("•").trim())
                        }
                        val resolvedIntake = post.authorIntake.ifBlank {
                            authorProfile?.batchYear.orEmpty().ifBlank {
                                post.authorBatch.substringAfter("•", "").trim()
                            }
                        }
                        val canDelete = post.authorId == currentUserId || canModeratePosts
                        val isTopTrending = selectedFeedTab == "Trending" ||
                            ((post.likesCount * 3L) + (post.commentsCount * 4L) + (post.sharesCount * 5L) >= 8L)

                        SkeletonHandoffContainer(
                            isLoading = false,
                            animateOnEnter = false,
                            skeletonContent = { GeajaoShimmerFeedSkeleton(count = 1) }
                        ) {
                            FeedPostCard(
                                post = post,
                                authorBadges = authorAllBadges,
                                authorCollege = resolvedCollege,
                                authorIntake = resolvedIntake,
                                authorAvatarBase64 = authorProfile?.avatarImageBase64.orEmpty(),
                                isTrendingHighlight = isTopTrending,
                                currentUserId = currentUserId,
                                canDelete = canDelete,
                                onSelectTag = { clickedTag -> selectedTagFilter = clickedTag },
                                onSalute = { onToggleSalute(post) },
                                onOpenComments = { onOpenComments(post.id) },
                                onOpenShare = { postForShareDialog = post },
                                onRequestDelete = { postPendingDelete = post }
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showWeatherDialog) {
        WeatherEffectControlDialog(
            weather = liveWeather,
            activeCondition = activeWeatherCondition,
            overrideCondition = overrideWeather,
            isEffectsEnabled = isWeatherEffectsEnabled,
            isLoading = isWeatherLoading,
            isDark = isDarkMode,
            onToggleEffects = { enabled ->
                WeatherPreferences.setWeatherEffectsEnabled(context, enabled)
            },
            onSelectOverride = { selected ->
                WeatherPreferences.setOverrideCondition(context, selected)
            },
            onRefreshLiveWeather = {
                weatherScope.launch {
                    val (region, lat, lon) = RegionalWeatherService.resolveCoordinatesForRegion(
                        context = context,
                        savedDistrictName = currentProfile?.currentDistrict.orEmpty(),
                        savedLat = currentProfile?.latitude,
                        savedLon = currentProfile?.longitude
                    )
                    RegionalWeatherService.fetchRegionalWeatherIfNeeded(
                        context = context,
                        regionName = region,
                        latitude = lat,
                        longitude = lon,
                        forceRefresh = true
                    )
                }
            },
            onDismiss = { showWeatherDialog = false }
        )
    }

    // Delete Confirmation Dialog (02. Hold to Confirm left-to-right fill)
    postPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { postPendingDelete = null },
            title = { Text("Delete Post?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Hold the button below to permanently remove this post from the feed.")
                    HoldToConfirmDeleteButton(
                        label = "Hold to delete",
                        onConfirmed = {
                            onDeletePost(target)
                            postPendingDelete = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_delete_post_button")
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { postPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Real-time Comments Dialog
    val commentTargetPost = allPosts.firstOrNull { it.id == activeCommentPostId }
    if (commentTargetPost != null) {
        CommentsDialog(
            post = commentTargetPost,
            comments = activePostComments,
            currentUserId = currentUserId,
            canModerate = canModeratePosts,
            onDismiss = { onOpenComments(null) },
            onAddComment = { text -> onAddComment(commentTargetPost, text) },
            onDeleteComment = { commentId -> onDeleteComment(commentTargetPost, commentId) }
        )
    }

    // Real Share Dialog (External + Copy + Internal Sorted Share)
    postForShareDialog?.let { targetPost ->
        SharePostDialog(
            post = targetPost,
            availableIntakes = availableIntakes,
            defaultCollege = myCollege,
            defaultIntake = myIntake,
            onDismiss = { postForShareDialog = null },
            onShareExternal = {
                val formatted = buildString {
                    append("${targetPost.authorName}")
                    if (targetPost.authorCollege.isNotBlank()) append(" (${targetPost.authorCollege})")
                    append(" on Geajao:\n\n")
                    append(targetPost.content)
                    if (targetPost.category.isNotBlank()) append("\n\n#${targetPost.category}")
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, formatted)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Post"))
                onRecordExternalShare(targetPost)
                postForShareDialog = null
            },
            onCopyText = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("Geajao Post", targetPost.content))
                onRecordExternalShare(targetPost)
                postForShareDialog = null
            },
            onShareInternally = { college, intake, status, note ->
                onSharePostInternally(targetPost, college, intake, status, note)
                postForShareDialog = null
            }
        )
    }
}

@Composable
private fun ActiveFilterChip(label: String, onClear: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.clickable { onClear() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove filter",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedPostCard(
    post: FeedPost,
    authorBadges: List<String>,
    authorCollege: String,
    authorIntake: String,
    authorAvatarBase64: String,
    isTrendingHighlight: Boolean,
    currentUserId: String,
    canDelete: Boolean,
    onSelectTag: (String) -> Unit,
    onSalute: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenShare: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val isLiked = post.likedByUids.contains(currentUserId)
    val dateStr = remember(post.createdAt) {
        val date = post.createdAt?.toDate()
        if (date != null) {
            SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()).format(date)
        } else {
            "Just now"
        }
    }
    val tagLabel = post.category.ifBlank { "General" }.removePrefix("#")

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)),
        border = BorderStroke(
            1.dp,
            if (isTrendingHighlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feed_post_card_${post.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Shared banner if reposted
            if (post.sharedFromPostId.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Shared",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = buildString {
                                append("Shared from ${post.sharedFromAuthorName.ifBlank { "Cadet" }}")
                                if (post.sharedTargetLabel.isNotBlank()) append(" • ${post.sharedTargetLabel}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CadetAvatarCircle(
                    displayName = post.authorName,
                    badge = authorBadges.firstOrNull() ?: post.authorBadge,
                    avatarBase64 = authorAvatarBase64
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            if (authorCollege.isNotBlank()) append("$authorCollege • ")
                            if (authorIntake.isNotBlank()) append("$authorIntake • ")
                            append(dateStr)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isTrendingHighlight) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Trending",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "TOP",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (canDelete) {
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier.testTag("delete_post_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Post",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Badges + College + Intake + Topic Tag
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CadetRoleBadgePill(
                    badge = post.authorBadge,
                    additionalBadges = authorBadges
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable { onSelectTag(tagLabel) }
                ) {
                    Text(
                        text = "#$tagLabel",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Post Body with clickable #mentions highlighted in Blue
            MentionablePostText(
                text = post.content,
                onMentionClick = onSelectTag
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Action Bar (48.dp touch targets via padding & min height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 10. Liquid Heart: fills from bottom to top with a sloshing wave
                LiquidHeartButton(
                    liked = isLiked,
                    count = post.likesCount.toInt(),
                    onClick = onSalute,
                    modifier = Modifier.testTag("salute_post_button_${post.id}")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenComments() }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("comment_post_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = "Comments",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${post.commentsCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenShare() }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("share_post_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${post.sharesCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun MentionablePostText(
    text: String,
    onMentionClick: (String) -> Unit
) {
    val mentionColor = MaterialTheme.colorScheme.primary
    val bodyColor = MaterialTheme.colorScheme.onSurface
    val regex = remember { Regex("#([A-Za-z0-9_\\-]{1,32})") }
    val annotated = remember(text, mentionColor, bodyColor) {
        buildAnnotatedString {
            var lastIdx = 0
            regex.findAll(text).forEach { match ->
                if (match.range.first > lastIdx) {
                    withStyle(SpanStyle(color = bodyColor)) {
                        append(text.substring(lastIdx, match.range.first))
                    }
                }
                val tag = match.groupValues[1]
                pushStringAnnotation(tag = "MENTION", annotation = tag)
                withStyle(SpanStyle(color = mentionColor, fontWeight = FontWeight.SemiBold)) {
                    append(match.value)
                }
                pop()
                lastIdx = match.range.last + 1
            }
            if (lastIdx < text.length) {
                withStyle(SpanStyle(color = bodyColor)) {
                    append(text.substring(lastIdx))
                }
            }
        }
    }

    ClickableText(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge,
        onClick = { offset ->
            annotated.getStringAnnotations(tag = "MENTION", start = offset, end = offset)
                .firstOrNull()
                ?.let { ann -> onMentionClick(ann.item) }
        }
    )
}

@Composable
private fun CommentsDialog(
    post: FeedPost,
    comments: List<PostComment>,
    currentUserId: String,
    canModerate: Boolean,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    var commentDraft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Comments (${comments.size})", fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Comments")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (comments.isEmpty()) {
                    Text(
                        text = "No comments yet. Be the first to reply!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${comment.authorName} • ${comment.authorCollege}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = comment.content,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (comment.authorId == currentUserId || canModerate) {
                                        IconButton(onClick = { onDeleteComment(comment.id) }) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Comment",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick # mention chips inside comment box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("CCR", "BCC", "FCC", "Cadet", "Ex-cadet").forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.clickable {
                                val sep = if (commentDraft.isBlank() || commentDraft.endsWith(" ")) "" else " "
                                commentDraft = "$commentDraft$sep#$tag "
                            }
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { commentDraft = it },
                    placeholder = { Text("Write a comment (supports #mention)...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comment_input_field")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = commentDraft.trim()
                    if (trimmed.isNotEmpty()) {
                        onAddComment(trimmed)
                        commentDraft = ""
                    }
                },
                enabled = commentDraft.isNotBlank(),
                modifier = Modifier.testTag("submit_comment_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Post")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun SharePostDialog(
    post: FeedPost,
    availableIntakes: List<String>,
    defaultCollege: String,
    defaultIntake: String,
    onDismiss: () -> Unit,
    onShareExternal: () -> Unit,
    onCopyText: () -> Unit,
    onShareInternally: (college: String, intake: String, status: String, note: String) -> Unit
) {
    var shareCollege by remember { mutableStateOf("ALL") }
    var shareIntake by remember { mutableStateOf("ALL") }
    var shareStatus by remember { mutableStateOf("All") }
    var shareNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Post", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onShareExternal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_external_button")
                    ) {
                        Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apps")
                    }
                    OutlinedButton(
                        onClick = onCopyText,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_copy_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Share to Geajao Feed (choose sorting target)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text("Target College", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = shareCollege == "ALL",
                        onClick = { shareCollege = "ALL" },
                        label = { Text("All") }
                    )
                    GeajaoConstants.CADET_COLLEGES.forEach { clg ->
                        FilterChip(
                            selected = shareCollege == clg,
                            onClick = { shareCollege = clg },
                            label = { Text(clg) }
                        )
                    }
                }

                Text("Target Status", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GeajaoConstants.STATUS_FILTER_OPTIONS.forEach { st ->
                        FilterChip(
                            selected = shareStatus == st,
                            onClick = { shareStatus = st },
                            label = { Text(st) }
                        )
                    }
                }

                if (availableIntakes.isNotEmpty() || defaultIntake.isNotBlank()) {
                    val intakeChoices = (listOfNotNull(defaultIntake.takeIf { it.isNotBlank() }) + availableIntakes).distinct()
                    Text("Target Intake", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = shareIntake == "ALL",
                            onClick = { shareIntake = "ALL" },
                            label = { Text("All") }
                        )
                        intakeChoices.forEach { intake ->
                            FilterChip(
                                selected = shareIntake == intake,
                                onClick = { shareIntake = intake },
                                label = { Text(intake) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = shareNote,
                    onValueChange = { shareNote = it },
                    placeholder = { Text("Add an optional note...") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onShareInternally(shareCollege, shareIntake, shareStatus, shareNote) },
                modifier = Modifier.testTag("share_internally_confirm_button")
            ) {
                Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Repost")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
