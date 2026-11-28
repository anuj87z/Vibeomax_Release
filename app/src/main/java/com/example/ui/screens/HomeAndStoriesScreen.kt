package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PostItem
import com.example.data.model.StoryItem
import com.example.data.model.UserProfile
import com.example.ui.components.LocalMediaPlaybackActive
import com.example.ui.components.LocalStoryPlaybackActive
import com.example.ui.components.RealMusicSynthesizer
import com.example.ui.components.VibeoMusicCatalog
import com.example.ui.components.VibeoPlaybackCoordinator
import com.example.ui.theme.CloseFriendsGradient
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.ColorGraderEngine
import com.example.ui.theme.HeartRed
import com.example.ui.theme.InstagramStoryGradient
import com.example.ui.theme.LocalBottomDockClearance
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.PostCardBoneSkeleton
import com.example.ui.theme.ProfileBannerPreset
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.SeenStoryBrush
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeoOrange
import com.example.ui.theme.VibeoPink
import com.example.ui.theme.VibeoShimmerAsyncImage
import com.example.ui.theme.iosSpringClickable
import com.example.ui.theme.liquidGlassPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeFeedScreen(
    listState: LazyListState,
    userProfile: UserProfile,
    stories: List<StoryItem>,
    posts: List<PostItem>,
    suggestedAccounts: List<UserProfile> = emptyList(),
    isFollowingAccount: (String) -> Boolean = { false },
    onToggleFollowAccount: (UserProfile) -> Unit = {},
    onOpenYourStoryOrUpload: () -> Unit,
    onOpenStoryAt: (Int) -> Unit,
    onLikePost: (PostItem, Boolean?) -> Unit,
    onSavePost: (PostItem) -> Unit,
    onFollowCreator: (PostItem) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onOpenShare: (PostItem) -> Unit,
    onOpenOptions: (PostItem) -> Unit,
    onOpenCreatorProfile: () -> Unit,
    onOpenPeerByUsername: (String) -> Unit = {},
    onSendGiftStars: (PostItem) -> Unit = {},
    onOpenUpiTipForPost: (PostItem) -> Unit = {},
    onOpenAudioPage: (String) -> Unit = {},
    repostedPostIds: Set<String> = emptySet(),
    postFloatingNotes: Map<String, String> = emptyMap(),
    openCarouselJoinedIds: Set<String> = emptySet(),
    postPollVotes: Map<String, String> = emptyMap(),
    favoriteCreatorHandles: Set<String> = emptySet(),
    onToggleRepost: (PostItem) -> Unit = {},
    onTogglePostNote: (PostItem) -> Unit = {},
    onToggleOpenCarousel: (PostItem) -> Unit = {},
    onVotePostPoll: (PostItem, String) -> Unit = { _, _ -> },
    onToggleFavoriteCreator: (String) -> Unit = {},
    onRefreshFeed: () -> Unit = {},
    lastHiddenPostUndoId: String? = null,
    onUndoNotInterested: () -> Unit = {},
    onDismissNotInterestedUndo: () -> Unit = {},
    hasMorePosts: Boolean = false,
    isLoadingMorePosts: Boolean = false,
    onLoadMorePosts: () -> Unit = {},
    currentLanguage: com.example.ui.components.VibeoAppLanguage = com.example.ui.components.VibeoAppLanguage.ENGLISH,
    onSelectLanguage: (com.example.ui.components.VibeoAppLanguage) -> Unit = {},
    onOpenOnboardingSetup: () -> Unit = {},
    queuedUploads: List<com.example.ui.components.QueuedUploadItem> = emptyList(),
    isNetworkOnline: Boolean = true,
    onRetrySyncQueuedUploads: () -> Unit = {},
    onRemoveQueuedUpload: (String) -> Unit = {}
) {
    val glass = LocalLiquidGlass.current
    val isMediaActive = LocalMediaPlaybackActive.current
    val bottomDockClearance = LocalBottomDockClearance.current
    val pullRefreshScope = rememberCoroutineScope()
    var isInitialFeedSyncing by remember { mutableStateOf(true) }
    var isPullRefreshing by remember { mutableStateOf(false) }
    var activeDirectAudioPostId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(isMediaActive) {
        if (!isMediaActive) {
            activeDirectAudioPostId = null
        }
    }
    LaunchedEffect(posts.size) {
        if (posts.isNotEmpty()) {
            isInitialFeedSyncing = false
        } else {
            delay(500)
            isInitialFeedSyncing = false
        }
    }
    val peerSuggestions = remember(suggestedAccounts, userProfile.username) {
        suggestedAccounts.filter { !it.username.equals(userProfile.username, ignoreCase = true) }
    }
    var selectedQuickChip by remember { mutableStateOf("For You") }
    val displayedPosts = remember(posts, selectedQuickChip, userProfile.username) {
        when (selectedQuickChip) {
            "Following" -> posts.filter {
                it.isFollowingCreator || it.creatorUsername.equals(userProfile.username, ignoreCase = true)
            }
            "Favorites ★" -> posts.filter { it.isFavoriteCreator || it.isPinned }
            "Reels 🎬" -> posts.filter {
                it.mediaType == "REEL" || it.mediaType == "VIDEO" ||
                    com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(it.mediaUrls)
            }
            "Verified ✓" -> posts.filter { it.isCreatorVerified }
            else -> posts
        }
    }
    val displayedPostIds = remember(displayedPosts) {
        displayedPosts.mapTo(HashSet(displayedPosts.size)) { it.id }
    }
    val activeVisibleVideoPostId by remember(listState, displayedPosts, displayedPostIds) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                displayedPosts.firstOrNull()?.id
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                var bestId: String? = null
                var bestDist = Int.MAX_VALUE
                for (i in visibleItems.indices) {
                    val item = visibleItems[i]
                    val key = item.key as? String ?: continue
                    if (key in displayedPostIds) {
                        val itemCenter = item.offset + item.size / 2
                        val dist = abs(itemCenter - viewportCenter)
                        if (dist < bestDist) {
                            bestDist = dist
                            bestId = key
                        }
                    }
                }
                bestId ?: displayedPosts.firstOrNull()?.id
            }
        }
    }

    val pullToRefreshConnection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput &&
                    available.y > 28f &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0 &&
                    !isPullRefreshing
                ) {
                    isPullRefreshing = true
                    onRefreshFeed()
                    pullRefreshScope.launch {
                        delay(750)
                        isPullRefreshing = false
                    }
                }
                return Offset.Zero
            }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomDockClearance + 18.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(glass.backgroundColor)
            .nestedScroll(pullToRefreshConnection)
            .testTag("home_feed_list")
    ) {
        // Clean breathing spacer below Top Header Bar (Scaffold already applies topBar height padding)
        item(key = "top_bar_safe_spacer") {
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Animated Pull-to-Refresh Liquid Glass Indicator (Only runs transition while actively refreshing)
        item(key = "pull_to_refresh_pill") {
            AnimatedVisibility(visible = isPullRefreshing) {
                val refreshRotation by rememberInfiniteTransition(label = "refresh_spin").animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "refresh_deg"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.14f)
                            .border(
                                width = 1.dp,
                                color = if (glass.diwaliFestiveMode) Color(0xFFFFD700) else VibeoPink.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("home_pull_refresh_indicator")
                    ) {
                        Text(
                            text = if (glass.diwaliFestiveMode) "🪔" else "✨",
                            fontSize = 14.sp,
                            modifier = Modifier.graphicsLayer { rotationZ = refreshRotation }
                        )
                        Text(
                            text = if (glass.diwaliFestiveMode) "Refreshing Utsav Feed..." else "Syncing Live Feed...",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor
                        )
                    }
                }
            }
        }

        // Resilient Background Upload Queue Banner (Auto-Syncs Offline Posts & Reels)
        if (queuedUploads.isNotEmpty()) {
            item(key = "background_upload_queue_banner") {
                com.example.ui.components.VibeoBackgroundUploadQueueBanner(
                    queuedItems = queuedUploads,
                    isNetworkOnline = isNetworkOnline,
                    onRetrySyncAll = onRetrySyncQueuedUploads,
                    onRemoveQueuedItem = onRemoveQueuedUpload
                )
            }
        }

        // Horizontal Stories Tray with Comfortable Proportions
        item(key = "stories_tray") {
            StoriesTrayRow(
                userProfile = userProfile,
                stories = stories,
                onOpenYourStoryOrUpload = onOpenYourStoryOrUpload,
                onOpenStoryAt = onOpenStoryAt
            )
        }

        // Live Cross-Account Suggestions Strip (Shows whenever other real IDs exist on the server)
        if (peerSuggestions.isNotEmpty()) {
            item(key = "suggested_creators_strip") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Suggested for You • Live Creators",
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${peerSuggestions.size} active",
                            color = glass.accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(
                            items = peerSuggestions.distinctBy { it.username.lowercase() },
                            key = { it.username.lowercase() },
                            contentType = { "peer_suggestion_card" }
                        ) { peer ->
                            val isFollowing = isFollowingAccount(peer.username)
                            val peerBanner = if (peer.isPremiumMax) {
                                ProfileBannerPreset.fromId(peer.profileBannerPreset)
                            } else {
                                ProfileBannerPreset.MIDNIGHT_SAPPHIRE
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(136.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(glass.elevatedSurfaceColor.copy(alpha = 0.85f))
                                    .border(
                                        width = 1.dp,
                                        color = if (peer.isPremiumMax) Color(0xFFFBBF24).copy(alpha = 0.5f)
                                        else glass.borderColor.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onOpenPeerByUsername(peer.username) }
                                    .padding(12.dp)
                            ) {
                                VibeoShimmerAsyncImage(
                                    model = peer.avatarUrl,
                                    contentDescription = peer.username,
                                    contentScale = ContentScale.Crop,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 2.dp,
                                            brush = peerBanner.brush,
                                            shape = CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = peer.fullName.ifBlank { peer.username },
                                        color = glass.primaryTextColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (peer.isVerified) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = "Verified",
                                            tint = if (peer.isPremiumMax) Color(0xFFFBBF24) else VerifiedBlue,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "@${peer.username}",
                                    color = glass.secondaryTextColor,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isFollowing) glass.surfaceColor
                                            else glass.accentColor
                                        )
                                        .border(
                                            width = if (isFollowing) 1.dp else 0.dp,
                                            color = if (isFollowing) glass.borderColor.copy(alpha = 0.7f) else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onToggleFollowAccount(peer) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isFollowing) "Following" else "Follow",
                                        color = if (isFollowing) glass.primaryTextColor else glass.onAccentColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Instagram Quick Feed Filter Pills Bar (For You ✨ | Following | Favorites ★ | Reels 🎬 | Verified ✓)
        item(key = "instagram_feed_quick_chips") {
            val feedChips = remember { listOf("For You", "Following", "Favorites ★", "Reels 🎬", "Verified ✓") }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = feedChips,
                    key = { it },
                    contentType = { "feed_filter_chip" }
                ) { chip ->
                    val isChipActive = selectedQuickChip == chip
                    val chipBg by animateColorAsState(
                        targetValue = if (isChipActive) glass.primaryTextColor else glass.surfaceColor,
                        animationSpec = glass.scaledTween(180),
                        label = "chip_bg_$chip"
                    )
                    val chipTextColor by animateColorAsState(
                        targetValue = if (isChipActive) glass.backgroundColor else glass.primaryTextColor.copy(alpha = 0.88f),
                        animationSpec = glass.scaledTween(180),
                        label = "chip_txt_$chip"
                    )
                    val chipBorderColor by animateColorAsState(
                        targetValue = if (isChipActive) glass.primaryTextColor else glass.borderColor.copy(alpha = 0.42f),
                        animationSpec = glass.scaledTween(180),
                        label = "chip_border_$chip"
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(chipBg)
                            .border(
                                width = 0.75.dp,
                                color = chipBorderColor,
                                shape = RoundedCornerShape(50)
                            )
                            .iosSpringClickable(pressedScale = 0.93f) { selectedQuickChip = chip }
                            .padding(horizontal = 15.dp, vertical = 6.5.dp)
                            .testTag("home_chip_${chip.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = if (chip == "For You") "For You ✨" else chip,
                            fontSize = 12.sp,
                            fontWeight = if (isChipActive) FontWeight.Bold else FontWeight.Medium,
                            color = chipTextColor
                        )
                    }
                }
                item(key = "home_language_cycle_chip") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(glass.accentColor.copy(alpha = 0.12f))
                            .border(0.75.dp, glass.accentColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .iosSpringClickable(pressedScale = 0.93f) {
                                val next = when (currentLanguage) {
                                    com.example.ui.components.VibeoAppLanguage.ENGLISH -> com.example.ui.components.VibeoAppLanguage.HINDI
                                    com.example.ui.components.VibeoAppLanguage.HINDI -> com.example.ui.components.VibeoAppLanguage.HINGLISH
                                    com.example.ui.components.VibeoAppLanguage.HINGLISH -> com.example.ui.components.VibeoAppLanguage.ENGLISH
                                }
                                onSelectLanguage(next)
                            }
                            .padding(horizontal = 13.dp, vertical = 6.5.dp)
                            .testTag("home_language_cycle_chip")
                    ) {
                        Text(
                            text = "${currentLanguage.flagEmoji} ${currentLanguage.displayName.substringBefore(" ")}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = glass.accentColor
                        )
                    }
                }
                item(key = "home_personalize_wizard_chip") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(glass.surfaceColor)
                            .border(0.75.dp, glass.borderColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .iosSpringClickable(pressedScale = 0.93f) { onOpenOnboardingSetup() }
                            .padding(horizontal = 13.dp, vertical = 6.5.dp)
                            .testTag("home_open_onboarding_chip")
                    ) {
                        Text(
                            text = "🎯 Setup Taste & District",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.primaryTextColor.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // Undo Banner for "Not Interested" Hidden Post
        if (lastHiddenPostUndoId != null) {
            item(key = "not_interested_undo_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .liquidGlassPanel(cornerRadius = 16.dp, extraAlpha = 0.14f)
                        .border(0.8.dp, glass.accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("home_not_interested_undo_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Post hidden • Tuning your For You feed",
                        color = glass.primaryTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(glass.accentColor)
                                .iosSpringClickable { onUndoNotInterested() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("home_undo_not_interested_button")
                        ) {
                            Text(
                                text = "Undo",
                                color = glass.onAccentColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        IconButton(
                            onClick = onDismissNotInterestedUndo,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss undo banner",
                                tint = glass.secondaryTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isInitialFeedSyncing && displayedPosts.isEmpty()) {
            items(2, key = { "bone_skeleton_post_$it" }) {
                PostCardBoneSkeleton()
            }
        } else if (displayedPosts.isEmpty() && posts.isNotEmpty() && selectedQuickChip != "For You") {
            item(key = "empty_filtered_feed_card") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(glass.elevatedSurfaceColor.copy(alpha = 0.85f))
                        .border(0.8.dp, glass.borderColor.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                        .padding(24.dp)
                        .testTag("empty_filtered_feed_card")
                ) {
                    Text(
                        text = "No posts in \"$selectedQuickChip\"",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = glass.primaryTextColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Star favorite creators, follow accounts, or upload Reels to populate this filter.",
                        color = glass.secondaryTextColor,
                        fontSize = 12.5.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(glass.accentColor)
                            .iosSpringClickable { selectedQuickChip = "For You" }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("reset_home_filter_button")
                    ) {
                        Text(
                            text = "Show All Posts",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = glass.onAccentColor
                        )
                    }
                }
            }
        } else if (displayedPosts.isEmpty()) {
            item(key = "empty_feed_welcome") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(glass.elevatedSurfaceColor.copy(alpha = 0.85f))
                        .border(0.8.dp, glass.borderColor.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                        .padding(26.dp)
                        .testTag("empty_home_feed_card")
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(glass.surfaceColor)
                            .border(1.2.dp, glass.accentColor.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Create First Post",
                            tint = glass.accentColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Welcome to Vibeo Max, @${userProfile.username}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = glass.primaryTextColor,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your timeline is 100% genuine — 0 fake posts or pre-loaded reels. Posts & Reels shared by any user on the server appear here automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.secondaryTextColor,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(glass.accentColor)
                                .iosSpringClickable { onOpenYourStoryOrUpload() }
                                .padding(vertical = 12.dp)
                                .testTag("empty_feed_create_post_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Create First Post",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = glass.onAccentColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(glass.surfaceColor)
                                .border(0.8.dp, glass.borderColor.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                                .iosSpringClickable { onOpenYourStoryOrUpload() }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Share First Story",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = glass.primaryTextColor
                            )
                        }
                    }
                }
            }
        } else {
            // Feed Post Cards
            items(
                items = displayedPosts.distinctBy { it.id },
                key = { it.id },
                contentType = { it.mediaType }
            ) { post ->
                val isPostPlaybackActive = isMediaActive && activeVisibleVideoPostId == post.id
                PostCardItem(
                    post = post,
                    currentUserAvatarUrl = userProfile.avatarUrl,
                    onLikePost = { force -> onLikePost(post, force) },
                    onSavePost = { onSavePost(post) },
                    onFollowCreator = { onFollowCreator(post) },
                    onOpenComments = { onOpenComments(post) },
                    onOpenShare = { onOpenShare(post) },
                    onOpenOptions = { onOpenOptions(post) },
                    onOpenCreatorProfile = {
                        if (post.creatorUsername.equals(userProfile.username, ignoreCase = true)) {
                            onOpenCreatorProfile()
                        } else {
                            onOpenPeerByUsername(post.creatorUsername)
                        }
                    },
                    onOpenCollaboratorProfile = { collabHandle ->
                        if (collabHandle.equals(userProfile.username, ignoreCase = true)) {
                            onOpenCreatorProfile()
                        } else {
                            onOpenPeerByUsername(collabHandle)
                        }
                    },
                    onSendGiftStars = { onSendGiftStars(post) },
                    onOpenUpiTip = { onOpenUpiTipForPost(post) },
                    onOpenAudioPage = onOpenAudioPage,
                    isServerReposted = repostedPostIds.contains(post.id),
                    serverPostNote = postFloatingNotes[post.id] ?: "",
                    isServerOpenCarouselJoined = openCarouselJoinedIds.contains(post.id),
                    serverPollVote = postPollVotes[post.id] ?: "",
                    isServerFavoriteCreator = favoriteCreatorHandles.contains(
                        post.creatorUsername.trim().removePrefix("@").lowercase()
                    ) || post.isFavoriteCreator,
                    onToggleRepost = { onToggleRepost(post) },
                    onTogglePostNote = { onTogglePostNote(post) },
                    onToggleOpenCarousel = { onToggleOpenCarousel(post) },
                    onVotePostPoll = { key -> onVotePostPoll(post, key) },
                    onToggleFavoriteCreator = { onToggleFavoriteCreator(post.creatorUsername) },
                    isPlaybackActive = isPostPlaybackActive,
                    isDirectAudioUnmuted = activeDirectAudioPostId == post.id,
                    onToggleDirectAudioUnmuted = {
                        activeDirectAudioPostId = if (activeDirectAudioPostId == post.id) null else post.id
                    }
                )
            }

            // Infinite Scroll Cursor Pagination Footer (startAfterDocument / Load More Cloud Posts)
            item(key = "home_feed_pagination_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(glass.surfaceColor)
                            .border(0.8.dp, glass.borderColor.copy(alpha = 0.65f), RoundedCornerShape(50))
                            .iosSpringClickable { if (!isLoadingMorePosts) onLoadMorePosts() }
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                            .testTag("home_load_more_posts_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isLoadingMorePosts -> "⏳ Loading older cloud posts..."
                                hasMorePosts -> "↻ Load More Posts (Cloud Cursor)"
                                else -> "✓ All caught up • Tap to refresh cloud feed"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasMorePosts) glass.accentColor else glass.secondaryTextColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StoriesTrayRow(
    userProfile: UserProfile,
    stories: List<StoryItem>,
    onOpenYourStoryOrUpload: () -> Unit,
    onOpenStoryAt: (Int) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val groupedPeerStories = remember(stories, userProfile.username) {
        stories
            .filter { !it.creatorUsername.equals(userProfile.username, ignoreCase = true) }
            .groupBy { it.creatorUsername.lowercase() }
            .values
            .toList()
    }
    val hasUnseenPeerStories = remember(groupedPeerStories) {
        groupedPeerStories.any { group -> group.any { !it.isSeen } }
    }
    val ringRotationState: androidx.compose.runtime.State<Float> = if (
        LocalMediaPlaybackActive.current &&
        glass.performanceMode == com.example.ui.theme.UiPerformanceMode.MAX &&
        hasUnseenPeerStories
    ) {
        val ringInfinite = rememberInfiniteTransition(label = "story_ring_spin")
        ringInfinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring_angle"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stories_tray")
        ) {
            // 1. Your Story item with balanced 72dp ring & crisp + badge
            item(key = "your_story") {
                val userStoryIndex = remember(stories, userProfile.username) {
                    stories.indexOfFirst { it.creatorUsername.equals(userProfile.username, ignoreCase = true) }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(74.dp)
                        .iosSpringClickable(pressedScale = 0.92f) {
                            if (userStoryIndex >= 0) onOpenStoryAt(userStoryIndex)
                            else onOpenYourStoryOrUpload()
                        }
                        .testTag("your_story_button")
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (userStoryIndex >= 0) 2.2.dp else 1.2.dp,
                                    brush = if (userStoryIndex >= 0) InstagramStoryGradient else SeenStoryBrush,
                                    shape = CircleShape
                                )
                                .padding(3.5.dp)
                        ) {
                            VibeoShimmerAsyncImage(
                                model = userProfile.avatarUrl,
                                contentDescription = "Your Story",
                                contentScale = ContentScale.Crop,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(VerifiedBlue)
                                .border(2.2.dp, LocalLiquidGlass.current.backgroundColor, CircleShape)
                                .iosSpringClickable(pressedScale = 0.90f) { onOpenYourStoryOrUpload() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Story",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your story",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.5.sp,
                        color = LocalLiquidGlass.current.secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2. Creators' Grouped Stories with Balanced 72dp Rotating Ring
            items(groupedPeerStories, key = { group -> group.first().creatorUsername.lowercase() }) { creatorGroup ->
                val representative = creatorGroup.firstOrNull { !it.isSeen } ?: creatorGroup.first()
                val allSeen = creatorGroup.all { it.isSeen }
                val anyCloseFriends = creatorGroup.any { it.isCloseFriends }
                val firstIndexInAll = stories.indexOfFirst { it.id == representative.id }.coerceAtLeast(0)

                val ringBrush = when {
                    allSeen -> SeenStoryBrush
                    anyCloseFriends -> CloseFriendsGradient
                    else -> InstagramStoryGradient
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(74.dp)
                        .iosSpringClickable(pressedScale = 0.92f) { onOpenStoryAt(firstIndexInAll) }
                        .testTag("story_item_${representative.creatorUsername}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = if (allSeen) 0f else ringRotationState.value
                                }
                                .clip(CircleShape)
                                .border(width = if (allSeen) 1.3.dp else 2.2.dp, brush = ringBrush, shape = CircleShape)
                        )
                        VibeoShimmerAsyncImage(
                            model = representative.creatorAvatar,
                            contentDescription = representative.creatorUsername,
                            contentScale = ContentScale.Crop,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = representative.creatorUsername,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.5.sp,
                        color = if (allSeen) glass.secondaryTextColor else glass.primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.7f else 0.14f))
        )
    }
}

@Composable
fun PostCardItem(
    post: PostItem,
    currentUserAvatarUrl: String = "",
    onLikePost: (Boolean?) -> Unit,
    onSavePost: () -> Unit,
    onFollowCreator: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenCreatorProfile: () -> Unit,
    onOpenCollaboratorProfile: (String) -> Unit = {},
    onSendGiftStars: () -> Unit = {},
    onOpenUpiTip: () -> Unit = {},
    onOpenAudioPage: (String) -> Unit = {},
    isServerReposted: Boolean = false,
    serverPostNote: String = "",
    isServerOpenCarouselJoined: Boolean = false,
    serverPollVote: String = "",
    isServerFavoriteCreator: Boolean = false,
    onToggleRepost: () -> Unit = {},
    onTogglePostNote: () -> Unit = {},
    onToggleOpenCarousel: () -> Unit = {},
    onVotePostPoll: (String) -> Unit = {},
    onToggleFavoriteCreator: () -> Unit = {},
    isPlaybackActive: Boolean = true,
    isDirectAudioUnmuted: Boolean? = null,
    onToggleDirectAudioUnmuted: (() -> Unit)? = null
) {
    val glass = LocalLiquidGlass.current
    val isMediaActive = LocalMediaPlaybackActive.current
    val effectivePlaybackActive = isMediaActive && isPlaybackActive
    val scope = rememberCoroutineScope()
    val mediaList = remember(post.mediaUrls) {
        post.mediaUrlList.ifEmpty { listOf("https://images.unsplash.com/photo-1570168007204-dfb528c6958f?w=900&auto=format&fit=crop&q=80") }
    }
    val pagerState = rememberPagerState(pageCount = { mediaList.size })

    val hasCustomSong = remember(post.audioTitle) {
        post.audioTitle.isNotBlank() && !post.audioTitle.trim().startsWith("Original Audio", ignoreCase = true)
    }
    val resolvedSongTrack = remember(post.audioTitle) {
        VibeoMusicCatalog.resolveTrackByTag(post.audioTitle)
    }
    val activePlayingTrackId by RealMusicSynthesizer.playingTrackId.collectAsState()
    var localVideoDirectAudioUnmuted by remember(post.id) { mutableStateOf(false) }
    val effectiveDirectAudioUnmuted = isDirectAudioUnmuted ?: localVideoDirectAudioUnmuted
    val postOwnerId = remember(post.id) { "post_${post.id}" }

    DisposableEffect(postOwnerId) {
        onDispose {
            VibeoPlaybackCoordinator.releaseOwner(postOwnerId)
        }
    }
    LaunchedEffect(effectivePlaybackActive) {
        if (!effectivePlaybackActive) {
            localVideoDirectAudioUnmuted = false
            VibeoPlaybackCoordinator.releaseOwner(postOwnerId)
        }
    }

    val isThisPostSongPlaying = if (hasCustomSong) {
        activePlayingTrackId == resolvedSongTrack.id && VibeoPlaybackCoordinator.isOwner(postOwnerId)
    } else {
        effectivePlaybackActive && effectiveDirectAudioUnmuted
    }

    var showTaggedOverlay by remember { mutableStateOf(false) }
    var captionExpanded by remember { mutableStateOf(false) }
    var localPostNote by remember(post.id) { mutableStateOf(false) }
    val hasPostNote = serverPostNote.isNotBlank() || localPostNote
    var heartBurstPosition by remember { mutableStateOf<Offset?>(null) }
    val heartScale = remember { Animatable(0f) }
    val likeButtonBounce = remember { Animatable(1f) }
    val saveButtonBounce = remember { Animatable(1f) }

    val colorFilter = remember(post.filterPreset, post.brightness, post.contrast, post.saturation) {
        ColorGraderEngine.buildColorFilter(
            preset = post.filterPreset,
            brightness = post.brightness.toFloat(),
            contrast = post.contrast.toFloat(),
            saturation = post.saturation.toFloat()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(glass.backgroundColor)
            .padding(bottom = 10.dp)
            .testTag("post_card_${post.id}")
    ) {
        // 1. Comfortable, Balanced Post Header (Non-overlapping Avatar + Username + Reach Badge + Follow/More)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                val isGoldBadge = post.isCreatorPremiumMax
                val bannerPreset = remember(post.creatorBannerPreset, isGoldBadge) {
                    if (isGoldBadge) ProfileBannerPreset.fromId(post.creatorBannerPreset)
                    else ProfileBannerPreset.MIDNIGHT_SAPPHIRE
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            brush = if (isGoldBadge) Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))) else bannerPreset.brush,
                            shape = CircleShape
                        )
                        .iosSpringClickable(pressedScale = 0.90f) { onOpenCreatorProfile() }
                        .padding(2.5.dp)
                ) {
                    VibeoShimmerAsyncImage(
                        model = post.creatorAvatar,
                        contentDescription = post.creatorUsername,
                        contentScale = ContentScale.Crop,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = buildString {
                                append(post.creatorUsername)
                                if (post.collaboratorUsername.isNotBlank()) {
                                    append(" & ")
                                    append(post.collaboratorUsername)
                                }
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .iosSpringClickable(pressedScale = 0.96f) { onOpenCreatorProfile() }
                        )
                        if (post.isCreatorVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = if (isGoldBadge) "Vibeo Premium Gold Verified" else "Verified",
                                tint = if (isGoldBadge) Color(0xFFFBBF24) else VerifiedBlue,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (post.isPinned) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "📌", fontSize = 10.sp)
                        }
                        if (post.isSpotlightBoosted) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.18f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "🚀 ${post.guaranteedReachTarget}",
                                    color = Color(0xFF10B981),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (hasCustomSong || post.location.isNotBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                if (hasCustomSong) onOpenAudioPage(post.audioTitle)
                            }
                        ) {
                            if (hasCustomSong) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = "Open Song Audio Page",
                                    tint = if (isThisPostSongPlaying) VibeoPink else glass.secondaryTextColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = buildString {
                                    val subtitleText = if (hasCustomSong) post.audioTitle else post.location
                                    append(subtitleText.substringBefore(" ["))
                                    if (post.voiceoverAudioUrl.isNotBlank()) append(" • 🎙️ DualMix")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasCustomSong && isThisPostSongPlaying) VibeoPink else glass.secondaryTextColor,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            var localFavoriteCreator by remember(post.id) { mutableStateOf(false) }
            val isFavoriteCreator = isServerFavoriteCreator || localFavoriteCreator
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .clip(CircleShape)
                        .background(if (isFavoriteCreator) Color(0xFFF59E0B).copy(alpha = 0.22f) else Color.Transparent)
                        .iosSpringClickable(pressedScale = 0.88f) {
                            localFavoriteCreator = !localFavoriteCreator
                            onToggleFavoriteCreator()
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("post_favorite_star_${post.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isFavoriteCreator) "★" else "☆",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isFavoriteCreator) Color(0xFFFBBF24) else glass.secondaryTextColor
                    )
                }
                if (!post.isFollowingCreator) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(glass.surfaceColor)
                            .border(0.75.dp, glass.borderColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .iosSpringClickable(pressedScale = 0.92f) { onFollowCreator() }
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                            .testTag("follow_button_${post.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Follow",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.primaryTextColor
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                IconButton(
                    onClick = onOpenOptions,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("post_options_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Post Options",
                        tint = glass.primaryTextColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // 2. Full-Bleed Edge-to-Edge Media Container + Pinch-to-Zoom + Double-Tap 3D Heart + 1-Tap Audio Speaker Pill
        val postHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        var pinchZoomScale by remember(post.id) { mutableFloatStateOf(1f) }
        var isLongPressZoomActive by remember(post.id) { mutableStateOf(false) }
        val animatedPinchScale by androidx.compose.animation.core.animateFloatAsState(
            targetValue = pinchZoomScale,
            animationSpec = glass.scaledSpring(),
            label = "pinch_zoom_scale"
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(Color.Black)
                .pointerInput(post.id) {
                    detectTapGestures(
                        onTap = {
                            if (isLongPressZoomActive || pinchZoomScale > 1.05f) {
                                isLongPressZoomActive = false
                                pinchZoomScale = 1f
                            }
                        },
                        onDoubleTap = { tapOffset ->
                            try {
                                postHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            } catch (_: Exception) {}
                            heartBurstPosition = tapOffset
                            onLikePost(true)
                            scope.launch {
                                likeButtonBounce.snapTo(1.42f)
                                likeButtonBounce.animateTo(1f, glass.scaledSpring())
                            }
                            scope.launch {
                                heartScale.snapTo(0.2f)
                                heartScale.animateTo(1.42f, glass.scaledSpring())
                                delay(420)
                                heartScale.animateTo(0f, glass.scaledTween(180))
                                heartBurstPosition = null
                            }
                        },
                        onLongPress = {
                            try {
                                postHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            } catch (_: Exception) {}
                            isLongPressZoomActive = !isLongPressZoomActive
                            pinchZoomScale = if (isLongPressZoomActive) 1.65f else 1f
                        }
                    )
                }
                .pointerInput(post.id, "multitouch_zoom") {
                    awaitPointerEventScope {
                        var wasMultiTouchPinch = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val changes = event.changes
                            var firstIdx = -1
                            var secondIdx = -1
                            for (i in changes.indices) {
                                if (changes[i].pressed) {
                                    if (firstIdx == -1) firstIdx = i
                                    else {
                                        secondIdx = i
                                        break
                                    }
                                }
                            }
                            if (secondIdx != -1) {
                                wasMultiTouchPinch = true
                                isLongPressZoomActive = false
                                val c1 = changes[firstIdx]
                                val c2 = changes[secondIdx]
                                val prevDist = (c1.previousPosition - c2.previousPosition).getDistance()
                                val curDist = (c1.position - c2.position).getDistance()
                                if (prevDist > 10f) {
                                    val factor = curDist / prevDist
                                    pinchZoomScale = (pinchZoomScale * factor).coerceIn(1f, 3.0f)
                                }
                            } else if (firstIdx == -1) {
                                if (wasMultiTouchPinch && pinchZoomScale != 1f) {
                                    pinchZoomScale = 1f
                                }
                                wasMultiTouchPinch = false
                            }
                        }
                    }
                }
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = animatedPinchScale
                        scaleY = animatedPinchScale
                    }
            ) { page ->
                val slideUrl = mediaList[page]
                val isVideoSlide = remember(slideUrl, post.mediaType) {
                    com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(slideUrl) ||
                        post.mediaType == "REEL" ||
                        post.mediaType == "VIDEO"
                }
                val slideThumb = remember(slideUrl) {
                    com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(slideUrl)
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (isVideoSlide) {
                        com.example.ui.components.VibeoVideoPlayer(
                            videoUrl = slideUrl,
                            thumbnailUrl = slideThumb,
                            isPaused = !effectivePlaybackActive || pagerState.currentPage != page,
                            isMuted = if (!effectivePlaybackActive || hasCustomSong) true else !effectiveDirectAudioUnmuted,
                            filterPreset = post.filterPreset,
                            brightness = post.brightness.toFloat(),
                            contrast = post.contrast.toFloat(),
                            saturation = post.saturation.toFloat(),
                            showLiveBadge = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        VibeoShimmerAsyncImage(
                            model = slideThumb,
                            contentDescription = post.caption,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Carousel Top-Right 1/N Minimalist Pill
            if (mediaList.size > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1}/${mediaList.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            // Tagged Users Icon & Floating Username Pills (Bottom-Left)
            if (post.taggedUsersList.isNotEmpty()) {
                IconButton(
                    onClick = { showTaggedOverlay = !showTaggedOverlay },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.68f))
                        .testTag("tagged_users_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Tagged Users",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(modifier = Modifier.align(Alignment.Center)) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showTaggedOverlay,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            post.taggedUsersList.forEach { tagHandle ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.82f))
                                        .clickable { onOpenCollaboratorProfile(tagHandle) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "@$tagHandle",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Instagram Floating Thought Note Bubble on Post (Bottom-Left)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 48.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = hasPostNote,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.82f))
                            .border(0.9.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .clickable {
                                localPostNote = false
                                onTogglePostNote()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = serverPostNote.ifBlank { "💭 Pure 2026 aesthetic 🔥" },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // Instagram Open Carousel Collaborative Badge (Only shown when active or multi-slide)
            var localOpenCarousel by remember(post.id) { mutableStateOf(false) }
            val submittedToOpenCarousel = isServerOpenCarouselJoined || localOpenCarousel
            if (submittedToOpenCarousel || mediaList.size > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (submittedToOpenCarousel) Color(0xFF10B981).copy(alpha = 0.82f)
                            else Color.Black.copy(alpha = 0.60f)
                        )
                        .border(
                            0.7.dp,
                            if (submittedToOpenCarousel) Color(0xFF10B981) else Color.White.copy(alpha = 0.22f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            localOpenCarousel = !localOpenCarousel
                            onToggleOpenCarousel()
                        }
                        .padding(horizontal = 8.dp, vertical = 3.5.dp)
                        .testTag("post_open_carousel_pill_${post.id}")
                ) {
                    Text(
                        text = if (submittedToOpenCarousel) "✓ Added" else "➕ Collab",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // 1-Tap Instagram Speaker Toggle (Bottom-Right of Media — only if post has a selected song or is a video)
            val isAnySlideVideo = remember(mediaList, post.mediaType) {
                post.mediaType == "REEL" || post.mediaType == "VIDEO" ||
                    mediaList.any { com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(it) }
            }
            if (hasCustomSong || isAnySlideVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.68f))
                        .clickable {
                            if (hasCustomSong) {
                                if (isThisPostSongPlaying) {
                                    VibeoPlaybackCoordinator.releaseOwner(postOwnerId)
                                } else {
                                    VibeoPlaybackCoordinator.claimOwner(postOwnerId)
                                    RealMusicSynthesizer.playTrack(resolvedSongTrack)
                                }
                            } else {
                                VibeoPlaybackCoordinator.stopAll()
                                if (onToggleDirectAudioUnmuted != null) {
                                    onToggleDirectAudioUnmuted()
                                } else {
                                    localVideoDirectAudioUnmuted = !localVideoDirectAudioUnmuted
                                }
                            }
                        }
                        .testTag("post_speaker_toggle_${post.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isThisPostSongPlaying) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle Post Song Audio",
                        tint = if (isThisPostSongPlaying) VibeoPink else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Double-Tap 3D Heart Burst + Floating Particle Hearts
            val burstPos = heartBurstPosition
            val density = LocalDensity.current
            if (burstPos != null && heartScale.value > 0.01f) {
                val halfHeartPx = with(density) { 46.dp.toPx() }
                val miniTravelPx = with(density) { 36.dp.toPx() }
                val s = heartScale.value
                Box(
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (burstPos.x - halfHeartPx).roundToInt(),
                            y = (burstPos.y - halfHeartPx).roundToInt()
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Heart Burst",
                        tint = HeartRed,
                        modifier = Modifier
                            .size(92.dp)
                            .graphicsLayer {
                                scaleX = s
                                scaleY = s
                                alpha = (s / 0.85f).coerceIn(0f, 1f)
                                rotationZ = -6f * (1f - s.coerceAtMost(1f))
                            }
                    )
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = VibeoPink,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                translationX = -miniTravelPx * 0.65f * s
                                translationY = -miniTravelPx * s
                                scaleX = s * 0.82f
                                scaleY = s * 0.82f
                                alpha = (s / 0.9f).coerceIn(0f, 0.92f)
                                rotationZ = -18f
                            }
                    )
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = VibeoOrange,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                translationX = miniTravelPx * 2.15f * s
                                translationY = -miniTravelPx * 1.15f * s
                                scaleX = s * 0.72f
                                scaleY = s * 0.72f
                                alpha = (s / 0.9f).coerceIn(0f, 0.92f)
                                rotationZ = 16f
                            }
                    )
                }
            }
        }

        // Carousel Pagination Dots Row (Dedicated non-overlapping strip above action buttons)
        if (mediaList.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(mediaList.size) { idx ->
                    val active = pagerState.currentPage == idx
                    val dotSize by animateDpAsState(
                        targetValue = if (active) 7.dp else 4.5.dp,
                        animationSpec = glass.scaledSpring(),
                        label = "carousel_dot_size_$idx"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (active) glass.accentColor else glass.secondaryTextColor.copy(alpha = 0.35f),
                        animationSpec = glass.scaledTween(180),
                        label = "carousel_dot_color_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.5.dp)
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }

        // Saved to Collection Instant Confirmation Strip (Instagram Style)
        var showSavedBanner by remember { mutableStateOf(false) }
        var showTranslatedCaption by remember { mutableStateOf(false) }
        var quickReactionSent by remember { mutableStateOf("") }
        var localReposted by remember(post.id) { mutableStateOf(false) }
        val isReposted = isServerReposted || localReposted

        AnimatedVisibility(visible = showSavedBanner) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(glass.elevatedSurfaceColor)
                    .clickable { onOpenOptions() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = VerifiedBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (post.isSaved) "Saved to All Posts collection" else "Removed from Saved",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = glass.primaryTextColor
                    )
                }
                Text(
                    text = "Manage",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = VerifiedBlue
                )
            }
        }

        // 3. Authentic Modern Instagram Action Bar (Like + Count, Comment + Count, Share, Tip | Bookmark)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            ) {
                // Like Icon + Inline Count
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .iosSpringClickable(pressedScale = 0.88f) {
                            onLikePost(null)
                            scope.launch {
                                likeButtonBounce.snapTo(1.38f)
                                likeButtonBounce.animateTo(1f, glass.scaledSpring())
                            }
                        }
                        .testTag("like_button_${post.id}")
                ) {
                    Icon(
                        imageVector = if (post.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like Post",
                        tint = if (post.isLiked) HeartRed else glass.primaryTextColor,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                val s = likeButtonBounce.value
                                scaleX = s
                                scaleY = s
                            }
                    )
                    if (!glass.ghostFocusMode && post.likesCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatCount(post.likesCount),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.primaryTextColor
                        )
                    }
                }

                // Comment Icon + Inline Count
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .iosSpringClickable(pressedScale = 0.88f) { onOpenComments() }
                        .testTag("comment_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = glass.primaryTextColor,
                        modifier = Modifier.size(22.dp)
                    )
                    if (!glass.ghostFocusMode && post.commentsCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatCount(post.commentsCount),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.primaryTextColor
                        )
                    }
                }

                // Share Icon
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Share Post",
                    tint = glass.primaryTextColor,
                    modifier = Modifier
                        .size(21.dp)
                        .iosSpringClickable(pressedScale = 0.88f) { onOpenShare() }
                        .testTag("share_button_${post.id}")
                )

                // Instagram Repost (🔁) Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .iosSpringClickable(pressedScale = 0.88f) {
                            localReposted = !localReposted
                            onToggleRepost()
                        }
                        .testTag("repost_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = "Repost",
                        tint = if (isReposted) Color(0xFF10B981) else glass.primaryTextColor,
                        modifier = Modifier.size(21.dp)
                    )
                }

                // Direct 1-Tap UPI Tip Button (Minimal pill)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF10B981).copy(alpha = 0.12f))
                        .border(0.75.dp, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(50))
                        .iosSpringClickable(pressedScale = 0.90f) { onOpenUpiTip() }
                        .padding(horizontal = 9.dp, vertical = 3.5.dp)
                        .testTag("upi_tip_button_${post.id}")
                ) {
                    Text(
                        text = "⚡ Tip",
                        color = Color(0xFF10B981),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            // Right: Bookmark / Save Icon with Spring Bounce & Saved Banner
            Icon(
                imageVector = if (post.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                contentDescription = "Bookmark Post",
                tint = if (post.isSaved) VerifiedBlue else glass.primaryTextColor,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        val s = saveButtonBounce.value
                        scaleX = s
                        scaleY = s
                    }
                    .iosSpringClickable(pressedScale = 0.88f) {
                        onSavePost()
                        showSavedBanner = true
                        scope.launch {
                            saveButtonBounce.snapTo(1.32f)
                            saveButtonBounce.animateTo(1f, glass.scaledSpring())
                            delay(2200)
                            showSavedBanner = false
                        }
                    }
                    .testTag("save_button_${post.id}")
            )
        }

        // 4. Clean Instagram Caption, Inline Quick Comment Bar & Timestamp Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            AnimatedVisibility(visible = isReposted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "You reposted • Shared with followers",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF10B981)
                    )
                }
            }
            if (glass.ghostFocusMode) {
                Text(
                    text = "👻 Pure Focus Mode • Likes & View Metrics Hidden",
                    fontSize = 11.5.sp,
                    color = Color(0xFF10B981),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
            } else if (post.likesCount > 0 || post.giftStarsCount > 0) {
                Text(
                    text = buildString {
                        append("${formatCount(post.likesCount)} likes")
                        if (post.giftStarsCount > 0) append(" • ✨ ${post.giftStarsCount}")
                        if (post.districtOrTehsil.isNotBlank()) append(" • 📍 ${post.districtOrTehsil}")
                    },
                    fontSize = 13.sp,
                    color = glass.primaryTextColor,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
            }

            val annotatedCaption = remember(post.creatorUsername, post.caption, glass.primaryTextColor) {
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = glass.primaryTextColor)) {
                        append("${post.creatorUsername} ")
                    }
                    post.caption.split(" ").forEach { word ->
                        val color = when {
                            word.startsWith("#") -> VerifiedBlue
                            word.startsWith("@") -> VibeoPink
                            else -> glass.primaryTextColor.copy(alpha = 0.92f)
                        }
                        withStyle(SpanStyle(color = color)) {
                            append("$word ")
                        }
                    }
                }
            }

            Text(
                text = annotatedCaption,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                maxLines = if (captionExpanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { captionExpanded = !captionExpanded }
            )
            if (!captionExpanded && post.caption.length > 90) {
                Text(
                    text = "more",
                    color = glass.secondaryTextColor,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { captionExpanded = true }
                )
            }

            if (showTranslatedCaption) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "🌐 Translated: ${post.caption} (Verified Original Vibe ✨)",
                    color = glass.secondaryTextColor,
                    fontSize = 12.sp
                )
            }

            if (post.commentsCount > 0) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "View all ${post.commentsCount} comments",
                    color = glass.secondaryTextColor,
                    fontSize = 12.5.sp,
                    modifier = Modifier.iosSpringClickable(pressedScale = 0.97f) { onOpenComments() }
                )
            }

            // Instagram Inline Quick Comment & Emoji Reaction Row
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenComments() }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (currentUserAvatarUrl.isNotBlank()) {
                        VibeoShimmerAsyncImage(
                            model = currentUserAvatarUrl,
                            contentDescription = "Your Avatar",
                            contentScale = ContentScale.Crop,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (quickReactionSent.isNotBlank()) {
                            "Reacted $quickReactionSent • Tap to add comment..."
                        } else {
                            "Add a comment..."
                        },
                        color = if (quickReactionSent.isNotBlank()) VerifiedBlue else glass.secondaryTextColor,
                        fontSize = 12.5.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("❤️", "🔥", "🙌", "👏").forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 13.sp,
                            modifier = Modifier.iosSpringClickable(pressedScale = 0.82f) {
                                quickReactionSent = emoji
                                onLikePost(true)
                            }
                        )
                    }
                }
            }

            // Instagram Timestamp, "See translation" & Inline Caption Poll Footer
            var showInlinePostPoll by remember(post.id) { mutableStateOf(false) }
            var localPostPollVote by remember(post.id) { mutableStateOf("") }
            val selectedPostPollVote = serverPollVote.ifBlank { localPostPollVote }
            AnimatedVisibility(visible = showInlinePostPoll) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(glass.elevatedSurfaceColor)
                        .border(0.8.dp, glass.borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("🔥 Lit Vibe (84%)" to "A", "⚡ Next Level (16%)" to "B").forEach { (label, key) ->
                        val voted = selectedPostPollVote == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (voted) VerifiedBlue.copy(alpha = 0.24f)
                                    else glass.surfaceColor
                                )
                                .border(
                                    0.8.dp,
                                    if (voted) VerifiedBlue else glass.borderColor,
                                    RoundedCornerShape(9.dp)
                                )
                                .iosSpringClickable {
                                    localPostPollVote = key
                                    onVotePostPoll(key)
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (selectedPostPollVote.isNotBlank()) label else label.substringBefore(" ("),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (voted) VerifiedBlue else glass.primaryTextColor
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            val relativeTimeLabel = remember(post.createdAt) {
                val createdSec = post.createdAt?.seconds ?: 0L
                val nowSec = System.currentTimeMillis() / 1000L
                val diffMin = ((nowSec - createdSec) / 60L).coerceAtLeast(0L)
                when {
                    createdSec <= 0L || diffMin < 2L -> "Just now"
                    diffMin < 60L -> "${diffMin}m ago"
                    diffMin < 1440L -> "${diffMin / 60L}h ago"
                    else -> "${diffMin / 1440L}d ago"
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = relativeTimeLabel,
                    color = glass.secondaryTextColor.copy(alpha = 0.75f),
                    fontSize = 11.sp
                )
                Text(
                    text = "•",
                    color = glass.secondaryTextColor.copy(alpha = 0.75f),
                    fontSize = 11.sp
                )
                Text(
                    text = if (showTranslatedCaption) "Hide translation" else "See translation",
                    color = glass.primaryTextColor.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showTranslatedCaption = !showTranslatedCaption }
                )
                Text(
                    text = "•",
                    color = glass.secondaryTextColor.copy(alpha = 0.75f),
                    fontSize = 11.sp
                )
                Text(
                    text = if (showInlinePostPoll) "📊 Hide Poll" else "📊 Vote Poll",
                    color = VerifiedBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { showInlinePostPoll = !showInlinePostPoll }
                        .testTag("post_inline_poll_toggle_${post.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.55f else 0.14f))
        )
    }
}

@Composable
fun FullScreenStoryViewerModal(
    stories: List<StoryItem>,
    initialIndex: Int,
    currentUsername: String = "",
    onClose: () -> Unit,
    onMarkSeen: (StoryItem) -> Unit,
    onToggleLike: (StoryItem) -> Unit,
    onSendQuickReaction: (StoryItem, String) -> Unit,
    onVoteStoryPoll: (StoryItem, String) -> Unit = { _, _ -> },
    onOpenAudioPage: (String) -> Unit = {},
    onDeleteStory: (StoryItem) -> Unit = {},
    onAddToHighlight: (StoryItem) -> Unit = {}
) {
    if (stories.isEmpty()) return
    val glass = LocalLiquidGlass.current
    val isStoryActive = LocalStoryPlaybackActive.current
    var currentIndex by remember(initialIndex) { mutableStateOf(initialIndex.coerceIn(stories.indices)) }
    val currentStory = stories.getOrElse(currentIndex) { stories.first() }
    val isOwnStory = currentUsername.isNotBlank() && currentStory.creatorUsername.equals(currentUsername, ignoreCase = true)

    var isPaused by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var hideUiChrome by remember { mutableStateOf(false) }
    var progress by remember(currentIndex) { mutableFloatStateOf(0f) }
    var replyText by remember { mutableStateOf("") }
    var floatingEmojiBurst by remember { mutableStateOf<String?>(null) }

    val effectivePaused = isPaused || !isStoryActive
    val hasCustomStorySong = remember(currentStory.musicTag) {
        currentStory.musicTag.isNotBlank() && !currentStory.musicTag.trim().startsWith("Original Audio", ignoreCase = true)
    }
    val storySongTrack = remember(currentStory.musicTag) {
        VibeoMusicCatalog.findTrackByTagOrDefault(currentStory.musicTag)
    }

    LaunchedEffect(currentIndex, effectivePaused, isMuted, storySongTrack.id, hasCustomStorySong, isStoryActive) {
        if (isStoryActive && !effectivePaused && !isMuted && hasCustomStorySong) {
            VibeoPlaybackCoordinator.claimOwner("story_viewer")
            if (!RealMusicSynthesizer.isTrackPlaying(storySongTrack.id)) {
                RealMusicSynthesizer.playTrack(storySongTrack)
            }
        } else {
            VibeoPlaybackCoordinator.releaseOwner("story_viewer")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            VibeoPlaybackCoordinator.releaseOwner("story_viewer")
        }
    }

    LaunchedEffect(currentIndex) {
        onMarkSeen(currentStory)
        progress = 0f
    }

    LaunchedEffect(currentIndex, effectivePaused) {
        while (progress < 1f && !effectivePaused) {
            delay(50)
            progress += 0.01f // 5 seconds total
        }
        if (progress >= 1f && !effectivePaused) {
            if (currentIndex < stories.lastIndex) {
                currentIndex += 1
            } else {
                onClose()
            }
        }
    }

    // Anti-Screenshot & Screen Recording Protection (FLAG_SECURE) for Close Friends Stories
    val context = androidx.compose.ui.platform.LocalContext.current
    DisposableEffect(currentStory.isCloseFriends) {
        val window = (context as? android.app.Activity)?.window
        if (currentStory.isCloseFriends) {
            window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // 3D Cube Rotation Transition when switching stories
    val storyCubeRotation = remember { Animatable(0f) }
    LaunchedEffect(currentIndex) {
        storyCubeRotation.snapTo(24f)
        storyCubeRotation.animateTo(
            targetValue = 0f,
            animationSpec = glass.scaledSpring()
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .graphicsLayer {
                cameraDistance = 16f * density
                rotationY = storyCubeRotation.value
            }
            .pointerInput(currentIndex, stories.size) {
                detectTapGestures(
                    onPress = {
                        val releasedQuickly = kotlinx.coroutines.withTimeoutOrNull(220L) {
                            tryAwaitRelease()
                        } != null
                        if (!releasedQuickly) {
                            isPaused = true
                            hideUiChrome = true
                            tryAwaitRelease()
                            isPaused = false
                            hideUiChrome = false
                        }
                    },
                    onTap = { offset ->
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        if (offset.x < width * 0.30f) {
                            if (currentIndex > 0) currentIndex -= 1 else progress = 0f
                        } else {
                            if (currentIndex < stories.lastIndex) currentIndex += 1 else onClose()
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 36f) {
                        onClose()
                    }
                }
            }
            .testTag("story_viewer_modal")
    ) {
        val isVideoStory = com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(currentStory.mediaUrl)
        val storyThumbUrl = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(currentStory.mediaUrl)
        if (isVideoStory) {
            com.example.ui.components.VibeoVideoPlayer(
                videoUrl = currentStory.mediaUrl,
                thumbnailUrl = storyThumbUrl,
                isPaused = effectivePaused,
                isMuted = isMuted || hasCustomStorySong || !isStoryActive,
                filterPreset = currentStory.filterPreset,
                showLiveBadge = false,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            VibeoShimmerAsyncImage(
                model = storyThumbUrl,
                contentDescription = currentStory.caption,
                contentScale = ContentScale.Crop,
                colorFilter = ColorGraderEngine.buildColorFilter(currentStory.filterPreset),
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle top/bottom gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.65f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.80f)
                        )
                    )
                )
        )

        // Dynamic Anti-Screenshot Watermark Overlay for Protected Close Friends Stories
        if (currentStory.isCloseFriends) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "🛡️ Protected • @${currentStory.creatorUsername}",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Interactive Story Poll & Question Box Stickers (Only shown when added by the story creator)
        if (!hideUiChrome && (currentStory.pollQuestion.isNotBlank() || currentStory.questionStickerPrompt.isNotBlank())) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            ) {
                if (currentStory.pollQuestion.isNotBlank()) {
                    val totalVotes = (currentStory.pollVotesA + currentStory.pollVotesB).coerceAtLeast(1)
                    val pctA = (currentStory.pollVotesA * 100) / totalVotes
                    val pctB = 100 - pctA

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black.copy(alpha = 0.82f))
                            .border(1.5.dp, VibeoPink, RoundedCornerShape(22.dp))
                            .padding(16.dp)
                            .testTag("story_poll_sticker_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Poll,
                                contentDescription = null,
                                tint = VibeoPink,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = currentStory.pollQuestion,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        val hasVoted = currentStory.votedOption.isNotBlank()
                        val pollOptions = listOf(
                            Triple("A", currentStory.pollOptionA.ifBlank { "🔥 Lit Vibe" }, "$pctA% (${currentStory.pollVotesA})") to (VibeoPink to "🔥"),
                            Triple("B", currentStory.pollOptionB.ifBlank { "⚡ Next Level" }, "$pctB% (${currentStory.pollVotesB})") to (VerifiedBlue to "⚡")
                        )
                        pollOptions.forEachIndexed { idx, (optMeta, styleMeta) ->
                            val (optKey, optLabel, votesText) = optMeta
                            val (accentColor, burstEmoji) = styleMeta
                            val isVoted = currentStory.votedOption == optKey
                            if (idx > 0) Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isVoted) accentColor.copy(alpha = 0.32f)
                                        else Color.White.copy(alpha = 0.14f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isVoted) accentColor else Color.White.copy(alpha = 0.25f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onVoteStoryPoll(currentStory, optKey)
                                        floatingEmojiBurst = burstEmoji
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = optLabel,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    if (isVoted) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                if (hasVoted) {
                                    Text(
                                        text = votesText,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                if (currentStory.questionStickerPrompt.isNotBlank()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black.copy(alpha = 0.82f))
                            .border(1.5.dp, VerifiedBlue, RoundedCornerShape(22.dp))
                            .padding(16.dp)
                            .testTag("story_question_sticker_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.QuestionAnswer,
                                contentDescription = null,
                                tint = VerifiedBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = currentStory.questionStickerPrompt,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable {
                                    isPaused = true
                                    if (replyText.isBlank()) {
                                        replyText = "Answering Q&A: "
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 14.dp)
                        ) {
                            Text(
                                text = "Tap to answer in reply bar below...",
                                color = TextSecondarySlate,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Floating Emoji Reaction Burst
        val activeEmojiBurst = floatingEmojiBurst
        if (activeEmojiBurst != null) {
            val emojiScale = remember(activeEmojiBurst) { Animatable(0.3f) }
            val emojiAlpha = remember(activeEmojiBurst) { Animatable(1f) }
            val emojiRiseDp = remember(activeEmojiBurst) { Animatable(0f) }
            LaunchedEffect(activeEmojiBurst) {
                emojiScale.animateTo(1.32f, glass.scaledSpring())
                delay(420)
                launch { emojiRiseDp.animateTo(-42f, glass.scaledTween(360)) }
                emojiAlpha.animateTo(0f, glass.scaledTween(340))
                floatingEmojiBurst = null
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = activeEmojiBurst,
                    fontSize = 68.sp,
                    modifier = Modifier.graphicsLayer {
                        val s = emojiScale.value
                        scaleX = s
                        scaleY = s
                        alpha = emojiAlpha.value
                        translationY = emojiRiseDp.value * density
                    }
                )
            }
        }

        // Top Segmented Progress Bars + Header (hidden on Long Press)
        AnimatedVisibility(
            visible = !hideUiChrome,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                // Segmented Progress Bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    stories.forEachIndexed { idx, _ ->
                        val segProgress = when {
                            idx < currentIndex -> 1f
                            idx == currentIndex -> progress.coerceIn(0f, 1f)
                            else -> 0f
                        }
                        LinearProgressIndicator(
                            progress = { segProgress },
                            color = if (currentStory.isCloseFriends) CloseFriendsGreen else Color.White,
                            trackColor = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Story Header (Non-Overlapping Left Info + Right Controls)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        VibeoShimmerAsyncImage(
                            model = currentStory.creatorAvatar,
                            contentDescription = currentStory.creatorUsername,
                            contentScale = ContentScale.Crop,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(
                                    1.8.dp,
                                    when {
                                        currentStory.isCloseFriends -> CloseFriendsGreen
                                        currentStory.isCreatorPremiumMax -> ProfileBannerPreset.fromId(currentStory.creatorBannerPreset).ringColor
                                        else -> ProfileBannerPreset.MIDNIGHT_SAPPHIRE.ringColor
                                    },
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = currentStory.creatorUsername,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (currentStory.isCreatorVerified) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = if (currentStory.isCreatorPremiumMax) "Vibeo Premium Gold Verified" else "Verified",
                                        tint = if (currentStory.isCreatorPremiumMax) Color(0xFFFBBF24) else VerifiedBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Now",
                                    fontFamily = RobotoMonoFontFamily,
                                    color = TextSecondarySlate,
                                    fontSize = 11.sp
                                )
                                if (currentStory.isCloseFriends) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CloseFriendsGreen)
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "★ CF",
                                            color = Color.Black,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (hasCustomStorySong) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            VibeoPlaybackCoordinator.releaseOwner("story_viewer")
                                            onOpenAudioPage(currentStory.musicTag)
                                        }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "🎵 ${currentStory.musicTag}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.accentColor,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isOwnStory) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .border(0.8.dp, Color(0xFFFBBF24), RoundedCornerShape(10.dp))
                                    .clickable { onAddToHighlight(currentStory) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("story_add_highlight_button")
                            ) {
                                Text(
                                    text = "✨ Highlight",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFBBF24)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .padding(end = 2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HeartRed.copy(alpha = 0.25f))
                                    .border(0.8.dp, HeartRed, RoundedCornerShape(10.dp))
                                    .clickable {
                                        VibeoPlaybackCoordinator.releaseOwner("story_viewer")
                                        onDeleteStory(currentStory)
                                    }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                                    .testTag("story_delete_button")
                            ) {
                                Text(
                                    text = "🗑️",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = { isPaused = !isPaused },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = "Pause/Play Story",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Mute/Unmute Story",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                VibeoPlaybackCoordinator.releaseOwner("story_viewer")
                                onClose()
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("close_story_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Story",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Bottom Caption + 8 Quick Emoji Reactions + Reply Bar
        AnimatedVisibility(
            visible = !hideUiChrome,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (currentStory.caption.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 14.dp, extraAlpha = 0.12f)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = currentStory.caption,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 8 Quick Emoji Reactions Row
                val quickEmojis = listOf("😂", "😮", "😍", "😢", "👏", "🔥", "🎉", "💯")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.1f)
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    quickEmojis.forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 22.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    floatingEmojiBurst = emoji
                                    onSendQuickReaction(currentStory, emoji)
                                }
                                .padding(4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Reply Bar + Story Like Heart + Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Send message...", color = TextSecondarySlate, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VibeoPink,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = { onToggleLike(currentStory) },
                        modifier = Modifier
                            .size(46.dp)
                            .liquidGlassPanel(cornerRadius = 23.dp)
                    ) {
                        Icon(
                            imageVector = if (currentStory.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like Story",
                            tint = if (currentStory.isLiked) HeartRed else Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            if (replyText.isNotBlank()) {
                                onSendQuickReaction(currentStory, replyText)
                                replyText = ""
                                isPaused = false
                            } else {
                                onSendQuickReaction(currentStory, "🔥 Shared your story!")
                            }
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .liquidGlassPanel(cornerRadius = 23.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Story Reply",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format(java.util.Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000L -> String.format(java.util.Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}
