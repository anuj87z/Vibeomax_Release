package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.security.SecurityHelpers
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Manages per-device FCM registration tokens under /users/{uid}/fcm_tokens/{deviceId}.
 * - Persists a stable per-install deviceId in EncryptedSharedPreferences.
 * - Registers/refreshes tokens only for the authenticated owner.
 * - Cleans up the device token cleanly on logout to prevent cross-account push leaks.
 */
class FcmTokenRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.applicationContext.getString(com.example.R.string.firestore_database_id)
    ),
    private val auth: FirebaseAuth = com.google.firebase.Firebase.auth
) {
    private fun getOrCreateDeviceId(): String {
        val prefs = SecurityHelpers.getEncryptedPrefs(appContext, PREFS_NAME)
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "dev_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    suspend fun registerToken(token: String, appVersion: String = "1.0.0"): Result<Unit> = try {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val cleanToken = token.trim()
        require(cleanToken.isNotBlank() && cleanToken.length <= 512) { "Invalid FCM token" }
        val deviceId = getOrCreateDeviceId()
        db.collection("users").document(uid)
            .collection("fcm_tokens").document(deviceId)
            .set(
                mapOf(
                    "token" to cleanToken,
                    "platform" to "ANDROID",
                    "appVersion" to appVersion.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "registerToken failed: ${e.javaClass.simpleName}")
        Result.failure(e)
    }

    suspend fun unregisterCurrentDeviceToken(): Result<Unit> = withContext(NonCancellable) {
        try {
            val uid = auth.currentUser?.uid ?: return@withContext Result.success(Unit)
            val deviceId = getOrCreateDeviceId()
            db.collection("users").document(uid)
                .collection("fcm_tokens").document(deviceId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "unregisterCurrentDeviceToken failed: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "FcmTokenRepo"
        private const val PREFS_NAME = "vibeo_fcm_device"
        private const val KEY_DEVICE_ID = "device_id"
    }
}
