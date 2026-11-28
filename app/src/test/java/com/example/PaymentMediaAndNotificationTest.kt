package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.StoryItem
import com.example.data.model.UserProfile
import com.example.data.repository.MediaRepository
import com.example.data.repository.PaymentRepository
import com.example.notifications.VibeoDeepLink
import com.example.notifications.VibeoNotificationManager
import com.example.security.PinSecurityHelper
import com.example.security.SecurityHelpers
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PaymentMediaAndNotificationTest {

    @Test
    fun `UPI VPA and UTR validation enforce strict payment formats`() {
        assertTrue(PaymentRepository.isValidUpiId("creator.name@okaxis"))
        assertTrue(PaymentRepository.isValidUpiId("merchant_123@ybl"))
        assertFalse(PaymentRepository.isValidUpiId(""))
        assertFalse(PaymentRepository.isValidUpiId("invalid-no-at-sign"))
        assertFalse(PaymentRepository.isValidUpiId("@bank"))
        assertFalse(PaymentRepository.isValidUpiId("name@"))

        assertTrue(PaymentRepository.isValidUtrOrRef("412345678901"))
        assertTrue(PaymentRepository.isValidUtrOrRef("UTR202611190001"))
        assertFalse(PaymentRepository.isValidUtrOrRef("12345"))
        assertFalse(PaymentRepository.isValidUtrOrRef("bad space utr!"))
    }

    @Test
    fun `idempotent payment transaction ID is deterministic and collision-resistant`() {
        val tx1 = PaymentRepository.buildIdempotentTransactionId(
            payerUid = "uid_alice_123",
            purpose = "CREATOR_TIP",
            amountInr = 50,
            utrNumber = "412345678901",
            recipientUid = "uid_bob_999"
        )
        val tx2 = PaymentRepository.buildIdempotentTransactionId(
            payerUid = "uid_alice_123",
            purpose = "CREATOR_TIP",
            amountInr = 50,
            utrNumber = "412345678901",
            recipientUid = "uid_bob_999"
        )
        val txDifferentRef = PaymentRepository.buildIdempotentTransactionId(
            payerUid = "uid_alice_123",
            purpose = "CREATOR_TIP",
            amountInr = 50,
            utrNumber = "412345678902",
            recipientUid = "uid_bob_999"
        )
        assertEquals(tx1, tx2)
        assertNotEquals(tx1, txDifferentRef)
        assertTrue(tx1.startsWith("tx_"))
    }

    @Test
    fun `media MIME normalization and SHA-256 hashing match storage rules`() {
        assertEquals("image/jpeg", MediaRepository.normalizeMimeForStorageRules("image/jpg"))
        assertEquals("audio/mp4", MediaRepository.normalizeMimeForStorageRules("audio/m4a"))
        assertTrue("image/jpeg" in MediaRepository.ALLOWED_IMAGE_MIMES)
        assertTrue("video/mp4" in MediaRepository.ALLOWED_VIDEO_MIMES)
        assertFalse("application/x-dex" in MediaRepository.ALLOWED_IMAGE_MIMES)

        val digest1 = MediaRepository.sha256Hex("vibeo-max".toByteArray())
        val digest2 = MediaRepository.sha256Hex("vibeo-max".toByteArray())
        assertEquals(64, digest1.length)
        assertEquals(digest1, digest2)
    }

    @Test
    fun `story expiration honors 24h TTL and exempts highlights`() {
        val now = System.currentTimeMillis()
        val expiredRegular = StoryItem(
            id = "s1",
            isHighlight = false,
            expiresAt = Timestamp(Date(now - 60_000L))
        )
        val activeRegular = StoryItem(
            id = "s2",
            isHighlight = false,
            expiresAt = Timestamp(Date(now + 3_600_000L))
        )
        val oldHighlight = StoryItem(
            id = "s3",
            isHighlight = true,
            expiresAt = Timestamp(Date(now - 10 * StoryItem.STORY_LIFETIME_MS))
        )
        assertTrue(expiredRegular.isExpired(now))
        assertFalse(activeRegular.isExpired(now))
        assertFalse(oldHighlight.isExpired(now))
    }

    @Test
    fun `directory projection maps strip PII and server-owned entitlements`() {
        val profile = UserProfile(
            userId = "uid_1",
            username = "alice",
            fullName = "Alice Creator",
            isVerified = true,
            premiumTier = "PREMIUM_MAX",
            verifiedUtrNumber = "SECRET_UTR_123456",
            appLockPin = "9999",
            closeFriendsIds = "bob,charlie",
            followersCount = 99999L
        )
        val createMap = profile.toDirectoryCreateMap()
        assertEquals(false, createMap["isVerified"])
        assertEquals("FREE", createMap["premiumTier"])
        assertEquals(0L, createMap["followersCount"])
        assertFalse(createMap.containsKey("verifiedUtrNumber"))
        assertFalse(createMap.containsKey("appLockPin"))
        assertFalse(createMap.containsKey("closeFriendsIds"))

        val updateMap = profile.toDirectoryUpdateMap()
        assertFalse(updateMap.containsKey("isVerified"))
        assertFalse(updateMap.containsKey("premiumTier"))
        assertFalse(updateMap.containsKey("verifiedUtrNumber"))
        assertFalse(updateMap.containsKey("appLockPin"))
        assertFalse(updateMap.containsKey("userId"))
    }

    @Test
    fun `notification preview redaction and deep link intent round-trip safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val redactedDm = VibeoNotificationManager.formatPrivacySafeBody(
            channelId = VibeoNotificationManager.CHANNEL_MESSAGES,
            rawBody = "My secret OTP is 987654",
            showPreviews = false
        )
        assertFalse(redactedDm.contains("987654"))
        assertEquals("You have a new direct message", redactedDm)

        val visibleDm = VibeoNotificationManager.formatPrivacySafeBody(
            channelId = VibeoNotificationManager.CHANNEL_MESSAGES,
            rawBody = "Hey! Ready for the call?",
            showPreviews = true
        )
        assertEquals("Hey! Ready for the call?", visibleDm)

        val chatIntent = VibeoNotificationManager.buildDeepLinkIntent(
            context,
            VibeoDeepLink.Chat(threadId = "uidA_uidB", peerUsername = "bob")
        )
        val parsedChat = VibeoNotificationManager.parseDeepLink(chatIntent)
        assertEquals(VibeoDeepLink.Chat("uidA_uidB", "bob"), parsedChat)

        val profileIntent = VibeoNotificationManager.buildDeepLinkIntent(
            context,
            VibeoDeepLink.Profile(username = "alice")
        )
        assertEquals(VibeoDeepLink.Profile("alice"), VibeoNotificationManager.parseDeepLink(profileIntent))
    }

    @Test
    fun `PIN security helper rejects blank hash and enforces brute-force lockout`() {
        val account = "test_lockout_${System.nanoTime()}"
        val hash = PinSecurityHelper.hashPin("4829")
        assertTrue(hash.startsWith("v5$"))
        assertFalse(PinSecurityHelper.verifyPin(account, "4829", null))
        assertFalse(PinSecurityHelper.verifyPin(account, "4829", ""))
        assertTrue(PinSecurityHelper.verifyPin(account, "4829", hash))

        val now = 1_000_000L
        repeat(5) {
            assertFalse(PinSecurityHelper.verifyPin(account, "0000", hash, nowMs = now))
        }
        assertTrue(PinSecurityHelper.isLockedOut(account, nowMs = now + 1000L))
        // Even the right PIN is blocked during lockout cooldown
        assertFalse(PinSecurityHelper.verifyPin(account, "4829", hash, nowMs = now + 1000L))
        // After cooldown expires, valid PIN succeeds again
        assertTrue(PinSecurityHelper.verifyPin(account, "4829", hash, nowMs = now + 35_000L))

        assertEquals("safe_id-123", SecurityHelpers.sanitizeId(" safe_id-123/../../\$ "))
    }

    @Test
    fun `payment backend configuration check detects empty cleartext HTTP vs valid HTTPS URLs`() {
        assertFalse(PaymentRepository.isPaymentBackendConfigured(""))
        assertFalse(PaymentRepository.isPaymentBackendConfigured("   "))
        assertFalse(PaymentRepository.isPaymentBackendConfigured("http://payments.vibeomax.example/verify"))
        assertFalse(PaymentRepository.isPaymentBackendConfigured("https://"))
        assertTrue(PaymentRepository.isPaymentBackendConfigured("https://payments.vibeomax.example/verify"))
    }

    @Test
    fun `payment backend response validator enforces strict field parity and rejects forged payloads`() {
        val valid = """{"verified":true,"status":"VERIFIED","txId":"tx_abc123","amountInr":99,"currency":"INR","purpose":"VERIFIED_BADGE","payeeUpiId":"merchant@okaxis"}"""
        assertTrue(
            PaymentRepository.validateBackendVerificationResponse(
                bodyStr = valid,
                expectedTxId = "tx_abc123",
                expectedAmountInr = 99,
                expectedPurpose = "VERIFIED_BADGE",
                expectedPayeeUpiId = "merchant@okaxis"
            )
        )
        // Reject unverified / pending / mismatched txId / amount / currency / purpose / payee / malformed JSON
        assertFalse(PaymentRepository.validateBackendVerificationResponse("""{"verified":false,"status":"VERIFIED","txId":"tx_abc123","amountInr":99}""", "tx_abc123", 99, "VERIFIED_BADGE"))
        assertFalse(PaymentRepository.validateBackendVerificationResponse("""{"verified":true,"status":"PENDING","txId":"tx_abc123","amountInr":99}""", "tx_abc123", 99, "VERIFIED_BADGE"))
        assertFalse(PaymentRepository.validateBackendVerificationResponse("""{"verified":true,"status":"VERIFIED","txId":"tx_OTHER","amountInr":99}""", "tx_abc123", 99, "VERIFIED_BADGE"))
        assertFalse(PaymentRepository.validateBackendVerificationResponse("""{"verified":true,"status":"VERIFIED","txId":"tx_abc123","amountInr":1}""", "tx_abc123", 99, "VERIFIED_BADGE"))
        assertFalse(PaymentRepository.validateBackendVerificationResponse("""{"verified":true,"status":"VERIFIED","txId":"tx_abc123","amountInr":99,"currency":"USD"}""", "tx_abc123", 99, "VERIFIED_BADGE"))
        assertFalse(PaymentRepository.validateBackendVerificationResponse("""{"verified":true,"status":"VERIFIED","txId":"tx_abc123","amountInr":99,"purpose":"CREATOR_TIP"}""", "tx_abc123", 99, "VERIFIED_BADGE"))
        assertFalse(PaymentRepository.validateBackendVerificationResponse("""{"verified":true,"status":"VERIFIED","txId":"tx_abc123","amountInr":99,"payeeUpiId":"attacker@upi"}""", "tx_abc123", 99, "VERIFIED_BADGE", "merchant@okaxis"))
        assertFalse(PaymentRepository.validateBackendVerificationResponse("not-json", "tx_abc123", 99, "VERIFIED_BADGE"))
        assertFalse(PaymentRepository.validateBackendVerificationResponse("", "tx_abc123", 99, "VERIFIED_BADGE"))
    }

    @Test
    fun `story and post storage visibility metadata resolves strictly for public private and close friends`() {
        assertEquals("PUBLIC", MediaRepository.resolvePostVisibility(isPrivateAuthor = false))
        assertEquals("PRIVATE", MediaRepository.resolvePostVisibility(isPrivateAuthor = true))
        assertEquals("PUBLIC", MediaRepository.resolveStoryVisibility(isCloseFriends = false, isPrivateAccount = false))
        assertEquals("PRIVATE", MediaRepository.resolveStoryVisibility(isCloseFriends = false, isPrivateAccount = true))
        assertEquals("CLOSE_FRIENDS", MediaRepository.resolveStoryVisibility(isCloseFriends = true, isPrivateAccount = false))
        assertEquals("CLOSE_FRIENDS", MediaRepository.resolveStoryVisibility(isCloseFriends = true, isPrivateAccount = true))
    }

    @Test
    fun `media magic-byte validator accepts valid headers and rejects spoofed or executable payloads`() {
        val jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01)
        val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D)
        val webpBytes = "RIFF\u0024\u0000\u0000\u0000WEBPVP8 ".toByteArray(Charsets.ISO_8859_1)
        val mp4Bytes = byteArrayOf(0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, 0x69, 0x73, 0x6F, 0x6D)
        val mp3Bytes = byteArrayOf(0x49, 0x44, 0x33, 0x03, 0x00, 0x00, 0x00, 0x00, 0x00, 0x21, 0x00, 0x00)
        val wavBytes = "RIFF\u0024\u0000\u0000\u0000WAVEfmt ".toByteArray(Charsets.ISO_8859_1)
        val oggBytes = "OggS\u0000\u0002\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray(Charsets.ISO_8859_1)

        assertTrue(MediaRepository.validateMagicBytes(jpegBytes, "image/jpeg").isSuccess)
        assertTrue(MediaRepository.validateMagicBytes(pngBytes, "image/png").isSuccess)
        assertTrue(MediaRepository.validateMagicBytes(webpBytes, "image/webp").isSuccess)
        assertTrue(MediaRepository.validateMagicBytes(mp4Bytes, "video/mp4").isSuccess)
        assertTrue(MediaRepository.validateMagicBytes(mp3Bytes, "audio/mpeg").isSuccess)
        assertTrue(MediaRepository.validateMagicBytes(wavBytes, "audio/wav").isSuccess)
        assertTrue(MediaRepository.validateMagicBytes(oggBytes, "audio/ogg").isSuccess)

        // Spoofed SVG / HTML / XML / ELF / PE / ZIP-APK masquerading as JPEG or MP4 must fail
        val svgSpoof = "<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>".toByteArray()
        val htmlSpoof = "<!DOCTYPE html><html><body>xss</body></html>".toByteArray()
        val elfSpoof = byteArrayOf(0x7F, 0x45, 0x4C, 0x46, 0x02, 0x01, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00)
        val peSpoof = byteArrayOf(0x4D, 0x5A, 0x90.toByte(), 0x00, 0x03, 0x00, 0x00, 0x00, 0x04, 0x00, 0x00, 0x00)
        val apkZipSpoof = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00, 0x08, 0x00, 0x00, 0x00)

        assertTrue(MediaRepository.validateMagicBytes(svgSpoof, "image/jpeg").isFailure)
        assertTrue(MediaRepository.validateMagicBytes(htmlSpoof, "image/png").isFailure)
        assertTrue(MediaRepository.validateMagicBytes(elfSpoof, "video/mp4").isFailure)
        assertTrue(MediaRepository.validateMagicBytes(peSpoof, "audio/mpeg").isFailure)
        assertTrue(MediaRepository.validateMagicBytes(apkZipSpoof, "image/jpeg").isFailure)
        // Cross-format mismatch and truncated payloads must fail
        assertTrue(MediaRepository.validateMagicBytes(pngBytes, "image/jpeg").isFailure)
        assertTrue(MediaRepository.validateMagicBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte()), "image/jpeg").isFailure)
        assertTrue(MediaRepository.validateMagicBytes(ByteArray(0), "image/jpeg").isFailure)
    }

    @Test
    fun `storage retry classifier stops retries on permanent validation or auth errors`() {
        assertFalse(MediaRepository.isRetryableStorageError(IllegalArgumentException("bad mime")))
        assertFalse(MediaRepository.isRetryableStorageError(SecurityException("denied")))
        assertTrue(MediaRepository.isRetryableStorageError(java.io.IOException("transient timeout")))
    }

    @Test
    fun `notification deduplication suppresses duplicate keys within TTL window and resets after expiry`() {
        VibeoNotificationManager.clearDeduplicationCacheForTesting()
        assertFalse(VibeoNotificationManager.isDuplicateNotification("msg_101", nowMs = 10_000L))
        assertTrue(VibeoNotificationManager.isDuplicateNotification("msg_101", nowMs = 15_000L))
        assertFalse(VibeoNotificationManager.isDuplicateNotification("msg_102", nowMs = 15_000L))
        // After 60s TTL window elapses, same key is accepted again
        assertFalse(VibeoNotificationManager.isDuplicateNotification("msg_101", nowMs = 75_000L))
        VibeoNotificationManager.clearDeduplicationCacheForTesting()
    }

    @Test
    fun `remote notification payload handler safely ignores malformed payloads without throwing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(VibeoNotificationManager.handleRemoteNotificationPayload(context, emptyMap()))
        assertFalse(VibeoNotificationManager.handleRemoteNotificationPayload(context, mapOf("type" to "CHAT")))
        assertFalse(
            VibeoNotificationManager.handleRemoteNotificationPayload(
                context,
                mapOf("type" to "CHAT", "title" to "Alice", "body" to "Hi") // missing id & username
            )
        )
        assertFalse(
            VibeoNotificationManager.handleRemoteNotificationPayload(
                context,
                mapOf("type" to "UNKNOWN_TYPE", "title" to "Test", "body" to "Body")
            )
        )
        assertFalse(
            VibeoNotificationManager.handleRemoteNotificationPayload(
                context,
                mapOf("type" to "CALL", "title" to "Alice", "body" to "Calling") // missing call id
            )
        )
    }

    @Test
    fun `shadowban moderationState does not pollute premiumTier or Firestore profile write maps`() {
        val shadowbanned = UserProfile(
            userId = "uid_mod_1",
            username = "mod_test_user",
            premiumTier = "FREE",
            moderationState = "SHADOWBANNED"
        )
        assertTrue(shadowbanned.isShadowbanned)
        assertEquals("FREE", shadowbanned.premiumTier)

        val createMap = shadowbanned.toCreateMap()
        assertEquals("FREE", createMap["premiumTier"])
        assertFalse(createMap.containsKey("moderationState"))

        val updateMap = shadowbanned.toUpdateMap()
        assertFalse(updateMap.containsKey("premiumTier"))
        assertFalse(updateMap.containsKey("moderationState"))

        val dirCreate = shadowbanned.toDirectoryCreateMap()
        assertEquals("FREE", dirCreate["premiumTier"])
        assertFalse(dirCreate.containsKey("moderationState"))
    }
}
