package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.ui.components.LocalMediaPlaybackActive
import com.example.ui.theme.ColorGraderEngine
import com.example.ui.theme.IosLiquidAuroraBackground
import com.example.ui.theme.LocalBottomDockClearance
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ProfileBannerPreset
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeoShimmerAsyncImage
import com.example.ui.theme.iosLiquidGlassPill
import com.example.ui.theme.iosSpringClickable
import com.example.ui.theme.liquidGlassPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

@Composable
fun ExploreScreen(
    posts: List<PostItem>,
    registeredAccounts: List<UserProfile> = emptyList(),
    currentUsername: String = "",
    selectedNearbyDistrict: String = "Satna / Panna",
    onSelectNearbyDistrict: (String) -> Unit = {},
    recentSearches: List<String>,
    onAddRecentSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onLikePost: (PostItem, Boolean?) -> Unit,
    onSavePost: (PostItem) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onOpenShare: (PostItem) -> Unit,
    onOpenPostOptions: (PostItem) -> Unit = {},
    onOpenCreateStudio: () -> Unit = {},
    onMessageAccount: (UserProfile) -> Unit = {},
    onViewPeerProfile: (UserProfile) -> Unit = {},
    onOpenAudioPage: (String) -> Unit = {},
    isFollowingAccount: (String) -> Boolean = { false },
    onToggleFollowAccount: (UserProfile) -> Unit = {},
    tasteProfile: com.example.data.ai.UserTasteProfile = com.example.data.ai.UserTasteProfile(),
    onRecordAudioTaste: (String, String) -> Unit = { _, _ -> }
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val glass = LocalLiquidGlass.current
    val isExploreActive = LocalMediaPlaybackActive.current
    val bottomDockClearance = LocalBottomDockClearance.current
    var rawQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var selectedSearchTab by remember { mutableStateOf("All") } // All, Accounts, Posts, Audio, Tags
    var selectedCategoryPill by remember { mutableStateOf("For You") }
    var selectedModalPost by remember { mutableStateOf<PostItem?>(null) }
    var liveCloudAccounts by remember { mutableStateOf<List<UserProfile>>(emptyList()) }

    LaunchedEffect(rawQuery) {
        delay(180)
        debouncedQuery = rawQuery.trim()
    }

    // Sync directory cleanly from ViewModel-managed store (no direct Firestore calls in Composables)
    LaunchedEffect(registeredAccounts) {
        liveCloudAccounts = com.example.data.model.CrossAccountDirectoryStore.getAllAccounts(context)
    }

    val combinedAccounts = remember(registeredAccounts, liveCloudAccounts) {
        (liveCloudAccounts + registeredAccounts)
            .filter {
                it.username.isNotBlank() &&
                    it.username != "vibeo_user" &&
                    it.username != "__vibeo_global_ota_config__" &&
                    !com.example.data.model.CrossAccountDirectoryStore.isBannedAccount(it.username)
            }
            .distinctBy { it.username.lowercase() }
    }

    val matchingAccounts = remember(combinedAccounts, rawQuery, currentUsername) {
        val q = rawQuery.trim().removePrefix("@")
        if (q.isBlank()) {
            // Put other users first so newly created IDs are suggested to each other immediately
            val peers = combinedAccounts.filter { !it.username.equals(currentUsername, ignoreCase = true) }
            val self = combinedAccounts.filter { it.username.equals(currentUsername, ignoreCase = true) }
            peers + self
        } else {
            combinedAccounts.filter { acc ->
                acc.username.contains(q, ignoreCase = true) ||
                    acc.fullName.contains(q, ignoreCase = true) ||
                    acc.bio.contains(q, ignoreCase = true) ||
                    acc.category.contains(q, ignoreCase = true)
            }
        }
    }

    val filteredPosts = remember(posts, debouncedQuery, selectedCategoryPill, selectedNearbyDistrict, tasteProfile, currentUsername) {
        val cleanSearch = debouncedQuery.trim().removePrefix("@")
        val hiddenIds = tasteProfile.notInterestedPostIds.toHashSet()
        val matched = posts.filter { post ->
            if (post.id in hiddenIds) return@filter false
            val matchesCategory = when (selectedCategoryPill) {
                "For You" -> true
                "📍 Nearby Vibe (25 km)" -> {
                    val distQuery = selectedNearbyDistrict.substringBefore(" /").trim()
                    post.districtOrTehsil.contains(distQuery, ignoreCase = true) ||
                        post.location.contains(distQuery, ignoreCase = true) ||
                        posts.none {
                            it.districtOrTehsil.contains(distQuery, ignoreCase = true) ||
                                it.location.contains(distQuery, ignoreCase = true)
                        }
                }
                "Reels 🔥" -> post.mediaType == "REEL"
                else -> post.exploreCategory.equals(selectedCategoryPill, ignoreCase = true)
            }
            val matchesSearch = if (cleanSearch.isEmpty()) {
                true
            } else {
                post.caption.contains(cleanSearch, ignoreCase = true) ||
                    post.creatorUsername.contains(cleanSearch, ignoreCase = true) ||
                    post.location.contains(cleanSearch, ignoreCase = true) ||
                    post.districtOrTehsil.contains(cleanSearch, ignoreCase = true) ||
                    post.audioTitle.contains(cleanSearch, ignoreCase = true) ||
                    post.aiTags.any { it.contains(cleanSearch, ignoreCase = true) } ||
                    post.aiMood.contains(cleanSearch, ignoreCase = true)
            }
            matchesCategory && matchesSearch
        }
        if (selectedCategoryPill == "For You" && cleanSearch.isEmpty()) {
            com.example.data.ai.VibeoRecommendationEngine.rankForYouPosts(
                posts = matched,
                profile = tasteProfile,
                currentUsername = currentUsername
            )
        } else {
            matched
        }
    }

    var matchingSongs by remember {
        mutableStateOf(
            com.example.data.ai.VibeoRecommendationEngine.rankExploreSongs(
                com.example.ui.components.VibeoMusicCatalog.allSongs,
                tasteProfile
            )
        )
    }

    LaunchedEffect(debouncedQuery, tasteProfile) {
        val localMatches = com.example.ui.components.VibeoMusicCatalog.searchSongs(debouncedQuery, "All Songs")
        matchingSongs = if (debouncedQuery.isBlank()) {
            com.example.data.ai.VibeoRecommendationEngine.rankExploreSongs(localMatches, tasteProfile)
        } else {
            localMatches
        }
        val remote = com.example.ui.components.VibeoMusicCatalog.searchWorldwideSongsRemote(debouncedQuery, "All Songs")
        if (remote.isNotEmpty()) {
            matchingSongs = if (debouncedQuery.isBlank()) {
                com.example.data.ai.VibeoRecommendationEngine.rankExploreSongs(remote, tasteProfile)
            } else {
                remote
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.backgroundColor)
    ) {
        IosLiquidAuroraBackground(
            modifier = Modifier.fillMaxSize(),
            primaryOrbColor = glass.accentColor,
            secondaryOrbColor = glass.secondaryAccentColor
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .testTag("explore_screen")
        ) {
            // iOS 18 Spotlight Liquid Glass Search Capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .iosLiquidGlassPill(cornerRadius = 24.dp, isSelected = rawQuery.isNotEmpty())
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.25f),
                                        glass.accentColor.copy(alpha = 0.32f)
                                    )
                                )
                            )
                            .border(1.dp, glass.accentColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = glass.accentColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (rawQuery.isEmpty()) {
                            Text(
                                text = "Search @username IDs, All Songs, reels, or tags...",
                                color = glass.secondaryTextColor,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = rawQuery,
                            onValueChange = { rawQuery = it },
                            textStyle = TextStyle(
                                color = glass.primaryTextColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(glass.accentColor),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explore_search_input")
                        )
                    }
                    if (rawQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(glass.surfaceColor)
                                .clickable {
                                    onAddRecentSearch(rawQuery)
                                    rawQuery = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = glass.secondaryTextColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // iOS 18 Liquid Glass Search Filter Capsules (All, Accounts, Audio, Posts, Tags)
            val tabs = remember(matchingAccounts.size, matchingSongs.size) {
                listOf("All", "Accounts (${matchingAccounts.size})", "Audio (${matchingSongs.size})", "Posts", "Tags")
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs, key = { it.substringBefore(" (") }) { tabLabel ->
                    val cleanKey = tabLabel.substringBefore(" (")
                    val active = selectedSearchTab == cleanKey
                    Box(
                        modifier = Modifier
                            .iosLiquidGlassPill(cornerRadius = 18.dp, isSelected = active)
                            .iosSpringClickable { selectedSearchTab = cleanKey }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = tabLabel,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (active) glass.primaryTextColor else glass.secondaryTextColor
                        )
                    }
                }
            }

            // Recent Searches Chips
            AnimatedVisibility(visible = rawQuery.isNotEmpty() && recentSearches.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recentSearches.distinct(), key = { it }) { recent ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .liquidGlassPanel(cornerRadius = 14.dp)
                                .clickable { rawQuery = recent }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = glass.secondaryTextColor, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = recent, fontSize = 11.sp, color = glass.primaryTextColor)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = glass.secondaryTextColor,
                                modifier = Modifier
                                    .size(12.dp)
                                    .clickable { onRemoveRecentSearch(recent) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Dedicated "Audio" Search Tab: Browse All Songs & Open Audio Page
            if (selectedSearchTab == "Audio") {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomDockClearance + 20.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                ) {
                    items(
                        items = matchingSongs.distinctBy { it.id },
                        key = { it.id },
                        contentType = { "explore_audio_row" }
                    ) { song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 18.dp)
                                .iosSpringClickable {
                                    onRecordAudioTaste(song.title, song.category)
                                    onOpenAudioPage(song.formatAudioTag())
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsyncImage(
                                    model = song.albumArt,
                                    contentDescription = song.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, glass.accentColor, RoundedCornerShape(12.dp))
                                    )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = song.title,
                                        color = glass.primaryTextColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${song.artist} • ${song.category} • ${song.reelsCountLabel}",
                                        color = glass.secondaryTextColor,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    onRecordAudioTaste(song.title, song.category)
                                    onOpenAudioPage(song.formatAudioTag())
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Use Audio", color = glass.backgroundColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
                return@Column
            }

            // Dedicated "Tags" Search Tab: Browse Trending Hashtags (#) & Filter Posts
            if (selectedSearchTab == "Tags") {
                val trendingHashtags = remember(posts, debouncedQuery) {
                    val baseTags = listOf(
                        "#VibeoMax" to "Official Flagship Creator Community",
                        "#ReelsIndia" to "Trending Short Videos & Duets across India",
                        "#Aesthetic" to "Minimalist Visuals, Color Grading & Photography",
                        "#Trending" to "Viral Moments & Top Creator Highlights",
                        "#CreatorMode" to "Behind the Scenes, Tech & Studio Vibes",
                        "#Satna" to "Local Circle • Satna / Panna / Vindhya Creators",
                        "#Mumbai" to "City Lights, Street & Cinema Vibes",
                        "#ViralReels" to "High-Reach Spotlight Boosted Reels"
                    )
                    val q = debouncedQuery.removePrefix("#").trim()
                    if (q.isBlank()) baseTags else baseTags.filter {
                        it.first.contains(q, ignoreCase = true) || it.second.contains(q, ignoreCase = true)
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomDockClearance + 20.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .testTag("explore_tags_directory_list")
                ) {
                    items(
                        items = trendingHashtags,
                        key = { it.first },
                        contentType = { "explore_tag_row" }
                    ) { (hashtag, desc) ->
                        val matchingCount = posts.count {
                            it.caption.contains(hashtag.removePrefix("#"), ignoreCase = true)
                        }.coerceAtLeast(12)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 18.dp)
                                .iosSpringClickable {
                                    rawQuery = hashtag
                                    debouncedQuery = hashtag
                                    selectedSearchTab = "Posts"
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(glass.surfaceColor)
                                        .border(1.dp, glass.accentColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = glass.accentColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = hashtag,
                                        color = glass.primaryTextColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "$desc • $matchingCount posts",
                                        color = glass.secondaryTextColor,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(glass.surfaceColor)
                                    .border(0.8.dp, glass.borderColor, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "View Posts",
                                    color = glass.primaryTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                return@Column
            }

            // Cross-ID Registered Accounts Directory Section (Visible in "All" or "Accounts" tab, or when searching)
            if (selectedSearchTab == "Accounts" || (selectedSearchTab == "All" && matchingAccounts.isNotEmpty())) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PersonSearch,
                                contentDescription = null,
                                tint = glass.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (rawQuery.isBlank()) "Suggested Creators for You (${matchingAccounts.size})" else "Matching Accounts (${matchingAccounts.size})",
                                color = glass.primaryTextColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Tap to Follow, Chat or View",
                            color = glass.secondaryTextColor,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (selectedSearchTab == "Accounts") {
                        if (matchingAccounts.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.PersonSearch,
                                        contentDescription = null,
                                        tint = glass.secondaryTextColor,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "No accounts found for \"$rawQuery\"",
                                        color = glass.primaryTextColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Make sure the username is spelled correctly",
                                        color = glass.secondaryTextColor,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = bottomDockClearance + 20.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .imePadding()
                            ) {
                                items(matchingAccounts.distinctBy { it.username.lowercase() }, key = { it.username.lowercase() }) { acc ->
                                    CrossIdAccountRowCard(
                                        account = acc,
                                        isCurrentUser = acc.username.equals(currentUsername, ignoreCase = true),
                                        isFollowing = isFollowingAccount(acc.username),
                                        onToggleFollow = { onToggleFollowAccount(acc) },
                                        onViewProfile = { onViewPeerProfile(acc) },
                                        onMessage = { onMessageAccount(acc) }
                                    )
                                }
                            }
                        }
                        return@Column
                    } else if (rawQuery.isNotBlank()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            matchingAccounts.take(3).forEach { acc ->
                                CrossIdAccountRowCard(
                                    account = acc,
                                    isCurrentUser = acc.username.equals(currentUsername, ignoreCase = true),
                                    isFollowing = isFollowingAccount(acc.username),
                                    onToggleFollow = { onToggleFollowAccount(acc) },
                                    onViewProfile = { onViewPeerProfile(acc) },
                                    onMessage = { onMessageAccount(acc) }
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(matchingAccounts.distinctBy { it.username.lowercase() }, key = { it.username.lowercase() }) { acc ->
                                CrossIdAccountCompactCard(
                                    account = acc,
                                    isCurrentUser = acc.username.equals(currentUsername, ignoreCase = true),
                                    isFollowing = isFollowingAccount(acc.username),
                                    onToggleFollow = { onToggleFollowAccount(acc) },
                                    onViewProfile = { onViewPeerProfile(acc) },
                                    onMessage = { onMessageAccount(acc) }
                                )
                            }
                        }
                    }
                }
            }

            // Category Pills (Includes Localized "Nearby Vibe (25 km)" Tehsil / District Circle)
            val categories = remember {
                listOf(
                    "For You",
                    "📍 Nearby Vibe (25 km)",
                    "Reels 🔥",
                    "India Trending 🇮🇳",
                    "Music & Beats",
                    "Photography",
                    "Gaming & Esports",
                    "Tech & AI"
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories, key = { it }) { category ->
                    val isSelected = selectedCategoryPill == category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isSelected) glass.accentBrush else SolidColor(glass.surfaceColor))
                            .border(1.dp, glass.borderColor, RoundedCornerShape(18.dp))
                            .iosSpringClickable { selectedCategoryPill = category }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("explore_category_${category.take(10)}")
                    ) {
                        Text(
                            text = category,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) glass.onAccentColor else glass.primaryTextColor
                        )
                    }
                }
            }

            // Localized "Nearby Vibe" (20–30 km Circle / Tehsil / District Selector)
            AnimatedVisibility(visible = selectedCategoryPill == "📍 Nearby Vibe (25 km)") {
                val localCircles = listOf(
                    "Satna / Panna",
                    "Rewa / Maihar",
                    "Jabalpur",
                    "Bhopal / Indore",
                    "Chhatarpur / Katni",
                    "Delhi NCR",
                    "Mumbai"
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(glass.surfaceColor)
                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📍 Nearby Vibe • 25 km Local Circle ($selectedNearbyDistrict)",
                            color = Color(0xFF10B981),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tehsil / District",
                            color = glass.secondaryTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(localCircles, key = { it }) { circle ->
                            val activeCircle = selectedNearbyDistrict == circle
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (activeCircle) Color(0xFF10B981) else glass.backgroundColor)
                                    .border(1.dp, if (activeCircle) Color(0xFF10B981) else glass.borderColor, RoundedCornerShape(12.dp))
                                    .clickable { onSelectNearbyDistrict(circle) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = circle,
                                    color = if (activeCircle) Color.Black else glass.primaryTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Posts Grid or Empty State
            if (filteredPosts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 26.dp, extraAlpha = 0.08f)
                            .padding(28.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(glass.surfaceColor)
                                .border(1.dp, glass.borderColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = glass.accentColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (debouncedQuery.isNotBlank()) "No Matching Posts" else "Explore Grid",
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Search any @username above to message another ID, or open Create Studio to publish your first Reel or Post.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.secondaryTextColor,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onOpenCreateStudio,
                            colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Open Create Studio",
                                color = glass.backgroundColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = bottomDockClearance + 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(
                        items = filteredPosts.distinctBy { it.id },
                        key = { it.id },
                        contentType = { it.mediaType },
                        span = { post ->
                            if (post.mediaType == "REEL") GridItemSpan(2) else GridItemSpan(1)
                        }
                    ) { post ->
                        ExploreMasonryTile(
                            post = post,
                            onClick = { selectedModalPost = post }
                        )
                    }
                }
            }
        }
    }

    selectedModalPost?.let { post ->
        val resolvedPeer = registeredAccounts.find { it.username.equals(post.creatorUsername, ignoreCase = true) }
            ?: UserProfile(
                id = "local_${post.creatorUsername}",
                userId = "local_${post.creatorUsername}",
                username = post.creatorUsername,
                fullName = post.creatorUsername.replace("_", " ").replaceFirstChar { it.uppercase() },
                avatarUrl = post.creatorAvatar,
                isVerified = post.isCreatorVerified
            )
        Dialog(onDismissRequest = { selectedModalPost = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 24.dp)
            ) {
                PostCardItem(
                    post = post.copy(isFollowingCreator = isFollowingAccount(post.creatorUsername)),
                    onLikePost = { force -> onLikePost(post, force) },
                    onSavePost = { onSavePost(post) },
                    onFollowCreator = { onToggleFollowAccount(resolvedPeer) },
                    onOpenComments = {
                        selectedModalPost = null
                        onOpenComments(post)
                    },
                    onOpenShare = {
                        selectedModalPost = null
                        onOpenShare(post)
                    },
                    onOpenOptions = {
                        selectedModalPost = null
                        onOpenPostOptions(post)
                    },
                    onOpenCreatorProfile = {
                        selectedModalPost = null
                        onViewPeerProfile(resolvedPeer)
                    },
                    onOpenAudioPage = { audioTitle ->
                        selectedModalPost = null
                        onOpenAudioPage(audioTitle)
                    },
                    isPlaybackActive = isExploreActive
                )
            }
        }
    }
}

@Composable
private fun CrossIdAccountCompactCard(
    account: UserProfile,
    isCurrentUser: Boolean,
    isFollowing: Boolean = false,
    onToggleFollow: () -> Unit = {},
    onViewProfile: () -> Unit,
    onMessage: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val isGoldBadge = account.isPremiumMax
    val peerBanner = if (isGoldBadge) {
        ProfileBannerPreset.fromId(account.profileBannerPreset)
    } else {
        ProfileBannerPreset.MIDNIGHT_SAPPHIRE
    }
    val ringColor = peerBanner.ringColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(152.dp)
            .liquidGlassPanel(cornerRadius = 20.dp, extraAlpha = 0.08f)
            .iosSpringClickable { onViewProfile() }
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            VibeoShimmerAsyncImage(
                model = account.avatarUrl,
                contentDescription = account.username,
                contentScale = ContentScale.Crop,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, ringColor, CircleShape)
            )
            if (account.noteText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 124.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(glass.cardColor)
                        .border(1.dp, ringColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = account.noteText,
                        fontSize = 9.sp,
                        color = glass.primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "@${account.username}",
                color = glass.primaryTextColor,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (account.isVerified) {
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = if (isGoldBadge) "Vibeo Premium Gold Verified" else "Verified",
                    tint = if (isGoldBadge) Color(0xFFFBBF24) else VerifiedBlue,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Text(
            text = if (isCurrentUser) "You • ${account.followersCount} flw" else "${account.followersCount} followers",
            color = glass.secondaryTextColor,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (isCurrentUser) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(glass.surfaceColor)
                    .clickable { onViewProfile() }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Your Profile",
                    color = glass.primaryTextColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isFollowing) glass.surfaceColor else VerifiedBlue)
                        .clickable { onToggleFollow() }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isFollowing) "Following" else "Follow",
                        color = if (isFollowing) glass.primaryTextColor else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(glass.primaryTextColor)
                        .clickable { onMessage() }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Chat",
                        color = glass.backgroundColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CrossIdAccountRowCard(
    account: UserProfile,
    isCurrentUser: Boolean,
    isFollowing: Boolean = false,
    onToggleFollow: () -> Unit = {},
    onViewProfile: () -> Unit,
    onMessage: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val isGoldBadge = account.isPremiumMax
    val peerBanner = if (isGoldBadge) {
        ProfileBannerPreset.fromId(account.profileBannerPreset)
    } else {
        ProfileBannerPreset.MIDNIGHT_SAPPHIRE
    }
    val ringColor = peerBanner.ringColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 18.dp)
            .iosSpringClickable { onViewProfile() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            AsyncImage(
                model = account.avatarUrl,
                contentDescription = account.username,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, ringColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "@${account.username}",
                        color = glass.primaryTextColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (account.isVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = if (isGoldBadge) "Vibeo Premium Gold Verified" else "Verified",
                            tint = if (isGoldBadge) Color(0xFFFBBF24) else VerifiedBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "${account.fullName} • ${account.followersCount} followers",
                    color = glass.secondaryTextColor,
                    fontSize = 12.sp
                )
                if (account.noteText.isNotBlank()) {
                    Text(
                        text = "💬 Note: \"${account.noteText}\"",
                        color = ringColor,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (!isCurrentUser) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onToggleFollow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFollowing) glass.surfaceColor else ringColor
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isFollowing) "Following" else "Follow",
                        color = if (isFollowing) glass.primaryTextColor else com.example.ui.theme.contrastingContentColor(ringColor),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                Button(
                    onClick = onMessage,
                    colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        tint = glass.backgroundColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Chat", color = glass.backgroundColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ExploreMasonryTile(
    post: PostItem,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val isReel = post.mediaType == "REEL" ||
        com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(post.mediaUrls)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(if (isReel) 0.78f else 1f)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 0.7.dp,
                color = if (glass.diwaliFestiveMode && isReel) Color(0xFFFFD700).copy(alpha = 0.55f) else glass.borderColor.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            )
            .iosSpringClickable(onClick = onClick)
    ) {
        VibeoShimmerAsyncImage(
            model = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(
                post.mediaUrlList.firstOrNull() ?: ""
            ),
            contentDescription = post.caption,
            contentScale = ContentScale.Crop,
            colorFilter = ColorGraderEngine.buildColorFilter(post.filterPreset),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
        )
        Icon(
            imageVector = if (isReel) Icons.Default.Movie else Icons.Default.Collections,
            contentDescription = null,
            tint = if (isReel && glass.diwaliFestiveMode) Color(0xFFFFD700) else Color.White,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(18.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
            Text(
                text = "@${post.creatorUsername}",
                fontFamily = RobotoMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "▶ ${post.viewsCount.coerceAtLeast(0L)}",
                fontFamily = RobotoMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFBBF24)
            )
        }
    }
}
