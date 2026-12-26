package com.example.notifications

import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** Remembers which alerts were already shown, so none repeats after a restart. */
object AlertStore {
    fun firstTime(context: Context, id: String): Boolean {
        val prefs = context.getSharedPreferences("shown_alerts", Context.MODE_PRIVATE)
        synchronized(this) {
            if (prefs.contains(id)) return false
            prefs.edit().putBoolean(id, true).apply()
            return true
        }
    }
}

/** Keeps listening while the app is closed. Free: no server or paid plan is needed. */
class GeajaoAlertService : Service() {
    private val auth = FirebaseAuth.getInstance()
    private val listeners = mutableListOf<ListenerRegistration>()
    private var user: String? = null
    private var authListener: FirebaseAuth.AuthStateListener? = null
    private val db by lazy { FirebaseFirestore.getInstance(getString(com.example.R.string.firestore_database_id)) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("geajao_listening", "Background alerts", NotificationManager.IMPORTANCE_MIN))
        val ongoing = NotificationCompat.Builder(this, "geajao_listening")
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("Geajao alerts are on")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
        ServiceCompat.startForeground(this, 4201, ongoing,
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING else 0)
        if (authListener == null) {
            authListener = FirebaseAuth.AuthStateListener { watch(it.currentUser?.uid) }.also { auth.addAuthStateListener(it) }
        }
        return START_STICKY
    }

    private fun watch(uid: String?) {
        if (uid == user) return
        user = uid
        listeners.forEach { it.remove() }
        listeners.clear()
        if (uid == null) return
        listen(uid, uid)
        // Admins and moderators also receive verification and change requests.
        var queued = false
        val queue = { allowed: Boolean ->
            if (allowed && !queued && user == uid) {
                queued = true
                listen(GeajaoNotificationHelper.ADMIN_QUEUE_RECIPIENT_ID, uid)
            }
        }
        db.collection("admins").document(uid).get().addOnSuccessListener { queue(it.exists()) }
        db.collection("moderators").document(uid).get().addOnSuccessListener { queue(it.exists()) }
    }

    private fun listen(recipient: String, me: String) {
        listeners += db.collection("notifications").whereEqualTo("recipientId", recipient)
            .addSnapshotListener { snap, _ ->
                snap?.documentChanges.orEmpty()
                    .filter { it.type == DocumentChange.Type.ADDED }
                    .forEach { handle(it.document, me) }
            }
    }

    private fun appOnScreen(): Boolean {
        val state = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(state)
        return state.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    private fun handle(doc: DocumentSnapshot, me: String) {
        // While the app is open, its own screen handles alerts.
        if (appOnScreen() || doc.getBoolean("isDelivered") == true || doc.getString("senderId") == me) return
        if (!AlertStore.firstTime(this, doc.id)) return
        val type = doc.getString("type").orEmpty()
        val name = doc.getString("senderName").orEmpty()
        val badge = doc.getString("senderBadge").orEmpty()
        val title = doc.getString("title").orEmpty()
        val body = doc.getString("body").orEmpty()
        val target = doc.getString("targetId").orEmpty().ifBlank { doc.id }
        when (type) {
            "FRIEND_REQUEST", "FRIEND_ACCEPTED" -> GeajaoNotificationHelper.showFriendRequestNotification(
                context = this, requesterName = name, friendshipId = target, isAccepted = type == "FRIEND_ACCEPTED")
            "ADMIN_VERIFICATION_REQUEST", "ADMIN_DETAIL_CHANGE_REQUEST" ->
                GeajaoNotificationHelper.showAdminRequestNotification(context = this, title = title, body = body, requestId = target)
            "INCOMING_CALL" -> {
                val age = System.currentTimeMillis() - (doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis())
                if (age < 60_000L) GeajaoNotificationHelper.showIncomingCallNotification(
                    context = this, callId = target, callerName = name, callerBadge = badge,
                    callType = if (body.contains("VIDEO")) "VIDEO" else "VOICE")
            }
            else -> GeajaoNotificationHelper.showPrivateMessageNotification(
                context = this, senderName = name, senderBadge = badge, messagePreview = body,
                chatId = target, notificationIdSeed = doc.id)
        }
        doc.reference.update("isDelivered", true, "updatedAt", FieldValue.serverTimestamp())
    }

    override fun onDestroy() {
        authListener?.let { auth.removeAuthStateListener(it) }
        listeners.forEach { it.remove() }
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            runCatching { ContextCompat.startForegroundService(context, Intent(context, GeajaoAlertService::class.java)) }
        }
    }
}
