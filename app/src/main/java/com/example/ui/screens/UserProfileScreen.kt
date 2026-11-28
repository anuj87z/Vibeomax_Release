package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import com.example.ui.theme.HeartRed
import com.example.ui.theme.VibeoPink
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.PostItem
import com.example.data.model.StoryHighlightAlbum
import com.example.data.model.UserProfile
import com.example.ui.components.LocalMediaPlaybackActive
import com.example.ui.components.VibeoPlaybackCoordinator
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.ColorGraderEngine
import com.example.ui.theme.IosLiquidAuroraBackground
import com.example.ui.theme.LocalBottomDockClearance
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ProfileBannerPreset
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeAuraMood
import com.example.ui.theme.VibeoShimmerAsyncImage
import com.example.ui.theme.iosLiquidGlassPill
import com.example.ui.theme.iosSpringClickable
import com.example.ui.theme.liquidGlassPanel

@Composable
fun UserProfileScreen(
    userProfile: UserProfile,
    allPosts: List<PostItem>,
    savedPosts: List<PostItem> = allPosts.filter { it.isSaved },
    highlights: List<StoryHighlightAlbum> = emptyList(),
    visitorsCount: Int = 0,
    isCurrentUser: Boolean = true,
    isFollowing: Boolean = false,
    requestedSubTab: Int? = null,
    onConsumeRequestedSubTab: () -> Unit = {},
    onToggleFollow: () -> Unit = {},
    onMessageUser: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onOpenCreateStudio: () -> Unit = {},
    onOpenInstagramSettings: () -> Unit = {},
    onOpenLiquidGlassControl: () -> Unit = {},
    onOpenEditProfile: () -> Unit = {},
    onOpenProfileCustomizer: () -> Unit = {},
    onOpenWhoViewedProfile: () -> Unit = {},
    onOpenUpiVerification: () -> Unit = {},
    onOpenQrCodeModal: () -> Unit = {},
    onOpenCreatorInsights: () -> Unit = {},
    onOpenCloseFriendsManager: () -> Unit = {},
    onOpenFollowersModal: (String) -> Unit = {},
    onOpenNoteComposer: () -> Unit = {},
    onOpenStoryViewer: () -> Unit = {},
    onOpenPostOptions: (PostItem) -> Unit = {},
    onLikePost: (PostItem, Boolean?) -> Unit = { _, _ -> },
    onSavePost: (PostItem) -> Unit = {},
    onOpenComments: (PostItem) -> Unit = {},
    onOpenShare: (PostItem) -> Unit = {},
    onSendGiftStars: (PostItem) -> Unit = {},
    onOpenUpiTipForCreator: (UserProfile) -> Unit = {},
    onOpenUpiTipForPost: (PostItem) -> Unit = {},
    onOpenAudioPage: (String) -> Unit = {},
    onAddHighlight: (String, String, String) -> Unit = { _, _, _ -> },
    onSignOut: () -> Unit = {}
) {
    BackHandler(enabled = !isCurrentUser && onBack != null) {
        onBack?.invoke()
    }

    val glass = LocalLiquidGlass.current
    val isProfileActive = LocalMediaPlaybackActive.current
    val bottomDockClearance = LocalBottomDockClearance.current
    val bannerPreset = if (userProfile.isPremiumMax) {
        ProfileBannerPreset.fromId(userProfile.profileBannerPreset)
    } else {
        ProfileBannerPreset.MIDNIGHT_SAPPHIRE
    }
    val auraMood = if (userProfile.isPremiumMax) {
        VibeAuraMood.fromId(userProfile.vibeAuraMood)
    } else {
        VibeAuraMood.CREATOR_GRIND
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val vaultPrefs = remember(userProfile.username) {
        context.getSharedPreferences(
            "vibeo_profile_vault_${userProfile.username.lowercase()}",
            android.content.Context.MODE_PRIVATE
        )
    }

    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val profileScope = androidx.compose.runtime.rememberCoroutineScope()
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Posts, 1 = Reels, 2 = Saved, 3 = Tagged
    androidx.compose.runtime.LaunchedEffect(requestedSubTab) {
        if (requestedSubTab != null) {
            selectedSubTab = requestedSubTab
            onConsumeRequestedSubTab()
        }
    }
    var showAddHighlightDialog by remember { mutableStateOf(false) }
    var showCreateCollectionDialog by remember { mutableStateOf(false) }
    var newCollectionNameInput by remember { mutableStateOf("") }
    var newCollectionEmoji by remember { mutableStateOf("✨") }
    var selectedGridPostId by remember { mutableStateOf<String?>(null) }
    var peekedGridPost by remember { mutableStateOf<PostItem?>(null) }
    var selectedSavedCollection by remember { mutableStateOf("All Saved") }
    var customCollections by remember(userProfile.username) {
        val defaultCols = listOf("All Saved", "🎵 Music", "✈️ Travel", "💡 Inspo")
        val savedCols = vaultPrefs.getString("custom_collections_csv", null)
            ?.split("|")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        mutableStateOf((defaultCols + savedCols).distinct())
    }
    var archivedPostIds by remember(userProfile.username) {
        val savedIds = vaultPrefs.getStringSet("archived_post_ids", emptySet()) ?: emptySet()
        mutableStateOf(savedIds.toSet())
    }
    var postCollectionTags by remember(userProfile.username) {
        val rawMap = vaultPrefs.getString("post_collection_tags", "").orEmpty()
        val parsed = rawMap.split(";")
            .mapNotNull { entry ->
                val parts = entry.split("=")
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    parts[0] to parts[1]
                } else null
            }
            .toMap()
        mutableStateOf(parsed)
    }
    var showArchivedVault by remember { mutableStateOf(false) }
    var showFlipProfileCardModal by remember { mutableStateOf(false) }

    val ownProfilePosts = remember(allPosts, userProfile.username) {
        val cleanOwner = userProfile.username.trim().removePrefix("@")
        allPosts.filter { post ->
            post.creatorUsername.equals(cleanOwner, ignoreCase = true) ||
                post.collaboratorUsername.equals(cleanOwner, ignoreCase = true)
        }
    }

    val displayedPosts = remember(allPosts, ownProfilePosts, savedPosts, selectedSubTab, selectedSavedCollection, archivedPostIds, postCollectionTags, showArchivedVault, userProfile.username) {
        if (showArchivedVault) {
            ownProfilePosts.filter { archivedPostIds.contains(it.id) }
        } else {
            val base = when (selectedSubTab) {
                0 -> ownProfilePosts.filterNot { archivedPostIds.contains(it.id) }
                1 -> ownProfilePosts.filter {
                    !archivedPostIds.contains(it.id) &&
                        (it.mediaType == "REEL" ||
                            com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(it.mediaUrls))
                }
                2 -> {
                    when (selectedSavedCollection) {
                        "All Saved" -> savedPosts
                        "🎵 Music" -> savedPosts.filter { it.audioTitle.isNotBlank() || postCollectionTags[it.id] == "🎵 Music" }
                        "✈️ Travel" -> savedPosts.filter { it.location.isNotBlank() || postCollectionTags[it.id] == "✈️ Travel" }
                        "💡 Inspo" -> savedPosts.filter { it.likesCount >= 1L || it.isPinned || postCollectionTags[it.id] == "💡 Inspo" }
                        else -> savedPosts.filter { postCollectionTags[it.id] == selectedSavedCollection }
                    }
                }
                else -> {
                    val handle = userProfile.username.trim().removePrefix("@").lowercase()
                    allPosts.filter { post ->
                        !archivedPostIds.contains(post.id) && (
                            post.collaboratorUsername.equals(handle, ignoreCase = true) ||
                                post.taggedUsersList.any { it.equals(handle, ignoreCase = true) } ||
                                post.caption.contains("@$handle", ignoreCase = true)
                            )
                    }
                }
            }
            base.sortedByDescending { it.isPinned }
        }
    }

    val totalReach = remember(ownProfilePosts) { ownProfilePosts.sumOf { it.viewsCount } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.backgroundColor)
    ) {
        IosLiquidAuroraBackground(
            modifier = Modifier.fillMaxSize(),
            primaryOrbColor = bannerPreset.ringColor,
            secondaryOrbColor = glass.accentColor
        )

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(bottom = bottomDockClearance + 20.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .testTag("profile_screen")
        ) {
            item(span = { GridItemSpan(3) }) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Customizable Profile Hero Banner + Top Action Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(bannerPreset.brush)
                            .border(0.8.dp, bannerPreset.ringColor.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                            .padding(16.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Top Handle Row + Quick Controls (Non-Overlapping)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    if (!isCurrentUser && onBack != null) {
                                        IconButton(
                                            onClick = onBack,
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.35f))
                                                .testTag("peer_profile_back_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    if (userProfile.isPrivateAccount) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Private Account",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = userProfile.username,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (userProfile.isVerified) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = "Vibeo Verified",
                                            tint = if (userProfile.isPremiumMax) Color(0xFFFBBF24) else VerifiedBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isCurrentUser) {
                                        // Customize Profile Color & Banner Button (₹400 Vibeo Premium Max Exclusive)
                                        ProfileHeaderCircleButton(
                                            icon = if (userProfile.isPremiumMax) Icons.Default.Palette else Icons.Default.Lock,
                                            contentDescription = "Customize Profile Color UI (₹400 Premium)",
                                            tint = if (userProfile.isPremiumMax) bannerPreset.ringColor else Color(0xFFFBBF24),
                                            iconSize = 19.dp,
                                            testTag = "profile_customizer_button",
                                            onClick = {
                                                if (userProfile.isPremiumMax) onOpenProfileCustomizer()
                                                else onOpenUpiVerification()
                                            }
                                        )
                                        ProfileHeaderCircleButton(
                                            icon = Icons.Default.Add,
                                            contentDescription = "Create",
                                            iconSize = 22.dp,
                                            onClick = onOpenCreateStudio
                                        )
                                        ProfileHeaderCircleButton(
                                            icon = Icons.Default.Menu,
                                            contentDescription = "Settings and Activity",
                                            iconSize = 22.dp,
                                            testTag = "profile_settings_menu_button",
                                            onClick = onOpenInstagramSettings
                                        )
                                    } else {
                                        ProfileHeaderCircleButton(
                                            icon = Icons.Default.QrCode2,
                                            contentDescription = "Share Profile QR",
                                            iconSize = 20.dp,
                                            testTag = "peer_share_qr_button",
                                            onClick = onOpenQrCodeModal
                                        )
                                    }
                                }
                            }

                            // Avatar with Instagram-style Floating Note Bubble + Live Stats
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 26.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Exact 92.dp anchor Box keeps the avatar circle 100% flush with
                                // Name/Bio and vertically centered with Posts/Followers/Following.
                                // The floating Note bubble uses offset(y) so its height never shifts the circle.
                                Box(
                                    modifier = Modifier.size(92.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(bannerPreset.ringColor, glass.accentColor)
                                                )
                                            )
                                            .padding(3.dp)
                                            .clip(CircleShape)
                                            .background(glass.backgroundColor)
                                            .padding(2.dp)
                                            .iosSpringClickable {
                                                if (isCurrentUser) onOpenEditProfile() else onOpenStoryViewer()
                                            }
                                    ) {
                                        VibeoShimmerAsyncImage(
                                            model = userProfile.avatarUrl,
                                            contentDescription = userProfile.username,
                                            contentScale = ContentScale.Crop,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                    if (isCurrentUser) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(VerifiedBlue)
                                                .border(2.dp, glass.backgroundColor, CircleShape)
                                                .clickable { onOpenEditProfile() }
                                                .testTag("profile_quick_change_dp_badge"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Change Profile DP",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }

                                    // Floating Instagram Note Cloud Bubble Above Avatar
                                    if (isCurrentUser || userProfile.noteText.isNotBlank() || userProfile.noteMusic.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .offset(y = (-22).dp)
                                                .widthIn(min = 58.dp, max = 92.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color(0xFF1A1C23))
                                                .border(1.dp, bannerPreset.ringColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                                .iosSpringClickable {
                                                    if (isCurrentUser) onOpenNoteComposer()
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                .testTag("profile_note_bubble")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                if (userProfile.noteMusic.isNotBlank()) {
                                                    Icon(
                                                        imageVector = Icons.Default.MusicNote,
                                                        contentDescription = null,
                                                        tint = bannerPreset.ringColor,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                }
                                                val voicePrefix = if (userProfile.noteVoiceDurationSec > 0) "🎙️ ${userProfile.noteVoiceDurationSec}s • " else ""
                                                val displayNote = (voicePrefix + userProfile.noteText).ifBlank {
                                                    if (userProfile.noteMusic.isNotBlank()) {
                                                        userProfile.noteMusic.substringBefore(" [")
                                                    } else {
                                                        "+ Add note..."
                                                    }
                                                }
                                                Text(
                                                    text = displayNote,
                                                    fontSize = 10.sp,
                                                    lineHeight = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    StatCounterColumn(
                                        count = ownProfilePosts.count { !archivedPostIds.contains(it.id) }.toLong(),
                                        label = "posts",
                                        onClick = {
                                            selectedSubTab = 0
                                            showArchivedVault = false
                                            profileScope.launch {
                                                gridState.animateScrollToItem(if (ownProfilePosts.isNotEmpty()) 1 else 0)
                                            }
                                        }
                                    )
                                    StatCounterColumn(
                                        count = userProfile.followersCount,
                                        label = "followers",
                                        onClick = { onOpenFollowersModal("Followers") }
                                    )
                                    StatCounterColumn(
                                        count = userProfile.followingCount,
                                        label = "following",
                                        onClick = { onOpenFollowersModal("Following") }
                                    )
                                }
                            }

                            // Name, Vibe Check Aura Pill, Bio & UPI Blue Tick Status
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = userProfile.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    if (userProfile.pronouns.isNotBlank()) {
                                        Text(
                                            text = userProfile.pronouns,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.62f)
                                        )
                                    }
                                    // Vibe Check Mood Aura Pill
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(auraMood.badgeColor.copy(alpha = 0.22f))
                                            .border(1.dp, auraMood.badgeColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                            .then(
                                                if (isCurrentUser) {
                                                    Modifier.iosSpringClickable {
                                                        if (userProfile.isPremiumMax) onOpenProfileCustomizer()
                                                        else onOpenUpiVerification()
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (isCurrentUser && !userProfile.isPremiumMax) {
                                                "🔒 ${auraMood.emoji} ${auraMood.label}"
                                            } else {
                                                "${auraMood.emoji} ${auraMood.label}"
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                if (userProfile.category.isNotBlank() || userProfile.districtOrTehsil.isNotBlank()) {
                                    Text(
                                        text = buildString {
                                            if (userProfile.category.isNotBlank()) append(userProfile.category)
                                            if (userProfile.districtOrTehsil.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append("📍 ${userProfile.districtOrTehsil} (${userProfile.radiusKm}km)")
                                            }
                                        },
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                if (userProfile.bio.isNotBlank()) {
                                    Text(
                                        text = userProfile.bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        lineHeight = 18.sp
                                    )
                                }

                                if (userProfile.website.isNotBlank()) {
                                    var showMoreBioLinks by remember { mutableStateOf(false) }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable { showMoreBioLinks = !showMoreBioLinks }
                                            .testTag("profile_multi_links_row")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Link,
                                            contentDescription = null,
                                            tint = bannerPreset.ringColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${userProfile.website} and 2 others",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = bannerPreset.ringColor
                                        )
                                    }
                                    androidx.compose.animation.AnimatedVisibility(visible = showMoreBioLinks) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier
                                                .padding(top = 3.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.Black.copy(alpha = 0.42f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "🔗 ${userProfile.website}",
                                                fontSize = 11.sp,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "🎬 youtube.com/@${userProfile.username}",
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                            Text(
                                                text = "⚡ vibeomax.in/${userProfile.username}",
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }

                                // Instagram-Style Playable Music-in-Bio Anthem Pill
                                if (userProfile.noteMusic.isNotBlank()) {
                                    val bioTrack = remember(userProfile.noteMusic) {
                                        com.example.ui.components.VibeoMusicCatalog.resolveTrackByTag(userProfile.noteMusic)
                                    }
                                    val playingBioTrackId by com.example.ui.components.RealMusicSynthesizer.playingTrackId.collectAsState()
                                    val isBioSongPlaying by com.example.ui.components.RealMusicSynthesizer.isPlaying.collectAsState()
                                    val bioOwnerId = remember(userProfile.username) { "profile_bio_${userProfile.username}" }
                                    DisposableEffect(bioOwnerId) {
                                        onDispose {
                                            VibeoPlaybackCoordinator.releaseOwner(bioOwnerId)
                                        }
                                    }
                                    androidx.compose.runtime.LaunchedEffect(isProfileActive) {
                                        if (!isProfileActive) {
                                            VibeoPlaybackCoordinator.releaseOwner(bioOwnerId)
                                        }
                                    }
                                    val isThisBioTrackActive = isBioSongPlaying &&
                                        playingBioTrackId == bioTrack.id &&
                                        VibeoPlaybackCoordinator.isOwner(bioOwnerId)

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.Black.copy(alpha = 0.38f))
                                            .border(0.8.dp, bannerPreset.ringColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                                            .clickable {
                                                if (isThisBioTrackActive) {
                                                    VibeoPlaybackCoordinator.releaseOwner(bioOwnerId)
                                                } else {
                                                    VibeoPlaybackCoordinator.claimOwner(bioOwnerId)
                                                    com.example.ui.components.RealMusicSynthesizer.playTrack(bioTrack)
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                            .testTag("profile_bio_music_pill")
                                    ) {
                                        Text(
                                            text = if (isThisBioTrackActive) "⏸" else "▶",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isThisBioTrackActive) CloseFriendsGreen else bannerPreset.ringColor
                                        )
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = "Bio Song",
                                            tint = if (isThisBioTrackActive) CloseFriendsGreen else Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = userProfile.noteMusic.substringBefore(" ["),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.clickable {
                                                onOpenAudioPage(userProfile.noteMusic)
                                            }
                                        )
                                    }
                                }

                                // Instagram Profile Wonderwall / Sticky Fan Notes + Creator Achievements Badges Row
                                var showProfileStickyNotes by remember { mutableStateOf(false) }
                                var showCreatorAchievements by remember { mutableStateOf(false) }
                                var pinnedCustomProfileNote by remember { mutableStateOf("") }
                                var playingVoiceBio by remember { mutableStateOf(false) }
                                var showAccountStatusBanner by remember { mutableStateOf(false) }
                                androidx.compose.runtime.LaunchedEffect(playingVoiceBio) {
                                    if (playingVoiceBio) {
                                        kotlinx.coroutines.delay(5000L)
                                        playingVoiceBio = false
                                    }
                                }
                                androidx.compose.runtime.LaunchedEffect(showAccountStatusBanner) {
                                    if (showAccountStatusBanner) {
                                        kotlinx.coroutines.delay(2800L)
                                        showAccountStatusBanner = false
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                                        .padding(top = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.Black.copy(alpha = 0.34f))
                                            .border(0.7.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                                            .clickable { showProfileStickyNotes = !showProfileStickyNotes }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                            .testTag("profile_wonderwall_notes_pill")
                                    ) {
                                        Text(
                                            text = if (pinnedCustomProfileNote.isNotBlank()) {
                                                "📌 $pinnedCustomProfileNote"
                                            } else {
                                                "📌 Notes (3)"
                                            },
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.Black.copy(alpha = 0.34f))
                                            .border(0.7.dp, Color(0xFFFBBF24).copy(alpha = 0.45f), RoundedCornerShape(50))
                                            .clickable { showCreatorAchievements = !showCreatorAchievements }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                            .testTag("profile_achievements_pill")
                                    ) {
                                        Text(
                                            text = "🏆 4 Badges",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFBBF24)
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (playingVoiceBio) Color(0xFFEC4899).copy(alpha = 0.28f)
                                                else Color.Black.copy(alpha = 0.34f)
                                            )
                                            .border(0.7.dp, Color(0xFFEC4899).copy(alpha = 0.55f), RoundedCornerShape(50))
                                            .clickable { playingVoiceBio = !playingVoiceBio }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                            .testTag("profile_voice_bio_pill")
                                    ) {
                                        Text(
                                            text = if (playingVoiceBio) "🎙️ 0:05 ılı" else "🎙️ Voice Bio",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (playingVoiceBio) Color.White else Color(0xFFF472B6)
                                        )
                                    }

                                    val isShadowbannedProfile = userProfile.isShadowbanned
                                    val statusPillColor = if (isShadowbannedProfile) Color(0xFFEF4444) else Color(0xFF10B981)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(statusPillColor.copy(alpha = 0.18f))
                                            .border(0.7.dp, statusPillColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                                            .clickable { showAccountStatusBanner = !showAccountStatusBanner }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                            .testTag("profile_account_status_pill")
                                    ) {
                                        Text(
                                            text = if (isShadowbannedProfile) "⛔ SHADOWBANNED" else "🛡️ Eligible ✓",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusPillColor
                                        )
                                    }
                                }
                                androidx.compose.animation.AnimatedVisibility(visible = showAccountStatusBanner) {
                                    val isShadowbannedBanner = userProfile.isShadowbanned
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background((if (isShadowbannedBanner) Color(0xFF7F1D1D) else Color(0xFF064E3B)).copy(alpha = 0.90f))
                                            .border(0.8.dp, if (isShadowbannedBanner) Color(0xFFEF4444) else Color(0xFF10B981), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (isShadowbannedBanner) {
                                                "🚨 SHADOWBANNED: Account restricted from Explore & Reels by Admin"
                                            } else {
                                                "🛡️ Account Status: 0 Strikes • 100% Eligible for Explore, Reels & Monetization"
                                            },
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isShadowbannedBanner) Color(0xFFFECACA) else Color(0xFFA7F3D0)
                                        )
                                    }
                                }
                                androidx.compose.animation.AnimatedVisibility(visible = showProfileStickyNotes) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        listOf("🔥 Best Feed", "👑 Creator GOAT", "💯 Pure Vibe").forEach { noteChip ->
                                            val isSelected = pinnedCustomProfileNote == noteChip
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isSelected) bannerPreset.ringColor
                                                        else Color.Black.copy(alpha = 0.48f)
                                                    )
                                                    .border(0.7.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        pinnedCustomProfileNote = if (isSelected) "" else noteChip
                                                        showProfileStickyNotes = false
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = noteChip,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                                androidx.compose.animation.AnimatedVisibility(visible = showCreatorAchievements) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        listOf("🔥 Trendsetter", "🎬 Reels Pro", "⚡ Streak 100", "💎 OG Creator").forEach { badgeLabel ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.Black.copy(alpha = 0.55f))
                                                    .border(0.7.dp, Color(0xFFFBBF24).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = badgeLabel,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFFDE68A)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Instagram Professional Dashboard Card (Minimalist Glass Box) - Current User Only
                            if (isCurrentUser) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black.copy(alpha = 0.42f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                        .iosSpringClickable { onOpenCreatorInsights() }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("professional_dashboard_card"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Professional dashboard",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${formatCount(totalReach)} accounts reached • $visitorsCount profile visitors",
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.74f)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                            contentDescription = "Analytics",
                                            tint = bannerPreset.ringColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Insights",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = bannerPreset.ringColor
                                        )
                                    }
                                }
                            }

                            // Primary Action Buttons Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isCurrentUser) {
                                    InstagramProfileButton(
                                        text = "Edit profile",
                                        onClick = onOpenEditProfile,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("edit_profile_button")
                                    )
                                    InstagramProfileButton(
                                        text = "Share profile",
                                        onClick = onOpenQrCodeModal,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("qr_profile_button")
                                    )
                                    // Instagram 2-Sided 3D Flip Profile Card Button
                                    Box(
                                        modifier = Modifier
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .border(0.8.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                            .clickable { showFlipProfileCardModal = true }
                                            .padding(horizontal = 10.dp)
                                            .testTag("profile_flip_card_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "🪪 Card",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black.copy(alpha = 0.42f))
                                            .border(0.8.dp, bannerPreset.ringColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                            .iosSpringClickable(onClick = onOpenWhoViewedProfile)
                                            .testTag("who_viewed_profile_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Visibility,
                                            contentDescription = "Profile Visitors",
                                            tint = bannerPreset.ringColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    // Peer Profile Actions: Follow / Following + Message + Tip + Share QR (Non-Overlapping)
                                    Button(
                                        onClick = onToggleFollow,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isFollowing) Color.Black.copy(alpha = 0.45f) else bannerPreset.ringColor,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        border = if (isFollowing) androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .testTag("peer_follow_button")
                                    ) {
                                        Text(
                                            text = if (isFollowing) "Following" else "Follow",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = onMessageUser,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.Black.copy(alpha = 0.45f),
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .testTag("peer_message_button")
                                    ) {
                                        Text(
                                            text = "Message",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenUpiTipForCreator(userProfile) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF10B981),
                                            contentColor = Color.Black
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("peer_upi_tip_button")
                                    ) {
                                        Text(
                                            text = "⚡ Tip ₹10",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.Black.copy(alpha = 0.45f))
                                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                                .iosSpringClickable(onClick = onOpenQrCodeModal)
                                                .testTag("peer_share_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.QrCode2,
                                                contentDescription = "Share Profile QR",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                    // Minimalist Compact Badges Strip (Current User Only)
                    if (isCurrentUser) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                QuickToolChip(
                                    icon = Icons.Default.Verified,
                                    label = when {
                                        userProfile.isPremiumMax -> "👑 Vibeo Premium (₹400) Active"
                                        userProfile.isVerified -> "✓ Standard Badge (Upgrade ₹400 for Color UI)"
                                        else -> "👑 Vibeo Premium (₹200 Badge / ₹400 Color UI)"
                                    },
                                    iconTint = if (userProfile.isPremiumMax) Color(0xFFFBBF24) else VerifiedBlue,
                                    onClick = onOpenUpiVerification
                                )
                            }
                            item {
                                QuickToolChip(
                                    icon = if (userProfile.isPremiumMax) Icons.Default.Palette else Icons.Default.Lock,
                                    label = if (userProfile.isPremiumMax) "Profile Color UI Studio" else "Profile Color UI (🔒 ₹400)",
                                    iconTint = Color(0xFFFBBF24),
                                    onClick = {
                                        if (userProfile.isPremiumMax) onOpenProfileCustomizer()
                                        else onOpenUpiVerification()
                                    }
                                )
                            }
                            item {
                                QuickToolChip(
                                    icon = Icons.Default.Star,
                                    label = "Close Friends (${userProfile.closeFriendsList.size})",
                                    iconTint = CloseFriendsGreen,
                                    onClick = onOpenCloseFriendsManager
                                )
                            }
                            item {
                                QuickToolChip(
                                    icon = Icons.Default.Visibility,
                                    label = "Visitors ($visitorsCount)",
                                    iconTint = bannerPreset.ringColor,
                                    onClick = onOpenWhoViewedProfile
                                )
                            }
                        }
                    }
                }
            }

            // Story Highlights Tray in its own full-span grid item for smooth vertical scrolling
            if (highlights.isNotEmpty() || isCurrentUser) {
                item(span = { GridItemSpan(3) }) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        items(highlights, key = { it.id }) { album ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(68.dp)
                                    .iosSpringClickable(onClick = onOpenStoryViewer)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, bannerPreset.ringColor.copy(alpha = 0.6f), CircleShape)
                                        .padding(4.dp)
                                ) {
                                    VibeoShimmerAsyncImage(
                                        model = album.coverUrl,
                                        contentDescription = album.title,
                                        contentScale = ContentScale.Crop,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = album.title,
                                    fontSize = 11.sp,
                                    color = glass.primaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isCurrentUser) {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(68.dp)
                                        .clickable { showAddHighlightDialog = true }
                                        .testTag("new_highlight_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(CircleShape)
                                            .background(glass.surfaceColor)
                                            .border(1.dp, glass.borderColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "New Highlight", tint = glass.primaryTextColor)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = "New", fontSize = 11.sp, color = glass.secondaryTextColor)
                                }
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(3) }) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(4.dp))

                    // Sliding iOS 18 Liquid Glass Sub-Navigation Pill: Posts | Reels | Saved | Tagged
                    val tabs = remember(isCurrentUser) {
                        if (isCurrentUser) {
                            listOf(
                                Triple(0, Icons.Default.GridOn, "Posts"),
                                Triple(1, Icons.Default.Movie, "Reels"),
                                Triple(2, Icons.Default.BookmarkBorder, "Saved"),
                                Triple(3, Icons.Default.PersonPin, "Tagged")
                            )
                        } else {
                            listOf(
                                Triple(0, Icons.Default.GridOn, "Posts"),
                                Triple(1, Icons.Default.Movie, "Reels"),
                                Triple(3, Icons.Default.PersonPin, "Tagged")
                            )
                        }
                    }
                    androidx.compose.foundation.layout.BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .height(46.dp)
                            .iosLiquidGlassPill(cornerRadius = 23.dp)
                            .padding(4.dp)
                    ) {
                        val tabSlotWidth = maxWidth / tabs.size.toFloat()
                        val activeTabIndex = tabs.indexOfFirst { it.first == selectedSubTab }.coerceAtLeast(0)
                        val tabLensOffset by androidx.compose.animation.core.animateDpAsState(
                            targetValue = tabSlotWidth * activeTabIndex,
                            animationSpec = glass.scaledSpring(),
                            label = "profile_subtab_liquid_lens"
                        )
                        // Sliding Refractive Liquid Glass Droplet
                        Box(
                            modifier = Modifier
                                .offset {
                                    androidx.compose.ui.unit.IntOffset(tabLensOffset.roundToPx(), 0)
                                }
                                .width(tabSlotWidth)
                                .height(38.dp)
                                .iosLiquidGlassPill(
                                    cornerRadius = 19.dp,
                                    isSelected = true,
                                    glowColor = bannerPreset.ringColor
                                )
                        )
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tabs.forEach { (idx, icon, label) ->
                                val active = selectedSubTab == idx
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .iosSpringClickable { selectedSubTab = idx }
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (active) glass.primaryTextColor else glass.secondaryTextColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (active) glass.primaryTextColor else glass.secondaryTextColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Creator Milestone & Archive Vault Quick Bar (For Current User)
                    if (isCurrentUser) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                .liquidGlassPanel(cornerRadius = 16.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🏆 Creator Milestone • ${totalReach.coerceAtLeast(120L)} / 10K Reach",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = glass.primaryTextColor
                                )
                                Text(
                                    text = "Profile 100% Complete • Long-press any post to Quick Peek or Archive",
                                    fontSize = 9.5.sp,
                                    color = glass.secondaryTextColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (showArchivedVault) VibeoPink else glass.surfaceColor)
                                    .border(1.dp, glass.borderColor, RoundedCornerShape(10.dp))
                                    .clickable { showArchivedVault = !showArchivedVault }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("profile_archive_vault_toggle")
                            ) {
                                Text(
                                    text = if (showArchivedVault) "📦 Exit Archive (${archivedPostIds.size})" else "📦 Archive (${archivedPostIds.size})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (showArchivedVault) Color.White else glass.primaryTextColor
                                )
                            }
                        }
                    }

                    // Saved Collections Filter Bar when Saved Tab is selected
                    if (selectedSubTab == 2 && !showArchivedVault) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(customCollections, key = { it }) { colName ->
                                val activeCol = selectedSavedCollection == colName
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (activeCol) VerifiedBlue else glass.surfaceColor)
                                        .border(1.dp, glass.borderColor, RoundedCornerShape(14.dp))
                                        .clickable { selectedSavedCollection = colName }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = colName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (activeCol) Color.White else glass.primaryTextColor
                                    )
                                }
                            }
                            item {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(glass.surfaceColor)
                                        .border(1.dp, VibeoPink, RoundedCornerShape(14.dp))
                                        .clickable {
                                            newCollectionNameInput = ""
                                            newCollectionEmoji = "✨"
                                            showCreateCollectionDialog = true
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("profile_new_saved_collection_button")
                                ) {
                                    Text(
                                        text = "+ New Collection",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VibeoPink
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty State when 0 Posts / 0 Reels / 0 Saved / 0 Tagged (Clean Minimalist Instagram Style)
            if (displayedPosts.isEmpty()) {
                item(span = { GridItemSpan(3) }) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, glass.borderColor.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (selectedSubTab) {
                                    1 -> Icons.Default.Movie
                                    2 -> Icons.Default.BookmarkBorder
                                    3 -> Icons.Default.PersonPin
                                    else -> Icons.Default.AddAPhoto
                                },
                                contentDescription = null,
                                tint = glass.secondaryTextColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when (selectedSubTab) {
                                1 -> "No Reels Yet"
                                2 -> "No Saved Posts"
                                3 -> "Photos and Videos of You"
                                else -> "No Posts Yet"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedSubTab == 3) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "When people tag you in photos or invite you as a collaborator, they'll appear here.",
                                fontSize = 12.sp,
                                color = glass.secondaryTextColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = displayedPosts.distinctBy { it.id },
                    key = { it.id },
                    contentType = { it.mediaType }
                ) { post ->
                    val tileThumbUrl = remember(post.mediaUrls) {
                        com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(
                            post.mediaUrlList.firstOrNull() ?: ""
                        )
                    }
                    val tileColorFilter = remember(post.filterPreset) {
                        ColorGraderEngine.buildColorFilter(post.filterPreset)
                    }
                    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .combinedClickable(
                                onClick = { selectedGridPostId = post.id },
                                onLongClick = { peekedGridPost = post }
                            )
                            .testTag("profile_grid_tile_${post.id}")
                    ) {
                        VibeoShimmerAsyncImage(
                            model = tileThumbUrl,
                            contentDescription = post.caption,
                            contentScale = ContentScale.Crop,
                            colorFilter = tileColorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (post.isPinned) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "📌",
                                    fontSize = 11.sp
                                )
                            }
                        }
                        if (post.giftStarsCount > 0L) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "✨ ${post.giftStarsCount}",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        if (post.mediaType == "REEL" || com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(post.mediaUrls)) {
                            Icon(
                                imageVector = Icons.Default.Movie,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(16.dp)
                            )
                        } else if (post.mediaUrlList.size > 1) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "1/${post.mediaUrlList.size}",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Long-Press Quick Post Peek Modal (Instagram-style Floating Glass Preview)
    val activePeekPost = peekedGridPost
    if (activePeekPost != null) {
        Dialog(onDismissRequest = { peekedGridPost = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 26.dp, extraAlpha = 0.2f)
                    .padding(12.dp)
                    .testTag("profile_post_peek_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VibeoShimmerAsyncImage(
                            model = activePeekPost.creatorAvatar,
                            contentDescription = activePeekPost.creatorUsername,
                            contentScale = ContentScale.Crop,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "@${activePeekPost.creatorUsername}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = glass.primaryTextColor
                        )
                    }
                    Text(
                        text = "Quick Peek ✨",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = VibeoPink
                    )
                }

                val peekFirstUrl = activePeekPost.mediaUrlList.firstOrNull() ?: ""
                val isPeekVideo = activePeekPost.mediaType == "REEL" ||
                    activePeekPost.mediaType == "VIDEO" ||
                    com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(peekFirstUrl)
                if (isPeekVideo) {
                    com.example.ui.components.VibeoVideoPlayer(
                        videoUrl = peekFirstUrl,
                        thumbnailUrl = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(peekFirstUrl),
                        isPaused = !isProfileActive,
                        isMuted = !isProfileActive,
                        filterPreset = activePeekPost.filterPreset,
                        brightness = activePeekPost.brightness.toFloat(),
                        contrast = activePeekPost.contrast.toFloat(),
                        saturation = activePeekPost.saturation.toFloat(),
                        showLiveBadge = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else {
                    VibeoShimmerAsyncImage(
                        model = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(peekFirstUrl),
                        contentDescription = activePeekPost.caption,
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorGraderEngine.buildColorFilter(activePeekPost.filterPreset),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }

                if (activePeekPost.caption.isNotBlank()) {
                    Text(
                        text = activePeekPost.caption,
                        fontSize = 12.sp,
                        color = glass.primaryTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        onLikePost(activePeekPost, null)
                        peekedGridPost = null
                    }) {
                        Icon(
                            imageVector = if (activePeekPost.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (activePeekPost.isLiked) HeartRed else glass.primaryTextColor
                        )
                    }
                    IconButton(onClick = {
                        val target = activePeekPost
                        peekedGridPost = null
                        onOpenComments(target)
                    }) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = "Comment",
                            tint = glass.primaryTextColor
                        )
                    }
                    IconButton(onClick = {
                        val target = activePeekPost
                        peekedGridPost = null
                        onOpenShare(target)
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Share",
                            tint = glass.primaryTextColor
                        )
                    }
                    IconButton(onClick = {
                        val target = activePeekPost
                        peekedGridPost = null
                        selectedGridPostId = target.id
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open Full Post",
                            tint = VibeoPink
                        )
                    }
                    if (isCurrentUser) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(glass.surfaceColor)
                                .border(1.dp, glass.borderColor, RoundedCornerShape(10.dp))
                                .clickable {
                                    val updatedArchived = if (archivedPostIds.contains(activePeekPost.id)) {
                                        archivedPostIds - activePeekPost.id
                                    } else {
                                        archivedPostIds + activePeekPost.id
                                    }
                                    archivedPostIds = updatedArchived
                                    vaultPrefs.edit()
                                        .putStringSet("archived_post_ids", updatedArchived)
                                        .apply()
                                    peekedGridPost = null
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (archivedPostIds.contains(activePeekPost.id)) "Unarchive 📦" else "Archive 📦",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = glass.primaryTextColor
                            )
                        }
                    }
                }

                // Assign Post to Saved Collection Chips inside Quick Peek
                val assignableCols = customCollections.filterNot { it == "All Saved" }
                if (assignableCols.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(assignableCols) { colLabel ->
                            val isTagged = postCollectionTags[activePeekPost.id] == colLabel
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isTagged) VerifiedBlue else glass.surfaceColor)
                                    .border(0.8.dp, glass.borderColor, RoundedCornerShape(10.dp))
                                    .clickable {
                                        val updatedMap = postCollectionTags.toMutableMap().apply {
                                            if (isTagged) remove(activePeekPost.id) else put(activePeekPost.id, colLabel)
                                        }
                                        postCollectionTags = updatedMap
                                        val serialized = updatedMap.entries.joinToString(";") { "${it.key}=${it.value}" }
                                        vaultPrefs.edit().putString("post_collection_tags", serialized).apply()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isTagged) "✓ $colLabel" else "+ $colLabel",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTagged) Color.White else glass.primaryTextColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom Saved Collection Creator Dialog (Instagram Saved Organizer)
    if (showCreateCollectionDialog) {
        Dialog(onDismissRequest = { showCreateCollectionDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.22f)
                    .border(1.dp, glass.borderColor, RoundedCornerShape(24.dp))
                    .padding(18.dp)
                    .testTag("create_saved_collection_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "New Saved Collection",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = glass.primaryTextColor
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("✨", "🎬", "🔥", "💎", "🛍️", "🏋️").forEach { emo ->
                        val active = newCollectionEmoji == emo
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (active) VerifiedBlue else glass.surfaceColor)
                                .border(1.dp, glass.borderColor, CircleShape)
                                .clickable { newCollectionEmoji = emo },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emo, fontSize = 16.sp)
                        }
                    }
                }
                OutlinedTextField(
                    value = newCollectionNameInput,
                    onValueChange = { newCollectionNameInput = it },
                    placeholder = { Text("Collection name (e.g. Aesthetic Reels)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showCreateCollectionDialog = false }) {
                        Text("Cancel", color = glass.secondaryTextColor)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val cleanTitle = newCollectionNameInput.trim()
                                .ifBlank { "Favorites #${customCollections.size - 3}" }
                            val finalLabel = "$newCollectionEmoji $cleanTitle"
                            if (!customCollections.contains(finalLabel)) {
                                val updatedCols = customCollections + finalLabel
                                customCollections = updatedCols
                                vaultPrefs.edit()
                                    .putString("custom_collections_csv", updatedCols.joinToString("|"))
                                    .apply()
                            }
                            selectedSavedCollection = finalLabel
                            showCreateCollectionDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Create", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Full-Screen Instagram Post Detail Modal when tapping a Profile Grid Tile
    val inspectedGridPost = displayedPosts.find { it.id == selectedGridPostId }
    if (inspectedGridPost != null) {
        Dialog(
            onDismissRequest = { selectedGridPostId = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(glass.backgroundColor)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                // Top Bar ("Posts • @username")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { selectedGridPostId = null }) {
                        Text(
                            text = "← Back",
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = userProfile.username.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = glass.secondaryTextColor
                        )
                        Text(
                            text = if (inspectedGridPost.mediaType == "REEL") "Reels" else "Posts",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor
                        )
                    }
                    TextButton(
                        onClick = {
                            onOpenPostOptions(inspectedGridPost)
                        }
                    ) {
                        Text(
                            text = "Manage •••",
                            color = glass.accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = glass.borderColor.copy(alpha = 0.5f))

                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomDockClearance + 20.dp)
                ) {
                    item {
                        PostCardItem(
                            post = inspectedGridPost,
                            onLikePost = { force -> onLikePost(inspectedGridPost, force) },
                            onSavePost = { onSavePost(inspectedGridPost) },
                            onFollowCreator = {},
                            onOpenComments = { onOpenComments(inspectedGridPost) },
                            onOpenShare = { onOpenShare(inspectedGridPost) },
                            onOpenOptions = { onOpenPostOptions(inspectedGridPost) },
                            onOpenCreatorProfile = { selectedGridPostId = null },
                            onOpenCollaboratorProfile = {},
                            onSendGiftStars = { onSendGiftStars(inspectedGridPost) },
                            onOpenUpiTip = { onOpenUpiTipForPost(inspectedGridPost) },
                            onOpenAudioPage = onOpenAudioPage,
                            isPlaybackActive = isProfileActive
                        )
                    }
                }
            }
        }
    }

    if (showAddHighlightDialog) {
        AddHighlightModalDialog(
            onDismiss = { showAddHighlightDialog = false },
            onConfirm = { title, emoji, coverUrl ->
                onAddHighlight(
                    title,
                    emoji,
                    coverUrl
                )
                showAddHighlightDialog = false
            }
        )
    }

    if (showFlipProfileCardModal) {
        var isCardFlippedToQr by remember { mutableStateOf(false) }
        var cardBackdropStyle by remember { mutableStateOf("LIQUID_GLASS") }
        val flipRotationY by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (isCardFlippedToQr) 180f else 0f,
            animationSpec = glass.scaledSpring(),
            label = "profile_card_3d_flip"
        )
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showFlipProfileCardModal = false }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_flip_card_modal")
            ) {
                // 3D Two-Sided Flip Card Container
                val cardBrush = when (cardBackdropStyle) {
                    "ROYAL_GOLD" -> Brush.linearGradient(listOf(Color(0xFF2E1505), Color(0xFF78350F), Color(0xFF1C0D04)))
                    "CYBER_NEON" -> Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF0F172A)))
                    else -> bannerPreset.brush
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationY = flipRotationY
                            cameraDistance = 16f * density
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .background(cardBrush)
                        .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                        .clickable { isCardFlippedToQr = !isCardFlippedToQr }
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (flipRotationY <= 90f) {
                        // SIDE A: Creator Digital Profile Card (Bio, Song, Stats)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "🪪 SIDE A • CREATOR CARD (TAP TO FLIP 🔄)",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            VibeoShimmerAsyncImage(
                                model = userProfile.avatarUrl,
                                contentDescription = userProfile.username,
                                contentScale = ContentScale.Crop,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, Color.White, CircleShape)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "@${userProfile.username}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                                if (userProfile.isVerified) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Verified",
                                        tint = if (userProfile.isPremiumMax) Color(0xFFFBBF24) else VerifiedBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (userProfile.pronouns.isNotBlank()) "${userProfile.fullName} • ${userProfile.pronouns}" else userProfile.fullName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            if (userProfile.bio.isNotBlank()) {
                                Text(
                                    text = userProfile.bio,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.9f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 3
                                )
                            }
                            if (userProfile.noteMusic.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.Black.copy(alpha = 0.42f))
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "🎵 ${userProfile.noteMusic.substringBefore(" [")}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    } else {
                        // SIDE B: Scannable QR Nametag (Mirrored back so text reads normally at 180 deg)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.graphicsLayer { rotationY = 180f }
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "📲 SIDE B • SCANNABLE QR NAMETAG (TAP TO FLIP 🔄)",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(132.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White)
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = "QR Nametag",
                                    tint = Color.Black,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = "vibeomax.in/@${userProfile.username}",
                                fontFamily = RobotoMonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "Scan or share this 2-sided Instagram Profile Card with friends",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Bottom Controls: Flip Toggle, Backdrop Style, Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VerifiedBlue)
                            .clickable { isCardFlippedToQr = !isCardFlippedToQr }
                            .padding(vertical = 10.dp)
                            .testTag("flip_card_toggle_side_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCardFlippedToQr) "🔄 Flip to Bio" else "🔄 Flip to QR",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                            .clickable {
                                cardBackdropStyle = when (cardBackdropStyle) {
                                    "LIQUID_GLASS" -> "ROYAL_GOLD"
                                    "ROYAL_GOLD" -> "CYBER_NEON"
                                    else -> "LIQUID_GLASS"
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🎨 Backdrop",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                            .clickable { showFlipProfileCardModal = false }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Done",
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

@Composable
private fun InstagramProfileButton(
    text: String,
    accentBorder: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .iosLiquidGlassPill(
                cornerRadius = 14.dp,
                isSelected = true,
                glowColor = accentBorder
            )
            .iosSpringClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ProfileHeaderCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color = Color.White,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    testTag: String? = null,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun QuickToolChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: Color,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .iosLiquidGlassPill(cornerRadius = 18.dp, isSelected = true, glowColor = iconTint)
            .iosSpringClickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = glass.primaryTextColor)
    }
}

@Composable
private fun StatCounterColumn(
    count: Long,
    label: String,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .iosSpringClickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = if (glass.ghostFocusMode) "👻" else formatCount(count),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.78f)
        )
    }
}

@Composable
internal fun AddHighlightModalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val glass = LocalLiquidGlass.current
    var title by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("✨") }
    var selectedCoverUrl by remember {
        mutableStateOf("https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=500&auto=format&fit=crop&q=80")
    }
    var selectedMediaTypeLabel by remember { mutableStateOf("Default Cover") }

    val highlightPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedCoverUrl = com.example.ui.components.InstagramImageProcessor.optimizeImageUri(
                context = context,
                sourceUri = uri,
                maxDimension = 1080,
                jpegQuality = 90,
                isExtreme480pSaver = glass.dataSaverMode
            )
            selectedMediaTypeLabel = "📷 Photo Selected"
        }
    }

    val highlightVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedCoverUrl = com.example.ui.components.InstagramImageProcessor.persistVideoUri(
                context = context,
                sourceUri = uri
            )
            selectedMediaTypeLabel = "🎬 Video Selected (100%)"
        }
    }

    val highlightCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: android.graphics.Bitmap? ->
        if (bitmap != null) {
            val saved = com.example.ui.components.InstagramImageProcessor.optimizeBitmapToFile(
                context = context,
                bitmap = bitmap,
                maxDimension = 1080,
                jpegQuality = 92
            )
            if (saved.isNotBlank()) {
                selectedCoverUrl = saved
                selectedMediaTypeLabel = "📸 Camera Photo"
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.25f)
                .padding(20.dp)
                .testTag("add_highlight_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "New Story Highlight",
                style = MaterialTheme.typography.headlineSmall,
                color = glass.primaryTextColor,
                fontWeight = FontWeight.Bold
            )

            // Live Cover Preview + Photo / Video / Camera Selection Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .border(2.dp, glass.accentColor, CircleShape)
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    VibeoShimmerAsyncImage(
                        model = selectedCoverUrl,
                        contentDescription = "Highlight Cover",
                        contentScale = ContentScale.Crop,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = selectedMediaTypeLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = glass.accentColor
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VerifiedBlue)
                                .clickable {
                                    highlightPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(vertical = 7.dp)
                                .testTag("highlight_pick_photo_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("📷 Photo", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF10B981))
                                .clickable {
                                    highlightVideoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
                                .padding(vertical = 7.dp)
                                .testTag("highlight_pick_video_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🎬 Video", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(glass.surfaceColor)
                                .border(1.dp, glass.borderColor, RoundedCornerShape(10.dp))
                                .clickable { highlightCameraLauncher.launch(null) }
                                .padding(horizontal = 8.dp, vertical = 7.dp)
                                .testTag("highlight_camera_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("📸", fontSize = 11.sp)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Highlight Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("highlight_title_input")
            )
            OutlinedTextField(
                value = emoji,
                onValueChange = { emoji = it },
                label = { Text("Badge Emoji") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = glass.secondaryTextColor)
                }
                Button(
                    onClick = {
                        val finalTitle = title.trim().ifBlank { "My Vibe" }
                        onConfirm(finalTitle, emoji.trim().ifBlank { "✨" }, selectedCoverUrl)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                    modifier = Modifier.testTag("highlight_confirm_button")
                ) {
                    Text("Create", color = glass.backgroundColor, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
