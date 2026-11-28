package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.notifications.VibeoDeepLink
import com.example.notifications.VibeoNotificationManager
import com.example.ui.components.QueuedUploadItem
import com.example.ui.components.VibeoAppShortcutsManager
import com.example.ui.components.VibeoBackgroundUploadQueue
import com.example.ui.components.VibeoBiometricAuthHelper
import com.example.ui.components.VibeoPipController
import com.example.ui.components.VibeoVideoDiskCacheEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VibeoOsPlatformEngineTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        VibeoVideoDiskCacheEngine.clearCache(context)
        VibeoBackgroundUploadQueue.clearAllForTesting(context)
        VibeoPipController.exitInAppPipFallback()
    }

    @Test
    fun `Picture in Picture controller persists auto-PiP and toggles PiP mode`() {
        VibeoPipController.init(context)
        assertTrue(VibeoPipController.autoPipEnabledFlow.value)

        VibeoPipController.setAutoPipEnabled(context, false)
        assertFalse(VibeoPipController.autoPipEnabledFlow.value)

        val entered = VibeoPipController.enterPipMode(context, 9, 16)
        assertTrue(entered)
        assertTrue(VibeoPipController.isInPipModeFlow.value)

        VibeoPipController.onSystemPipModeChanged(false)
        assertFalse(VibeoPipController.isInPipModeFlow.value)
    }

    @Test
    fun `External Share Target ACTION_SEND and ACTION_SEND_MULTIPLE parse into ExternalShare deep link`() {
        val singleVideoUri = Uri.parse("content://media/external/video/media/901")
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, singleVideoUri)
            putExtra(Intent.EXTRA_TEXT, "Check out this crazy Bharat drift reel! #VibeoMax")
        }

        val parsedSingle = VibeoNotificationManager.parseDeepLink(sendIntent)
        assertTrue(parsedSingle is VibeoDeepLink.ExternalShare)
        val shareSingle = parsedSingle as VibeoDeepLink.ExternalShare
        assertEquals("content://media/external/video/media/901", shareSingle.mediaUrisCsv)
        assertEquals("Check out this crazy Bharat drift reel! #VibeoMax", shareSingle.sharedText)
        assertEquals("video/mp4", shareSingle.mimeType)

        val multiUris = arrayListOf(
            Uri.parse("content://media/external/images/media/101"),
            Uri.parse("content://media/external/images/media/102")
        )
        val multiIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, multiUris)
            putExtra(Intent.EXTRA_TEXT, "Carousel dump")
        }

        val parsedMulti = VibeoNotificationManager.parseDeepLink(multiIntent)
        assertTrue(parsedMulti is VibeoDeepLink.ExternalShare)
        val shareMulti = parsedMulti as VibeoDeepLink.ExternalShare
        assertEquals(
            "content://media/external/images/media/101|content://media/external/images/media/102",
            shareMulti.mediaUrisCsv
        )
        assertEquals("Carousel dump", shareMulti.sharedText)
    }

    @Test
    fun `Android Home Screen App Shortcuts register dynamically and parse shortcut intents`() {
        val count = VibeoAppShortcutsManager.registerDynamicShortcuts(context)
        assertEquals(3, count)

        val reelShortcutIntent = Intent(VibeoAppShortcutsManager.ACTION_RECORD_REEL)
        val dmShortcutIntent = Intent(VibeoAppShortcutsManager.ACTION_OPEN_DMS)
        val trendingShortcutIntent = Intent(VibeoAppShortcutsManager.ACTION_TRENDING_BHARAT)

        assertEquals(
            VibeoDeepLink.AppShortcut("RECORD_REEL"),
            VibeoNotificationManager.parseDeepLink(reelShortcutIntent)
        )
        assertEquals(
            VibeoDeepLink.AppShortcut("DMS"),
            VibeoNotificationManager.parseDeepLink(dmShortcutIntent)
        )
        assertEquals(
            VibeoDeepLink.AppShortcut("TRENDING"),
            VibeoNotificationManager.parseDeepLink(trendingShortcutIntent)
        )
    }

    @Test
    fun `Biometric and Keyguard security helper persists vault and wallet lock states`() {
        VibeoBiometricAuthHelper.setBiometricVaultEnabled(context, true)
        assertTrue(VibeoBiometricAuthHelper.isBiometricVaultEnabled(context))

        VibeoBiometricAuthHelper.setBiometricVaultEnabled(context, false)
        assertFalse(VibeoBiometricAuthHelper.isBiometricVaultEnabled(context))

        VibeoBiometricAuthHelper.setWalletBiometricGuardEnabled(context, true)
        assertTrue(VibeoBiometricAuthHelper.isWalletBiometricGuardEnabled(context))
    }

    @Test
    fun `150MB LRU Video Disk Cache stores MP4 bytes, tracks cache hits, and evicts oldest files over budget`() {
        val url1 = "https://cdn.vibeomax.app/reels/clip_one.mp4"
        val url2 = "https://cdn.vibeomax.app/reels/clip_two.mp4"
        val url3 = "https://cdn.vibeomax.app/reels/clip_three.mp4"

        val payload1 = ByteArray(2048) { 0x11 }
        val payload2 = ByteArray(2048) { 0x22 }
        val payload3 = ByteArray(2048) { 0x33 }

        val file1 = VibeoVideoDiskCacheEngine.putVideoBytesInCache(context, url1, payload1, maxBudgetBytes = 5000L)
        assertNotNull(file1)
        file1!!.setLastModified(1_000L)

        val file2 = VibeoVideoDiskCacheEngine.putVideoBytesInCache(context, url2, payload2, maxBudgetBytes = 5000L)
        assertNotNull(file2)
        file2!!.setLastModified(2_000L)

        // Adding a 3rd 2048-byte file with a 5000-byte budget must evict url1 (the oldest LRU entry)
        val file3 = VibeoVideoDiskCacheEngine.putVideoBytesInCache(context, url3, payload3, maxBudgetBytes = 5000L)
        assertNotNull(file3)

        assertNull(VibeoVideoDiskCacheEngine.getCachedVideoFileOrNull(context, url1))
        assertNotNull(VibeoVideoDiskCacheEngine.getCachedVideoFileOrNull(context, url2))
        assertNotNull(VibeoVideoDiskCacheEngine.getCachedVideoFileOrNull(context, url3))

        val stats = VibeoVideoDiskCacheEngine.cacheStatsFlow.value
        assertEquals(2, stats.cachedFileCount)
        assertTrue(stats.cacheHitsCount >= 2L)
    }

    @Test
    fun `Resilient Background Upload Queue enqueues, updates retry status, and removes items cleanly`() {
        VibeoBackgroundUploadQueue.init(context)
        val item1 = QueuedUploadItem(
            id = "q_test_1",
            mode = "REEL",
            mediaUrl = "https://cdn.vibeomax.app/reels/offline_1.mp4",
            caption = "Offline Reel #1"
        )
        val item2 = QueuedUploadItem(
            id = "q_test_2",
            mode = "POST",
            mediaUrl = "https://cdn.vibeomax.app/posts/offline_2.jpg",
            caption = "Offline Post #2"
        )

        VibeoBackgroundUploadQueue.enqueueUpload(context, item1)
        VibeoBackgroundUploadQueue.enqueueUpload(context, item2)
        assertEquals(2, VibeoBackgroundUploadQueue.queuedItemsFlow.value.size)

        VibeoBackgroundUploadQueue.updateItemStatus(
            context = context,
            id = "q_test_1",
            newStatus = "SYNCING",
            incrementRetry = true
        )
        val updated1 = VibeoBackgroundUploadQueue.queuedItemsFlow.value.first { it.id == "q_test_1" }
        assertEquals("SYNCING", updated1.status)
        assertEquals(1, updated1.retryCount)

        VibeoBackgroundUploadQueue.removeQueuedUpload(context, "q_test_1")
        assertEquals(1, VibeoBackgroundUploadQueue.queuedItemsFlow.value.size)
        assertEquals("q_test_2", VibeoBackgroundUploadQueue.queuedItemsFlow.value.first().id)
    }
}
