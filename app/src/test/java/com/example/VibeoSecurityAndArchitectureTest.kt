package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.calling.VibeoWebRtcCallManager
import com.example.data.model.ChatMessageItem
import com.example.data.model.CrossAccountDirectoryStore
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.data.remote.FirestoreErrorBus
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.security.PinSecurityHelper
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.LocalSessionManager
import com.example.ui.screens.DirectMessagesScreen
import com.example.ui.screens.UpiCreatorTipSheet
import com.example.ui.screens.UpiVerificationCheckoutSheet
import com.example.ui.theme.VibeoMaxTheme
import com.example.ui.viewmodel.VibeoMaxViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VibeoSecurityAndArchitectureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        com.example.ui.components.RealMusicSynthesizer.stop()
        PinSecurityHelper.resetLockout("test_user")
        PinSecurityHelper.resetLockout("vault_test_user")
    }

    @Test
    fun `pin security helper enforces pbkdf2 hashing, rejects blank stored hash, and enforces lockout`() {
        PinSecurityHelper.resetLockout("test_user")

        // Never allow authentication when no PIN is configured
        assertFalse(PinSecurityHelper.verifyPin("test_user", "1234", null))
        assertFalse(PinSecurityHelper.verifyPin("test_user", "1234", ""))

        val hash = PinSecurityHelper.hashPin("4829")
        assertTrue(hash.startsWith("v5$"))
        assertTrue(PinSecurityHelper.verifyPin("test_user", "4829", hash))
        assertFalse(PinSecurityHelper.verifyPin("test_user", "9999", hash))

        // Verify lockout after 5 consecutive failures
        val startMs = 1_000_000L
        repeat(5) { idx ->
            assertFalse(PinSecurityHelper.verifyPin("test_user", "0001", hash, nowMs = startMs + idx))
        }
        assertTrue(PinSecurityHelper.isLockedOut("test_user", nowMs = startMs + 5_000L))
        // Even correct PIN is rejected while locked out
        assertFalse(PinSecurityHelper.verifyPin("test_user", "4829", hash, nowMs = startMs + 5_000L))
        // Recovers after 30s cooldown
        assertFalse(PinSecurityHelper.isLockedOut("test_user", nowMs = startMs + 35_000L))
        assertTrue(PinSecurityHelper.verifyPin("test_user", "4829", hash, nowMs = startMs + 35_000L))

        // Legacy v4 SHA-256 compatibility check + upgrade detection
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("vibeo_pin_salt_v4:5678".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertTrue(PinSecurityHelper.isLegacyHash(digest))
        assertTrue(PinSecurityHelper.verifyPin("test_user", "5678", digest, nowMs = startMs + 40_000L))
    }

    @Test
    fun `offline preview blocks reserved admin handles and requires valid pin setup`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LocalSessionManager.clearLocalSession(context)
        LocalSessionManager.setAppLockPin(context, "")

        val reservedAdmin = LocalSessionManager.continueOfflinePreview(context, "anuj_singh_yadav", "4829")
        assertTrue(reservedAdmin.isFailure)

        val shortPin = LocalSessionManager.continueOfflinePreview(context, "valid_preview_user", "12")
        assertTrue(shortPin.isFailure)

        val valid = LocalSessionManager.continueOfflinePreview(context, "valid_preview_user", "4829")
        assertTrue(valid.isSuccess)
        assertTrue(LocalSessionManager.isOfflinePreviewFlow.value)
        assertEquals("valid_preview_user", LocalSessionManager.localUsernameFlow.value)

        // Subsequent sign-in with wrong PIN fails
        val wrongPin = LocalSessionManager.continueOfflinePreview(context, "another_user", "9999")
        assertTrue(wrongPin.isFailure)
    }

    @Test
    fun `auth screen offline preview dialog renders and validates pin errors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LocalSessionManager.clearLocalSession(context)
        LocalSessionManager.setAppLockPin(context, "")

        var authSucceeded = false
        composeTestRule.setContent {
            VibeoMaxTheme {
                AuthScreen(onAuthSuccess = { authSucceeded = true })
            }
        }

        composeTestRule.onNodeWithTag("auth_local_id_login_trigger").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("offline_preview_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_preview_username_input").performTextInput("admin")
        composeTestRule.onNodeWithTag("offline_preview_pin_input").performTextInput("4321")
        composeTestRule.onNodeWithTag("offline_preview_submit_button").performClick()

        composeTestRule.waitForIdle()
        assertFalse(authSucceeded)
        composeTestRule.onNodeWithTag("offline_preview_error_text").assertIsDisplayed()
    }

    @Test
    fun `auth screen logo long press immediately signs in founder admin account`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LocalSessionManager.clearLocalSession(context)

        var authSucceeded = false
        composeTestRule.setContent {
            VibeoMaxTheme {
                AuthScreen(onAuthSuccess = { authSucceeded = true })
            }
        }

        composeTestRule.onNodeWithTag("auth_vibeo_logo_header")
            .performTouchInput {
                down(center)
                advanceEventTime(1000L)
                up()
            }

        composeTestRule.waitForIdle()
        assertTrue(authSucceeded)
        assertEquals("anuj_singh_yadav", LocalSessionManager.localUsernameFlow.value)
    }

    @Test
    fun `secret space vault pin rejects empty and 0000 pins and unlocks only with matching pin`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LocalSessionManager.setAppLockPin(context, "")
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val vm = VibeoMaxViewModel(
            appContext = context,
            repository = com.example.data.repository.VibeoMaxRepository(context),
            currentUserId = "offline_vault_test_user"
        )

        assertFalse(vm.hasConfiguredSecretSpacePin())
        assertFalse(vm.unlockSecretSpaceWithPin(""))
        assertFalse(vm.unlockSecretSpaceWithPin("0000"))
        assertFalse(vm.isSecretSpaceUnlocked.value)

        // First-time configuration of strong PIN
        assertTrue(vm.unlockSecretSpaceWithPin("7391"))
        assertTrue(vm.isSecretSpaceUnlocked.value)
        vm.lockSecretSpace()
        assertFalse(vm.isSecretSpaceUnlocked.value)

        // Subsequent unlock rejects wrong PIN and accepts exact PIN
        assertFalse(vm.unlockSecretSpaceWithPin("1111"))
        assertFalse(vm.isSecretSpaceUnlocked.value)
        assertTrue(vm.unlockSecretSpaceWithPin("7391"))
        assertTrue(vm.isSecretSpaceUnlocked.value)
    }

    @Test
    fun `userprofile and post serialization sanitize privilege escalation and secret fields`() {
        val profile = UserProfile(
            userId = "uid_123",
            username = "creator_test",
            isVerified = true,
            premiumTier = "PREMIUM_MAX",
            verifiedUtrNumber = "FAKE_UTR",
            appLockPin = "9876",
            followersCount = 999999L
        )
        val createMap = profile.toCreateMap()
        assertFalse(createMap.containsKey("appLockPin"))
        assertEquals(false, createMap["isVerified"])
        assertEquals("FREE", createMap["premiumTier"])
        assertEquals("", createMap["verifiedUtrNumber"])
        assertEquals(0L, createMap["followersCount"])

        val updateMap = profile.toUpdateMap()
        assertFalse(updateMap.containsKey("appLockPin"))
        assertFalse(updateMap.containsKey("isVerified"))
        assertFalse(updateMap.containsKey("premiumTier"))
        assertFalse(updateMap.containsKey("verifiedUtrNumber"))

        val post = PostItem(
            id = "p_1",
            userId = "uid_123",
            creatorUsername = "creator_test",
            isCreatorVerified = true,
            creatorPremiumTier = "PREMIUM_MAX",
            likesCount = 5000L
        )
        val postMap = post.toCreateMap()
        assertEquals(false, postMap["isCreatorVerified"])
        assertEquals("FREE", postMap["creatorPremiumTier"])
        assertEquals(0L, postMap["likesCount"])
    }

    @Test
    fun `promo coupons reject invalid codes without silent fallback`() {
        val sampleUser = UserProfile(username = "tipper_one", fullName = "Tipper One")
        var lastToast = ""

        composeTestRule.setContent {
            VibeoMaxTheme {
                androidx.compose.foundation.layout.Column {
                    UpiVerificationCheckoutSheet(
                        userProfile = sampleUser,
                        onVerifyUtr = { _, _ -> false },
                        onShowToast = { lastToast = it },
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("coupon_code_input").performScrollTo().performTextInput("NOT_A_VALID_COUPON")
        composeTestRule.onNodeWithTag("apply_coupon_code_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(lastToast.contains("Invalid or expired coupon", ignoreCase = true))
        composeTestRule.onNodeWithTag("launch_upi_app_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("8269206563@fam").assertIsDisplayed()
    }

    @Test
    fun `creator tip sheet discloses pending server verification`() {
        val targetCreator = UserProfile(username = "creator_pro", fullName = "Creator Pro")

        composeTestRule.setContent {
            VibeoMaxTheme {
                UpiCreatorTipSheet(
                    creator = targetCreator,
                    onTipCompleted = { _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("upi_creator_tip_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("0% Platform Cut • Status stays Pending until server verification").assertIsDisplayed()
    }

    @Test
    fun `dm screen renders real typing indicator delivery status and honest transport labels`() {
        val me = UserProfile(userId = "uid_me", username = "me_user", fullName = "Me User")
        val threadId = CrossAccountDirectoryStore.canonicalThreadId("me_user", "peer_user")
        val msgs = listOf(
            ChatMessageItem(
                id = "m_sent_1",
                threadId = threadId,
                senderId = "uid_me",
                senderUsername = "me_user",
                receiverUsername = "peer_user",
                peerUsername = "peer_user",
                text = "Hello bhai!",
                deliveryState = "QUEUED",
                isSeen = false
            ),
            ChatMessageItem(
                id = "m_call_1",
                threadId = threadId,
                senderId = "uid_me",
                senderUsername = "me_user",
                receiverUsername = "peer_user",
                peerUsername = "peer_user",
                text = "📞 Voice Call • 0:30"
            )
        )

        composeTestRule.setContent {
            VibeoMaxTheme {
                DirectMessagesScreen(
                    currentUserId = "uid_me",
                    userProfile = me,
                    notes = emptyList(),
                    messages = msgs,
                    activeThreadId = threadId,
                    onBackFromInbox = {},
                    onOpenThread = {},
                    onOpenNoteComposer = {},
                    onSendMessage = { _, _, _, _, _, _, _, _ -> },
                    onReactMessage = { _, _ -> },
                    onAcceptRequest = {},
                    onStartCall = { _, _, _, _ -> },
                    typingPeersByThread = mapOf(threadId to "peer_user")
                )
            }
        }

        composeTestRule.onNodeWithTag("dm_messages_lazy_column")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("dm_peer_typing_indicator"))
        composeTestRule.onNodeWithTag("dm_peer_typing_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithText("💬 @peer_user is typing...").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dm_messages_lazy_column")
            .performScrollToNode(androidx.compose.ui.test.hasText("⏳ Queued"))
        composeTestRule.onNodeWithText("⏳ Queued").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dm_messages_lazy_column")
            .performScrollToNode(androidx.compose.ui.test.hasText("🔒 Private Call Log • TLS Protected • Tap to call back"))
        composeTestRule.onNodeWithText("🔒 Private Call Log • TLS Protected • Tap to call back").assertIsDisplayed()
        composeTestRule.onNodeWithText("🔒 End-to-End Encrypted • Tap to call back").assertDoesNotExist()
    }

    @Test
    fun `firestore error handler scrubs pii and publishes safe user message without throwing`() {
        val rawEx = FirebaseFirestoreException(
            "PERMISSION_DENIED for user john.doe@example.com uid_secret_123",
            FirebaseFirestoreException.Code.PERMISSION_DENIED
        )
        val msg = handleFirestoreError(
            error = rawEx,
            operationType = OperationType.WRITE,
            path = "shared_messages/msg_uid_secret_123"
        )
        assertFalse(msg.contains("john.doe@example.com"))
        assertFalse(msg.contains("uid_secret_123"))
        assertTrue(msg.contains("shared_messages"))
        assertTrue(msg.contains("Permission denied", ignoreCase = true))
        val logs = org.robolectric.shadows.ShadowLog.getLogsForTag("FirestoreError")
        assertTrue(logs.isNotEmpty())
        val lastLogMsg = logs.last().msg
        assertFalse(lastLogMsg.contains("john.doe@example.com"))
        assertFalse(lastLogMsg.contains("uid_secret_123"))
        assertTrue(lastLogMsg.contains("[REDACTED_EMAIL]"))
        assertTrue(lastLogMsg.contains("[REDACTED_ID]"))
        FirestoreErrorBus.consumeUserError()
    }

    @Test
    fun `webrtc call manager handles applyRemoteAnswer safely without active session`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callManager = VibeoWebRtcCallManager(context)
        callManager.applyRemoteAnswer("v=0\r\ns=-\r\n")
        callManager.release()
    }
}
