package com.example

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.data.ai.AiMusicRecommendationUiState
import com.example.data.ai.AiRecommendedTrack
import com.example.data.ai.AiTasteInsightUiState
import com.example.data.ai.TasteSignal
import com.example.data.ai.UserTasteProfile
import com.example.data.ai.VibeoRecommendationEngine
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.ui.components.VibeoMusicCatalog
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.InstagramSettingsScreen
import com.example.ui.theme.LiquidGlassState
import com.example.ui.theme.VibeoMaxTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VibeoAiRecommendationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @org.junit.After
    fun tearDown() {
        com.example.ui.components.RealMusicSynthesizer.stop()
    }

    @Test
    fun recommendationEngine_boostsLikedTopicsAndHidesNotInterestedWithUndo() {
        val now = System.currentTimeMillis()
        val driftPost = PostItem(
            id = "post_drift",
            creatorUsername = "drift_king",
            caption = "Midnight drift edits #phonk #cars",
            audioTitle = "Brazil Phonk Beat - Vibeo",
            aiTags = listOf("cars", "drift", "phonk"),
            aiMood = "High-Energy Phonk",
            aiMusicVibe = "Phonk",
            likesCount = 10,
            createdAt = Timestamp(Date(now - 3_600_000L))
        )
        val cookingPost = PostItem(
            id = "post_cooking",
            creatorUsername = "chef_rohan",
            caption = "Sunday pasta recipe #cooking #food",
            audioTitle = "Acoustic Coffee Loop",
            aiTags = listOf("cooking", "pasta"),
            aiMood = "Chill Lo-Fi",
            aiMusicVibe = "Lo-Fi",
            likesCount = 25,
            createdAt = Timestamp(Date(now - 3_600_000L))
        )

        var profile = UserTasteProfile(userId = "test_uid")
        profile = VibeoRecommendationEngine.recordSignal(profile, driftPost, TasteSignal.LIKE)
        profile = VibeoRecommendationEngine.recordSignal(profile, driftPost, TasteSignal.SAVE)
        profile = VibeoRecommendationEngine.recordSignal(profile, driftPost, TasteSignal.WATCH_COMPLETE)

        val ranked = VibeoRecommendationEngine.rankForYouPosts(
            posts = listOf(cookingPost, driftPost),
            profile = profile,
            nowEpochMs = now
        )
        assertEquals("post_drift", ranked.first().id)
        assertTrue(VibeoRecommendationEngine.topMusicMoods(profile).contains("Phonk"))

        // Mark cookingPost Not Interested -> removed from For You
        val hiddenProfile = VibeoRecommendationEngine.recordSignal(profile, cookingPost, TasteSignal.NOT_INTERESTED)
        val afterHide = VibeoRecommendationEngine.rankForYouPosts(
            posts = listOf(cookingPost, driftPost),
            profile = hiddenProfile,
            nowEpochMs = now
        )
        assertFalse(afterHide.any { it.id == "post_cooking" })

        // Undo restores hidden post
        val restoredProfile = VibeoRecommendationEngine.removeHiddenPost(hiddenProfile, "post_cooking")
        val afterUndo = VibeoRecommendationEngine.rankForYouPosts(
            posts = listOf(cookingPost, driftPost),
            profile = restoredProfile,
            nowEpochMs = now
        )
        assertTrue(afterUndo.any { it.id == "post_cooking" })
    }

    @Test
    fun recommendationEngine_ranksExploreSongsByAudioTaste() {
        val allSongs = VibeoMusicCatalog.allSongs
        assertTrue(allSongs.isNotEmpty())
        val targetCategory = allSongs.last().category
        val profile = VibeoRecommendationEngine.recordAudioTaste(
            profile = UserTasteProfile(userId = "u1"),
            songTitle = allSongs.last().title,
            category = targetCategory,
            delta = 12.0
        )
        val rankedSongs = VibeoRecommendationEngine.rankExploreSongs(allSongs, profile)
        assertEquals(targetCategory, rankedSongs.first().category)
    }

    @Test
    fun homeFeedScreen_showsNotInterestedUndoBannerAndTriggersUndo() {
        var undoClicked = false
        composeTestRule.setContent {
            VibeoMaxTheme(liquidGlassState = LiquidGlassState()) {
                HomeFeedScreen(
                    listState = rememberLazyListState(),
                    userProfile = UserProfile(username = "tester"),
                    stories = emptyList(),
                    posts = emptyList(),
                    onOpenYourStoryOrUpload = {},
                    onOpenStoryAt = {},
                    onLikePost = { _, _ -> },
                    onSavePost = {},
                    onFollowCreator = {},
                    onOpenComments = {},
                    onOpenShare = {},
                    onOpenOptions = {},
                    onOpenCreatorProfile = {},
                    lastHiddenPostUndoId = "hidden_post_1",
                    onUndoNotInterested = { undoClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("home_not_interested_undo_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_undo_not_interested_button").performClick()
        assertTrue(undoClicked)
    }

    @Test
    fun createStudioScreen_displaysAiSmartMusicPicksAndHandlesTrackAttachAndRetry() {
        val sampleSong = VibeoMusicCatalog.allSongs.first()
        val successState = AiMusicRecommendationUiState.Success(
            detectedMood = "Cinematic Night",
            energyLevel = "High",
            recommendedCategory = sampleSong.category,
            reasonSummary = "High-contrast night visual pairs with punchy rhythm.",
            tracks = listOf(
                AiRecommendedTrack(
                    song = sampleSong,
                    matchReason = "Matches energetic edit vibe",
                    moodTag = "Cinematic Night"
                )
            )
        )
        var attachedSongTitle = ""
        var refreshRequested = false

        composeTestRule.setContent {
            VibeoMaxTheme(liquidGlassState = LiquidGlassState()) {
                CreateStudioScreen(
                    onPublish = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    aiMusicState = successState,
                    onRequestAiMusicSuggestions = { _, _, _, force ->
                        if (force) refreshRequested = true
                    },
                    onAudioSelectedTaste = { title, _ -> attachedSongTitle = title }
                )
            }
        }

        // Advance from Step 1 to Step 2 Share screen
        composeTestRule.onNodeWithTag("studio_next_button").performClick()
        composeTestRule.onNodeWithTag("studio_ai_music_strip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Cinematic Night").assertIsDisplayed()

        // Tap recommended track pill
        composeTestRule.onNodeWithTag("studio_ai_track_${sampleSong.id}")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(sampleSong.title, attachedSongTitle)

        // Tap manual refresh
        composeTestRule.onNodeWithTag("studio_ai_music_refresh_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertTrue(refreshRequested)
    }

    @Test
    fun settingsScreen_displaysAiTasteCardAndHandlesRefreshAndReset() {
        var refreshTriggered = false
        var resetTriggered = false
        val profile = UserTasteProfile(
            userId = "u_settings",
            topicWeights = mapOf("photography" to 9.0, "travel" to 6.0),
            musicMoodWeights = mapOf("Lo-Fi" to 8.0),
            notInterestedPostIds = listOf("p1", "p2"),
            aiTasteSummary = "You love cinematic travel reels paired with chill Lo-Fi beats."
        )

        composeTestRule.setContent {
            VibeoMaxTheme(liquidGlassState = LiquidGlassState()) {
                InstagramSettingsScreen(
                    userProfile = UserProfile(username = "tester"),
                    glassState = LiquidGlassState(),
                    onBack = {},
                    onSelectThemePreset = {},
                    onSelectAccentPreset = {},
                    onUpdateAnimScale = {},
                    onUpdateBlurRadius = {},
                    onToggleOledBlack = {},
                    onToggleDataSaver = {},
                    onUpdateInstagramSetting = { _, _, _, _, _, _, _, _ -> },
                    onOpenEditProfile = {},
                    onOpenCloseFriends = {},
                    onOpenCreatorInsights = {},
                    onOpenQrCode = {},
                    onOpenNotifications = {},
                    onSignOut = {},
                    tasteProfile = profile,
                    aiTasteInsightState = AiTasteInsightUiState.Idle,
                    onRefreshAiTasteInsights = { refreshTriggered = true },
                    onResetRecommendations = { resetTriggered = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_main_lazy_column")
            .performScrollToNode(hasTestTag("settings_ai_taste_card"))
        composeTestRule.onNodeWithTag("settings_ai_taste_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_ai_taste_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_refresh_ai_taste_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertTrue(refreshTriggered)
        composeTestRule.onNodeWithTag("settings_reset_recommendations_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertTrue(resetTriggered)
    }
}
