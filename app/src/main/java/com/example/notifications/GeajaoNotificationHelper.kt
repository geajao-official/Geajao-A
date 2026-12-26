package com.example.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

object GeajaoNotificationHelper {
    private const val TAG = "GeajaoNotifications"

    const val CHANNEL_PRIVATE_MESSAGES = "geajao_private_messages"
    const val CHANNEL_FRIEND_REQUESTS = "geajao_friend_requests"
    const val CHANNEL_ADMIN_REQUESTS = "geajao_admin_requests"
    const val CHANNEL_INCOMING_CALLS = "geajao_incoming_calls"

    const val TAG_FRIEND = "geajao_tag_friend"
    const val TAG_ADMIN = "geajao_tag_admin"
    const val TAG_CALL = "geajao_tag_call"
    const val TAG_MESSAGE = "geajao_tag_message"

    const val EXTRA_NAVIGATE_TAB = "extra_geajao_navigate_tab"
    const val EXTRA_TARGET_CHAT_ID = "extra_geajao_target_chat_id"
    const val EXTRA_CALL_ID = "extra_geajao_call_id"
    const val EXTRA_CALLER_NAME = "extra_geajao_caller_name"
    const val EXTRA_CALLER_BADGE = "extra_geajao_caller_badge"
    const val EXTRA_CALL_TYPE = "extra_geajao_call_type"
    const val EXTRA_CALL_OUTCOME = "extra_geajao_call_outcome"
    const val EXTRA_NOTIFICATION_TAG = "extra_geajao_notif_tag"
    const val EXTRA_NOTIFICATION_ID = "extra_geajao_notif_id"
    const val EXTRA_FRIENDSHIP_ID = "extra_geajao_friendship_id"
    const val EXTRA_AUTO_ACCEPT_CALL = "extra_geajao_auto_accept_call"

    const val TAB_TARGET_CHAT = "CHAT"
    const val TAB_TARGET_FRIENDS = "FRIENDS"
    const val TAB_TARGET_COMMAND = "COMMAND"
    const val TAB_TARGET_CALLS = "CALLS"

    const val ACTION_DISMISS_NOTIFICATION = "com.example.geajao.ACTION_DISMISS_NOTIFICATION"
    const val ACTION_ACCEPT_CALL = "com.example.geajao.ACTION_ACCEPT_CALL"
    const val ACTION_DECLINE_CALL = "com.example.geajao.ACTION_DECLINE_CALL"
    const val ACTION_CALL_DISMISSED = "com.example.geajao.ACTION_CALL_DISMISSED"

    const val CALL_OUTCOME_DECLINED = "DECLINED"
    const val CALL_OUTCOME_MISSED = "MISSED"
    const val CALL_OUTCOME_ENDED = "ENDED"

    const val CALL_RING_TIMEOUT_MS = 40_000L

    const val ADMIN_QUEUE_RECIPIENT_ID = "ADMIN_QUEUE"
    const val TOPIC_ADMIN_REQUESTS = "geajao_admin_requests"

    private const val PREFS_FCM = "geajao_fcm_prefs"
    private const val KEY_CACHED_FCM_TOKEN = "cached_fcm_token"
    private const val KEY_ACTIVE_FRIEND_NOTIF_IDS = "active_friend_notif_ids"
    private const val KEY_ACTIVE_ADMIN_NOTIF_IDS = "active_admin_notif_ids"
    private const val KEY_ACTIVE_CALL_NOTIF_IDS = "active_call_notif_ids"
    private const val KEY_DISMISSED_CALL_IDS = "dismissed_call_ids"
    private const val KEY_CALL_OUTCOME_PREFIX = "call_outcome_"
    private const val MAX_TRACKED_DISMISSED_CALLS = 80

    fun stableNotifId(seed: String, baseOffset: Int = 1000): Int {
        val raw = abs(seed.hashCode())
        return baseOffset + (raw % 80000)
    }

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val messageChannel = NotificationChannel(
                CHANNEL_PRIVATE_MESSAGES,
                "Encrypted Private Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time notifications for new encrypted private messages from Friends."
                enableVibration(true)
            }

            val friendChannel = NotificationChannel(
                CHANNEL_FRIEND_REQUESTS,
                "Friend Requests & Connections",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Dismissible notifications for Cadet & Ex-Cadet friend requests."
                enableVibration(true)
            }

            val adminChannel = NotificationChannel(
                CHANNEL_ADMIN_REQUESTS,
                "Admin & Mod Approval Requests",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time alerts when cadets submit ID verification or profile detail changes."
                enableVibration(true)
            }

            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val ringAudioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val callChannel = NotificationChannel(
                CHANNEL_INCOMING_CALLS,
                "Incoming Voice & Video Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen incoming call alerts like WhatsApp and Messenger."
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 400, 600, 400)
                setSound(ringtoneUri, ringAudioAttrs)
                setBypassDnd(true)
            }

            manager.createNotificationChannel(messageChannel)
            manager.createNotificationChannel(friendChannel)
            manager.createNotificationChannel(adminChannel)
            manager.createNotificationChannel(callChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun saveCachedFcmToken(context: Context, token: String) {
        context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CACHED_FCM_TOKEN, token)
            .apply()
    }

    fun getCachedFcmToken(context: Context): String? {
        return context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
            .getString(KEY_CACHED_FCM_TOKEN, null)
    }

    suspend fun fetchCurrentFcmToken(context: Context, userId: String): String? {
        return try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (!token.isNullOrBlank()) {
                saveCachedFcmToken(context, token)
                val sanitizedUid = userId.replace(Regex("[^a-zA-Z0-9-_.~%]"), "_")
                FirebaseMessaging.getInstance().subscribeToTopic("geajao_user_$sanitizedUid")
            }
            token
        } catch (e: Exception) {
            Log.w(TAG, "Unable to fetch FCM registration token", e)
            getCachedFcmToken(context)
        }
    }

    fun updateAdminTopicSubscription(isAdminOrMod: Boolean) {
        try {
            val fm = FirebaseMessaging.getInstance()
            if (isAdminOrMod) {
                fm.subscribeToTopic(TOPIC_ADMIN_REQUESTS)
            } else {
                fm.unsubscribeFromTopic(TOPIC_ADMIN_REQUESTS)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not update admin topic subscription", e)
        }
    }

    private fun trackNotifId(context: Context, key: String, notifId: Int) {
        val prefs = context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        set.add(notifId.toString())
        prefs.edit().putStringSet(key, set).apply()
    }

    private fun untrackNotifId(context: Context, key: String, notifId: Int) {
        val prefs = context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (set.remove(notifId.toString())) {
            prefs.edit().putStringSet(key, set).apply()
        }
    }

    fun markCallDismissedOrDeclined(
        context: Context,
        callId: String,
        outcome: String = CALL_OUTCOME_DECLINED
    ) {
        if (callId.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_DISMISSED_CALL_IDS, emptySet())?.toMutableList() ?: mutableListOf()
        if (!current.contains(callId)) {
            current.add(callId)
        }
        val trimmed = if (current.size > MAX_TRACKED_DISMISSED_CALLS) {
            current.takeLast(MAX_TRACKED_DISMISSED_CALLS)
        } else {
            current
        }
        prefs.edit()
            .putStringSet(KEY_DISMISSED_CALL_IDS, trimmed.toSet())
            .putString("$KEY_CALL_OUTCOME_PREFIX$callId", outcome)
            .apply()
    }

    fun isCallDismissedOrDeclined(context: Context, callId: String): Boolean {
        if (callId.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_DISMISSED_CALL_IDS, emptySet())?.contains(callId) == true
    }

    fun getCallOutcomeLabel(context: Context, callId: String): String? {
        if (callId.isBlank()) return null
        return context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
            .getString("$KEY_CALL_OUTCOME_PREFIX$callId", null)
    }

    fun sendCallDismissedBroadcast(context: Context, callId: String) {
        val dismissIntent = Intent(ACTION_CALL_DISMISSED).apply {
            setPackage(context.packageName)
            putExtra(EXTRA_CALL_ID, callId)
        }
        context.sendBroadcast(dismissIntent)
    }

    fun cancelFriendNotification(context: Context, friendshipId: String) {
        val notifId = stableNotifId(friendshipId, 20000)
        NotificationManagerCompat.from(context).cancel(TAG_FRIEND, notifId)
        untrackNotifId(context, KEY_ACTIVE_FRIEND_NOTIF_IDS, notifId)
    }

    fun cancelAllFriendNotifications(context: Context) {
        val mgr = NotificationManagerCompat.from(context)
        val prefs = context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_ACTIVE_FRIEND_NOTIF_IDS, emptySet()) ?: emptySet()
        set.forEach { raw ->
            raw.toIntOrNull()?.let { id -> mgr.cancel(TAG_FRIEND, id) }
        }
        prefs.edit().remove(KEY_ACTIVE_FRIEND_NOTIF_IDS).apply()
    }

    fun cancelAllAdminNotifications(context: Context) {
        val mgr = NotificationManagerCompat.from(context)
        val prefs = context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_ACTIVE_ADMIN_NOTIF_IDS, emptySet()) ?: emptySet()
        set.forEach { raw ->
            raw.toIntOrNull()?.let { id -> mgr.cancel(TAG_ADMIN, id) }
        }
        prefs.edit().remove(KEY_ACTIVE_ADMIN_NOTIF_IDS).apply()
    }

    fun cancelIncomingCallNotification(context: Context, callId: String, explicitNotifId: Int = -1) {
        val mgr = NotificationManagerCompat.from(context)
        if (callId.isNotBlank()) {
            val notifId = stableNotifId(callId, 60000)
            mgr.cancel(TAG_CALL, notifId)
            mgr.cancel(notifId)
            untrackNotifId(context, KEY_ACTIVE_CALL_NOTIF_IDS, notifId)
        }
        if (explicitNotifId > 0) {
            mgr.cancel(TAG_CALL, explicitNotifId)
            mgr.cancel(explicitNotifId)
            untrackNotifId(context, KEY_ACTIVE_CALL_NOTIF_IDS, explicitNotifId)
        }
        // Also sweep any lingering notification posted on the incoming calls channel
        sweepLingeringCallNotifications(context, mgr)
    }

    fun cancelAllCallNotifications(context: Context) {
        val mgr = NotificationManagerCompat.from(context)
        val prefs = context.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_ACTIVE_CALL_NOTIF_IDS, emptySet()) ?: emptySet()
        set.forEach { raw ->
            raw.toIntOrNull()?.let { id ->
                mgr.cancel(TAG_CALL, id)
                mgr.cancel(id)
            }
        }
        prefs.edit().remove(KEY_ACTIVE_CALL_NOTIF_IDS).apply()
        sweepLingeringCallNotifications(context, mgr)
    }

    private fun sweepLingeringCallNotifications(context: Context, mgr: NotificationManagerCompat) {
        try {
            val systemMgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            systemMgr.activeNotifications?.forEach { sbn ->
                val isCallTag = sbn.tag == TAG_CALL
                val isCallChannel = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    sbn.notification.channelId == CHANNEL_INCOMING_CALLS
                if (isCallTag || isCallChannel) {
                    if (sbn.tag != null) {
                        mgr.cancel(sbn.tag, sbn.id)
                    } else {
                        mgr.cancel(sbn.id)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to sweep lingering call notifications", e)
        }
    }

    fun showPrivateMessageNotification(
        context: Context,
        senderName: String,
        senderBadge: String,
        messagePreview: String,
        chatId: String,
        notificationIdSeed: String = chatId
    ) {
        ensureNotificationChannels(context)
        if (!hasNotificationPermission(context)) return

        val notifId = stableNotifId(notificationIdSeed, 1000)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_TAB, TAB_TARGET_CHAT)
            putExtra(EXTRA_TARGET_CHAT_ID, chatId)
            putExtra(EXTRA_NOTIFICATION_TAG, TAG_MESSAGE)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val badgeLabel = if (senderBadge.isNotBlank()) " [$senderBadge]" else ""
        val title = "$senderName$badgeLabel"
        val body = messagePreview.ifBlank { "Sent you an encrypted private message" }

        val notification = NotificationCompat.Builder(context, CHANNEL_PRIVATE_MESSAGES)
            .setSmallIcon(R.drawable.ic_emblem_crimson)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(6 * 60 * 60 * 1000L)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(TAG_MESSAGE, notifId, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException posting private message notification", e)
        }
    }

    fun showFriendRequestNotification(
        context: Context,
        requesterName: String,
        friendshipId: String,
        isAccepted: Boolean = false
    ) {
        ensureNotificationChannels(context)
        if (!hasNotificationPermission(context)) return

        val notifId = stableNotifId(friendshipId, 20000)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_TAB, TAB_TARGET_FRIENDS)
            putExtra(EXTRA_FRIENDSHIP_ID, friendshipId)
            putExtra(EXTRA_NOTIFICATION_TAG, TAG_FRIEND)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, GeajaoNotificationActionReceiver::class.java).apply {
            action = ACTION_DISMISS_NOTIFICATION
            putExtra(EXTRA_NOTIFICATION_TAG, TAG_FRIEND)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isAccepted) "Friend Request Accepted" else "New Friend Request"
        val body = if (isAccepted) {
            "$requesterName accepted your friend request!"
        } else {
            "$requesterName sent you a friend request on Geajao."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_FRIEND_REQUESTS)
            .setSmallIcon(R.drawable.ic_emblem_emerald)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setAutoCancel(true)
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(30 * 60 * 1000L)
            .setContentIntent(pendingIntent)
            .addAction(0, "Dismiss", dismissPendingIntent)
            .build()

        trackNotifId(context, KEY_ACTIVE_FRIEND_NOTIF_IDS, notifId)
        try {
            NotificationManagerCompat.from(context).notify(TAG_FRIEND, notifId, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException posting friend request notification", e)
        }
    }

    fun showAdminRequestNotification(
        context: Context,
        title: String,
        body: String,
        requestId: String
    ) {
        ensureNotificationChannels(context)
        if (!hasNotificationPermission(context)) return

        val notifId = stableNotifId(requestId, 40000)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_TAB, TAB_TARGET_COMMAND)
            putExtra(EXTRA_NOTIFICATION_TAG, TAG_ADMIN)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, GeajaoNotificationActionReceiver::class.java).apply {
            action = ACTION_DISMISS_NOTIFICATION
            putExtra(EXTRA_NOTIFICATION_TAG, TAG_ADMIN)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ADMIN_REQUESTS)
            .setSmallIcon(R.drawable.ic_geajao_logo_preset)
            .setContentTitle(title.ifBlank { "Admin Approval Request" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(60 * 60 * 1000L)
            .setContentIntent(pendingIntent)
            .addAction(0, "Dismiss", dismissPendingIntent)
            .build()

        trackNotifId(context, KEY_ACTIVE_ADMIN_NOTIF_IDS, notifId)
        try {
            NotificationManagerCompat.from(context).notify(TAG_ADMIN, notifId, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException posting admin request notification", e)
        }
    }

    fun showIncomingCallNotification(
        context: Context,
        callId: String,
        callerName: String,
        callerBadge: String,
        callType: String
    ) {
        if (callId.isBlank() || isCallDismissedOrDeclined(context, callId)) {
            if (callId.isNotBlank()) {
                cancelIncomingCallNotification(context, callId)
            }
            return
        }
        ensureNotificationChannels(context)
        if (!hasNotificationPermission(context)) return

        val isVideo = callType.equals("VIDEO", ignoreCase = true)
        val notifId = stableNotifId(callId, 60000)

        val fullScreenIntent = Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_CALL_ID, callId)
            putExtra(EXTRA_CALLER_NAME, callerName)
            putExtra(EXTRA_CALLER_BADGE, callerBadge)
            putExtra(EXTRA_CALL_TYPE, if (isVideo) "VIDEO" else "VOICE")
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAVIGATE_TAB, TAB_TARGET_CALLS)
            putExtra(EXTRA_CALL_ID, callId)
            putExtra(EXTRA_AUTO_ACCEPT_CALL, true)
            putExtra(EXTRA_NOTIFICATION_TAG, TAG_CALL)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val answerPendingIntent = PendingIntent.getActivity(
            context,
            notifId + 2,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, GeajaoNotificationActionReceiver::class.java).apply {
            action = ACTION_DECLINE_CALL
            putExtra(EXTRA_CALL_ID, callId)
            putExtra(EXTRA_CALL_OUTCOME, CALL_OUTCOME_DECLINED)
            putExtra(EXTRA_NOTIFICATION_TAG, TAG_CALL)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 3,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val label = if (isVideo) "Incoming Geajao Video Call" else "Incoming Geajao Voice Call"
        val notification = NotificationCompat.Builder(context, CHANNEL_INCOMING_CALLS)
            .setSmallIcon(if (isVideo) android.R.drawable.presence_video_online else android.R.drawable.sym_call_incoming)
            .setContentTitle(callerName.ifBlank { "Cadet" })
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(false)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(CALL_RING_TIMEOUT_MS)
            .setDeleteIntent(declinePendingIntent)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePendingIntent)
            .addAction(android.R.drawable.sym_action_call, "Answer", answerPendingIntent)
            .build()

        trackNotifId(context, KEY_ACTIVE_CALL_NOTIF_IDS, notifId)
        try {
            NotificationManagerCompat.from(context).notify(TAG_CALL, notifId, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException posting incoming call notification", e)
        }
    }
}
