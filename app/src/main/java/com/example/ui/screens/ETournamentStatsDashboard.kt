package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CadetMatchHistoryEntry
import com.example.data.model.CadetTournamentStats
import com.example.data.model.CollegeStandingRow
import com.example.data.model.GameAggregateStats
import com.example.data.model.GeajaoConstants
import com.example.data.model.TournamentAward
import com.example.data.model.TournamentFixture
import com.example.data.model.TournamentGame
import com.example.data.model.TournamentRegistration
import com.example.data.model.TournamentStanding
import com.example.ui.components.ExpandingSearchPill
import com.example.ui.components.TabPillGlideRow
import com.example.ui.theme.AmberHonor
import com.example.ui.theme.CrimsonHonor
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GeajaoBluePrimary
import com.example.ui.theme.GeajaoSkyAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.roundToInt

enum class TournamentStatsSort(val label: String) {
    RATING("Rating"),
    WIN_RATE("Win %"),
    WL_RATIO("W/L Ratio"),
    MATCHES("Matches")
}

/**
 * Adds all sections of the detailed E-Tournament statistics dashboard directly into
 * the parent LazyColumn so scrolling stays unified and silky-smooth on mobile screens.
 */
fun LazyListScope.tournamentStatsDashboardItems(
    selectedGame: TournamentGame,
    registrations: List<TournamentRegistration>,
    standings: List<TournamentStanding>,
    fixtures: List<TournamentFixture>,
    awards: List<TournamentAward>,
    showOverallScope: Boolean,
    onToggleOverallScope: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedSort: TournamentStatsSort,
    onSelectSort: (TournamentStatsSort) -> Unit,
    expandedPlayerKey: String?,
    onToggleExpandPlayer: (String) -> Unit
) {
    val activeGameId: String? = if (showOverallScope) null else selectedGame.id
    val scopeTitle = if (showOverallScope) "All 3 Games" else selectedGame.displayName

    val allCadetStats = GeajaoConstants.computeCadetTournamentStats(
        gameId = activeGameId,
        registrations = registrations,
        standings = standings,
        fixtures = fixtures,
        awards = awards
    )
    val aggregate = GeajaoConstants.computeGameAggregateStats(
        gameId = activeGameId,
        registrations = registrations,
        standings = standings,
        fixtures = fixtures,
        cadetStats = allCadetStats
    )
    val collegeRows = GeajaoConstants.aggregateCollegeStandings(
        if (activeGameId == null) standings else standings.filter { it.gameId == activeGameId }
    )

    val q = searchQuery.trim().lowercase()
    val filteredStats = allCadetStats
        .filter { row ->
            q.isBlank() ||
                row.playerName.lowercase().contains(q) ||
                row.inGameName.lowercase().contains(q) ||
                row.college.lowercase().contains(q) ||
                row.intake.lowercase().contains(q)
        }
        .let { rows ->
            when (selectedSort) {
                TournamentStatsSort.RATING -> rows.sortedWith(
                    compareByDescending<CadetTournamentStats> { it.performanceScore }
                        .thenByDescending { it.points }
                        .thenBy { it.playerName }
                )
                TournamentStatsSort.WIN_RATE -> rows.sortedWith(
                    compareByDescending<CadetTournamentStats> { it.winRatePct }
                        .thenByDescending { it.won }
                        .thenBy { it.playerName }
                )
                TournamentStatsSort.WL_RATIO -> rows.sortedWith(
                    compareByDescending<CadetTournamentStats> { it.winLossRatio }
                        .thenByDescending { it.won }
                        .thenBy { it.playerName }
                )
                TournamentStatsSort.MATCHES -> rows.sortedWith(
                    compareByDescending<CadetTournamentStats> { it.matchesPlayed }
                        .thenByDescending { it.points }
                        .thenBy { it.playerName }
                )
            }
        }

    // 1. Scope Toggle + KPI Summary Header
    item(key = "stats_header_kpis") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TabPillGlideRow(
                options = listOf(selectedGame.displayName, "All 3 Games"),
                selectedIndex = if (showOverallScope) 1 else 0,
                onSelect = { idx -> onToggleOverallScope(idx == 1) },
                scrollable = false,
                testTagPrefix = "stats_scope_tab"
            )
            StatsKpiGrid(scopeTitle = scopeTitle, aggregate = aggregate)
        }
    }

    // 2. Animated Win / Draw / Loss Donut Chart
    item(key = "stats_wdl_donut") {
        OutcomeDistributionCard(scopeTitle = scopeTitle, aggregate = aggregate)
    }

    // 3. College Win-Rate Comparison Bars
    if (collegeRows.isNotEmpty()) {
        item(key = "stats_college_comparison") {
            CollegeWinRateComparisonCard(scopeTitle = scopeTitle, rows = collegeRows)
        }
    }

    // 4. Search & Sort Header for Registered Cadet Metrics
    item(key = "stats_players_filter_bar") {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stats_filter_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Registered Cadet Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredStats.size} player(s) • Tap any cadet for match history",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ExpandingSearchPill(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        placeholder = "Search cadet or college...",
                        shortcutLabel = "IGN"
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TournamentStatsSort.entries.forEach { sortOption ->
                        FilterChip(
                            selected = selectedSort == sortOption,
                            onClick = { onSelectSort(sortOption) },
                            label = { Text(sortOption.label) },
                            modifier = Modifier.testTag("stats_sort_${sortOption.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }

    // 5. Individual Registered Cadet Stat Cards
    if (filteredStats.isEmpty()) {
        item(key = "stats_empty_state") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Assessment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = if (q.isNotBlank()) "No cadets match \"$searchQuery\"" else "No tournament data yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Register players and record match results in the Game Mod panel to unlock live analytics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        items(filteredStats, key = { "stat_${activeGameId ?: "ALL"}_${it.playerKey}_${it.playerName}" }) { stat ->
            val rank = filteredStats.indexOf(stat) + 1
            val isExpanded = expandedPlayerKey == stat.playerKey
            CadetPerformanceStatsCard(
                rank = rank,
                stat = stat,
                showGameTag = showOverallScope,
                expanded = isExpanded,
                onToggleExpand = { onToggleExpandPlayer(stat.playerKey) }
            )
        }
    }
}

@Composable
private fun StatsKpiGrid(
    scopeTitle: String,
    aggregate: GameAggregateStats
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatsKpiTile(
                label = "Registered Cadets",
                value = "${aggregate.totalRegistered}",
                sub = "Leader: ${aggregate.topCollege}",
                icon = Icons.Default.Groups,
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            StatsKpiTile(
                label = "Matches Recorded",
                value = "${aggregate.totalMatchesPlayed}",
                sub = "${aggregate.completedFixtures}/${aggregate.totalFixtures} fixtures done",
                icon = Icons.Default.SportsScore,
                accent = GeajaoSkyAccent,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatsKpiTile(
                label = "Avg Win Rate",
                value = "${aggregate.avgWinRatePct.roundToInt()}%",
                sub = if (aggregate.liveFixtures > 0) "${aggregate.liveFixtures} live now" else scopeTitle,
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                accent = EmeraldVerified,
                modifier = Modifier.weight(1f)
            )
            StatsKpiTile(
                label = "Avg PTS / Match",
                value = String.format(Locale.US, "%.2f", aggregate.avgPointsPerMatch),
                sub = "Top: ${aggregate.topPlayerName}",
                icon = Icons.Default.EmojiEvents,
                accent = AmberHonor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatsKpiTile(
    label: String,
    value: String,
    sub: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Box(
                        modifier = Modifier.padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OutcomeDistributionCard(
    scopeTitle: String,
    aggregate: GameAggregateStats
) {
    val total = (aggregate.totalWins + aggregate.totalDraws + aggregate.totalLosses)
    val winFrac = if (total > 0) aggregate.totalWins.toFloat() / total else 0f
    val drawFrac = if (total > 0) aggregate.totalDraws.toFloat() / total else 0f
    val lossFrac = if (total > 0) aggregate.totalLosses.toFloat() / total else 0f

    val sweepProgress = remember(scopeTitle, total) { Animatable(0f) }
    LaunchedEffect(scopeTitle, total) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_wdl_donut_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Outcome Distribution • $scopeTitle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val strokePx = 14.dp.toPx()
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        if (total > 0) {
                            val p = sweepProgress.value
                            var start = -90f
                            val winSweep = winFrac * 360f * p
                            if (winSweep > 0.5f) {
                                drawArc(
                                    color = EmeraldVerified,
                                    startAngle = start,
                                    sweepAngle = winSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                                start += winSweep
                            }
                            val drawSweep = drawFrac * 360f * p
                            if (drawSweep > 0.5f) {
                                drawArc(
                                    color = AmberHonor,
                                    startAngle = start,
                                    sweepAngle = drawSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                                start += drawSweep
                            }
                            val lossSweep = lossFrac * 360f * p
                            if (lossSweep > 0.5f) {
                                drawArc(
                                    color = CrimsonHonor,
                                    startAngle = start,
                                    sweepAngle = lossSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(winFrac * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = EmeraldVerified
                        )
                        Text(
                            text = "Win Rate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutcomeBarLegend("Wins", aggregate.totalWins, winFrac * sweepProgress.value, EmeraldVerified)
                    OutcomeBarLegend("Draws", aggregate.totalDraws, drawFrac * sweepProgress.value, AmberHonor)
                    OutcomeBarLegend("Losses", aggregate.totalLosses, lossFrac * sweepProgress.value, CrimsonHonor)
                }
            }
        }
    }
}

@Composable
private fun OutcomeBarLegend(
    label: String,
    count: Int,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$count (${(fraction * 100f).roundToInt()}%)",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = color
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
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
private fun CollegeWinRateComparisonCard(
    scopeTitle: String,
    rows: List<CollegeStandingRow>
) {
    val progress = remember(scopeTitle, rows.size) { Animatable(0f) }
    LaunchedEffect(scopeTitle, rows.size) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_college_bars_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "College Win-Rate Comparison",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            rows.take(6).forEach { row ->
                val played = row.matchesPlayed.coerceAtLeast(row.won + row.drew + row.lost)
                val winRate = if (played > 0) row.won.toFloat() / played.toFloat() else 0f
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${row.college} • ${row.playersCount} cadet(s)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(winRate * 100f).roundToInt()}% W • ${row.points} pts",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((winRate * progress.value).coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(GeajaoBluePrimary, GeajaoSkyAccent)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CadetPerformanceStatsCard(
    rank: Int,
    stat: CadetTournamentStats,
    showGameTag: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val scoreColor = when {
        stat.matchesPlayed == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        stat.performanceScore >= 80 -> EmeraldVerified
        stat.performanceScore >= 60 -> MaterialTheme.colorScheme.primary
        stat.performanceScore >= 45 -> AmberHonor
        else -> CrimsonHonor
    }
    val ringTrackColor = MaterialTheme.colorScheme.surfaceVariant
    val totalWdl = (stat.won + stat.drew + stat.lost).coerceAtLeast(1)
    val ratioLabel = when {
        stat.lost > 0 -> String.format(Locale.US, "%.2f", stat.winLossRatio)
        stat.won > 0 -> "${stat.won}.00"
        else -> "0.00"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .clickable { onToggleExpand() }
            .testTag("cadet_stat_card_${stat.playerName.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row with Rank, Name/College, and Performance Score Ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (rank <= 3) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = stat.playerName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (stat.awardCount > 0) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Best Player Award",
                                tint = AmberHonor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(stat.college)
                            if (stat.intake.isNotBlank()) append(" • ${stat.intake}")
                            if (stat.inGameName.isNotBlank()) append(" • IGN: ${stat.inGameName}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Performance Score Gauge
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(48.dp)) {
                        val stroke = 4.5.dp.toPx()
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        val offset = Offset(stroke / 2f, stroke / 2f)
                        drawArc(
                            color = ringTrackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = offset,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = scoreColor,
                            startAngle = -90f,
                            sweepAngle = (stat.performanceScore / 100f).coerceIn(0f, 1f) * 360f,
                            useCenter = false,
                            topLeft = offset,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${stat.performanceScore}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor
                    )
                }
            }

            // Stacked Win / Draw / Loss Visual Ratio Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (stat.matchesPlayed > 0) {
                    if (stat.won > 0) {
                        Box(
                            modifier = Modifier
                                .weight(stat.won.toFloat() / totalWdl)
                                .fillMaxHeight()
                                .background(EmeraldVerified)
                        )
                    }
                    if (stat.drew > 0) {
                        Box(
                            modifier = Modifier
                                .weight(stat.drew.toFloat() / totalWdl)
                                .fillMaxHeight()
                                .background(AmberHonor)
                        )
                    }
                    if (stat.lost > 0) {
                        Box(
                            modifier = Modifier
                                .weight(stat.lost.toFloat() / totalWdl)
                                .fillMaxHeight()
                                .background(CrimsonHonor)
                        )
                    }
                }
            }

            // Key Metrics Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniMetric("Record", "${stat.won}W-${stat.drew}D-${stat.lost}L")
                MiniMetric("Win %", "${stat.winRatePct.roundToInt()}%", EmeraldVerified)
                MiniMetric("W/L Ratio", ratioLabel, MaterialTheme.colorScheme.primary)
                MiniMetric("PPM", String.format(Locale.US, "%.2f", stat.pointsPerMatch))
                MiniMetric("Tier", stat.tierLabel, scoreColor)
            }

            // Form Streak & Expand Affordance
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Form:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (stat.recentForm.isEmpty()) {
                        Text(
                            text = "No completed fixtures",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        stat.recentForm.forEach { res ->
                            val chipColor = when (res) {
                                "W" -> EmeraldVerified
                                "D" -> AmberHonor
                                else -> CrimsonHonor
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = chipColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = res,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = chipColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (stat.currentStreakLabel != "—") {
                            Spacer(modifier = Modifier.width(2.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = "Streak",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = stat.currentStreakLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse match history" else "Expand match history",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Expandable Full Match History & Score Margin Detail
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniMetric("Scored", "${stat.scoreFor}", EmeraldVerified)
                        MiniMetric("Conceded", "${stat.scoreAgainst}", CrimsonHonor)
                        MiniMetric(
                            "Diff",
                            if (stat.scoreDiff > 0) "+${stat.scoreDiff}" else "${stat.scoreDiff}",
                            if (stat.scoreDiff >= 0) EmeraldVerified else CrimsonHonor
                        )
                        MiniMetric("Points", "${stat.points}", MaterialTheme.colorScheme.primary)
                        MiniMetric("Awards", "${stat.awardCount}", AmberHonor)
                    }

                    Text(
                        text = "Match History (${stat.matchHistory.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )

                    if (stat.matchHistory.isEmpty()) {
                        Text(
                            text = "No fixtures recorded for ${stat.playerName} yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        stat.matchHistory.forEach { entry ->
                            MatchHistoryRow(entry = entry, showGameTag = showGameTag)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun MatchHistoryRow(
    entry: CadetMatchHistoryEntry,
    showGameTag: Boolean
) {
    val outcomeColor = when (entry.outcome) {
        "W" -> EmeraldVerified
        "D" -> AmberHonor
        "L" -> CrimsonHonor
        "LIVE" -> CrimsonHonor
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = outcomeColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = entry.outcome,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = outcomeColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "vs ${entry.opponentName} (${entry.opponentCollege})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (showGameTag) {
                            append(TournamentGame.fromId(entry.gameId).shortCode)
                            append(" • ")
                        }
                        append(entry.roundLabel)
                        if (entry.scheduleText.isNotBlank()) append(" • ${entry.scheduleText}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (entry.status == "UPCOMING") "VS" else "${entry.myScore} - ${entry.opponentScore}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
