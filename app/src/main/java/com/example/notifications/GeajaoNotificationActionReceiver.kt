package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.app
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class GeajaoNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val tag = intent.getStringExtra(GeajaoNotificationHelper.EXTRA_NOTIFICATION_TAG)
        val notifId = intent.getIntExtra(GeajaoNotificationHelper.EXTRA_NOTIFICATION_ID, -1)

        when (action) {
            GeajaoNotificationHelper.ACTION_DISMISS_NOTIFICATION -> {
                if (notifId > 0) {
                    if (tag != null) {
                        NotificationManagerCompat.from(context).cancel(tag, notifId)
                    } else {
                        NotificationManagerCompat.from(context).cancel(notifId)
                    }
                }
            }

            GeajaoNotificationHelper.ACTION_DECLINE_CALL -> {
                val callId = intent.getStringExtra(GeajaoNotificationHelper.EXTRA_CALL_ID).orEmpty()
                val outcome = intent.getStringExtra(GeajaoNotificationHelper.EXTRA_CALL_OUTCOME)
                    ?: GeajaoNotificationHelper.CALL_OUTCOME_DECLINED

                if (callId.isNotBlank()) {
                    GeajaoNotificationHelper.markCallDismissedOrDeclined(context, callId, outcome)
                    GeajaoNotificationHelper.cancelIncomingCallNotification(context, callId, notifId)
                    GeajaoNotificationHelper.sendCallDismissedBroadcast(context, callId)
                } else {
                    GeajaoNotificationHelper.cancelAllCallNotifications(context)
                }

                if (callId.isBlank()) return

                val pendingResult = goAsync()
                try {
                    if (Firebase.auth.currentUser == null) {
                        pendingResult.finish()
                        return
                    }
                    val dbId = context.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(Firebase.app, dbId)
                    db.collection("calls").document(callId).update(
                        mapOf(
                            "status" to "ENDED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).addOnCompleteListener { task ->
                        if (!task.isSuccessful) {
                            Log.w(TAG, "Failed to update declined call $callId in Firestore", task.exception)
                        }
                        pendingResult.finish()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Error handling declined call $callId", e)
                    pendingResult.finish()
                }
            }
        }
    }

    private companion object {
        const val TAG = "GeajaoNotifReceiver"
    }
}
