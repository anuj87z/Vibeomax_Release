package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import com.example.ui.components.LocalMediaPlaybackActive
import com.example.ui.components.LocalStoryPlaybackActive
import com.example.ui.components.SongAudioPageSheet
import com.example.ui.components.VibeoPlaybackCoordinator
import com.example.ui.screens.CallSimulatorOverlay
import com.example.ui.screens.CloseFriendsManagerSheet
import com.example.ui.screens.CommentsDrawerSheet
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.CreatorInsightsAnalyticsSheet
import com.example.ui.screens.DirectMessagesScreen
import com.example.ui.screens.EditProfileModalSheet
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FollowersFollowingModalSheet
import com.example.ui.screens.FullScreenStoryViewerModal
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.IncomingCallOverlay
import com.example.ui.screens.InstagramSettingsScreen
import com.example.ui.screens.LiquidGlassControlCenterSheet
import com.example.ui.screens.NoteComposerModalSheet
import com.example.ui.screens.NotificationsActivitySheet
import com.example.ui.screens.PostOptionsBottomSheet
import com.example.ui.screens.ProfileUiCustomizerSheet
import com.example.ui.screens.ReelsEngineScreen
import com.example.ui.screens.SharePostSheet
import com.example.ui.screens.UpiCreatorTipSheet
import com.example.ui.screens.UpiVerificationCheckoutSheet
import com.example.ui.screens.UserProfileScreen
import com.example.ui.screens.VibeoQrCodeCardSheet
import com.example.ui.screens.WhoViewedMyProfileSheet
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.liquidGlassPanel
import com.example.ui.viewmodel.VibeoMaxViewModel
import com.example.ui.viewmodel.VibeoTab

object VibeoNavRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val CREATE = "create"
    const val REELS = "reels"
    const val PROFILE = "profile"
    const val DMS = "dms"
    const val SETTINGS = "settings"

    fun fromTab(tab: VibeoTab): String = when (tab) {
        VibeoTab.HOME -> HOME
        VibeoTab.EXPLORE -> EXPLORE
        VibeoTab.CREATE -> CREATE
        VibeoTab.REELS -> REELS
        VibeoTab.PROFILE -> PROFILE
    }

    fun toTabOrNull(route: String?): VibeoTab? = when (route) {
        HOME -> VibeoTab.HOME
        EXPLORE -> VibeoTab.EXPLORE
        CREATE -> VibeoTab.CREATE
        REELS -> VibeoTab.REELS
        PROFILE -> VibeoTab.PROFILE
        else -> null
    }
}

fun NavHostController.navigateSingleTopToTab(tab: VibeoTab) {
    val targetRoute = VibeoNavRoutes.fromTab(tab)
    navigate(targetRoute) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun VibeoMaxNavGraph(
    navController: NavHostController,
    viewModel: VibeoMaxViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val showDmsScreen by viewModel.showDmsScreen.collectAsState()
    val showInstagramSettingsScreen by viewModel.showInstagramSettingsScreen.collectAsState()
    val liquidGlassState by viewModel.liquidGlassState.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val registeredAccounts by viewModel.registeredAccounts.collectAsState()
    val allPosts by viewModel.allPosts.collectAsState()
    val filteredFeedPosts by viewModel.filteredFeedPosts.collectAsState()
    val homeScrollToTopTrigger by viewModel.homeScrollToTopTrigger.collectAsState()
    val reelsList by viewModel.reelsList.collectAsState()
    val stories by viewModel.stories.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val notesList by viewModel.notesList.collectAsState()
    val highlights by viewModel.highlights.collectAsState()
    val profileVisitors by viewModel.profileVisitors.collectAsState()
    val activeChatThreadId by viewModel.activeChatThreadId.collectAsState()
    val editedMessageIds by viewModel.editedMessageIds.collectAsState()
    val pinnedMessageByThread by viewModel.pinnedMessageByThread.collectAsState()
    val chatNicknameByPeer by viewModel.chatNicknameByPeer.collectAsState()
    val isSecretSpaceUnlocked by viewModel.isSecretSpaceUnlocked.collectAsState()
    val selectedNearbyDistrict by viewModel.selectedNearbyDistrict.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val preselectedStudioAudioTag by viewModel.preselectedStudioAudioTag.collectAsState()
    val liveOtaConfig by viewModel.liveOtaConfig.collectAsState()
    val creatorSubscriptionsEnabled by viewModel.creatorSubscriptionsEnabled.collectAsState()
    val prioritizeFavoritesInFeed by viewModel.prioritizeFavoritesInFeed.collectAsState()
    val dailyLimitOption by viewModel.dailyLimitOption.collectAsState()
    val hiddenWordsShield by viewModel.hiddenWordsShield.collectAsState()
    val sensitiveContentLevel by viewModel.sensitiveContentLevel.collectAsState()
    val requestedProfileSubTab by viewModel.requestedProfileSubTab.collectAsState()
    val tasteProfile by viewModel.tasteProfile.collectAsState()
    val aiMusicRecommendationState by viewModel.aiMusicRecommendationState.collectAsState()
    val aiTasteInsightState by viewModel.aiTasteInsightState.collectAsState()
    val lastHiddenPostUndoId by viewModel.lastHiddenPostUndoId.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val hasMoreCloudPosts by viewModel.hasMoreCloudPosts.collectAsState()
    val isLoadingMorePosts by viewModel.isLoadingMorePosts.collectAsState()
    val isLoadingOlderMessages by viewModel.isLoadingOlderMessages.collectAsState()
    val pollVotesByPostId by viewModel.pollVotesByPostId.collectAsState()
    val queuedBackgroundUploads by viewModel.queuedBackgroundUploads.collectAsState()
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsState()
    val preselectedStudioMediaCsv by viewModel.preselectedStudioMediaCsv.collectAsState()
    val preselectedStudioCaption by viewModel.preselectedStudioCaption.collectAsState()
    val preselectedStudioMode by viewModel.preselectedStudioMode.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentNavRoute = navBackStackEntry?.destination?.route ?: VibeoNavRoutes.HOME

    // Track full-screen & modal overlays so background tabs (Reels, Feed, Create) pause immediately when occluded
    val activeStoryIndex by viewModel.activeStoryIndex.collectAsState()
    val viewedPeerProfile by viewModel.viewedPeerProfile.collectAsState()
    val activeAudioPageTitle by viewModel.activeAudioPageTitle.collectAsState()
    val activeCommentsPostId by viewModel.activeCommentsPostId.collectAsState()
    val activeSharePost by viewModel.activeSharePost.collectAsState()
    val activeOptionsPost by viewModel.activeOptionsPost.collectAsState()
    val showNotificationsSheet by viewModel.showNotificationsSheet.collectAsState()
    val showLiquidGlassSheet by viewModel.showLiquidGlassSheet.collectAsState()
    val showCreatorInsightsModal by viewModel.showCreatorInsightsModal.collectAsState()
    val showCloseFriendsModal by viewModel.showCloseFriendsModal.collectAsState()
    val showEditProfileModal by viewModel.showEditProfileModal.collectAsState()
    val showQrCodeModal by viewModel.showQrCodeModal.collectAsState()
    val showNoteComposerModal by viewModel.showNoteComposerModal.collectAsState()
    val showFollowersModalType by viewModel.showFollowersModalType.collectAsState()
    val activeCallState by viewModel.activeCallState.collectAsState()
    val incomingCallInvite by viewModel.incomingCallInvite.collectAsState()
    val showUpiVerificationSheet by viewModel.showUpiVerificationSheet.collectAsState()
    val showProfileCustomizerSheet by viewModel.showProfileCustomizerSheet.collectAsState()
    val showWhoViewedProfileSheet by viewModel.showWhoViewedProfileSheet.collectAsState()
    val tipTargetCreator by viewModel.tipTargetCreator.collectAsState()
    val showSecretSpacePinDialog by viewModel.showSecretSpacePinDialog.collectAsState()

    val isMediaOccluded = activeStoryIndex != null ||
        viewedPeerProfile != null ||
        activeAudioPageTitle != null ||
        activeCommentsPostId != null ||
        activeSharePost != null ||
        activeOptionsPost != null ||
        showNotificationsSheet ||
        showLiquidGlassSheet ||
        showCreatorInsightsModal ||
        showCloseFriendsModal ||
        showEditProfileModal ||
        showQrCodeModal ||
        showNoteComposerModal ||
        showFollowersModalType != null ||
        activeCallState != null ||
        incomingCallInvite != null ||
        showUpiVerificationSheet ||
        showProfileCustomizerSheet ||
        showWhoViewedProfileSheet ||
        tipTargetCreator != null ||
        showSecretSpacePinDialog

    val homeListState = rememberLazyListState()
    LaunchedEffect(homeScrollToTopTrigger) {
        if (homeScrollToTopTrigger > 0) {
            homeListState.animateScrollToItem(0)
        }
    }

    // Stop background music synthesizer when navigating between routes, receiving calls, or when Activity pauses
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE || event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                VibeoPlaybackCoordinator.stopAll()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(selectedTab, showDmsScreen, showInstagramSettingsScreen, currentNavRoute) {
        VibeoPlaybackCoordinator.stopAll()
    }

    LaunchedEffect(activeCallState != null, incomingCallInvite != null) {
        if (activeCallState != null || incomingCallInvite != null) {
            VibeoPlaybackCoordinator.stopAll()
        }
    }

    LaunchedEffect(selectedTab) {
        val currentRoute = navController.currentDestination?.route
        val targetRoute = VibeoNavRoutes.fromTab(selectedTab)
        if (currentRoute != targetRoute && currentRoute != VibeoNavRoutes.DMS && currentRoute != VibeoNavRoutes.SETTINGS) {
            navController.navigateSingleTopToTab(selectedTab)
        }
    }

    LaunchedEffect(showDmsScreen) {
        val currentRoute = navController.currentDestination?.route
        if (showDmsScreen && currentRoute != VibeoNavRoutes.DMS) {
            navController.navigate(VibeoNavRoutes.DMS) {
                launchSingleTop = true
            }
        } else if (!showDmsScreen && currentRoute == VibeoNavRoutes.DMS) {
            navController.popBackStack(VibeoNavRoutes.DMS, inclusive = true)
        }
    }

    LaunchedEffect(showInstagramSettingsScreen) {
        val currentRoute = navController.currentDestination?.route
        if (showInstagramSettingsScreen && currentRoute != VibeoNavRoutes.SETTINGS) {
            navController.navigate(VibeoNavRoutes.SETTINGS) {
                launchSingleTop = true
            }
        } else if (!showInstagramSettingsScreen && currentRoute == VibeoNavRoutes.SETTINGS) {
            navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
        }
    }

    NavHost(
        navController = navController,
        startDestination = VibeoNavRoutes.HOME,
        enterTransition = {
            when (liquidGlassState.performanceMode) {
                com.example.ui.theme.UiPerformanceMode.LITE -> EnterTransition.None
                com.example.ui.theme.UiPerformanceMode.BALANCED,
                com.example.ui.theme.UiPerformanceMode.MAX -> {
                    val tweenOffset: FiniteAnimationSpec<IntOffset> = liquidGlassState.scaledTween(260)
                    val tweenFade: FiniteAnimationSpec<Float> = liquidGlassState.scaledTween(210)
                    val toRoute = targetState.destination.route
                    if (toRoute == VibeoNavRoutes.DMS || toRoute == VibeoNavRoutes.SETTINGS) {
                        slideInHorizontally(animationSpec = tweenOffset) { (it * 0.24f).toInt() } +
                            fadeIn(animationSpec = tweenFade) +
                            scaleIn(initialScale = 0.985f, animationSpec = tweenFade)
                    } else {
                        val fromIdx = VibeoNavRoutes.toTabOrNull(initialState.destination.route)?.ordinal
                        val toIdx = VibeoNavRoutes.toTabOrNull(toRoute)?.ordinal
                        if (fromIdx != null && toIdx != null && fromIdx != toIdx) {
                            val dir = if (toIdx > fromIdx) 1 else -1
                            slideInHorizontally(animationSpec = tweenOffset) { dir * (it * 0.11f).toInt() } +
                                fadeIn(animationSpec = tweenFade) +
                                scaleIn(initialScale = 0.988f, animationSpec = tweenFade)
                        } else {
                            fadeIn(animationSpec = tweenFade) + scaleIn(
                                initialScale = 0.985f,
                                animationSpec = tweenFade
                            )
                        }
                    }
                }
            }
        },
        exitTransition = {
            when (liquidGlassState.performanceMode) {
                com.example.ui.theme.UiPerformanceMode.LITE -> ExitTransition.None
                com.example.ui.theme.UiPerformanceMode.BALANCED,
                com.example.ui.theme.UiPerformanceMode.MAX -> {
                    val tweenOffset: FiniteAnimationSpec<IntOffset> = liquidGlassState.scaledTween(230)
                    val tweenFade: FiniteAnimationSpec<Float> = liquidGlassState.scaledTween(175)
                    val toRoute = targetState.destination.route
                    if (toRoute == VibeoNavRoutes.DMS || toRoute == VibeoNavRoutes.SETTINGS) {
                        slideOutHorizontally(animationSpec = tweenOffset) { -(it * 0.10f).toInt() } +
                            fadeOut(animationSpec = tweenFade)
                    } else {
                        val fromIdx = VibeoNavRoutes.toTabOrNull(initialState.destination.route)?.ordinal
                        val toIdx = VibeoNavRoutes.toTabOrNull(toRoute)?.ordinal
                        if (fromIdx != null && toIdx != null && fromIdx != toIdx) {
                            val dir = if (toIdx > fromIdx) -1 else 1
                            slideOutHorizontally(animationSpec = tweenOffset) { dir * (it * 0.08f).toInt() } +
                                fadeOut(animationSpec = tweenFade)
                        } else {
                            fadeOut(animationSpec = tweenFade)
                        }
                    }
                }
            }
        },
        popEnterTransition = {
            when (liquidGlassState.performanceMode) {
                com.example.ui.theme.UiPerformanceMode.LITE -> EnterTransition.None
                com.example.ui.theme.UiPerformanceMode.BALANCED,
                com.example.ui.theme.UiPerformanceMode.MAX -> {
                    val tweenOffset: FiniteAnimationSpec<IntOffset> = liquidGlassState.scaledTween(250)
                    val tweenFade: FiniteAnimationSpec<Float> = liquidGlassState.scaledTween(200)
                    val fromRoute = initialState.destination.route
                    if (fromRoute == VibeoNavRoutes.DMS || fromRoute == VibeoNavRoutes.SETTINGS) {
                        slideInHorizontally(animationSpec = tweenOffset) { -(it * 0.11f).toInt() } +
                            fadeIn(animationSpec = tweenFade) +
                            scaleIn(initialScale = 0.988f, animationSpec = tweenFade)
                    } else {
                        val fromIdx = VibeoNavRoutes.toTabOrNull(fromRoute)?.ordinal
                        val toIdx = VibeoNavRoutes.toTabOrNull(targetState.destination.route)?.ordinal
                        if (fromIdx != null && toIdx != null && fromIdx != toIdx) {
                            val dir = if (toIdx > fromIdx) 1 else -1
                            slideInHorizontally(animationSpec = tweenOffset) { dir * (it * 0.11f).toInt() } +
                                fadeIn(animationSpec = tweenFade)
                        } else {
                            fadeIn(animationSpec = tweenFade) + scaleIn(
                                initialScale = 0.988f,
                                animationSpec = tweenFade
                            )
                        }
                    }
                }
            }
        },
        popExitTransition = {
            when (liquidGlassState.performanceMode) {
                com.example.ui.theme.UiPerformanceMode.LITE -> ExitTransition.None
                com.example.ui.theme.UiPerformanceMode.BALANCED,
                com.example.ui.theme.UiPerformanceMode.MAX -> {
                    val tweenOffset: FiniteAnimationSpec<IntOffset> = liquidGlassState.scaledTween(220)
                    val tweenFade: FiniteAnimationSpec<Float> = liquidGlassState.scaledTween(170)
                    val fromRoute = initialState.destination.route
                    if (fromRoute == VibeoNavRoutes.DMS || fromRoute == VibeoNavRoutes.SETTINGS) {
                        slideOutHorizontally(animationSpec = tweenOffset) { (it * 0.24f).toInt() } +
                            fadeOut(animationSpec = tweenFade)
                    } else {
                        val fromIdx = VibeoNavRoutes.toTabOrNull(fromRoute)?.ordinal
                        val toIdx = VibeoNavRoutes.toTabOrNull(targetState.destination.route)?.ordinal
                        if (fromIdx != null && toIdx != null && fromIdx != toIdx) {
                            val dir = if (toIdx > fromIdx) -1 else 1
                            slideOutHorizontally(animationSpec = tweenOffset) { dir * (it * 0.08f).toInt() } +
                                fadeOut(animationSpec = tweenFade)
                        } else {
                            fadeOut(animationSpec = tweenFade)
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) {
        composable(VibeoNavRoutes.HOME) {
            val isHomeActive = currentNavRoute == VibeoNavRoutes.HOME && !isMediaOccluded
            CompositionLocalProvider(
                LocalMediaPlaybackActive provides isHomeActive,
                com.example.ui.components.LocalVibeoLanguage provides appLanguage
            ) {
                HomeFeedScreen(
                    listState = homeListState,
                    userProfile = userProfile,
                    stories = stories,
                    posts = filteredFeedPosts,
                    suggestedAccounts = registeredAccounts.filter {
                        !it.username.equals(userProfile.username, ignoreCase = true)
                    },
                    isFollowingAccount = viewModel::isFollowingUser,
                    onToggleFollowAccount = { acc -> viewModel.toggleFollowUserAccount(acc.username) },
                    onOpenYourStoryOrUpload = {
                        val myStoryIdx = stories.indexOfFirst {
                            it.creatorUsername.equals(userProfile.username, ignoreCase = true)
                        }
                        if (myStoryIdx >= 0) {
                            viewModel.openStoryAt(myStoryIdx)
                        } else {
                            viewModel.selectTab(VibeoTab.CREATE)
                            navController.navigateSingleTopToTab(VibeoTab.CREATE)
                        }
                    },
                    onOpenStoryAt = { idx -> viewModel.openStoryAt(idx) },
                    onLikePost = { post, force -> viewModel.togglePostLike(post, force) },
                    onSavePost = viewModel::togglePostSave,
                    onFollowCreator = viewModel::toggleFollowCreator,
                    onOpenComments = { post -> viewModel.openCommentsForPost(post.id) },
                    onOpenShare = viewModel::openShareSheet,
                    onOpenOptions = viewModel::openPostOptions,
                    onOpenCreatorProfile = {
                        viewModel.selectTab(VibeoTab.PROFILE)
                        navController.navigateSingleTopToTab(VibeoTab.PROFILE)
                    },
                    onOpenPeerByUsername = viewModel::openPeerProfileByUsername,
                    onSendGiftStars = viewModel::sendGiftStarsToPost,
                    onOpenUpiTipForPost = viewModel::openUpiTipForPost,
                    onOpenAudioPage = { audioTitle -> viewModel.openAudioPage(audioTitle) },
                    postPollVotes = pollVotesByPostId,
                    onVotePostPoll = viewModel::voteReelOrPostPoll,
                    onRefreshFeed = viewModel::refreshFeed,
                    lastHiddenPostUndoId = lastHiddenPostUndoId,
                    onUndoNotInterested = viewModel::undoNotInterested,
                    onDismissNotInterestedUndo = viewModel::dismissNotInterestedUndo,
                    hasMorePosts = hasMoreCloudPosts,
                    isLoadingMorePosts = isLoadingMorePosts,
                    onLoadMorePosts = { viewModel.loadMoreFeedPosts() },
                    currentLanguage = appLanguage,
                    onSelectLanguage = viewModel::updateAppLanguage,
                    onOpenOnboardingSetup = { viewModel.openOnboardingWizard(true) },
                    queuedUploads = queuedBackgroundUploads,
                    isNetworkOnline = isNetworkOnline,
                    onRetrySyncQueuedUploads = viewModel::flushQueuedBackgroundUploads,
                    onRemoveQueuedUpload = viewModel::removeQueuedBackgroundUpload
                )
            }
        }

        composable(VibeoNavRoutes.EXPLORE) {
            val isExploreActive = currentNavRoute == VibeoNavRoutes.EXPLORE && !isMediaOccluded
            CompositionLocalProvider(LocalMediaPlaybackActive provides isExploreActive) {
                ExploreScreen(
                    posts = allPosts,
                    registeredAccounts = registeredAccounts,
                    currentUsername = userProfile.username,
                    selectedNearbyDistrict = selectedNearbyDistrict,
                    onSelectNearbyDistrict = viewModel::updateNearbyDistrict,
                    recentSearches = recentSearches,
                    onAddRecentSearch = viewModel::addRecentSearch,
                    onRemoveRecentSearch = viewModel::removeRecentSearch,
                    onLikePost = { post, force -> viewModel.togglePostLike(post, force) },
                    onSavePost = viewModel::togglePostSave,
                    onOpenComments = { post -> viewModel.openCommentsForPost(post.id) },
                    onOpenShare = viewModel::openShareSheet,
                    onOpenPostOptions = viewModel::openPostOptions,
                    onOpenCreateStudio = {
                        viewModel.selectTab(VibeoTab.CREATE)
                        navController.navigateSingleTopToTab(VibeoTab.CREATE)
                    },
                    onMessageAccount = { acc -> viewModel.startNewChatWithUsername(acc.username) },
                    onViewPeerProfile = viewModel::openPeerProfileSheet,
                    onOpenAudioPage = { audioTitle -> viewModel.openAudioPage(audioTitle) },
                    isFollowingAccount = viewModel::isFollowingUser,
                    onToggleFollowAccount = { acc -> viewModel.toggleFollowUserAccount(acc.username) },
                    tasteProfile = tasteProfile,
                    onRecordAudioTaste = viewModel::recordAudioTaste
                )
            }
        }

        composable(VibeoNavRoutes.CREATE) {
            val isCreateActive = currentNavRoute == VibeoNavRoutes.CREATE && !isMediaOccluded
            CompositionLocalProvider(LocalMediaPlaybackActive provides isCreateActive) {
                CreateStudioScreen(
                    preselectedAudioTag = preselectedStudioAudioTag,
                    onPublish = { mode, mediaUrl, caption, location, audio, filter, b, c, s, v, isCf, pollQ, pollA, pollB, qPrompt, tags, collab, isPinned, voiceUrl, musicVol, voiceVol, district ->
                        viewModel.publishFromCreateStudio(
                            mode = mode,
                            mediaUrl = mediaUrl,
                            caption = caption,
                            location = location,
                            audioTitle = audio,
                            filterPreset = filter,
                            brightness = b,
                            contrast = c,
                            saturation = s,
                            vignette = v,
                            isCloseFriendsStory = isCf,
                            pollQuestion = pollQ,
                            pollOptionA = pollA,
                            pollOptionB = pollB,
                            questionStickerPrompt = qPrompt,
                            taggedUsers = tags,
                            collaboratorUsername = collab,
                            isPinned = isPinned,
                            voiceoverAudioUrl = voiceUrl,
                            musicVolume = musicVol,
                            voiceoverVolume = voiceVol,
                            districtOrTehsil = district
                        )
                        val targetTab = if (mode == "REEL") VibeoTab.REELS else VibeoTab.HOME
                        navController.navigateSingleTopToTab(targetTab)
                    },
                    aiMusicState = aiMusicRecommendationState,
                    onRequestAiMusicSuggestions = viewModel::requestSmartMusicSuggestions,
                    onAudioSelectedTaste = viewModel::recordAudioTaste,
                    preselectedMediaCsv = preselectedStudioMediaCsv,
                    preselectedCaption = preselectedStudioCaption,
                    preselectedMode = preselectedStudioMode,
                    onConsumeExternalImport = viewModel::consumeStudioExternalImport,
                    onQueueOfflineUpload = { mode, mediaUrl, caption, location, audio, filter, district, isCf ->
                        viewModel.enqueueBackgroundUpload(
                            mode = mode,
                            mediaUrl = mediaUrl,
                            caption = caption,
                            location = location,
                            audioTitle = audio,
                            filterPreset = filter,
                            districtOrTehsil = district,
                            isCloseFriendsStory = isCf
                        )
                        navController.navigateSingleTopToTab(VibeoTab.HOME)
                    }
                )
            }
        }

        composable(VibeoNavRoutes.REELS) {
            val isReelsActive = currentNavRoute == VibeoNavRoutes.REELS && !isMediaOccluded
            CompositionLocalProvider(LocalMediaPlaybackActive provides isReelsActive) {
                ReelsEngineScreen(
                    reels = reelsList,
                    onLikeReel = { reel, force -> viewModel.togglePostLike(reel, force) },
                    onSaveReel = viewModel::togglePostSave,
                    onFollowCreator = viewModel::toggleFollowCreator,
                    onOpenComments = { reel -> viewModel.openCommentsForPost(reel.id) },
                    onOpenShare = viewModel::openShareSheet,
                    onOpenCreateReel = {
                        viewModel.selectTab(VibeoTab.CREATE)
                        navController.navigateSingleTopToTab(VibeoTab.CREATE)
                    },
                    onOpenPeerByUsername = viewModel::openPeerProfileByUsername,
                    onSendGiftStars = viewModel::sendGiftStarsToPost,
                    onOpenUpiTipForReel = viewModel::openUpiTipForPost,
                    onOpenOptions = viewModel::openPostOptions,
                    onOpenAudioPage = { audioTitle -> viewModel.openAudioPage(audioTitle) },
                    onRecordReelWatch = viewModel::recordReelWatchSignal,
                    reelPollVotes = pollVotesByPostId,
                    onVoteReelPoll = viewModel::voteReelOrPostPoll
                )
            }
        }

        composable(VibeoNavRoutes.PROFILE) {
            val isProfileActive = currentNavRoute == VibeoNavRoutes.PROFILE && !isMediaOccluded
            CompositionLocalProvider(LocalMediaPlaybackActive provides isProfileActive) {
                UserProfileScreen(
                userProfile = userProfile,
                allPosts = allPosts,
                savedPosts = allPosts.filter { it.isSaved },
                highlights = highlights,
                visitorsCount = profileVisitors.size,
                isCurrentUser = true,
                requestedSubTab = requestedProfileSubTab,
                onConsumeRequestedSubTab = viewModel::consumeRequestedProfileSubTab,
                onOpenCreateStudio = {
                    viewModel.selectTab(VibeoTab.CREATE)
                    navController.navigateSingleTopToTab(VibeoTab.CREATE)
                },
                onOpenInstagramSettings = {
                    viewModel.openInstagramSettings(true)
                    navController.navigate(VibeoNavRoutes.SETTINGS) { launchSingleTop = true }
                },
                onOpenLiquidGlassControl = { viewModel.openLiquidGlassSheet(true) },
                onOpenEditProfile = { viewModel.setShowEditProfileModal(true) },
                onOpenProfileCustomizer = { viewModel.openProfileCustomizerSheet(true) },
                onOpenWhoViewedProfile = { viewModel.openWhoViewedProfileSheet(true) },
                onOpenUpiVerification = { viewModel.openUpiVerificationSheet(true) },
                onOpenQrCodeModal = { viewModel.setShowQrCodeModal(true) },
                onOpenCreatorInsights = { viewModel.setShowCreatorInsightsModal(true) },
                onOpenCloseFriendsManager = { viewModel.setShowCloseFriendsModal(true) },
                onOpenFollowersModal = { type -> viewModel.setShowFollowersModalType(type) },
                onOpenNoteComposer = { viewModel.openNoteComposer(true) },
                onOpenStoryViewer = {
                    val myStoryIdx = stories.indexOfFirst {
                        it.creatorUsername.equals(userProfile.username, ignoreCase = true)
                    }
                    if (myStoryIdx >= 0) {
                        viewModel.openStoryAt(myStoryIdx)
                    } else {
                        viewModel.selectTab(VibeoTab.CREATE)
                        navController.navigateSingleTopToTab(VibeoTab.CREATE)
                    }
                },
                onOpenPostOptions = viewModel::openPostOptions,
                onLikePost = { post, force -> viewModel.togglePostLike(post, force) },
                onSavePost = viewModel::togglePostSave,
                onOpenComments = { post -> viewModel.openCommentsForPost(post.id) },
                onOpenShare = viewModel::openShareSheet,
                onSendGiftStars = viewModel::sendGiftStarsToPost,
                onOpenUpiTipForCreator = viewModel::openUpiTipSheet,
                onOpenUpiTipForPost = viewModel::openUpiTipForPost,
                onOpenAudioPage = { audioTitle -> viewModel.openAudioPage(audioTitle) },
                onAddHighlight = viewModel::addStoryHighlight,
                onSignOut = onSignOut
                )
            }
        }

        composable(VibeoNavRoutes.DMS) {
            val typingPeersByThread by viewModel.typingPeersByThread.collectAsState()
            val isDmsMediaActive = currentNavRoute == VibeoNavRoutes.DMS &&
                activeCallState == null &&
                incomingCallInvite == null
            CompositionLocalProvider(LocalMediaPlaybackActive provides isDmsMediaActive) {
                DirectMessagesScreen(
                currentUserId = viewModel.currentUserId,
                userProfile = userProfile,
                registeredAccounts = registeredAccounts,
                notes = notesList,
                messages = messages,
                reels = reelsList,
                isSecretSpaceUnlocked = isSecretSpaceUnlocked,
                onToggleSecretSpaceLock = {
                    if (isSecretSpaceUnlocked) {
                        viewModel.lockSecretSpace()
                    } else {
                        viewModel.openSecretSpaceGesture()
                    }
                },
                onTriggerScreenshotAlert = viewModel::triggerScreenshotProtectionAlert,
                activeThreadId = activeChatThreadId,
                onBackFromInbox = {
                    viewModel.openDmsScreen(false)
                    navController.popBackStack(VibeoNavRoutes.DMS, inclusive = true)
                },
                onOpenThread = viewModel::openChatThread,
                onOpenNoteComposer = { viewModel.openNoteComposer(true) },
                onSendMessage = { threadId, peerUsername, peerFullName, peerAvatar, text, mediaUrl, voiceDurationSec, replyToText ->
                    viewModel.sendChatMessage(
                        threadId = threadId,
                        peerUsername = peerUsername,
                        peerFullName = peerFullName,
                        peerAvatar = peerAvatar,
                        text = text,
                        mediaUrl = mediaUrl,
                        voiceDurationSec = voiceDurationSec,
                        replyToText = replyToText
                    )
                },
                editedMessageIds = editedMessageIds,
                pinnedMessageByThread = pinnedMessageByThread,
                chatNicknameByPeer = chatNicknameByPeer,
                onReactMessage = viewModel::reactToMessage,
                onEditMessage = viewModel::editChatMessage,
                onTogglePinMessage = viewModel::togglePinChatMessage,
                onSaveNickname = viewModel::saveChatNickname,
                onDeleteMessage = viewModel::deleteChatMessage,
                onAcceptRequest = viewModel::acceptMessageRequest,
                onStartCall = viewModel::startCallSimulator,
                onOpenUpgradePremium = { viewModel.openUpiVerificationSheet(true) },
                typingPeersByThread = typingPeersByThread,
                onTypingChanged = viewModel::updateTypingStatus,
                isLoadingOlderMessages = isLoadingOlderMessages,
                onLoadOlderMessages = viewModel::loadOlderChatMessages
                )
            }
        }

        composable(VibeoNavRoutes.SETTINGS) {
            InstagramSettingsScreen(
                userProfile = userProfile,
                registeredAccounts = registeredAccounts,
                glassState = liquidGlassState,
                liveOtaConfig = liveOtaConfig,
                creatorSubscriptionsEnabled = creatorSubscriptionsEnabled,
                onToggleCreatorSubscriptions = viewModel::updateCreatorSubscriptionsEnabled,
                prioritizeFavoritesInFeed = prioritizeFavoritesInFeed,
                onTogglePrioritizeFavorites = viewModel::updatePrioritizeFavoritesInFeed,
                dailyLimitOption = dailyLimitOption,
                onSelectDailyLimit = viewModel::updateDailyLimitOption,
                hiddenWordsShield = hiddenWordsShield,
                onToggleHiddenWords = viewModel::updateHiddenWordsShield,
                sensitiveContentLevel = sensitiveContentLevel,
                onSelectSensitiveContent = viewModel::updateSensitiveContentLevel,
                onBack = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                },
                onSelectPerformanceMode = viewModel::updatePerformanceMode,
                onToggleDiwaliTheme = viewModel::toggleDiwaliFestiveMode,
                onBroadcastOtaUpdate = { viewModel.broadcastGlobalOtaThemeConfig(showUserToast = true) },
                onBroadcastCustomOtaUpdate = { title, highlightsCsv, couponsCsv, targetVer, updateUrl ->
                    viewModel.broadcastGlobalOtaThemeConfig(
                        showUserToast = true,
                        customReleaseTitle = title,
                        customHighlightsCsv = highlightsCsv,
                        customCouponsCsv = couponsCsv,
                        targetVersionCode = targetVer,
                        customUpdateUrl = updateUrl
                    )
                },
                onCheckLiveOta = { viewModel.checkForLiveOtaUpdates(manualTrigger = true) },
                onSelectThemePreset = viewModel::updateThemePreset,
                onSelectAccentPreset = viewModel::updateAccentPreset,
                onUpdateAnimScale = viewModel::updateAnimScale,
                onUpdateBlurRadius = viewModel::updateBlurRadius,
                onToggleOledBlack = viewModel::toggleOledBlackMode,
                onToggleDataSaver = viewModel::toggleDataSaverMode,
                onUpdateInstagramSetting = viewModel::updateInstagramSetting,
                onOpenEditProfile = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                    viewModel.setShowEditProfileModal(true)
                },
                onOpenProfileCustomizer = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                    viewModel.openProfileCustomizerSheet(true)
                },
                onOpenWhoViewedProfile = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                    viewModel.openWhoViewedProfileSheet(true)
                },
                onOpenSavedCollections = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                    viewModel.openSavedCollectionsInProfile()
                    navController.navigateSingleTopToTab(VibeoTab.PROFILE)
                },
                onOpenUpiVerification = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                    viewModel.openUpiVerificationSheet(true)
                },
                onOpenCloseFriends = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                    viewModel.setShowCloseFriendsModal(true)
                },
                onOpenCreatorInsights = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                    viewModel.setShowCreatorInsightsModal(true)
                },
                onOpenQrCode = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                    viewModel.setShowQrCodeModal(true)
                },
                onOpenNotifications = {
                    viewModel.openInstagramSettings(false)
                    navController.popBackStack(VibeoNavRoutes.SETTINGS, inclusive = true)
                    viewModel.openNotificationsSheet(true)
                },
                onSignOut = {
                    viewModel.openInstagramSettings(false)
                    onSignOut()
                },
                tasteProfile = tasteProfile,
                aiTasteInsightState = aiTasteInsightState,
                onRefreshAiTasteInsights = viewModel::refreshAiTasteInsights,
                onResetRecommendations = viewModel::resetRecommendations,
                blockedUsers = viewModel.blockedUsers.collectAsState().value,
                onUnblockUser = viewModel::unblockUserAccount,
                incomingFollowRequests = viewModel.incomingFollowRequests.collectAsState().value,
                onAcceptFollowRequest = viewModel::acceptFollowRequest,
                onDeclineFollowRequest = viewModel::declineFollowRequest,
                showNotificationPreviews = viewModel.showNotificationPreviews.collectAsState().value,
                onToggleNotificationPreviews = viewModel::setShowNotificationPreviews,
                accountDeletionState = viewModel.accountDeletionState.collectAsState().value,
                onDeleteAccount = {
                    viewModel.deleteMyAccount {
                        viewModel.openInstagramSettings(false)
                        onSignOut()
                    }
                },
                onResetAccountDeletionState = viewModel::resetAccountDeletionState,
                appLanguage = appLanguage,
                onSelectLanguage = viewModel::updateAppLanguage,
                onOpenOnboardingWizard = { viewModel.openOnboardingWizard(true) }
            )
        }
    }
}

@Composable
fun BoxScope.VibeoGlobalModalsHost(
    viewModel: VibeoMaxViewModel
) {
    val liquidGlassState by viewModel.liquidGlassState.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val registeredAccounts by viewModel.registeredAccounts.collectAsState()
    val allPosts by viewModel.allPosts.collectAsState()
    val reelsList by viewModel.reelsList.collectAsState()
    val stories by viewModel.stories.collectAsState()
    val comments by viewModel.comments.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val profileVisitors by viewModel.profileVisitors.collectAsState()
    val showLiquidGlassSheet by viewModel.showLiquidGlassSheet.collectAsState()
    val activeCommentsPostId by viewModel.activeCommentsPostId.collectAsState()
    val activeSharePost by viewModel.activeSharePost.collectAsState()
    val activeOptionsPost by viewModel.activeOptionsPost.collectAsState()
    val activeStoryIndex by viewModel.activeStoryIndex.collectAsState()
    val showNotificationsSheet by viewModel.showNotificationsSheet.collectAsState()
    val showCreatorInsightsModal by viewModel.showCreatorInsightsModal.collectAsState()
    val showCloseFriendsModal by viewModel.showCloseFriendsModal.collectAsState()
    val showEditProfileModal by viewModel.showEditProfileModal.collectAsState()
    val showQrCodeModal by viewModel.showQrCodeModal.collectAsState()
    val showNoteComposerModal by viewModel.showNoteComposerModal.collectAsState()
    val showFollowersModalType by viewModel.showFollowersModalType.collectAsState()
    val activeCallState by viewModel.activeCallState.collectAsState()
    val incomingCallInvite by viewModel.incomingCallInvite.collectAsState()
    val localVideoTrack by viewModel.webRtcCallManager.localVideoTrackFlow.collectAsState()
    val remoteVideoTrack by viewModel.webRtcCallManager.remoteVideoTrackFlow.collectAsState()
    val liveMicLevel by viewModel.webRtcCallManager.liveMicLevel.collectAsState()
    val showUpiVerificationSheet by viewModel.showUpiVerificationSheet.collectAsState()
    val showProfileCustomizerSheet by viewModel.showProfileCustomizerSheet.collectAsState()
    val showWhoViewedProfileSheet by viewModel.showWhoViewedProfileSheet.collectAsState()
    val viewedPeerProfile by viewModel.viewedPeerProfile.collectAsState()
    val activeAudioPageTitle by viewModel.activeAudioPageTitle.collectAsState()
    val tipTargetCreator by viewModel.tipTargetCreator.collectAsState()
    val showSecretSpacePinDialog by viewModel.showSecretSpacePinDialog.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val uploadProgressState by viewModel.uploadProgressState.collectAsState()
    val showOnboardingWizard by viewModel.showOnboardingWizard.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()

    if (showOnboardingWizard) {
        com.example.ui.components.VibeoFirstTimeOnboardingDialog(
            currentLanguage = appLanguage,
            selectedDistrict = userProfile.districtOrTehsil,
            suggestedCreators = registeredAccounts.filter {
                !it.username.equals(userProfile.username, ignoreCase = true)
            },
            isFollowingCreator = viewModel::isFollowingUser,
            onSelectLanguage = viewModel::updateAppLanguage,
            onSelectDistrict = viewModel::updateNearbyDistrict,
            onToggleFollowCreator = { peer -> viewModel.toggleFollowUserAccount(peer.username) },
            onCompleteOnboarding = { interests ->
                viewModel.completeOnboardingWizard(appLanguage, userProfile.districtOrTehsil, interests)
            }
        )
    }

    val storyIdx = activeStoryIndex
    if (storyIdx != null) {
        BackHandler { viewModel.openStoryAt(null) }
        val isStoryActive = activeAudioPageTitle == null &&
            activeCallState == null &&
            incomingCallInvite == null &&
            !showNoteComposerModal &&
            activeSharePost == null &&
            activeOptionsPost == null
        CompositionLocalProvider(LocalStoryPlaybackActive provides isStoryActive) {
            FullScreenStoryViewerModal(
                stories = stories,
                initialIndex = storyIdx,
                currentUsername = userProfile.username,
                onClose = { viewModel.openStoryAt(null) },
                onMarkSeen = { story -> viewModel.openStoryAt(stories.indexOf(story).takeIf { it >= 0 }) },
                onToggleLike = viewModel::toggleStoryLike,
                onSendQuickReaction = viewModel::sendStoryQuickReaction,
                onVoteStoryPoll = viewModel::voteOnStoryPoll,
                onOpenAudioPage = { audioTitle -> viewModel.openAudioPage(audioTitle) },
                onDeleteStory = viewModel::deleteStory,
                onAddToHighlight = viewModel::addStoryToHighlight
            )
        }
    }

    val callState = activeCallState
    val incomingInvite = incomingCallInvite
    if (incomingInvite != null && callState == null) {
        BackHandler { viewModel.declineIncomingCall() }
        IncomingCallOverlay(
            invite = incomingInvite,
            onAccept = viewModel::acceptIncomingCall,
            onDecline = viewModel::declineIncomingCall
        )
    }

    if (callState != null) {
        BackHandler(enabled = !callState.isPipMinimized) {
            viewModel.setCallPipMinimized(true)
        }
        CallSimulatorOverlay(
            callState = callState,
            userAvatarUrl = userProfile.avatarUrl,
            reels = reelsList,
            eglContext = viewModel.webRtcCallManager.eglBaseContext,
            localVideoTrack = localVideoTrack,
            remoteVideoTrack = remoteVideoTrack,
            liveMicLevel = liveMicLevel,
            onPermissionsGranted = viewModel::onCallPermissionsUpdated,
            onToggleMute = viewModel::toggleCallMute,
            onToggleSpeaker = viewModel::toggleCallSpeaker,
            onToggleCameraPreview = viewModel::toggleCallCameraPreview,
            onToggleVideoMode = viewModel::toggleCallVideoMode,
            onFlipCamera = viewModel::flipCallCamera,
            onCycleAudioRoute = viewModel::cycleCallAudioRoute,
            onToggleNoiseSuppression = viewModel::toggleCallNoiseSuppression,
            onToggleScreenShare = viewModel::toggleCallScreenShare,
            onToggleWatchParty = viewModel::toggleCallWatchParty,
            onSelectVideoFilter = viewModel::setCallVideoFilter,
            onSetPipMinimized = viewModel::setCallPipMinimized,
            onSendCallEmoji = viewModel::sendCallFloatingEmoji,
            onEndCall = viewModel::endCallSimulator
        )
    }

    val liveOtaConfig by viewModel.liveOtaConfig.collectAsState()
    if (showUpiVerificationSheet) {
        UpiVerificationCheckoutSheet(
            userProfile = userProfile,
            activeCouponsCsv = liveOtaConfig.activeCouponsCsv,
            onVerifyUtr = viewModel::verifyBadgeWithUpiUtr,
            onShowToast = viewModel::showToast,
            onDismiss = { viewModel.openUpiVerificationSheet(false) },
            onVerifyUtrWithResponse = { txRef, plan, rawResponse ->
                viewModel.verifyBadgeWithUpiUtr(txRef, plan, rawResponse)
            }
        )
    }

    if (showProfileCustomizerSheet) {
        ProfileUiCustomizerSheet(
            userProfile = userProfile,
            onSaveCustomization = viewModel::updateProfileUiCustomization,
            onOpenNoteComposer = { viewModel.openNoteComposer(true) },
            onOpenUpgradePremium = {
                viewModel.openProfileCustomizerSheet(false)
                viewModel.openUpiVerificationSheet(true)
            },
            onDismiss = { viewModel.openProfileCustomizerSheet(false) }
        )
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    if (showWhoViewedProfileSheet) {
        WhoViewedMyProfileSheet(
            visitors = profileVisitors,
            registeredAccounts = registeredAccounts,
            currentUsername = userProfile.username,
            onOpenVisitorProfile = viewModel::openPeerProfileByUsername,
            onMessageVisitor = { handle -> viewModel.startNewChatWithUsername(handle) },
            onDismiss = { viewModel.openWhoViewedProfileSheet(false) }
        )
    }

    val peerToInspect = viewedPeerProfile
    if (peerToInspect != null) {
        BackHandler { viewModel.openPeerProfileSheet(null) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            UserProfileScreen(
                userProfile = peerToInspect,
                allPosts = allPosts.filter {
                    it.creatorUsername.equals(peerToInspect.username, ignoreCase = true) ||
                        it.collaboratorUsername.equals(peerToInspect.username, ignoreCase = true)
                },
                savedPosts = emptyList(),
                highlights = emptyList(),
                visitorsCount = 0,
                isCurrentUser = false,
                isFollowing = viewModel.isFollowingUser(peerToInspect.username),
                onToggleFollow = { viewModel.toggleFollowUserAccount(peerToInspect.username) },
                onMessageUser = {
                    viewModel.startNewChatWithUsername(peerToInspect.username)
                    viewModel.openPeerProfileSheet(null)
                },
                onBack = { viewModel.openPeerProfileSheet(null) },
                onOpenQrCodeModal = { viewModel.setShowQrCodeModal(true) },
                onOpenStoryViewer = {
                    val peerStoryIdx = stories.indexOfFirst {
                        it.creatorUsername.equals(peerToInspect.username, ignoreCase = true)
                    }
                    if (peerStoryIdx >= 0) {
                        viewModel.openStoryAt(peerStoryIdx)
                    } else {
                        viewModel.showToast("@${peerToInspect.username} has no active story right now")
                    }
                },
                onOpenPostOptions = viewModel::openPostOptions,
                onLikePost = { post, force -> viewModel.togglePostLike(post, force) },
                onSavePost = viewModel::togglePostSave,
                onOpenComments = { post -> viewModel.openCommentsForPost(post.id) },
                onOpenShare = viewModel::openShareSheet,
                onSendGiftStars = viewModel::sendGiftStarsToPost,
                onOpenUpiTipForCreator = viewModel::openUpiTipSheet,
                onOpenUpiTipForPost = viewModel::openUpiTipForPost,
                onOpenAudioPage = { audioTitle -> viewModel.openAudioPage(audioTitle) }
            )
        }
    }

    val audioTitleToInspect = activeAudioPageTitle
    if (audioTitleToInspect != null) {
        SongAudioPageSheet(
            audioTitle = audioTitleToInspect,
            allPosts = allPosts,
            onUseAudioInReel = viewModel::useAudioInReel,
            onUseAudioInNote = viewModel::useAudioInNote,
            onOpenPostFromAudio = { post ->
                viewModel.openAudioPage(null)
                viewModel.selectTab(if (post.mediaType == "REEL") VibeoTab.REELS else VibeoTab.HOME)
                viewModel.showToast("Opening @${post.creatorUsername}'s ${if (post.mediaType == "REEL") "Reel" else "Post"} 🎬")
            },
            onDismiss = { viewModel.openAudioPage(null) }
        )
    }

    if (showLiquidGlassSheet) {
        LiquidGlassControlCenterSheet(
            glassState = liquidGlassState,
            isPremiumMax = userProfile.isPremiumMax,
            onSelectPerformanceMode = viewModel::updatePerformanceMode,
            onUpdateAnimScale = viewModel::updateAnimScale,
            onUpdateBlurRadius = viewModel::updateBlurRadius,
            onToggleOledBlack = viewModel::toggleOledBlackMode,
            onToggleDataSaver = viewModel::toggleDataSaverMode,
            onOpenUpgradePremium = {
                viewModel.openLiquidGlassSheet(false)
                viewModel.openUpiVerificationSheet(true)
            },
            onDismiss = { viewModel.openLiquidGlassSheet(false) }
        )
    }

    val commentsPost = allPosts.find { it.id == activeCommentsPostId }
    if (commentsPost != null) {
        CommentsDrawerSheet(
            post = commentsPost,
            comments = comments,
            currentUsername = userProfile.username,
            onAddComment = { text, replyTo -> viewModel.submitComment(commentsPost, text, replyTo) },
            onToggleCommentLike = viewModel::toggleCommentLike,
            onToggleCommentPin = viewModel::togglePinComment,
            onDeleteComment = viewModel::deleteComment,
            onOpenPeerByUsername = viewModel::openPeerProfileByUsername,
            onDismiss = { viewModel.openCommentsForPost(null) }
        )
    }

    val sharePost = activeSharePost
    if (sharePost != null) {
        SharePostSheet(
            post = sharePost,
            registeredAccounts = registeredAccounts,
            currentUsername = userProfile.username,
            onSendToDm = { handle, name, avatar ->
                viewModel.sharePostToDm(sharePost, handle, name, avatar)
            },
            onAddToStory = { viewModel.sharePostToStory(sharePost) },
            onCopyLink = {
                try {
                    val cb = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cb.setPrimaryClip(
                        android.content.ClipData.newPlainText(
                            "Vibeo Post Link",
                            "https://vibeomax.app/p/${sharePost.id}"
                        )
                    )
                } catch (_: Exception) {}
                viewModel.openShareSheet(null)
                viewModel.showToast("Link copied to clipboard 🔗")
            },
            onDismiss = { viewModel.openShareSheet(null) }
        )
    }

    val optionsPost = activeOptionsPost
    if (optionsPost != null) {
        PostOptionsBottomSheet(
            post = optionsPost,
            currentUsername = userProfile.username,
            onSave = { viewModel.togglePostSave(optionsPost) },
            onToggleFavorite = { viewModel.toggleFavoriteCreator(optionsPost) },
            onToggleFollow = { viewModel.toggleFollowCreator(optionsPost) },
            onTogglePin = { viewModel.togglePinPost(optionsPost) },
            onEditCaption = { newCaption -> viewModel.editPostCaption(optionsPost, newCaption) },
            onSendGiftStars = { viewModel.sendGiftStarsToPost(optionsPost) },
            onDeletePost = { viewModel.deletePost(optionsPost) },
            onOpenQr = { viewModel.setShowQrCodeModal(true) },
            onCopyLink = {
                try {
                    val cb = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cb.setPrimaryClip(
                        android.content.ClipData.newPlainText(
                            "Vibeo Post Link",
                            "https://vibeomax.app/p/${optionsPost.id}"
                        )
                    )
                } catch (_: Exception) {}
                viewModel.showToast("Post link copied 🔗")
            },
            onNotInterested = { viewModel.markPostNotInterested(optionsPost) },
            onBlockCreator = { viewModel.blockUserAccount(optionsPost.userId, optionsPost.creatorUsername) },
            onRestrictCreator = { viewModel.restrictUserAccount(optionsPost.userId, optionsPost.creatorUsername) },
            onReportWithReason = { reason ->
                viewModel.submitSafetyReport(
                    targetType = "POST",
                    targetId = optionsPost.id,
                    targetUid = optionsPost.userId,
                    targetUsername = optionsPost.creatorUsername,
                    reason = reason
                )
            },
            onReport = {
                viewModel.submitSafetyReport(
                    targetType = "POST",
                    targetId = optionsPost.id,
                    targetUid = optionsPost.userId,
                    targetUsername = optionsPost.creatorUsername,
                    reason = "OTHER"
                )
            },
            onDismiss = { viewModel.openPostOptions(null) }
        )
    }

    if (showNotificationsSheet) {
        NotificationsActivitySheet(
            notifications = notifications,
            onToggleFollowBack = viewModel::toggleNotificationFollowBack,
            onOpenPeerByUsername = viewModel::openPeerProfileByUsername,
            onDismiss = { viewModel.openNotificationsSheet(false) }
        )
    }

    if (showCreatorInsightsModal) {
        CreatorInsightsAnalyticsSheet(
            userProfile = userProfile,
            posts = allPosts.filter { it.creatorUsername.equals(userProfile.username, ignoreCase = true) },
            onDismiss = { viewModel.setShowCreatorInsightsModal(false) }
        )
    }

    if (showCloseFriendsModal) {
        CloseFriendsManagerSheet(
            userProfile = userProfile,
            onToggleMember = viewModel::toggleCloseFriendMember,
            onDismiss = { viewModel.setShowCloseFriendsModal(false) }
        )
    }

    if (showEditProfileModal) {
        EditProfileModalSheet(
            userProfile = userProfile,
            onSave = viewModel::saveProfileEdits,
            onOpenUpgradePremium = {
                viewModel.setShowEditProfileModal(false)
                viewModel.openUpiVerificationSheet(true)
            },
            onDismiss = { viewModel.setShowEditProfileModal(false) }
        )
    }

    if (showQrCodeModal) {
        VibeoQrCodeCardSheet(
            username = userProfile.username,
            fullName = userProfile.fullName,
            onOpenPeerByUsername = viewModel::openPeerProfileByUsername,
            onDismiss = { viewModel.setShowQrCodeModal(false) }
        )
    }

    if (showNoteComposerModal) {
        NoteComposerModalSheet(
            currentNote = userProfile.noteText,
            currentMusic = userProfile.noteMusic,
            currentVoiceDurationSec = userProfile.noteVoiceDurationSec,
            onSaveNote = viewModel::saveUserNote,
            onDismiss = { viewModel.openNoteComposer(false) }
        )
    }

    val tipCreator = tipTargetCreator
    if (tipCreator != null) {
        UpiCreatorTipSheet(
            creator = tipCreator,
            onTipCompleted = { amt, note -> viewModel.completeUpiTip(amt, note) },
            onDismiss = { viewModel.openUpiTipSheet(null) },
            onTipCompletedWithResult = { amt, note, rawResp, ref ->
                viewModel.completeUpiTip(amt, note, rawResp, ref)
            }
        )
    }

    if (showSecretSpacePinDialog) {
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        val hasPin = remember(showSecretSpacePinDialog) { viewModel.hasConfiguredSecretSpacePin() }
        val biometricEnabled = remember(showSecretSpacePinDialog) {
            com.example.ui.components.VibeoBiometricAuthHelper.isBiometricVaultEnabled(context)
        }
        val deviceCredentialLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                viewModel.unlockSecretSpaceWithBiometric()
            } else {
                pinError = "Device biometric/credential canceled. Enter Vault PIN."
            }
        }
        Dialog(onDismissRequest = viewModel::dismissSecretSpacePinDialog) {
            Column(
                modifier = Modifier
                    .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.25f)
                    .padding(22.dp)
                    .testTag("secret_space_pin_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🕵️ Disappearing Secret Space",
                    style = MaterialTheme.typography.headlineSmall,
                    color = liquidGlassState.primaryTextColor,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (hasPin) {
                        "Enter your Vault PIN or use Biometric Fingerprint/Face Unlock to access Secret Chats."
                    } else {
                        "Create a 4–8 digit Vault PIN (cannot be 0000) to protect your Secret Chats."
                    },
                    color = liquidGlassState.secondaryTextColor,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { next ->
                        pinInput = next.filter { it.isDigit() }.take(8)
                        pinError = null
                    },
                    label = { Text(if (hasPin) "Vault PIN" else "Create 4–8 Digit Vault PIN") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                    ),
                    modifier = Modifier.testTag("secret_space_pin_input")
                )
                if (!pinError.isNullOrBlank()) {
                    Text(
                        text = pinError.orEmpty(),
                        color = com.example.ui.theme.HeartRed,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (biometricEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(VerifiedBlue.copy(alpha = 0.2f))
                            .border(1.dp, VerifiedBlue, RoundedCornerShape(12.dp))
                            .clickable {
                                val confirmIntent = com.example.ui.components.VibeoBiometricAuthHelper
                                    .createDeviceCredentialConfirmIntent(context)
                                if (confirmIntent != null) {
                                    deviceCredentialLauncher.launch(confirmIntent)
                                } else {
                                    viewModel.unlockSecretSpaceWithBiometric()
                                }
                            }
                            .padding(vertical = 9.dp)
                            .testTag("secret_space_biometric_unlock_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🫆 Unlock with Biometric / Device Keyguard",
                            color = VerifiedBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = viewModel::dismissSecretSpacePinDialog) {
                        Text("Cancel", color = liquidGlassState.secondaryTextColor)
                    }
                    Button(
                        onClick = {
                            if (pinInput.length < 4 || pinInput == "0000") {
                                pinError = "Enter a valid 4–8 digit PIN (cannot be 0000)."
                            } else if (!viewModel.unlockSecretSpaceWithPin(pinInput)) {
                                pinError = "Incorrect Vault PIN or locked out."
                            }
                        },
                        modifier = Modifier.testTag("secret_space_unlock_button")
                    ) {
                        Text(if (hasPin) "Unlock Vault" else "Save & Unlock", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    val pendingExternalShare by viewModel.pendingExternalShare.collectAsState()
    val activeExternalShare = pendingExternalShare
    if (activeExternalShare != null) {
        com.example.ui.components.VibeoExternalShareImportDialog(
            externalShare = activeExternalShare,
            onImportToStudio = viewModel::importExternalShareToStudio,
            onShareToDirectMessage = viewModel::shareExternalContentToDm,
            onQueueOfflineUpload = { mode, mediaUrisCsv, caption ->
                viewModel.enqueueBackgroundUpload(
                    mode = mode,
                    mediaUrl = mediaUrisCsv,
                    caption = caption
                )
            },
            onDismiss = viewModel::dismissPendingExternalShare
        )
    }

    val followersType = showFollowersModalType
    if (followersType != null) {
        FollowersFollowingModalSheet(
            title = followersType,
            accounts = viewModel.getFollowersOrFollowingProfiles(followersType),
            isFollowingUser = viewModel::isFollowingUser,
            onToggleFollowUser = viewModel::toggleFollowUserAccount,
            onOpenPeerByUsername = viewModel::openPeerProfileByUsername,
            onMessageUser = { handle ->
                viewModel.setShowFollowersModalType(null)
                viewModel.startNewChatWithUsername(handle)
            },
            onDismiss = { viewModel.setShowFollowersModalType(null) }
        )
    }

    val activeUpload = uploadProgressState
    AnimatedVisibility(
        visible = activeUpload != null,
        enter = when (liquidGlassState.performanceMode) {
            com.example.ui.theme.UiPerformanceMode.LITE -> EnterTransition.None
            com.example.ui.theme.UiPerformanceMode.BALANCED -> fadeIn(tween(140))
            com.example.ui.theme.UiPerformanceMode.MAX -> {
                slideInVertically(animationSpec = liquidGlassState.scaledTween(240)) { -it / 2 } +
                    fadeIn(liquidGlassState.scaledTween(200))
            }
        },
        exit = when (liquidGlassState.performanceMode) {
            com.example.ui.theme.UiPerformanceMode.LITE -> ExitTransition.None
            com.example.ui.theme.UiPerformanceMode.BALANCED -> fadeOut(tween(110))
            com.example.ui.theme.UiPerformanceMode.MAX -> {
                slideOutVertically(animationSpec = liquidGlassState.scaledTween(180)) { -it / 2 } +
                    fadeOut(liquidGlassState.scaledTween(160))
            }
        },
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 56.dp, start = 16.dp, end = 16.dp)
    ) {
        if (activeUpload != null) {
            val accentBarColor = if (activeUpload.isCompleted) Color(0xFF10B981) else VerifiedBlue
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 20.dp, extraAlpha = 0.36f)
                    .border(1.dp, accentBarColor.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                    .clickable { viewModel.dismissUploadProgressOverlay() }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("global_upload_progress_overlay"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (activeUpload.mediaPreviewUrl.isNotBlank()) {
                        AsyncImage(
                            model = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(
                                activeUpload.mediaPreviewUrl
                            ),
                            contentDescription = "Uploading Media Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, accentBarColor, RoundedCornerShape(10.dp))
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeUpload.isCompleted) {
                                "✅ ${activeUpload.modeLabel} Uploaded (100%)"
                            } else {
                                "🚀 Uploading ${activeUpload.modeLabel} • ${activeUpload.progressPercent}%"
                            },
                            color = liquidGlassState.primaryTextColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = activeUpload.statusMessage,
                            color = liquidGlassState.secondaryTextColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { (activeUpload.progressPercent / 100f).coerceIn(0.05f, 1f) },
                            color = accentBarColor,
                            trackColor = liquidGlassState.borderColor.copy(alpha = 0.35f),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "${activeUpload.progressPercent}%",
                            color = accentBarColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("upload_progress_percent_text")
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (activeUpload.progressPercent / 100f).coerceIn(0.05f, 1f) },
                    color = accentBarColor,
                    trackColor = liquidGlassState.borderColor.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            kotlinx.coroutines.delay(2900L)
            viewModel.clearToast()
        }
    }

    AnimatedVisibility(
        visible = snackbarMessage != null && uploadProgressState == null,
        enter = when (liquidGlassState.performanceMode) {
            com.example.ui.theme.UiPerformanceMode.LITE -> EnterTransition.None
            com.example.ui.theme.UiPerformanceMode.BALANCED -> fadeIn(tween(140))
            com.example.ui.theme.UiPerformanceMode.MAX -> {
                slideInVertically(animationSpec = liquidGlassState.scaledTween(220)) { -it / 2 } +
                    fadeIn(liquidGlassState.scaledTween(190))
            }
        },
        exit = when (liquidGlassState.performanceMode) {
            com.example.ui.theme.UiPerformanceMode.LITE -> ExitTransition.None
            com.example.ui.theme.UiPerformanceMode.BALANCED -> fadeOut(tween(110))
            com.example.ui.theme.UiPerformanceMode.MAX -> {
                slideOutVertically(animationSpec = liquidGlassState.scaledTween(170)) { -it / 2 } +
                    fadeOut(liquidGlassState.scaledTween(150))
            }
        },
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 68.dp, start = 20.dp, end = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .liquidGlassPanel(cornerRadius = 22.dp, extraAlpha = 0.28f)
                .clickable { viewModel.clearToast() }
                .padding(horizontal = 16.dp, vertical = 9.dp)
                .testTag("global_snackbar_banner")
        ) {
            Text(
                text = snackbarMessage ?: "",
                color = liquidGlassState.primaryTextColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f, fill = false)
            )
            Text(
                text = "✕",
                color = liquidGlassState.secondaryTextColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
