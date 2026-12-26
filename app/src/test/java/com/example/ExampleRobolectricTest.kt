package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.GeajaoConstants
import com.example.ui.components.FirstTimeUserGuidePreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Geajao", appName)
    }

    @Test
    fun `first time user guide preferences and official contact infos`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(FirstTimeUserGuidePreferences.shouldShowFirstTimeGuide(context))

        FirstTimeUserGuidePreferences.markFirstTimeGuideCompleted(context)
        assertFalse(FirstTimeUserGuidePreferences.shouldShowFirstTimeGuide(context))

        assertEquals(
            "https://www.instagram.com/_.mukhosh._?mdxt=MnF6ank1c3Yyb3h5",
            GeajaoConstants.OFFICIAL_INSTAGRAM_URL
        )
        assertEquals(
            "geajao.official@gmail.com",
            GeajaoConstants.OFFICIAL_GMAIL_ADDRESS
        )
    }

    @Test
    fun `global dark mode theme toggle and Made By MUKHOSH logo preferences`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.ui.theme.ThemePreferences.init(context)
        assertFalse(com.example.ui.theme.ThemePreferences.isDarkModeFlow.value)

        com.example.ui.theme.ThemePreferences.setDarkMode(context, true)
        assertTrue(com.example.ui.theme.ThemePreferences.isDarkModeFlow.value)

        val toggledBack = com.example.ui.theme.ThemePreferences.toggleDarkMode(context)
        assertFalse(toggledBack)
        assertFalse(com.example.ui.theme.ThemePreferences.isDarkModeFlow.value)

        assertEquals("Made By MUKHOSH", GeajaoConstants.MADE_BY_MUKHOSH_TAG)

        com.example.ui.components.MukhoshLogoPreferences.init(context)
        com.example.ui.components.MukhoshLogoPreferences.saveLocalMukhoshLogo(
            context,
            "data:image/jpeg;base64,MUKHOSH_LOGO_TEST"
        )
        assertEquals(
            "data:image/jpeg;base64,MUKHOSH_LOGO_TEST",
            com.example.ui.components.MukhoshLogoPreferences.localMukhoshLogoFlow.value
        )
    }

    @Test
    fun `voice message audio engine encodes and decodes playable voice note payload`() {
        val dataUri = com.example.ui.components.VoiceMessageAudioEngine.generateSynthesizedVoiceDataUri(
            durationMs = 4500L,
            waveformSeed = listOf(0.25f, 0.5f, 0.75f, 0.9f)
        )
        assertTrue(dataUri.startsWith("data:audio/wav;durationMs=4500;"))
        assertTrue(dataUri.length <= 150000)

        val parsed = com.example.ui.components.VoiceMessageAudioEngine.parseVoicePayload(
            rawMediaData = dataUri,
            fallbackLabel = "Voice Message (0:04)"
        )
        assertEquals("audio/wav", parsed.mimeType)
        assertEquals(4500L, parsed.durationMs)
        assertEquals(24, parsed.waveform.size)
        assertTrue(parsed.audioBytes.size > 44)
        assertEquals(
            "RIFF",
            String(parsed.audioBytes.copyOfRange(0, 4), Charsets.US_ASCII)
        )
        assertEquals(
            "0:04",
            com.example.ui.components.VoiceMessageAudioEngine.formatDurationMs(4500L)
        )
    }

    @Test
    fun `discovery feed trending tags college filters and multi badge resolution`() {
        assertTrue(GeajaoConstants.FEED_TABS.containsAll(listOf("Recent", "Trending", "Friends")))
        assertTrue(GeajaoConstants.FEED_TRENDING_TAGS.containsAll(listOf("General", "Trending", "AcademyLife", "Reunion")))
        assertEquals(12, GeajaoConstants.CADET_COLLEGES.size)
        assertEquals("CCR", GeajaoConstants.CADET_COLLEGES.first())
        assertEquals("JGCC", GeajaoConstants.CADET_COLLEGES.last())

        val multiBadgeProfile = com.example.data.model.CadetProfile(
            userId = "u1",
            displayName = "Cadet Commander",
            academyHouse = "CCR",
            verificationStatus = GeajaoConstants.STATUS_APPROVED,
            primaryBadge = GeajaoConstants.BADGE_ADMIN,
            badges = listOf(GeajaoConstants.BADGE_ADMIN, GeajaoConstants.BADGE_MODERATOR, GeajaoConstants.BADGE_EX_CADET)
        )
        assertEquals(
            listOf(GeajaoConstants.BADGE_ADMIN, GeajaoConstants.BADGE_MODERATOR, GeajaoConstants.BADGE_EX_CADET),
            multiBadgeProfile.allEffectiveBadges
        )
        assertEquals("Admin,Moderator,Ex-cadet", multiBadgeProfile.serializedBadgeSummary)
        assertEquals("CCR", multiBadgeProfile.cadetCollege)

        // Verify legacy House system strings are completely stripped and normalized to official Cadet Colleges
        assertEquals("CCR", GeajaoConstants.normalizeCadetCollege("Tariq House"))
        assertEquals("CCR", GeajaoConstants.normalizeCadetCollege("Khalid House"))
        assertEquals("FCC", GeajaoConstants.normalizeCadetCollege("FCC"))
        assertEquals("JGCC", GeajaoConstants.normalizeCadetCollege("jgcc"))
        assertEquals("CCR • Batch 54", GeajaoConstants.sanitizeBatchLabel("Tariq House • Batch 54"))
        assertEquals("FCC • Batch 52", GeajaoConstants.sanitizeBatchLabel("FCC • Khalid House • Batch 52"))
    }

    @Test
    fun `hash mention extraction game mod pin tournament standings and custom stickers`() {
        assertEquals("DiH1t", GeajaoConstants.GAME_MOD_PIN)
        assertEquals(3, GeajaoConstants.GAME_MOD_TAP_THRESHOLD)
        assertEquals(
            listOf("Free Fire", "FC Mobile", "E-Football"),
            com.example.data.model.TournamentGame.entries.map { it.displayName }
        )

        val regs = listOf(
            com.example.data.model.TournamentRegistration(
                id = "r1",
                gameId = com.example.data.model.TournamentGame.FREE_FIRE.id,
                userId = "u1",
                playerName = "Alpha",
                inGameName = "AlphaFF",
                college = "CCR",
                status = "REGISTERED"
            ),
            com.example.data.model.TournamentRegistration(
                id = "r2",
                gameId = com.example.data.model.TournamentGame.FREE_FIRE.id,
                userId = "u2",
                playerName = "Bravo",
                inGameName = "BravoFF",
                college = "FCC",
                status = "APPROVED"
            ),
            com.example.data.model.TournamentRegistration(
                id = "r3",
                gameId = com.example.data.model.TournamentGame.FREE_FIRE.id,
                userId = "u3",
                playerName = "Charlie",
                inGameName = "CharlieFF",
                college = "JGCC",
                status = "REGISTERED"
            ),
            com.example.data.model.TournamentRegistration(
                id = "r4",
                gameId = com.example.data.model.TournamentGame.FC_MOBILE.id,
                userId = "u4",
                playerName = "OtherGamePlayer",
                inGameName = "OGP",
                college = "BCC",
                status = "REGISTERED"
            ),
            com.example.data.model.TournamentRegistration(
                id = "r5",
                gameId = com.example.data.model.TournamentGame.FREE_FIRE.id,
                userId = "u5",
                playerName = "RemovedPlayer",
                inGameName = "Rem",
                college = "SCC",
                status = "REMOVED"
            )
        )
        val autoFixtures = GeajaoConstants.generateAutoFixtures(
            gameId = com.example.data.model.TournamentGame.FREE_FIRE.id,
            registrations = regs,
            roundPrefix = "Quarterfinal",
            shuffle = false
        )
        assertEquals(1, autoFixtures.size)
        val allowedNames = setOf("Alpha", "Bravo", "Charlie")
        assertTrue(autoFixtures[0].playerA in allowedNames)
        assertTrue(autoFixtures[0].playerB in allowedNames)
        assertTrue(autoFixtures[0].playerA != autoFixtures[0].playerB)
        assertEquals("UPCOMING", autoFixtures[0].status)
        assertEquals("Quarterfinal • Match 1", autoFixtures[0].roundLabel)

        val mentions = GeajaoConstants.extractHashMentions(
            "Salute #FCC #Batch54 and #CadetCommander for winning #FCC!"
        )
        assertEquals(listOf("FCC", "Batch54", "CadetCommander"), mentions)

        val standings = listOf(
            com.example.data.model.TournamentStanding(
                id = "s1",
                gameId = com.example.data.model.TournamentGame.FREE_FIRE.id,
                playerName = "Alpha",
                college = "CCR",
                matchesPlayed = 4,
                won = 3,
                drew = 1,
                lost = 0
            ),
            com.example.data.model.TournamentStanding(
                id = "s2",
                gameId = com.example.data.model.TournamentGame.FC_MOBILE.id,
                playerName = "Bravo",
                college = "FCC",
                matchesPlayed = 4,
                won = 2,
                drew = 1,
                lost = 1
            ),
            com.example.data.model.TournamentStanding(
                id = "s3",
                gameId = com.example.data.model.TournamentGame.E_FOOTBALL.id,
                playerName = "Charlie",
                college = "CCR",
                matchesPlayed = 2,
                won = 1,
                drew = 0,
                lost = 1
            )
        )
        assertEquals(10, standings[0].computedPoints)
        assertEquals(7, standings[1].computedPoints)
        val collegeRows = GeajaoConstants.aggregateCollegeStandings(standings)
        assertEquals("CCR", collegeRows.first().college)
        assertEquals(13, collegeRows.first().points)
        assertEquals(2, collegeRows.first().playersCount)
        assertEquals("FCC", collegeRows[1].college)
        assertEquals(7, collegeRows[1].points)

        val customSticker = com.example.data.model.CustomSticker(
            id = "stk_1",
            title = "Honor Salute",
            subtitle = "Custom",
            emoji = "🫡",
            ownerId = "u1"
        )
        val merged = GeajaoConstants.mergeStickersWithCustom(listOf(customSticker))
        assertTrue(merged.any { it.isCustom && it.customId == "stk_1" && it.title == "Honor Salute" })
    }

    @Test
    fun `bangladesh districts heatmap pending detail changes and best player badge`() {
        assertEquals(64, GeajaoConstants.BANGLADESH_DISTRICTS.size)
        assertEquals("Chattogram", GeajaoConstants.findDistrictByName("Chittagong")?.name)
        assertEquals("Cumilla", GeajaoConstants.findDistrictByName("Comilla")?.name)
        assertEquals("Dhaka", GeajaoConstants.findNearestDistrict(23.8103, 90.4125).name)

        val dhakaToChattogram = GeajaoConstants.haversineDistanceKm(23.8103, 90.4125, 22.3569, 91.7832)
        assertTrue("Expected Dhaka-Chattogram distance between 190 and 240 km, got $dhakaToChattogram", dhakaToChattogram in 190.0..240.0)

        val cadets = listOf(
            com.example.data.model.CadetProfile(
                userId = "c1",
                displayName = "Cadet A",
                currentDistrict = "Dhaka",
                isLocationShared = true
            ),
            com.example.data.model.CadetProfile(
                userId = "c2",
                displayName = "Cadet B",
                currentDistrict = "Dhaka",
                isLocationShared = true
            ),
            com.example.data.model.CadetProfile(
                userId = "c3",
                displayName = "Cadet C",
                currentDistrict = "Sylhet",
                isLocationShared = true
            ),
            com.example.data.model.CadetProfile(
                userId = "c4",
                displayName = "Cadet Hidden",
                currentDistrict = "Sylhet",
                isLocationShared = false
            )
        )
        val summary = GeajaoConstants.aggregateDistrictPresence(cadets)
        assertEquals("Dhaka", summary.first().district.name)
        assertEquals(2, summary.first().count)
        assertEquals("Sylhet", summary[1].district.name)
        assertEquals(1, summary[1].count)

        val pendingChangeProfile = com.example.data.model.CadetProfile(
            userId = "p1",
            displayName = "Cadet P",
            cadetNumber = "101",
            batchYear = "Batch 54",
            academyHouse = "CCR",
            verificationStatus = GeajaoConstants.STATUS_APPROVED,
            pendingCadetNumber = "102",
            pendingChangeStatus = GeajaoConstants.STATUS_PENDING,
            badges = listOf(GeajaoConstants.BADGE_CADET, GeajaoConstants.BADGE_BEST_PLAYER)
        )
        assertTrue(pendingChangeProfile.hasPendingDetailChange)
        assertTrue(pendingChangeProfile.allEffectiveBadges.contains(GeajaoConstants.BADGE_BEST_PLAYER))
        assertTrue(GeajaoConstants.ALL_ASSIGNABLE_BADGES_ADMIN.contains(GeajaoConstants.BADGE_BEST_PLAYER))
    }

    @Test
    fun `regional weather mapping resolves rain sunny warm hazy and cold moods`() {
        assertEquals(
            com.example.data.weather.WeatherCondition.RAIN,
            com.example.data.weather.RegionalWeatherService.mapWmoToCondition(weatherCode = 61, temperatureC = 26.0, humidityPct = 88)
        )
        assertEquals(
            com.example.data.weather.WeatherCondition.RAIN,
            com.example.data.weather.RegionalWeatherService.mapWmoToCondition(weatherCode = 95, temperatureC = 29.0, humidityPct = 85)
        )
        assertEquals(
            com.example.data.weather.WeatherCondition.HAZY,
            com.example.data.weather.RegionalWeatherService.mapWmoToCondition(weatherCode = 45, temperatureC = 21.0, humidityPct = 90)
        )
        assertEquals(
            com.example.data.weather.WeatherCondition.COLD,
            com.example.data.weather.RegionalWeatherService.mapWmoToCondition(weatherCode = 0, temperatureC = 14.0, humidityPct = 55)
        )
        assertEquals(
            com.example.data.weather.WeatherCondition.SUNNY_WARM,
            com.example.data.weather.RegionalWeatherService.mapWmoToCondition(weatherCode = 0, temperatureC = 32.0, humidityPct = 48)
        )
        assertEquals(
            com.example.data.weather.WeatherCondition.CLEAR_CALM,
            com.example.data.weather.RegionalWeatherService.mapWmoToCondition(weatherCode = 2, temperatureC = 22.0, humidityPct = 58)
        )
    }

    @Test
    fun `startup chime pcm synthesis and weather intensity preference bounds`() {
        val pcm = com.example.ui.components.StartupSoundEngine.generateStartupChimePcm()
        val expectedSamples = (com.example.ui.components.StartupSoundEngine.SAMPLE_RATE *
            com.example.ui.components.StartupSoundEngine.DURATION_SECONDS).toInt()
        assertEquals(expectedSamples, pcm.size)
        val peak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
        assertTrue("Expected audible chime peak > 1000, got $peak", peak > 1000)
        assertTrue("Expected no clipping beyond Short.MAX_VALUE, got $peak", peak <= Short.MAX_VALUE.toInt())

        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.weather.WeatherPreferences.init(context)
        val defaultIntensity = com.example.data.weather.WeatherPreferences.effectIntensity.value
        assertTrue("Default intensity out of range: $defaultIntensity", defaultIntensity in 0.3f..1.5f)
        com.example.data.weather.WeatherPreferences.setEffectIntensity(context, 0.75f)
        assertEquals(0.75f, com.example.data.weather.WeatherPreferences.effectIntensity.value, 0.001f)
        com.example.data.weather.WeatherPreferences.setEffectIntensity(context, 9.9f)
        assertEquals(1.5f, com.example.data.weather.WeatherPreferences.effectIntensity.value, 0.001f)
    }

    @Test
    fun `tournament statistics dashboard calculates win loss ratios streaks match history and kpis`() {
        val regs = listOf(
            com.example.data.model.TournamentRegistration(
                id = "reg_1",
                gameId = com.example.data.model.TournamentGame.FC_MOBILE.id,
                userId = "u_alpha",
                playerName = "Alpha",
                inGameName = "AlphaFC",
                college = "CCR",
                intake = "Batch 54",
                status = "REGISTERED"
            ),
            com.example.data.model.TournamentRegistration(
                id = "reg_2",
                gameId = com.example.data.model.TournamentGame.FC_MOBILE.id,
                userId = "u_bravo",
                playerName = "Bravo",
                inGameName = "BravoFC",
                college = "FCC",
                intake = "Batch 53",
                status = "REGISTERED"
            )
        )
        val fixtures = listOf(
            com.example.data.model.TournamentFixture(
                id = "fx_1",
                gameId = com.example.data.model.TournamentGame.FC_MOBILE.id,
                roundLabel = "Match 1",
                playerA = "Alpha",
                collegeA = "CCR",
                playerB = "Bravo",
                collegeB = "FCC",
                scoreA = 3,
                scoreB = 1,
                status = "COMPLETED"
            ),
            com.example.data.model.TournamentFixture(
                id = "fx_2",
                gameId = com.example.data.model.TournamentGame.FC_MOBILE.id,
                roundLabel = "Match 2",
                playerA = "Bravo",
                collegeA = "FCC",
                playerB = "Alpha",
                collegeB = "CCR",
                scoreA = 0,
                scoreB = 2,
                status = "COMPLETED"
            ),
            com.example.data.model.TournamentFixture(
                id = "fx_3",
                gameId = com.example.data.model.TournamentGame.FC_MOBILE.id,
                roundLabel = "Final",
                playerA = "Alpha",
                collegeA = "CCR",
                playerB = "Bravo",
                collegeB = "FCC",
                scoreA = 0,
                scoreB = 0,
                status = "UPCOMING"
            )
        )
        val awards = listOf(
            com.example.data.model.TournamentAward(
                id = "aw_1",
                scopeId = com.example.data.model.TournamentGame.FC_MOBILE.id,
                period = com.example.data.model.AwardPeriod.WEEK.id,
                playerName = "Alpha",
                playerId = "u_alpha",
                college = "CCR"
            )
        )

        val stats = GeajaoConstants.computeCadetTournamentStats(
            gameId = com.example.data.model.TournamentGame.FC_MOBILE.id,
            registrations = regs,
            standings = emptyList(),
            fixtures = fixtures,
            awards = awards
        )
        assertEquals(2, stats.size)
        val alpha = stats.first()
        assertEquals("Alpha", alpha.playerName)
        assertEquals(2, alpha.matchesPlayed)
        assertEquals(2, alpha.won)
        assertEquals(0, alpha.lost)
        assertEquals(100f, alpha.winRatePct, 0.01f)
        assertEquals(2f, alpha.winLossRatio, 0.01f)
        assertEquals(6, alpha.points)
        assertEquals(3f, alpha.pointsPerMatch, 0.01f)
        assertEquals(5, alpha.scoreFor)
        assertEquals(1, alpha.scoreAgainst)
        assertEquals(4, alpha.scoreDiff)
        assertEquals("W2", alpha.currentStreakLabel)
        assertEquals(3, alpha.matchHistory.size)
        assertEquals(1, alpha.awardCount)
        assertTrue(alpha.performanceScore >= 85)

        val agg = GeajaoConstants.computeGameAggregateStats(
            gameId = com.example.data.model.TournamentGame.FC_MOBILE.id,
            registrations = regs,
            standings = emptyList(),
            fixtures = fixtures,
            cadetStats = stats
        )
        assertEquals(2, agg.totalRegistered)
        assertEquals(4, agg.totalMatchesPlayed)
        assertEquals(2, agg.totalWins)
        assertEquals(2, agg.totalLosses)
        assertEquals(2, agg.completedFixtures)
        assertEquals(3, agg.totalFixtures)
        assertEquals("Alpha", agg.topPlayerName)
    }

    @Test
    fun `tournament resignation lock and cadet profile avatar field`() {
        val upcomingOnly = listOf(
            com.example.data.model.TournamentFixture(
                id = "fx1",
                gameId = com.example.data.model.TournamentGame.FREE_FIRE.id,
                status = "UPCOMING"
            )
        )
        val zeroStandings = listOf(
            com.example.data.model.TournamentStanding(
                id = "st1",
                gameId = com.example.data.model.TournamentGame.FREE_FIRE.id,
                matchesPlayed = 0,
                won = 0,
                drew = 0,
                lost = 0
            )
        )
        assertFalse(
            GeajaoConstants.isTournamentInProgress(
                com.example.data.model.TournamentGame.FREE_FIRE.id,
                upcomingOnly,
                zeroStandings
            )
        )

        val liveFixture = listOf(
            com.example.data.model.TournamentFixture(
                id = "fx2",
                gameId = com.example.data.model.TournamentGame.FREE_FIRE.id,
                status = "LIVE"
            )
        )
        assertTrue(
            GeajaoConstants.isTournamentInProgress(
                com.example.data.model.TournamentGame.FREE_FIRE.id,
                liveFixture,
                emptyList()
            )
        )
        // Other game remains open for resignation
        assertFalse(
            GeajaoConstants.isTournamentInProgress(
                com.example.data.model.TournamentGame.FC_MOBILE.id,
                liveFixture,
                emptyList()
            )
        )

        val activeStandings = listOf(
            com.example.data.model.TournamentStanding(
                id = "st2",
                gameId = com.example.data.model.TournamentGame.E_FOOTBALL.id,
                matchesPlayed = 1,
                won = 1
            )
        )
        assertTrue(
            GeajaoConstants.isTournamentInProgress(
                com.example.data.model.TournamentGame.E_FOOTBALL.id,
                emptyList(),
                activeStandings
            )
        )

        val cadet = com.example.data.model.CadetProfile(displayName = "Test Cadet")
        assertEquals("", cadet.avatarImageBase64)
        val withAvatar = cadet.copy(avatarImageBase64 = "data:image/jpeg;base64,AAAA")
        assertEquals("data:image/jpeg;base64,AAAA", withAvatar.avatarImageBase64)
    }

    @Test
    fun audioSettingsPreferencesAndSoundSynthesis() {
        val prefs = com.example.ui.components.AudioPreferences
        prefs.resetDefaults(null)
        assertFalse(prefs.isMuted)
        assertTrue(prefs.startupSoundEnabled)
        assertTrue(prefs.buttonSoundEnabled)
        assertEquals(com.example.ui.components.AppSoundStyle.CHIME, prefs.soundStyle)
        assertTrue(prefs.effectiveStartupVolume() > 0f)
        assertTrue(prefs.effectiveButtonVolume() > 0f)

        // Volume clamps cleanly to 0..1
        prefs.setMasterVolume(null, 1.8f)
        assertEquals(1f, prefs.masterVolume, 0.001f)
        prefs.setMasterVolume(null, -0.4f)
        assertEquals(0f, prefs.masterVolume, 0.001f)
        prefs.setMasterVolume(null, 0.6f)

        // Master mute silences both startup and button effective volumes
        prefs.setMuted(null, true)
        assertEquals(0f, prefs.effectiveStartupVolume(), 0.0001f)
        assertEquals(0f, prefs.effectiveButtonVolume(), 0.0001f)

        // Individual toggles silence independently when unmuted
        prefs.setMuted(null, false)
        prefs.setStartupSoundEnabled(null, false)
        assertEquals(0f, prefs.effectiveStartupVolume(), 0.0001f)
        assertEquals(0.6f, prefs.effectiveButtonVolume(), 0.0001f)

        prefs.setStartupSoundEnabled(null, true)
        prefs.setButtonSoundEnabled(null, false)
        assertEquals(0.6f, prefs.effectiveStartupVolume(), 0.0001f)
        assertEquals(0f, prefs.effectiveButtonVolume(), 0.0001f)

        // Zero volume produces completely silent PCM buffers
        val silentChime = com.example.ui.components.StartupSoundEngine.generateStartupChimePcm(
            sampleRate = 8000,
            volume = 0f,
            style = com.example.ui.components.AppSoundStyle.COSMIC
        )
        assertTrue(silentChime.all { it.toInt() == 0 })

        // Distinct non-empty waveforms for startup styles and interaction clicks
        val chimePcm = com.example.ui.components.StartupSoundEngine.generateStartupChimePcm(
            sampleRate = 8000,
            volume = 0.8f,
            style = com.example.ui.components.AppSoundStyle.CHIME
        )
        val cosmicPcm = com.example.ui.components.StartupSoundEngine.generateStartupChimePcm(
            sampleRate = 8000,
            volume = 0.8f,
            style = com.example.ui.components.AppSoundStyle.COSMIC
        )
        assertTrue(chimePcm.any { it.toInt() != 0 })
        assertTrue(cosmicPcm.any { it.toInt() != 0 })
        assertFalse(chimePcm.contentEquals(cosmicPcm))

        val clickPcm = com.example.ui.components.StartupSoundEngine.generateInteractionPcm(
            kind = com.example.ui.components.InteractionSoundKind.CLICK,
            sampleRate = 8000,
            volume = 0.8f,
            style = com.example.ui.components.AppSoundStyle.CRISP
        )
        assertTrue(clickPcm.isNotEmpty() && clickPcm.any { it.toInt() != 0 })

        prefs.resetDefaults(null)
    }

    @Test
    fun waveformAndMusicalNoteLogic() {
        // Muted waveform always stays flat at baseline
        val mutedBar = com.example.ui.components.computeWaveformBarAmplitude(
            barIndex = 12,
            barCount = 24,
            phaseRad = 1.2f,
            amplitudeScale = 1f,
            isMuted = true
        )
        assertEquals(0.08f, mutedBar, 0.001f)

        // Active center bar stays within normalized bounds and exceeds muted baseline
        val activeBar = com.example.ui.components.computeWaveformBarAmplitude(
            barIndex = 12,
            barCount = 24,
            phaseRad = 1.2f,
            amplitudeScale = 0.9f,
            style = com.example.ui.components.AppSoundStyle.CRISP,
            burstEnergy = 0.8f,
            isMuted = false
        )
        assertTrue(activeBar in 0.08f..1f)
        assertTrue(activeBar > mutedBar)

        // Musical note synthesizer returns silent PCM for zero volume and audio for positive volume
        val silentNote = com.example.ui.components.StartupSoundEngine.generateMusicalNotePcm(
            freqHz = 523.25,
            durationSec = 0.1,
            sampleRate = 8000,
            volume = 0f
        )
        assertTrue(silentNote.all { it.toInt() == 0 })

        val audibleNote = com.example.ui.components.StartupSoundEngine.generateMusicalNotePcm(
            freqHz = 659.25,
            durationSec = 0.1,
            sampleRate = 8000,
            volume = 0.7f
        )
        assertTrue(audibleNote.any { it.toInt() != 0 })
    }

    @Test
    fun creativeMotionLabHelpersTest() {
        // Reduce Motion honours manual override first, then system flag
        assertTrue(com.example.ui.components.MotionPreferences.resolveReduceMotion(systemReduced = true, manualOverride = null))
        assertFalse(com.example.ui.components.MotionPreferences.resolveReduceMotion(systemReduced = false, manualOverride = null))
        assertFalse(com.example.ui.components.MotionPreferences.resolveReduceMotion(systemReduced = true, manualOverride = false))
        assertTrue(com.example.ui.components.MotionPreferences.resolveReduceMotion(systemReduced = false, manualOverride = true))

        // Glass shatter generates uneven shards that disperse and fade out
        val shards = com.example.ui.components.generateGlassShards()
        assertTrue(shards.size >= 8)
        val t0 = com.example.ui.components.computeShardTransform(shards.first(), 0f)
        val t1 = com.example.ui.components.computeShardTransform(shards.first(), 1f)
        assertEquals(1f, t0.alpha, 0.001f)
        assertEquals(0f, t1.alpha, 0.001f)
        assertTrue(t1.dyFrac > t0.dyFrac)

        // Photo trail cycles through 10 unique campus postcards
        assertEquals(10, com.example.ui.components.PHOTO_TRAIL_DECK.size)

        // Sunset scroll shifts headline and star visibility from day to night
        val day = com.example.ui.components.interpolateSunsetSky(0f)
        val dusk = com.example.ui.components.interpolateSunsetSky(0.45f)
        val night = com.example.ui.components.interpolateSunsetSky(1f)
        assertEquals(0f, day.starAlpha, 0.001f)
        assertEquals("Stay for the last light.", dusk.headline)
        assertEquals("Then stay for the stars.", night.headline)
        assertEquals(1f, night.starAlpha, 0.001f)
        assertTrue(night.sunYFrac > day.sunYFrac)

        // Book flip turns smoothly from 0 to -180 degrees
        assertEquals(0f, com.example.ui.components.computeBookFlipAngle(0f), 0.001f)
        assertEquals(-90f, com.example.ui.components.computeBookFlipAngle(0.5f), 0.001f)
        assertEquals(-180f, com.example.ui.components.computeBookFlipAngle(1f), 0.001f)

        // Eye pupil clamps within max radius
        val clamped = com.example.ui.components.computeEyePupilOffset(
            touch = androidx.compose.ui.geometry.Offset(1000f, 0f),
            eyeCenter = androidx.compose.ui.geometry.Offset(0f, 0f),
            maxOffsetPx = 8f
        )
        assertEquals(8f, clamped.x, 0.01f)
        assertEquals(0f, clamped.y, 0.01f)
    }

    @Test
    fun snowGlobeToggleThreeActPhysicsTest() {
        val posStart = com.example.ui.components.SnowGlobePhysics.posOf(0f)
        val posMid = com.example.ui.components.SnowGlobePhysics.posOf(0.45f)
        val posEnd = com.example.ui.components.SnowGlobePhysics.posOf(1f)
        assertEquals(0f, posStart, 0.001f)
        assertTrue("Marble should pause near center during golden hour/dawn", posMid in 0.45f..0.55f)
        assertEquals(1f, posEnd, 0.001f)

        val day = com.example.ui.components.SnowGlobePhysics.dayOf(0f)
        val golden = com.example.ui.components.SnowGlobePhysics.dayOf(0.45f)
        val night = com.example.ui.components.SnowGlobePhysics.dayOf(1f)
        assertEquals(0f, day, 0.001f)
        assertTrue("Middle act should hold golden hour/dawn range", golden in 0.42f..0.52f)
        assertEquals(1f, night, 0.001f)

        assertEquals(0f, com.example.ui.components.SnowGlobePhysics.midAmount(0f), 0.001f)
        assertEquals(1f, com.example.ui.components.SnowGlobePhysics.midAmount(0.45f), 0.001f)
        assertEquals(0f, com.example.ui.components.SnowGlobePhysics.midAmount(1f), 0.001f)
    }

    @Test
    fun profileCompletionHelperTest() {
        val empty = com.example.ui.components.computeProfileCompletion("", "", "", "", "", "")
        assertEquals(0, empty.completed)
        assertEquals(6, empty.total)
        assertEquals(0, empty.percent)

        val partial = com.example.ui.components.computeProfileCompletion("Sinan", "1234", "54", "", "", "")
        assertEquals(3, partial.completed)
        assertEquals(50, partial.percent)
        assertEquals("Write a short bio", partial.nextHint)

        val full = com.example.ui.components.computeProfileCompletion("Sinan", "1234", "54", "Cadet", "img", "id")
        assertEquals(6, full.completed)
        assertEquals(100, full.percent)
        assertEquals("Profile complete", full.nextHint)
    }

    @Test
    fun callSessionFreshnessAndTerminalTest() {
        val nowMs = 1_700_000_000_000L
        val freshTs = com.google.firebase.Timestamp(java.util.Date(nowMs - 10_000L))
        val twoMinTs = com.google.firebase.Timestamp(java.util.Date(nowMs - 120_000L))
        val staleTs = com.google.firebase.Timestamp(java.util.Date(nowMs - 6 * 60_000L))

        val freshRinging = com.example.data.model.CallSession(
            id = "c_fresh",
            status = "RINGING",
            createdAt = freshTs,
            updatedAt = freshTs
        )
        assertTrue(freshRinging.isActiveAndFresh(nowMs))
        assertFalse(freshRinging.isTerminal)

        val skewedRinging = com.example.data.model.CallSession(
            id = "c_skewed",
            status = "RINGING",
            createdAt = twoMinTs,
            updatedAt = twoMinTs
        )
        assertTrue(skewedRinging.isActiveAndFresh(nowMs))
        assertFalse(skewedRinging.isActiveAndFresh(nowMs, ringingTimeoutMs = 45_000L))

        val staleRinging = com.example.data.model.CallSession(
            id = "c_stale",
            status = "RINGING",
            createdAt = staleTs,
            updatedAt = staleTs
        )
        assertFalse(staleRinging.isActiveAndFresh(nowMs))

        val connectedCall = com.example.data.model.CallSession(
            id = "c_conn",
            status = "CONNECTED",
            createdAt = staleTs,
            updatedAt = staleTs
        )
        assertTrue(connectedCall.isActiveAndFresh(nowMs))
        assertFalse(connectedCall.isTerminal)

        listOf("ENDED", "DECLINED", "MISSED").forEach { terminalStatus ->
            val termCall = com.example.data.model.CallSession(
                id = "c_$terminalStatus",
                status = terminalStatus,
                createdAt = freshTs,
                updatedAt = freshTs
            )
            assertTrue(termCall.isTerminal)
            assertFalse(termCall.isActiveAndFresh(nowMs))
        }
    }

    @Test
    fun firestoreBooleanPropertyNamesPreservedTest() {
        val pn = com.google.firebase.firestore.PropertyName::class.java
        fun assertBoth(clazz: Class<*>, name: String) {
            assertEquals(name, clazz.getMethod(name).getAnnotation(pn)?.value)
            assertEquals(name, clazz.getDeclaredField(name).getAnnotation(pn)?.value)
        }

        assertBoth(com.example.data.model.CadetProfile::class.java, "isLocationShared")
        assertBoth(com.example.data.model.ChatRoom::class.java, "isEncrypted")
        assertBoth(com.example.data.model.CallSession::class.java, "isCallerMuted")
        assertBoth(com.example.data.model.CallSession::class.java, "isCalleeMuted")
        assertBoth(com.example.data.model.CallSession::class.java, "isVideoEnabled")
        assertBoth(com.example.data.model.PushNotificationEvent::class.java, "isDelivered")
    }

    @Test
    fun declinedCallNotificationSuppressionTest() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val callId = "call_decline_test_1"
        assertFalse(com.example.notifications.GeajaoNotificationHelper.isCallDismissedOrDeclined(context, callId))
        com.example.notifications.GeajaoNotificationHelper.markCallDismissedOrDeclined(
            context,
            callId,
            com.example.notifications.GeajaoNotificationHelper.CALL_OUTCOME_DECLINED
        )
        assertTrue(com.example.notifications.GeajaoNotificationHelper.isCallDismissedOrDeclined(context, callId))
        assertEquals(
            com.example.notifications.GeajaoNotificationHelper.CALL_OUTCOME_DECLINED,
            com.example.notifications.GeajaoNotificationHelper.getCallOutcomeLabel(context, callId)
        )
    }
}

