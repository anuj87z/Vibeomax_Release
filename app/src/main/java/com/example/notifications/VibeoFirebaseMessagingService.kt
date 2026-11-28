package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.repository.FcmTokenRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging client service for Vibeo Max.
 *
 * Responsibilities (client-side only):
 * 1. Persists refreshed FCM registration tokens to `/users/{uid}/fcm_tokens/{deviceId}`
 *    via [FcmTokenRepository] whenever an authenticated user is active.
 * 2. Validates and routes incoming remote FCM payloads through [VibeoNotificationManager],
 *    respecting OS notification permissions, user preview privacy preferences, and deduplication.
 *
 * NOTE: Remote cross-device push dispatch requires a trusted backend sender (Cloud Functions /
 * server using Firebase Admin SDK) reading `/users/{uid}/fcm_tokens`. This client never fakes
 * remote push delivery.
 */
class VibeoFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val clean = token.trim()
        if (clean.isEmpty()) return
        val uid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        }
        if (uid.isNullOrBlank()) {
            Log.d(TAG, "Deferred FCM token sync until user signs in")
            return
        }
        val appCtx = applicationContext
        serviceScope.launch {
            FcmTokenRepository(appCtx).registerToken(
                token = clean,
                appVersion = BuildConfig.VERSION_NAME
            ).onFailure { err ->
                Log.w(TAG, "FCM token refresh registration failed: ${err.javaClass.simpleName}")
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val payload = buildMap<String, String> {
            putAll(remoteMessage.data)
            remoteMessage.messageId?.takeIf { it.isNotBlank() }?.let { msgId ->
                putIfAbsent("dedupKey", msgId)
            }
            remoteMessage.notification?.let { notif ->
                notif.title?.takeIf { it.isNotBlank() }?.let { putIfAbsent("title", it) }
                notif.body?.takeIf { it.isNotBlank() }?.let { putIfAbsent("body", it) }
            }
            if (!containsKey("type") && (containsKey("title") || containsKey("body"))) {
                put("type", "SOCIAL")
            }
        }
        if (payload.isEmpty()) return
        VibeoNotificationManager.handleRemoteNotificationPayload(applicationContext, payload)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "VibeoFcmService"

        /**
         * Fetches the current device FCM token and registers it in Firestore for the
         * currently signed-in user. Safe to call after Google Sign-In or session restore.
         */
        @Suppress("DEPRECATION")
        fun syncCurrentToken(context: Context, scope: CoroutineScope) {
            val appCtx = context.applicationContext
            val uid = try {
                Firebase.auth.currentUser?.uid
            } catch (_: Exception) {
                null
            }
            if (uid.isNullOrBlank()) return
            try {
                FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { token ->
                        val clean = token?.trim().orEmpty()
                        if (clean.isBlank()) return@addOnSuccessListener
                        scope.launch(Dispatchers.IO) {
                            FcmTokenRepository(appCtx).registerToken(
                                token = clean,
                                appVersion = BuildConfig.VERSION_NAME
                            ).onFailure { err ->
                                Log.w(TAG, "FCM token sync failed: ${err.javaClass.simpleName}")
                            }
                        }
                    }
                    .addOnFailureListener { err ->
                        Log.w(TAG, "Unable to fetch FCM token: ${err.javaClass.simpleName}")
                    }
            } catch (e: Exception) {
                Log.w(TAG, "FirebaseMessaging unavailable in current runtime: ${e.javaClass.simpleName}")
            }
        }
    }
}
