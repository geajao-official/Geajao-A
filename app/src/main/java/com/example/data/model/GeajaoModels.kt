package com.example.data.model

import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class SecretPanelMode {
    LOCKED,
    MODERATOR,
    ADMIN
}

enum class TournamentGame(val id: String, val displayName: String, val shortCode: String, val emoji: String) {
    FREE_FIRE("FREE_FIRE", "Free Fire", "FF", "🔥"),
    FC_MOBILE("FC_MOBILE", "FC Mobile", "FCM", "⚽"),
    E_FOOTBALL("E_FOOTBALL", "E-Football", "EFB", "🎮");

    companion object {
        fun fromId(raw: String): TournamentGame =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.displayName.equals(raw, ignoreCase = true) }
                ?: FREE_FIRE
    }
}

enum class AwardPeriod(val id: String, val label: String) {
    WEEK("WEEK", "Player of the Week"),
    MONTH("MONTH", "Player of the Month"),
    YEAR("YEAR", "Player of the Year");

    companion object {
        fun fromId(raw: String): AwardPeriod =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: WEEK
    }
}

data class StickerOption(
    val code: String,
    val emoji: String,
    val title: String,
    val subtitle: String,
    val isCustom: Boolean = false,
    val customImageBase64: String = "",
    val customId: String = ""
)

data class GifOption(
    val code: String,
    val emoji: String,
    val title: String,
    val tag: String
)

data class CollegeStandingRow(
    val college: String,
    val playersCount: Int,
    val matchesPlayed: Int,
    val won: Int,
    val drew: Int,
    val lost: Int,
    val points: Int
)

data class CadetMatchHistoryEntry(
    val fixtureId: String,
    val gameId: String,
    val roundLabel: String,
    val opponentName: String,
    val opponentCollege: String,
    val myScore: Int,
    val opponentScore: Int,
    val outcome: String, // "W", "D", "L", "LIVE", "UPCOMING"
    val scheduleText: String,
    val status: String
)

data class CadetTournamentStats(
    val playerKey: String,
    val playerId: String,
    val playerName: String,
    val inGameName: String,
    val college: String,
    val intake: String,
    val isRegistered: Boolean,
    val matchesPlayed: Int,
    val won: Int,
    val drew: Int,
    val lost: Int,
    val points: Int,
    val winRatePct: Float,
    val drawRatePct: Float,
    val lossRatePct: Float,
    val winLossRatio: Float,
    val pointsPerMatch: Float,
    val scoreFor: Int,
    val scoreAgainst: Int,
    val scoreDiff: Int,
    val performanceScore: Int, // 0..100 composite rating
    val currentStreakLabel: String,
    val recentForm: List<String>, // Up to last 5 outcomes ("W","D","L")
    val awardCount: Int,
    val matchHistory: List<CadetMatchHistoryEntry>
) {
    val tierLabel: String
        get() = when {
            matchesPlayed == 0 -> "New"
            performanceScore >= 82 -> "Elite"
            performanceScore >= 68 -> "Pro"
            performanceScore >= 52 -> "Strong"
            else -> "Rising"
        }
}

data class GameAggregateStats(
    val totalRegistered: Int,
    val totalMatchesPlayed: Int,
    val totalWins: Int,
    val totalDraws: Int,
    val totalLosses: Int,
    val totalFixtures: Int,
    val completedFixtures: Int,
    val liveFixtures: Int,
    val avgWinRatePct: Float,
    val avgPointsPerMatch: Float,
    val topCollege: String,
    val topPlayerName: String
)

data class BangladeshDistrict(
    val name: String,
    val division: String,
    val latitude: Double,
    val longitude: Double
)

data class DistrictPresenceSummary(
    val district: BangladeshDistrict,
    val cadets: List<CadetProfile>
) {
    val count: Int get() = cadets.size
}

object GeajaoConstants {
    const val CORPS_ID = "geajao_cadet_corps"
    const val MOD_SECRET_PASSCODE = "5246"
    const val ADMIN_SECRET_PASSCODE = "A54h"
    const val GAME_MOD_PIN = "DiH1t"
    const val GAME_MOD_TAP_THRESHOLD = 3
    const val BOOTSTRAP_ADMIN_CODE = "GEAJAO-COMMANDANT-KEY"
    const val SECRET_COMMAND_PASSCODE = "A54h"
    const val BOOTSTRAP_ADMIN_EMAIL = "sinan01196243@gmail.com"
    const val ICON_SECRET_TAP_THRESHOLD = 6

    const val OFFICIAL_INSTAGRAM_URL = "https://www.instagram.com/_.mukhosh._?mdxt=MnF6ank1c3Yyb3h5"
    const val OFFICIAL_INSTAGRAM_HANDLE = "@_.mukhosh._"
    const val OFFICIAL_GMAIL_ADDRESS = "geajao.official@gmail.com"
    const val MADE_BY_MUKHOSH_TAG = "Made By MUKHOSH"

    const val STATUS_PENDING = "PENDING"
    const val STATUS_APPROVED = "APPROVED"
    const val STATUS_REJECTED = "REJECTED"

    const val BADGE_UNVERIFIED = "Unverified"
    const val BADGE_CADET = "Cadet"
    const val BADGE_EX_CADET = "Ex-cadet"
    const val BADGE_MODERATOR = "Moderator"
    const val BADGE_ADMIN = "Admin"
    const val BADGE_BEST_PLAYER = "Best Player"

    const val ICON_GOLD_SHIELD = "GOLD_SHIELD"
    const val ICON_CRIMSON_STAR = "CRIMSON_STAR"
    const val ICON_EMERALD_EAGLE = "EMERALD_EAGLE"
    const val ICON_CYBER_STEALTH = "CYBER_STEALTH"
    const val ICON_CUSTOM_GALLERY = "CUSTOM_GALLERY"

    val APP_ICON_OPTIONS = listOf(
        ICON_GOLD_SHIELD to "Blue Academy Shield",
        ICON_CRIMSON_STAR to "Crimson Honor Star",
        ICON_EMERALD_EAGLE to "Emerald Vanguard Crest",
        ICON_CYBER_STEALTH to "Night-Ops Crest"
    )

    val CADET_COLLEGES = listOf(
        "CCR",
        "BCC",
        "PCC",
        "RCC",
        "MCC",
        "FCC",
        "JCC",
        "SCC",
        "CCC",
        "FGCC",
        "MGCC",
        "JGCC"
    )

    val FEED_SORT_OPTIONS = listOf(
        "Recent",
        "Trending",
        "Most Commented",
        "Most Shared",
        "Friends"
    )

    val FEED_TABS = FEED_SORT_OPTIONS

    val FEED_TRENDING_TAGS = listOf(
        "General",
        "Trending",
        "AcademyLife",
        "Reunion",
        "Sports",
        "ETournaments",
        "ISSB",
        "Announcement"
    )

    val STATUS_FILTER_OPTIONS = listOf("All", BADGE_CADET, BADGE_EX_CADET)

    val CHAT_STICKERS = listOf(
        StickerOption("STICKER_SALUTE", "🫡", "Salute", "Respect"),
        StickerOption("STICKER_BRAVO_ZULU", "🎖️", "Bravo Zulu", "Well Done"),
        StickerOption("STICKER_FIRE_SQUAD", "🔥", "On Fire", "Lit"),
        StickerOption("STICKER_GOLD_STAR", "⭐", "Star", "Honor"),
        StickerOption("STICKER_IRON_SHIELD", "🛡️", "Shield", "Got Your Back"),
        StickerOption("STICKER_BROTHERS", "🤝", "Squad", "Friends"),
        StickerOption("STICKER_LAUGH", "😂", "Haha", "Funny"),
        StickerOption("STICKER_RESPECT", "💙", "Respect", "Cadet Bond"),
        StickerOption("STICKER_ROCKET", "🚀", "Full Send", "Let's Go"),
        StickerOption("STICKER_TROPHY", "🏆", "Champion", "Winner")
    )

    val CHAT_GIFS = listOf(
        GifOption("GIF_SALUTE_RESPECT", "🫡✨", "Sharp Salute", "RESPECT"),
        GifOption("GIF_CELEBRATION", "🎉🥳", "Squad Celebration", "PARTY"),
        GifOption("GIF_LAUGHING", "🤣💥", "Rolling Laughing", "FUNNY"),
        GifOption("GIF_MIND_BLOWN", "🤯⚡", "Mind Blown", "WOW"),
        GifOption("GIF_HIGH_FIVE", "🙌🔥", "High Five", "TEAM"),
        GifOption("GIF_THUMBS_UP", "👍🌟", "Approved", "OKAY"),
        GifOption("GIF_ON_MY_WAY", "🏃💨", "On My Way!", "HUSTLE"),
        GifOption("GIF_APPLAUSE", "👏🏆", "Applause", "BRAVO")
    )

    private val HASH_MENTION_REGEX = Regex("#([A-Za-z0-9_\\-]{1,32})")

    /**
     * Extracts unique #mentions / hashtags from any post or comment body.
     */
    fun extractHashMentions(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return HASH_MENTION_REGEX.findAll(text)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(15)
            .toList()
    }

    /**
     * Normalizes any raw college string into one of the 12 official Cadet Colleges (CCR..JGCC).
     */
    fun normalizeCadetCollege(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return CADET_COLLEGES.first()
        val upper = trimmed.uppercase()
        if (upper in CADET_COLLEGES) return upper
        val matchedCollege = CADET_COLLEGES.firstOrNull { code ->
            Regex("\\b$code\\b", RegexOption.IGNORE_CASE).containsMatchIn(trimmed)
        }
        return matchedCollege ?: CADET_COLLEGES.first()
    }

    /**
     * Sanitizes any batch/affiliation label on posts so legacy House/Squadron strings never appear.
     */
    fun sanitizeBatchLabel(rawBatch: String?): String {
        val raw = rawBatch?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        if (raw.contains("•")) {
            val parts = raw.split("•").map { it.trim() }.filter { it.isNotBlank() }
            val first = parts.firstOrNull().orEmpty()
            val college = normalizeCadetCollege(first)
            val rest = parts.drop(1).filterNot {
                it.contains("house", ignoreCase = true) || it.contains("squadron", ignoreCase = true)
            }
            return if (rest.isNotEmpty()) "$college • ${rest.joinToString(" • ")}" else college
        }
        if (raw.contains("house", ignoreCase = true) || raw.contains("squadron", ignoreCase = true)) {
            return normalizeCadetCollege(raw)
        }
        return raw
    }

    val ALL_ASSIGNABLE_BADGES_ADMIN = listOf(BADGE_CADET, BADGE_EX_CADET, BADGE_MODERATOR, BADGE_ADMIN, BADGE_BEST_PLAYER)
    val ALL_ASSIGNABLE_BADGES_MOD = listOf(BADGE_CADET, BADGE_EX_CADET)
    val CADET_STATUS_BADGES = listOf(BADGE_CADET, BADGE_EX_CADET)

    val BANGLADESH_DISTRICTS: List<BangladeshDistrict> = listOf(
        // Dhaka Division
        BangladeshDistrict("Dhaka", "Dhaka", 23.8103, 90.4125),
        BangladeshDistrict("Gazipur", "Dhaka", 24.0023, 90.4264),
        BangladeshDistrict("Narayanganj", "Dhaka", 23.6238, 90.5000),
        BangladeshDistrict("Tangail", "Dhaka", 24.2513, 89.9167),
        BangladeshDistrict("Manikganj", "Dhaka", 23.8644, 90.0047),
        BangladeshDistrict("Munshiganj", "Dhaka", 23.5422, 90.5305),
        BangladeshDistrict("Narsingdi", "Dhaka", 23.9322, 90.7151),
        BangladeshDistrict("Kishoreganj", "Dhaka", 24.4449, 90.7766),
        BangladeshDistrict("Faridpur", "Dhaka", 23.6071, 89.8429),
        BangladeshDistrict("Gopalganj", "Dhaka", 23.0051, 89.8266),
        BangladeshDistrict("Madaripur", "Dhaka", 23.1641, 90.1897),
        BangladeshDistrict("Rajbari", "Dhaka", 23.7574, 89.6445),
        BangladeshDistrict("Shariatpur", "Dhaka", 23.2423, 90.4348),
        // Chattogram Division
        BangladeshDistrict("Chattogram", "Chattogram", 22.3569, 91.7832),
        BangladeshDistrict("Cox's Bazar", "Chattogram", 21.4272, 92.0058),
        BangladeshDistrict("Cumilla", "Chattogram", 23.4607, 91.1809),
        BangladeshDistrict("Brahmanbaria", "Chattogram", 23.9571, 91.1119),
        BangladeshDistrict("Chandpur", "Chattogram", 23.2333, 90.6713),
        BangladeshDistrict("Feni", "Chattogram", 23.0159, 91.3976),
        BangladeshDistrict("Noakhali", "Chattogram", 22.8696, 91.0994),
        BangladeshDistrict("Lakshmipur", "Chattogram", 22.9425, 90.8412),
        BangladeshDistrict("Rangamati", "Chattogram", 22.7324, 92.2985),
        BangladeshDistrict("Khagrachhari", "Chattogram", 23.1193, 91.9847),
        BangladeshDistrict("Bandarban", "Chattogram", 22.1953, 92.2184),
        // Rajshahi Division
        BangladeshDistrict("Rajshahi", "Rajshahi", 24.3745, 88.6042),
        BangladeshDistrict("Bogura", "Rajshahi", 24.8465, 89.3773),
        BangladeshDistrict("Pabna", "Rajshahi", 24.0064, 89.2372),
        BangladeshDistrict("Sirajganj", "Rajshahi", 24.4534, 89.7007),
        BangladeshDistrict("Natore", "Rajshahi", 24.4206, 89.0006),
        BangladeshDistrict("Naogaon", "Rajshahi", 24.7936, 88.9318),
        BangladeshDistrict("Chapainawabganj", "Rajshahi", 24.5965, 88.2775),
        BangladeshDistrict("Joypurhat", "Rajshahi", 25.0968, 89.0227),
        // Khulna Division
        BangladeshDistrict("Khulna", "Khulna", 22.8456, 89.5403),
        BangladeshDistrict("Jashore", "Khulna", 23.1664, 89.2081),
        BangladeshDistrict("Jhenaidah", "Khulna", 23.5448, 89.1539),
        BangladeshDistrict("Kushtia", "Khulna", 23.9013, 89.1205),
        BangladeshDistrict("Satkhira", "Khulna", 22.7185, 89.0705),
        BangladeshDistrict("Bagerhat", "Khulna", 22.6516, 89.7859),
        BangladeshDistrict("Chuadanga", "Khulna", 23.6402, 88.8418),
        BangladeshDistrict("Magura", "Khulna", 23.4855, 89.4198),
        BangladeshDistrict("Meherpur", "Khulna", 23.7622, 88.6318),
        BangladeshDistrict("Narail", "Khulna", 23.1725, 89.5127),
        // Barishal Division
        BangladeshDistrict("Barishal", "Barishal", 22.7010, 90.3535),
        BangladeshDistrict("Bhola", "Barishal", 22.6859, 90.6482),
        BangladeshDistrict("Patuakhali", "Barishal", 22.3596, 90.3299),
        BangladeshDistrict("Pirojpur", "Barishal", 22.5841, 89.9720),
        BangladeshDistrict("Jhalokathi", "Barishal", 22.6406, 90.1987),
        BangladeshDistrict("Barguna", "Barishal", 22.1592, 90.1119),
        // Sylhet Division
        BangladeshDistrict("Sylhet", "Sylhet", 24.8949, 91.8687),
        BangladeshDistrict("Moulvibazar", "Sylhet", 24.4829, 91.7774),
        BangladeshDistrict("Habiganj", "Sylhet", 24.3749, 91.4155),
        BangladeshDistrict("Sunamganj", "Sylhet", 25.0658, 91.3950),
        // Rangpur Division
        BangladeshDistrict("Rangpur", "Rangpur", 25.7439, 89.2752),
        BangladeshDistrict("Dinajpur", "Rangpur", 25.6217, 88.6354),
        BangladeshDistrict("Gaibandha", "Rangpur", 25.3288, 89.5281),
        BangladeshDistrict("Kurigram", "Rangpur", 25.8054, 89.6362),
        BangladeshDistrict("Lalmonirhat", "Rangpur", 25.9923, 89.2847),
        BangladeshDistrict("Nilphamari", "Rangpur", 25.9318, 88.8560),
        BangladeshDistrict("Panchagarh", "Rangpur", 26.3411, 88.5542),
        BangladeshDistrict("Thakurgaon", "Rangpur", 26.0337, 88.4617),
        // Mymensingh Division
        BangladeshDistrict("Mymensingh", "Mymensingh", 24.7471, 90.4203),
        BangladeshDistrict("Jamalpur", "Mymensingh", 24.9375, 89.9372),
        BangladeshDistrict("Netrokona", "Mymensingh", 24.8710, 90.7277),
        BangladeshDistrict("Sherpur", "Mymensingh", 25.0205, 90.0153)
    )

    fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return r * c
    }

    fun findDistrictByName(raw: String?): BangladeshDistrict? {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return null
        val alias = when (clean.lowercase()) {
            "chittagong" -> "Chattogram"
            "comilla" -> "Cumilla"
            "bogra" -> "Bogura"
            "jessore" -> "Jashore"
            "barisal" -> "Barishal"
            "jhalokati" -> "Jhalokathi"
            "nawabganj" -> "Chapainawabganj"
            else -> clean
        }
        return BANGLADESH_DISTRICTS.firstOrNull {
            it.name.equals(alias, ignoreCase = true) ||
                alias.contains(it.name, ignoreCase = true)
        }
    }

    fun findNearestDistrict(lat: Double, lon: Double): BangladeshDistrict {
        return BANGLADESH_DISTRICTS.minByOrNull { d ->
            haversineDistanceKm(lat, lon, d.latitude, d.longitude)
        } ?: BANGLADESH_DISTRICTS.first()
    }

    fun aggregateDistrictPresence(cadets: List<CadetProfile>): List<DistrictPresenceSummary> {
        val grouped = cadets
            .filter { it.isLocationShared && it.currentDistrict.isNotBlank() }
            .groupBy { findDistrictByName(it.currentDistrict)?.name ?: it.currentDistrict }
        return grouped.mapNotNull { (name, list) ->
            val district = findDistrictByName(name) ?: return@mapNotNull null
            DistrictPresenceSummary(district = district, cadets = list)
        }.sortedByDescending { it.count }
    }

    fun applyCadetStatusBadge(
        existingPrimary: String,
        existingBadges: List<String>,
        newCadetStatus: String
    ): Pair<String, List<String>> {
        val cleanStatus = if (newCadetStatus == BADGE_EX_CADET) BADGE_EX_CADET else BADGE_CADET
        val currentAll = (existingBadges + existingPrimary.split(","))
            .map { it.trim() }
            .filter { it in ALL_ASSIGNABLE_BADGES_ADMIN }
            .distinct()
        val authorityBadges = currentAll.filter { it == BADGE_ADMIN || it == BADGE_MODERATOR }
        val updatedBadges = (authorityBadges + cleanStatus).distinct()
        val updatedPrimary = when {
            updatedBadges.contains(BADGE_ADMIN) -> BADGE_ADMIN
            updatedBadges.contains(BADGE_MODERATOR) -> BADGE_MODERATOR
            else -> cleanStatus
        }
        return updatedPrimary to updatedBadges
    }

    fun toggleAuthorityBadge(
        existingPrimary: String,
        existingBadges: List<String>,
        authorityBadge: String
    ): Pair<String, List<String>> {
        val currentAll = (existingBadges + existingPrimary.split(","))
            .map { it.trim() }
            .filter { it in ALL_ASSIGNABLE_BADGES_ADMIN }
            .distinct()
        val cadetStatus = if (currentAll.contains(BADGE_EX_CADET)) BADGE_EX_CADET else BADGE_CADET
        val currentAuthority = currentAll.filter { it == BADGE_ADMIN || it == BADGE_MODERATOR }.toMutableSet()
        if (currentAuthority.contains(authorityBadge)) {
            currentAuthority.remove(authorityBadge)
        } else {
            currentAuthority.add(authorityBadge)
        }
        val orderedAuthority = listOf(BADGE_ADMIN, BADGE_MODERATOR).filter { currentAuthority.contains(it) }
        val updatedBadges = (orderedAuthority + cadetStatus).distinct()
        val updatedPrimary = when {
            updatedBadges.contains(BADGE_ADMIN) -> BADGE_ADMIN
            updatedBadges.contains(BADGE_MODERATOR) -> BADGE_MODERATOR
            else -> cadetStatus
        }
        return updatedPrimary to updatedBadges
    }

    fun deterministicFriendshipId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return "friend_${sorted[0]}_${sorted[1]}".take(120)
    }

    fun aggregateCollegeStandings(standings: List<TournamentStanding>): List<CollegeStandingRow> {
        if (standings.isEmpty()) return emptyList()
        return standings
            .groupBy { normalizeCadetCollege(it.college) }
            .map { (college, rows) ->
                CollegeStandingRow(
                    college = college,
                    playersCount = rows.size,
                    matchesPlayed = rows.sumOf { it.matchesPlayed },
                    won = rows.sumOf { it.won },
                    drew = rows.sumOf { it.drew },
                    lost = rows.sumOf { it.lost },
                    points = rows.sumOf { it.computedPoints }
                )
            }
            .sortedWith(
                compareByDescending<CollegeStandingRow> { it.points }
                    .thenByDescending { it.won }
                    .thenBy { it.lost }
                    .thenBy { it.college }
            )
    }

    fun generateAutoFixtures(
        gameId: String,
        registrations: List<TournamentRegistration>,
        roundPrefix: String = "Round 1",
        scheduleText: String = "TBD • Auto-generated",
        shuffle: Boolean = true
    ): List<TournamentFixture> {
        val eligible = registrations
            .filter { it.gameId == gameId && it.playerName.isNotBlank() && it.status != "REMOVED" }
            .distinctBy { it.userId.ifBlank { "${it.playerName.trim().lowercase()}_${normalizeCadetCollege(it.college).lowercase()}" } }
        if (eligible.size < 2) return emptyList()
        val ordered = if (shuffle) eligible.shuffled() else eligible
        val cleanRound = roundPrefix.trim().ifBlank { "Round 1" }
        val cleanSchedule = scheduleText.trim().ifBlank { "TBD" }.take(80)
        val result = mutableListOf<TournamentFixture>()
        var i = 0
        var matchNumber = 1
        while (i + 1 < ordered.size) {
            val a = ordered[i]
            val b = ordered[i + 1]
            result.add(
                TournamentFixture(
                    id = "",
                    gameId = gameId,
                    roundLabel = "$cleanRound • Match $matchNumber".take(60),
                    playerA = a.playerName.trim().take(80),
                    collegeA = normalizeCadetCollege(a.college).take(20),
                    playerB = b.playerName.trim().take(80),
                    collegeB = normalizeCadetCollege(b.college).take(20),
                    scoreA = 0,
                    scoreB = 0,
                    scheduleText = cleanSchedule,
                    status = "UPCOMING"
                )
            )
            matchNumber += 1
            i += 2
        }
        return result
    }

    /**
     * Returns true once a game's tournament period has started (any LIVE/COMPLETED fixture
     * or any recorded standing match result for that game). Resignation is locked while true.
     */
    fun isTournamentInProgress(
        gameId: String,
        fixtures: List<TournamentFixture>,
        standings: List<TournamentStanding>
    ): Boolean {
        val hasActiveOrFinishedFixture = fixtures.any {
            it.gameId == gameId && (
                it.status.equals("LIVE", ignoreCase = true) ||
                    it.status.equals("COMPLETED", ignoreCase = true)
                )
        }
        val hasRecordedStandings = standings.any {
            it.gameId == gameId && (it.matchesPlayed > 0 || it.won > 0 || it.drew > 0 || it.lost > 0)
        }
        return hasActiveOrFinishedFixture || hasRecordedStandings
    }

    /**
     * Computes detailed win/loss ratios, match history, form streaks, and composite
     * performance metrics for registered cadets across either a single game or ALL games.
     * Pass `gameId = null` to aggregate overall metrics across Free Fire, FC Mobile, and E-Football.
     */
    fun computeCadetTournamentStats(
        gameId: String?,
        registrations: List<TournamentRegistration>,
        standings: List<TournamentStanding>,
        fixtures: List<TournamentFixture>,
        awards: List<TournamentAward>
    ): List<CadetTournamentStats> {
        val scopedRegs = registrations.filter {
            it.status != "REMOVED" && it.playerName.isNotBlank() && (gameId == null || it.gameId == gameId)
        }
        val scopedStandings = standings.filter {
            it.playerName.isNotBlank() && (gameId == null || it.gameId == gameId)
        }
        val scopedFixtures = fixtures.filter {
            gameId == null || it.gameId == gameId
        }
        val scopedAwards = awards.filter {
            gameId == null || it.scopeId == gameId || it.scopeId == "OVERALL"
        }

        fun normalizeKey(uid: String, name: String): String =
            uid.trim().takeIf { it.isNotBlank() }?.let { "uid:$it" }
                ?: "name:${name.trim().lowercase()}"

        val regsByKey = scopedRegs.groupBy { normalizeKey(it.userId, it.playerName) }
        val standingsByName = scopedStandings.groupBy { it.playerName.trim().lowercase() }
        val standingsByUid = scopedStandings.filter { it.playerId.isNotBlank() }.groupBy { it.playerId.trim() }

        // Build unified player registry keyed by uid or lowercase name so registered & standing-only players never duplicate
        data class Seed(
            val key: String,
            val playerId: String,
            val playerName: String,
            val inGameName: String,
            val college: String,
            val intake: String,
            val isRegistered: Boolean
        )

        val seedsByName = linkedMapOf<String, Seed>()
        scopedRegs.forEach { r ->
            val nameKey = r.playerName.trim().lowercase()
            val existing = seedsByName[nameKey]
            seedsByName[nameKey] = Seed(
                key = normalizeKey(r.userId, r.playerName),
                playerId = r.userId.ifBlank { existing?.playerId.orEmpty() },
                playerName = r.playerName.trim(),
                inGameName = r.inGameName.ifBlank { existing?.inGameName.orEmpty() },
                college = normalizeCadetCollege(r.college),
                intake = r.intake.ifBlank { existing?.intake.orEmpty() },
                isRegistered = true
            )
        }
        scopedStandings.forEach { s ->
            val nameKey = s.playerName.trim().lowercase()
            if (!seedsByName.containsKey(nameKey)) {
                seedsByName[nameKey] = Seed(
                    key = normalizeKey(s.playerId, s.playerName),
                    playerId = s.playerId,
                    playerName = s.playerName.trim(),
                    inGameName = s.inGameName,
                    college = normalizeCadetCollege(s.college),
                    intake = "",
                    isRegistered = regsByKey.containsKey(normalizeKey(s.playerId, s.playerName))
                )
            }
        }

        // Order fixtures newest first if timestamps exist, otherwise preserve list order
        val orderedFixtures = scopedFixtures.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }

        return seedsByName.values.map { seed ->
            val nameLower = seed.playerName.lowercase()
            val matchedStandings = (if (seed.playerId.isNotBlank()) standingsByUid[seed.playerId].orEmpty() else emptyList())
                .ifEmpty { standingsByName[nameLower].orEmpty() }
                .distinctBy { "${it.id}_${it.gameId}_${it.playerName}" }

            val standingWon = matchedStandings.sumOf { it.won }
            val standingDrew = matchedStandings.sumOf { it.drew }
            val standingLost = matchedStandings.sumOf { it.lost }
            val standingPlayed = matchedStandings.sumOf { it.matchesPlayed }
                .coerceAtLeast(standingWon + standingDrew + standingLost)

            val history = mutableListOf<CadetMatchHistoryEntry>()
            var scoreFor = 0
            var scoreAgainst = 0
            var fixWon = 0
            var fixDrew = 0
            var fixLost = 0

            orderedFixtures.forEach { f ->
                val isA = f.playerA.trim().equals(seed.playerName, ignoreCase = true)
                val isB = f.playerB.trim().equals(seed.playerName, ignoreCase = true)
                if (isA || isB) {
                    val myScore = if (isA) f.scoreA else f.scoreB
                    val oppScore = if (isA) f.scoreB else f.scoreA
                    val oppName = if (isA) f.playerB else f.playerA
                    val oppCollege = if (isA) f.collegeB else f.collegeA
                    val outcome = when (f.status.uppercase()) {
                        "COMPLETED" -> {
                            scoreFor += myScore
                            scoreAgainst += oppScore
                            when {
                                myScore > oppScore -> { fixWon += 1; "W" }
                                myScore == oppScore -> { fixDrew += 1; "D" }
                                else -> { fixLost += 1; "L" }
                            }
                        }
                        "LIVE" -> "LIVE"
                        else -> "UPCOMING"
                    }
                    history.add(
                        CadetMatchHistoryEntry(
                            fixtureId = f.id.ifBlank { "${f.gameId}_${f.roundLabel}_${oppName}" },
                            gameId = f.gameId,
                            roundLabel = f.roundLabel,
                            opponentName = oppName,
                            opponentCollege = normalizeCadetCollege(oppCollege),
                            myScore = myScore,
                            opponentScore = oppScore,
                            outcome = outcome,
                            scheduleText = f.scheduleText,
                            status = f.status
                        )
                    )
                }
            }

            // Use standing totals when recorded by Game Mod; otherwise fall back cleanly to completed fixtures
            val hasStandingData = standingPlayed > 0 || standingWon > 0 || standingDrew > 0 || standingLost > 0
            val won = if (hasStandingData) standingWon else fixWon
            val drew = if (hasStandingData) standingDrew else fixDrew
            val lost = if (hasStandingData) standingLost else fixLost
            val matchesPlayed = if (hasStandingData) standingPlayed else (fixWon + fixDrew + fixLost)
            val points = (won * 3) + drew

            val denom = matchesPlayed.coerceAtLeast(1).toFloat()
            val winRatePct = if (matchesPlayed > 0) (won / denom) * 100f else 0f
            val drawRatePct = if (matchesPlayed > 0) (drew / denom) * 100f else 0f
            val lossRatePct = if (matchesPlayed > 0) (lost / denom) * 100f else 0f
            val winLossRatio = when {
                lost > 0 -> won.toFloat() / lost.toFloat()
                won > 0 -> won.toFloat()
                else -> 0f
            }
            val pointsPerMatch = if (matchesPlayed > 0) points.toFloat() / denom else 0f
            val scoreDiff = scoreFor - scoreAgainst

            // Composite Performance Rating (0..100): 55% win rate + 30% PPM (out of 3.0) + 15% experience & score margin
            val perfScore = if (matchesPlayed == 0) {
                0
            } else {
                val wrComponent = (winRatePct / 100f) * 55f
                val ppmComponent = (pointsPerMatch / 3f).coerceIn(0f, 1f) * 30f
                val marginComponent = ((scoreDiff.coerceIn(-10, 10) + 10) / 20f) * 10f
                val activityBonus = (matchesPlayed.coerceAtMost(10) / 10f) * 5f
                (wrComponent + ppmComponent + marginComponent + activityBonus).toInt().coerceIn(1, 100)
            }

            val completedOutcomes = history.filter { it.outcome == "W" || it.outcome == "D" || it.outcome == "L" }.map { it.outcome }
            val recentForm = completedOutcomes.take(5)
            val streakLabel = if (completedOutcomes.isEmpty()) {
                "—"
            } else {
                val lead = completedOutcomes.first()
                var count = 0
                for (o in completedOutcomes) {
                    if (o == lead) count += 1 else break
                }
                "$lead$count"
            }

            val awardCount = scopedAwards.count { a ->
                (seed.playerId.isNotBlank() && a.playerId == seed.playerId) ||
                    a.playerName.trim().equals(seed.playerName, ignoreCase = true)
            }

            CadetTournamentStats(
                playerKey = seed.key,
                playerId = seed.playerId,
                playerName = seed.playerName,
                inGameName = seed.inGameName,
                college = seed.college,
                intake = seed.intake,
                isRegistered = seed.isRegistered,
                matchesPlayed = matchesPlayed,
                won = won,
                drew = drew,
                lost = lost,
                points = points,
                winRatePct = winRatePct,
                drawRatePct = drawRatePct,
                lossRatePct = lossRatePct,
                winLossRatio = winLossRatio,
                pointsPerMatch = pointsPerMatch,
                scoreFor = scoreFor,
                scoreAgainst = scoreAgainst,
                scoreDiff = scoreDiff,
                performanceScore = perfScore,
                currentStreakLabel = streakLabel,
                recentForm = recentForm,
                awardCount = awardCount,
                matchHistory = history
            )
        }.sortedWith(
            compareByDescending<CadetTournamentStats> { it.performanceScore }
                .thenByDescending { it.points }
                .thenByDescending { it.winRatePct }
                .thenByDescending { it.matchesPlayed }
                .thenBy { it.playerName }
        )
    }

    fun computeGameAggregateStats(
        gameId: String?,
        registrations: List<TournamentRegistration>,
        standings: List<TournamentStanding>,
        fixtures: List<TournamentFixture>,
        cadetStats: List<CadetTournamentStats>
    ): GameAggregateStats {
        val scopedRegs = registrations.filter {
            it.status != "REMOVED" && it.playerName.isNotBlank() && (gameId == null || it.gameId == gameId)
        }
        val scopedFixtures = fixtures.filter { gameId == null || it.gameId == gameId }
        val scopedStandings = standings.filter { gameId == null || it.gameId == gameId }

        val totalWins = cadetStats.sumOf { it.won }
        val totalDraws = cadetStats.sumOf { it.drew }
        val totalLosses = cadetStats.sumOf { it.lost }
        val totalMatches = cadetStats.sumOf { it.matchesPlayed }
        val totalOutcomes = (totalWins + totalDraws + totalLosses).coerceAtLeast(1)

        val avgWinRate = if (totalMatches > 0) (totalWins.toFloat() / totalOutcomes.toFloat()) * 100f else 0f
        val activePlayers = cadetStats.filter { it.matchesPlayed > 0 }
        val avgPpm = if (activePlayers.isNotEmpty()) {
            activePlayers.map { it.pointsPerMatch }.average().toFloat()
        } else {
            0f
        }
        val topCollege = aggregateCollegeStandings(scopedStandings).firstOrNull()?.college ?: "—"
        val topPlayerName = activePlayers.firstOrNull()?.playerName ?: cadetStats.firstOrNull()?.playerName ?: "—"

        return GameAggregateStats(
            totalRegistered = scopedRegs.distinctBy {
                it.userId.ifBlank { "${it.playerName.trim().lowercase()}_${it.gameId}" }
            }.size,
            totalMatchesPlayed = totalMatches,
            totalWins = totalWins,
            totalDraws = totalDraws,
            totalLosses = totalLosses,
            totalFixtures = scopedFixtures.size,
            completedFixtures = scopedFixtures.count { it.status.equals("COMPLETED", ignoreCase = true) },
            liveFixtures = scopedFixtures.count { it.status.equals("LIVE", ignoreCase = true) },
            avgWinRatePct = avgWinRate,
            avgPointsPerMatch = avgPpm,
            topCollege = topCollege,
            topPlayerName = topPlayerName
        )
    }

    fun mergeStickersWithCustom(customStickers: List<CustomSticker>): List<StickerOption> {
        val customOptions = customStickers.map { s ->
            StickerOption(
                code = "CUSTOM_${s.id}",
                emoji = s.emoji.ifBlank { "✨" },
                title = s.title.ifBlank { "Sticker" },
                subtitle = s.subtitle.ifBlank { "Custom" },
                isCustom = true,
                customImageBase64 = s.imageBase64,
                customId = s.id
            )
        }
        return customOptions + CHAT_STICKERS
    }
}

object CustomStickerStore {
    private const val PREFS_NAME = "geajao_custom_stickers_prefs"
    private const val KEY_STICKERS = "saved_custom_stickers_json"

    private val _stickersFlow = MutableStateFlow<List<CustomSticker>>(emptyList())
    val stickersFlow: StateFlow<List<CustomSticker>> = _stickersFlow

    fun init(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_STICKERS, "[]").orEmpty()
            val arr = JSONArray(raw)
            val list = mutableListOf<CustomSticker>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    CustomSticker(
                        id = obj.optString("id"),
                        ownerId = obj.optString("ownerId"),
                        emoji = obj.optString("emoji", "✨"),
                        title = obj.optString("title", "Sticker"),
                        subtitle = obj.optString("subtitle", "Custom"),
                        imageBase64 = obj.optString("imageBase64", "")
                    )
                )
            }
            _stickersFlow.value = list
        } catch (_: Exception) {
        }
    }

    fun save(context: Context, sticker: CustomSticker) {
        val updated = (listOf(sticker) + _stickersFlow.value.filterNot { it.id == sticker.id }).take(40)
        _stickersFlow.value = updated
        persist(context, updated)
    }

    fun remove(context: Context, stickerId: String) {
        val updated = _stickersFlow.value.filterNot { it.id == stickerId }
        _stickersFlow.value = updated
        persist(context, updated)
    }

    private fun persist(context: Context, list: List<CustomSticker>) {
        try {
            val arr = JSONArray()
            list.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("ownerId", s.ownerId)
                        put("emoji", s.emoji)
                        put("title", s.title)
                        put("subtitle", s.subtitle)
                        put("imageBase64", s.imageBase64)
                    }
                )
            }
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_STICKERS, arr.toString()).apply()
        } catch (_: Exception) {
        }
    }
}

@IgnoreExtraProperties
data class AdminRole(
    @DocumentId val id: String = "",
    val uid: String = "",
    val grantedBy: String = "",
    val bootstrapCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ModeratorRole(
    @DocumentId val id: String = "",
    val uid: String = "",
    val grantedBy: String = "",
    val bootstrapCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class GameModeratorRole(
    @DocumentId val id: String = "",
    val uid: String = "",
    val grantedBy: String = "",
    val bootstrapCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val configId: String = "global",
    val selectedIconKey: String = GeajaoConstants.ICON_GOLD_SHIELD,
    val customIconBase64: String = "",
    val mukhoshLogoBase64: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CadetProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val corpsId: String = GeajaoConstants.CORPS_ID,
    val displayName: String = "",
    val cadetNumber: String = "",
    val batchYear: String = "",
    val academyHouse: String = "",
    val bio: String = "",
    val verificationStatus: String = GeajaoConstants.STATUS_PENDING,
    val primaryBadge: String = GeajaoConstants.BADGE_UNVERIFIED,
    val badges: List<String> = emptyList(),
    val idCardImageBase64: String = "",
    val avatarImageBase64: String = "",
    val idCardNote: String = "",
    val followersCount: Long = 0L,
    val profileViews: Long = 0L,
    val totalEngagement: Long = 0L,
    val pendingDisplayName: String = "",
    val pendingCadetNumber: String = "",
    val pendingBatchYear: String = "",
    val pendingCollege: String = "",
    val pendingChangeStatus: String = "", // "" | "PENDING" | "APPROVED" | "REJECTED"
    val pendingChangeNote: String = "",
    val currentDistrict: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @get:PropertyName("isLocationShared")
    @field:PropertyName("isLocationShared")
    val isLocationShared: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val cadetCollege: String
        get() = GeajaoConstants.normalizeCadetCollege(academyHouse)

    val isApproved: Boolean
        get() = verificationStatus == GeajaoConstants.STATUS_APPROVED

    val hasPendingDetailChange: Boolean
        get() = pendingChangeStatus == GeajaoConstants.STATUS_PENDING

    val hasAdminBadge: Boolean
        get() = primaryBadge == GeajaoConstants.BADGE_ADMIN || badges.contains(GeajaoConstants.BADGE_ADMIN)

    val hasModeratorBadge: Boolean
        get() = hasAdminBadge || primaryBadge == GeajaoConstants.BADGE_MODERATOR || badges.contains(GeajaoConstants.BADGE_MODERATOR)

    val cadetStatusBadge: String
        get() = when {
            badges.contains(GeajaoConstants.BADGE_EX_CADET) || primaryBadge == GeajaoConstants.BADGE_EX_CADET ->
                GeajaoConstants.BADGE_EX_CADET
            badges.contains(GeajaoConstants.BADGE_CADET) || primaryBadge == GeajaoConstants.BADGE_CADET ->
                GeajaoConstants.BADGE_CADET
            else -> GeajaoConstants.BADGE_CADET
        }

    val allEffectiveBadges: List<String>
        get() {
            val raw = (badges + primaryBadge.split(","))
                .map { it.trim() }
                .filter { it.isNotBlank() && it != GeajaoConstants.BADGE_UNVERIFIED }
                .distinct()
            if (!isApproved && raw.none { it == GeajaoConstants.BADGE_ADMIN || it == GeajaoConstants.BADGE_MODERATOR }) {
                val pendingCadetChoice = raw.firstOrNull {
                    it == GeajaoConstants.BADGE_EX_CADET || it == GeajaoConstants.BADGE_CADET
                }
                return if (pendingCadetChoice != null) {
                    listOf(GeajaoConstants.BADGE_UNVERIFIED, pendingCadetChoice)
                } else {
                    listOf(GeajaoConstants.BADGE_UNVERIFIED)
                }
            }
            val ordered = mutableListOf<String>()
            if (raw.contains(GeajaoConstants.BADGE_ADMIN)) ordered.add(GeajaoConstants.BADGE_ADMIN)
            if (raw.contains(GeajaoConstants.BADGE_MODERATOR)) ordered.add(GeajaoConstants.BADGE_MODERATOR)
            if (raw.contains(GeajaoConstants.BADGE_BEST_PLAYER)) ordered.add(GeajaoConstants.BADGE_BEST_PLAYER)
            if (raw.contains(GeajaoConstants.BADGE_EX_CADET)) {
                ordered.add(GeajaoConstants.BADGE_EX_CADET)
            } else {
                ordered.add(GeajaoConstants.BADGE_CADET)
            }
            return ordered.distinct()
        }

    val serializedBadgeSummary: String
        get() = allEffectiveBadges
            .filter { it != GeajaoConstants.BADGE_UNVERIFIED }
            .ifEmpty { listOf(GeajaoConstants.BADGE_CADET) }
            .joinToString(",")
            .take(30)
}

@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val requesterId: String = "",
    val requesterName: String = "",
    val receiverId: String = "",
    val receiverName: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isAccepted: Boolean
        get() = status == "ACCEPTED"

    fun otherUid(myUid: String): String =
        participantUids.firstOrNull { it != myUid } ?: if (requesterId == myUid) receiverId else requesterId

    fun otherName(myUid: String): String =
        if (requesterId == myUid) receiverName else requesterName
}

@IgnoreExtraProperties
data class FeedPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorBadge: String = GeajaoConstants.BADGE_CADET,
    val authorBatch: String = "",
    val authorCollege: String = "",
    val authorIntake: String = "",
    val authorCadetStatus: String = "",
    val corpsId: String = GeajaoConstants.CORPS_ID,
    val title: String = "",
    val content: String = "",
    val category: String = "General",
    val mentions: List<String> = emptyList(),
    val mediaImageBase64: String = "",
    val sharedFromPostId: String = "",
    val sharedFromAuthorName: String = "",
    val sharedTargetLabel: String = "",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val viewsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorBadge: String = GeajaoConstants.BADGE_CADET,
    val authorCollege: String = "",
    val content: String = "",
    val mentions: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CustomSticker(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val emoji: String = "✨",
    val title: String = "",
    val subtitle: String = "Custom",
    val imageBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class TournamentRegistration(
    @DocumentId val id: String = "",
    val gameId: String = TournamentGame.FREE_FIRE.id,
    val userId: String = "",
    val playerName: String = "",
    val inGameName: String = "",
    val inGameUid: String = "",
    val college: String = "CCR",
    val intake: String = "",
    val status: String = "REGISTERED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class TournamentStanding(
    @DocumentId val id: String = "",
    val gameId: String = TournamentGame.FREE_FIRE.id,
    val playerId: String = "",
    val playerName: String = "",
    val inGameName: String = "",
    val college: String = "CCR",
    val matchesPlayed: Int = 0,
    val won: Int = 0,
    val lost: Int = 0,
    val drew: Int = 0,
    val points: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val computedPoints: Int
        get() = (won * 3) + drew
}

@IgnoreExtraProperties
data class TournamentFixture(
    @DocumentId val id: String = "",
    val gameId: String = TournamentGame.FREE_FIRE.id,
    val roundLabel: String = "Matchday 1",
    val playerA: String = "",
    val collegeA: String = "CCR",
    val playerB: String = "",
    val collegeB: String = "BCC",
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val scheduleText: String = "TBD",
    val status: String = "UPCOMING", // UPCOMING | LIVE | COMPLETED
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class TournamentAward(
    @DocumentId val id: String = "",
    val scopeId: String = "OVERALL", // FREE_FIRE | FC_MOBILE | E_FOOTBALL | OVERALL
    val period: String = AwardPeriod.WEEK.id, // WEEK | MONTH | YEAR
    val playerName: String = "",
    val playerId: String = "",
    val college: String = "CCR",
    val note: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: String = "",
    val chatTitle: String = "",
    val lastMessagePreview: String = "",
    val disappearingTtlSeconds: Long = 0L,
    @get:PropertyName("isEncrypted")
    @field:PropertyName("isEncrypted")
    val isEncrypted: Boolean = true,
    val encryptionKeyHint: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class EncryptedMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderBadge: String = GeajaoConstants.BADGE_CADET,
    val participantUids: List<String> = emptyList(),
    val cipherText: String = "",
    val ivBase64: String = "",
    val mediaType: String = "NONE",
    val mediaDataBase64: String = "",
    val ttlSeconds: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val callerBadge: String = GeajaoConstants.BADGE_CADET,
    val calleeId: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val callType: String = "VIDEO",
    val status: String = "RINGING",
    val encryptionFingerprint: String = "",
    @get:PropertyName("isCallerMuted")
    @field:PropertyName("isCallerMuted")
    val isCallerMuted: Boolean = false,
    @get:PropertyName("isCalleeMuted")
    @field:PropertyName("isCalleeMuted")
    val isCalleeMuted: Boolean = false,
    @get:PropertyName("isVideoEnabled")
    @field:PropertyName("isVideoEnabled")
    val isVideoEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isTerminal: Boolean
        get() = status == "ENDED" || status == "DECLINED" || status == "MISSED"

    fun ageMs(nowMs: Long = System.currentTimeMillis()): Long {
        val ts = (updatedAt ?: createdAt)?.toDate()?.time ?: return 0L
        return (nowMs - ts).coerceAtLeast(0L)
    }

    fun isActiveAndFresh(
        nowMs: Long = System.currentTimeMillis(),
        ringingTimeoutMs: Long = 5 * 60_000L,
        connectedMaxMs: Long = 4 * 60 * 60 * 1000L
    ): Boolean {
        return when (status) {
            "RINGING" -> ageMs(nowMs) <= ringingTimeoutMs
            "CONNECTED" -> ageMs(nowMs) <= connectedMaxMs
            else -> false
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class GeajaoAiMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false
)

sealed interface GeajaoAiState {
    data object Idle : GeajaoAiState
    data object Loading : GeajaoAiState
    data class Streaming(val partialText: String) : GeajaoAiState
    data class Success(val text: String) : GeajaoAiState
    data class Error(val message: String) : GeajaoAiState
}

@IgnoreExtraProperties
data class FcmTokenRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fcmToken: String = "",
    val platform: String = "ANDROID",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PushNotificationEvent(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderBadge: String = "",
    val type: String = "PRIVATE_MESSAGE",
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    @get:PropertyName("isDelivered")
    @field:PropertyName("isDelivered")
    val isDelivered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
