package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.BangladeshDistrict
import com.example.data.model.CadetProfile
import com.example.data.model.GeajaoConstants
import com.example.data.model.UiState
import com.example.ui.components.CadetAvatarCircle
import com.example.ui.components.CadetRoleBadgePill
import com.example.ui.components.GeajaoShimmerCardSkeleton
import com.example.ui.components.SquashToggleSwitch
import com.example.ui.theme.AmberHonor
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GeajaoBluePrimary
import com.example.ui.theme.geajaoPrimaryBlueGradient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

// Bounding box for Bangladesh map projection
private const val BD_MIN_LAT = 20.65
private const val BD_MAX_LAT = 26.70
private const val BD_MIN_LON = 87.95
private const val BD_MAX_LON = 92.75

private val BANGLADESH_OUTLINE_COORDS = listOf(
    26.63 to 88.40, 26.35 to 88.95, 26.15 to 89.65, 25.75 to 89.88,
    25.20 to 89.95, 25.18 to 90.85, 25.16 to 91.65, 25.00 to 92.35,
    24.45 to 92.20, 23.90 to 91.50, 23.45 to 91.35, 22.95 to 91.55,
    23.40 to 91.95, 23.15 to 92.35, 22.25 to 92.55, 21.30 to 92.35,
    20.75 to 92.32, 21.25 to 91.95, 22.05 to 91.85, 22.65 to 91.50,
    22.50 to 91.05, 22.10 to 90.65, 21.85 to 90.10, 21.65 to 89.55,
    21.80 to 89.05, 22.75 to 88.90, 23.60 to 88.55, 24.45 to 88.15,
    25.20 to 88.85, 25.65 to 88.45, 26.15 to 88.20
)

@Composable
fun DistrictMapScreen(
    currentUserId: String,
    currentProfile: CadetProfile?,
    allCadetsState: UiState<List<CadetProfile>>,
    onUpdateMyLocation: (district: String, lat: Double, lon: Double, isShared: Boolean) -> Unit,
    onStartChatWithCadet: (CadetProfile) -> Unit,
    onSendFriendRequest: (CadetProfile) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allCadets = (allCadetsState as? UiState.Success)?.data ?: emptyList()
    val presenceSummaries = remember(allCadets) {
        GeajaoConstants.aggregateDistrictPresence(allCadets)
    }
    val countsByDistrict = remember(presenceSummaries) {
        presenceSummaries.associate { it.district.name to it.count }
    }

    val myDistrictName = currentProfile?.currentDistrict.orEmpty()
    val myDistrict = remember(myDistrictName) {
        GeajaoConstants.findDistrictByName(myDistrictName)
    }
    val isLocationShared = currentProfile?.isLocationShared == true

    var selectedDistrict by remember(myDistrict) {
        mutableStateOf(myDistrict ?: GeajaoConstants.findDistrictByName("Dhaka"))
    }
    var isDetectingGps by remember { mutableStateOf(false) }
    var gpsStatusNote by remember { mutableStateOf<String?>(null) }
    var showDistrictPickerDialog by remember { mutableStateOf(false) }
    var divisionFilter by remember { mutableStateOf("All") }

    val startGpsDetection: () -> Unit = {
        scope.launch {
            isDetectingGps = true
            gpsStatusNote = "Detecting your district via GPS..."
            val result = fetchCurrentDistrictFromGps(context)
            isDetectingGps = false
            if (result != null) {
                val (district, lat, lon) = result
                selectedDistrict = district
                gpsStatusNote = "Detected: ${district.name} (${district.division} Division)"
                onUpdateMyLocation(district.name, lat, lon, true)
            } else {
                gpsStatusNote = "Could not lock GPS right now. Pick your district manually below."
                showDistrictPickerDialog = true
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            startGpsDetection()
        } else {
            gpsStatusNote = "Location permission denied. You can choose your district manually."
            showDistrictPickerDialog = true
        }
    }

    val requestGpsOrDetect: () -> Unit = {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            startGpsDetection()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val totalSharedCadets = remember(presenceSummaries) {
        presenceSummaries.sumOf { it.count }
    }

    val nearbyCadets = remember(allCadets, currentUserId, myDistrict, selectedDistrict) {
        val anchor = myDistrict ?: selectedDistrict
        allCadets
            .filter { (it.userId.ifBlank { it.id }) != currentUserId && it.isLocationShared && it.currentDistrict.isNotBlank() }
            .map { cadet ->
                val d = GeajaoConstants.findDistrictByName(cadet.currentDistrict)
                val distKm = if (anchor != null && d != null) {
                    GeajaoConstants.haversineDistanceKm(anchor.latitude, anchor.longitude, d.latitude, d.longitude)
                } else {
                    9999.0
                }
                Triple(cadet, d?.name ?: cadet.currentDistrict, distKm)
            }
            .sortedBy { it.third }
    }

    val filteredDistrictRows = remember(presenceSummaries, divisionFilter) {
        presenceSummaries.filter {
            divisionFilter == "All" || it.district.division.equals(divisionFilter, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("district_map_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Compact Header & GPS Controls
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(geajaoPrimaryBlueGradient())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "District Presence Map",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "$totalSharedCadets cadet(s) across ${presenceSummaries.size} district(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isLocationShared && myDistrictName.isNotBlank()) myDistrictName else "Not Set",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = requestGpsOrDetect,
                                enabled = !isDetectingGps,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detect_gps_district_button")
                            ) {
                                if (isDetectingGps) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Use GPS")
                            }
                            OutlinedButton(
                                onClick = { showDistrictPickerDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_manual_district_button")
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pick District")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Show my district to other cadets",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SquashToggleSwitch(
                                checked = isLocationShared,
                                onCheckedChange = { enabled ->
                                    val fallback = myDistrict ?: selectedDistrict ?: GeajaoConstants.BANGLADESH_DISTRICTS.first()
                                    onUpdateMyLocation(
                                        fallback.name,
                                        currentProfile?.latitude?.takeIf { it != 0.0 } ?: fallback.latitude,
                                        currentProfile?.longitude?.takeIf { it != 0.0 } ?: fallback.longitude,
                                        enabled
                                    )
                                },
                                modifier = Modifier.testTag("location_share_switch")
                            )
                        }

                        gpsStatusNote?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 2. Interactive Bangladesh District Concentration Map
        if (allCadetsState is UiState.Loading) {
            item {
                GeajaoShimmerCardSkeleton(height = 180.dp)
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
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
                        Text(
                            text = "Cadet Concentration Map",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap a district dot",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    BangladeshConcentrationMapCanvas(
                        countsByDistrict = countsByDistrict,
                        myDistrict = myDistrict,
                        selectedDistrict = selectedDistrict,
                        onSelectDistrict = { selectedDistrict = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFF0F6FF))
                            .testTag("bangladesh_concentration_canvas")
                    )

                    // Legend
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MapLegendDot(color = Color(0xFF94A3B8), label = "0")
                        MapLegendDot(color = Color(0xFF38BDF8), label = "1–2")
                        MapLegendDot(color = Color(0xFF2563EB), label = "3–5")
                        MapLegendDot(color = Color(0xFF1E3A8A), label = "6+")
                        MapLegendDot(color = EmeraldVerified, label = "You")
                    }

                    // Selected District Inspector + Google Maps Deep Link
                    selectedDistrict?.let { dist ->
                        val countHere = countsByDistrict[dist.name] ?: 0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${dist.name} (${dist.division})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$countHere cadet(s) currently in this district",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { openInGoogleMaps(context, dist) },
                                    modifier = Modifier.testTag("open_district_in_google_maps_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Google Maps")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. District Concentration Breakdown by Division
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Active Districts",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Dhaka", "Chattogram", "Rajshahi", "Khulna", "Barishal", "Sylhet", "Rangpur", "Mymensingh").forEach { div ->
                        FilterChip(
                            selected = divisionFilter == div,
                            onClick = { divisionFilter = div },
                            label = { Text(div) }
                        )
                    }
                }
            }
        }

        if (filteredDistrictRows.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No cadets have shared their district here yet. Tap 'Use GPS' or 'Pick District' to check in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(filteredDistrictRows, key = { it.district.name }) { summary ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selectedDistrict?.name == summary.district.name) GeajaoBluePrimary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedDistrict = summary.district }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(summary.district.name, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${summary.district.division} Division",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GeajaoBluePrimary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${summary.count} cadet(s)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = GeajaoBluePrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Cadets Near You List
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Cadets Near You (${nearbyCadets.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (nearbyCadets.isEmpty()) {
            item {
                Text(
                    text = "Other cadets will appear here as soon as they enable district location sharing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(nearbyCadets, key = { it.first.userId.ifBlank { it.first.id } }) { (cadet, districtName, distKm) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CadetAvatarCircle(
                            displayName = cadet.displayName,
                            badge = cadet.primaryBadge,
                            size = 42.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cadet.displayName.ifBlank { "Cadet" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("${cadet.cadetCollege} • $districtName")
                                    if (distKm < 9000.0) {
                                        append(if (distKm < 5.0) " • Same area" else " • ~${distKm.roundToInt()} km")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            CadetRoleBadgePill(badge = cadet.primaryBadge, additionalBadges = cadet.badges)
                        }
                        Row {
                            IconButton(onClick = { onSendFriendRequest(cadet) }) {
                                Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onStartChatWithCadet(cadet) }) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Message", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDistrictPickerDialog) {
        DistrictPickerDialog(
            initialSelected = myDistrict ?: selectedDistrict,
            onDismiss = { showDistrictPickerDialog = false },
            onSelect = { chosen ->
                selectedDistrict = chosen
                gpsStatusNote = "District set to ${chosen.name} (${chosen.division})"
                onUpdateMyLocation(chosen.name, chosen.latitude, chosen.longitude, true)
                showDistrictPickerDialog = false
            }
        )
    }
}

@Composable
private fun BangladeshConcentrationMapCanvas(
    countsByDistrict: Map<String, Int>,
    myDistrict: BangladeshDistrict?,
    selectedDistrict: BangladeshDistrict?,
    onSelectDistrict: (BangladeshDistrict) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryBlue = GeajaoBluePrimary
    val selectedRing = AmberHonor

    Canvas(
        modifier = modifier.pointerInput(countsByDistrict) {
            detectTapGestures { tapOffset ->
                val padX = size.width * 0.08f
                val padY = size.height * 0.06f
                val usableW = size.width - (padX * 2f)
                val usableH = size.height - (padY * 2f)

                var closest: BangladeshDistrict? = null
                var minDistSq = Float.MAX_VALUE
                GeajaoConstants.BANGLADESH_DISTRICTS.forEach { d ->
                    val x = padX + (((d.longitude - BD_MIN_LON) / (BD_MAX_LON - BD_MIN_LON)).toFloat() * usableW)
                    val y = padY + (((BD_MAX_LAT - d.latitude) / (BD_MAX_LAT - BD_MIN_LAT)).toFloat() * usableH)
                    val dx = tapOffset.x - x
                    val dy = tapOffset.y - y
                    val distSq = dx * dx + dy * dy
                    if (distSq < minDistSq) {
                        minDistSq = distSq
                        closest = d
                    }
                }
                if (closest != null && minDistSq <= 42f * 42f) {
                    onSelectDistrict(closest!!)
                }
            }
        }
    ) {
        val padX = size.width * 0.08f
        val padY = size.height * 0.06f
        val usableW = size.width - (padX * 2f)
        val usableH = size.height - (padY * 2f)

        fun project(lat: Double, lon: Double): Offset {
            val x = padX + (((lon - BD_MIN_LON) / (BD_MAX_LON - BD_MIN_LON)).toFloat() * usableW)
            val y = padY + (((BD_MAX_LAT - lat) / (BD_MAX_LAT - BD_MIN_LAT)).toFloat() * usableH)
            return Offset(x, y)
        }

        // Subtle coordinate grid lines
        val gridPaint = Color(0xFFDBEAFE)
        for (i in 1..4) {
            val gx = size.width * (i / 5f)
            val gy = size.height * (i / 5f)
            drawLine(gridPaint, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
            drawLine(gridPaint, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        }

        // Simplified Bangladesh polygon silhouette
        val path = Path().apply {
            BANGLADESH_OUTLINE_COORDS.forEachIndexed { idx, (lat, lon) ->
                val p = project(lat, lon)
                if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        drawPath(path = path, color = Color(0xFFFFFFFF))
        drawPath(path = path, color = Color(0xFF93C5FD), style = Stroke(width = 3f))

        // Draw all 64 districts
        val labelPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#0F172A")
            textSize = 22f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val countPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 20f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }

        GeajaoConstants.BANGLADESH_DISTRICTS.forEach { d ->
            val p = project(d.latitude, d.longitude)
            val count = countsByDistrict[d.name] ?: 0
            val isMine = myDistrict?.name == d.name
            val isSelected = selectedDistrict?.name == d.name

            val bubbleRadius = when {
                count >= 6 -> 22f
                count >= 3 -> 17f
                count >= 1 -> 13f
                else -> 5f
            }
            val bubbleColor = when {
                count >= 6 -> Color(0xFF1E3A8A)
                count >= 3 -> primaryBlue
                count >= 1 -> Color(0xFF38BDF8)
                else -> Color(0xFFCBD5E1)
            }

            if (count > 0) {
                drawCircle(color = bubbleColor.copy(alpha = 0.22f), radius = bubbleRadius + 9f, center = p)
            }
            if (isMine) {
                drawCircle(color = EmeraldVerified.copy(alpha = 0.28f), radius = bubbleRadius + 13f, center = p)
                drawCircle(color = EmeraldVerified, radius = bubbleRadius + 5f, center = p, style = Stroke(width = 3.5f))
            }
            if (isSelected) {
                drawCircle(color = selectedRing, radius = bubbleRadius + 6f, center = p, style = Stroke(width = 3.5f))
            }
            drawCircle(color = bubbleColor, radius = bubbleRadius, center = p)

            if (count > 0) {
                drawContext.canvas.nativeCanvas.drawText(
                    count.toString(),
                    p.x,
                    p.y + 7f,
                    countPaint
                )
            }
            if (count > 0 || isMine || isSelected || d.name in setOf("Dhaka", "Chattogram", "Rajshahi", "Khulna", "Sylhet", "Barishal", "Rangpur")) {
                drawContext.canvas.nativeCanvas.drawText(
                    d.name,
                    p.x,
                    p.y - bubbleRadius - 7f,
                    labelPaint
                )
            }
        }
    }
}

@Composable
private fun MapLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DistrictPickerDialog(
    initialSelected: BangladeshDistrict?,
    onDismiss: () -> Unit,
    onSelect: (BangladeshDistrict) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim()
        if (q.isEmpty()) {
            GeajaoConstants.BANGLADESH_DISTRICTS
        } else {
            GeajaoConstants.BANGLADESH_DISTRICTS.filter {
                it.name.contains(q, ignoreCase = true) || it.division.contains(q, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Your District", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search 64 districts...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(filtered, key = { it.name }) { dist ->
                        val isCurrent = initialSelected?.name == dist.name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(dist) }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(dist.name, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal)
                                Text(dist.division, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isCurrent) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = GeajaoBluePrimary)
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@SuppressLint("MissingPermission")
private suspend fun fetchCurrentDistrictFromGps(context: Context): Triple<BangladeshDistrict, Double, Double>? {
    return try {
        val fused = LocationServices.getFusedLocationProviderClient(context)
        val location = suspendCancellableCoroutine<android.location.Location?> { cont ->
            val tokenSource = CancellationTokenSource()
            fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
                .addOnSuccessListener { loc ->
                    if (cont.isActive) cont.resume(loc)
                }
                .addOnFailureListener {
                    fused.lastLocation
                        .addOnSuccessListener { last -> if (cont.isActive) cont.resume(last) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }
            cont.invokeOnCancellation { tokenSource.cancel() }
        } ?: return null

        val lat = location.latitude
        val lon = location.longitude

        val matchedFromGeocoder = withContext(Dispatchers.IO) {
            try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        geocoder.getFromLocation(lat, lon, 1)
                    } else {
                        geocoder.getFromLocation(lat, lon, 1)
                    }
                    val addr = addresses?.firstOrNull()
                    GeajaoConstants.findDistrictByName(addr?.subAdminArea)
                        ?: GeajaoConstants.findDistrictByName(addr?.locality)
                        ?: GeajaoConstants.findDistrictByName(addr?.adminArea)
                } else null
            } catch (_: Exception) {
                null
            }
        }
        val district = matchedFromGeocoder ?: GeajaoConstants.findNearestDistrict(lat, lon)
        Triple(district, lat, lon)
    } catch (_: Exception) {
        null
    }
}

private fun openInGoogleMaps(context: Context, district: BangladeshDistrict) {
    try {
        val uri = Uri.parse("geo:${district.latitude},${district.longitude}?q=${Uri.encode("${district.name}, Bangladesh")}")
        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }
        if (mapIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapIntent)
        } else {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=${district.latitude},${district.longitude}")
                )
            )
        }
    } catch (_: Exception) {
    }
}
