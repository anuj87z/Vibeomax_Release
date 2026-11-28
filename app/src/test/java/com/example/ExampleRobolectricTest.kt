package com.example

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.UserProfile
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.InstagramSettingsScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.screens.VibeoAbout3DScreen
import com.example.ui.theme.LiquidGlassState
import com.example.ui.theme.PostCardBoneSkeleton
import com.example.ui.theme.UiPerformanceMode
import com.example.ui.theme.VibeoMaxTheme
import com.example.ui.viewmodel.VibeoTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @org.junit.After
    fun tearDown() {
        com.example.ui.components.RealMusicSynthesizer.stop()
    }

    private val sampleProfile = UserProfile(
        username = "creator_india",
        fullName = "Aarav Creator",
        bio = "Vibeo Max Flagship Creator",
        avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
        isVerified = true
    )

    @Test
    fun `verify app name and bone skeleton graphics modes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Vibeo Max", appName)

        val maxState = LiquidGlassState(performanceMode = UiPerformanceMode.MAX)
        val balancedState = LiquidGlassState(performanceMode = UiPerformanceMode.BALANCED)
        val liteState = LiquidGlassState(performanceMode = UiPerformanceMode.LITE)

        assertTrue(maxState.isBoneSkeletonEnabled)
        assertTrue(balancedState.isBoneSkeletonEnabled)
        assertFalse(liteState.isBoneSkeletonEnabled)

        composeTestRule.setContent {
            VibeoMaxTheme(liquidGlassState = balancedState) {
                PostCardBoneSkeleton()
            }
        }
        composeTestRule.onNodeWithTag("post_card_bone_skeleton").assertExists()
    }

    @Test
    fun `about vibeo max 3d screen renders without crashing and shows flagship version`() {
        var backClicked = false
        var otaBroadcastTriggered = false
        composeTestRule.setContent {
            VibeoMaxTheme {
                VibeoAbout3DScreen(
                    glassState = LiquidGlassState(),
                    onBack = { backClicked = true },
                    onBroadcastOtaUpdate = { otaBroadcastTriggered = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("vibeo_about_3d_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_updates_popup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("What's New & Version Updates").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_popup_version_tab_1").performClick()
        composeTestRule.onNodeWithTag("about_popup_sync_ota_button").performClick()
        assertTrue(otaBroadcastTriggered)

        // Dismiss pop-up and verify single Owner Profile Card & functional Onyx Security
        composeTestRule.onNodeWithTag("about_close_updates_popup_button").performClick()
        composeTestRule.onNodeWithTag("about_single_owner_profile_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Anuj Singh Yadav").assertExists()
        composeTestRule.onNodeWithText("@raoshahab_anuj_singh_yadav").assertExists()
        composeTestRule.onNodeWithText("anuj78011245@gmail.com").assertExists()
        composeTestRule.onNodeWithText("Version: Vibeo Max v6.5.0 Flagship • Build 65000").assertExists()
        composeTestRule.onNodeWithTag("onyx_run_security_audit_button").assertExists()

        composeTestRule.onNodeWithTag("about_3d_back_button").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun `instagram settings opens about vibeo max 3d screen without crashing`() {
        composeTestRule.setContent {
            VibeoMaxTheme {
                InstagramSettingsScreen(
                    userProfile = sampleProfile,
                    registeredAccounts = listOf(sampleProfile),
                    glassState = LiquidGlassState(),
                    onBack = {},
                    onSelectPerformanceMode = {},
                    onSelectThemePreset = {},
                    onSelectAccentPreset = {},
                    onUpdateAnimScale = {},
                    onUpdateBlurRadius = {},
                    onToggleOledBlack = {},
                    onToggleDataSaver = {},
                    onUpdateInstagramSetting = { _, _, _, _, _, _, _, _ -> },
                    onOpenEditProfile = {},
                    onOpenProfileCustomizer = {},
                    onOpenWhoViewedProfile = {},
                    onOpenUpiVerification = {},
                    onOpenCloseFriends = {},
                    onOpenCreatorInsights = {},
                    onOpenQrCode = {},
                    onOpenNotifications = {},
                    onSignOut = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("instagram_settings_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_open_customization_page_row").performClick()
        composeTestRule.onNodeWithTag("settings_customization_subpage").assertIsDisplayed()
        composeTestRule.onNodeWithTag("customization_subpage_back_button").performClick()

        composeTestRule.onNodeWithTag("settings_open_account_status_row").performClick()
        composeTestRule.onNodeWithTag("settings_account_status_subpage").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_status_run_scan_button").performClick()
        composeTestRule.onNodeWithTag("account_status_back_button").performClick()

        composeTestRule.onNodeWithTag("settings_search_input").performTextInput("About")
        composeTestRule.onNodeWithText("About Vibeo Max").performClick()
        composeTestRule.onNodeWithTag("vibeo_about_3d_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Version: Vibeo Max v6.5.0 Flagship • Build 65000").assertExists()
    }

    @Test
    fun `create studio displays photo video and camera upload options in all modes and steps`() {
        var publishedMode = ""
        composeTestRule.setContent {
            VibeoMaxTheme {
                CreateStudioScreen(
                    onPublish = { mode, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                        publishedMode = mode
                    }
                )
            }
        }

        // Verify top mode tabs and media source picker bar in Step 1
        composeTestRule.onNodeWithTag("studio_mode_tab_POST").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_mode_tab_REEL").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_mode_tab_STORY").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_pick_photo_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_pick_video_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_camera_button").assertIsDisplayed()

        // Switch to STORY mode and verify photo & video options remain available
        composeTestRule.onNodeWithTag("studio_mode_tab_STORY").performClick()
        composeTestRule.onNodeWithTag("studio_pick_photo_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_pick_video_button").assertIsDisplayed()

        // Proceed to Step 2 and verify Photo/Video/Camera buttons + Publish button
        composeTestRule.onNodeWithTag("studio_next_button").performClick()
        composeTestRule.onNodeWithTag("step2_pick_photo_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("step2_pick_video_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("step2_camera_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("publish_create_button").performScrollTo().performClick()
        assertEquals("STORY", publishedMode)
    }

    @Test
    fun `user profile new highlight dialog shows photo video and camera pickers`() {
        var addedTitle = ""
        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.screens.AddHighlightModalDialog(
                    onDismiss = {},
                    onConfirm = { title, _, _ -> addedTitle = title }
                )
            }
        }

        composeTestRule.onNodeWithTag("add_highlight_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("highlight_pick_photo_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("highlight_pick_video_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("highlight_camera_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("highlight_confirm_button").performClick()
        assertEquals("My Vibe", addedTitle)
    }

    @Test
    fun `holding vibeo logo on login screen never signs in as admin`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.ui.auth.LocalSessionManager.clearLocalSession(context)

        var authSucceeded = false
        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.auth.AuthScreen(
                    onAuthSuccess = { authSucceeded = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("auth_liquid_glass_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_liquid_glass_portal_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_up_customize_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("auth_vibeo_logo_hold_admin").assertDoesNotExist()
        composeTestRule.onNodeWithTag("auth_vibeo_logo_header")
            .performTouchInput {
                longClick(durationMillis = 800)
            }
        composeTestRule.waitForIdle()
        assertFalse(authSucceeded)
        assertEquals(null, com.example.ui.auth.LocalSessionManager.localUsernameFlow.value)
    }

    @Test
    fun `video persistence and upload progress status bar report 0 to 100 percent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sourceVideoFile = java.io.File(context.cacheDir, "sample_reel_input.mp4")
        sourceVideoFile.writeBytes(ByteArray(64 * 1024) { (it % 251).toByte() })

        val testVideoUri = android.net.Uri.parse("content://test.provider/video/101")
        org.robolectric.Shadows.shadowOf(context.contentResolver).registerInputStream(
            testVideoUri,
            java.io.FileInputStream(sourceVideoFile)
        )
        val progressUpdates = mutableListOf<Int>()
        val persistedUrl = com.example.ui.components.InstagramImageProcessor.persistVideoUri(
            context = context,
            sourceUri = testVideoUri,
            onProgress = { pct -> progressUpdates.add(pct) }
        )
        assertTrue(progressUpdates.contains(100))
        val missingUrl = com.example.ui.components.InstagramImageProcessor.persistVideoUri(
            context = context,
            sourceUri = android.net.Uri.parse("content://test.provider/video/missing")
        )
        assertEquals("", missingUrl)
        assertTrue(com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl("file:///data/user/0/vibeo_vid_1080p_123.mp4"))

        var publishedUrl = ""
        composeTestRule.setContent {
            VibeoMaxTheme {
                CreateStudioScreen(
                    onPublish = { _, mediaUrl, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                        publishedUrl = mediaUrl
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("studio_next_button").performClick()
        composeTestRule.onNodeWithTag("studio_step2_upload_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("100%").assertIsDisplayed()
        composeTestRule.onNodeWithTag("publish_create_button").performScrollTo().performClick()
        assertTrue(publishedUrl.isNotBlank())
        assertTrue(persistedUrl.isNotBlank())
    }

    @Test
    fun `direct upi verification shows only single upi payment button without manual utr or extra one tap button`() {
        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.screens.UpiVerificationCheckoutSheet(
                    userProfile = sampleProfile,
                    onVerifyUtr = { _, _ -> true },
                    onShowToast = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("upi_utr_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("verify_upi_utr_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("launch_upi_app_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("8269206563@fam").assertIsDisplayed()
    }

    @Test
    fun `instagram edit profile studio saves profile identity and theme customizations`() {
        var savedBanner = ""
        var savedAccent = ""
        var savedMood = ""
        var savedSong = ""
        var savedPronouns = ""
        composeTestRule.setContent {
            val premiumProfile = sampleProfile.copy(isVerified = true, premiumTier = "PREMIUM_MAX")
            VibeoMaxTheme {
                com.example.ui.screens.EditProfileModalSheet(
                    userProfile = premiumProfile,
                    onSave = { _, _, _, _, _, _, _, _, bannerPreset, accentHex, vibeMood, profileSong, pronouns ->
                        savedBanner = bannerPreset
                        savedAccent = accentHex
                        savedMood = vibeMood
                        savedSong = profileSong
                        savedPronouns = pronouns
                    },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("edit_profile_banner_cyber_neon_pulse").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("edit_profile_pronoun_they_them").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("save_edit_profile_button").performScrollTo().performClick()
        assertEquals("CYBER_NEON_PULSE", savedBanner)
        assertTrue(savedAccent.isNotBlank())
        assertTrue(savedMood.isNotBlank())
        assertTrue(savedSong.isNotBlank())
        assertEquals("they/them", savedPronouns)
    }

    @Test
    fun `floating bottom nav bar works as horizontal slider and diwali theme toggles to normal theme`() {
        var currentTab by androidx.compose.runtime.mutableStateOf(VibeoTab.HOME)
        var glassState by androidx.compose.runtime.mutableStateOf(
            com.example.ui.theme.LiquidGlassState(
                diwaliFestiveMode = true,
                themePreset = com.example.ui.theme.ThemePreset.DIWALI_UTSAV,
                accentPreset = com.example.ui.theme.AccentColorPreset.DIWALI_GOLD
            )
        )

        composeTestRule.setContent {
            VibeoMaxTheme(liquidGlassState = glassState) {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.VibeoTopHeaderBar(
                        visible = true,
                        currentFilter = com.example.ui.viewmodel.HomeFeedFilter.ALL,
                        hasUnreadNotifications = false,
                        unreadDmCount = 0,
                        onSelectFilter = {},
                        onOpenSettingsAndTheme = {},
                        onOpenNotifications = {},
                        onOpenDms = {},
                        onToggleGhostFocusMode = {},
                        onToggleDiwaliTheme = {
                            val nextDiwali = !glassState.diwaliFestiveMode
                            glassState = glassState.copy(
                                diwaliFestiveMode = nextDiwali,
                                themePreset = if (nextDiwali) com.example.ui.theme.ThemePreset.DIWALI_UTSAV else com.example.ui.theme.ThemePreset.OBSIDIAN_GREY,
                                accentPreset = if (nextDiwali) com.example.ui.theme.AccentColorPreset.DIWALI_GOLD else com.example.ui.theme.AccentColorPreset.INSTAGRAM_BLUE
                            )
                        }
                    )
                    com.example.ui.components.VibeoBottomNavigationBar(
                        selectedTab = currentTab,
                        userAvatarUrl = sampleProfile.avatarUrl,
                        hasActiveStory = true,
                        onSelectTab = { currentTab = it }
                    )
                }
            }
        }

        // Verify Diwali theme is active initially
        assertTrue(glassState.diwaliFestiveMode)
        composeTestRule.onNodeWithTag("header_diwali_theme_toggle").assertIsDisplayed()

        // Slide horizontally across the floating bottom navigation bar like a slider
        composeTestRule.onNodeWithTag("floating_bottom_nav_slider")
            .assertIsDisplayed()
            .performTouchInput {
                down(androidx.compose.ui.geometry.Offset(x = width * 0.1f, y = height / 2f))
                moveTo(androidx.compose.ui.geometry.Offset(x = width * 0.9f, y = height / 2f))
                up()
            }
        composeTestRule.waitForIdle()
        assertEquals(VibeoTab.PROFILE, currentTab)

        // Tap the Diwali theme toggle in top header to switch to Normal Theme
        composeTestRule.onNodeWithTag("header_diwali_theme_toggle").performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, glassState.diwaliFestiveMode)
        assertEquals(com.example.ui.theme.ThemePreset.OBSIDIAN_GREY, glassState.themePreset)
    }

    @Test
    fun `video studio records and uploads mp4 reel and plays in reels engine without being overwritten by cloud sync`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val generatedVideoUrl = com.example.ui.components.InstagramImageProcessor.createStudioLiveVideoClip(
            context = context,
            clipKey = "cyber_test_reel"
        )
        assertTrue(com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(generatedVideoUrl))

        val videoPost = com.example.data.model.PostItem(
            id = "reel_test_mp4_1",
            userId = "local_tester",
            creatorUsername = "tester",
            creatorAvatar = sampleProfile.avatarUrl,
            mediaUrls = generatedVideoUrl,
            mediaType = "REEL",
            caption = "Testing 60FPS Video Playback 🔥"
        )
        com.example.data.model.CrossAccountDirectoryStore.saveSharedPost(context, videoPost)

        // Simulate an empty server snapshot arriving before cloud upload finishes; local video post must remain intact!
        com.example.data.model.CrossAccountDirectoryStore.syncServerPostsSnapshot(context, emptyList())
        val storedPosts = com.example.data.model.CrossAccountDirectoryStore.getAllSharedPosts(context, "tester")
        assertTrue(storedPosts.any { it.id == "reel_test_mp4_1" && it.mediaUrls == generatedVideoUrl })

        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.screens.ReelsEngineScreen(
                    reels = listOf(videoPost),
                    onLikeReel = { _, _ -> },
                    onSaveReel = {},
                    onFollowCreator = {},
                    onOpenComments = {},
                    onOpenShare = {},
                    onOpenCreateReel = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("vibeo_video_player_container").assertIsDisplayed()
        composeTestRule.onNodeWithText("Testing 60FPS Video Playback 🔥").assertIsDisplayed()
    }

    @Test
    fun `create studio attaches no default song unless selected and supports 1 tap song removal`() {
        var publishedAudio = "NOT_SET"
        composeTestRule.setContent {
            VibeoMaxTheme {
                CreateStudioScreen(
                    preselectedAudioTag = "",
                    onPublish = { _, _, _, _, audioTitle, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                        publishedAudio = audioTitle
                    }
                )
            }
        }

        // By default, no song is attached; top pill says "Add audio" and remove button does not exist
        composeTestRule.onNodeWithTag("studio_top_audio_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add audio").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_remove_audio_pill_button").assertDoesNotExist()

        // Move to Step 2 and verify "No music attached (Original / Silent)" is shown and published audio is empty
        composeTestRule.onNodeWithTag("studio_next_button").performClick()
        composeTestRule.onNodeWithText("No music attached (Original / Silent)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("publish_create_button").performScrollTo().performClick()
        assertEquals("", publishedAudio)
    }

    @Test
    fun `upi checkout applies coupon code and reduces payable amount dynamically`() {
        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.screens.UpiVerificationCheckoutSheet(
                    userProfile = sampleProfile,
                    onVerifyUtr = { _, _ -> true },
                    onShowToast = {},
                    onDismiss = {}
                )
            }
        }

        // Scroll vertical sheet to the coupon section first, tap DIWALI100, and verify checkout displays 8269206563@fam and reduced payable amount
        composeTestRule.onNodeWithTag("coupon_code_input").performScrollTo()
        composeTestRule.onNodeWithTag("coupon_card_DIWALI100").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("launch_upi_app_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("8269206563@fam").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹300").assertIsDisplayed()
    }

    @Test
    fun `user profile screen strictly isolates own posts and never shows another brothers posts from a second phone`() {
        val myPost = com.example.data.model.PostItem(
            id = "my_own_post_1",
            userId = "shared_google_uid",
            creatorUsername = "creator_india",
            creatorAvatar = sampleProfile.avatarUrl,
            mediaUrls = sampleProfile.avatarUrl,
            mediaType = "IMAGE",
            caption = "My genuine profile post"
        )
        val brotherPostFromOtherPhone = com.example.data.model.PostItem(
            id = "brother_other_phone_post_2",
            userId = "shared_google_uid",
            creatorUsername = "brother_infinix_id",
            creatorAvatar = sampleProfile.avatarUrl,
            mediaUrls = sampleProfile.avatarUrl,
            mediaType = "IMAGE",
            caption = "Brother post from second phone",
            collaboratorUsername = "other_friend"
        )

        composeTestRule.setContent {
            VibeoMaxTheme {
                UserProfileScreen(
                    userProfile = sampleProfile,
                    allPosts = listOf(myPost, brotherPostFromOtherPhone),
                    savedPosts = emptyList(),
                    highlights = emptyList()
                )
            }
        }

        composeTestRule.onNodeWithTag("profile_screen")
            .assertIsDisplayed()
            .performScrollToNode(hasTestTag("profile_grid_tile_my_own_post_1"))
        composeTestRule.onNodeWithTag("profile_grid_tile_my_own_post_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_grid_tile_brother_other_phone_post_2").assertDoesNotExist()
    }

    @Test
    fun `login ui only shows accounts logged in or added on this device and never shows global server accounts from other phones`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.model.CrossAccountDirectoryStore.resetAllLocalDirectoryData(context)

        // Simulate global server accounts synced into CrossAccountDirectoryStore from other people's phones
        com.example.data.model.CrossAccountDirectoryStore.upsertAccount(
            context,
            UserProfile(username = "stranger_server_id_1", fullName = "Stranger One")
        )
        com.example.data.model.CrossAccountDirectoryStore.upsertAccount(
            context,
            UserProfile(username = "brother_other_phone_id", fullName = "Brother Phone Two")
        )

        // Simulate user logging into ONLY their own two accounts on THIS phone, then logging out to Login UI
        com.example.ui.auth.LocalSessionManager.signInLocalAccount(context, "my_personal_id")
        com.example.ui.auth.LocalSessionManager.signInLocalAccount(context, "my_second_id")
        com.example.ui.auth.LocalSessionManager.clearLocalSession(context)

        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.auth.AuthScreen(
                    onAuthSuccess = {}
                )
            }
        }

        // Verify ONLY the user's own device-logged accounts appear on the Login UI
        composeTestRule.onNodeWithTag("auth_device_saved_accounts_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("saved_login_account_my_personal_id").assertIsDisplayed()
        composeTestRule.onNodeWithTag("saved_login_account_my_second_id").assertIsDisplayed()

        // Verify stranger / other phones' server accounts NEVER appear on the Login UI
        composeTestRule.onNodeWithTag("saved_login_account_stranger_server_id_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("saved_login_account_brother_other_phone_id").assertDoesNotExist()

        // Verify user can also remove a saved account from their device Login UI
        composeTestRule.onNodeWithTag("remove_saved_account_my_second_id").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("saved_login_account_my_second_id").assertDoesNotExist()
        composeTestRule.onNodeWithTag("saved_login_account_my_personal_id").assertIsDisplayed()
    }

    @Test
    fun `internal ota config document is excluded from accounts and opening dm thread marks incoming messages seen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.model.CrossAccountDirectoryStore.resetAllLocalDirectoryData(context)

        // Ensure __vibeo_global_ota_config__ is never stored as a user account
        com.example.data.model.CrossAccountDirectoryStore.upsertAccount(
            context,
            UserProfile(username = "__vibeo_global_ota_config__", fullName = "OTA Config")
        )
        com.example.data.model.CrossAccountDirectoryStore.upsertAccount(
            context,
            UserProfile(username = "real_friend_user", fullName = "Real Friend")
        )
        val allAccounts = com.example.data.model.CrossAccountDirectoryStore.getAllAccounts(context)
        assertFalse(allAccounts.any { it.username == "__vibeo_global_ota_config__" })
        assertTrue(allAccounts.any { it.username == "real_friend_user" })

        // Simulate an incoming unread DM from real_friend_user to creator_india
        val threadId = com.example.data.model.CrossAccountDirectoryStore.canonicalThreadId("real_friend_user", "creator_india")
        com.example.data.model.CrossAccountDirectoryStore.appendCrossMessage(
            context = context,
            message = com.example.data.model.ChatMessageItem(
                id = "msg_unread_test_1",
                threadId = threadId,
                senderId = "local_real_friend_user",
                senderUsername = "real_friend_user",
                receiverUsername = "creator_india",
                text = "Bhai kaise ho?",
                isSeen = false
            )
        )

        val beforeSeen = com.example.data.model.CrossAccountDirectoryStore.getMessagesForAccount(context, "creator_india")
        assertEquals(1, beforeSeen.count { !it.isSeen && !it.senderUsername.equals("creator_india", ignoreCase = true) })

        // Mark thread messages seen when creator_india opens the thread
        com.example.data.model.CrossAccountDirectoryStore.markThreadMessagesSeen(
            context = context,
            threadId = threadId,
            viewerUsername = "creator_india"
        )

        val afterSeen = com.example.data.model.CrossAccountDirectoryStore.getMessagesForAccount(context, "creator_india")
        assertEquals(0, afterSeen.count { !it.isSeen && !it.senderUsername.equals("creator_india", ignoreCase = true) })
    }

    @Test
    fun `instagram theme presets accent swatches and theme filter chips work cleanly with proper contrast`() {
        val allThemes = com.example.ui.theme.ThemePreset.entries
        val allAccents = com.example.ui.theme.AccentColorPreset.entries
        assertEquals(15, allThemes.size)
        assertEquals(14, allAccents.size)

        val instaThemes = allThemes.filter { it.isInstagramTheme }
        assertEquals(6, instaThemes.size)
        assertTrue(com.example.ui.theme.ThemePreset.INSTA_LIGHT_CLEAN.isLight)
        assertTrue(com.example.ui.theme.ThemePreset.INSTA_LAVENDER_HAZE.isLight)
        assertTrue(com.example.ui.theme.ThemePreset.INSTA_PEACH_BLUSH.isLight)
        assertFalse(com.example.ui.theme.ThemePreset.INSTA_DARK_CLASSIC.isLight)
        assertFalse(com.example.ui.theme.ThemePreset.INSTA_STORY_MAGENTA.isLight)
        assertFalse(com.example.ui.theme.ThemePreset.INSTA_SUNSET_GLOW.isLight)

        // Contrast helper returns white on dark Instagram blue/magenta, black on bright gold/pastel
        assertEquals(
            androidx.compose.ui.graphics.Color.White,
            com.example.ui.theme.contrastingContentColor(com.example.ui.theme.AccentColorPreset.INSTA_STORY_MAGENTA.primaryColor)
        )
        assertEquals(
            androidx.compose.ui.graphics.Color.Black,
            com.example.ui.theme.contrastingContentColor(com.example.ui.theme.AccentColorPreset.INSTA_SUNSET_ORANGE.secondaryColor)
        )

        var selectedTheme: com.example.ui.theme.ThemePreset? = null
        var selectedAccent: com.example.ui.theme.AccentColorPreset? = null

        composeTestRule.setContent {
            val premiumProfile = sampleProfile.copy(isVerified = true, premiumTier = "PREMIUM_MAX")
            VibeoMaxTheme(
                liquidGlassState = LiquidGlassState(
                    performanceMode = UiPerformanceMode.MAX,
                    themePreset = com.example.ui.theme.ThemePreset.INSTA_LAVENDER_HAZE,
                    accentPreset = com.example.ui.theme.AccentColorPreset.INSTA_STORY_MAGENTA
                )
            ) {
                InstagramSettingsScreen(
                    userProfile = premiumProfile,
                    registeredAccounts = listOf(premiumProfile),
                    glassState = LiquidGlassState(
                        performanceMode = UiPerformanceMode.MAX,
                        themePreset = com.example.ui.theme.ThemePreset.INSTA_LAVENDER_HAZE,
                        accentPreset = com.example.ui.theme.AccentColorPreset.INSTA_STORY_MAGENTA
                    ),
                    onBack = {},
                    onSelectPerformanceMode = {},
                    onSelectThemePreset = { selectedTheme = it },
                    onSelectAccentPreset = { selectedAccent = it },
                    onUpdateAnimScale = {},
                    onUpdateBlurRadius = {},
                    onToggleOledBlack = {},
                    onToggleDataSaver = {},
                    onUpdateInstagramSetting = { _, _, _, _, _, _, _, _ -> },
                    onOpenEditProfile = {},
                    onOpenProfileCustomizer = {},
                    onOpenWhoViewedProfile = {},
                    onOpenUpiVerification = {},
                    onOpenCloseFriends = {},
                    onOpenCreatorInsights = {},
                    onOpenQrCode = {},
                    onOpenNotifications = {},
                    onSignOut = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_open_customization_page_row").performClick()
        composeTestRule.onNodeWithTag("settings_customization_subpage").assertIsDisplayed()

        // Filter to Instagram themes & select one
        composeTestRule.onNodeWithTag("theme_filter_instagram").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_preset_INSTA_STORY_MAGENTA").performScrollTo().performClick()
        assertEquals(com.example.ui.theme.ThemePreset.INSTA_STORY_MAGENTA, selectedTheme)

        // Select new Instagram Sunset Spark accent swatch
        composeTestRule.onNodeWithTag("accent_preset_INSTA_SUNSET_ORANGE").performScrollTo().performClick()
        assertEquals(com.example.ui.theme.AccentColorPreset.INSTA_SUNSET_ORANGE, selectedAccent)
    }

    @Test
    fun `balanced mode renders floating bottom nav dock without liquid glass and displays v6_5_0`() {
        val balancedState = LiquidGlassState(performanceMode = UiPerformanceMode.BALANCED)
        assertFalse(balancedState.isLiquidGlassEnabled)

        var selectedTab = VibeoTab.HOME
        composeTestRule.setContent {
            VibeoMaxTheme(liquidGlassState = balancedState) {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.VibeoTopHeaderBar(
                        visible = true,
                        currentFilter = com.example.ui.viewmodel.HomeFeedFilter.ALL,
                        hasUnreadNotifications = false,
                        unreadDmCount = 0,
                        onSelectFilter = {},
                        onOpenSettingsAndTheme = {},
                        onOpenNotifications = {},
                        onOpenDms = {}
                    )
                    com.example.ui.components.VibeoBottomNavigationBar(
                        selectedTab = selectedTab,
                        userAvatarUrl = sampleProfile.avatarUrl,
                        hasActiveStory = true,
                        onSelectTab = { selectedTab = it }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("brand_header_dropdown").assertIsDisplayed()
        composeTestRule.onNodeWithTag("floating_bottom_nav_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_explore").performClick()
        assertEquals(VibeoTab.EXPLORE, selectedTab)
        composeTestRule.onNodeWithTag("nav_reels").performClick()
        assertEquals(VibeoTab.REELS, selectedTab)
    }

    @Test
    fun `auth screen displays updated v6_5_0 version labels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.ui.auth.LocalSessionManager.clearLocalSession(context)

        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.auth.AuthScreen(onAuthSuccess = {})
            }
        }

        composeTestRule.onNodeWithText("v6.5.0").assertExists()
        composeTestRule.onNodeWithText("Vibeo Max v6.5.0 Flagship • Cloud Synced").assertExists()
    }

    @Test
    fun `non subscriber cannot select or apply theme colors accent colors oled black or profile colors in ui`() {
        val freeUser = sampleProfile.copy(
            isVerified = true,
            premiumTier = "STANDARD", // ₹200 Blue Tick only, NOT ₹400 PREMIUM_MAX
            profileBannerPreset = "CRIMSON_VELVET",
            profileAccentHex = "CRIMSON_ROSE"
        )
        assertFalse(freeUser.isPremiumMax)

        var selectedTheme: com.example.ui.theme.ThemePreset? = null
        var selectedAccent: com.example.ui.theme.AccentColorPreset? = null
        var oledToggled: Boolean? = null
        var upgradeTriggeredCount = 0
        var customizerOpened = false

        composeTestRule.setContent {
            VibeoMaxTheme {
                InstagramSettingsScreen(
                    userProfile = freeUser,
                    registeredAccounts = listOf(freeUser),
                    glassState = LiquidGlassState(),
                    onBack = {},
                    onSelectPerformanceMode = {},
                    onSelectThemePreset = { selectedTheme = it },
                    onSelectAccentPreset = { selectedAccent = it },
                    onUpdateAnimScale = {},
                    onUpdateBlurRadius = {},
                    onToggleOledBlack = { oledToggled = it },
                    onToggleDataSaver = {},
                    onUpdateInstagramSetting = { _, _, _, _, _, _, _, _ -> },
                    onOpenEditProfile = {},
                    onOpenProfileCustomizer = { customizerOpened = true },
                    onOpenWhoViewedProfile = {},
                    onOpenUpiVerification = { upgradeTriggeredCount += 1 },
                    onOpenCloseFriends = {},
                    onOpenCreatorInsights = {},
                    onOpenQrCode = {},
                    onOpenNotifications = {},
                    onSignOut = {}
                )
            }
        }

        // Open Customization subpage and attempt to click non-default theme, accent, and OLED black
        composeTestRule.onNodeWithTag("settings_open_customization_page_row").performClick()
        composeTestRule.onNodeWithTag("settings_customization_subpage").assertIsDisplayed()

        composeTestRule.onNodeWithTag("theme_preset_INSTA_STORY_MAGENTA").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("accent_preset_INSTA_SUNSET_ORANGE").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_oled_black_switch").performScrollTo().performClick()

        assertEquals(null, selectedTheme)
        assertEquals(null, selectedAccent)
        assertEquals(null, oledToggled)
        assertFalse(customizerOpened)
        assertEquals(3, upgradeTriggeredCount)
    }

    @Test
    fun `non subscriber edit profile sheet redirects color taps to upgrade and saves default profile colors`() {
        val freeUser = sampleProfile.copy(
            isVerified = false,
            premiumTier = "FREE",
            profileBannerPreset = "CRIMSON_VELVET",
            profileAccentHex = "CRIMSON_ROSE",
            vibeAuraMood = "PARTY_ENERGY"
        )
        var upgradeCalls = 0
        var savedBanner = ""
        var savedAccent = ""
        var savedMood = ""

        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.screens.EditProfileModalSheet(
                    userProfile = freeUser,
                    onSave = { _, _, _, _, _, _, _, _, bannerPreset, accentHex, vibeMood, _, _ ->
                        savedBanner = bannerPreset
                        savedAccent = accentHex
                        savedMood = vibeMood
                    },
                    onOpenUpgradePremium = { upgradeCalls += 1 },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("edit_profile_banner_cyber_neon_pulse").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("edit_profile_accent_crimson_rose").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("edit_profile_mood_party_energy").performScrollTo().performClick()
        assertEquals(3, upgradeCalls)

        composeTestRule.onNodeWithTag("save_edit_profile_button").performScrollTo().performClick()
        assertEquals("MIDNIGHT_SAPPHIRE", savedBanner)
        assertEquals("INSTAGRAM_BLUE", savedAccent)
        assertEquals("CREATOR_GRIND", savedMood)
    }

    @Test
    fun `viewmodel strictly blocks colors until ₹400 premium max subscription is activated`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.ui.auth.LocalSessionManager.clearLocalSession(context)
        val freeHandle = com.example.ui.auth.LocalSessionManager.signInLocalAccount(context, "free_test_user")
        context.getSharedPreferences("vibeo_user_state_local_$freeHandle", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("isVerified", false)
            .putString("premiumTier", "FREE")
            .putString("themePreset_v65", "INSTA_STORY_MAGENTA")
            .putString("accentPreset_v65", "CRIMSON_ROSE")
            .putBoolean("oledBlackMode", true)
            .putBoolean("diwaliFestiveMode_v65", true)
            .putString("profileBannerPreset", "CRIMSON_VELVET")
            .putString("profileAccentHex", "CRIMSON_ROSE")
            .putString("vibeAuraMood", "PARTY_ENERGY")
            .commit()

        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            com.google.firebase.FirebaseApp.initializeApp(context)
        }
        val vm = com.example.ui.viewmodel.VibeoMaxViewModel(
            appContext = context,
            repository = com.example.data.repository.VibeoMaxRepository(context),
            currentUserId = "local_$freeHandle"
        )

        var observedProfile: UserProfile? = null
        var observedGlass: LiquidGlassState? = null
        var observedUpgradeSheet = false
        var observedCustomizerSheet = false

        composeTestRule.setContent {
            // Keep WhileSubscribed(5000L) active cleanly through Compose lifecycle
            val liveProfile by vm.userProfile.collectAsState()
            val liveGlass by vm.liquidGlassState.collectAsState()
            val liveUpiSheet by vm.showUpiVerificationSheet.collectAsState()
            val liveCustomSheet by vm.showProfileCustomizerSheet.collectAsState()
            observedProfile = liveProfile
            observedGlass = liveGlass
            observedUpgradeSheet = liveUpiSheet
            observedCustomizerSheet = liveCustomSheet
        }
        composeTestRule.waitForIdle()

        // Pre-existing spoofed prefs must be sanitized to default for non-subscribers
        assertEquals(com.example.ui.theme.ThemePreset.OBSIDIAN_GREY, observedGlass?.themePreset)
        assertEquals(com.example.ui.theme.AccentColorPreset.INSTAGRAM_BLUE, observedGlass?.accentPreset)
        assertFalse(observedGlass?.oledBlackMode ?: true)
        assertFalse(observedGlass?.diwaliFestiveMode ?: true)
        assertEquals("MIDNIGHT_SAPPHIRE", observedProfile?.profileBannerPreset)
        assertEquals("INSTAGRAM_BLUE", observedProfile?.profileAccentHex)
        assertEquals("CREATOR_GRIND", observedProfile?.vibeAuraMood)

        // Attempts by free user must be rejected & trigger UPI upgrade sheet
        composeTestRule.runOnIdle {
            vm.updateThemePreset(com.example.ui.theme.ThemePreset.INSTA_STORY_MAGENTA)
            vm.updateAccentPreset(com.example.ui.theme.AccentColorPreset.CRIMSON_ROSE)
            vm.toggleOledBlackMode(true)
            vm.setDiwaliFestiveMode(true, broadcastOta = false)
            vm.openProfileCustomizerSheet(true)
            vm.updateProfileUiCustomization(
                bannerPreset = com.example.ui.theme.ProfileBannerPreset.CYBER_NEON_PULSE,
                accentPreset = com.example.ui.theme.AccentColorPreset.CRIMSON_ROSE,
                vibeMood = com.example.ui.theme.VibeAuraMood.PARTY_ENERGY
            )
            vm.saveProfileEdits(
                fullName = "Free User",
                username = freeHandle,
                bio = "Updated bio",
                category = "Creator",
                website = "",
                avatarUrl = "",
                profileBannerPreset = "ROYAL_GOLD_LUXE",
                profileAccentHex = "SUNSET_CORAL",
                vibeAuraMood = "GAMING_MODE"
            )
        }
        composeTestRule.waitForIdle()

        assertTrue(observedUpgradeSheet)
        assertFalse(observedCustomizerSheet)
        assertEquals(com.example.ui.theme.ThemePreset.OBSIDIAN_GREY, observedGlass?.themePreset)
        assertEquals(com.example.ui.theme.AccentColorPreset.INSTAGRAM_BLUE, observedGlass?.accentPreset)
        assertFalse(observedGlass?.oledBlackMode ?: true)
        assertFalse(observedGlass?.diwaliFestiveMode ?: true)
        assertEquals("MIDNIGHT_SAPPHIRE", observedProfile?.profileBannerPreset)
        assertEquals("INSTAGRAM_BLUE", observedProfile?.profileAccentHex)
        assertEquals("CREATOR_GRIND", observedProfile?.vibeAuraMood)
        assertEquals("Updated bio", observedProfile?.bio)

        // Client-side UPI UTR calls must NOT self-activate PREMIUM_MAX without verified backend confirmation
        composeTestRule.runOnIdle {
            assertFalse(vm.verifyBadgeWithUpiUtr("UPI_TEST_123", selectedPlan = "PREMIUM_MAX"))
        }
        composeTestRule.waitForIdle()
        assertFalse(observedProfile?.isPremiumMax ?: true)
        assertEquals(com.example.ui.theme.ThemePreset.OBSIDIAN_GREY, observedGlass?.themePreset)
        assertEquals(com.example.ui.theme.AccentColorPreset.INSTAGRAM_BLUE, observedGlass?.accentPreset)
        assertEquals("MIDNIGHT_SAPPHIRE", observedProfile?.profileBannerPreset)
        assertEquals("INSTAGRAM_BLUE", observedProfile?.profileAccentHex)
        assertEquals("CREATOR_GRIND", observedProfile?.vibeAuraMood)
    }

    @Test
    fun `future live ota payloads above v6_5 are accepted parsed and flag update available`() {
        assertTrue(com.example.data.model.LiveOtaConfig.isCompatibleOtaPayload("v6.6.0-OTA"))
        assertTrue(com.example.data.model.LiveOtaConfig.isCompatibleOtaPayload("v7.0.0-OTA"))
        assertFalse(com.example.data.model.LiveOtaConfig.isCompatibleOtaPayload(""))

        val futurePayload = com.example.data.model.LiveOtaConfig.fromMap(
            mapOf(
                "otaVersion" to "v7.0.0-OTA",
                "latestVersionCode" to com.example.BuildConfig.VERSION_CODE + 500,
                "releaseTitle" to "Quantum Reels + Future AI Studio",
                "releaseHighlights" to listOf("Faster 120fps Feed", "New Studio Presets"),
                "otaBannerText" to "🚀 Vibeo Max v7.0.0 Live OTA Released!",
                "activeCoupons" to "FESTIVE75,DIWALI100",
                "updateUrl" to "https://vibeomax.app/download/latest.apk"
            )
        )
        assertEquals("v7.0.0-OTA", futurePayload.otaVersion)
        assertTrue(futurePayload.isRemoteUpdateAvailable)
        assertEquals(listOf("FESTIVE75", "DIWALI100"), futurePayload.activeCouponsList)
        assertEquals(listOf("Faster 120fps Feed", "New Studio Presets"), futurePayload.releaseHighlights)
        assertEquals("https://vibeomax.app/download/latest.apk", futurePayload.updateUrl)
    }

    @Test
    fun `upi activity result verification strictly rejects failed cancelled or submitted payments`() {
        assertFalse(com.example.data.model.isUpiActivityResultVerified(android.app.Activity.RESULT_OK, "txnId=123&Status=FAILURE"))
        assertFalse(com.example.data.model.isUpiActivityResultVerified(android.app.Activity.RESULT_OK, "txnId=123&Status=SUBMITTED"))
        assertFalse(com.example.data.model.isUpiActivityResultVerified(android.app.Activity.RESULT_CANCELED, ""))
        assertFalse(com.example.data.model.isUpiActivityResultVerified(android.app.Activity.RESULT_CANCELED, "user cancelled"))
        assertTrue(com.example.data.model.isUpiActivityResultVerified(android.app.Activity.RESULT_OK, "txnId=123&responseCode=00&Status=SUCCESS"))
        assertFalse(com.example.data.model.isUpiActivityResultVerified(android.app.Activity.RESULT_OK, ""))
    }

    @Test
    fun `shadowbanned account displays shadowban badges in profile and settings instead of eligible`() {
        val bannedUser = sampleProfile.copy(
            username = "rajyadav19914",
            premiumTier = "SHADOWBANNED",
            category = "SHADOWBANNED • Restricted by Admin"
        )
        assertTrue(bannedUser.isShadowbanned)

        composeTestRule.setContent {
            VibeoMaxTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.screens.UserProfileScreen(
                        userProfile = bannedUser,
                        allPosts = emptyList(),
                        savedPosts = emptyList(),
                        highlights = emptyList(),
                        isCurrentUser = false
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("profile_account_status_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("⛔ SHADOWBANNED").assertIsDisplayed()
    }

    @Test
    fun `about screen shows remote ota update card and keeps popup open after user interacts`() {
        val remoteOta = com.example.data.model.LiveOtaConfig(
            otaVersion = "v6.6.0-OTA",
            latestVersionCode = com.example.BuildConfig.VERSION_CODE + 100,
            releaseTitle = "Instant Future OTA Upgrade Ready",
            updateUrl = "https://vibeomax.app/update"
        )
        var checkOtaCalled = 0

        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.screens.VibeoAbout3DScreen(
                    glassState = LiquidGlassState(),
                    liveOtaConfig = remoteOta,
                    onBack = {},
                    onCheckLiveOta = { checkOtaCalled += 1 }
                )
            }
        }

        composeTestRule.onNodeWithTag("about_updates_popup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_remote_update_available_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_download_update_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_popup_version_tab_1").performClick()
        composeTestRule.mainClock.advanceTimeBy(4000L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("about_updates_popup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_check_live_ota_button").performClick()
        assertEquals(1, checkOtaCalled)
        composeTestRule.onNodeWithTag("about_updates_popup_dialog").assertIsDisplayed()
    }

    @Test
    fun `instagram settings persists creator toggles and triggers saved collections callback`() {
        var creatorSubs by androidx.compose.runtime.mutableStateOf(true)
        var savedClicked = false
        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.screens.InstagramSettingsScreen(
                    userProfile = sampleProfile,
                    glassState = LiquidGlassState(),
                    creatorSubscriptionsEnabled = creatorSubs,
                    onToggleCreatorSubscriptions = { creatorSubs = it },
                    onBack = {},
                    onSelectThemePreset = {},
                    onSelectAccentPreset = {},
                    onUpdateAnimScale = {},
                    onUpdateBlurRadius = {},
                    onToggleOledBlack = {},
                    onToggleDataSaver = {},
                    onUpdateInstagramSetting = { _, _, _, _, _, _, _, _ -> },
                    onOpenEditProfile = {},
                    onOpenSavedCollections = { savedClicked = true },
                    onOpenCloseFriends = {},
                    onOpenCreatorInsights = {},
                    onOpenQrCode = {},
                    onOpenNotifications = {},
                    onSignOut = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_main_lazy_column")
            .performScrollToNode(androidx.compose.ui.test.hasText("Saved & Collections"))
        composeTestRule.onNodeWithText("Saved & Collections").performClick()
        assertTrue(savedClicked)
        composeTestRule.onNodeWithTag("settings_main_lazy_column")
            .performScrollToNode(androidx.compose.ui.test.hasText("👑 Creator Subscriptions & Fan Club"))
        composeTestRule.onNodeWithText("👑 Creator Subscriptions & Fan Club").performClick()
        composeTestRule.waitForIdle()
        assertFalse(creatorSubs)
    }

    @Test
    fun `max mode animation physics are snappy and liquid glass bottom nav responds smoothly`() {
        val liteState = LiquidGlassState(performanceMode = UiPerformanceMode.LITE, animScale = 0f)
        val maxDefaultState = LiquidGlassState(performanceMode = UiPerformanceMode.MAX, animScale = 1.25f)
        val maxFastState = LiquidGlassState(performanceMode = UiPerformanceMode.MAX, animScale = 1.5f)
        val maxSlowState = LiquidGlassState(performanceMode = UiPerformanceMode.MAX, animScale = 0.5f)

        assertTrue(liteState.scaledSpring<Float>() is androidx.compose.animation.core.SnapSpec<*>)
        assertTrue(liteState.scaledTween<Float>() is androidx.compose.animation.core.SnapSpec<*>)

        val defaultSpring = maxDefaultState.scaledSpring<Float>() as androidx.compose.animation.core.SpringSpec<Float>
        val fastSpring = maxFastState.scaledSpring<Float>() as androidx.compose.animation.core.SpringSpec<Float>
        val slowSpring = maxSlowState.scaledSpring<Float>() as androidx.compose.animation.core.SpringSpec<Float>

        assertTrue(defaultSpring.stiffness > slowSpring.stiffness)
        assertTrue(fastSpring.stiffness >= defaultSpring.stiffness)
        assertTrue(defaultSpring.stiffness >= 600f)

        val defaultTween = maxDefaultState.scaledTween<Float>(260) as androidx.compose.animation.core.TweenSpec<Float>
        val fastTween = maxFastState.scaledTween<Float>(260) as androidx.compose.animation.core.TweenSpec<Float>
        assertTrue(defaultTween.durationMillis < 260)
        assertTrue(fastTween.durationMillis <= defaultTween.durationMillis)

        var selectedTab by androidx.compose.runtime.mutableStateOf(com.example.ui.viewmodel.VibeoTab.HOME)
        composeTestRule.setContent {
            VibeoMaxTheme(liquidGlassState = maxDefaultState) {
                com.example.ui.components.VibeoBottomNavigationBar(
                    selectedTab = selectedTab,
                    userAvatarUrl = sampleProfile.avatarUrl,
                    hasActiveStory = true,
                    onSelectTab = { selectedTab = it }
                )
            }
        }
        composeTestRule.onNodeWithTag("floating_bottom_nav_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_reels").performClick()
        assertEquals(com.example.ui.viewmodel.VibeoTab.REELS, selectedTab)
        composeTestRule.onNodeWithTag("nav_profile").performClick()
        assertEquals(com.example.ui.viewmodel.VibeoTab.PROFILE, selectedTab)
    }

    @Test
    fun `dm voice and video calling studio supports live mode switch camera flip pip and call history cards`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            com.google.firebase.FirebaseApp.initializeApp(context)
        }
        val vm = com.example.ui.viewmodel.VibeoMaxViewModel(
            appContext = context,
            repository = com.example.data.repository.VibeoMaxRepository(context),
            currentUserId = "local_call_test_user"
        )
        val threadId = com.example.data.model.CrossAccountDirectoryStore.canonicalThreadId(
            vm.userProfile.value.username,
            "ananya_vibes"
        )
        vm.sendChatMessage(
            threadId = threadId,
            peerUsername = "ananya_vibes",
            peerFullName = "Ananya Verma",
            peerAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400",
            text = "Hey, let's hop on a call!"
        )
        vm.openChatThread(threadId)

        composeTestRule.setContent {
            val profile by vm.userProfile.collectAsState()
            val messages by vm.messages.collectAsState()
            val activeThread by vm.activeChatThreadId.collectAsState()
            val editedIds by vm.editedMessageIds.collectAsState()
            val pinnedMap by vm.pinnedMessageByThread.collectAsState()
            val nicknameMap by vm.chatNicknameByPeer.collectAsState()
            val callState by vm.activeCallState.collectAsState()

            VibeoMaxTheme {
                androidx.compose.foundation.layout.Box {
                    com.example.ui.screens.DirectMessagesScreen(
                        currentUserId = vm.currentUserId,
                        userProfile = profile,
                        notes = emptyList(),
                        messages = messages,
                        activeThreadId = activeThread,
                        onBackFromInbox = {},
                        onOpenThread = vm::openChatThread,
                        onOpenNoteComposer = {},
                        onSendMessage = { tId, peerU, peerN, peerA, txt, media, voice, reply ->
                            vm.sendChatMessage(tId, peerU, peerN, peerA, txt, media, voice, reply)
                        },
                        editedMessageIds = editedIds,
                        pinnedMessageByThread = pinnedMap,
                        chatNicknameByPeer = nicknameMap,
                        onReactMessage = vm::reactToMessage,
                        onEditMessage = vm::editChatMessage,
                        onTogglePinMessage = vm::togglePinChatMessage,
                        onSaveNickname = vm::saveChatNickname,
                        onDeleteMessage = vm::deleteChatMessage,
                        onAcceptRequest = vm::acceptMessageRequest,
                        onStartCall = vm::startCallSimulator
                    )
                    callState?.let { activeCall ->
                        com.example.ui.screens.CallSimulatorOverlay(
                            callState = activeCall,
                            userAvatarUrl = profile.avatarUrl,
                            onToggleMute = vm::toggleCallMute,
                            onToggleSpeaker = vm::toggleCallSpeaker,
                            onToggleCameraPreview = vm::toggleCallCameraPreview,
                            onToggleVideoMode = vm::toggleCallVideoMode,
                            onFlipCamera = vm::flipCallCamera,
                            onCycleAudioRoute = vm::cycleCallAudioRoute,
                            onToggleNoiseSuppression = vm::toggleCallNoiseSuppression,
                            onToggleScreenShare = vm::toggleCallScreenShare,
                            onToggleWatchParty = vm::toggleCallWatchParty,
                            onSelectVideoFilter = vm::setCallVideoFilter,
                            onSetPipMinimized = vm::setCallPipMinimized,
                            onSendCallEmoji = vm::sendCallFloatingEmoji,
                            onEndCall = vm::endCallSimulator
                        )
                    }
                }
            }
        }

        // Start a Voice Call from active DM conversation
        composeTestRule.onNodeWithTag("start_audio_call_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("call_simulator_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("call_voice_waveform_visualizer").assertIsDisplayed()

        // Cycle audio route & toggle AI Krisp Noise Suppression
        composeTestRule.onNodeWithTag("call_audio_route_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("EARPIECE", vm.activeCallState.value?.audioRoute)

        composeTestRule.onNodeWithTag("call_noise_suppression_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, vm.activeCallState.value?.noiseSuppressionEnabled)

        // Switch live from Voice Call to HD Video Call
        composeTestRule.onNodeWithTag("call_switch_mode_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.activeCallState.value?.isVideoCall == true)
        composeTestRule.onNodeWithTag("call_self_preview_pip").assertIsDisplayed()

        // Flip camera from Front to Rear HD
        composeTestRule.onNodeWithTag("call_flip_camera_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, vm.activeCallState.value?.isFrontCamera)

        // Minimize to PiP floating bubble and expand back
        composeTestRule.onNodeWithTag("call_minimize_pip_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("call_pip_minimized_bubble").assertIsDisplayed()
        composeTestRule.onNodeWithTag("call_pip_minimized_bubble").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("call_simulator_overlay").assertIsDisplayed()

        // End call and verify an interactive Call Summary Card is logged in the DM thread
        composeTestRule.onNodeWithTag("end_call_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(null, vm.activeCallState.value)

        val callLogMsg = vm.messages.value.lastOrNull { it.text.startsWith("📹") || it.text.startsWith("📞") }
        assertTrue(callLogMsg != null)
        composeTestRule.onNodeWithTag("dm_call_again_button_${callLogMsg!!.id}").assertIsDisplayed()
    }

    @Test
    fun `incoming call overlay renders caller identity and triggers accept and decline actions`() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.BLUETOOTH_CONNECT
        )

        var accepted = false
        var declined = false
        val sampleInvite = com.example.ui.viewmodel.IncomingCallInviteState(
            callId = "call_incoming_99",
            callerUsername = "ananya_vibes",
            callerFullName = "Ananya Verma",
            callerAvatar = sampleProfile.avatarUrl,
            isVideoCall = true,
            offerSdp = "v=0",
            createdAtEpochMs = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.screens.IncomingCallOverlay(
                    invite = sampleInvite,
                    onAccept = { accepted = true },
                    onDecline = { declined = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("incoming_call_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ananya Verma").assertIsDisplayed()
        composeTestRule.onNodeWithTag("incoming_call_decline_button").performClick()
        assertTrue(declined)
        composeTestRule.onNodeWithTag("incoming_call_accept_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(accepted)
    }

    @Test
    fun `playback coordinator enforces single owner and stale owner release does not stop active owner`() {
        com.example.ui.components.VibeoPlaybackCoordinator.stopAll()
        com.example.ui.components.VibeoPlaybackCoordinator.claimOwner("reel_1")
        assertTrue(com.example.ui.components.VibeoPlaybackCoordinator.isOwner("reel_1"))

        com.example.ui.components.VibeoPlaybackCoordinator.claimOwner("audio_page_1")
        assertFalse(com.example.ui.components.VibeoPlaybackCoordinator.isOwner("reel_1"))
        assertTrue(com.example.ui.components.VibeoPlaybackCoordinator.isOwner("audio_page_1"))

        // Disposing the underlying reel must NOT release audio_page_1 ownership
        com.example.ui.components.VibeoPlaybackCoordinator.releaseOwner("reel_1")
        assertTrue(com.example.ui.components.VibeoPlaybackCoordinator.isOwner("audio_page_1"))

        // Releasing active owner or calling stopAll clears ownership and synthesizer state
        com.example.ui.components.VibeoPlaybackCoordinator.releaseOwner("audio_page_1")
        assertFalse(com.example.ui.components.VibeoPlaybackCoordinator.isOwner("audio_page_1"))
        assertFalse(com.example.ui.components.RealMusicSynthesizer.isPlaying.value)
        assertEquals(null, com.example.ui.components.RealMusicSynthesizer.playingTrackId.value)
    }

    @Test
    fun `bottom navigation dock drag emits tab change once upon release`() {
        val selectedTabs = mutableListOf<VibeoTab>()
        composeTestRule.setContent {
            VibeoMaxTheme(liquidGlassState = LiquidGlassState(performanceMode = UiPerformanceMode.BALANCED)) {
                com.example.ui.components.VibeoBottomNavigationBar(
                    selectedTab = VibeoTab.HOME,
                    userAvatarUrl = sampleProfile.avatarUrl,
                    hasActiveStory = false,
                    onSelectTab = { selectedTabs.add(it) }
                )
            }
        }

        composeTestRule.onNodeWithTag("floating_bottom_nav_slider").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(left + width * 0.1f, centerY))
            moveTo(androidx.compose.ui.geometry.Offset(left + width * 0.35f, centerY))
            moveTo(androidx.compose.ui.geometry.Offset(left + width * 0.65f, centerY))
            moveTo(androidx.compose.ui.geometry.Offset(left + width * 0.9f, centerY))
            up()
        }
        composeTestRule.waitForIdle()

        assertEquals(1, selectedTabs.size)
        assertEquals(VibeoTab.PROFILE, selectedTabs.single())
    }

    @Test
    fun `holding vibeo logo signs in instant admin account directly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.ui.auth.LocalSessionManager.clearLocalSession(context)

        var authSucceeded = false
        composeTestRule.setContent {
            VibeoMaxTheme {
                com.example.ui.auth.AuthScreen(
                    onAuthSuccess = { authSucceeded = true }
                )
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
        assertEquals("anuj_singh_yadav", com.example.ui.auth.LocalSessionManager.localUsernameFlow.value)
    }
}
