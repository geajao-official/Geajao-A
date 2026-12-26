package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.CadetProfile
import com.example.data.model.CallSession
import com.example.data.model.UiState
import com.example.notifications.GeajaoNotificationHelper
import com.example.ui.components.AnimatedAudioWaveformVisualizer
import com.example.ui.components.AppSoundStyle
import com.example.ui.components.CadetAvatarCircle
import com.example.ui.components.CadetRoleBadgePill
import com.example.ui.components.CircularCallWaveformHalo
import com.example.ui.theme.AquaMint
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CrimsonHonor
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SeafoamSoft
import com.example.ui.theme.TealAbyss
import com.example.ui.theme.TealOcean
import kotlinx.coroutines.delay

@Composable
fun CallCommsScreen(
    currentUserId: String,
    allCadetsState: UiState<List<CadetProfile>>,
    callSessionsState: UiState<List<CallSession>>,
    activeCallId: String?,
    isStartingCall: Boolean = false,
    onInitiateCall: (CadetProfile, String) -> Unit,
    onSelectCallSession: (String?) -> Unit,
    onUpdateCallState: (
        callSession: CallSession,
        newStatus: String,
        isCallerMuted: Boolean,
        isCalleeMuted: Boolean,
        isVideoEnabled: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasCameraPerm = perms[Manifest.permission.CAMERA] ?: hasCameraPerm
        hasAudioPerm = perms[Manifest.permission.RECORD_AUDIO] ?: hasAudioPerm
    }

    val sessions = (callSessionsState as? UiState.Success)?.data ?: emptyList()
    val peers = remember(allCadetsState, currentUserId) {
        (allCadetsState as? UiState.Success)?.data
            ?.filter { (it.userId.ifBlank { it.id }) != currentUserId }
            ?: emptyList()
    }
    val peerByUid = remember(peers) { peers.associateBy { it.userId.ifBlank { it.id } } }
    val ongoingCall = remember(sessions, activeCallId) {
        val nowMs = System.currentTimeMillis()
        sessions.firstOrNull { session ->
            val declined = GeajaoNotificationHelper.isCallDismissedOrDeclined(context, session.id)
            // Always keep the explicitly started/selected activeCallId visible regardless of device clock skew
            session.id == activeCallId && !declined && !session.isTerminal
        } ?: sessions.firstOrNull { session ->
            val declined = GeajaoNotificationHelper.isCallDismissedOrDeclined(context, session.id)
            !declined && session.isActiveAndFresh(nowMs)
        }
    }

    // Use a pure local 40s ring timer so emulator/device clock drift never kills a brand-new call
    LaunchedEffect(ongoingCall?.id, ongoingCall?.status) {
        val active = ongoingCall ?: return@LaunchedEffect
        if (active.status == "RINGING") {
            delay(GeajaoNotificationHelper.CALL_RING_TIMEOUT_MS)
            GeajaoNotificationHelper.markCallDismissedOrDeclined(
                context,
                active.id,
                GeajaoNotificationHelper.CALL_OUTCOME_MISSED
            )
            GeajaoNotificationHelper.cancelIncomingCallNotification(context, active.id)
            GeajaoNotificationHelper.sendCallDismissedBroadcast(context, active.id)
            onUpdateCallState(
                active,
                "MISSED",
                active.isCallerMuted,
                active.isCalleeMuted,
                active.isVideoEnabled
            )
            onSelectCallSession(null)
        }
    }

    if (ongoingCall != null) {
        ActiveCallHUD(
            call = ongoingCall,
            currentUserId = currentUserId,
            hasCameraPermission = hasCameraPerm,
            hasAudioPermission = hasAudioPerm,
            onRequestPermissions = {
                permissionLauncher.launch(
                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                )
            },
            onUpdateCallState = { call, status, callerMuted, calleeMuted, videoEnabled ->
                if (status == "CONNECTED") {
                    GeajaoNotificationHelper.cancelIncomingCallNotification(context, call.id)
                }
                onUpdateCallState(call, status, callerMuted, calleeMuted, videoEnabled)
            },
            onDeclineOrEndCall = { outcome ->
                GeajaoNotificationHelper.markCallDismissedOrDeclined(context, ongoingCall.id, outcome)
                GeajaoNotificationHelper.cancelIncomingCallNotification(context, ongoingCall.id)
                GeajaoNotificationHelper.sendCallDismissedBroadcast(context, ongoingCall.id)
                onUpdateCallState(
                    ongoingCall,
                    outcome,
                    ongoingCall.isCallerMuted,
                    ongoingCall.isCalleeMuted,
                    ongoingCall.isVideoEnabled
                )
                onSelectCallSession(null)
            }
        )
    } else {

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("call_comms_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = "Tactical Comms",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tactical Voice & Video Signaling",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Real-time Firestore signaling with live CameraX feed, microphone controls, and instant incoming call alerts across verified Cadets.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isStartingCall || (!activeCallId.isNullOrBlank() && ongoingCall == null)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Connecting call signal…",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        if (callSessionsState is UiState.Error) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CrimsonHonor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, CrimsonHonor.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Call signaling error: ${callSessionsState.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonHonor,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (!hasCameraPerm || !hasAudioPerm) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                    )
                                },
                                modifier = Modifier.testTag("grant_comms_permissions_button")
                            ) {
                                Text("Grant Camera & Mic Hardware Access")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "CORPS COMMS DIRECTORY (${peers.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (peers.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No other cadets online yet.",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Once additional cadets register in Geajao, you can place direct Voice and Video calls to them from this directory.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(peers, key = { it.userId.ifBlank { it.id } }) { cadet ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("call_peer_${cadet.userId}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CadetAvatarCircle(
                                displayName = cadet.displayName,
                                badge = cadet.primaryBadge,
                                size = 48.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = cadet.displayName.ifBlank { "Cadet" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    CadetRoleBadgePill(badge = cadet.primaryBadge)
                                }
                                Text(
                                    text = "${cadet.cadetNumber.ifBlank { "Unassigned" }} • College: ${cadet.cadetCollege}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    if (!hasAudioPerm) {
                                        permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                    }
                                    onInitiateCall(cadet, "VOICE")
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                ),
                                modifier = Modifier.testTag("voice_call_button_${cadet.userId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = "Start Voice Call"
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledIconButton(
                                onClick = {
                                    if (!hasCameraPerm || !hasAudioPerm) {
                                        permissionLauncher.launch(
                                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                        )
                                    }
                                    onInitiateCall(cadet, "VIDEO")
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("video_call_button_${cadet.userId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = "Start Video Call"
                                )
                            }
                        }
                    }
                }
            }

            if (sessions.isNotEmpty()) {
                item {
                    Text(
                        text = "RECENT SIGNALING LOGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(sessions.take(10), key = { it.id }) { call ->
                    val isOutgoing = call.callerId == currentUserId
                    val peerId = if (isOutgoing) call.calleeId else call.callerId
                    val peerName = if (isOutgoing) call.calleeName else call.callerName
                    val peerProfile = peerByUid[peerId]
                    val displayStatus = remember(call.id, call.status) {
                        val localOutcome = GeajaoNotificationHelper.getCallOutcomeLabel(context, call.id)
                        when {
                            call.status == "RINGING" && !call.isActiveAndFresh() -> localOutcome ?: "MISSED"
                            call.status == "ENDED" && localOutcome != null -> localOutcome
                            else -> call.status
                        }
                    }
                    val statusTint = when (displayStatus) {
                        "CONNECTED" -> EmeraldVerified
                        "DECLINED", "MISSED" -> CrimsonHonor
                        "RINGING" -> BrassGold
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (call.callType == "VIDEO") Icons.Default.Videocam else Icons.Default.Call,
                                    contentDescription = call.callType,
                                    tint = statusTint
                                )
                                Column {
                                    Text(
                                        text = "${if (isOutgoing) "Outgoing" else "Incoming"} ${call.callType.lowercase().replaceFirstChar { it.uppercase() }} • $peerName",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "$displayStatus • ${call.encryptionFingerprint}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = statusTint,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (peerProfile != null) {
                                FilledIconButton(
                                    onClick = { onInitiateCall(peerProfile, call.callType) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("redial_call_button_${call.id}"),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (call.callType == "VIDEO") Icons.Default.Videocam else Icons.Default.Call,
                                        contentDescription = "Redial $peerName",
                                        modifier = Modifier.size(20.dp)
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

@Composable
private fun ActiveCallHUD(
    call: CallSession,
    currentUserId: String,
    hasCameraPermission: Boolean,
    hasAudioPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onUpdateCallState: (
        callSession: CallSession,
        newStatus: String,
        isCallerMuted: Boolean,
        isCalleeMuted: Boolean,
        isVideoEnabled: Boolean
    ) -> Unit,
    onDeclineOrEndCall: (outcome: String) -> Unit
) {
    val isVideoCall = call.callType == "VIDEO"
    val isCaller = call.callerId == currentUserId
    val isIncomingRinging = call.status == "RINGING" && call.calleeId == currentUserId
    val peerName = if (isCaller) call.calleeName else call.callerName
    val isMyMicMuted = if (isCaller) call.isCallerMuted else call.isCalleeMuted
    var useFrontCamera by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(call.id, call.status) {
        if (call.status == "CONNECTED") {
            val startMs = call.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - startMs).coerceAtLeast(0L)) / 1000L
                delay(1000L)
            }
        }
    }

    val isVideoLive = isVideoCall && call.isVideoEnabled && hasCameraPermission
    val isRinging = call.status == "RINGING"
    val pulseScale = if (isRinging) {
        val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
        val animated by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.10f,
            animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
            label = "pulse_scale"
        )
        animated
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF10240F), TealAbyss, Color(0xFF2B010B))
                )
            )
            .testTag("active_call_hud")
    ) {
        if (call.status == "CONNECTED") {
            com.example.ui.components.WebRtcCall(call.id, isCaller, isVideoCall, isMyMicMuted, isVideoLive, useFrontCamera)
        } else if (isVideoLive) {
            CameraXLivePreview(
                useFrontCamera = useFrontCamera,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularCallWaveformHalo(
                        isActive = true,
                        isMuted = isMyMicMuted,
                        isRinging = isRinging,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("call_circular_waveform_halo")
                    )
                    Box(
                        modifier = Modifier.scale(if (isRinging) pulseScale else 1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CadetAvatarCircle(
                            displayName = peerName,
                            badge = call.callerBadge,
                            size = 112.dp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = peerName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isRinging) {
                        if (isIncomingRinging) "Incoming ${call.callType.lowercase()} call…" else "Calling…"
                    } else {
                        "Connected • %02d:%02d".format(elapsedSec / 60, elapsedSec % 60)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = AquaMint,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(18.dp))
                AnimatedAudioWaveformVisualizer(
                    barCount = 24,
                    isActive = !isMyMicMuted,
                    isMuted = isMyMicMuted,
                    amplitudeScale = if (isRinging) 0.95f else 0.78f,
                    soundStyle = if (isRinging) AppSoundStyle.CRISP else AppSoundStyle.CHIME,
                    height = 58.dp,
                    darkBackdrop = true,
                    testTagName = "call_audio_waveform_visualizer"
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isMyMicMuted) "Mic muted" else if (isRinging) "Signal ringing..." else "Live voice waveform",
                    style = MaterialTheme.typography.labelSmall,
                    color = SeafoamSoft.copy(alpha = 0.85f)
                )

                if (!hasCameraPermission || !hasAudioPermission) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onRequestPermissions) {
                        Text("Allow Camera & Mic", maxLines = 1)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.65f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$peerName • ${call.status}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isVideoLive) {
                AnimatedAudioWaveformVisualizer(
                    barCount = 22,
                    isActive = !isMyMicMuted,
                    isMuted = isMyMicMuted,
                    amplitudeScale = if (isRinging) 0.90f else 0.72f,
                    soundStyle = AppSoundStyle.CHIME,
                    height = 46.dp,
                    darkBackdrop = true,
                    testTagName = "video_call_audio_waveform_visualizer"
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = TealAbyss.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, Color(0xFF8F001A).copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                if (isIncomingRinging) {
                    FilledIconButton(
                        onClick = {
                            onUpdateCallState(
                                call,
                                "CONNECTED",
                                call.isCallerMuted,
                                call.isCalleeMuted,
                                call.isVideoEnabled
                            )
                        },
                        modifier = Modifier
                            .size(60.dp)
                            .testTag("accept_call_button"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = EmeraldVerified,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Accept Call")
                    }
                } else if (call.status == "RINGING") {
                    Button(
                        onClick = {
                            onUpdateCallState(
                                call,
                                "CONNECTED",
                                call.isCallerMuted,
                                call.isCalleeMuted,
                                call.isVideoEnabled
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified),
                        modifier = Modifier.testTag("connect_call_now_button")
                    ) {
                        Text("Establish Link")
                    }
                }

                FilledIconButton(
                    onClick = {
                        val nextCallerMuted = if (isCaller) !call.isCallerMuted else call.isCallerMuted
                        val nextCalleeMuted = if (!isCaller) !call.isCalleeMuted else call.isCalleeMuted
                        onUpdateCallState(
                            call,
                            call.status,
                            nextCallerMuted,
                            nextCalleeMuted,
                            call.isVideoEnabled
                        )
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("toggle_mute_button"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isMyMicMuted) CrimsonHonor else TealOcean,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (isMyMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Toggle Microphone"
                    )
                }

                if (isVideoCall) {
                    FilledIconButton(
                        onClick = {
                            onUpdateCallState(
                                call,
                                call.status,
                                call.isCallerMuted,
                                call.isCalleeMuted,
                                !call.isVideoEnabled
                            )
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("toggle_camera_button"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (!call.isVideoEnabled) CrimsonHonor else Color(0xFF1E2D46),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (call.isVideoEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            contentDescription = "Toggle Camera"
                        )
                    }

                    FilledIconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("switch_camera_button"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color(0xFF1E2D46),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "Switch Front/Back Camera"
                        )
                    }
                }

                FilledIconButton(
                    onClick = {
                        onDeclineOrEndCall(
                            if (isIncomingRinging) GeajaoNotificationHelper.CALL_OUTCOME_DECLINED
                            else GeajaoNotificationHelper.CALL_OUTCOME_ENDED
                        )
                    },
                    modifier = Modifier
                        .size(60.dp)
                        .testTag(if (isIncomingRinging) "decline_call_button" else "end_call_button"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = CrimsonHonor,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (isIncomingRinging) Icons.Default.Close else Icons.Default.CallEnd,
                        contentDescription = if (isIncomingRinging) "Decline Call" else "End Call"
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun CameraXLivePreview(
    useFrontCamera: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(useFrontCamera, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        cameraProviderFuture.addListener({
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
            }
        }, executor)

        onDispose {
            runCatching {
                cameraProviderFuture.get().unbindAll()
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
