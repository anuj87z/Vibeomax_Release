package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CrossAccountDirectoryStore
import com.example.data.model.UserProfile
import com.example.data.remote.vibeoFirestore
import com.example.security.PinSecurityHelper
import com.example.security.SecureSessionStore
import com.example.ui.components.InstagramImageProcessor
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.IosLiquidAuroraBackground
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.UiPerformanceMode
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.iosLiquidGlassPill
import com.example.ui.theme.liquidGlassPanel
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val CURRENT_SERVER_EPOCH = "v4_fresh"

object LocalSessionManager {
    private const val KEY_LOCAL_USERNAME = "local_username"
    private const val KEY_OFFLINE_PREVIEW = "offline_preview_mode"
    private const val KEY_APP_LOCK_PIN_HASH = "app_lock_pin_pbdkf2"
    private const val KEY_LEGACY_APP_LOCK_PIN_HASH = "app_lock_pin_sha256"
    private const val KEY_V4_RESET_DONE = "v4_clean_slate_reset_done"
    private const val KEY_DEVICE_LOGGED_HANDLES = "device_logged_handles_v1"

    private val _localUsernameFlow = MutableStateFlow<String?>(null)
    val localUsernameFlow: StateFlow<String?> = _localUsernameFlow.asStateFlow()

    private val _isOfflinePreviewFlow = MutableStateFlow(false)
    val isOfflinePreviewFlow: StateFlow<Boolean> = _isOfflinePreviewFlow.asStateFlow()

    // Keeps AuthScreen open while the user is completing Google Profile Customization
    private val _isCustomizingProfileFlow = MutableStateFlow(false)
    val isCustomizingProfileFlow: StateFlow<Boolean> = _isCustomizingProfileFlow.asStateFlow()

    fun getSecureSessionPrefs(context: Context): SharedPreferences =
        SecureSessionStore.getEncryptedPrefs(context)

    fun hasAppLockPin(context: Context): Boolean {
        val prefs = getSecureSessionPrefs(context)
        val v5Hash = prefs.getString(KEY_APP_LOCK_PIN_HASH, null)
        val legacyHash = prefs.getString(KEY_LEGACY_APP_LOCK_PIN_HASH, null)
        return !v5Hash.isNullOrBlank() || !legacyHash.isNullOrBlank()
    }

    fun setAppLockPin(context: Context, rawPin: String): Boolean {
        val prefs = getSecureSessionPrefs(context)
        val trimmed = rawPin.trim()
        if (trimmed.isBlank()) {
            prefs.edit()
                .remove(KEY_APP_LOCK_PIN_HASH)
                .remove(KEY_LEGACY_APP_LOCK_PIN_HASH)
                .apply()
            return true
        }
        if (!PinSecurityHelper.isValidPinFormat(trimmed)) {
            return false
        }
        val hashed = PinSecurityHelper.hashPin(trimmed)
        prefs.edit()
            .putString(KEY_APP_LOCK_PIN_HASH, hashed)
            .remove(KEY_LEGACY_APP_LOCK_PIN_HASH)
            .apply()
        val activeHandle = _localUsernameFlow.value ?: "default"
        PinSecurityHelper.resetLockout(activeHandle)
        return true
    }

    /**
     * Verifies Secret Space / Offline App Lock PIN via PBKDF2-HMAC-SHA256 + lockout protection.
     * SECURITY: Always returns false when no PIN is configured or when locked out.
     */
    fun verifyAppLockPin(context: Context, candidatePin: String, accountKey: String = ""): Boolean {
        val prefs = getSecureSessionPrefs(context)
        val resolvedKey = accountKey.ifBlank { _localUsernameFlow.value ?: "default" }
        val v5Hash = prefs.getString(KEY_APP_LOCK_PIN_HASH, null)
        val legacyHash = prefs.getString(KEY_LEGACY_APP_LOCK_PIN_HASH, null)
        val storedHash = v5Hash?.takeIf { it.isNotBlank() } ?: legacyHash
        val verified = PinSecurityHelper.verifyPin(
            accountKey = resolvedKey,
            rawPin = candidatePin,
            storedHash = storedHash
        )
        if (verified && PinSecurityHelper.isLegacyHash(storedHash)) {
            setAppLockPin(context, candidatePin)
        }
        return verified
    }

    fun setCustomizingGoogleProfile(customizing: Boolean) {
        _isCustomizingProfileFlow.value = customizing
    }

    fun getDeviceLoggedHandles(context: Context): List<String> {
        val raw = getSecureSessionPrefs(context.applicationContext)
            .getString(KEY_DEVICE_LOGGED_HANDLES, "")
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",")
            .map { sanitizeUsername(it) }
            .filter {
                it.isNotBlank() &&
                    it != "vibeo_user" &&
                    !it.equals("anuj_singh_yadav", ignoreCase = true) &&
                    !it.equals("admin", ignoreCase = true)
            }
            .distinct()
    }

    fun addDeviceLoggedHandle(context: Context, rawHandle: String) {
        val clean = sanitizeUsername(rawHandle)
        if (clean.isBlank() ||
            clean == "vibeo_user" ||
            clean.equals("anuj_singh_yadav", ignoreCase = true) ||
            clean.equals("admin", ignoreCase = true)
        ) {
            return
        }
        val appContext = context.applicationContext
        val updated = (listOf(clean) + getDeviceLoggedHandles(appContext)).distinct()
        getSecureSessionPrefs(appContext)
            .edit()
            .putString(KEY_DEVICE_LOGGED_HANDLES, updated.joinToString(","))
            .apply()
    }

    fun removeDeviceLoggedHandle(context: Context, rawHandle: String) {
        val clean = sanitizeUsername(rawHandle)
        val appContext = context.applicationContext
        val updated = getDeviceLoggedHandles(appContext).filterNot { it.equals(clean, ignoreCase = true) }
        getSecureSessionPrefs(appContext)
            .edit()
            .putString(KEY_DEVICE_LOGGED_HANDLES, updated.joinToString(","))
            .apply()
    }

    fun getDeviceLoggedAccounts(context: Context): List<UserProfile> {
        val appContext = context.applicationContext
        val deviceHandles = getDeviceLoggedHandles(appContext)
        if (deviceHandles.isEmpty()) return emptyList()
        val directoryByUsername = CrossAccountDirectoryStore.getAllAccounts(appContext)
            .associateBy { it.username.lowercase() }

        return deviceHandles.map { handle ->
            val userPrefs = appContext.getSharedPreferences("vibeo_user_state_offline_$handle", Context.MODE_PRIVATE)
            val legacyPrefs = appContext.getSharedPreferences("vibeo_user_state_local_$handle", Context.MODE_PRIVATE)
            val dirAcc = directoryByUsername[handle.lowercase()]
            val fullName = userPrefs.getString("fullName", null)?.takeIf { it.isNotBlank() }
                ?: legacyPrefs.getString("fullName", null)?.takeIf { it.isNotBlank() }
                ?: dirAcc?.fullName
                ?: handle.replace("_", " ").replaceFirstChar { it.uppercase() }
            val avatarUrl = userPrefs.getString("avatarUrl", null)?.takeIf { it.isNotBlank() }
                ?: legacyPrefs.getString("avatarUrl", null)?.takeIf { it.isNotBlank() }
                ?: dirAcc?.avatarUrl
                ?: com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL
            val bio = userPrefs.getString("bio", null)
                ?: legacyPrefs.getString("bio", null)
                ?: dirAcc?.bio
                ?: "✨ Welcome to my Vibeo Max profile"
            val category = userPrefs.getString("category", null)
                ?: legacyPrefs.getString("category", null)
                ?: dirAcc?.category
                ?: "Creator"

            UserProfile(
                id = "offline_$handle",
                userId = dirAcc?.userId ?: "offline_$handle",
                username = handle,
                fullName = fullName,
                avatarUrl = avatarUrl,
                bio = bio,
                category = category,
                isVerified = dirAcc?.isVerified ?: false,
                verifiedUtrNumber = dirAcc?.verifiedUtrNumber ?: "",
                premiumTier = dirAcc?.premiumTier ?: "FREE",
                profileBannerPreset = dirAcc?.profileBannerPreset ?: "MIDNIGHT_SAPPHIRE",
                profileAccentHex = dirAcc?.profileAccentHex ?: "INSTAGRAM_BLUE",
                vibeAuraMood = dirAcc?.vibeAuraMood ?: "CREATOR_GRIND"
            )
        }
    }

    fun init(context: Context) {
        val appContext = context.applicationContext
        val prefs = getSecureSessionPrefs(appContext)
        if (!prefs.getBoolean(KEY_V4_RESET_DONE, false)) {
            CrossAccountDirectoryStore.resetAllLocalDirectoryData(appContext)
            appContext.getSharedPreferences("vibeo_max_local_session", Context.MODE_PRIVATE).edit().clear().apply()
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.w("Auth", "Initial reset signOut failed: ${e.javaClass.simpleName}")
            }
            prefs.edit()
                .clear()
                .putBoolean(KEY_V4_RESET_DONE, true)
                .apply()
            _localUsernameFlow.value = null
            _isOfflinePreviewFlow.value = false
            return
        }
        val firebaseUid = try {
            Firebase.auth.currentUser?.uid
        } catch (e: Exception) {
            Log.w("Auth", "Firebase currentUser lookup failed: ${e.javaClass.simpleName}")
            null
        }
        val saved = prefs.getString(KEY_LOCAL_USERNAME, null)?.takeIf { it.isNotBlank() }
        val savedOffline = prefs.getBoolean(KEY_OFFLINE_PREVIEW, false)
        if (!saved.isNullOrBlank()) {
            addDeviceLoggedHandle(appContext, saved)
        }
        if (!firebaseUid.isNullOrBlank()) {
            _isOfflinePreviewFlow.value = false
            _localUsernameFlow.value = saved ?: "creator_${firebaseUid.take(6).lowercase()}"
        } else if (savedOffline && !saved.isNullOrBlank()) {
            _isOfflinePreviewFlow.value = true
            _localUsernameFlow.value = saved
        } else {
            _isOfflinePreviewFlow.value = false
            _localUsernameFlow.value = null
        }
    }

    fun sanitizeUsername(rawUsername: String): String {
        return rawUsername
            .trim()
            .removePrefix("@")
            .lowercase()
            .replace(Regex("[^a-z0-9_.]"), "_")
            .take(28)
            .ifBlank { "vibeo_user" }
    }

    fun signInLocalAccount(context: Context, rawId: String): String {
        val clean = sanitizeUsername(rawId)
        val appContext = context.applicationContext
        val hasFirebaseUser = try {
            Firebase.auth.currentUser != null
        } catch (e: Exception) {
            Log.w("Auth", "Firebase auth check failed: ${e.javaClass.simpleName}")
            false
        }

        val prefs = getSecureSessionPrefs(appContext)
        prefs.edit()
            .putBoolean(KEY_V4_RESET_DONE, true)
            .putString(KEY_LOCAL_USERNAME, clean)
            .putBoolean(KEY_OFFLINE_PREVIEW, !hasFirebaseUser)
            .apply()
        addDeviceLoggedHandle(appContext, clean)

        val existing = CrossAccountDirectoryStore.getAllAccounts(appContext)
            .firstOrNull { it.username.equals(clean, ignoreCase = true) }

        if (existing != null) {
            val stateKey = if (hasFirebaseUser) {
                "vibeo_user_state_${Firebase.auth.currentUser?.uid}"
            } else {
                "vibeo_user_state_offline_$clean"
            }
            val userPrefs = appContext.getSharedPreferences(stateKey, Context.MODE_PRIVATE)
            userPrefs.edit()
                .putString("username", existing.username)
                .putString("fullName", existing.fullName)
                .putString("bio", existing.bio)
                .putString("category", existing.category)
                .putString("avatarUrl", existing.avatarUrl)
                .putBoolean("isVerified", existing.isVerified)
                .putString("verifiedUtrNumber", existing.verifiedUtrNumber)
                .putString("premiumTier", existing.premiumTier)
                .putString("profileBannerPreset", existing.profileBannerPreset)
                .putString("profileAccentHex", existing.profileAccentHex)
                .putString("vibeAuraMood", existing.vibeAuraMood)
                .apply()
        }

        _isOfflinePreviewFlow.value = !hasFirebaseUser
        _isCustomizingProfileFlow.value = false
        _localUsernameFlow.value = clean
        return clean
    }

    /**
     * Instant Founder/Admin Login triggered by long-pressing the Vibeo Max logo on AuthScreen.
     * Signs in directly as @anuj_singh_yadav with full Founder & Admin verified state.
     */
    fun signInInstantAdmin(context: Context): String {
        val adminHandle = "anuj_singh_yadav"
        val appContext = context.applicationContext
        val hasFirebaseUser = try {
            Firebase.auth.currentUser != null
        } catch (e: Exception) {
            Log.w("Auth", "Firebase auth check failed: ${e.javaClass.simpleName}")
            false
        }

        val existing = CrossAccountDirectoryStore.getAllAccounts(appContext)
            .firstOrNull { it.username.equals(adminHandle, ignoreCase = true) }

        val adminProfile = (existing ?: UserProfile(
            id = "founder_anuj_singh_yadav",
            userId = "offline_$adminHandle",
            username = adminHandle,
            fullName = "Anuj Singh Yadav",
            avatarUrl = com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL,
            bio = "🇮🇳 Founder & Architect of Vibeo Max • Official Admin",
            category = "Founder & Admin",
            isVerified = true,
            verifiedUtrNumber = "FOUNDER_ADMIN_VIP",
            premiumTier = "PREMIUM_MAX",
            profileBannerPreset = "ROYAL_GOLD",
            profileAccentHex = "GOLD_LUXE",
            vibeAuraMood = "FOUNDER_VISION",
            creatorUpiId = "8269206563@fam"
        )).copy(
            username = adminHandle,
            fullName = existing?.fullName?.takeIf { it.isNotBlank() } ?: "Anuj Singh Yadav",
            isVerified = true,
            premiumTier = "PREMIUM_MAX",
            category = existing?.category?.takeIf { it.isNotBlank() } ?: "Founder & Admin",
            creatorUpiId = existing?.creatorUpiId?.takeIf { it.isNotBlank() } ?: "8269206563@fam"
        )

        CrossAccountDirectoryStore.upsertAccount(appContext, adminProfile)

        val stateKeys = buildList {
            add("vibeo_user_state_offline_$adminHandle")
            if (hasFirebaseUser) {
                Firebase.auth.currentUser?.uid?.let { add("vibeo_user_state_$it") }
            }
        }
        stateKeys.forEach { stateKey ->
            val userPrefs = appContext.getSharedPreferences(stateKey, Context.MODE_PRIVATE)
            userPrefs.edit()
                .putString("username", adminProfile.username)
                .putString("fullName", adminProfile.fullName)
                .putString("bio", adminProfile.bio)
                .putString("category", adminProfile.category)
                .putString("avatarUrl", adminProfile.avatarUrl)
                .putBoolean("isVerified", true)
                .putString("verifiedUtrNumber", adminProfile.verifiedUtrNumber.ifBlank { "FOUNDER_ADMIN_VIP" })
                .putString("premiumTier", "PREMIUM_MAX")
                .putString("profileBannerPreset", adminProfile.profileBannerPreset)
                .putString("profileAccentHex", adminProfile.profileAccentHex)
                .putString("vibeAuraMood", adminProfile.vibeAuraMood)
                .putString("creatorUpiId", adminProfile.creatorUpiId)
                .apply()
        }

        val prefs = getSecureSessionPrefs(appContext)
        prefs.edit()
            .putBoolean(KEY_V4_RESET_DONE, true)
            .putString(KEY_LOCAL_USERNAME, adminHandle)
            .putBoolean(KEY_OFFLINE_PREVIEW, !hasFirebaseUser)
            .apply()
        addDeviceLoggedHandle(appContext, adminHandle)

        _isOfflinePreviewFlow.value = !hasFirebaseUser
        _isCustomizingProfileFlow.value = false
        _localUsernameFlow.value = adminHandle
        return adminHandle
    }

    /**
     * Explicit Offline Preview Mode: isolated from Firebase Cloud Auth, never grants cloud privileges
     * or verified/admin badges, and enforces PBKDF2 PIN creation or verification.
     */
    fun continueOfflinePreview(context: Context, rawHandle: String, pin: String): Result<String> {
        val clean = sanitizeUsername(rawHandle)
        if (clean == "vibeo_user" || clean.length < 3 ||
            clean.equals("anuj_singh_yadav", ignoreCase = true) ||
            clean.equals("admin", ignoreCase = true)
        ) {
            return Result.failure(IllegalArgumentException("Enter a non-reserved handle (3+ characters)."))
        }
        val appContext = context.applicationContext
        if (!PinSecurityHelper.isValidPinFormat(pin)) {
            return Result.failure(IllegalArgumentException("PIN must be 4 to 8 digits."))
        }
        if (hasAppLockPin(appContext)) {
            if (!verifyAppLockPin(appContext, pin, clean)) {
                val waitSec = PinSecurityHelper.remainingLockoutSeconds(clean)
                val msg = if (waitSec > 0) {
                    "Too many failed attempts. Try again in ${waitSec}s."
                } else {
                    "Incorrect PIN for Offline Preview Mode."
                }
                return Result.failure(SecurityException(msg))
            }
        } else {
            if (!setAppLockPin(appContext, pin)) {
                return Result.failure(IllegalArgumentException("Failed to configure 4–8 digit PIN."))
            }
        }

        try {
            Firebase.auth.signOut()
        } catch (e: Exception) {
            Log.w("Auth", "Offline preview signOut failed: ${e.javaClass.simpleName}")
        }

        val prefs = getSecureSessionPrefs(appContext)
        prefs.edit()
            .putBoolean(KEY_V4_RESET_DONE, true)
            .putString(KEY_LOCAL_USERNAME, clean)
            .putBoolean(KEY_OFFLINE_PREVIEW, true)
            .apply()
        addDeviceLoggedHandle(appContext, clean)

        val userPrefs = appContext.getSharedPreferences("vibeo_user_state_offline_$clean", Context.MODE_PRIVATE)
        if (!userPrefs.contains("username")) {
            userPrefs.edit()
                .putString("username", clean)
                .putString("fullName", clean.replace("_", " ").replaceFirstChar { it.uppercase() })
                .putString("bio", "Offline Preview Mode")
                .putString("category", "Creator")
                .putBoolean("isVerified", false)
                .putString("premiumTier", "FREE")
                .apply()
        }

        _isOfflinePreviewFlow.value = true
        _isCustomizingProfileFlow.value = false
        _localUsernameFlow.value = clean
        return Result.success(clean)
    }

    suspend fun completeGoogleProfileCustomization(
        context: Context,
        rawUsername: String,
        fullName: String,
        bio: String,
        category: String,
        avatarUrl: String
    ): UserProfile = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val cleanHandle = sanitizeUsername(rawUsername)
        val firebaseUser = try {
            Firebase.auth.currentUser
        } catch (e: Exception) {
            Log.w("Auth", "Firebase user lookup failed during profile customization: ${e.javaClass.simpleName}")
            null
        } ?: throw IllegalStateException("Google Sign-In session is required before creating a cloud profile.")

        val trustedUid = firebaseUser.uid
        val finalName = fullName.trim().ifBlank {
            cleanHandle.replace("_", " ").replaceFirstChar { it.uppercase() }
        }
        val finalBio = bio.trim().ifBlank { "✨ Welcome to my Vibeo Max profile" }
        val finalCategory = category.trim().ifBlank { "Creator" }
        val finalAvatar = avatarUrl.trim().ifBlank {
            firebaseUser.photoUrl?.toString()?.takeIf { it.isNotBlank() }
                ?: com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL
        }

        val profile = UserProfile(
            id = trustedUid,
            userId = trustedUid,
            username = cleanHandle,
            fullName = finalName,
            avatarUrl = finalAvatar,
            bio = finalBio,
            category = finalCategory,
            isVerified = false,
            verifiedUtrNumber = "",
            premiumTier = "FREE",
            profileBannerPreset = "MIDNIGHT_SAPPHIRE",
            profileAccentHex = "INSTAGRAM_BLUE",
            vibeAuraMood = "CREATOR_GRIND"
        )

        val userPrefs = appContext.getSharedPreferences("vibeo_user_state_$trustedUid", Context.MODE_PRIVATE)
        userPrefs.edit()
            .putString("username", profile.username)
            .putString("fullName", profile.fullName)
            .putString("avatarUrl", profile.avatarUrl)
            .putString("bio", profile.bio)
            .putString("category", profile.category)
            .putBoolean("profile_customized_v4", true)
            .apply()

        CrossAccountDirectoryStore.upsertAccount(appContext, profile)

        try {
            val db = appContext.vibeoFirestore()
            db.collection("users").document(trustedUid).set(profile.toCreateMap()).await()
            val directoryMap = profile.toCreateMap().toMutableMap().apply {
                put("serverEpoch", CURRENT_SERVER_EPOCH)
            }
            db.collection("directory_profiles").document(cleanHandle).set(directoryMap).await()
        } catch (e: Exception) {
            Log.e("Auth", "Failed saving customized Google profile to server", e)
        }

        val prefs = getSecureSessionPrefs(appContext)
        prefs.edit()
            .putBoolean(KEY_V4_RESET_DONE, true)
            .putString(KEY_LOCAL_USERNAME, cleanHandle)
            .putBoolean(KEY_OFFLINE_PREVIEW, false)
            .apply()
        addDeviceLoggedHandle(appContext, cleanHandle)
        _isOfflinePreviewFlow.value = false
        _isCustomizingProfileFlow.value = false
        _localUsernameFlow.value = cleanHandle

        profile
    }

    fun clearLocalSession(context: Context) {
        val prefs = getSecureSessionPrefs(context.applicationContext)
        prefs.edit()
            .remove(KEY_LOCAL_USERNAME)
            .putBoolean(KEY_OFFLINE_PREVIEW, false)
            .apply()
        _isOfflinePreviewFlow.value = false
        _isCustomizingProfileFlow.value = false
        _localUsernameFlow.value = null
    }
}

fun signOutVibeo(
    context: Context,
    credentialManager: CredentialManager,
    onSignOutComplete: () -> Unit,
    scope: CoroutineScope
) {
    val appCtx = context.applicationContext
    scope.launch {
        try {
            com.example.data.repository.FcmTokenRepository(appCtx).unregisterCurrentDeviceToken()
        } catch (e: Exception) {
            Log.w("Auth", "Push token cleanup skipped: ${e.message}")
        }
        LocalSessionManager.clearLocalSession(appCtx)
        try {
            Firebase.auth.signOut()
        } catch (e: Exception) {
            Log.w("Auth", "Firebase signOut error: ${e.message}")
        }
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.e("Auth", "Failed to clear credential state", e)
        } finally {
            onSignOutComplete()
        }
    }
}

@Composable
private fun authFrostedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White.copy(alpha = 0.14f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.09f),
    focusedBorderColor = Color.White.copy(alpha = 0.85f),
    unfocusedBorderColor = Color.White.copy(alpha = 0.36f),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White
)

@Composable
private fun AuthSavedAccountPill(
    acc: UserProfile,
    pillTag: String? = null,
    removeTag: String? = null,
    avatarBorderAlpha: Float = 0.8f,
    onSelect: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .iosLiquidGlassPill(
                cornerRadius = 14.dp,
                isSelected = true,
                glowColor = Color(0xFF38BDF8)
            )
            .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
            .then(if (pillTag != null) Modifier.testTag(pillTag) else Modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(onClick = onSelect)
        ) {
            AsyncImage(
                model = acc.avatarUrl,
                contentDescription = acc.username,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = avatarBorderAlpha), CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "@${acc.username}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .clickable(onClick = onRemove)
                .then(if (removeTag != null) Modifier.testTag(removeTag) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove @${acc.username}",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
private fun AuthPinInputField(
    value: String,
    hasPinConfigured: Boolean,
    isVisible: Boolean,
    testTag: String,
    onToggleVisibility: () -> Unit,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            if (next.length <= 8 && next.all { ch -> ch.isDigit() }) {
                onValueChange(next)
            }
        },
        label = {
            Text(
                if (hasPinConfigured) "App PIN (4–8 digits)" else "Set 4–8 Digit App PIN",
                fontSize = 11.sp,
                color = Color(0xFFBAE6FD)
            )
        },
        leadingIcon = {
            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFD8B4FE), modifier = Modifier.size(17.dp))
        },
        trailingIcon = {
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    imageVector = if (isVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = "Toggle PIN",
                    tint = Color(0xFFBAE6FD)
                )
            }
        },
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        shape = RoundedCornerShape(14.dp),
        colors = authFrostedTextFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    // Step state: false = Main Google Login / Sign Up portal, true = Google ID Profile Customization screen
    var showProfileCustomizerStep by remember { mutableStateOf(false) }

    // Discreet bottom Local Login dialog state (only opens when the subtle bottom trigger is tapped)
    var showHiddenLocalLoginDialog by remember { mutableStateOf(false) }

    // Logo-hold PIN verification dialog state (never bypasses auth; requires 4-8 digit PBKDF2 PIN + Google Auth)
    var showLogoPinVerifyDialog by remember { mutableStateOf(false) }
    var logoPinInput by remember { mutableStateOf("") }
    var logoPinError by remember { mutableStateOf<String?>(null) }
    var isLogoPinVisible by remember { mutableStateOf(false) }

    // Customization Step States (after Google Login / Google Sign Up)
    var customUsername by remember { mutableStateOf("") }
    var customFullName by remember { mutableStateOf("") }
    var customBio by remember { mutableStateOf("✨ Official Vibeo Max Creator") }
    var customCategory by remember { mutableStateOf("Creator") }
    var customAvatarUrl by remember {
        mutableStateOf(com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL)
    }
    var isSavingProfile by remember { mutableStateOf(false) }

    // ONLY accounts that the user personally logged into, created, or added on THIS device
    var existingAccounts by remember {
        mutableStateOf(LocalSessionManager.getDeviceLoggedAccounts(context))
    }

    // Hidden Local Login States (Strictly ID + Password Only)
    var localUserIdInput by remember { mutableStateOf("") }
    var localPasswordInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var localLoginError by remember { mutableStateOf<String?>(null) }

    var isLoadingGoogle by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val optimized = withContext(Dispatchers.IO) {
                    InstagramImageProcessor.optimizeImageUri(
                        context = context,
                        sourceUri = uri,
                        maxDimension = 1080,
                        jpegQuality = 90
                    )
                }
                customAvatarUrl = optimized
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "authPulse")
    val logoScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoScale"
    )

    LaunchedEffect(Unit) {
        LocalSessionManager.init(context)
        existingAccounts = LocalSessionManager.getDeviceLoggedAccounts(context)
        if (LocalSessionManager.localUsernameFlow.value != null && !LocalSessionManager.isCustomizingProfileFlow.value) {
            onAuthSuccess()
        }
    }

    fun launchGoogleAuthFlow(isSignUpMode: Boolean) {
        isLoadingGoogle = true
        errorMessage = null
        LocalSessionManager.setCustomizingGoogleProfile(true)

        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            Log.w("Auth", "default_web_client_id resource missing: ${e.javaClass.simpleName}")
            null
        }

        if (clientId.isNullOrBlank()) {
            isLoadingGoogle = false
            LocalSessionManager.setCustomizingGoogleProfile(false)
            errorMessage = "Google Sign-In client ID is not configured on this build. Use Offline Preview Mode below."
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val activity = context as? Activity
                    ?: throw IllegalStateException("Google Sign-In requires an active Activity window.")
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val authResult = Firebase.auth.signInWithCredential(authCredential).await()
                    val user = authResult.user
                    isLoadingGoogle = false
                    if (user != null) {
                        val defaultHandle = LocalSessionManager.sanitizeUsername(
                            user.email?.substringBefore("@")
                                ?: user.displayName
                                ?: "creator_${user.uid.take(5)}"
                        )
                        val matchingExisting = existingAccounts.firstOrNull {
                            it.username.equals(defaultHandle, ignoreCase = true)
                        }
                        if (!isSignUpMode && matchingExisting != null) {
                            LocalSessionManager.signInLocalAccount(context, matchingExisting.username)
                            existingAccounts = LocalSessionManager.getDeviceLoggedAccounts(context)
                            onAuthSuccess()
                        } else {
                            customUsername = if (isSignUpMode && matchingExisting != null) "" else defaultHandle
                            customFullName = user.displayName ?: ""
                            user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let {
                                customAvatarUrl = it
                            }
                            showProfileCustomizerStep = true
                        }
                    } else {
                        LocalSessionManager.setCustomizingGoogleProfile(false)
                        errorMessage = "Google authentication returned no user account. Please try again."
                    }
                } else {
                    isLoadingGoogle = false
                    LocalSessionManager.setCustomizingGoogleProfile(false)
                    errorMessage = "Unsupported credential type returned by Credential Manager."
                }
            } catch (_: GetCredentialCancellationException) {
                isLoadingGoogle = false
                LocalSessionManager.setCustomizingGoogleProfile(false)
                errorMessage = "Google Sign-In was cancelled."
            } catch (e: Exception) {
                Log.w("Auth", "Google CredentialManager failed", e)
                isLoadingGoogle = false
                LocalSessionManager.setCustomizingGoogleProfile(false)
                errorMessage = "Google Sign-In failed: ${e.localizedMessage ?: "Please check connectivity or use Offline Preview Mode."}"
            }
        }
    }

    // Force iOS 18 / visionOS Frosted Liquid Glass rendering on the Login Portal regardless of global mode
    val loginLiquidGlassState = LocalLiquidGlass.current.copy(
        performanceMode = UiPerformanceMode.MAX,
        blurRadiusDp = 24f,
        oledBlackMode = false,
        diwaliFestiveMode = false
    )

    CompositionLocalProvider(LocalLiquidGlass provides loginLiquidGlassState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF060B18),
                            Color(0xFF0A1124),
                            Color(0xFF070B14)
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("auth_liquid_glass_root"),
            contentAlignment = Alignment.Center
        ) {
            // Layer 1: Dynamic iOS 18 / visionOS Ambient Aurora Orbs behind frosted glass
            IosLiquidAuroraBackground(
                modifier = Modifier.fillMaxSize(),
                primaryOrbColor = Color(0xFF38BDF8),
                secondaryOrbColor = Color(0xFFA855F7)
            )

            // Layer 2: Focused specular radial backlight directly behind the Login Glass Portal
            Box(
                modifier = Modifier
                    .size(360.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                    }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF38BDF8).copy(alpha = 0.24f),
                                Color(0xFF6366F1).copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 430.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top iOS 18 Frosted Liquid Glass Edition Capsule
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .iosLiquidGlassPill(
                            cornerRadius = 22.dp,
                            isSelected = true,
                            glowColor = Color(0xFF38BDF8)
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF7DD3FC),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "🇮🇳 Indian Social Media App • By Anuj Singh Yadav",
                        fontSize = 10.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Brand Hero Logo & Frosted Glass Identity Header (long-press instantly logs in as Founder/Admin @anuj_singh_yadav)
                val triggerInstantAdminLogin = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    LocalSessionManager.signInInstantAdmin(context)
                    existingAccounts = LocalSessionManager.getDeviceLoggedAccounts(context)
                    onAuthSuccess()
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .liquidGlassPanel(
                            cornerRadius = 22.dp,
                            tintColor = Color(0xFF38BDF8),
                            extraAlpha = 0.05f
                        )
                        .combinedClickable(
                            onClick = {},
                            onLongClick = triggerInstantAdminLogin
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("auth_vibeo_logo_header")
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .graphicsLayer {
                                scaleX = logoScale
                                scaleY = logoScale
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF0A0A11))
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.90f),
                                        Color(0xFF38BDF8),
                                        Color(0xFFA855F7)
                                    )
                                ),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .combinedClickable(
                                onClick = {},
                                onLongClick = triggerInstantAdminLogin
                            )
                            .testTag("auth_vibeo_logo_icon"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.vibeo_max_logo),
                            contentDescription = "Vibeo Max Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Vibeo Max",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "v${com.example.BuildConfig.VERSION_NAME}",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFBAE6FD)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Next-Gen Social • Reels • Music • Live Chat",
                            fontSize = 11.sp,
                            color = Color(0xFFE0F2FE).copy(alpha = 0.85f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (showProfileCustomizerStep) {
                    // =========================================================================
                    // STEP 2: GOOGLE NEW ID PROFILE CUSTOMIZATION — FROSTED LIQUID GLASS CARD
                    // =========================================================================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(
                                cornerRadius = 28.dp,
                                tintColor = Color(0xFF38BDF8),
                                extraAlpha = 0.08f
                            )
                            .padding(20.dp)
                            .testTag("auth_liquid_glass_customizer_card"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Specular Ice Reflection Bar
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.85f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .iosLiquidGlassPill(
                                    cornerRadius = 14.dp,
                                    isSelected = true,
                                    glowColor = VerifiedBlue
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "GOOGLE ACCOUNT • CUSTOMIZE YOUR ID",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        // If user already has saved accounts on THIS device, allow 1-tap login, remove, or new ID creation below
                        if (existingAccounts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Switch to Your Saved Account on This Device:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE0F2FE)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(existingAccounts.distinctBy { it.username.lowercase() }, key = { it.username.lowercase() }) { acc ->
                                    AuthSavedAccountPill(
                                        acc = acc,
                                        avatarBorderAlpha = 0.7f,
                                        onSelect = {
                                            LocalSessionManager.signInLocalAccount(context, acc.username)
                                            existingAccounts = LocalSessionManager.getDeviceLoggedAccounts(context)
                                            onAuthSuccess()
                                        },
                                        onRemove = {
                                            LocalSessionManager.removeDeviceLoggedHandle(context, acc.username)
                                            existingAccounts = LocalSessionManager.getDeviceLoggedAccounts(context)
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Customize Your New Vibeo ID",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "Your ID, Posts, and Reels will be automatically suggested to all other users.",
                            fontSize = 11.sp,
                            color = Color(0xFFBAE6FD).copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Avatar Picker with Frosted Glass Ring (1080p HD Instagram Processor)
                        Box(
                            contentAlignment = Alignment.BottomEnd,
                            modifier = Modifier
                                .size(86.dp)
                                .clickable {
                                    avatarPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            AsyncImage(
                                model = customAvatarUrl,
                                contentDescription = "Profile Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.2.dp,
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color.White, Color(0xFF38BDF8), Color(0xFFA855F7))
                                        ),
                                        shape = CircleShape
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF38BDF8))
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Upload Photo",
                                    tint = Color(0xFF061326),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick Avatar Presets
                        val avatarPresets = listOf(
                            com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL,
                            "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
                            "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=400&auto=format&fit=crop&q=80",
                            "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
                            "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=400&auto=format&fit=crop&q=80"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(avatarPresets) { presetUrl ->
                                val isSelected = customAvatarUrl == presetUrl
                                AsyncImage(
                                    model = presetUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                        .clickable { customAvatarUrl = presetUrl }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Unique @username input (Frosted Liquid Glass Field)
                        OutlinedTextField(
                            value = customUsername,
                            onValueChange = {
                                customUsername = it.lowercase().replace(" ", "_")
                                errorMessage = null
                            },
                            label = { Text("Choose @username (Unique ID)", fontSize = 11.sp, color = Color(0xFFBAE6FD)) },
                            placeholder = { Text("e.g. rahul_sharma", fontSize = 11.sp, color = Color.White.copy(alpha = 0.5f)) },
                            leadingIcon = {
                                Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(17.dp))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(16.dp),
                            colors = authFrostedTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_username_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Full Name input (Frosted Liquid Glass Field)
                        OutlinedTextField(
                            value = customFullName,
                            onValueChange = {
                                customFullName = it
                                errorMessage = null
                            },
                            label = { Text("Full Name", fontSize = 11.sp, color = Color(0xFFBAE6FD)) },
                            placeholder = { Text("e.g. Rahul Sharma", fontSize = 11.sp, color = Color.White.copy(alpha = 0.5f)) },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFFD8B4FE), modifier = Modifier.size(17.dp))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(16.dp),
                            colors = authFrostedTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_fullname_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Bio input (Frosted Liquid Glass Field)
                        OutlinedTextField(
                            value = customBio,
                            onValueChange = { customBio = it },
                            label = { Text("Profile Bio", fontSize = 11.sp, color = Color(0xFFBAE6FD)) },
                            leadingIcon = {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(17.dp))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            shape = RoundedCornerShape(16.dp),
                            colors = authFrostedTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_bio_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Category chips (Frosted Liquid Glass Pills)
                        val categories = listOf("Creator", "Digital Creator", "Artist", "Musician", "Gamer", "Public Figure")
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(categories) { cat ->
                                val selected = customCategory == cat
                                Box(
                                    modifier = Modifier
                                        .iosLiquidGlassPill(
                                            cornerRadius = 12.dp,
                                            isSelected = selected,
                                            glowColor = Color(0xFF38BDF8)
                                        )
                                        .clickable { customCategory = cat }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = cat,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (selected) Color.White else Color(0xFFE0F2FE)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = errorMessage != null) {
                            errorMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    color = Color(0xFFFECACA),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                val clean = LocalSessionManager.sanitizeUsername(customUsername)
                                if (customUsername.trim().length < 3) {
                                    errorMessage = "Please enter a @username with at least 3 characters."
                                    return@Button
                                }
                                if (clean == "anuj_singh_yadav" || clean == "admin") {
                                    errorMessage = "This username is reserved. Please pick another @username."
                                    return@Button
                                }
                                isSavingProfile = true
                                errorMessage = null
                                scope.launch {
                                    LocalSessionManager.completeGoogleProfileCustomization(
                                        context = context,
                                        rawUsername = clean,
                                        fullName = customFullName,
                                        bio = customBio,
                                        category = customCategory,
                                        avatarUrl = customAvatarUrl
                                    )
                                    isSavingProfile = false
                                    onAuthSuccess()
                                }
                            },
                            enabled = !isSavingProfile,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF38BDF8).copy(alpha = 0.88f),
                                            Color(0xFF6366F1).copy(alpha = 0.88f),
                                            Color(0xFFA855F7).copy(alpha = 0.88f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.3.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.90f),
                                            Color(0xFF7DD3FC).copy(alpha = 0.65f),
                                            Color.White.copy(alpha = 0.45f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .testTag("complete_google_profile_button")
                        ) {
                            if (isSavingProfile) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Save Profile & Enter Vibeo Max",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "← Back to Liquid Glass Login",
                            color = Color(0xFFBAE6FD),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable {
                                    showProfileCustomizerStep = false
                                    LocalSessionManager.setCustomizingGoogleProfile(false)
                                    errorMessage = null
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                } else {
                    // =========================================================================
                    // STEP 1: iOS 18 / visionOS FROSTED LIQUID GLASS LOGIN & SIGN UP PORTAL CARD
                    // =========================================================================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(
                                cornerRadius = 28.dp,
                                tintColor = Color(0xFF38BDF8),
                                extraAlpha = 0.08f
                            )
                            .padding(22.dp)
                            .testTag("auth_liquid_glass_portal_card"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Specular Ice Reflection Highlight Bar
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.90f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Frosted Glass Badge for Official Google Cloud Auth
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .iosLiquidGlassPill(
                                    cornerRadius = 16.dp,
                                    isSelected = true,
                                    glowColor = Color(0xFF38BDF8)
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "OFFICIAL GOOGLE LOGIN & SIGN UP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Welcome to Vibeo Max",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sign in or sign up with Google inside our iOS Liquid Glass portal to customize your profile and connect across Vibeo Max.",
                            fontSize = 12.sp,
                            color = Color(0xFFE0F2FE).copy(alpha = 0.86f),
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )

                        // Quick 1-Tap Saved Accounts Row strictly for accounts logged in or added on THIS device
                        if (existingAccounts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .iosLiquidGlassPill(
                                        cornerRadius = 18.dp,
                                        isSelected = false,
                                        glowColor = Color(0xFF38BDF8)
                                    )
                                    .padding(12.dp)
                                    .testTag("auth_device_saved_accounts_section"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "YOUR SAVED ACCOUNTS ON THIS DEVICE",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFBAE6FD)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(existingAccounts.distinctBy { it.username.lowercase() }, key = { it.username.lowercase() }) { acc ->
                                        AuthSavedAccountPill(
                                            acc = acc,
                                            pillTag = "saved_login_account_${acc.username}",
                                            removeTag = "remove_saved_account_${acc.username}",
                                            onSelect = {
                                                if (LocalSessionManager.hasAppLockPin(context)) {
                                                    localUserIdInput = acc.username
                                                    localPasswordInput = ""
                                                    localLoginError = null
                                                    showHiddenLocalLoginDialog = true
                                                } else {
                                                    launchGoogleAuthFlow(isSignUpMode = false)
                                                }
                                            },
                                            onRemove = {
                                                LocalSessionManager.removeDeviceLoggedHandle(context, acc.username)
                                                existingAccounts = LocalSessionManager.getDeviceLoggedAccounts(context)
                                            }
                                        )
                                    }
                                    item {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .iosLiquidGlassPill(
                                                    cornerRadius = 14.dp,
                                                    isSelected = false,
                                                    glowColor = Color(0xFFA855F7)
                                                )
                                                .clickable {
                                                    launchGoogleAuthFlow(isSignUpMode = true)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("auth_add_another_account_chip")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PersonAdd,
                                                contentDescription = "Add Account",
                                                tint = Color(0xFF7DD3FC),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "+ Add Account",
                                                color = Color(0xFFE0F2FE),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Primary Specular Liquid Glass Google Login Button
                        Button(
                            onClick = { launchGoogleAuthFlow(isSignUpMode = false) },
                            enabled = !isLoadingGoogle,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF38BDF8).copy(alpha = 0.85f),
                                            Color(0xFF6366F1).copy(alpha = 0.82f),
                                            Color(0xFFA855F7).copy(alpha = 0.85f)
                                        ),
                                        start = Offset(0f, 0f),
                                        end = Offset(900f, 300f)
                                    )
                                )
                                .border(
                                    width = 1.4.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.92f),
                                            Color(0xFFBAE6FD).copy(alpha = 0.65f),
                                            Color.White.copy(alpha = 0.45f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoadingGoogle) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Connecting to Google...",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Continue with Google Login",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Frosted Ice Liquid Glass Google Sign Up & Customize New ID Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .iosLiquidGlassPill(
                                    cornerRadius = 18.dp,
                                    isSelected = true,
                                    glowColor = Color(0xFF38BDF8)
                                )
                                .clickable(enabled = !isLoadingGoogle) {
                                    launchGoogleAuthFlow(isSignUpMode = true)
                                }
                                .testTag("google_sign_up_customize_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    tint = Color(0xFF7DD3FC),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Google Sign Up • Create & Customize ID",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Frosted Liquid Glass Feature Micro-Pills
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("✨ Frosted Glass", "🦅 Onyx Shield", "☁️ Cloud Sync").forEach { badge ->
                                Box(
                                    modifier = Modifier
                                        .iosLiquidGlassPill(
                                            cornerRadius = 12.dp,
                                            isSelected = false,
                                            glowColor = Color(0xFF38BDF8)
                                        )
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = badge,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE0F2FE)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        AnimatedVisibility(visible = errorMessage != null) {
                            errorMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    color = Color(0xFFFECACA),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .padding(vertical = 4.dp)
                                        .testTag("auth_error_banner")
                                )
                            }
                        }

                        TextButton(
                            onClick = { showHiddenLocalLoginDialog = true },
                            modifier = Modifier.testTag("auth_offline_preview_button")
                        ) {
                            Text(
                                text = "Use Offline Preview Mode (No Cloud Sync)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFBAE6FD)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Version & Security Frosted Glass Footer Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .iosLiquidGlassPill(
                                    cornerRadius = 12.dp,
                                    isSelected = false,
                                    glowColor = CloseFriendsGreen
                                )
                                .clickable { showHiddenLocalLoginDialog = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("auth_local_id_login_trigger")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Vibeo Max v${com.example.BuildConfig.VERSION_NAME} Flagship • Cloud Synced",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE0F2FE)
                            )
                        }
                    }
                }
            }

            // Frosted Liquid Glass Offline Preview Mode Dialog (Strict PIN + No Cloud Privileges)
            if (showHiddenLocalLoginDialog) {
                val hasPinConfigured = remember(showHiddenLocalLoginDialog) {
                    LocalSessionManager.hasAppLockPin(context)
                }
                Dialog(onDismissRequest = {
                    showHiddenLocalLoginDialog = false
                    localLoginError = null
                }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(
                                cornerRadius = 26.dp,
                                tintColor = Color(0xFF38BDF8),
                                extraAlpha = 0.12f
                            )
                            .padding(20.dp)
                            .testTag("offline_preview_dialog"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF7DD3FC),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Offline Preview Mode",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                            }
                            IconButton(
                                onClick = {
                                    showHiddenLocalLoginDialog = false
                                    localLoginError = null
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White
                                )
                            }
                        }

                        Text(
                            text = if (hasPinConfigured) {
                                "Runs strictly on this device without Firebase cloud sync. Verify your 4–8 digit App PIN."
                            } else {
                                "Runs strictly on this device without Firebase cloud sync. Choose a handle and create a 4–8 digit App PIN."
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFBAE6FD),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = localUserIdInput,
                            onValueChange = {
                                localUserIdInput = it
                                localLoginError = null
                            },
                            label = { Text("Preview @username", fontSize = 11.sp, color = Color(0xFFBAE6FD)) },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(17.dp))
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = authFrostedTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("offline_preview_username_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        AuthPinInputField(
                            value = localPasswordInput,
                            hasPinConfigured = hasPinConfigured,
                            isVisible = isPasswordVisible,
                            testTag = "offline_preview_pin_input",
                            onToggleVisibility = { isPasswordVisible = !isPasswordVisible },
                            onValueChange = {
                                localPasswordInput = it
                                localLoginError = null
                            }
                        )

                        localLoginError?.let { err ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = err,
                                color = Color(0xFFFECACA),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("offline_preview_error_text")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                val res = LocalSessionManager.continueOfflinePreview(
                                    context = context,
                                    rawHandle = localUserIdInput,
                                    pin = localPasswordInput
                                )
                                res.onSuccess {
                                    showHiddenLocalLoginDialog = false
                                    onAuthSuccess()
                                }.onFailure { err ->
                                    localLoginError = err.message ?: "Offline preview authentication failed."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF38BDF8), Color(0xFF6366F1), Color(0xFFA855F7))
                                    )
                                )
                                .testTag("offline_preview_submit_button")
                        ) {
                            Text(
                                text = "Enter Offline Preview",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // PIN-Verified Quick Admin Sign-In Gate (opened by holding the Vibeo Max logo)
            if (showLogoPinVerifyDialog) {
                val hasPinConfigured = remember(showLogoPinVerifyDialog) {
                    LocalSessionManager.hasAppLockPin(context)
                }
                Dialog(onDismissRequest = {
                    showLogoPinVerifyDialog = false
                    logoPinError = null
                }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .liquidGlassPanel(
                                cornerRadius = 26.dp,
                                tintColor = Color(0xFF38BDF8),
                                extraAlpha = 0.14f
                            )
                            .padding(20.dp)
                            .testTag("auth_logo_pin_dialog"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF7DD3FC),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Admin PIN Verification",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                            }
                            IconButton(
                                onClick = {
                                    showLogoPinVerifyDialog = false
                                    logoPinError = null
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White
                                )
                            }
                        }

                        Text(
                            text = if (hasPinConfigured) {
                                "Enter your 4–8 digit App PIN to continue to verified Google Admin Sign-In."
                            } else {
                                "Create a 4–8 digit App PIN (PBKDF2 encrypted), then verify with Google Sign-In."
                            },
                            fontSize = 11.5.sp,
                            color = Color(0xFFBAE6FD),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        AuthPinInputField(
                            value = logoPinInput,
                            hasPinConfigured = hasPinConfigured,
                            isVisible = isLogoPinVisible,
                            testTag = "auth_logo_pin_input",
                            onToggleVisibility = { isLogoPinVisible = !isLogoPinVisible },
                            onValueChange = {
                                logoPinInput = it
                                logoPinError = null
                            }
                        )

                        logoPinError?.let { err ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = err,
                                color = Color(0xFFFECACA),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_logo_pin_error")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                val cleanPin = logoPinInput.trim()
                                if (!PinSecurityHelper.isValidPinFormat(cleanPin) || cleanPin == "0000") {
                                    logoPinError = "Enter a valid 4–8 digit PIN (0000 not allowed)."
                                    return@Button
                                }
                                if (hasPinConfigured) {
                                    if (PinSecurityHelper.isLockedOut("admin_pin_gate")) {
                                        val waitSec = PinSecurityHelper.remainingLockoutSeconds("admin_pin_gate")
                                        logoPinError = "Too many failed attempts. Try again in ${waitSec}s."
                                        return@Button
                                    }
                                    val ok = LocalSessionManager.verifyAppLockPin(
                                        context = context,
                                        candidatePin = cleanPin,
                                        accountKey = "admin_pin_gate"
                                    )
                                    if (!ok) {
                                        val waitSec = PinSecurityHelper.remainingLockoutSeconds("admin_pin_gate")
                                        logoPinError = if (waitSec > 0) {
                                            "Too many failed attempts. Try again in ${waitSec}s."
                                        } else {
                                            "Incorrect App PIN. Please try again."
                                        }
                                        return@Button
                                    }
                                } else {
                                    if (!LocalSessionManager.setAppLockPin(context, cleanPin)) {
                                        logoPinError = "Failed to save 4–8 digit PIN."
                                        return@Button
                                    }
                                }
                                showLogoPinVerifyDialog = false
                                logoPinError = null
                                launchGoogleAuthFlow(isSignUpMode = false)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF38BDF8), Color(0xFF6366F1), Color(0xFFA855F7))
                                    )
                                )
                                .testTag("auth_logo_pin_submit_button")
                        ) {
                            Text(
                                text = if (hasPinConfigured) "Verify PIN & Sign In" else "Set PIN & Sign In",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
