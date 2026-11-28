package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PostItem
import com.example.ui.components.LocalMediaPlaybackActive
import com.example.ui.components.VibeoPlaybackCoordinator
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.GlassSurfaceBase
import com.example.ui.theme.HeartRed
import com.example.ui.theme.InstagramStoryGradient
import com.example.ui.theme.LocalBottomDockClearance
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ProfileBannerPreset
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeoOrange
import com.example.ui.theme.VibeoPink
import com.example.ui.theme.VibeoShimmerAsyncImage
import com.example.ui.theme.liquidGlassPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ReelsEngineScreen(
    reels: List<PostItem>,
    onLikeReel: (PostItem, Boolean?) -> Unit,
    onSaveReel: (PostItem) -> Unit,
    onFollowCreator: (PostItem) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onOpenShare: (PostItem) -> Unit,
    onOpenCreateReel: () -> Unit,
    onOpenPeerByUsername: (String) -> Unit = {},
    onSendGiftStars: (PostItem) -> Unit = {},
    onOpenUpiTipForReel: (PostItem) -> Unit = {},
    onOpenOptions: (PostItem) -> Unit = {},
    onOpenAudioPage: (String) -> Unit = {},
    onRecordReelWatch: (PostItem, Long, Boolean) -> Unit = { _, _, _ -> },
    reelPollVotes: Map<String, String> = emptyMap(),
    onVoteReelPoll: (PostItem, String) -> Unit = { _, _ -> }
) {
    val glass = LocalLiquidGlass.current
    if (reels.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glass.backgroundColor)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(24.dp)
                .testTag("reels_empty_state"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 26.dp)
                    .padding(28.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(glass.surfaceColor)
                        .border(1.5.dp, glass.accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Create Reel",
                        tint = glass.accentColor,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No Reels Yet",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = glass.primaryTextColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "All fake pre-loaded reels have been removed. Create your own 9:16 vertical Reel with All Songs music & color grading in Vibeo Max Studio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.secondaryTextColor,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(22.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.accentColor)
                        .clickable { onOpenCreateReel() }
                        .padding(vertical = 13.dp)
                        .testTag("create_first_reel_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Create Your First Reel",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = glass.onAccentColor
                    )
                }
            }
        }
        return
    }
    val pagerState = rememberPagerState(pageCount = { reels.size })

    val context = androidx.compose.ui.platform.LocalContext.current

    // Lightweight Zero-Buffer Reels Engine: Pre-cache the next 2-3 upcoming Reels' audio tracks & MP4 files in 150MB LRU disk cache
    LaunchedEffect(pagerState.currentPage, reels.size, glass.dataSaverMode) {
        val nextTwoAudioTitles = listOfNotNull(
            reels.getOrNull(pagerState.currentPage + 1)?.audioTitle,
            reels.getOrNull(pagerState.currentPage + 2)?.audioTitle
        )
        if (nextTwoAudioTitles.isNotEmpty()) {
            com.example.ui.components.VibeoMusicCatalog.prewarmNextReels(nextTwoAudioTitles)
        }
        val nextVideoUrls = listOfNotNull(
            reels.getOrNull(pagerState.currentPage)?.mediaUrls,
            reels.getOrNull(pagerState.currentPage + 1)?.mediaUrls,
            reels.getOrNull(pagerState.currentPage + 2)?.mediaUrls
        )
        com.example.ui.components.VibeoVideoDiskCacheEngine.preloadNextReels(
            context = context,
            videoUrls = nextVideoUrls,
            maxPreloadCount = 3,
            isDataSaverActive = glass.dataSaverMode
        )
    }

    VerticalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("reels_vertical_pager")
    ) { page ->
        val reel = reels[page]
        ReelPageContent(
            reel = reel,
            isActivePage = pagerState.currentPage == page,
            onLikeReel = { force -> onLikeReel(reel, force) },
            onSaveReel = { onSaveReel(reel) },
            onFollowCreator = { onFollowCreator(reel) },
            onOpenComments = { onOpenComments(reel) },
            onOpenShare = { onOpenShare(reel) },
            onOpenCreateReel = onOpenCreateReel,
            onOpenPeerByUsername = onOpenPeerByUsername,
            onSendGiftStars = { onSendGiftStars(reel) },
            onOpenUpiTip = { onOpenUpiTipForReel(reel) },
            onOpenOptions = { onOpenOptions(reel) },
            onOpenAudioPage = { onOpenAudioPage(reel.audioTitle) },
            onRecordReelWatch = { watchedSec, replayed -> onRecordReelWatch(reel, watchedSec, replayed) },
            persistedPollVote = reelPollVotes[reel.id] ?: "",
            onVoteReelPoll = { option -> onVoteReelPoll(reel, option) }
        )
    }
}

@Composable
private fun ReelPageContent(
    reel: PostItem,
    isActivePage: Boolean,
    onLikeReel: (Boolean?) -> Unit,
    onSaveReel: () -> Unit,
    onFollowCreator: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenCreateReel: () -> Unit,
    onOpenPeerByUsername: (String) -> Unit = {},
    onSendGiftStars: () -> Unit = {},
    onOpenUpiTip: () -> Unit = {},
    onOpenOptions: () -> Unit = {},
    onOpenAudioPage: () -> Unit = {},
    onRecordReelWatch: (Long, Boolean) -> Unit = { _, _ -> },
    persistedPollVote: String = "",
    onVoteReelPoll: (String) -> Unit = {}
) {
    val glass = LocalLiquidGlass.current
    val isReelsMediaActive = LocalMediaPlaybackActive.current
    val effectivePlaybackActive = isReelsMediaActive && isActivePage
    val reelOwnerId = remember(reel.id) { "reel_${reel.id}" }
    val bottomDockClearance = LocalBottomDockClearance.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val effectiveBottomClearance = if (bottomDockClearance > 0.dp) bottomDockClearance else navBarBottom
    val scope = rememberCoroutineScope()

    var isMuted by remember { mutableStateOf(false) }
    var showMuteIndicator by remember(reel.id) { mutableStateOf(false) }
    var isPausedHold by remember(reel.id) { mutableStateOf(false) }
    var playbackSpeed by remember(reel.id) { mutableFloatStateOf(1.0f) }
    var autoCaptionsEnabled by remember { mutableStateOf(true) }
    var isRemixDuetMode by remember(reel.id) { mutableStateOf(false) }
    var selectedRemixMode by remember(reel.id) { mutableStateOf("DUET") } // "DUET", "GREEN", "SEQ"
    var showInteractivePollSticker by remember(reel.id) { mutableStateOf(false) }
    var reelPollVote by remember(reel.id, persistedPollVote) { mutableStateOf(persistedPollVote) } // "", "A", "B"
    var showReelSavedBanner by remember(reel.id) { mutableStateOf(false) }
    var forceDataSaverQuality by remember(glass.dataSaverMode) { mutableStateOf(glass.dataSaverMode) }
    var showSpeedQualityMenu by remember(reel.id) { mutableStateOf(false) }
    var isMinimalCleanUi by remember(reel.id) { mutableStateOf(false) }
    var progress by remember(reel.id) { mutableFloatStateOf(0.15f) }
    var videoDurationMs by remember(reel.id) { androidx.compose.runtime.mutableIntStateOf(15000) }
    var seekToFraction by remember(reel.id) { mutableFloatStateOf(-1f) }
    var seekTriggerNonce by remember(reel.id) { androidx.compose.runtime.mutableIntStateOf(0) }
    var hasHardwareVideoProgress by remember(reel.id) { mutableStateOf(false) }

    LaunchedEffect(isActivePage) {
        if (!isActivePage) {
            isPausedHold = false
        }
    }

    LaunchedEffect(showReelSavedBanner) {
        if (showReelSavedBanner) {
            delay(2800)
            showReelSavedBanner = false
        }
    }

    var heartBurstOffset by remember { mutableStateOf<Offset?>(null) }
    val heartScale = remember { Animatable(0f) }
    val reelLikeBounce = remember { Animatable(1f) }

    val hasCustomReelSong = remember(reel.audioTitle) {
        reel.audioTitle.isNotBlank() && !reel.audioTitle.trim().startsWith("Original Audio", ignoreCase = true)
    }

    DisposableEffect(reelOwnerId) {
        onDispose {
            VibeoPlaybackCoordinator.releaseOwner(reelOwnerId)
        }
    }

    // Play or pause real vocal song audio + Dual Audio Mix volume strictly when this Reel page is active and unoccluded
    LaunchedEffect(effectivePlaybackActive, isMuted, isPausedHold, reel.audioTitle, reel.musicVolume, reel.voiceoverVolume, hasCustomReelSong) {
        if (effectivePlaybackActive && !isMuted && !isPausedHold && hasCustomReelSong) {
            VibeoPlaybackCoordinator.claimOwner(reelOwnerId)
            com.example.ui.components.RealMusicSynthesizer.setMixVolumes(
                reel.musicVolume.toFloat(),
                reel.voiceoverVolume.toFloat()
            )
            val track = com.example.ui.components.VibeoMusicCatalog.resolveTrackByTag(reel.audioTitle)
            com.example.ui.components.RealMusicSynthesizer.playTrack(track, track.defaultClipStartSec)
        } else {
            VibeoPlaybackCoordinator.releaseOwner(reelOwnerId)
        }
    }

    // Track active watch duration & replays to feed the Stage-1 AI taste profile
    var replayedOnce by remember(reel.id) { mutableStateOf(false) }
    DisposableEffect(reel.id, effectivePlaybackActive) {
        val startedAtMs = if (effectivePlaybackActive) System.currentTimeMillis() else 0L
        onDispose {
            if (startedAtMs > 0L) {
                val watchedSeconds = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(0L)
                onRecordReelWatch(watchedSeconds, replayedOnce)
            }
        }
    }

    // Playback loop progress fallback when playing static image reels or while video initializes
    val tickIntervalMs = if (glass.performanceMode == com.example.ui.theme.UiPerformanceMode.LITE) 150L else 50L
    LaunchedEffect(effectivePlaybackActive, isPausedHold, playbackSpeed, tickIntervalMs, hasHardwareVideoProgress) {
        while (effectivePlaybackActive && !isPausedHold && !hasHardwareVideoProgress) {
            delay(tickIntervalMs)
            val step = 0.004f * (tickIntervalMs / 50f) * playbackSpeed
            if (progress + step >= 1f) {
                progress = 0f
                replayedOnce = true
            } else {
                progress += step
            }
        }
    }

    val animateDiscAndNotes = effectivePlaybackActive && !isPausedHold && glass.performanceMode != com.example.ui.theme.UiPerformanceMode.LITE
    val discRotationState: androidx.compose.runtime.State<Float>
    val noteFloatState: androidx.compose.runtime.State<Float>
    if (animateDiscAndNotes) {
        val infiniteTransition = rememberInfiniteTransition(label = "reel_disc")
        discRotationState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = (4200 / playbackSpeed).toInt().coerceAtLeast(1000), easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "disc_spin"
        )
        noteFloatState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = -22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "note_float"
        )
    } else {
        discRotationState = remember { mutableFloatStateOf(0f) }
        noteFloatState = remember { mutableFloatStateOf(0f) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(reel.id) {
                detectTapGestures(
                    onPress = {
                        // Only pause on actual long-press hold (> 240ms)
                        val releasedQuickly = kotlinx.coroutines.withTimeoutOrNull(240L) {
                            tryAwaitRelease()
                        } != null
                        if (!releasedQuickly) {
                            isPausedHold = true
                            tryAwaitRelease()
                            isPausedHold = false
                        }
                    },
                    onTap = {
                        isMuted = !isMuted
                        showMuteIndicator = true
                    },
                    onDoubleTap = { tapOffset ->
                        heartBurstOffset = tapOffset
                        onLikeReel(true)
                        scope.launch {
                            reelLikeBounce.snapTo(1.38f)
                            reelLikeBounce.animateTo(1f, glass.scaledSpring())
                        }
                        scope.launch {
                            heartScale.snapTo(0.2f)
                            heartScale.animateTo(1.4f, glass.scaledSpring())
                            delay(450)
                            heartScale.animateTo(0f, glass.scaledTween(180))
                            heartBurstOffset = null
                        }
                    }
                )
            }
    ) {
        // 9:16 Visual Media with Hardware-Accelerated VibeoVideoPlayer
        val firstMediaUrl = reel.mediaUrlList.firstOrNull() ?: ""
        val fallbackThumbUrl = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(firstMediaUrl)
        var isScrubbingSeekbar by remember { mutableStateOf(false) }

        com.example.ui.components.VibeoVideoPlayer(
            videoUrl = firstMediaUrl,
            thumbnailUrl = fallbackThumbUrl,
            isPaused = !effectivePlaybackActive || isPausedHold || isScrubbingSeekbar,
            isMuted = !effectivePlaybackActive || isMuted || hasCustomReelSong,
            filterPreset = reel.filterPreset,
            brightness = reel.brightness.toFloat(),
            contrast = reel.contrast.toFloat(),
            saturation = reel.saturation.toFloat(),
            showLiveBadge = false,
            seekToFraction = seekToFraction,
            seekTriggerNonce = seekTriggerNonce,
            onPlaybackProgressChanged = { hwFraction, hwDurMs ->
                if (!isScrubbingSeekbar) {
                    hasHardwareVideoProgress = true
                    if (hwFraction < progress - 0.5f) {
                        replayedOnce = true
                    }
                    progress = hwFraction
                }
                if (hwDurMs > 1000) {
                    videoDurationMs = hwDurMs
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 3-Mode Instagram Remix Studio Overlay (Side-by-Side Duet | Green Screen | Sequence)
        AnimatedVisibility(
            visible = isRemixDuetMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 68.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(148.dp)
                    .height(256.dp)
                    .liquidGlassPanel(cornerRadius = 20.dp, extraAlpha = 0.25f)
                    .border(1.5.dp, VibeoPink, RoundedCornerShape(20.dp))
                    .padding(8.dp)
                    .testTag("reel_remix_duet_panel_${reel.id}"),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (selectedRemixMode) {
                            "GREEN" -> "🟩 Green Screen"
                            "SEQ" -> "⏭️ Sequence"
                            else -> "🎬 Duet Cam"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = VibeoPink
                    )
                    Text(
                        text = "✕",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.clickable { isRemixDuetMode = false }
                    )
                }

                // 3-Mode Switcher Pills (DUET | GREEN | SEQ)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("DUET" to "Duet", "GREEN" to "Green", "SEQ" to "Seq").forEach { (modeKey, label) ->
                        val active = selectedRemixMode == modeKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) VibeoPink else Color.White.copy(alpha = 0.12f))
                                .clickable { selectedRemixMode = modeKey }
                                .padding(vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selectedRemixMode == "GREEN") Color(0xFF065F46).copy(alpha = 0.7f)
                            else Color.Black.copy(alpha = 0.55f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    com.example.ui.components.LiveCameraXMiniPreview(
                        isFrontCamera = true,
                        isGreenScreenMode = selectedRemixMode == "GREEN",
                        fallbackAvatarUrl = reel.creatorAvatar,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when (selectedRemixMode) {
                                "GREEN" -> "🟩 BG KEY ACTIVE"
                                "SEQ" -> "⏭️ CLIP #2 READY"
                                else -> "● REC SYNC"
                            },
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selectedRemixMode == "GREEN") Color(0xFF34D399) else HeartRed
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(VibeoPink)
                        .clickable { onOpenCreateReel() }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Publish ${selectedRemixMode.lowercase().replaceFirstChar { it.uppercase() }}",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }

        // Interactive Instagram Reels Poll / Vibe Sticker Overlay
        AnimatedVisibility(
            visible = showInteractivePollSticker && !isPausedHold,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 16.dp, bottom = 60.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(215.dp)
                    .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.28f)
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(12.dp)
                    .testTag("reel_interactive_poll_sticker_${reel.id}"),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📊 CREATOR VIBE POLL",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFBBF24)
                    )
                    Text(
                        text = "✕",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.clickable { showInteractivePollSticker = false }
                    )
                }
                Text(
                    text = "Rate @${reel.creatorUsername}'s Reel!",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                val votesA = if (reelPollVote == "A") 79 else 78
                val votesB = 100 - votesA
                listOf(
                    Triple("A", "🔥 Pure Fire Vibe", votesA),
                    Triple("B", "💯 Next-Level Edit", votesB)
                ).forEach { (optKey, optLabel, pct) ->
                    val isPicked = reelPollVote == optKey
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isPicked) VerifiedBlue.copy(alpha = 0.38f)
                                else Color.White.copy(alpha = 0.12f)
                            )
                            .border(
                                width = if (isPicked) 1.2.dp else 0.6.dp,
                                color = if (isPicked) VerifiedBlue else Color.White.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                reelPollVote = optKey
                                onVoteReelPoll(optKey)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = optLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (reelPollVote.isNotEmpty()) {
                                Text(
                                    text = "$pct%",
                                    fontFamily = RobotoMonoFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isPicked) Color(0xFFFBBF24) else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subtle vignette & legibility gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.82f)
                        )
                    )
                )
        )

        // Center Speaker Indicator on Single Tap
        if (showMuteIndicator) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .liquidGlassPanel(cornerRadius = 36.dp, extraAlpha = 0.2f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Audio State",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            LaunchedEffect(showMuteIndicator, isMuted) {
                delay(850)
                showMuteIndicator = false
            }
        }

        // Double-Tap 3D Heart Burst
        val burstPos = heartBurstOffset
        val density = LocalDensity.current
        if (burstPos != null && heartScale.value > 0.01f) {
            val halfHeartPx = with(density) { 52.dp.toPx() }
            val s = heartScale.value
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = "Reel Heart Burst",
                tint = HeartRed,
                modifier = Modifier
                    .size(104.dp)
                    .offset {
                        IntOffset(
                            x = (burstPos.x - halfHeartPx).roundToInt(),
                            y = (burstPos.y - halfHeartPx).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = s
                        scaleY = s
                        alpha = (s / 0.85f).coerceIn(0f, 1f)
                        rotationZ = -7f * (1f - s.coerceAtMost(1f))
                    }
            )
        }

        // Long-Press Clear Mode Floating Badge (Shown when holding to inspect full video without UI chrome)
        AnimatedVisibility(
            visible = isPausedHold,
            enter = fadeIn(glass.scaledTween(180)),
            exit = fadeOut(glass.scaledTween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .liquidGlassPanel(cornerRadius = 16.dp, extraAlpha = 0.16f)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "✨ Clear Mode • Release to Resume",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Top Header Bar inside Reels (Hidden when holding/pausing)
        AnimatedVisibility(
            visible = !isPausedHold,
            enter = fadeIn(glass.scaledTween(180)),
            exit = fadeOut(glass.scaledTween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = "Reels",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    val cacheStats by com.example.ui.components.VibeoVideoDiskCacheEngine.cacheStatsFlow.collectAsState()
                    Text(
                        text = if (forceDataSaverQuality) {
                            "⚡ 0ms Pre-Cached • 480p Saver (<100MB/hr)"
                        } else if (cacheStats.cachedFileCount > 0) {
                            "⚡ ${cacheStats.cachedFileCount} Reels Disk-Cached (${cacheStats.totalMbFormatted} / 150MB LRU)"
                        } else {
                            "⚡ Next 3 Reels Pre-Caching (150MB LRU Disk Cache)"
                        },
                        color = Color(0xFF10B981),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val pipBtnContext = androidx.compose.ui.platform.LocalContext.current
                val isInPipMode by com.example.ui.components.VibeoPipController.isInPipModeFlow.collectAsState()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1-Tap Picture-in-Picture (PiP) Floating Window Pill
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .liquidGlassPanel(cornerRadius = 17.dp)
                            .clickable {
                                com.example.ui.components.VibeoPipController.enterPipMode(
                                    context = pipBtnContext,
                                    aspectWidth = 9,
                                    aspectHeight = 16
                                )
                            }
                            .padding(horizontal = 9.dp)
                            .testTag("reel_pip_toggle_${reel.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isInPipMode) "📺 PiP ON" else "📺 PiP",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isInPipMode) VerifiedBlue else Color.White
                        )
                    }

                    // 1-Tap Playback Speed Pill (0.5x | 1x | 1.5x | 2x)
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .liquidGlassPanel(cornerRadius = 17.dp)
                            .clickable {
                                playbackSpeed = when (playbackSpeed) {
                                    1.0f -> 1.5f
                                    1.5f -> 2.0f
                                    2.0f -> 0.5f
                                    else -> 1.0f
                                }
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("reel_speed_pill_${reel.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${playbackSpeed}x",
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (playbackSpeed != 1.0f) VibeoPink else Color.White
                        )
                    }

                    // 1-Tap Auto-Captions (CC) Pill
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .liquidGlassPanel(cornerRadius = 17.dp)
                            .clickable { autoCaptionsEnabled = !autoCaptionsEnabled }
                            .padding(horizontal = 9.dp)
                            .testTag("reel_cc_toggle_${reel.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "CC",
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (autoCaptionsEnabled) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.6f)
                        )
                    }

                    // 1-Tap Clean Declutter UI Pill (85%+ Breathable Screen Mode)
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .liquidGlassPanel(cornerRadius = 17.dp)
                            .clickable { isMinimalCleanUi = !isMinimalCleanUi }
                            .padding(horizontal = 9.dp)
                            .testTag("reel_clean_ui_toggle_${reel.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isMinimalCleanUi) "✨ Clean ON" else "✨ Clean",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isMinimalCleanUi) Color(0xFF10B981) else Color.White
                        )
                    }

                    // 1-Tap Interactive Poll Sticker Pill
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .liquidGlassPanel(cornerRadius = 17.dp)
                            .clickable { showInteractivePollSticker = !showInteractivePollSticker }
                            .padding(horizontal = 9.dp)
                            .testTag("reel_poll_toggle_${reel.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "📊 Poll",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (showInteractivePollSticker) Color(0xFFFBBF24) else Color.White
                        )
                    }

                    // 1-Tap Mute / Unmute Speaker Pill
                    IconButton(
                        onClick = {
                            isMuted = !isMuted
                            showMuteIndicator = true
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .liquidGlassPanel(cornerRadius = 19.dp)
                            .testTag("reel_speaker_toggle_${reel.id}")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Mute or Unmute Reel",
                            tint = if (isMuted) Color.White.copy(alpha = 0.7f) else VibeoPink,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenCreateReel,
                        modifier = Modifier
                            .size(38.dp)
                            .liquidGlassPanel(cornerRadius = 19.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Create Reel",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Right-Side Minimalist Instagram Action Column (Hidden on Long Press)
        AnimatedVisibility(
            visible = !isPausedHold,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = effectiveBottomClearance + 34.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Creator Avatar with + Follow Badge
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier.clickable { onOpenPeerByUsername(reel.creatorUsername) }
                ) {
                    VibeoShimmerAsyncImage(
                        model = reel.creatorAvatar,
                        contentDescription = reel.creatorUsername,
                        contentScale = ContentScale.Crop,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(2.dp, InstagramStoryGradient, CircleShape)
                    )
                    if (!reel.isFollowingCreator) {
                        Box(
                            modifier = Modifier
                                .offset(y = 6.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(HeartRed)
                                .clickable { onFollowCreator() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Follow Creator",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                // 1. Like Button + Count
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable {
                            onLikeReel(null)
                            scope.launch {
                                reelLikeBounce.snapTo(1.36f)
                                reelLikeBounce.animateTo(1f, glass.scaledSpring())
                            }
                        }
                        .testTag("reel_like_${reel.id}")
                ) {
                    Icon(
                        imageVector = if (reel.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like Reel",
                        tint = if (reel.isLiked) HeartRed else Color.White,
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer {
                                val s = reelLikeBounce.value
                                scaleX = s
                                scaleY = s
                            }
                    )
                    Text(
                        text = if (glass.ghostFocusMode) "👻" else formatCount(reel.likesCount),
                        fontFamily = RobotoMonoFontFamily,
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }

                // 2. Comment Button + Count
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onOpenComments() }
                        .testTag("reel_comment_${reel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = "Reel Comments",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = if (glass.ghostFocusMode) "👻" else formatCount(reel.commentsCount),
                        fontFamily = RobotoMonoFontFamily,
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }

                // 3. Direct 1-Tap UPI Tip (₹10 / ₹50 - 0% Cut)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF10B981).copy(alpha = 0.24f))
                        .border(1.dp, Color(0xFF10B981), RoundedCornerShape(10.dp))
                        .clickable { onOpenUpiTip() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("reel_upi_tip_${reel.id}")
                ) {
                    Text(text = "⚡ ₹10", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF10B981))
                    Text(
                        text = "Tip UPI",
                        fontFamily = RobotoMonoFontFamily,
                        fontSize = 9.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 4. Send Gift Stars ✨
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onSendGiftStars() }
                        .testTag("reel_gift_${reel.id}")
                ) {
                    Text(text = "✨", fontSize = 18.sp)
                    Text(
                        text = if (glass.ghostFocusMode) "Gift" else if (reel.giftStarsCount > 0) formatCount(reel.giftStarsCount) else "Gift",
                        fontFamily = RobotoMonoFontFamily,
                        fontSize = 10.sp,
                        color = VibeoOrange,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 5. Share Button + Count
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onOpenShare() }
                        .testTag("reel_share_${reel.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Share Reel",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = if (glass.ghostFocusMode) "Share" else formatCount(reel.viewsCount / 18L),
                        fontFamily = RobotoMonoFontFamily,
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }

                // 5. Save / Bookmark Button
                IconButton(
                    onClick = {
                        if (!reel.isSaved) {
                            showReelSavedBanner = true
                        }
                        onSaveReel()
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("reel_save_${reel.id}")
                ) {
                    Icon(
                        imageVector = if (reel.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark Reel",
                        tint = if (reel.isSaved) VibeoOrange else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // 6. Three-Dot Options (Playback Speed, Quality, Edit/Pin/Delete Post Options)
                Box {
                    IconButton(
                        onClick = { showSpeedQualityMenu = true },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("reel_options_${reel.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Reel Playback Options",
                            tint = Color.White
                        )
                    }

                    DropdownMenu(
                        expanded = showSpeedQualityMenu,
                        onDismissRequest = { showSpeedQualityMenu = false },
                        modifier = Modifier.background(GlassSurfaceBase)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Manage / Edit / Pin / Delete Reel", color = VibeoOrange, fontWeight = FontWeight.Bold) },
                            onClick = {
                                showSpeedQualityMenu = false
                                onOpenOptions()
                            }
                        )
                        listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { spd ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Speed: ${spd}x ${if (playbackSpeed == spd) "✓" else ""}",
                                        color = if (playbackSpeed == spd) VibeoPink else Color.White
                                    )
                                },
                                onClick = {
                                    playbackSpeed = spd
                                    showSpeedQualityMenu = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isRemixDuetMode) "Close Side-by-Side Duet 🎬" else "Remix / Side-by-Side Duet 🎬",
                                    color = VibeoPink,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            onClick = {
                                isRemixDuetMode = !isRemixDuetMode
                                showSpeedQualityMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (forceDataSaverQuality) "Switch to 1080p 60FPS" else "Switch to 480p Data Saver",
                                    color = CloseFriendsGreen
                                )
                            },
                            onClick = {
                                forceDataSaverQuality = !forceDataSaverQuality
                                showSpeedQualityMenu = false
                            }
                        )
                    }
                }

                // 7. Rotating Vinyl Audio Disc with Floating Music Notes (Tap to open Audio Page)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clickable { onOpenAudioPage() }
                        .testTag("reel_vinyl_disc_${reel.id}")
                ) {
                    Text(
                        text = "🎵",
                        fontSize = 11.sp,
                        modifier = Modifier.graphicsLayer {
                            translationX = -14.dp.toPx()
                            translationY = noteFloatState.value.dp.toPx()
                        }
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .graphicsLayer {
                                rotationZ = if (isPausedHold) 0f else discRotationState.value
                            }
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(2.dp, InstagramStoryGradient, CircleShape)
                            .padding(6.dp)
                    ) {
                        VibeoShimmerAsyncImage(
                            model = reel.creatorAvatar,
                            contentDescription = "Audio Disc",
                            contentScale = ContentScale.Crop,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }

        // Bottom-Left Creator Overlay + Bottom 2px Scrubbable Seekbar (Non-Overlapping)
        AnimatedVisibility(
            visible = !isPausedHold,
            enter = fadeIn(glass.scaledTween(180)),
            exit = fadeOut(glass.scaledTween(150)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = effectiveBottomClearance + 30.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 84.dp)
            ) {
                val isGoldReel = reel.isCreatorPremiumMax
                val reelBanner = if (isGoldReel) {
                    ProfileBannerPreset.fromId(reel.creatorBannerPreset)
                } else {
                    ProfileBannerPreset.MIDNIGHT_SAPPHIRE
                }
                var isReelReposted by remember(reel.id) { mutableStateOf(false) }
                var isTrialReelMode by remember(reel.id) { mutableStateOf(false) }

                // Instagram Friend Likes Bubble, 1-Tap Reel Repost & Trial Reel Toggle Pill (Hidden when Clean UI Declutter mode is active)
                AnimatedVisibility(visible = !isMinimalCleanUi) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.52f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "❤️ Liked by friends",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isReelReposted) Color(0xFF10B981).copy(alpha = 0.28f)
                                else Color.Black.copy(alpha = 0.52f)
                            )
                            .border(
                                0.6.dp,
                                if (isReelReposted) Color(0xFF10B981) else Color.White.copy(alpha = 0.2f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { isReelReposted = !isReelReposted }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("reel_repost_pill_${reel.id}")
                    ) {
                        Text(
                            text = if (isReelReposted) "🔁 Reposted" else "🔁 Repost",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isReelReposted) Color(0xFF10B981) else Color.White
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isTrialReelMode) Color(0xFFA855F7).copy(alpha = 0.28f)
                                else Color.Black.copy(alpha = 0.52f)
                            )
                            .border(
                                0.6.dp,
                                if (isTrialReelMode) Color(0xFFA855F7) else Color.White.copy(alpha = 0.2f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { isTrialReelMode = !isTrialReelMode }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("reel_trial_mode_toggle_${reel.id}")
                    ) {
                        Text(
                            text = if (isTrialReelMode) "🧪 Trial: 89% Non-Followers" else "🧪 Trial",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTrialReelMode) Color(0xFFE9D5FF) else Color.White
                        )
                    }
                }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VibeoShimmerAsyncImage(
                        model = reel.creatorAvatar,
                        contentDescription = reel.creatorUsername,
                        contentScale = ContentScale.Crop,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(
                                2.dp,
                                if (isGoldReel) Color(0xFFFBBF24) else reelBanner.ringColor,
                                CircleShape
                            )
                            .clickable { onOpenPeerByUsername(reel.creatorUsername) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = buildString {
                            append("@")
                            append(reel.creatorUsername)
                            if (reel.collaboratorUsername.isNotBlank()) {
                                append(" & @")
                                append(reel.collaboratorUsername)
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clickable { onOpenPeerByUsername(reel.creatorUsername) }
                    )
                    if (reel.isCreatorVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = if (isGoldReel) "Vibeo Premium Gold Verified" else "Verified",
                            tint = if (isGoldReel) Color(0xFFFBBF24) else VerifiedBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (reel.isFollowingCreator) Color.White.copy(alpha = 0.16f)
                                else VerifiedBlue
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .clickable { onFollowCreator() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (reel.isFollowingCreator) "Following" else "Follow",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Zero-Follower Booster Badge + Dual Audio Remix Indicator
                if (reel.isSpotlightBoosted || reel.voiceoverAudioUrl.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (reel.isSpotlightBoosted) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.22f))
                                    .border(0.8.dp, Color(0xFF10B981), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "🚀 Spotlight • ${reel.guaranteedReachTarget} Reach",
                                    color = Color(0xFF10B981),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                        if (reel.voiceoverAudioUrl.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VibeoPink.copy(alpha = 0.22f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "🎙️ Dual Audio: ${reel.voiceoverAudioUrl}",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Synchronized Auto-Captions / Live Lyrics Pill (When CC is enabled)
                AnimatedVisibility(visible = autoCaptionsEnabled) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .border(0.7.dp, Color(0xFFFBBF24).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        val lyricSnippet = remember(reel.caption, reel.audioTitle, (progress * 4).toInt()) {
                            val words = reel.caption.ifBlank { "🎵 ${reel.audioTitle}" }.split(" ")
                            val chunkSize = 5
                            val chunkIndex = ((progress * 4).toInt()).coerceAtLeast(0)
                            val start = (chunkIndex * chunkSize) % words.size.coerceAtLeast(1)
                            words.drop(start).take(chunkSize).joinToString(" ")
                        }
                        Text(
                            text = "💬 $lyricSnippet",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFBBF24),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Scrolling Audio Track (Tappable -> Opens Audio Page) + Use Template + Location Pill (Horizontally Scrollable, Zero Clipping)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .widthIn(max = 175.dp)
                            .liquidGlassPanel(cornerRadius = 12.dp, extraAlpha = 0.16f)
                            .clickable { onOpenAudioPage() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("reel_audio_pill_${reel.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "Open Song Audio Page",
                            tint = VibeoPink,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = reel.audioTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Instagram 1-Tap "Use Template" Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .liquidGlassPanel(cornerRadius = 12.dp, extraAlpha = 0.16f)
                            .clickable { onOpenCreateReel() }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("reel_use_template_pill_${reel.id}")
                    ) {
                        Text(
                            text = "🎬 Use Template",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }

                    // Instagram Reels "Spins" Collaborative Remix Pill
                    var isSpinActive by remember(reel.id) { mutableStateOf(false) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .liquidGlassPanel(cornerRadius = 12.dp, extraAlpha = 0.16f)
                            .clickable {
                                isSpinActive = !isSpinActive
                                isRemixDuetMode = isSpinActive
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("reel_spin_pill_${reel.id}")
                    ) {
                        Text(
                            text = if (isSpinActive) "🌀 Spin Active" else "🌀 Spin",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSpinActive) Color(0xFFFBBF24) else Color.White,
                            maxLines = 1
                        )
                    }

                    // Instagram 1-Tap 2x Speed Toggle Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .liquidGlassPanel(cornerRadius = 12.dp, extraAlpha = 0.16f)
                            .clickable {
                                playbackSpeed = if (playbackSpeed == 2.0f) 1.0f else 2.0f
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("reel_fast_2x_pill_${reel.id}")
                    ) {
                        Text(
                            text = if (playbackSpeed == 2.0f) "⏩ 2x ON" else "⏩ 2x",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (playbackSpeed == 2.0f) VibeoPink else Color.White,
                            maxLines = 1
                        )
                    }

                    // Unique Vibeo Max Feature: 1-Tap Beat-Drop Jump Pill (Hardware seekTo 0:09!)
                    var beatDropJumped by remember { mutableStateOf(false) }
                    LaunchedEffect(beatDropJumped) {
                        if (beatDropJumped) {
                            kotlinx.coroutines.delay(2400L)
                            beatDropJumped = false
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .liquidGlassPanel(cornerRadius = 12.dp, extraAlpha = 0.16f)
                            .clickable {
                                beatDropJumped = true
                                val dropFraction = (9000f / videoDurationMs.coerceAtLeast(10000).toFloat()).coerceIn(0.35f, 0.85f)
                                progress = dropFraction
                                seekToFraction = dropFraction
                                seekTriggerNonce += 1
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("reel_beat_drop_pill_${reel.id}")
                    ) {
                        Text(
                            text = if (beatDropJumped) "⚡ Drop 0:09!" else "⚡ Beat Drop",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (beatDropJumped) Color(0xFF38BDF8) else Color.White,
                            maxLines = 1
                        )
                    }

                    if (reel.location.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .liquidGlassPanel(cornerRadius = 12.dp, extraAlpha = 0.12f)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = VibeoOrange,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = reel.location,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 11.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Interactive Thumb Seekbar Scrubber + Floating Time Tooltip
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = effectiveBottomClearance + 8.dp, start = 16.dp, end = 16.dp)
                .fillMaxWidth()
        ) {
            AnimatedVisibility(visible = showReelSavedBanner) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF12131A).copy(alpha = 0.94f))
                        .border(0.8.dp, VerifiedBlue.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🔖 Saved to Reels Collection",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Saved ✓",
                        color = VerifiedBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            AnimatedVisibility(visible = isScrubbingSeekbar) {
                val totalSecs = (videoDurationMs / 1000).coerceAtLeast(1)
                val currentSecs = (progress * totalSecs).roundToInt().coerceIn(0, totalSecs)
                Box(
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .liquidGlassPanel(cornerRadius = 14.dp, extraAlpha = 0.25f)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "0:%02d / 0:%02d", currentSecs, totalSecs),
                        fontFamily = RobotoMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .pointerInput(videoDurationMs) {
                        detectHorizontalDragGestures(
                            onDragStart = { isScrubbingSeekbar = true },
                            onDragEnd = {
                                seekToFraction = progress.coerceIn(0f, 1f)
                                seekTriggerNonce += 1
                                isScrubbingSeekbar = false
                            },
                            onDragCancel = { isScrubbingSeekbar = false },
                            onHorizontalDrag = { change, _ ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val newProg = (change.position.x / w).coerceIn(0f, 1f)
                                progress = newProg
                            }
                        )
                    }
                    .testTag("reel_seekbar_${reel.id}"),
                contentAlignment = Alignment.CenterStart
            ) {
                val barHeight = if (isScrubbingSeekbar) 6.dp else 3.dp
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = VibeoPink,
                    trackColor = Color.White.copy(alpha = 0.28f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .clip(RoundedCornerShape(4.dp))
                )
                // Glowing Interactive Thumb Dot
                val thumbSize = if (isScrubbingSeekbar) 14.dp else 8.dp
                val thumbOffset = (maxWidth - thumbSize) * progress.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .size(thumbSize)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, VibeoPink, CircleShape)
                )
            }
        }
    }
}
