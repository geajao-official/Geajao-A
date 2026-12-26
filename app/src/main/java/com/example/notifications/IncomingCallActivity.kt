package com.example.notifications

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.MainActivity
import com.example.R
import com.example.ui.components.CadetAvatarCircle
import com.example.ui.components.CadetRoleBadgePill
import com.example.ui.theme.CrimsonHonor
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.app
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/**
 * Full-screen WhatsApp / Messenger-style incoming Voice & Video Call screen.
 * Wakes the screen over the lockscreen, plays ringtone + vibration, and listens
 * in real time so hanging up on the caller side dismisses immediately.
 */
class IncomingCallActivity : ComponentActivity() {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var callListener: ListenerRegistration? = null
    private var activeCallId: String = ""
    private val timeoutHandler = Handler(Looper.getMainLooper())
    private val timeoutRunnable = Runnable {
        if (activeCallId.isNotBlank()) {
            endUnansweredCall(activeCallId, GeajaoNotificationHelper.CALL_OUTCOME_MISSED)
        } else {
            stopRinging()
            GeajaoNotificationHelper.cancelAllCallNotifications(this)
            finish()
        }
    }
    private val dismissReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val dismissedId = intent?.getStringExtra(GeajaoNotificationHelper.EXTRA_CALL_ID).orEmpty()
            if (dismissedId.isBlank() || dismissedId == activeCallId) {
                stopRinging()
                GeajaoNotificationHelper.cancelIncomingCallNotification(this@IncomingCallActivity, activeCallId)
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableOverLockScreen()
        enableEdgeToEdge()

        activeCallId = intent.getStringExtra(GeajaoNotificationHelper.EXTRA_CALL_ID).orEmpty()
        if (activeCallId.isNotBlank() && GeajaoNotificationHelper.isCallDismissedOrDeclined(this, activeCallId)) {
            GeajaoNotificationHelper.cancelIncomingCallNotification(this, activeCallId)
            finish()
            return
        }

        val callerName = intent.getStringExtra(GeajaoNotificationHelper.EXTRA_CALLER_NAME).orEmpty().ifBlank { "Cadet" }
        val callerBadge = intent.getStringExtra(GeajaoNotificationHelper.EXTRA_CALLER_BADGE).orEmpty()
        val callType = intent.getStringExtra(GeajaoNotificationHelper.EXTRA_CALL_TYPE).orEmpty().ifBlank { "VOICE" }
        val isVideo = callType.equals("VIDEO", ignoreCase = true)

        ContextCompat.registerReceiver(
            this,
            dismissReceiver,
            IntentFilter(GeajaoNotificationHelper.ACTION_CALL_DISMISSED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        startRinging()
        timeoutHandler.postDelayed(timeoutRunnable, GeajaoNotificationHelper.CALL_RING_TIMEOUT_MS)
        observeRemoteCallStatus(activeCallId)

        setContent {
            MyApplicationTheme(darkTheme = true) {
                IncomingCallFullScreen(
                    callerName = callerName,
                    callerBadge = callerBadge,
                    isVideo = isVideo,
                    onAccept = { acceptCall(activeCallId, callType) },
                    onDecline = { endUnansweredCall(activeCallId, GeajaoNotificationHelper.CALL_OUTCOME_DECLINED) }
                )
            }
        }
    }

    private fun enableOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    private fun startRinging() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtone = RingtoneManager.getRingtone(applicationContext, uri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                play()
            }
        } catch (_: Exception) {
        }

        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            val pattern = longArrayOf(0, 600, 500, 600, 800)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopRinging() {
        try {
            ringtone?.stop()
        } catch (_: Exception) {
        }
        ringtone = null
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        vibrator = null
    }

    private fun observeRemoteCallStatus(callId: String) {
        if (callId.isBlank()) return
        try {
            val dbId = getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(Firebase.app, dbId)
            callListener = db.collection("calls").document(callId)
                .addSnapshotListener { snap, _ ->
                    val status = snap?.getString("status")
                    if (snap == null || !snap.exists() ||
                        status == "ENDED" || status == "CONNECTED" ||
                        status == "DECLINED" || status == "MISSED"
                    ) {
                        stopRinging()
                        GeajaoNotificationHelper.cancelIncomingCallNotification(this, callId)
                        finish()
                    }
                }
        } catch (_: Exception) {
        }
    }

    private fun acceptCall(callId: String, callType: String) {
        timeoutHandler.removeCallbacks(timeoutRunnable)
        stopRinging()
        if (callId.isNotBlank()) {
            GeajaoNotificationHelper.cancelIncomingCallNotification(this, callId)
            try {
                val dbId = getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(Firebase.app, dbId)
                db.collection("calls").document(callId).update(
                    mapOf(
                        "status" to "CONNECTED",
                        "isVideoEnabled" to callType.equals("VIDEO", ignoreCase = true),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } catch (_: Exception) {
            }
        }
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(GeajaoNotificationHelper.EXTRA_NAVIGATE_TAB, GeajaoNotificationHelper.TAB_TARGET_CALLS)
            putExtra(GeajaoNotificationHelper.EXTRA_CALL_ID, callId)
            putExtra(GeajaoNotificationHelper.EXTRA_AUTO_ACCEPT_CALL, true)
        }
        startActivity(mainIntent)
        finish()
    }

    private fun endUnansweredCall(callId: String, outcome: String) {
        timeoutHandler.removeCallbacks(timeoutRunnable)
        stopRinging()
        if (callId.isNotBlank()) {
            GeajaoNotificationHelper.markCallDismissedOrDeclined(this, callId, outcome)
            GeajaoNotificationHelper.cancelIncomingCallNotification(this, callId)
            try {
                val dbId = getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(Firebase.app, dbId)
                db.collection("calls").document(callId).update(
                    mapOf(
                        "status" to "ENDED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } catch (_: Exception) {
            }
        } else {
            GeajaoNotificationHelper.cancelAllCallNotifications(this)
        }
        finish()
    }

    override fun onDestroy() {
        timeoutHandler.removeCallbacks(timeoutRunnable)
        stopRinging()
        callListener?.remove()
        runCatching { unregisterReceiver(dismissReceiver) }
        super.onDestroy()
    }
}

@Composable
private fun IncomingCallFullScreen(
    callerName: String,
    callerBadge: String,
    isVideo: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "incoming_call_pulse")
    val outerPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "outer_pulse"
    )
    val innerPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "inner_pulse"
    )

    val bgGradient = if (isVideo) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF0A1A2F), Color(0xFF0E2A47), Color(0xFF07111F))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF0B2436), Color(0xFF103752), Color(0xFF06131E))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("incoming_call_fullscreen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top call type & encryption pill
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isVideo) Icons.Default.Videocam else Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isVideo) "Geajao Video Call" else "Geajao Voice Call",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Centered pulsing caller avatar & name
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(190.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(152.dp)
                            .scale(outerPulse)
                            .background(Color(0xFF38BDF8).copy(alpha = 0.16f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .scale(innerPulse)
                            .background(Color(0xFF38BDF8).copy(alpha = 0.25f), CircleShape)
                    )
                    CadetAvatarCircle(
                        displayName = callerName,
                        badge = callerBadge.ifBlank { "Cadet" },
                        size = 116.dp
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = callerName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (callerBadge.isNotBlank()) {
                        CadetRoleBadgePill(badge = callerBadge)
                    }
                    Text(
                        text = if (isVideo) "Incoming video call…" else "Incoming voice call…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.80f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom WhatsApp / Messenger-style Decline & Accept buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledIconButton(
                        onClick = onDecline,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("incoming_call_decline_button"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = CrimsonHonor,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.CallEnd,
                            contentDescription = "Decline Call",
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = "Decline",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledIconButton(
                        onClick = onAccept,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("incoming_call_accept_button"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = EmeraldVerified,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (isVideo) Icons.Default.Videocam else Icons.Default.Call,
                            contentDescription = "Accept Call",
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = "Accept",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}
