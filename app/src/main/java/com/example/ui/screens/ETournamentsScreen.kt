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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AwardPeriod
import com.example.data.model.CadetProfile
import com.example.data.model.CollegeStandingRow
import com.example.data.model.GeajaoConstants
import com.example.data.model.TournamentAward
import com.example.data.model.TournamentFixture
import com.example.data.model.TournamentGame
import com.example.data.model.TournamentRegistration
import com.example.data.model.TournamentStanding
import com.example.ui.components.ETournamentsIntroOverlay
import com.example.ui.components.HoldToConfirmDeleteButton
import com.example.ui.components.SnowGlobeToggleSwitch
import com.example.ui.components.TabPillGlideRow
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberHonor
import com.example.ui.theme.CrimsonHonor
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.geajaoPrimaryBlueGradient

private enum class TournamentViewTab(val label: String) {
    STANDINGS("Standings"),
    STATS("Stats"),
    FIXTURES("Fixtures"),
    AWARDS("Best Players"),
    COLLEGES("Colleges")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ETournamentsScreen(
    currentUserId: String,
    currentProfile: CadetProfile?,
    allCadets: List<CadetProfile> = emptyList(),
    isGameModUnlocked: Boolean,
    registrations: List<TournamentRegistration>,
    standings: List<TournamentStanding>,
    fixtures: List<TournamentFixture>,
    awards: List<TournamentAward>,
    onUnlockGameMod: (String, (Boolean) -> Unit) -> Unit,
    onLockGameMod: () -> Unit,
    onRegisterPlayer: (
        gameId: String,
        playerName: String,
        inGameName: String,
        inGameUid: String,
        college: String,
        intake: String
    ) -> Unit,
    onDeleteRegistration: (String) -> Unit,
    onResignPlayer: (regId: String, gameId: String) -> Unit = { regId, _ -> onDeleteRegistration(regId) },
    onUpsertStanding: (
        standingId: String?,
        gameId: String,
        playerId: String,
        playerName: String,
        inGameName: String,
        college: String,
        matchesPlayed: Int,
        won: Int,
        lost: Int,
        drew: Int
    ) -> Unit,
    onDeleteStanding: (String) -> Unit,
    onUpsertFixture: (
        fixtureId: String?,
        gameId: String,
        roundLabel: String,
        playerA: String,
        collegeA: String,
        playerB: String,
        collegeB: String,
        scoreA: Int,
        scoreB: Int,
        scheduleText: String,
        status: String
    ) -> Unit,
    onDeleteFixture: (String) -> Unit,
    onUpsertAward: (
        scopeId: String,
        period: String,
        playerName: String,
        playerId: String,
        college: String,
        note: String
    ) -> Unit
) {
    var selectedGame by remember { mutableStateOf(TournamentGame.FREE_FIRE) }
    var selectedSubTab by remember { mutableStateOf(TournamentViewTab.STANDINGS) }
    var isModPanelVisible by remember { mutableStateOf(false) }

    // 3-tap secret Game Mod unlock on E-Tournaments logo
    var titleTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableStateOf(0L) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    // Dialog states
    var showRegisterDialog by remember { mutableStateOf(false) }
    var regPendingResign by remember { mutableStateOf<TournamentRegistration?>(null) }
    var showTourneyIntro by remember { mutableStateOf(true) }
    var editingStanding by remember { mutableStateOf<TournamentStanding?>(null) }
    var showAddStandingDialog by remember { mutableStateOf(false) }
    var editingFixture by remember { mutableStateOf<TournamentFixture?>(null) }
    var showAddFixtureDialog by remember { mutableStateOf(false) }
    var showAutoFixtureDialog by remember { mutableStateOf(false) }
    var editingAwardTarget by remember { mutableStateOf<Pair<String, AwardPeriod>?>(null) }

    // Detailed Statistics Dashboard state
    var statsOverallScope by remember { mutableStateOf(false) }
    var statsSearchQuery by remember { mutableStateOf("") }
    var statsSelectedSort by remember { mutableStateOf(TournamentStatsSort.RATING) }
    var expandedStatPlayerKey by remember { mutableStateOf<String?>(null) }

    val gameRegistrations = remember(registrations, selectedGame) {
        registrations.filter { it.gameId == selectedGame.id && it.status != "REMOVED" }
    }
    val gameStandings = remember(standings, selectedGame) {
        standings.filter { it.gameId == selectedGame.id }
            .sortedWith(
                compareByDescending<TournamentStanding> { it.computedPoints }
                    .thenByDescending { it.won }
                    .thenBy { it.lost }
                    .thenBy { it.playerName }
            )
    }
    val gameFixtures = remember(fixtures, selectedGame) {
        fixtures.filter { it.gameId == selectedGame.id }
    }
    val gameCollegePositions = remember(gameStandings) {
        GeajaoConstants.aggregateCollegeStandings(gameStandings)
    }
    val overallCollegePositions = remember(standings) {
        GeajaoConstants.aggregateCollegeStandings(standings)
    }
    val myRegistrationForGame = remember(gameRegistrations, currentUserId) {
        gameRegistrations.firstOrNull { it.userId == currentUserId }
    }
    val isSelectedGameInProgress = remember(selectedGame, gameFixtures, gameStandings) {
        GeajaoConstants.isTournamentInProgress(selectedGame.id, gameFixtures, gameStandings)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("etournaments_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Blue Gradient Header (Tap E-Tournaments logo 3 times for Game Mod PIN DiH1t)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(geajaoPrimaryBlueGradient())
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        val now = System.currentTimeMillis()
                                        if (now - lastTapMs > 3000L) {
                                            titleTapCount = 1
                                        } else {
                                            titleTapCount += 1
                                        }
                                        lastTapMs = now
                                        if (titleTapCount >= GeajaoConstants.GAME_MOD_TAP_THRESHOLD) {
                                            titleTapCount = 0
                                            if (isGameModUnlocked) {
                                                isModPanelVisible = !isModPanelVisible
                                            } else {
                                                pinInput = ""
                                                pinError = null
                                                showPinDialog = true
                                            }
                                        }
                                    }
                                    .testTag("etournaments_logo_tap_target")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = "E-Tournaments",
                                        tint = Color.White
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "E-Tournaments",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Free Fire • FC Mobile • E-Football",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }

                    // 3 Game Menu Pills with Tab Pill Glide spring indicator
                    TabPillGlideRow(
                        options = TournamentGame.entries.map { "${it.emoji} ${it.displayName}" },
                        selectedIndex = TournamentGame.entries.indexOf(selectedGame).coerceAtLeast(0),
                        onSelect = { idx -> selectedGame = TournamentGame.entries[idx] },
                        scrollable = false,
                        activeColor = Color.White,
                        activeContentColor = MaterialTheme.colorScheme.primary,
                        containerColor = Color.White.copy(alpha = 0.18f),
                        testTagPrefix = "game_menu_glide"
                    )
                }
            }
        }

        // 2. Game Mod Management Panel (Only visible when unlocked with PIN DiH1t)
        if (isGameModUnlocked && isModPanelVisible) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("game_mod_panel_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Game Mod Panel • ${selectedGame.displayName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Manage registrations, standings (MP/W/L/D), fixtures & awards",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    isModPanelVisible = false
                                    onLockGameMod()
                                },
                                modifier = Modifier.testTag("lock_game_mod_button")
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = "Lock", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Lock")
                            }
                        }

                        // Quick Mod Action Buttons
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    editingStanding = null
                                    showAddStandingDialog = true
                                },
                                modifier = Modifier.testTag("mod_add_standing_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Standing")
                            }
                            Button(
                                onClick = {
                                    editingFixture = null
                                    showAddFixtureDialog = true
                                },
                                modifier = Modifier.testTag("mod_add_fixture_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Fixture")
                            }
                            Button(
                                onClick = { showAutoFixtureDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier.testTag("mod_auto_fixtures_button")
                            ) {
                                Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto Fixtures")
                            }
                            OutlinedButton(
                                onClick = {
                                    editingAwardTarget = selectedGame.id to AwardPeriod.WEEK
                                },
                                modifier = Modifier.testTag("mod_set_game_award_button")
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${selectedGame.shortCode} Awards")
                            }
                            OutlinedButton(
                                onClick = {
                                    editingAwardTarget = "OVERALL" to AwardPeriod.WEEK
                                },
                                modifier = Modifier.testTag("mod_set_overall_award_button")
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Overall Awards")
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "Registered Players for ${selectedGame.displayName} (${gameRegistrations.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )

                        if (gameRegistrations.isEmpty()) {
                            Text(
                                text = "No players registered for ${selectedGame.displayName} yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            gameRegistrations.forEach { reg ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${reg.playerName} (${reg.inGameName})",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${reg.college} • ${reg.intake.ifBlank { "Cadet" }} • UID: ${reg.inGameUid.ifBlank { "N/A" }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                onUpsertStanding(
                                                    null,
                                                    selectedGame.id,
                                                    reg.userId,
                                                    reg.playerName,
                                                    reg.inGameName,
                                                    reg.college,
                                                    0, 0, 0, 0
                                                )
                                            }
                                        ) {
                                            Text("+ Table")
                                        }
                                        IconButton(onClick = { onDeleteRegistration(reg.id) }) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Remove Registration",
                                                tint = CrimsonHonor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Normal User Registration Banner for Selected Game
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (myRegistrationForGame != null) {
                                    "Registered in ${selectedGame.displayName}"
                                } else {
                                    "Join ${selectedGame.displayName}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (myRegistrationForGame != null) {
                                    "IGN: ${myRegistrationForGame.inGameName} • ${myRegistrationForGame.college}"
                                } else {
                                    "${gameRegistrations.size} player(s) registered"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showRegisterDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (myRegistrationForGame != null) EmeraldVerified else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("tournament_register_button")
                        ) {
                            Icon(Icons.Default.HowToReg, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (myRegistrationForGame != null) "Update" else "Register")
                        }
                    }

                    if (myRegistrationForGame != null) {
                        if (isSelectedGameInProgress) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AmberContainer.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tournament_resign_locked_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Resignation closed",
                                        tint = AmberHonor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Resignation closed • Tournament in progress",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmberHonor
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "You can resign before matches begin.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = { regPendingResign = myRegistrationForGame },
                                    border = BorderStroke(1.dp, CrimsonHonor.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonHonor),
                                    modifier = Modifier.testTag("tournament_resign_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Resign from tournament",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Resign")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Section Switcher with Tab Pill Glide spring animation
        item {
            TabPillGlideRow(
                options = TournamentViewTab.entries.map { it.label },
                selectedIndex = TournamentViewTab.entries.indexOf(selectedSubTab).coerceAtLeast(0),
                onSelect = { idx -> selectedSubTab = TournamentViewTab.entries[idx] },
                scrollable = true,
                testTagPrefix = "tournament_subtab"
            )
        }

        // 5. Tab Content
        when (selectedSubTab) {
            TournamentViewTab.STANDINGS -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${selectedGame.displayName} Standings",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            // Header Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#", modifier = Modifier.width(24.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("Player", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("MP", modifier = Modifier.width(28.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("W", modifier = Modifier.width(26.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("D", modifier = Modifier.width(26.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("L", modifier = Modifier.width(26.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("PTS", modifier = Modifier.width(34.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }

                            if (gameStandings.isEmpty()) {
                                Text(
                                    text = "No standings posted yet. Game Mods can add players and results.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            } else {
                                gameStandings.forEachIndexed { idx, row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val key = row.playerId.trim().takeIf { it.isNotBlank() }?.let { "uid:$it" }
                                                    ?: "name:${row.playerName.trim().lowercase()}"
                                                statsOverallScope = false
                                                expandedStatPlayerKey = key
                                                selectedSubTab = TournamentViewTab.STATS
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${idx + 1}", modifier = Modifier.width(24.dp), fontWeight = FontWeight.Bold)
                                        Column(modifier = Modifier.weight(1f)) {
                                            val isBestPlayerRow = awards.any {
                                                (row.playerId.isNotBlank() && it.playerId == row.playerId) ||
                                                    it.playerName.equals(row.playerName, ignoreCase = true)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = row.playerName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isBestPlayerRow) {
                                                    Icon(
                                                        imageVector = Icons.Default.EmojiEvents,
                                                        contentDescription = "Best Player Badge",
                                                        tint = AmberHonor,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(row.college, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("${row.matchesPlayed}", modifier = Modifier.width(28.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                                        Text("${row.won}", modifier = Modifier.width(26.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = EmeraldVerified, fontWeight = FontWeight.SemiBold)
                                        Text("${row.drew}", modifier = Modifier.width(26.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                                        Text("${row.lost}", modifier = Modifier.width(26.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = CrimsonHonor)
                                        Text("${row.computedPoints}", modifier = Modifier.width(34.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        if (isGameModUnlocked && isModPanelVisible) {
                                            IconButton(onClick = {
                                                editingStanding = row
                                                showAddStandingDialog = true
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Standing", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    if (idx < gameStandings.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TournamentViewTab.STATS -> {
                tournamentStatsDashboardItems(
                    selectedGame = selectedGame,
                    registrations = registrations,
                    standings = standings,
                    fixtures = fixtures,
                    awards = awards,
                    showOverallScope = statsOverallScope,
                    onToggleOverallScope = { statsOverallScope = it },
                    searchQuery = statsSearchQuery,
                    onSearchQueryChange = { statsSearchQuery = it },
                    selectedSort = statsSelectedSort,
                    onSelectSort = { statsSelectedSort = it },
                    expandedPlayerKey = expandedStatPlayerKey,
                    onToggleExpandPlayer = { clickedKey ->
                        expandedStatPlayerKey = if (expandedStatPlayerKey == clickedKey) null else clickedKey
                    }
                )
            }

            TournamentViewTab.FIXTURES -> {
                if (gameFixtures.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No fixtures scheduled for ${selectedGame.displayName} yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isGameModUnlocked && isModPanelVisible) {
                                    OutlinedButton(
                                        onClick = { showAutoFixtureDialog = true },
                                        modifier = Modifier.testTag("fixtures_empty_auto_button")
                                    ) {
                                        Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Auto-Generate from Registered Players")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(gameFixtures, key = { it.id }) { fixture ->
                        val statusColor = when (fixture.status) {
                            "LIVE" -> CrimsonHonor
                            "COMPLETED" -> EmeraldVerified
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${fixture.roundLabel} • ${fixture.scheduleText}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = statusColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = fixture.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fixture.playerA, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(fixture.collegeA, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "${fixture.scoreA}  -  ${fixture.scoreB}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                        Text(fixture.playerB, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(fixture.collegeB, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (isGameModUnlocked && isModPanelVisible) {
                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                        TextButton(onClick = {
                                            editingFixture = fixture
                                            showAddFixtureDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit")
                                        }
                                        TextButton(onClick = { onDeleteFixture(fixture.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = CrimsonHonor, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Delete", color = CrimsonHonor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TournamentViewTab.AWARDS -> {
                item {
                    AwardSectionCard(
                        title = "${selectedGame.displayName} Best Players",
                        scopeId = selectedGame.id,
                        awards = awards,
                        isModEditable = isGameModUnlocked && isModPanelVisible,
                        onEditAward = { period -> editingAwardTarget = selectedGame.id to period }
                    )
                }
                item {
                    AwardSectionCard(
                        title = "Overall Best Players (All 3 Games)",
                        scopeId = "OVERALL",
                        awards = awards,
                        isModEditable = isGameModUnlocked && isModPanelVisible,
                        onEditAward = { period -> editingAwardTarget = "OVERALL" to period }
                    )
                }
            }

            TournamentViewTab.COLLEGES -> {
                item {
                    CollegePositionsCard(
                        title = "${selectedGame.displayName} College Positions",
                        rows = gameCollegePositions
                    )
                }
                item {
                    CollegePositionsCard(
                        title = "Overall College Positions (All Games)",
                        rows = overallCollegePositions
                    )
                }
            }
        }
    }

    // Animated E-Tournaments startup intro shown when entering the menu
    ETournamentsIntroOverlay(
        visible = showTourneyIntro,
        onFinished = { showTourneyIntro = false }
    )
    }

    // Confirm Tournament Resignation Dialog (only allowed before tournament starts)
    regPendingResign?.let { targetReg ->
        AlertDialog(
            onDismissRequest = { regPendingResign = null },
            title = { Text("Resign from ${selectedGame.displayName}?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isSelectedGameInProgress) {
                            "This tournament is now in progress, so resignation is closed."
                        } else {
                            "Hold the button below to withdraw your registration for ${selectedGame.displayName}. You can re-register before matches start."
                        }
                    )
                    if (!isSelectedGameInProgress) {
                        HoldToConfirmDeleteButton(
                            label = "Hold to resign",
                            onConfirmed = {
                                onResignPlayer(targetReg.id, selectedGame.id)
                                regPendingResign = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_resign_tournament_button")
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { regPendingResign = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Secret Game Mod PIN Dialog (DiH1t)
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Game Mod Access", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the Game Mod PIN to unlock tournament management.")
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it
                            pinError = null
                        },
                        label = { Text("PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = pinError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("game_mod_pin_input")
                    )
                    pinError?.let {
                        Text(it, color = CrimsonHonor, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnlockGameMod(pinInput) { ok ->
                            if (ok) {
                                showPinDialog = false
                                isModPanelVisible = true
                            } else {
                                pinError = "Wrong PIN. Try again."
                            }
                        }
                    },
                    modifier = Modifier.testTag("game_mod_pin_submit_button")
                ) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Normal User Registration Dialog
    if (showRegisterDialog) {
        RegistrationDialog(
            game = selectedGame,
            currentProfile = currentProfile,
            existing = myRegistrationForGame,
            onDismiss = { showRegisterDialog = false },
            onSubmit = { playerName, ign, uid, clg, intake ->
                onRegisterPlayer(selectedGame.id, playerName, ign, uid, clg, intake)
                showRegisterDialog = false
            }
        )
    }

    val playerCandidates = remember(gameRegistrations, allCadets, gameStandings) {
        val fromRegs = gameRegistrations.map { r ->
            PlayerPickerCandidate(
                playerId = r.userId,
                playerName = r.playerName,
                inGameName = r.inGameName.ifBlank { r.playerName },
                college = GeajaoConstants.normalizeCadetCollege(r.college),
                sourceLabel = "Registered"
            )
        }
        val fromStandings = gameStandings.map { s ->
            PlayerPickerCandidate(
                playerId = s.playerId,
                playerName = s.playerName,
                inGameName = s.inGameName.ifBlank { s.playerName },
                college = GeajaoConstants.normalizeCadetCollege(s.college),
                sourceLabel = "Standings"
            )
        }
        val fromCadets = allCadets.map { c ->
            PlayerPickerCandidate(
                playerId = c.userId.ifBlank { c.id },
                playerName = c.displayName.ifBlank { "Cadet" },
                inGameName = c.displayName.ifBlank { "Cadet" },
                college = c.cadetCollege,
                sourceLabel = "Cadet"
            )
        }
        (fromRegs + fromStandings + fromCadets)
            .filter { it.playerName.isNotBlank() }
            .distinctBy { it.playerId.ifBlank { "${it.playerName}_${it.college}" } }
    }

    // Game Mod Standing Dialog (Select player from player list!)
    if (showAddStandingDialog) {
        StandingEditorDialog(
            game = selectedGame,
            existing = editingStanding,
            playerCandidates = playerCandidates,
            onDismiss = { showAddStandingDialog = false },
            onDelete = editingStanding?.let { st ->
                {
                    onDeleteStanding(st.id)
                    showAddStandingDialog = false
                }
            },
            onSave = { pid, name, ign, clg, mp, w, l, d ->
                onUpsertStanding(
                    editingStanding?.id,
                    selectedGame.id,
                    pid.ifBlank { editingStanding?.playerId.orEmpty() },
                    name, ign, clg, mp, w, l, d
                )
                showAddStandingDialog = false
            }
        )
    }

    // Game Mod Fixture Dialog (ONLY registered players for the selected game!)
    if (showAddFixtureDialog) {
        FixtureEditorDialog(
            game = selectedGame,
            existing = editingFixture,
            registeredPlayers = gameRegistrations,
            onDismiss = { showAddFixtureDialog = false },
            onDelete = editingFixture?.let { fx ->
                {
                    onDeleteFixture(fx.id)
                    showAddFixtureDialog = false
                }
            },
            onSave = { round, pA, cA, pB, cB, sA, sB, sched, st ->
                onUpsertFixture(
                    editingFixture?.id, selectedGame.id, round, pA, cA, pB, cB, sA, sB, sched, st
                )
                showAddFixtureDialog = false
            }
        )
    }

    // Game Mod Auto-Fixture Generator Dialog (pairs ONLY registered players)
    if (showAutoFixtureDialog) {
        AutoFixtureDialog(
            game = selectedGame,
            registeredPlayers = gameRegistrations,
            existingFixtureCount = gameFixtures.size,
            onDismiss = { showAutoFixtureDialog = false },
            onGenerate = { roundPrefix, scheduleText, shuffle, replaceExisting ->
                val generated = GeajaoConstants.generateAutoFixtures(
                    gameId = selectedGame.id,
                    registrations = gameRegistrations,
                    roundPrefix = roundPrefix,
                    scheduleText = scheduleText,
                    shuffle = shuffle
                )
                if (generated.isNotEmpty()) {
                    if (replaceExisting) {
                        gameFixtures.forEach { oldFx -> onDeleteFixture(oldFx.id) }
                    }
                    generated.forEach { fx ->
                        onUpsertFixture(
                            null,
                            fx.gameId,
                            fx.roundLabel,
                            fx.playerA,
                            fx.collegeA,
                            fx.playerB,
                            fx.collegeB,
                            fx.scoreA,
                            fx.scoreB,
                            fx.scheduleText,
                            fx.status
                        )
                    }
                    selectedSubTab = TournamentViewTab.FIXTURES
                }
                showAutoFixtureDialog = false
            }
        )
    }

    // Game Mod Best Player Award Dialog (Select player from player list & grant Best Player badge!)
    editingAwardTarget?.let { (scopeId, initialPeriod) ->
        AwardEditorDialog(
            scopeId = scopeId,
            initialPeriod = initialPeriod,
            existingAwards = awards,
            playerCandidates = playerCandidates,
            onDismiss = { editingAwardTarget = null },
            onSave = { period, pid, name, college, note ->
                onUpsertAward(scopeId, period.id, name, pid, college, note)
                editingAwardTarget = null
            }
        )
    }
}

@Composable
private fun AwardSectionCard(
    title: String,
    scopeId: String,
    awards: List<TournamentAward>,
    isModEditable: Boolean,
    onEditAward: (AwardPeriod) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AmberHonor)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            AwardPeriod.entries.forEach { period ->
                val award = awards.firstOrNull { it.scopeId == scopeId && it.period == period.id }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (award != null) AmberContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = period.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = award?.playerName ?: "Not assigned yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (award != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    com.example.ui.components.CadetRoleBadgePill(
                                        badge = GeajaoConstants.BADGE_BEST_PLAYER
                                    )
                                    Text(
                                        text = buildString {
                                            append(award.college)
                                            if (award.note.isNotBlank()) append(" • ${award.note}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (isModEditable) {
                            IconButton(onClick = { onEditAward(period) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit ${period.label}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollegePositionsCard(
    title: String,
    rows: List<CollegeStandingRow>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (rows.isEmpty()) {
                Text(
                    text = "College positions will appear automatically once player standings are added.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                rows.forEachIndexed { idx, row ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (idx == 0) EmeraldContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${idx + 1}", fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.college, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${row.playersCount} player(s) • MP ${row.matchesPlayed} • W ${row.won} D ${row.drew} L ${row.lost}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${row.points} PTS",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegistrationDialog(
    game: TournamentGame,
    currentProfile: CadetProfile?,
    existing: TournamentRegistration?,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String) -> Unit
) {
    var playerName by remember { mutableStateOf(existing?.playerName ?: currentProfile?.displayName.orEmpty()) }
    var inGameName by remember { mutableStateOf(existing?.inGameName.orEmpty()) }
    var inGameUid by remember { mutableStateOf(existing?.inGameUid.orEmpty()) }
    var college by remember { mutableStateOf(existing?.college ?: currentProfile?.cadetCollege ?: "CCR") }
    var intake by remember { mutableStateOf(existing?.intake ?: currentProfile?.batchYear.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register • ${game.displayName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = playerName, onValueChange = { playerName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = inGameName, onValueChange = { inGameName = it }, label = { Text("In-Game Name (IGN)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("reg_ign_input"))
                OutlinedTextField(value = inGameUid, onValueChange = { inGameUid = it }, label = { Text("Game ID / UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = intake, onValueChange = { intake = it }, label = { Text("Intake / Batch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Select College", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GeajaoConstants.CADET_COLLEGES.forEach { c ->
                        FilterChip(selected = college == c, onClick = { college = c }, label = { Text(c) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(playerName, inGameName, inGameUid, college, intake) },
                enabled = playerName.isNotBlank() && inGameName.isNotBlank(),
                modifier = Modifier.testTag("reg_confirm_button")
            ) { Text("Save Registration") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private data class PlayerPickerCandidate(
    val playerId: String,
    val playerName: String,
    val inGameName: String,
    val college: String,
    val sourceLabel: String
)

@Composable
private fun StandingEditorDialog(
    game: TournamentGame,
    existing: TournamentStanding?,
    playerCandidates: List<PlayerPickerCandidate>,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (String, String, String, String, Int, Int, Int, Int) -> Unit
) {
    var selectedPlayerId by remember { mutableStateOf(existing?.playerId.orEmpty()) }
    var name by remember { mutableStateOf(existing?.playerName.orEmpty()) }
    var ign by remember { mutableStateOf(existing?.inGameName.orEmpty()) }
    var college by remember { mutableStateOf(existing?.college ?: "CCR") }
    var mp by remember { mutableStateOf((existing?.matchesPlayed ?: 0).toString()) }
    var won by remember { mutableStateOf((existing?.won ?: 0).toString()) }
    var lost by remember { mutableStateOf((existing?.lost ?: 0).toString()) }
    var drew by remember { mutableStateOf((existing?.drew ?: 0).toString()) }
    var filterQuery by remember { mutableStateOf("") }

    val filteredPlayers = remember(playerCandidates, filterQuery) {
        val q = filterQuery.trim()
        if (q.isEmpty()) playerCandidates else playerCandidates.filter {
            it.playerName.contains(q, ignoreCase = true) ||
                it.inGameName.contains(q, ignoreCase = true) ||
                it.college.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Standing (${game.shortCode})" else "Edit Standing", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Player from List", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (playerCandidates.isNotEmpty()) {
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = { Text("Search registered player...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredPlayers.take(20).forEach { cand ->
                            val isChosen = selectedPlayerId == cand.playerId && name == cand.playerName
                            FilterChip(
                                selected = isChosen,
                                onClick = {
                                    selectedPlayerId = cand.playerId
                                    name = cand.playerName
                                    ign = cand.inGameName
                                    college = cand.college
                                },
                                label = { Text("${cand.playerName} (${cand.college})") }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "No registered players yet. Users can register above first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (name.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Selected: $name • IGN: $ign • $college",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Quick +1 result buttons for fast match recording
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val nw = (won.toIntOrNull() ?: 0) + 1
                            won = nw.toString()
                            mp = (nw + (drew.toIntOrNull() ?: 0) + (lost.toIntOrNull() ?: 0)).toString()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("+W") }
                    OutlinedButton(
                        onClick = {
                            val nd = (drew.toIntOrNull() ?: 0) + 1
                            drew = nd.toString()
                            mp = ((won.toIntOrNull() ?: 0) + nd + (lost.toIntOrNull() ?: 0)).toString()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("+D") }
                    OutlinedButton(
                        onClick = {
                            val nl = (lost.toIntOrNull() ?: 0) + 1
                            lost = nl.toString()
                            mp = ((won.toIntOrNull() ?: 0) + (drew.toIntOrNull() ?: 0) + nl).toString()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("+L") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = mp, onValueChange = { mp = it.filter(Char::isDigit) }, label = { Text("MP") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = won, onValueChange = { won = it.filter(Char::isDigit) }, label = { Text("W") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = drew, onValueChange = { drew = it.filter(Char::isDigit) }, label = { Text("D") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lost, onValueChange = { lost = it.filter(Char::isDigit) }, label = { Text("L") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeW = won.toIntOrNull() ?: 0
                    val safeD = drew.toIntOrNull() ?: 0
                    val safeL = lost.toIntOrNull() ?: 0
                    val safeMp = (mp.toIntOrNull() ?: 0).coerceAtLeast(safeW + safeD + safeL)
                    onSave(selectedPlayerId, name, ign, college, safeMp, safeW, safeL, safeD)
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = CrimsonHonor) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FixtureEditorDialog(
    game: TournamentGame,
    existing: TournamentFixture?,
    registeredPlayers: List<TournamentRegistration>,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (String, String, String, String, String, Int, Int, String, String) -> Unit
) {
    val eligiblePlayers = remember(registeredPlayers) {
        registeredPlayers
            .filter { it.playerName.isNotBlank() && it.status != "REMOVED" }
            .distinctBy { it.userId.ifBlank { "${it.playerName.trim().lowercase()}_${GeajaoConstants.normalizeCadetCollege(it.college).lowercase()}" } }
    }
    fun keyOf(reg: TournamentRegistration): String =
        reg.userId.ifBlank { "${reg.playerName.trim().lowercase()}_${GeajaoConstants.normalizeCadetCollege(reg.college).lowercase()}" }

    val initialA = remember(existing, eligiblePlayers) {
        existing?.let { fx ->
            eligiblePlayers.firstOrNull { it.playerName.equals(fx.playerA.trim(), ignoreCase = true) }
        }
    }
    val initialB = remember(existing, eligiblePlayers) {
        existing?.let { fx ->
            eligiblePlayers.firstOrNull { it.playerName.equals(fx.playerB.trim(), ignoreCase = true) }
        }
    }

    var round by remember { mutableStateOf(existing?.roundLabel ?: "Round 1") }
    var selectedA by remember { mutableStateOf(initialA) }
    var selectedB by remember { mutableStateOf(initialB) }
    var sA by remember { mutableStateOf((existing?.scoreA ?: 0).toString()) }
    var sB by remember { mutableStateOf((existing?.scoreB ?: 0).toString()) }
    var schedule by remember { mutableStateOf(existing?.scheduleText ?: "Today • 8:00 PM") }
    var status by remember { mutableStateOf(existing?.status ?: "UPCOMING") }

    val isValidSelection = selectedA != null && selectedB != null && keyOf(selectedA!!) != keyOf(selectedB!!)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${if (existing == null) "Add" else "Edit"} Fixture (${game.shortCode})", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (eligiblePlayers.size < 2) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "At least 2 registered players are required for ${game.displayName}. Only registered players can appear in fixtures.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Only players registered for ${game.displayName} (${eligiblePlayers.size}) can be selected.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(value = round, onValueChange = { round = it.take(60) }, label = { Text("Round") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = schedule, onValueChange = { schedule = it.take(80) }, label = { Text("Date / Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Player A (Registered only)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    eligiblePlayers.forEach { reg ->
                        val isTakenByB = selectedB != null && keyOf(selectedB!!) == keyOf(reg)
                        val isSelected = selectedA != null && keyOf(selectedA!!) == keyOf(reg)
                        FilterChip(
                            selected = isSelected,
                            enabled = !isTakenByB,
                            onClick = { selectedA = reg },
                            label = {
                                Text(
                                    text = "${reg.playerName} (${GeajaoConstants.normalizeCadetCollege(reg.college)})",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = selectedA?.let { "${it.playerName} • ${GeajaoConstants.normalizeCadetCollege(it.college)}" } ?: "Select Player A above",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                        )
                    }
                    OutlinedTextField(value = sA, onValueChange = { sA = it.filter(Char::isDigit) }, label = { Text("Score") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(72.dp))
                }

                Text("Player B (Registered only)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    eligiblePlayers.forEach { reg ->
                        val isTakenByA = selectedA != null && keyOf(selectedA!!) == keyOf(reg)
                        val isSelected = selectedB != null && keyOf(selectedB!!) == keyOf(reg)
                        FilterChip(
                            selected = isSelected,
                            enabled = !isTakenByA,
                            onClick = { selectedB = reg },
                            label = {
                                Text(
                                    text = "${reg.playerName} (${GeajaoConstants.normalizeCadetCollege(reg.college)})",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = selectedB?.let { "${it.playerName} • ${GeajaoConstants.normalizeCadetCollege(it.college)}" } ?: "Select Player B above",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                        )
                    }
                    OutlinedTextField(value = sB, onValueChange = { sB = it.filter(Char::isDigit) }, label = { Text("Score") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(72.dp))
                }

                if (existing != null && (initialA == null || initialB == null)) {
                    Text(
                        text = "Previous player(s) are no longer registered. Please pick registered players before saving.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonHonor
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("UPCOMING", "LIVE", "COMPLETED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st, maxLines = 1, softWrap = false) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pA = selectedA ?: return@Button
                    val pB = selectedB ?: return@Button
                    onSave(
                        round.trim().ifBlank { "Round 1" },
                        pA.playerName.trim(),
                        GeajaoConstants.normalizeCadetCollege(pA.college),
                        pB.playerName.trim(),
                        GeajaoConstants.normalizeCadetCollege(pB.college),
                        sA.toIntOrNull() ?: 0,
                        sB.toIntOrNull() ?: 0,
                        schedule.trim().ifBlank { "TBD" },
                        status
                    )
                },
                enabled = isValidSelection,
                modifier = Modifier.testTag("fixture_editor_save_button")
            ) { Text("Save Fixture") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = CrimsonHonor) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
private fun AutoFixtureDialog(
    game: TournamentGame,
    registeredPlayers: List<TournamentRegistration>,
    existingFixtureCount: Int,
    onDismiss: () -> Unit,
    onGenerate: (roundPrefix: String, scheduleText: String, shuffle: Boolean, replaceExisting: Boolean) -> Unit
) {
    val eligiblePlayers = remember(registeredPlayers) {
        registeredPlayers
            .filter { it.playerName.isNotBlank() && it.status != "REMOVED" }
            .distinctBy { it.userId.ifBlank { "${it.playerName.trim().lowercase()}_${GeajaoConstants.normalizeCadetCollege(it.college).lowercase()}" } }
    }
    var roundPrefix by remember { mutableStateOf("Round 1") }
    var scheduleText by remember { mutableStateOf("TBD • Auto-generated") }
    var shuffle by remember { mutableStateOf(true) }
    var replaceExisting by remember { mutableStateOf(existingFixtureCount > 0) }
    val matchCount = eligiblePlayers.size / 2
    val hasOddPlayer = eligiblePlayers.size >= 3 && eligiblePlayers.size % 2 == 1

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Auto Fixtures • ${game.shortCode}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pairs only registered players from ${game.displayName}. You can edit or delete any generated match afterwards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (eligiblePlayers.size >= 2) EmeraldContainer.copy(alpha = 0.55f) else AmberContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (eligiblePlayers.size >= 2) {
                                "${eligiblePlayers.size} registered players → $matchCount match${if (matchCount == 1) "" else "es"}"
                            } else {
                                "Need at least 2 registered players (currently ${eligiblePlayers.size})."
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (hasOddPlayer) {
                            Text(
                                text = "Odd player count: 1 registered player gets a bye this round.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = roundPrefix,
                    onValueChange = { roundPrefix = it.take(40) },
                    label = { Text("Round Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = scheduleText,
                    onValueChange = { scheduleText = it.take(80) },
                    label = { Text("Schedule Text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shuffle pairings randomly", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    SnowGlobeToggleSwitch(
                        checked = shuffle,
                        onCheckedChange = { shuffle = it },
                        modifier = Modifier.testTag("auto_fixture_shuffle_toggle")
                    )
                }

                if (existingFixtureCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Replace $existingFixtureCount existing fixture${if (existingFixtureCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        SnowGlobeToggleSwitch(
                            checked = replaceExisting,
                            onCheckedChange = { replaceExisting = it },
                            modifier = Modifier.testTag("auto_fixture_replace_toggle")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(roundPrefix, scheduleText, shuffle, replaceExisting) },
                enabled = eligiblePlayers.size >= 2,
                modifier = Modifier.testTag("auto_fixture_generate_confirm_button")
            ) {
                Text("Generate ($matchCount)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AwardEditorDialog(
    scopeId: String,
    initialPeriod: AwardPeriod,
    existingAwards: List<TournamentAward>,
    playerCandidates: List<PlayerPickerCandidate>,
    onDismiss: () -> Unit,
    onSave: (AwardPeriod, String, String, String, String) -> Unit
) {
    var period by remember { mutableStateOf(initialPeriod) }
    val currentAward = existingAwards.firstOrNull { it.scopeId == scopeId && it.period == period.id }
    var selectedPlayerId by remember(period) { mutableStateOf(currentAward?.playerId.orEmpty()) }
    var name by remember(period) { mutableStateOf(currentAward?.playerName.orEmpty()) }
    var college by remember(period) { mutableStateOf(currentAward?.college ?: "CCR") }
    var note by remember(period) { mutableStateOf(currentAward?.note.orEmpty()) }

    val scopeLabel = if (scopeId == "OVERALL") "Overall" else TournamentGame.fromId(scopeId).displayName

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Best Player • $scopeLabel", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AwardPeriod.entries.forEach { p ->
                        FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p.name) })
                    }
                }
                Text("Select Winner (grants Best Player badge)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    playerCandidates.take(20).forEach { cand ->
                        FilterChip(
                            selected = name == cand.playerName && selectedPlayerId == cand.playerId,
                            onClick = {
                                selectedPlayerId = cand.playerId
                                name = cand.playerName
                                college = cand.college
                            },
                            label = { Text("${cand.playerName} (${cand.college})") }
                        )
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Winner Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Highlight / Stats (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(period, selectedPlayerId, name, college, note) },
                enabled = name.isNotBlank()
            ) { Text("Award Badge") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
