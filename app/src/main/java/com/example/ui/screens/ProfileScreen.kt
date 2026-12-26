package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.crypto.TacticalCryptoEngine
import com.example.data.model.CadetProfile
import com.example.data.model.GeajaoConstants
import com.example.data.weather.WeatherPreferences
import com.example.ui.components.AudioSettingsCard
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.CadetCollegeGridSelector
import com.example.ui.components.CadetStatusSegmentedSelector
import com.example.ui.components.CreativeMotionLabDialog
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.MadeByMukhoshBrandCard
import com.example.ui.components.MagneticCtaButton
import com.example.ui.components.MorphUploadState
import com.example.ui.components.MorphingUploadProgressButton
import com.example.ui.components.OfficialContactAndGuideCard
import com.example.ui.components.ProfileHeroCard
import com.example.ui.components.ProfileSectionHeader
import com.example.ui.components.SnowGlobeToggleSwitch
import com.example.ui.components.VelocityTiltSlider
import com.example.ui.components.WeatherMoodTileStrip
import com.example.ui.theme.CrimsonHonor
import com.example.ui.theme.ThemePreferences
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(
    profile: CadetProfile?,
    effectiveUserBadges: List<String> = emptyList(),
    mukhoshLogoBase64: String = "",
    onUploadMukhoshLogo: (String) -> Unit = {},
    onOpenDistrictMap: () -> Unit = {},
    onSaveProfile: (
        displayName: String,
        cadetNumber: String,
        batchYear: String,
        cadetCollege: String,
        bio: String,
        idCardBase64: String,
        idCardNote: String,
        cadetStatusBadge: String
    ) -> Unit,
    onUploadAvatar: (String) -> Unit = {},
    onSignOut: () -> Unit,
    onOpenUserGuide: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDarkMode by ThemePreferences.isDarkModeFlow.collectAsStateWithLifecycle()

    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var cadetNumber by remember(profile?.cadetNumber) { mutableStateOf(profile?.cadetNumber.orEmpty()) }
    var batchYear by remember(profile?.batchYear) { mutableStateOf(profile?.batchYear.orEmpty()) }
    var selectedCollege by remember(profile?.cadetCollege) {
        mutableStateOf(profile?.cadetCollege ?: GeajaoConstants.CADET_COLLEGES.first())
    }
    var selectedCadetStatus by remember(profile?.primaryBadge, profile?.badges) {
        mutableStateOf(profile?.cadetStatusBadge ?: GeajaoConstants.BADGE_CADET)
    }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
    var idCardNote by remember(profile?.idCardNote) { mutableStateOf(profile?.idCardNote.orEmpty()) }
    var idCardBase64 by remember(profile?.idCardImageBase64) { mutableStateOf(profile?.idCardImageBase64.orEmpty()) }
    var avatarBase64 by remember(profile?.avatarImageBase64) { mutableStateOf(profile?.avatarImageBase64.orEmpty()) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var showMotionLab by remember { mutableStateOf(false) }

    val hasUnsavedChanges by remember(
        profile,
        displayName,
        cadetNumber,
        batchYear,
        selectedCollege,
        selectedCadetStatus,
        bio,
        idCardNote,
        idCardBase64
    ) {
        derivedStateOf {
            displayName != profile?.displayName.orEmpty() ||
                cadetNumber != profile?.cadetNumber.orEmpty() ||
                batchYear != profile?.batchYear.orEmpty() ||
                selectedCollege != (profile?.cadetCollege ?: GeajaoConstants.CADET_COLLEGES.first()) ||
                selectedCadetStatus != (profile?.cadetStatusBadge ?: GeajaoConstants.BADGE_CADET) ||
                bio != profile?.bio.orEmpty() ||
                idCardNote != profile?.idCardNote.orEmpty() ||
                idCardBase64 != profile?.idCardImageBase64.orEmpty()
        }
    }

    val uiScope = rememberCoroutineScope()
    var uploadState by remember(idCardBase64) {
        mutableStateOf(if (idCardBase64.isNotBlank()) MorphUploadState.COMPLETED else MorphUploadState.IDLE)
    }
    var uploadProgress by remember { mutableFloatStateOf(0f) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uiScope.launch {
                isUploadingAvatar = true
                val encoded = withContext(Dispatchers.IO) {
                    TacticalCryptoEngine.encodeUriToCompactBase64(context, uri)
                }
                if (encoded != null) {
                    avatarBase64 = encoded
                    onUploadAvatar(encoded)
                } else {
                    Toast.makeText(context, "Could not process selected photo. Try another image.", Toast.LENGTH_SHORT).show()
                }
                isUploadingAvatar = false
            }
        }
    }

    val idCardPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uiScope.launch {
                uploadState = MorphUploadState.UPLOADING
                uploadProgress = 0.08f
                delay(140L)
                uploadProgress = 0.36f
                val encoded = withContext(Dispatchers.IO) {
                    TacticalCryptoEngine.encodeUriToCompactBase64(context, uri)
                }
                delay(180L)
                uploadProgress = 0.78f
                delay(160L)
                uploadProgress = 1f
                if (encoded != null) {
                    idCardBase64 = encoded
                } else {
                    Toast.makeText(context, "Could not read ID card image. Try another photo.", Toast.LENGTH_SHORT).show()
                }
                delay(150L)
                uploadState = if (idCardBase64.isNotBlank()) MorphUploadState.COMPLETED else MorphUploadState.IDLE
            }
        }
    }

    val launchAvatarPicker = {
        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("profile_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Flagship Hero Profile Card with Banner, Avatar Badge, Stats & Completion Meter
        item {
            ProfileHeroCard(
                profile = profile,
                displayName = displayName,
                cadetNumber = cadetNumber,
                batchYear = batchYear,
                selectedCollege = selectedCollege,
                selectedCadetStatus = selectedCadetStatus,
                bio = bio,
                avatarBase64 = avatarBase64,
                idCardBase64 = idCardBase64,
                effectiveUserBadges = effectiveUserBadges,
                mukhoshLogoBase64 = mukhoshLogoBase64,
                isUploadingAvatar = isUploadingAvatar,
                onPickAvatar = launchAvatarPicker,
                onOpenDistrictMap = onOpenDistrictMap
            )
        }

        // 2. Appearance & Atmosphere Card with Featured Snow Globe Day/Night Toggle
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_settings_theme_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ProfileSectionHeader(
                        icon = Icons.Default.Palette,
                        title = "Appearance & Sky Theme",
                        subtitle = if (isDarkMode) "Night mode active (Deep Teal UI)" else "Day mode active (Ice Mint UI)"
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isDarkMode) "Nighttime Globe" else "Daytime Globe",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap the glass globe to roll through Golden Hour & Dawn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            SnowGlobeToggleSwitch(
                                checked = isDarkMode,
                                onCheckedChange = { ThemePreferences.setDarkMode(context, it) },
                                width = 102.dp,
                                height = 62.dp,
                                modifier = Modifier.testTag("dark_mode_toggle_switch")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val themeOptions = listOf(
                            Triple(true, "Dark Mode", Icons.Default.DarkMode to "theme_chip_dark"),
                            Triple(false, "Light Mode", Icons.Default.LightMode to "theme_chip_light")
                        )
                        themeOptions.forEach { (darkOption, label, iconAndTag) ->
                            val selected = isDarkMode == darkOption
                            Surface(
                                onClick = { ThemePreferences.setDarkMode(context, darkOption) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    com.example.ui.theme.TealOcean
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        com.example.ui.theme.AquaMint
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag(iconAndTag.second)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = iconAndTag.first,
                                        contentDescription = label,
                                        tint = if (selected) com.example.ui.theme.IceMintBg else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) com.example.ui.theme.IceMintBg else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val isWeatherEnabled by WeatherPreferences.isWeatherEffectsEnabled.collectAsStateWithLifecycle()
                    val weatherOverride by WeatherPreferences.overrideCondition.collectAsStateWithLifecycle()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Regional Weather Theme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isWeatherEnabled) {
                                    "Active: ${weatherOverride?.displayLabel ?: "Auto (Live Region)"}"
                                } else {
                                    "Weather colors and sky effects disabled"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SnowGlobeToggleSwitch(
                            checked = isWeatherEnabled,
                            onCheckedChange = { WeatherPreferences.setWeatherEffectsEnabled(context, it) },
                            modifier = Modifier.testTag("profile_weather_theme_switch")
                        )
                    }

                    if (isWeatherEnabled) {
                        val weatherIntensity by WeatherPreferences.effectIntensity.collectAsStateWithLifecycle()
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Weather Effect Intensity",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            VelocityTiltSlider(
                                value = weatherIntensity,
                                onValueChange = { WeatherPreferences.setEffectIntensity(context, it) },
                                valueRange = 0.3f..1.5f,
                                labelFormatter = { "${(it * 100).roundToInt()}%" },
                                modifier = Modifier.testTag("profile_weather_intensity_slider")
                            )
                        }
                    }

                    WeatherMoodTileStrip(
                        selectedCondition = weatherOverride,
                        onSelectCondition = { WeatherPreferences.setOverrideCondition(context, it) }
                    )
                }
            }
        }

        // 3. Audio & Sound Effects Settings Panel
        item {
            AudioSettingsCard()
        }

        // 4. Motion FX Lab Entry
        item {
            LiquidGlassPillButton(
                text = "Open Motion FX Lab (10 Effects)",
                onClick = { showMotionLab = true },
                darkGlass = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_motion_fx_lab_button")
            )
        }

        // 5. Personal Profile Customization Form
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileSectionHeader(
                        icon = Icons.Default.Edit,
                        title = "Personal Profile Details",
                        subtitle = "Keep your cadet identity up to date"
                    )

                    if (profile?.hasPendingDetailChange == true) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_pending_change_banner")
                        ) {
                            Text(
                                text = "Pending Admin/Mod approval: ${profile.pendingCadetNumber.ifBlank { profile.cadetNumber }} • ${profile.pendingBatchYear.ifBlank { profile.batchYear }} • ${profile.pendingCollege.ifBlank { profile.cadetCollege }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (profile?.isApproved == true) {
                        Text(
                            text = "Note: Changes to Cadet No, Intake, or College require Admin or Mod approval.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = cadetNumber,
                            onValueChange = { cadetNumber = it },
                            label = { Text("Cadet Number") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_number_input")
                        )
                        OutlinedTextField(
                            value = batchYear,
                            onValueChange = { batchYear = it },
                            label = { Text("Batch / Intake") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_batch_input")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = "Cadet Status",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Cadet Status: $selectedCadetStatus",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    CadetStatusSegmentedSelector(
                        selectedStatus = selectedCadetStatus,
                        onSelectStatus = { selectedCadetStatus = it },
                        cadetTestTag = "profile_status_chip_cadet",
                        exCadetTestTag = "profile_status_chip_ex_cadet"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "Cadet College",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Cadet College: $selectedCollege",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    CadetCollegeGridSelector(
                        selectedCollege = selectedCollege,
                        onSelectCollege = { selectedCollege = it },
                        gridTestTag = "profile_college_selector",
                        chipTestTagPrefix = "profile_college_chip_"
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio") },
                        placeholder = { Text("Share your house, sports, or motto...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_bio_input")
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    ProfileSectionHeader(
                        icon = Icons.Default.Badge,
                        title = "Cadet ID Verification",
                        subtitle = "Upload a photo or generate a Digital ID"
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Base64ImagePreview(
                            dataUri = idCardBase64,
                            contentDescription = "Cadet ID Card",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .padding(6.dp)
                        )
                    }

                    OutlinedTextField(
                        value = idCardNote,
                        onValueChange = { idCardNote = it.take(120) },
                        label = { Text("ID Card Note (optional)") },
                        placeholder = { Text("e.g., Batch 54 official card, issued 2024") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_id_card_note_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MorphingUploadProgressButton(
                            state = uploadState,
                            progress = uploadProgress,
                            idleLabel = "Upload ID",
                            completedLabel = "Replace ID",
                            onIdleClick = {
                                idCardPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onCompletedClick = {
                                idCardPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_update_id_card_button")
                        )
                        OutlinedButton(
                            onClick = {
                                if (displayName.isNotBlank() && cadetNumber.isNotBlank() && batchYear.isNotBlank()) {
                                    idCardBase64 = TacticalCryptoEngine.generateOfficialCadetIdCardBase64(
                                        displayName = displayName,
                                        cadetNumber = cadetNumber,
                                        batchYear = batchYear,
                                        cadetCollege = selectedCollege,
                                        trackLabel = selectedCadetStatus
                                    )
                                }
                            },
                            enabled = displayName.isNotBlank() && cadetNumber.isNotBlank() && batchYear.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_generate_digital_id_button")
                        ) {
                            Icon(Icons.Default.Badge, contentDescription = "Digital ID Card", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Digital ID", maxLines = 1, softWrap = false)
                        }
                    }

                    AnimatedVisibility(
                        visible = hasUnsavedChanges,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_unsaved_banner")
                        ) {
                            Text(
                                text = "You have unsaved profile changes — tap Save Profile below.",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    MagneticCtaButton(
                        text = if (hasUnsavedChanges) "Save Changes" else "Save Profile",
                        icon = Icons.Default.Edit,
                        onClick = {
                            onSaveProfile(
                                displayName,
                                cadetNumber,
                                batchYear,
                                selectedCollege,
                                bio,
                                idCardBase64,
                                idCardNote,
                                selectedCadetStatus
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_save_button")
                    )
                }
            }
        }

        // 6. Made By Mukhosh Brand Card
        item {
            MadeByMukhoshBrandCard(
                mukhoshLogoBase64 = mukhoshLogoBase64,
                isAdminEditable = false
            )
        }

        // 7. Official Contact & User Guide
        item {
            OfficialContactAndGuideCard(
                onOpenUserGuide = onOpenUserGuide
            )
        }

        // 8. Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CrimsonHonor.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign Out",
                    tint = CrimsonHonor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = CrimsonHonor, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showMotionLab) {
        CreativeMotionLabDialog(onDismiss = { showMotionLab = false })
    }
}
