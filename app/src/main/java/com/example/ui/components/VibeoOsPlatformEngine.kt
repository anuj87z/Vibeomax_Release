package com.example.ui.components

import android.app.Activity
import android.app.KeyguardManager
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.util.Rational
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.MainActivity
import com.example.R
import com.example.notifications.VibeoDeepLink
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeoOrange
import com.example.ui.theme.liquidGlassPanel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Collections
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Finds the hosting [Activity] from a Compose [Context].
 */
fun Context.findHostActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

// ============================================================================
// 1. PICTURE-IN-PICTURE (PiP) CONTROLLER (Reels & Live WebRTC Video Calls)
// ============================================================================

object VibeoPipController {
    private const val PREFS_PIP = "vibeo_pip_prefs"
    private const val KEY_AUTO_PIP = "auto_pip_enabled"

    private val _isInPipModeFlow = MutableStateFlow(false)
    val isInPipModeFlow: StateFlow<Boolean> = _isInPipModeFlow.asStateFlow()

    private val _autoPipEnabledFlow = MutableStateFlow(true)
    val autoPipEnabledFlow: StateFlow<Boolean> = _autoPipEnabledFlow.asStateFlow()

    fun init(context: Context) {
        val enabled = context.applicationContext
            .getSharedPreferences(PREFS_PIP, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_PIP, true)
        _autoPipEnabledFlow.value = enabled
    }

    fun setAutoPipEnabled(context: Context, enabled: Boolean) {
        _autoPipEnabledFlow.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_PIP, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_PIP, enabled)
            .apply()
    }

    fun onSystemPipModeChanged(isInPictureInPictureMode: Boolean) {
        _isInPipModeFlow.value = isInPictureInPictureMode
    }

    fun exitInAppPipFallback() {
        _isInPipModeFlow.value = false
    }

    /**
     * Enters Android O+ native Picture-in-Picture mode with a 9:16 vertical aspect ratio.
     * Falls back to in-app floating PiP state if the host window manager does not support OS PiP.
     */
    fun enterPipMode(
        context: Context,
        aspectWidth: Int = 9,
        aspectHeight: Int = 16
    ): Boolean {
        val activity = context.findHostActivity()
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val hasPipFeature = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
            if (hasPipFeature) {
                try {
                    val safeRatio = Rational(aspectWidth.coerceIn(1, 21), aspectHeight.coerceIn(1, 21))
                    val params = PictureInPictureParams.Builder()
                        .setAspectRatio(safeRatio)
                        .build()
                    val entered = activity.enterPictureInPictureMode(params)
                    if (entered) {
                        _isInPipModeFlow.value = true
                        return true
                    }
                } catch (_: Exception) {
                    // Fall through to in-app PiP fallback
                }
            }
        }
        // Toggle in-app floating PiP mode fallback so streaming emulators & all devices get PiP experience
        _isInPipModeFlow.value = !_isInPipModeFlow.value
        return _isInPipModeFlow.value
    }
}

// ============================================================================
// 2. ANDROID HOME SCREEN APP SHORTCUTS MANAGER (Static + Dynamic Shortcuts)
// ============================================================================

object VibeoAppShortcutsManager {
    const val ACTION_RECORD_REEL = "com.example.SHORTCUT_RECORD_REEL"
    const val ACTION_OPEN_DMS = "com.example.SHORTCUT_DMS"
    const val ACTION_TRENDING_BHARAT = "com.example.SHORTCUT_TRENDING"

    fun registerDynamicShortcuts(context: Context): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return 0
        val shortcutManager = context.getSystemService(ShortcutManager::class.java) ?: return 0
        return try {
            val reelShortcut = ShortcutInfo.Builder(context, "shortcut_record_reel")
                .setShortLabel(context.getString(R.string.shortcut_record_reel_short))
                .setLongLabel(context.getString(R.string.shortcut_record_reel_long))
                .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher_round))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = ACTION_RECORD_REEL
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
                .setRank(0)
                .build()

            val dmShortcut = ShortcutInfo.Builder(context, "shortcut_direct_messages")
                .setShortLabel(context.getString(R.string.shortcut_dms_short))
                .setLongLabel(context.getString(R.string.shortcut_dms_long))
                .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher_round))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = ACTION_OPEN_DMS
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
                .setRank(1)
                .build()

            val trendingShortcut = ShortcutInfo.Builder(context, "shortcut_trending_bharat")
                .setShortLabel(context.getString(R.string.shortcut_trending_short))
                .setLongLabel(context.getString(R.string.shortcut_trending_long))
                .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher_round))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = ACTION_TRENDING_BHARAT
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
                .setRank(2)
                .build()

            val list = listOf(reelShortcut, dmShortcut, trendingShortcut)
            shortcutManager.dynamicShortcuts = list
            list.size
        } catch (_: Exception) {
            0
        }
    }
}

// ============================================================================
// 3. BIOMETRIC & HARDWARE KEYGUARD LOCK (Secret Space Vault & Creator Wallet)
// ============================================================================

object VibeoBiometricAuthHelper {
    private const val PREFS_BIO = "vibeo_biometric_security_prefs"
    private const val KEY_BIO_ENABLED = "biometric_lock_enabled"
    private const val KEY_WALLET_BIO_ENABLED = "wallet_biometric_lock_enabled"

    fun isBiometricOrDeviceCredentialAvailable(context: Context): Boolean {
        val pm = context.packageManager
        val hasBioHardware = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm.hasSystemFeature(PackageManager.FEATURE_FACE)) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm.hasSystemFeature(PackageManager.FEATURE_IRIS))
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceSecure = km?.isDeviceSecure == true || km?.isKeyguardSecure == true
        return hasBioHardware || isDeviceSecure
    }

    fun isBiometricVaultEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_BIO, Context.MODE_PRIVATE)
            .getBoolean(KEY_BIO_ENABLED, true)
    }

    fun setBiometricVaultEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_BIO, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BIO_ENABLED, enabled)
            .apply()
    }

    fun isWalletBiometricGuardEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_BIO, Context.MODE_PRIVATE)
            .getBoolean(KEY_WALLET_BIO_ENABLED, false)
    }

    fun setWalletBiometricGuardEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_BIO, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_WALLET_BIO_ENABLED, enabled)
            .apply()
    }

    /**
     * Builds an Android system Device Credential / Biometric confirmation intent when supported by the OS Keyguard.
     */
    @Suppress("DEPRECATION")
    fun createDeviceCredentialConfirmIntent(
        context: Context,
        title: String = "Vibeo Max Security Vault",
        description: String = "Verify your fingerprint, face, or device screen lock to continue"
    ): Intent? {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return null
        return if (km.isDeviceSecure || km.isKeyguardSecure) {
            try {
                km.createConfirmDeviceCredentialIntent(title, description)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }
}

// ============================================================================
// 4. 150 MB LRU VIDEO DISK CACHE & NEXT-REEL PRELOADER (Zero-Buffer Playback)
// ============================================================================

data class VideoCacheStats(
    val cachedFileCount: Int = 0,
    val totalBytesUsed: Long = 0L,
    val maxBudgetBytes: Long = VibeoVideoDiskCacheEngine.MAX_CACHE_BYTES,
    val cacheHitsCount: Long = 0L
) {
    val totalMbFormatted: String
        get() = String.format(java.util.Locale.US, "%.1f MB", totalBytesUsed / (1024.0 * 1024.0))
}

object VibeoVideoDiskCacheEngine {
    const val MAX_CACHE_BYTES: Long = 150L * 1024L * 1024L // 150 MB LRU Budget
    private const val CACHE_DIR_NAME = "vibeo_video_lru_cache"
    private const val MIN_VALID_VIDEO_BYTES = 512L

    private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightUrls: MutableSet<String> = Collections.synchronizedSet(HashSet())
    private val cacheHitCounter = AtomicLong(0L)

    private val _cacheStatsFlow = MutableStateFlow(VideoCacheStats())
    val cacheStatsFlow: StateFlow<VideoCacheStats> = _cacheStatsFlow.asStateFlow()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun getCacheDir(context: Context): File {
        val dir = File(context.applicationContext.cacheDir, CACHE_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun cacheKeyForUrl(videoUrl: String): String {
        val clean = videoUrl.trim().substringBefore("#")
        val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    /**
     * Checks if [videoUrl] is already stored in the 150 MB LRU disk cache.
     * If present and valid, updates its LRU timestamp and returns the local [File].
     */
    @Synchronized
    fun getCachedVideoFileOrNull(context: Context, videoUrl: String): File? {
        val clean = videoUrl.trim()
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) return null
        val key = cacheKeyForUrl(clean)
        val file = File(getCacheDir(context), "reel_$key.mp4")
        if (file.exists() && file.length() >= MIN_VALID_VIDEO_BYTES) {
            file.setLastModified(System.currentTimeMillis())
            val hits = cacheHitCounter.incrementAndGet()
            refreshCacheStats(context, hits)
            return file
        }
        return null
    }

    /**
     * Atomically writes raw MP4 bytes into the LRU cache and enforces the [maxBudgetBytes] eviction limit.
     */
    @Synchronized
    fun putVideoBytesInCache(
        context: Context,
        videoUrl: String,
        bytes: ByteArray,
        maxBudgetBytes: Long = MAX_CACHE_BYTES
    ): File? {
        if (bytes.size < MIN_VALID_VIDEO_BYTES) return null
        val dir = getCacheDir(context)
        val key = cacheKeyForUrl(videoUrl)
        val tmpFile = File(dir, "reel_${key}_${System.nanoTime()}.tmp")
        val targetFile = File(dir, "reel_$key.mp4")
        return try {
            tmpFile.writeBytes(bytes)
            if (targetFile.exists()) {
                targetFile.delete()
            }
            val renamed = tmpFile.renameTo(targetFile)
            val finalFile = if (renamed) targetFile else {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
                targetFile
            }
            finalFile.setLastModified(System.currentTimeMillis())
            evictIfOverBudget(dir, maxBudgetBytes)
            refreshCacheStats(context)
            finalFile
        } catch (_: Exception) {
            tmpFile.delete()
            null
        }
    }

    /**
     * Evicts least-recently-used `.mp4` files until total cache directory size is <= [maxBudgetBytes].
     */
    @Synchronized
    fun evictIfOverBudget(cacheDir: File, maxBudgetBytes: Long = MAX_CACHE_BYTES): Int {
        val files = cacheDir.listFiles { f -> f.isFile && f.name.endsWith(".mp4") }?.toMutableList()
            ?: return 0
        var totalSize = files.sumOf { it.length() }
        if (totalSize <= maxBudgetBytes) return 0

        // Sort oldest lastModified first (LRU eviction)
        files.sortBy { it.lastModified() }
        var evictedCount = 0
        for (file in files) {
            if (totalSize <= maxBudgetBytes) break
            val len = file.length()
            if (file.delete()) {
                totalSize -= len
                evictedCount++
            }
        }
        return evictedCount
    }

    @Synchronized
    fun refreshCacheStats(
        context: Context,
        hitsOverride: Long = cacheHitCounter.get()
    ): VideoCacheStats {
        val dir = getCacheDir(context)
        val mp4Files = dir.listFiles { f -> f.isFile && f.name.endsWith(".mp4") }.orEmpty()
        val stats = VideoCacheStats(
            cachedFileCount = mp4Files.size,
            totalBytesUsed = mp4Files.sumOf { it.length() },
            maxBudgetBytes = MAX_CACHE_BYTES,
            cacheHitsCount = hitsOverride
        )
        _cacheStatsFlow.value = stats
        return stats
    }

    @Synchronized
    fun clearCache(context: Context): Int {
        val dir = getCacheDir(context)
        val files = dir.listFiles().orEmpty()
        var deleted = 0
        files.forEach { f ->
            if (f.isFile && f.delete()) deleted++
        }
        cacheHitCounter.set(0L)
        refreshCacheStats(context, 0L)
        return deleted
    }

    /**
     * Asynchronously preloads the next [maxPreloadCount] remote Reel MP4 URLs into the 150 MB LRU disk cache
     * so swiping to the next Reel plays with 0ms network buffering.
     */
    fun preloadNextReels(
        context: Context,
        videoUrls: List<String>,
        maxPreloadCount: Int = 3,
        isDataSaverActive: Boolean = false
    ) {
        if (isDataSaverActive) return
        val appCtx = context.applicationContext
        val targets = videoUrls
            .map { it.split("|", ",").firstOrNull()?.trim().orEmpty() }
            .filter { (it.startsWith("https://") || it.startsWith("http://")) && InstagramImageProcessor.isVideoMediaUrl(it) }
            .distinct()
            .take(maxPreloadCount)

        if (targets.isEmpty()) return

        targets.forEach { url ->
            if (getCachedVideoFileOrNull(appCtx, url) != null) return@forEach
            if (!inFlightUrls.add(url)) return@forEach

            cacheScope.launch {
                try {
                    val req = Request.Builder().url(url).get().build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val bodyBytes = resp.body?.bytes()
                            if (bodyBytes != null && bodyBytes.size >= MIN_VALID_VIDEO_BYTES) {
                                putVideoBytesInCache(appCtx, url, bodyBytes)
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Best-effort background preload; silently ignore network timeouts
                } finally {
                    inFlightUrls.remove(url)
                }
            }
        }
    }
}

// ============================================================================
// 5. RESILIENT BACKGROUND UPLOAD QUEUE (Offline Post / Reel Auto-Sync)
// ============================================================================

data class QueuedUploadItem(
    val id: String = "q_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val mode: String, // "REEL", "POST", "STORY"
    val mediaUrl: String,
    val caption: String,
    val location: String = "Mumbai, India",
    val audioTitle: String = "",
    val filterPreset: String = "Original",
    val districtOrTehsil: String = "Satna / Panna",
    val isCloseFriendsStory: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val retryCount: Int = 0,
    val status: String = "QUEUED" // "QUEUED", "SYNCING", "FAILED"
)

object VibeoBackgroundUploadQueue {
    private const val PREFS_QUEUE = "vibeo_bg_upload_queue_v1"
    private const val KEY_QUEUE_JSON = "queued_uploads_json"

    private val _queuedItemsFlow = MutableStateFlow<List<QueuedUploadItem>>(emptyList())
    val queuedItemsFlow: StateFlow<List<QueuedUploadItem>> = _queuedItemsFlow.asStateFlow()

    private val _isNetworkOnlineFlow = MutableStateFlow(true)
    val isNetworkOnlineFlow: StateFlow<Boolean> = _isNetworkOnlineFlow.asStateFlow()

    private var networkCallbackRegistered = false

    @Synchronized
    fun init(context: Context, onAutoFlushTriggered: (() -> Unit)? = null) {
        val appCtx = context.applicationContext
        _queuedItemsFlow.value = loadFromPrefs(appCtx)
        _isNetworkOnlineFlow.value = checkIsNetworkAvailable(appCtx)

        if (!networkCallbackRegistered) {
            val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (cm != null) {
                try {
                    val req = NetworkRequest.Builder()
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        .build()
                    cm.registerNetworkCallback(
                        req,
                        object : ConnectivityManager.NetworkCallback() {
                            override fun onAvailable(network: Network) {
                                _isNetworkOnlineFlow.value = true
                                if (_queuedItemsFlow.value.any { it.status == "QUEUED" || it.status == "FAILED" }) {
                                    onAutoFlushTriggered?.invoke()
                                }
                            }

                            override fun onLost(network: Network) {
                                _isNetworkOnlineFlow.value = checkIsNetworkAvailable(appCtx)
                            }
                        }
                    )
                    networkCallbackRegistered = true
                } catch (_: Exception) {
                    // Ignore security/registration error on restricted test environments
                }
            }
        }
    }

    fun checkIsNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        return try {
            val activeNet = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(activeNet) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    @Synchronized
    fun enqueueUpload(context: Context, item: QueuedUploadItem): List<QueuedUploadItem> {
        val current = loadFromPrefs(context).toMutableList()
        current.removeAll { it.id == item.id }
        current.add(0, item)
        saveToPrefs(context, current)
        _queuedItemsFlow.value = current
        return current
    }

    @Synchronized
    fun updateItemStatus(
        context: Context,
        id: String,
        newStatus: String,
        incrementRetry: Boolean = false
    ): List<QueuedUploadItem> {
        val updated = loadFromPrefs(context).map { existing ->
            if (existing.id == id) {
                existing.copy(
                    status = newStatus,
                    retryCount = if (incrementRetry) existing.retryCount + 1 else existing.retryCount
                )
            } else {
                existing
            }
        }
        saveToPrefs(context, updated)
        _queuedItemsFlow.value = updated
        return updated
    }

    @Synchronized
    fun removeQueuedUpload(context: Context, id: String): List<QueuedUploadItem> {
        val filtered = loadFromPrefs(context).filterNot { it.id == id }
        saveToPrefs(context, filtered)
        _queuedItemsFlow.value = filtered
        return filtered
    }

    @Synchronized
    fun clearAllForTesting(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_QUEUE, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_QUEUE_JSON)
            .apply()
        _queuedItemsFlow.value = emptyList()
    }

    private fun loadFromPrefs(context: Context): List<QueuedUploadItem> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_QUEUE, Context.MODE_PRIVATE)
            .getString(KEY_QUEUE_JSON, "")
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val mediaUrl = obj.optString("mediaUrl").trim()
                    if (id.isNotBlank() && mediaUrl.isNotBlank()) {
                        add(
                            QueuedUploadItem(
                                id = id,
                                mode = obj.optString("mode", "REEL"),
                                mediaUrl = mediaUrl,
                                caption = obj.optString("caption", ""),
                                location = obj.optString("location", "Mumbai, India"),
                                audioTitle = obj.optString("audioTitle", ""),
                                filterPreset = obj.optString("filterPreset", "Original"),
                                districtOrTehsil = obj.optString("districtOrTehsil", "Satna / Panna"),
                                isCloseFriendsStory = obj.optBoolean("isCloseFriendsStory", false),
                                createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                                retryCount = obj.optInt("retryCount", 0),
                                status = obj.optString("status", "QUEUED")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveToPrefs(context: Context, items: List<QueuedUploadItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("mode", item.mode)
                    put("mediaUrl", item.mediaUrl)
                    put("caption", item.caption)
                    put("location", item.location)
                    put("audioTitle", item.audioTitle)
                    put("filterPreset", item.filterPreset)
                    put("districtOrTehsil", item.districtOrTehsil)
                    put("isCloseFriendsStory", item.isCloseFriendsStory)
                    put("createdAtMs", item.createdAtMs)
                    put("retryCount", item.retryCount)
                    put("status", item.status)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_QUEUE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUEUE_JSON, arr.toString())
            .apply()
    }
}

@Composable
fun VibeoBackgroundUploadQueueBanner(
    queuedItems: List<QueuedUploadItem>,
    isNetworkOnline: Boolean,
    onRetrySyncAll: () -> Unit,
    onRemoveQueuedItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (queuedItems.isEmpty()) return
    val glass = LocalLiquidGlass.current
    val first = queuedItems.first()
    val isSyncing = queuedItems.any { it.status == "SYNCING" }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.25f)
            .border(
                width = 1.dp,
                color = if (isSyncing) VerifiedBlue else VibeoOrange.copy(alpha = 0.75f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(12.dp)
            .testTag("background_upload_queue_banner"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AsyncImage(
                model = InstagramImageProcessor.getThumbnailModelForMedia(first.mediaUrl),
                contentDescription = "Queued upload preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, glass.borderColor, RoundedCornerShape(10.dp))
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSyncing) {
                        "🔄 Auto-Syncing ${queuedItems.size} Queued ${first.mode}(s)…"
                    } else if (!isNetworkOnline) {
                        "📥 ${queuedItems.size} ${first.mode}(s) Saved in Offline Queue"
                    } else {
                        "⚡ ${queuedItems.size} Queued Upload(s) Ready to Sync"
                    },
                    color = glass.primaryTextColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = first.caption.ifBlank { "Auto-publishes when network is ready • Retry #${first.retryCount}" },
                    color = glass.secondaryTextColor,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(VerifiedBlue)
                    .clickable { onRetrySyncAll() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("background_queue_sync_now_btn")
            ) {
                Text(
                    text = if (isSyncing) "Syncing…" else "🔄 Sync Now",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(glass.surfaceColor)
                    .clickable { onRemoveQueuedItem(first.id) }
                    .testTag("background_queue_remove_btn"),
                contentAlignment = Alignment.Center
            ) {
                Text("✕", color = glass.secondaryTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================================
// 6. EXTERNAL SHARE TARGET IMPORT DIALOG (ACTION_SEND / ACTION_SEND_MULTIPLE)
// ============================================================================

@Composable
fun VibeoExternalShareImportDialog(
    externalShare: VibeoDeepLink.ExternalShare,
    onImportToStudio: (mode: String, mediaUrisCsv: String, caption: String) -> Unit,
    onShareToDirectMessage: (mediaUrisCsv: String, text: String) -> Unit,
    onQueueOfflineUpload: (mode: String, mediaUrisCsv: String, caption: String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val hasMedia = externalShare.mediaUrisCsv.isNotBlank()
    val isVideo = externalShare.mimeType.startsWith("video/") ||
        InstagramImageProcessor.isVideoMediaUrl(externalShare.mediaUrisCsv)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.28f)
                .border(1.dp, VerifiedBlue.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                .padding(20.dp)
                .testTag("external_share_import_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(VerifiedBlue.copy(alpha = 0.18f))
                        .border(1.dp, VerifiedBlue, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("📥", fontSize = 18.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shared to Vibeo Max",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.primaryTextColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Choose where to publish or send this shared content",
                        color = glass.secondaryTextColor,
                        fontSize = 11.5.sp
                    )
                }
            }

            if (hasMedia) {
                AsyncImage(
                    model = InstagramImageProcessor.getThumbnailModelForMedia(externalShare.mediaUrisCsv),
                    contentDescription = "External shared media preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, glass.borderColor, RoundedCornerShape(14.dp))
                )
            }

            if (externalShare.sharedText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(glass.surfaceColor.copy(alpha = 0.6f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = externalShare.sharedText,
                        color = glass.primaryTextColor,
                        fontSize = 12.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = {
                    onImportToStudio(
                        "REEL",
                        externalShare.mediaUrisCsv,
                        externalShare.sharedText
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("external_share_to_reel_btn")
            ) {
                Text(
                    text = if (isVideo) "🎬 Open in Reel Studio (9:16)" else "🎬 Create Music Reel from Share",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        onImportToStudio(
                            "POST",
                            externalShare.mediaUrisCsv,
                            externalShare.sharedText
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.surfaceColor),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("external_share_to_post_btn")
                ) {
                    Text("📸 Feed Post", color = glass.primaryTextColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onImportToStudio(
                            "STORY",
                            externalShare.mediaUrisCsv,
                            externalShare.sharedText
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.surfaceColor),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("external_share_to_story_btn")
                ) {
                    Text("⭕ 24h Story", color = glass.primaryTextColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        onShareToDirectMessage(
                            externalShare.mediaUrisCsv,
                            externalShare.sharedText
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CloseFriendsGreen.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("external_share_to_dm_btn")
                ) {
                    Text("💬 Send in DM", color = CloseFriendsGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onQueueOfflineUpload(
                            if (isVideo) "REEL" else "POST",
                            externalShare.mediaUrisCsv,
                            externalShare.sharedText
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VibeoOrange.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("external_share_queue_btn")
                ) {
                    Text("📥 Queue Sync", color = VibeoOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Dismiss", color = glass.secondaryTextColor)
            }
        }
    }
}
