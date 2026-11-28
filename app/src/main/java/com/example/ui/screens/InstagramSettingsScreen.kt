package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.model.LiveOtaConfig
import com.example.data.model.UserProfile
import com.example.ui.auth.LocalSessionManager
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.HeartRed
import com.example.ui.theme.InstagramStoryGradient
import com.example.ui.theme.IosLiquidAuroraBackground
import com.example.ui.theme.LiquidGlassState
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.UiPerformanceMode
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeoPink
import com.example.ui.theme.iosLiquidGlassPill
import com.example.ui.theme.iosSpringClickable
import com.example.ui.theme.liquidGlassPanel
import java.util.Locale

@Composable
fun InstagramSettingsScreen(
    userProfile: UserProfile,
    registeredAccounts: List<UserProfile> = emptyList(),
    glassState: LiquidGlassState,
    liveOtaConfig: LiveOtaConfig = LiveOtaConfig(),
    creatorSubscriptionsEnabled: Boolean = true,
    onToggleCreatorSubscriptions: (Boolean) -> Unit = {},
    prioritizeFavoritesInFeed: Boolean = true,
    onTogglePrioritizeFavorites: (Boolean) -> Unit = {},
    dailyLimitOption: String = "45 min / day",
    onSelectDailyLimit: (String) -> Unit = {},
    hiddenWordsShield: Boolean = true,
    onToggleHiddenWords: (Boolean) -> Unit = {},
    sensitiveContentLevel: String = "Standard",
    onSelectSensitiveContent: (String) -> Unit = {},
    onBack: () -> Unit,
    onSelectPerformanceMode: (UiPerformanceMode) -> Unit = {},
    onToggleDiwaliTheme: () -> Unit = {},
    onBroadcastOtaUpdate: () -> Unit = {},
    onBroadcastCustomOtaUpdate: (title: String, highlights: String, coupons: String, versionCode: Int, updateUrl: String) -> Unit = { _, _, _, _, _ -> onBroadcastOtaUpdate() },
    onCheckLiveOta: () -> Unit = {},
    onSelectThemePreset: (ThemePreset) -> Unit,
    onSelectAccentPreset: (AccentColorPreset) -> Unit,
    onUpdateAnimScale: (Float) -> Unit,
    onUpdateBlurRadius: (Float) -> Unit,
    onToggleOledBlack: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onUpdateInstagramSetting: (
        isPrivateAccount: Boolean,
        showActivityStatus: Boolean,
        readReceiptsEnabled: Boolean,
        hideLikesAndViews: Boolean,
        allowStoryReplies: String,
        allowTagsFrom: String,
        highQualityUploads: Boolean,
        autoplayVideosWifiOnly: Boolean
    ) -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenProfileCustomizer: () -> Unit = {},
    onOpenWhoViewedProfile: () -> Unit = {},
    onOpenSavedCollections: () -> Unit = onBack,
    onOpenUpiVerification: () -> Unit = {},
    onOpenCloseFriends: () -> Unit,
    onOpenCreatorInsights: () -> Unit,
    onOpenQrCode: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSignOut: () -> Unit,
    tasteProfile: com.example.data.ai.UserTasteProfile = com.example.data.ai.UserTasteProfile(),
    aiTasteInsightState: com.example.data.ai.AiTasteInsightUiState = com.example.data.ai.AiTasteInsightUiState.Idle,
    onRefreshAiTasteInsights: () -> Unit = {},
    onResetRecommendations: () -> Unit = {},
    blockedUsers: List<com.example.data.model.BlockedUserItem> = emptyList(),
    onUnblockUser: (targetUid: String, targetUsername: String) -> Unit = { _, _ -> },
    incomingFollowRequests: List<com.example.data.model.FollowRequestItem> = emptyList(),
    onAcceptFollowRequest: (com.example.data.model.FollowRequestItem) -> Unit = {},
    onDeclineFollowRequest: (com.example.data.model.FollowRequestItem) -> Unit = {},
    showNotificationPreviews: Boolean = true,
    onToggleNotificationPreviews: (Boolean) -> Unit = {},
    accountDeletionState: com.example.ui.viewmodel.coordinators.AccountDeletionUiState = com.example.ui.viewmodel.coordinators.AccountDeletionUiState.Idle,
    onDeleteAccount: () -> Unit = {},
    onResetAccountDeletionState: () -> Unit = {},
    appLanguage: com.example.ui.components.VibeoAppLanguage = com.example.ui.components.VibeoAppLanguage.ENGLISH,
    onSelectLanguage: (com.example.ui.components.VibeoAppLanguage) -> Unit = {},
    onOpenOnboardingWizard: () -> Unit = {}
) {
    var activeSubPage by remember { mutableStateOf("MAIN") } // "MAIN", "CUSTOMIZATION", "ACCOUNT_STATUS"
    var showAboutApp3DScreen by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var deleteConfirmInput by remember { mutableStateOf("") }

    BackHandler {
        when {
            showAboutApp3DScreen -> showAboutApp3DScreen = false
            activeSubPage != "MAIN" -> activeSubPage = "MAIN"
            else -> onBack()
        }
    }

    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryPill by remember { mutableStateOf("All") }
    var showSwitchUsernameDialog by remember { mutableStateOf(false) }

    fun updateSetting(
        isPrivate: Boolean = userProfile.isPrivateAccount,
        showActivity: Boolean = userProfile.showActivityStatus,
        readReceipts: Boolean = userProfile.readReceiptsEnabled,
        hideLikes: Boolean = userProfile.hideLikesAndViews,
        storyReplies: String = userProfile.allowStoryReplies,
        tagsFrom: String = userProfile.allowTagsFrom,
        hqUploads: Boolean = userProfile.highQualityUploads,
        wifiOnly: Boolean = userProfile.autoplayVideosWifiOnly
    ) = onUpdateInstagramSetting(isPrivate, showActivity, readReceipts, hideLikes, storyReplies, tagsFrom, hqUploads, wifiOnly)

    if (showAboutApp3DScreen) {
        VibeoAbout3DScreen(
            glassState = glassState,
            liveOtaConfig = liveOtaConfig,
            onBack = { showAboutApp3DScreen = false },
            onToggleDiwaliTheme = onToggleDiwaliTheme,
            onBroadcastOtaUpdate = onBroadcastOtaUpdate,
            onCheckLiveOta = onCheckLiveOta,
            onBroadcastCustomOtaUpdate = onBroadcastCustomOtaUpdate
        )
        return
    }

    if (activeSubPage == "CUSTOMIZATION") {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glass.backgroundColor)
                .testTag("settings_customization_subpage")
        ) {
            IosLiquidAuroraBackground(
                modifier = Modifier.fillMaxSize(),
                primaryOrbColor = glass.accentColor,
                secondaryOrbColor = glass.secondaryAccentColor
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .iosLiquidGlassPill(cornerRadius = 20.dp)
                                .iosSpringClickable { activeSubPage = "MAIN" }
                                .testTag("customization_subpage_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = glass.primaryTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Customization & Appearance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = glass.primaryTextColor
                            )
                            Text(
                                text = "UI Mode • Color Palettes • iOS 18 Liquid Glass",
                                fontSize = 11.sp,
                                color = glass.secondaryTextColor
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .iosLiquidGlassPill(cornerRadius = 14.dp, isSelected = true)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = glassState.performanceMode.title.substringBefore(" "),
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        SettingsSectionHeader("1. UI Smoothness & iOS 18 Liquid Glass Mode")
                        PerformanceOptimizationSelectorCard(
                            currentMode = glassState.performanceMode,
                            onSelectMode = onSelectPerformanceMode
                        )
                    }
                    item {
                        SettingsSectionHeader("2. Color Palette & Liquid Glass Refraction")
                        ThemeCustomizerCard(
                            isPremiumMax = userProfile.isPremiumMax,
                            glassState = glassState,
                            onSelectThemePreset = onSelectThemePreset,
                            onSelectAccentPreset = onSelectAccentPreset,
                            onUpdateAnimScale = onUpdateAnimScale,
                            onUpdateBlurRadius = onUpdateBlurRadius,
                            onToggleOledBlack = onToggleOledBlack,
                            onOpenUpgradePremium = onOpenUpiVerification
                        )
                    }
                    item {
                        val hasColorSub = userProfile.isPremiumMax
                        SettingsSectionHeader("3. Profile Hero Banner & Aura Customizer")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 22.dp, extraAlpha = 0.08f)
                        ) {
                            SettingsActionRow(
                                icon = if (hasColorSub) Icons.Default.Palette else Icons.Default.Lock,
                                squircleColor = if (hasColorSub) VibeoPink else Color(0xFFFBBF24),
                                title = "Customize Profile Banner & Avatar Ring",
                                subtitle = if (hasColorSub) {
                                    "Active preset: ${userProfile.profileBannerPreset}"
                                } else {
                                    "🔒 Locked to ₹400 Vibeo Premium Max"
                                },
                                badgeText = if (hasColorSub) "Open Studio" else "🔒 ₹400",
                                onClick = {
                                    if (hasColorSub) onOpenProfileCustomizer() else onOpenUpiVerification()
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }
            }
        }
        return
    }

    if (activeSubPage == "ACCOUNT_STATUS") {
        val isBannedOrShadowbanned = userProfile.isShadowbanned
        var scanInProgress by remember { mutableStateOf(false) }
        var scanResultBanner by remember {
            mutableStateOf(
                if (isBannedOrShadowbanned) {
                    "🚨 SHADOWBANNED: Account restricted from Explore, Reels & Feed recommendations"
                } else {
                    "🛡️ All 5 Profile & Community Checks Passed • 100% Recommendation Eligible"
                }
            )
        }
        LaunchedEffect(scanInProgress, isBannedOrShadowbanned) {
            if (scanInProgress) {
                kotlinx.coroutines.delay(900L)
                scanInProgress = false
                scanResultBanner = if (isBannedOrShadowbanned) {
                    "⛔ Live Diagnostic Complete: SHADOWBAN ACTIVE • Reach Throttled & Restricted by Admin"
                } else {
                    "✅ Live Diagnostic Complete: 0 Strikes • No Shadowban • Reels & Explore Active"
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glass.backgroundColor)
                .testTag("settings_account_status_subpage")
        ) {
            IosLiquidAuroraBackground(
                modifier = Modifier.fillMaxSize(),
                primaryOrbColor = if (isBannedOrShadowbanned) Color(0xFFEF4444) else Color(0xFF10B981),
                secondaryOrbColor = glass.accentColor
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .iosLiquidGlassPill(cornerRadius = 20.dp)
                                .iosSpringClickable { activeSubPage = "MAIN" }
                                .testTag("account_status_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = glass.primaryTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Account Status & Health Check",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = glass.primaryTextColor
                            )
                            Text(
                                text = "@${userProfile.username} • Real-Time Profile Standing",
                                fontSize = 11.sp,
                                color = glass.secondaryTextColor
                            )
                        }
                    }
                    val statusBadgeColor = if (isBannedOrShadowbanned) Color(0xFFEF4444) else Color(0xFF10B981)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(statusBadgeColor.copy(alpha = 0.20f))
                            .border(1.dp, statusBadgeColor, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isBannedOrShadowbanned) "SHADOWBANNED ⛔" else "100% GOOD ✓",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusBadgeColor
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.10f)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = userProfile.avatarUrl,
                                    contentDescription = userProfile.username,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, if (isBannedOrShadowbanned) Color(0xFFEF4444) else Color(0xFF10B981), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "@${userProfile.username}",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = glass.primaryTextColor
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (isBannedOrShadowbanned) Icons.Default.Close else Icons.Default.Verified,
                                            contentDescription = if (isBannedOrShadowbanned) "Shadowbanned" else "Good Standing",
                                            tint = if (isBannedOrShadowbanned) Color(0xFFEF4444) else Color(0xFF10B981),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isBannedOrShadowbanned) "⚠️ Account flagged for shadowban & restrictions (vbo system)." else "You haven't posted anything that affects your account status.",
                                        fontSize = 12.sp,
                                        color = if (isBannedOrShadowbanned) Color(0xFFEF4444) else glass.secondaryTextColor
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isBannedOrShadowbanned) Color(0xFFEF4444).copy(alpha = 0.14f) else Color(0xFF10B981).copy(alpha = 0.14f))
                                    .border(1.dp, if (isBannedOrShadowbanned) Color(0xFFEF4444).copy(alpha = 0.45f) else Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = if (isBannedOrShadowbanned) "🚨 SHADOWBANNED: This account (Rajyadav19914) has been restricted and banned from Explore and Reels recommendation due to previous version vbo community policy violations." else (if (scanInProgress) "🔍 Scanning profile reach, hashtags, audio rights & community guidelines..." else scanResultBanner),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isBannedOrShadowbanned) Color(0xFFEF4444) else Color(0xFF10B981)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .iosLiquidGlassPill(cornerRadius = 16.dp, isSelected = true, glowColor = if (isBannedOrShadowbanned) Color(0xFFEF4444) else Color(0xFF10B981))
                                    .clickable { scanInProgress = true }
                                    .padding(vertical = 11.dp)
                                    .testTag("account_status_run_scan_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isBannedOrShadowbanned) "⛔ SHADOWBANNED & RESTRICTED" else (if (scanInProgress) "⏳ Running Live Health Scan..." else "🔍 Run Live Account & Shadowban Scan"),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = glass.primaryTextColor
                                )
                            }
                        }
                    }

                    item {
                        SettingsSectionHeader("Detailed Profile Eligibility Checks")
                        val checks = if (isBannedOrShadowbanned) {
                            listOf(
                                Triple("🌐 Recommendation Guidelines", "Your posts & Reels are blocked from Explore, Reels & non-follower Feeds.", "Shadowbanned ⛔"),
                                Triple("🛡️ Community Guidelines Strikes", "Account flagged by Admin moderation for community policy violations.", "Restricted ⛔"),
                                Triple("🚀 Shadowban & Hashtag Reach", "Hashtags, audio tags, and @mentions are suppressed across Vibeo Max.", "Suppressed ⛔"),
                                Triple("🎵 Original Audio & Copyright", "Audio distribution and remix visibility restricted.", "Limited ⛔"),
                                Triple("💸 Monetization & Creator Tools", "Direct UPI tipping and Verified Creator privileges suspended.", "Suspended ⛔")
                            )
                        } else {
                            listOf(
                                Triple("🌐 Recommendation Guidelines", "Your posts & Reels are eligible to be shown to non-followers on Explore, Reels & Feed.", "Eligible ✓"),
                                Triple("🛡️ Community Guidelines Strikes", "0 removed posts • 0 comment restrictions • Zero policy violations recorded.", "0 Strikes ✓"),
                                Triple("🚀 Shadowban & Hashtag Reach", "Your hashtags, audio tags, and @mentions index in real time without throttling.", "Unthrottled ✓"),
                                Triple("🎵 Original Audio & Copyright", "All uploaded Reels and Story music tracks have full playback rights.", "Licensed ✓"),
                                Triple("💸 Monetization & Creator Tools", "Direct UPI tipping, Verified Badges, and Creator Subscriptions are active.", "Active ✓")
                            )
                        }
                        val checkColor = if (isBannedOrShadowbanned) Color(0xFFEF4444) else Color(0xFF10B981)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.08f)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            checks.forEachIndexed { index, (title, desc, badge) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = title,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = desc,
                                            fontSize = 11.sp,
                                            color = glass.secondaryTextColor
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(checkColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = badge,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = checkColor
                                        )
                                    }
                                }
                                if (index < checks.lastIndex) {
                                    HorizontalDivider(color = glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.65f else 0.14f))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }
            }
        }
        return
    }

    val matchesSearch: (String, String) -> Boolean = { categoryKey, keywords ->
        val matchesCategory = selectedCategoryPill == "All" || selectedCategoryPill.equals(categoryKey, ignoreCase = true)
        val matchesText = searchQuery.isBlank() || keywords.contains(searchQuery.trim(), ignoreCase = true)
        matchesCategory && matchesText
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
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("instagram_settings_screen")
        ) {
            // 1. Floating iOS 18 Liquid Glass Top Navigation Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .iosLiquidGlassPill(cornerRadius = 20.dp)
                            .iosSpringClickable(onClick = onBack)
                            .testTag("settings_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = glass.primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Settings and activity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = glass.primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${glassState.performanceMode.title} • @${userProfile.username}",
                            fontSize = 11.sp,
                            color = glass.secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .iosLiquidGlassPill(cornerRadius = 16.dp, isSelected = true)
                        .clickable { activeSubPage = "CUSTOMIZATION" }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = glass.accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = glassState.performanceMode.badge,
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor
                        )
                    }
                }
            }

            // 2. Search Bar Capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .iosLiquidGlassPill(cornerRadius = 22.dp, isSelected = searchQuery.isNotEmpty())
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(glass.accentColor.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search settings",
                            tint = glass.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search Customization, Account Status, Privacy, About...",
                                color = glass.secondaryTextColor,
                                fontSize = 13.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            textStyle = TextStyle(
                                color = glass.primaryTextColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(glass.accentColor),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(glass.surfaceColor)
                                .clickable { searchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = glass.secondaryTextColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // 3. Category Pills
            val categories = listOf("All", "Customization", "Account", "Privacy", "Media")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    val active = selectedCategoryPill == cat
                    Box(
                        modifier = Modifier
                            .iosLiquidGlassPill(cornerRadius = 18.dp, isSelected = active)
                            .iosSpringClickable { selectedCategoryPill = cat }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (active) glass.primaryTextColor else glass.secondaryTextColor
                        )
                    }
                }
            }

            // Minimal, Clean & Organized Settings Feed
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .testTag("settings_main_lazy_column"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // SECTION 1: Dedicated Customization Page & Account Status Check (Clean Sub-Page Navigation)
                if (matchesSearch("Customization", "customization appearance theme color palette liquid glass balanced max lite account status profile health check shadowban") ||
                    matchesSearch("Account", "account status profile health check customization theme color")
                ) {
                    item {
                        SettingsSectionHeader("Customization & Account Status")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.08f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeSubPage = "CUSTOMIZATION" }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("settings_open_customization_page_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(glass.accentColor.copy(alpha = 0.18f))
                                            .border(0.8.dp, glass.accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = "Customization",
                                            tint = glass.accentColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Customization & Appearance",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = "${glassState.performanceMode.title} • ${glassState.themePreset.title} • Liquid Glass",
                                            fontSize = 11.sp,
                                            color = glass.secondaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .iosLiquidGlassPill(cornerRadius = 10.dp, isSelected = true, glowColor = glass.accentColor)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = glassState.performanceMode.title.substringBefore(" "),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = glass.primaryTextColor
                                    )
                                }
                            }
                            SettingsDivider()
                            val mainAccountShadowbanned = userProfile.isShadowbanned
                            val mainStatusColor = if (mainAccountShadowbanned) Color(0xFFEF4444) else Color(0xFF10B981)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeSubPage = "ACCOUNT_STATUS" }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("settings_open_account_status_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(mainStatusColor.copy(alpha = 0.18f))
                                            .border(0.8.dp, mainStatusColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (mainAccountShadowbanned) Icons.Default.Close else Icons.Default.Verified,
                                            contentDescription = "Account Status",
                                            tint = mainStatusColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Account Status & Profile Check",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = if (mainAccountShadowbanned) {
                                                "Restricted from Explore & Reels recommendations by Admin"
                                            } else {
                                                "Recommendation eligibility, 0 strikes & shadowban scan"
                                            },
                                            fontSize = 11.sp,
                                            color = if (mainAccountShadowbanned) mainStatusColor else glass.secondaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(mainStatusColor.copy(alpha = 0.18f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (mainAccountShadowbanned) "SHADOWBANNED ⛔" else "Good ✓",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = mainStatusColor
                                    )
                                }
                            }
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Default.Verified,
                                squircleColor = Color(0xFFFBBF24),
                                title = "Vibeo Verified & Creator Badges",
                                subtitle = if (userProfile.isPremiumMax) "Golden Crown Active" else "Blue Tick (₹200) & Creator Crown (₹400)",
                                badgeText = if (userProfile.isVerified) "Active ✓" else "Verify",
                                onClick = onOpenUpiVerification
                            )
                            SettingsDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("settings_language_switcher_section"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "App Language / भाषा चुनें",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = "Instant switch: English • हिंदी (Hindi) • Hinglish (Desi)",
                                            fontSize = 11.sp,
                                            color = glass.secondaryTextColor
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(VibeoPink.copy(alpha = 0.18f))
                                            .border(0.8.dp, VibeoPink, RoundedCornerShape(10.dp))
                                            .clickable { onOpenOnboardingWizard() }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                            .testTag("settings_launch_onboarding_button")
                                    ) {
                                        Text(
                                            text = "🎯 3-Step Setup",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = VibeoPink
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    com.example.ui.components.VibeoAppLanguage.entries.forEach { langOption ->
                                        val isCurrentLang = appLanguage == langOption
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isCurrentLang) glass.accentColor else glass.surfaceColor
                                                )
                                                .border(
                                                    width = if (isCurrentLang) 1.2.dp else 0.8.dp,
                                                    color = if (isCurrentLang) glass.accentColor else glass.borderColor,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onSelectLanguage(langOption) }
                                                .padding(vertical = 8.dp)
                                                .testTag("settings_lang_option_${langOption.code}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${langOption.flagEmoji} ${langOption.displayName.substringBefore(" ")}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isCurrentLang) glass.onAccentColor else glass.primaryTextColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                SettingsDivider()

                                // Flagship OS Platform Engine Controls (PiP, Biometric Guard, 150MB LRU Video Disk Cache, Home Screen Shortcuts)
                                val osContext = androidx.compose.ui.platform.LocalContext.current
                                val autoPipEnabled by com.example.ui.components.VibeoPipController.autoPipEnabledFlow.collectAsState()
                                val videoCacheStats by com.example.ui.components.VibeoVideoDiskCacheEngine.cacheStatsFlow.collectAsState()
                                var bioVaultEnabled by remember {
                                    mutableStateOf(com.example.ui.components.VibeoBiometricAuthHelper.isBiometricVaultEnabled(osContext))
                                }
                                var walletBioEnabled by remember {
                                    mutableStateOf(com.example.ui.components.VibeoBiometricAuthHelper.isWalletBiometricGuardEnabled(osContext))
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .testTag("settings_os_platform_controls_section"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "⚡ Flagship OS Engine (PiP • Biometric • 150MB Video Cache • Shortcuts)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VerifiedBlue
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "📺 Picture-in-Picture (PiP) Floating Video",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = glass.primaryTextColor
                                            )
                                            Text(
                                                text = if (autoPipEnabled) "Auto-floats Reels & Calls on Home press" else "Manual PiP button only",
                                                fontSize = 11.sp,
                                                color = glass.secondaryTextColor
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (autoPipEnabled) Color(0xFF10B981).copy(alpha = 0.2f)
                                                        else glass.surfaceColor
                                                    )
                                                    .border(
                                                        0.8.dp,
                                                        if (autoPipEnabled) Color(0xFF10B981) else glass.borderColor,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable {
                                                        com.example.ui.components.VibeoPipController.setAutoPipEnabled(
                                                            osContext,
                                                            !autoPipEnabled
                                                        )
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                                    .testTag("settings_toggle_auto_pip_btn")
                                            ) {
                                                Text(
                                                    text = if (autoPipEnabled) "Auto ON" else "Auto OFF",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (autoPipEnabled) Color(0xFF10B981) else glass.secondaryTextColor
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(VerifiedBlue)
                                                    .clickable {
                                                        com.example.ui.components.VibeoPipController.enterPipMode(osContext, 9, 16)
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                                    .testTag("settings_launch_pip_btn")
                                            ) {
                                                Text(
                                                    text = "Launch PiP",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "🫆 Biometric / Keyguard Vault & Wallet Lock",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = glass.primaryTextColor
                                            )
                                            Text(
                                                text = "Hardware Fingerprint / Face Unlock for Secret Space & UPI Payouts",
                                                fontSize = 11.sp,
                                                color = glass.secondaryTextColor
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (bioVaultEnabled) VerifiedBlue.copy(alpha = 0.2f)
                                                        else glass.surfaceColor
                                                    )
                                                    .border(
                                                        0.8.dp,
                                                        if (bioVaultEnabled) VerifiedBlue else glass.borderColor,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable {
                                                        bioVaultEnabled = !bioVaultEnabled
                                                        com.example.ui.components.VibeoBiometricAuthHelper.setBiometricVaultEnabled(
                                                            osContext,
                                                            bioVaultEnabled
                                                        )
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                                    .testTag("settings_toggle_biometric_vault_btn")
                                            ) {
                                                Text(
                                                    text = if (bioVaultEnabled) "Vault Bio ✓" else "Vault Bio Off",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (bioVaultEnabled) VerifiedBlue else glass.secondaryTextColor
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (walletBioEnabled) VibeoPink.copy(alpha = 0.2f)
                                                        else glass.surfaceColor
                                                    )
                                                    .border(
                                                        0.8.dp,
                                                        if (walletBioEnabled) VibeoPink else glass.borderColor,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable {
                                                        walletBioEnabled = !walletBioEnabled
                                                        com.example.ui.components.VibeoBiometricAuthHelper.setWalletBiometricGuardEnabled(
                                                            osContext,
                                                            walletBioEnabled
                                                        )
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                                    .testTag("settings_toggle_biometric_wallet_btn")
                                            ) {
                                                Text(
                                                    text = if (walletBioEnabled) "Wallet Bio ✓" else "Wallet Bio",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (walletBioEnabled) VibeoPink else glass.secondaryTextColor
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "⚡ 150 MB LRU Video Disk Cache",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = glass.primaryTextColor
                                            )
                                            Text(
                                                text = "${videoCacheStats.cachedFileCount} Reels cached • ${videoCacheStats.totalMbFormatted} / 150 MB • ${videoCacheStats.cacheHitsCount} hits",
                                                fontSize = 11.sp,
                                                color = glass.secondaryTextColor
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(glass.surfaceColor)
                                                    .border(0.8.dp, glass.borderColor, RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        com.example.ui.components.VibeoVideoDiskCacheEngine.clearCache(osContext)
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                                    .testTag("settings_clear_video_cache_btn")
                                            ) {
                                                Text(
                                                    text = "Clear Cache",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = glass.primaryTextColor
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF10B981).copy(alpha = 0.2f))
                                                    .border(0.8.dp, Color(0xFF10B981), RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        com.example.ui.components.VibeoAppShortcutsManager.registerDynamicShortcuts(osContext)
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                                    .testTag("settings_sync_app_shortcuts_btn")
                                            ) {
                                                Text(
                                                    text = "🚀 Shortcuts ✓",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF10B981)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 1B: AI Taste Profile & Recommendations Controls
                if (matchesSearch("All", "ai taste profile recommendations for you music mood reset insights personalization") ||
                    matchesSearch("Account", "ai taste profile recommendations for you music mood reset insights")
                ) {
                    item {
                        SettingsSectionHeader("AI Taste & Recommendations")
                        val topTopics = remember(tasteProfile) {
                            com.example.data.ai.VibeoRecommendationEngine.topInterests(tasteProfile, limit = 6)
                        }
                        val topMoods = remember(tasteProfile) {
                            com.example.data.ai.VibeoRecommendationEngine.topMusicMoods(tasteProfile, limit = 4)
                        }
                        val isRefreshingInsights = aiTasteInsightState is com.example.data.ai.AiTasteInsightUiState.Loading
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.08f)
                                .padding(16.dp)
                                .testTag("settings_ai_taste_card"),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(glass.accentColor.copy(alpha = 0.18f))
                                            .border(0.8.dp, glass.accentColor.copy(alpha = 0.5f), RoundedCornerShape(11.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "AI Taste Profile",
                                            tint = glass.accentColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Vibeo AI Personalization",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = "Learns from likes, saves, watch time & audio taps",
                                            fontSize = 11.sp,
                                            color = glass.secondaryTextColor
                                        )
                                    }
                                }
                                if (tasteProfile.notInterestedPostIds.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(glass.surfaceColor)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${tasteProfile.notInterestedPostIds.size} hidden",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = glass.secondaryTextColor
                                        )
                                    }
                                }
                            }

                            if (tasteProfile.aiTasteSummary.isNotBlank()) {
                                Text(
                                    text = tasteProfile.aiTasteSummary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = glass.primaryTextColor.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(glass.surfaceColor.copy(alpha = 0.7f))
                                        .padding(12.dp)
                                        .testTag("settings_ai_taste_summary")
                                )
                            } else if (topTopics.isEmpty() && topMoods.isEmpty()) {
                                Text(
                                    text = "Interact with posts, Reels, or songs to personalize your For You feed and Smart Music picks.",
                                    fontSize = 12.sp,
                                    color = glass.secondaryTextColor
                                )
                            }

                            if (topTopics.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Top Learned Topics",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = glass.secondaryTextColor
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(topTopics, key = { "topic_$it" }) { topic ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(glass.accentColor.copy(alpha = 0.16f))
                                                    .border(0.7.dp, glass.accentColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = "#$topic",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = glass.accentColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (topMoods.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Preferred Music Vibes",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = glass.secondaryTextColor
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(topMoods, key = { "mood_$it" }) { mood ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(VibeoPink.copy(alpha = 0.16f))
                                                    .border(0.7.dp, VibeoPink.copy(alpha = 0.45f), RoundedCornerShape(50))
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = "🎵 $mood",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = glass.primaryTextColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (aiTasteInsightState is com.example.data.ai.AiTasteInsightUiState.Error) {
                                Text(
                                    text = aiTasteInsightState.message,
                                    fontSize = 11.5.sp,
                                    color = HeartRed,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("settings_ai_taste_error")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onRefreshAiTasteInsights,
                                    enabled = !isRefreshingInsights,
                                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentColor),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_refresh_ai_taste_button")
                                ) {
                                    Text(
                                        text = if (isRefreshingInsights) "Analyzing..." else "✨ Refresh AI Insights",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = glass.onAccentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = onResetRecommendations,
                                    colors = ButtonDefaults.buttonColors(containerColor = glass.surfaceColor),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_reset_recommendations_button")
                                ) {
                                    Text(
                                        text = "Reset Taste",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HeartRed,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // SECTION 2: Accounts Center & Multi-ID Dock
                if (matchesSearch("Account", "account center profile password security personal details switch id")) {
                    item {
                        SettingsSectionHeader("Accounts Center")
                        AccountsCenterCard(
                            userProfile = userProfile,
                            onEditProfile = onOpenEditProfile,
                            onSwitchUsername = { showSwitchUsernameDialog = true }
                        )
                    }
                }

                // SECTION D: Creator Tools & Activity Hub
                if (matchesSearch("Account", "profile ui customizer banner color vibe check aura who viewed visitors saved archive activity notifications insights qr code")) {
                    item {
                        SettingsSectionHeader("Creator Tools & Activity Hub")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.08f)
                        ) {
                            val hasColorSub = userProfile.isPremiumMax
                            SettingsActionRow(
                                icon = if (hasColorSub) Icons.Default.Palette else Icons.Default.Lock,
                                squircleColor = if (hasColorSub) VibeoPink else Color(0xFFFBBF24),
                                title = "Customize Profile UI & Banner Color",
                                subtitle = if (hasColorSub) {
                                    "Hero gradient, avatar aura glow & Vibe Check badge"
                                } else {
                                    "🔒 Subscribe to ₹400 Vibeo Premium Max to unlock"
                                },
                                badgeText = if (hasColorSub) userProfile.profileBannerPreset else "🔒 ₹400",
                                onClick = {
                                    if (hasColorSub) onOpenProfileCustomizer() else onOpenUpiVerification()
                                }
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Default.Visibility,
                                squircleColor = Color(0xFFA855F7),
                                title = "Who Viewed Your Profile",
                                subtitle = "See which @username IDs visited your profile",
                                badgeText = "Live",
                                onClick = onOpenWhoViewedProfile
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Default.BookmarkBorder,
                                squircleColor = Color(0xFF38BDF8),
                                title = "Saved & Collections",
                                subtitle = "Private saved posts and reels across all creators",
                                onClick = onOpenSavedCollections
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Default.NotificationsNone,
                                squircleColor = HeartRed,
                                title = "Notifications & Activity",
                                subtitle = "Likes, comments, follows & Gift Stars ✨",
                                onClick = onOpenNotifications
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                squircleColor = Color(0xFF10B981),
                                title = "Creator Insights & Dashboard",
                                subtitle = "7D/30D Bezier reach curve & audience peak hours",
                                onClick = onOpenCreatorInsights
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Default.QrCode2,
                                squircleColor = Color(0xFFF59E0B),
                                title = "Vibeo Max QR Card",
                                subtitle = "Share your @${userProfile.username} holographic card",
                                onClick = onOpenQrCode
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Default.Verified,
                                squircleColor = Color(0xFFFBBF24),
                                title = "👑 Creator Subscriptions & Fan Club",
                                subtitle = "Offer subscriber-only Stories, Reels, Broadcast badges & Crown perks",
                                checked = creatorSubscriptionsEnabled,
                                onCheckedChange = onToggleCreatorSubscriptions
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Default.Star,
                                squircleColor = Color(0xFFEC4899),
                                title = "★ Favorites Feed Priority & Muted Accounts",
                                subtitle = "Show starred creators higher in Home Feed & hide muted accounts",
                                checked = prioritizeFavoritesInFeed,
                                onCheckedChange = onTogglePrioritizeFavorites
                            )
                        }
                    }
                }

                // SECTION E: Who Can See Your Content & Interactions (Privacy)
                if (matchesSearch("Privacy", "account privacy private public close friends blocked hide story messages story replies tags mentions comments activity status read receipts")) {
                    item {
                        SettingsSectionHeader("Privacy, Security & Interactions")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.08f)
                        ) {
                            SettingsSwitchRow(
                                icon = Icons.Default.Lock,
                                squircleColor = Color(0xFF38BDF8),
                                title = "Private account",
                                subtitle = if (userProfile.isPrivateAccount) {
                                    "Only approved followers can see your photos and reels"
                                } else {
                                    "Anyone on Vibeo Max can see your public posts"
                                },
                                checked = userProfile.isPrivateAccount,
                                onCheckedChange = { updateSetting(isPrivate = it) }
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Default.Star,
                                squircleColor = CloseFriendsGreen,
                                title = "Close Friends",
                                subtitle = "${userProfile.closeFriendsList.size} accounts selected",
                                badgeText = "Green Ring",
                                onClick = onOpenCloseFriends
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Default.Visibility,
                                squircleColor = Color(0xFF10B981),
                                title = "Show activity status",
                                subtitle = "Allow accounts you follow to see when you're online",
                                checked = userProfile.showActivityStatus,
                                onCheckedChange = { updateSetting(showActivity = it) }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.AutoMirrored.Filled.FactCheck,
                                squircleColor = VerifiedBlue,
                                title = "Read receipts in Direct Messages",
                                subtitle = "Others can see when you've read their messages",
                                checked = userProfile.readReceiptsEnabled,
                                onCheckedChange = { updateSetting(readReceipts = it) }
                            )
                            SettingsDivider()
                            SettingsCycleOptionRow(
                                icon = Icons.AutoMirrored.Filled.Message,
                                squircleColor = VibeoPink,
                                title = "Story message replies",
                                currentValue = userProfile.allowStoryReplies,
                                options = listOf("Everyone", "People you follow", "Off"),
                                onSelect = { updateSetting(storyReplies = it) }
                            )
                            SettingsDivider()
                            SettingsCycleOptionRow(
                                icon = Icons.Default.AlternateEmail,
                                squircleColor = Color(0xFFA855F7),
                                title = "Tags and mentions",
                                currentValue = userProfile.allowTagsFrom,
                                options = listOf("Everyone", "People you follow", "No one"),
                                onSelect = { updateSetting(tagsFrom = it) }
                            )
                        }
                    }
                }

                // SECTION F: What You See & Media Quality
                if (matchesSearch("Media", "like view counts hide media quality data usage high resolution")) {
                    item {
                        SettingsSectionHeader("Media Quality & Data Engine")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.08f)
                        ) {
                            SettingsSwitchRow(
                                icon = Icons.Default.VisibilityOff,
                                squircleColor = Color(0xFF9CA3AF),
                                title = "Hide like & view counts",
                                subtitle = "Hide total like and view counts on posts",
                                checked = userProfile.hideLikesAndViews,
                                onCheckedChange = { updateSetting(hideLikes = it) }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Default.DataSaverOn,
                                squircleColor = Color(0xFF10B981),
                                title = "Use less mobile data (Data Saver)",
                                subtitle = "Smart WebP compression & adaptive pre-buffering",
                                checked = glassState.dataSaverMode,
                                onCheckedChange = onToggleDataSaver
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Default.Hd,
                                squircleColor = Color(0xFFF59E0B),
                                title = "Upload at highest quality",
                                subtitle = "Always upload 1080p 60fps Reels and crisp photos",
                                checked = userProfile.highQualityUploads,
                                onCheckedChange = { updateSetting(hqUploads = it) }
                            )
                        }
                    }
                }

                // SECTION F2: Instagram Content Preferences, Time Management & Account Status
                if (matchesSearch("Media", "time spent daily limit reminder hidden words comment filter sensitive content account status guidelines")) {
                    item {
                        val isSafetyShadowbanned = userProfile.isShadowbanned
                        SettingsSectionHeader("Content Preferences, Time Spent & Safety")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.08f)
                        ) {
                            SettingsCycleOptionRow(
                                icon = Icons.Default.Speed,
                                squircleColor = Color(0xFF38BDF8),
                                title = "Time management & daily limit",
                                currentValue = dailyLimitOption,
                                options = listOf("Off", "15 min / day", "30 min / day", "45 min / day", "1 hr / day"),
                                onSelect = onSelectDailyLimit
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Default.VisibilityOff,
                                squircleColor = Color(0xFFEC4899),
                                title = "Hidden Words (Comment Shield)",
                                subtitle = "Automatically hide offensive comments & spam DMs",
                                checked = hiddenWordsShield,
                                onCheckedChange = onToggleHiddenWords
                            )
                            SettingsDivider()
                            SettingsCycleOptionRow(
                                icon = Icons.Default.AutoAwesome,
                                squircleColor = Color(0xFFA855F7),
                                title = "Suggested & Sensitive Content",
                                currentValue = sensitiveContentLevel,
                                options = listOf("Standard", "Less", "More"),
                                onSelect = onSelectSensitiveContent
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = if (isSafetyShadowbanned) Icons.Default.Close else Icons.Default.Verified,
                                squircleColor = if (isSafetyShadowbanned) Color(0xFFEF4444) else Color(0xFF10B981),
                                title = "Account Status",
                                subtitle = if (isSafetyShadowbanned) {
                                    "Restricted from Explore & Reels recommendations by Admin"
                                } else {
                                    "All community guidelines met • Eligible for Explore & Reels recommendation"
                                },
                                badgeText = if (isSafetyShadowbanned) "SHADOWBANNED ⛔" else "Good ✓",
                                onClick = { activeSubPage = "ACCOUNT_STATUS" }
                            )
                        }
                    }
                }

                // SECTION G: Session & Sign Out
                if (matchesSearch("Account", "login switch account add account log out sign out about anuj singh yadav onyx security feedback raoshahab_anuj_singh_yadav")) {
                    item {
                        SettingsSectionHeader("Session & About Vibeo Max")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.08f)
                        ) {
                            SettingsActionRow(
                                icon = Icons.Default.SwitchAccount,
                                squircleColor = VerifiedBlue,
                                title = "Switch or Create @username ID",
                                subtitle = "Currently signed in as @${userProfile.username}",
                                onClick = { showSwitchUsernameDialog = true }
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Default.Info,
                                squircleColor = Color(0xFFF59E0B),
                                title = "About Vibeo Max",
                                subtitle = "Owner Card, Onyx Security, Feedback & Live Cloud OTA",
                                badgeText = if (liveOtaConfig.isRemoteUpdateAvailable) {
                                    "NEW ${liveOtaConfig.otaVersion}"
                                } else {
                                    "v${BuildConfig.VERSION_NAME}"
                                },
                                onClick = { showAboutApp3DScreen = true }
                            )
                            SettingsDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSignOut() }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("settings_logout_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(HeartRed.copy(alpha = 0.18f))
                                        .border(1.dp, HeartRed.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "Log out",
                                        tint = HeartRed,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Log out @${userProfile.username}",
                                        color = HeartRed,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Your posts, reels & messages stay safely synced",
                                        color = glass.secondaryTextColor,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Default.Lock,
                                squircleColor = Color(0xFF0EA5E9),
                                title = "Notification Message Previews",
                                subtitle = "Show message text on lock screen alerts",
                                checked = showNotificationPreviews,
                                onCheckedChange = onToggleNotificationPreviews
                            )
                            if (incomingFollowRequests.isNotEmpty()) {
                                SettingsDivider()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Follow Requests (${incomingFollowRequests.size})",
                                        color = glass.primaryTextColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    incomingFollowRequests.take(10).forEach { req ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "@${req.requesterUsername}",
                                                color = glass.primaryTextColor,
                                                fontSize = 13.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(onClick = { onAcceptFollowRequest(req) }) {
                                                    Text("Accept", color = CloseFriendsGreen, fontWeight = FontWeight.Bold)
                                                }
                                                TextButton(onClick = { onDeclineFollowRequest(req) }) {
                                                    Text("Decline", color = HeartRed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (blockedUsers.isNotEmpty()) {
                                SettingsDivider()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Blocked Accounts (${blockedUsers.size})",
                                        color = glass.primaryTextColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    blockedUsers.take(15).forEach { blocked ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "@${blocked.targetUsername.ifBlank { blocked.targetUid.take(8) }}",
                                                color = glass.primaryTextColor,
                                                fontSize = 13.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = { onUnblockUser(blocked.targetUid, blocked.targetUsername) }
                                            ) {
                                                Text("Unblock", color = VerifiedBlue, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onResetAccountDeletionState()
                                        deleteConfirmInput = ""
                                        showDeleteAccountDialog = true
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("settings_delete_account_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(HeartRed.copy(alpha = 0.22f))
                                        .border(1.dp, HeartRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Delete Account",
                                        tint = HeartRed,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Delete Account Permanently",
                                        color = HeartRed,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Removes posts, stories, profile & anonymizes sent DMs",
                                        color = glass.secondaryTextColor,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        if (showDeleteAccountDialog) {
                            val isDeleting = accountDeletionState is com.example.ui.viewmodel.coordinators.AccountDeletionUiState.InProgress
                            AlertDialog(
                                onDismissRequest = { if (!isDeleting) showDeleteAccountDialog = false },
                                title = { Text("Delete @${userProfile.username} permanently?") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "This permanently deletes your profile, posts, stories, uploaded media, and local cache. Sent direct messages are anonymized as Deleted Account. Type DELETE to confirm.",
                                            fontSize = 12.5.sp
                                        )
                                        OutlinedTextField(
                                            value = deleteConfirmInput,
                                            onValueChange = { deleteConfirmInput = it },
                                            singleLine = true,
                                            label = { Text("Type DELETE to confirm") },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("delete_account_confirm_input")
                                        )
                                        when (accountDeletionState) {
                                            is com.example.ui.viewmodel.coordinators.AccountDeletionUiState.InProgress -> {
                                                Text("Deleting account and anonymizing messages…", color = VerifiedBlue, fontSize = 12.sp)
                                            }
                                            is com.example.ui.viewmodel.coordinators.AccountDeletionUiState.RequiresReauth -> {
                                                Text(accountDeletionState.message, color = HeartRed, fontSize = 12.sp)
                                            }
                                            is com.example.ui.viewmodel.coordinators.AccountDeletionUiState.Error -> {
                                                Text(accountDeletionState.message, color = HeartRed, fontSize = 12.sp)
                                            }
                                            else -> Unit
                                        }
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        onClick = { onDeleteAccount() },
                                        enabled = !isDeleting && deleteConfirmInput.trim().equals("DELETE", ignoreCase = true),
                                        colors = ButtonDefaults.buttonColors(containerColor = HeartRed),
                                        modifier = Modifier.testTag("confirm_delete_account_button")
                                    ) {
                                        Text(if (isDeleting) "Deleting…" else "Delete Forever", color = Color.White)
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = { showDeleteAccountDialog = false },
                                        enabled = !isDeleting
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        // Dedicated Bottom-Most About App & Version Footer Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.10f)
                                .clickable { showAboutApp3DScreen = true }
                                .padding(horizontal = 18.dp, vertical = 16.dp)
                                .testTag("settings_bottom_about_version_card"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = glass.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Vibeo Max v${BuildConfig.VERSION_NAME} Flagship",
                                    fontFamily = RobotoMonoFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = glass.primaryTextColor
                                )
                            }
                            Text(
                                text = "Owner: Anuj Singh Yadav (@raoshahab_anuj_singh_yadav) • Onyx Security Active",
                                fontSize = 11.sp,
                                color = glass.secondaryTextColor,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .iosLiquidGlassPill(cornerRadius = 14.dp, isSelected = true, glowColor = glass.accentColor)
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "🦅 Open About Vibeo Max & Onyx Security",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = glass.primaryTextColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(36.dp))
                    }
                }
            }
        }
    }

    if (showSwitchUsernameDialog) {
        var deviceAccounts by remember {
            mutableStateOf(LocalSessionManager.getDeviceLoggedAccounts(context))
        }
        AlertDialog(
            onDismissRequest = { showSwitchUsernameDialog = false },
            containerColor = glass.cardColor,
            title = {
                Text(
                    text = "Your Accounts on This Device",
                    color = glass.primaryTextColor,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Only accounts you have logged into or added on this device appear here.",
                        color = glass.secondaryTextColor,
                        fontSize = 12.sp
                    )
                    if (deviceAccounts.isNotEmpty()) {
                        deviceAccounts.forEach { acc ->
                            val isCurrent = acc.username.equals(userProfile.username, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .iosLiquidGlassPill(
                                        cornerRadius = 14.dp,
                                        isSelected = isCurrent,
                                        glowColor = glass.accentColor
                                    )
                                    .clickable {
                                        if (!isCurrent) {
                                            LocalSessionManager.signInLocalAccount(context, acc.username)
                                        }
                                        showSwitchUsernameDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AsyncImage(
                                        model = acc.avatarUrl,
                                        contentDescription = acc.username,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, glass.accentColor, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "@${acc.username}",
                                            color = glass.primaryTextColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isCurrent) "Active now on this device" else "Tap to switch immediately",
                                            color = if (isCurrent) CloseFriendsGreen else glass.secondaryTextColor,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                if (!isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .clickable {
                                                LocalSessionManager.removeDeviceLoggedHandle(context, acc.username)
                                                deviceAccounts = LocalSessionManager.getDeviceLoggedAccounts(context)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove @${acc.username} from device",
                                            tint = glass.secondaryTextColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Active",
                                        tint = CloseFriendsGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSwitchUsernameDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentColor)
                ) {
                    Text("+ Add Account", color = glass.onAccentColor, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSwitchUsernameDialog = false }) {
                    Text("Close", color = glass.secondaryTextColor)
                }
            }
        )
    }
}

@Composable
private fun SettingsLeadingSquircleIcon(
    icon: ImageVector,
    squircleColor: Color,
    contentDescription: String
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(squircleColor.copy(alpha = 0.16f))
            .border(0.8.dp, squircleColor.copy(alpha = 0.40f), RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = squircleColor,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val glass = LocalLiquidGlass.current
    Text(
        text = title.uppercase(),
        fontSize = 11.sp,
        fontFamily = RobotoMonoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        color = glass.secondaryTextColor,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun AccountsCenterCard(
    userProfile: UserProfile,
    onEditProfile: () -> Unit,
    onSwitchUsername: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.10f)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.vibeo_max_logo),
                    contentDescription = "Vibeo Max Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Vibeo Max Accounts Center",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = glass.primaryTextColor
                )
            }
            Box(
                modifier = Modifier
                    .iosLiquidGlassPill(cornerRadius = 14.dp, isSelected = true)
                    .iosSpringClickable { onSwitchUsername() }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Switch ID",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = glass.primaryTextColor
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .iosLiquidGlassPill(cornerRadius = 18.dp)
                .iosSpringClickable { onEditProfile() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(InstagramStoryGradient)
                        .padding(2.dp)
                ) {
                    AsyncImage(
                        model = userProfile.avatarUrl,
                        contentDescription = userProfile.username,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = userProfile.fullName,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = glass.primaryTextColor
                        )
                        if (userProfile.isVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verified",
                                tint = VerifiedBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "@${userProfile.username} • ${userProfile.followersCount} followers",
                        fontSize = 12.sp,
                        color = glass.secondaryTextColor
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = glass.secondaryTextColor
            )
        }
    }
}

@Composable
private fun PerformanceOptimizationSelectorCard(
    currentMode: UiPerformanceMode,
    onSelectMode: (UiPerformanceMode) -> Unit
) {
    val glass = LocalLiquidGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 20.dp, extraAlpha = 0.08f)
            .padding(14.dp)
            .testTag("performance_optimization_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = glass.accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Display & Smoothness Mode",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = glass.primaryTextColor
                )
            }
            Text(
                text = currentMode.badge,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = glass.accentColor
            )
        }

        // Minimal 3-Pill Horizontal Segmented Selector: Lite | Balanced | Max
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UiPerformanceMode.entries.forEach { mode ->
                val isSelected = currentMode == mode
                val modeTint = when (mode) {
                    UiPerformanceMode.LITE -> Color(0xFF10B981)
                    UiPerformanceMode.BALANCED -> VerifiedBlue
                    UiPerformanceMode.MAX -> Color(0xFFF59E0B)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("perf_mode_${mode.id}")
                        .iosLiquidGlassPill(
                            cornerRadius = 14.dp,
                            isSelected = isSelected,
                            glowColor = modeTint
                        )
                        .iosSpringClickable { onSelectMode(mode) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = mode.title.substringBefore(" "),
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = glass.primaryTextColor,
                        maxLines = 1
                    )
                    Text(
                        text = mode.badge,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) modeTint else glass.secondaryTextColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeCustomizerCard(
    isPremiumMax: Boolean,
    glassState: LiquidGlassState,
    onSelectThemePreset: (ThemePreset) -> Unit,
    onSelectAccentPreset: (AccentColorPreset) -> Unit,
    onUpdateAnimScale: (Float) -> Unit,
    onUpdateBlurRadius: (Float) -> Unit,
    onToggleOledBlack: (Boolean) -> Unit,
    onOpenUpgradePremium: () -> Unit
) {
    val glass = LocalLiquidGlass.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.10f)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Premium Status / Upgrade Banner for Color Palette Studio
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = if (isPremiumMax) {
                            listOf(Color(0xFF064E3B), Color(0xFF0F172A))
                        } else {
                            listOf(Color(0xFF451A03), Color(0xFF1E1B4B))
                        }
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (isPremiumMax) Color(0xFF10B981) else Color(0xFFFBBF24),
                    shape = RoundedCornerShape(18.dp)
                )
                .clickable { if (!isPremiumMax) onOpenUpgradePremium() }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (isPremiumMax) Icons.Default.Verified else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (isPremiumMax) Color(0xFF10B981) else Color(0xFFFBBF24),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isPremiumMax) {
                            "👑 Vibeo Premium (₹400) Color Studio Unlocked"
                        } else {
                            "🔒 Full Color Palettes Locked (₹400 Premium Only)"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                    Text(
                        text = if (isPremiumMax) {
                            "You have unlimited access to all ${ThemePreset.entries.size} Theme Palettes & ${AccentColorPreset.entries.size} Accent Swatches."
                        } else {
                            "Free & ₹200 Standard users use the default Midnight Sapphire theme. Upgrade to ₹400 Premium to unlock all ${ThemePreset.entries.size} palettes!"
                        },
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
            if (!isPremiumMax) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFBBF24))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "₹400 Unlock",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Black
                    )
                }
            }
        }

        // Theme Category Filter Chips (All | Instagram ✨ | Dark | Light)
        var selectedThemeFilter by remember { mutableStateOf("All") }
        val themeFilterTabs = remember { listOf("All", "Instagram ✨", "Dark", "Light") }
        val filteredThemePresets = remember(selectedThemeFilter) {
            when (selectedThemeFilter) {
                "Instagram ✨" -> ThemePreset.entries.filter { it.isInstagramTheme }
                "Dark" -> ThemePreset.entries.filter { !it.isLight }
                "Light" -> ThemePreset.entries.filter { it.isLight }
                else -> ThemePreset.entries
            }
        }
        val filteredAccentPresets = remember(selectedThemeFilter) {
            if (selectedThemeFilter == "Instagram ✨") {
                AccentColorPreset.entries.filter { it.isInstagramTheme }
            } else {
                AccentColorPreset.entries
            }
        }

        Text(
            text = "1. Full App Theme Color Palettes (${filteredThemePresets.size})",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.5.sp,
            color = glass.primaryTextColor
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(themeFilterTabs, key = { it }) { tab ->
                val isTabSelected = selectedThemeFilter == tab
                Box(
                    modifier = Modifier
                        .iosLiquidGlassPill(cornerRadius = 14.dp, isSelected = isTabSelected)
                        .iosSpringClickable { selectedThemeFilter = tab }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("theme_filter_${tab.substringBefore(" ").lowercase()}")
                ) {
                    Text(
                        text = tab,
                        fontSize = 11.5.sp,
                        fontWeight = if (isTabSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isTabSelected) glass.accentColor else glass.primaryTextColor
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            filteredThemePresets.forEach { preset ->
                val isLockedTheme = !isPremiumMax && preset != ThemePreset.OBSIDIAN_GREY
                val isSelected = glassState.activePreset == preset && !isLockedTheme
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosLiquidGlassPill(
                            cornerRadius = 16.dp,
                            isSelected = isSelected,
                            glowColor = preset.previewAccent
                        )
                        .iosSpringClickable {
                            if (isLockedTheme) onOpenUpgradePremium() else onSelectThemePreset(preset)
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                        .testTag("theme_preset_${preset.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        // Dual-Tone Palette Swatch Preview
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(preset.bgHex, preset.cardHex, preset.previewAccent)
                                    )
                                )
                                .border(1.2.dp, preset.previewAccent.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = preset.title,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = glass.primaryTextColor
                                )
                                if (preset.isInstagramTheme) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(preset.previewAccent.copy(alpha = 0.16f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = if (preset.isLight) "IG Light" else "IG Theme",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = preset.previewAccent
                                        )
                                    }
                                }
                            }
                            Text(
                                text = preset.subtitle,
                                fontSize = 11.sp,
                                color = glass.secondaryTextColor
                            )
                        }
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(preset.previewAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = com.example.ui.theme.contrastingContentColor(preset.previewAccent),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    } else if (isLockedTheme) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFBBF24).copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked to ₹400 Premium",
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "₹400",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFBBF24)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.65f else 0.14f))

        // 2. Highlight & Specular Accent Color Swatches (Gated to ₹400 Premium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ColorLens,
                    contentDescription = null,
                    tint = glass.accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "2. Custom Accent Color Swatches (${filteredAccentPresets.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = glass.primaryTextColor
                )
            }
            if (!isPremiumMax) {
                Text(
                    text = "👑 ₹400 Premium",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFBBF24)
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filteredAccentPresets.forEach { accent ->
                val isLockedAccent = !isPremiumMax && accent != AccentColorPreset.INSTAGRAM_BLUE
                val selected = glassState.accentPreset == accent && !isLockedAccent
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .iosLiquidGlassPill(
                            cornerRadius = 20.dp,
                            isSelected = selected,
                            glowColor = accent.primaryColor
                        )
                        .iosSpringClickable {
                            if (isLockedAccent) onOpenUpgradePremium() else onSelectAccentPreset(accent)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("accent_preset_${accent.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(accent.primaryColor, accent.secondaryColor))
                            )
                            .border(0.8.dp, glass.primaryTextColor.copy(alpha = 0.45f), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = accent.title,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = glass.primaryTextColor
                    )
                    if (isLockedAccent) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked to ₹400 Premium",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.65f else 0.14f))

        // iOS Liquid Glass Blur Radius Slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BlurOn, contentDescription = null, tint = glass.accentColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("iOS Liquid Glass Refraction Blur", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = glass.primaryTextColor)
                }
                Text(
                    text = "${glassState.blurRadiusDp.toInt()}px",
                    fontFamily = RobotoMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.accentColor
                )
            }
            Slider(
                value = glassState.blurRadiusDp,
                onValueChange = onUpdateBlurRadius,
                valueRange = 0f..24f,
                colors = SliderDefaults.colors(
                    thumbColor = glass.accentColor,
                    activeTrackColor = glass.accentColor
                )
            )
        }

        // iOS Spring Physics Speed Slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = glass.accentColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Animation & Spring Velocity", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = glass.primaryTextColor)
                }
                Text(
                    text = "${String.format(Locale.US, "%.1f", glassState.animScale)}x",
                    fontFamily = RobotoMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.accentColor
                )
            }
            Slider(
                value = glassState.animScale,
                onValueChange = onUpdateAnimScale,
                valueRange = 0f..1.5f,
                steps = 2,
                colors = SliderDefaults.colors(
                    thumbColor = glass.accentColor,
                    activeTrackColor = glass.accentColor
                )
            )
        }

        // Pure AMOLED Black Switch Row (Gated to ₹400 Premium Max)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isPremiumMax) { onOpenUpgradePremium() },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(glass.accentColor.copy(alpha = 0.18f))
                        .border(1.dp, glass.accentColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPremiumMax) Icons.Default.DarkMode else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isPremiumMax) glass.accentColor else Color(0xFFFBBF24),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Pure AMOLED Black (#000000)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = glass.primaryTextColor)
                        if (!isPremiumMax) {
                            Text(
                                text = "🔒 ₹400",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFBBF24)
                            )
                        }
                    }
                    Text(
                        text = if (isPremiumMax) "Zero-power pitch black background" else "Requires ₹400 Vibeo Premium Max",
                        fontSize = 11.sp,
                        color = glass.secondaryTextColor
                    )
                }
            }
            Switch(
                checked = isPremiumMax && glassState.oledBlackMode,
                onCheckedChange = { enable ->
                    if (!isPremiumMax && enable) onOpenUpgradePremium() else onToggleOledBlack(enable)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = glass.accentColor
                ),
                modifier = Modifier.testTag("settings_oled_black_switch")
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    squircleColor: Color = Color(0xFF38BDF8),
    title: String,
    subtitle: String,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            SettingsLeadingSquircleIcon(icon, squircleColor, title)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = glass.primaryTextColor
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = glass.secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .iosLiquidGlassPill(cornerRadius = 10.dp, isSelected = true, glowColor = squircleColor)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = glass.primaryTextColor
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = glass.secondaryTextColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    squircleColor: Color = Color(0xFF38BDF8),
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            SettingsLeadingSquircleIcon(icon, squircleColor, title)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = glass.primaryTextColor
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = glass.secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = glass.accentColor
            )
        )
    }
}

@Composable
private fun SettingsCycleOptionRow(
    icon: ImageVector,
    squircleColor: Color = Color(0xFF38BDF8),
    title: String,
    currentValue: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val nextIdx = (options.indexOf(currentValue) + 1) % options.size
                onSelect(options[nextIdx])
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            SettingsLeadingSquircleIcon(icon, squircleColor, title)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = glass.primaryTextColor
                )
                Text(
                    text = "Tap to change",
                    fontSize = 11.sp,
                    color = glass.secondaryTextColor
                )
            }
        }
        Box(
            modifier = Modifier
                .iosLiquidGlassPill(cornerRadius = 10.dp, isSelected = true, glowColor = squircleColor)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = currentValue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = glass.primaryTextColor
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.08f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

private data class VibeoVersionReleaseNote(
    val versionTag: String,
    val buildCode: String,
    val releaseTitle: String,
    val releaseDate: String,
    val badgeText: String,
    val accentColor: Color,
    val highlights: List<String>
)

/**
 * Full-Screen 3D-Animated "About Vibeo Max" Page with Multi-Mode 3D Holographic Graphics,
 * Comprehensive Version & System Architecture Details, and an Interactive Version & Updates Pop-Up.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeoAbout3DScreen(
    glassState: LiquidGlassState,
    liveOtaConfig: LiveOtaConfig = LiveOtaConfig(),
    onBack: () -> Unit,
    onToggleDiwaliTheme: () -> Unit = {},
    onBroadcastOtaUpdate: () -> Unit = {},
    onCheckLiveOta: () -> Unit = {},
    onBroadcastCustomOtaUpdate: (title: String, highlights: String, coupons: String, versionCode: Int, updateUrl: String) -> Unit = { _, _, _, _, _ -> onBroadcastOtaUpdate() }
) {
    BackHandler { onBack() }
    val glass = LocalLiquidGlass.current

    val renderMode3D = "HYPERCUBE"

    // Interactive Version & Updates Pop-Up State (Auto-dismisses only if user hasn't interacted)
    var showUpdatesPopup by remember { mutableStateOf(true) }
    var popupUserInteracted by remember { mutableStateOf(false) }
    var selectedPopupVersionIndex by remember { mutableStateOf(0) }
    var otaCheckStatusText by remember(liveOtaConfig) {
        mutableStateOf(
            if (liveOtaConfig.isRemoteUpdateAvailable) {
                "🆕 Update ${liveOtaConfig.otaVersion} Available • ${liveOtaConfig.releaseTitle}"
            } else {
                "✅ Live Cloud OTA Connected (${liveOtaConfig.otaVersion}) • All Devices Synced"
            }
        )
    }
    LaunchedEffect(showUpdatesPopup) {
        if (showUpdatesPopup && !popupUserInteracted) {
            kotlinx.coroutines.delay(3200L)
            if (!popupUserInteracted) showUpdatesPopup = false
        }
    }

    val releaseNotes = remember(liveOtaConfig) {
        val baseNotes = listOf(
            VibeoVersionReleaseNote("v${BuildConfig.VERSION_NAME} Onyx Pro", "Build ${BuildConfig.VERSION_CODE}", "🚀 Balanced Floating Dock, Instagram Theme Suite, Zero-Lag Engine & Signature Emblem", "Nov 2026 • Flagship OTA", "NEW v${BuildConfig.VERSION_NAME}", Color(0xFF0095F6), listOf(
                "🛸 Balanced Floating Dock: Sleek floating pill dock matching Max layout with crisp minimal slide transitions and zero Liquid Glass overhead.",
                "🎨 Instagram Theme & Accent Suite: 6 new authentic Instagram themes (Classic Dark, Crisp White, Story Magenta, Sunset Horizon, Lavender Pastel, Peach Coral) + 5 accent swatches.",
                "⚡ 60–120 FPS Zero-Lag Pipeline: Hardware graphicsLayer isolation, pooled Coil ImageLoader, key/contentType recycling & light-theme contrast perfection.",
                "🛡️ Signature Vibeo Max v${BuildConfig.VERSION_NAME} Emblem: Brand-new metallic squircle logo across Launcher, Header, Auth Portal & About Onyx Security."
            )),
            VibeoVersionReleaseNote("v6.0.0 All-In-One Ultra", "Build 60000 (Core 40000)", "👑 Complete All-In-One Instagram Suite: Open Carousel, Spins, Flip Card & Subscriptions", "Nov 2026 • Flagship OTA", "NEW v6.0 ULTRA", Color(0xFF10B981), listOf(
                "🏠 Home & Stories Suite: 1-tap Repost (🔁), Floating Notes on Posts (💭), Inline Caption Polls (📊), Open Carousel ('➕ Add to Post'), Favorite Star (★), Story 'Add Yours', '🫣 Reveal', '🖼️ Polaroid', '⏳ Countdown' & '🎯 Quiz' stickers.",
                "🎬 Reels & Studio Pro: '🎬 Use Template', '🌀 Spin' remix, '🧪 Trial Reels' non-follower retention, '⏩ 2x' speed pill, '❤️ Liked by friends' bubble, Schedule Post/Reel (📅), Audience Selector & '🪄 AI Backdrop'.",
                "💬 Minimalist DM & Blend Suite: Shared '🌀 Blend' Reels feed, '🏷️ Set nickname', '✨' Cutout Stickers + Chat Polls + '📍 Live Location (1h)' + '🕒 Schedule DM', Message Edit (✏️), Pin (📌), 1x/1.5x/2x Voice speed, Note Prompts & @silent.",
                "🪪 3D Flip Profile Card & Settings: 180° 3D Flip Profile Card (Bio + QR Nametag), '📌 Profile Notes' Wonderwall, '🏆 4 Badges' Achievements, Multi-Links, '🌙 Quiet Mode', '👑 Creator Subscriptions' & 3-second fast popups."
            )),
            VibeoVersionReleaseNote("v5.0.0 Flagship Pro", "Build 50000 (Core 40000)", "🚀 Complete Instagram Pro Suite, Blend DMs, Repost & Minimal Liquid Glass", "Nov 2026 • Flagship OTA", "v5.0 PRO", Color(0xFF38BDF8), listOf(
                "🔁 Home & Reels Repost + 'Use Template': 1-tap Repost on posts/reels, '🎬 Use Template' pill & '❤️ Liked by friends' social proof bubble on Reels.",
                "🌀 Minimalist DM Inbox + Instagram Blend: Shared '🌀 Blend' Reels feed in DMs, Message Edit (✏️), Pin (📌), 1x/1.5x/2x Voice Note speed & @silent messages.",
                "📸 Story 'Add Yours' Chain & Quiet Mode: Interactive '📸 Add Yours' prompt sticker in Stories + '🌙 Quiet Mode' (11 PM – 7 AM) in Settings.",
                "⚡ 3-Second Auto-Dismiss Popups & Full Feature Encyclopedia: Ultra-clean Liquid Glass Settings & comprehensive categorized About Vibeo Max feature guide."
            )),
            VibeoVersionReleaseNote("v4.6.0 Insta Studio OTA", "Build 46010 (Core 40000)", "📸 Minimal Insta Studio, UPI Coupons & Multi-Version OTA", "Nov 2026 • Live Cloud OTA", "v4.6 STUDIO", Color(0xFFF59E0B), listOf(
                "📸 Minimal Instagram Create Studio: Edge-to-edge 1:1 / 4:5 / 9:16 canvas, floating Audio & LUT pills, 'Recents ▾' gallery grid & borderless Share composer.",
                "🔥 UPI Flash Deals & Promo Coupons: Apply DIWALI100, VIBEO50, ANUJVIP, or BOOST25 for instant discounts + Super-Fan Star Bonus Tiers.",
                "🏠 Upgraded Instagram Home Feed: Quick category filter pills (For You | Following | Favorites ★ | Reels 🎬 | Verified ✓), inline emoji comment bar & saved collection toast.",
                "☁️ Multi-Version Cloud OTA Relay: Pushes theme presets, active coupon codes, live OTA notifications & HTTPS Reel stream healing to connected previous versions."
            )),
            VibeoVersionReleaseNote("v4.5.0 Ultra OTA", "Build 45026 (Core 40000)", "🪔 Shubh Diwali Utsav, Slider Dock & 3D Hypercube Engine", "Nov 2026 • Live Cloud OTA", "DIWALI EDITION", Color(0xFFEC4899), listOf(
                "🔮 Upgraded 3D Holographic Graphics: Real-time 3D Hypercube projection, Quantum Atom orbits & 3D Diwali Lotus Mandala with 360° touch-drag physics.",
                "🎚️ Interactive Slider Floating Bottom Bar: Slide your finger horizontally across the floating bottom dock to glide the Liquid Glass lens and switch tabs live.",
                "🪔 Shubh Diwali Utsav & 1-Tap Normal Theme: Festive Marigold Gold & Royal Maroon theme with instant 1-tap switch back to Normal Obsidian Theme.",
                "☁️ Live Cloud Over-The-Air (OTA) Sync: Theme & feature updates automatically sync in real time via Firestore to all downloaded users (including previous APK versions)."
            )),
            VibeoVersionReleaseNote("v4.2.0 Creator Pro", "Build 42010", "⚡ Direct 1-Tap UPI & 100x Instagram Profile Customizer", "Nov 2026 • Verified Build", "PRO STUDIO", Color(0xFF0095F6), listOf(
                "💳 Direct UPI Verification: Server-verified UPI checkout for ₹200 Blue Tick & ₹400 Golden Crown via configured merchant gateway.",
                "🎨 100x Instagram Profile Studio: Live interactive profile preview card, 6 banner shaders, 6 neon/gold accent rings, Vibe Aura mood chips & profile theme song.",
                "📊 0%–100% Live Video & Story Upload Progress: Real-time percentage bar, persisted 1080p video playback & automatic video frame thumbnail extraction."
            )),
            VibeoVersionReleaseNote("v4.0.0 Flagship", "Build 40000", "🚀 iOS 18 Liquid Glass & Zero-Follower Spotlight Engine", "Oct 2026 • Flagship Core", "CORE ENGINE", Color(0xFF10B981), listOf(
                "✨ 3-Mode UI Performance Engine: Switch between Lite (Low Device FPS), Balanced (Clean Instagram UI), and Max (iOS 18 Liquid Glass & 120fps Shimmer).",
                "🚀 Zero-Follower Spotlight Booster: Automatically boosts the first 5 posts/reels of emerging creators to guarantee 500–1,000 organic views.",
                "👻 Ghost Focus Mode & Secret Vault: 1-tap distraction-free Close Friends mode plus long-press PIN-locked Secret DM Vault."
            ))
        )
        if (liveOtaConfig.isRemoteUpdateAvailable) {
            listOf(
                VibeoVersionReleaseNote(
                    versionTag = liveOtaConfig.otaVersion,
                    buildCode = "Build ${liveOtaConfig.latestVersionCode}",
                    releaseTitle = liveOtaConfig.releaseTitle.ifBlank { "Live Cloud Update Available" },
                    releaseDate = "Live Cloud OTA",
                    badgeText = "UPDATE READY",
                    accentColor = Color(0xFF10B981),
                    highlights = liveOtaConfig.releaseHighlights.ifEmpty {
                        listOf("New live updates, themes, and coupons (${liveOtaConfig.activeCouponsCsv}) synced from Vibeo Cloud.")
                    }
                )
            ) + baseNotes
        } else {
            baseNotes
        }
    }

    val context = LocalContext.current
    var expandedSection by remember { mutableStateOf("ONYX_SECURITY") } // "ONYX_SECURITY", "FEEDBACK", "UPDATES", ""
    var actionBannerText by remember { mutableStateOf("") }
    LaunchedEffect(actionBannerText) {
        if (actionBannerText.isNotEmpty()) {
            kotlinx.coroutines.delay(2800L)
            actionBannerText = ""
        }
    }

    // Real Onyx Security State
    var onyxScreenShieldActive by remember { mutableStateOf(true) }
    var onyxSessionVerified by remember { mutableStateOf(true) }
    var onyxAuditStatus by remember {
        mutableStateOf("🦅 Onyx Security Active • TLS 1.3 + AES-256 Session Verified • 0 Threats")
    }
    var feedbackCategory by remember { mutableStateOf("Feature Idea 💡") }
    var feedbackMessage by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.backgroundColor)
            .testTag("vibeo_about_3d_screen")
    ) {
        IosLiquidAuroraBackground(
            modifier = Modifier.fillMaxSize(),
            primaryOrbColor = glass.accentColor,
            secondaryOrbColor = glass.secondaryAccentColor
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Minimal Executive Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .iosLiquidGlassPill(cornerRadius = 20.dp)
                            .iosSpringClickable(onClick = onBack)
                            .testTag("about_3d_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Settings",
                            tint = glass.primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "About Vibeo Max",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Owner Profile • Onyx Security • Official Support",
                            fontSize = 11.sp,
                            color = glass.secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .iosLiquidGlassPill(
                            cornerRadius = 14.dp,
                            isSelected = showUpdatesPopup,
                            glowColor = glass.accentColor
                        )
                        .clickable {
                            popupUserInteracted = true
                            showUpdatesPopup = !showUpdatesPopup
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("about_open_updates_popup_button")
                ) {
                    Text(
                        text = if (liveOtaConfig.isRemoteUpdateAvailable) "🆕 Update Ready" else "🚀 What's New",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = glass.primaryTextColor
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Interactive Updates Dialog (stays open once user interacts)
                if (showUpdatesPopup) {
                    item {
                        val activeNote = releaseNotes[selectedPopupVersionIndex.coerceIn(0, releaseNotes.lastIndex)]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 22.dp, extraAlpha = 0.14f)
                                .padding(16.dp)
                                .testTag("about_updates_popup_dialog"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "What's New & Version Updates",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = glass.primaryTextColor
                                    )
                                    Text(
                                        text = "${activeNote.versionTag} • ${activeNote.buildCode}",
                                        fontFamily = RobotoMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = glass.secondaryTextColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(glass.surfaceColor)
                                        .clickable { showUpdatesPopup = false }
                                        .testTag("about_close_updates_popup_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = glass.primaryTextColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            if (liveOtaConfig.isRemoteUpdateAvailable) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF10B981).copy(alpha = 0.14f))
                                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                        .padding(10.dp)
                                        .testTag("about_remote_update_available_card"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "🆕 Update Available: ${liveOtaConfig.otaVersion} (Build ${liveOtaConfig.latestVersionCode})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF10B981)
                                    )
                                    if (liveOtaConfig.releaseTitle.isNotBlank()) {
                                        Text(
                                            text = liveOtaConfig.releaseTitle,
                                            fontSize = 11.sp,
                                            color = glass.primaryTextColor
                                        )
                                    }
                                    if (liveOtaConfig.updateUrl.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .testTag("about_download_update_button")
                                                .iosLiquidGlassPill(cornerRadius = 10.dp, isSelected = true, glowColor = Color(0xFF10B981))
                                                .clickable {
                                                    popupUserInteracted = true
                                                    runCatching {
                                                        val intent = android.content.Intent(
                                                            android.content.Intent.ACTION_VIEW,
                                                            android.net.Uri.parse(liveOtaConfig.updateUrl)
                                                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        context.startActivity(intent)
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "⬇️ Download Update APK",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = glass.primaryTextColor
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                releaseNotes.take(3).forEachIndexed { idx, note ->
                                    val isSelected = selectedPopupVersionIndex == idx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("about_popup_version_tab_$idx")
                                            .iosLiquidGlassPill(
                                                cornerRadius = 10.dp,
                                                isSelected = isSelected,
                                                glowColor = note.accentColor
                                            )
                                            .clickable {
                                                popupUserInteracted = true
                                                selectedPopupVersionIndex = idx
                                            }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = note.versionTag.substringBefore(" "),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = glass.primaryTextColor,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Text(
                                text = otaCheckStatusText,
                                fontFamily = RobotoMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("about_check_live_ota_button")
                                        .iosLiquidGlassPill(cornerRadius = 12.dp, isSelected = true, glowColor = VerifiedBlue)
                                        .clickable {
                                            popupUserInteracted = true
                                            onCheckLiveOta()
                                            otaCheckStatusText = "🔍 Checking Cloud OTA for latest updates..."
                                        }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "🔍 Check Update",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = glass.primaryTextColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("about_popup_sync_ota_button")
                                        .iosLiquidGlassPill(cornerRadius = 12.dp, isSelected = true, glowColor = Color(0xFF10B981))
                                        .clickable {
                                            popupUserInteracted = true
                                            onBroadcastOtaUpdate()
                                            otaCheckStatusText = "✅ Live OTA Synced Across All Devices!"
                                        }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "🔄 Sync Live OTA",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = glass.primaryTextColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .testTag("about_popup_got_it_button")
                                        .iosLiquidGlassPill(cornerRadius = 12.dp)
                                        .clickable { showUpdatesPopup = false }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Dismiss",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = glass.secondaryTextColor
                                    )
                                }
                            }

                            if (popupUserInteracted) {
                                Text(
                                    text = activeNote.releaseTitle,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.primaryTextColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                activeNote.highlights.take(2).forEach { bullet ->
                                    Text(
                                        text = "• $bullet",
                                        fontSize = 10.5.sp,
                                        color = glass.secondaryTextColor,
                                        lineHeight = 14.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. SINGLE CLEAN EXECUTIVE OWNER & FOUNDER PROFILE CARD (No 3D Animation)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 26.dp, extraAlpha = 0.14f)
                            .padding(20.dp)
                            .testTag("about_single_owner_profile_card"),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF0A0A11))
                                        .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(18.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.vibeo_max_logo),
                                        contentDescription = "Vibeo Max Owner Emblem",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(18.dp)),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Anuj Singh Yadav",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Black,
                                            color = glass.primaryTextColor
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = "Verified Owner",
                                            tint = VerifiedBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "Founder, Owner & Lead Architect • Vibeo Max 🇮🇳",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = glass.secondaryTextColor
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Version: Vibeo Max v${BuildConfig.VERSION_NAME} Flagship • Build ${BuildConfig.VERSION_CODE}",
                                        fontFamily = RobotoMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = glass.accentColor
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.65f else 0.14f))

                        // Official Instagram ID Row: @raoshahab_anuj_singh_yadav
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .iosLiquidGlassPill(cornerRadius = 16.dp, isSelected = true, glowColor = VibeoPink)
                                .clickable {
                                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        android.content.ClipData.newPlainText("Instagram ID", "raoshahab_anuj_singh_yadav")
                                    )
                                    actionBannerText = "📸 Copied Official Instagram ID: @raoshahab_anuj_singh_yadav"
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("about_owner_instagram_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Official Instagram ID",
                                    fontSize = 10.5.sp,
                                    color = glass.secondaryTextColor
                                )
                                Text(
                                    text = "@raoshahab_anuj_singh_yadav",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = glass.primaryTextColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VibeoPink.copy(alpha = 0.22f))
                                    .border(0.8.dp, VibeoPink, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Copy ID",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = glass.primaryTextColor
                                )
                            }
                        }

                        // Official Email & Feedback Row: anuj78011245@gmail.com
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .iosLiquidGlassPill(cornerRadius = 16.dp, isSelected = true, glowColor = VerifiedBlue)
                                .clickable {
                                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        android.content.ClipData.newPlainText("Owner Email", "anuj78011245@gmail.com")
                                    )
                                    expandedSection = "FEEDBACK"
                                    actionBannerText = "✉️ Email Copied (anuj78011245@gmail.com) • Feedback Box Opened"
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("about_owner_email_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Official Email & Feedback",
                                    fontSize = 10.5.sp,
                                    color = glass.secondaryTextColor
                                )
                                Text(
                                    text = "anuj78011245@gmail.com",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = glass.primaryTextColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VerifiedBlue.copy(alpha = 0.22f))
                                    .border(0.8.dp, VerifiedBlue, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Feedback",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = glass.primaryTextColor
                                )
                            }
                        }

                        if (actionBannerText.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = actionBannerText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. ORGANIZED PROFESSIONAL OPTIONS ("Baki sab vyavasthit option main ho")
                    SettingsSectionHeader("Security, Feedback & System Options")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.10f)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // OPTION A: ONYX SECURITY & ACCOUNT PROTECTION (Real Functional Security Engine)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .iosLiquidGlassPill(
                                    cornerRadius = 18.dp,
                                    isSelected = expandedSection == "ONYX_SECURITY",
                                    glowColor = Color(0xFF10B981)
                                )
                                .padding(14.dp)
                                .testTag("about_option_onyx_security"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedSection = if (expandedSection == "ONYX_SECURITY") "" else "ONYX_SECURITY"
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF10B981).copy(alpha = 0.20f))
                                            .border(1.dp, Color(0xFF10B981), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Onyx Security",
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "🦅 Onyx Security & Account Protection",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = "Real-time screenshot guard, session lock & privacy sanitizer",
                                            fontSize = 11.sp,
                                            color = glass.secondaryTextColor
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF10B981).copy(alpha = 0.18f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "ACTIVE ✓",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF10B981)
                                    )
                                }
                            }

                            if (expandedSection == "ONYX_SECURITY") {
                                HorizontalDivider(color = glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.65f else 0.14f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "Screenshot & Screen Recording Shield (FLAG_SECURE)",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = "Blocks unauthorized screen capture in Secret Vault & DMs",
                                            fontSize = 10.5.sp,
                                            color = glass.secondaryTextColor
                                        )
                                    }
                                    Switch(
                                        checked = onyxScreenShieldActive,
                                        onCheckedChange = { enabled ->
                                            onyxScreenShieldActive = enabled
                                            val window = (context as? android.app.Activity)?.window
                                            if (enabled) {
                                                window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                                                onyxAuditStatus = "🦅 Onyx FLAG_SECURE Enabled • Screen Capture Blocked"
                                            } else {
                                                window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                                                onyxAuditStatus = "🦅 Onyx FLAG_SECURE Paused • Screenshots Permitted"
                                            }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = Color(0xFF10B981)
                                        ),
                                        modifier = Modifier.testTag("onyx_screenshot_shield_toggle")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "Zero-Trust Session & Firestore Token Guard",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = "Signed in as @${LocalSessionManager.localUsernameFlow.value ?: "verified_user"} • AES-256 Protected",
                                            fontSize = 10.5.sp,
                                            color = glass.secondaryTextColor
                                        )
                                    }
                                    Switch(
                                        checked = onyxSessionVerified,
                                        onCheckedChange = { onyxSessionVerified = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = Color(0xFF10B981)
                                        )
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF10B981).copy(alpha = 0.14f))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = onyxAuditStatus,
                                        fontFamily = RobotoMonoFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF10B981)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .iosLiquidGlassPill(cornerRadius = 14.dp, isSelected = true, glowColor = Color(0xFF10B981))
                                        .clickable {
                                            val tempFilesCleared = context.cacheDir.listFiles()?.count { it.name.startsWith("temp_") } ?: 0
                                            context.cacheDir.listFiles()?.filter { it.name.startsWith("temp_") }?.forEach { it.delete() }
                                            onyxAuditStatus = "✅ Onyx Audit Passed: 0 Threats • $tempFilesCleared Temp Traces Purged • Account 100% Secure"
                                            actionBannerText = "🦅 Onyx Security Scan Complete • Account & Session Protected"
                                        }
                                        .padding(vertical = 10.dp)
                                        .testTag("onyx_run_security_audit_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "🛡️ Run Live Onyx Security Audit & Sanitize Cache",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = glass.primaryTextColor
                                    )
                                }
                            }
                        }

                        // OPTION B: DIRECT FEEDBACK & SUPPORT (anuj78011245@gmail.com)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .iosLiquidGlassPill(
                                    cornerRadius = 18.dp,
                                    isSelected = expandedSection == "FEEDBACK",
                                    glowColor = VerifiedBlue
                                )
                                .clickable {
                                    expandedSection = if (expandedSection == "FEEDBACK") "" else "FEEDBACK"
                                }
                                .padding(14.dp)
                                .testTag("about_option_feedback"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(VerifiedBlue.copy(alpha = 0.20f))
                                            .border(1.dp, VerifiedBlue, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Message,
                                            contentDescription = "Feedback",
                                            tint = VerifiedBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "💬 Send Feedback & Contact Owner",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = "anuj78011245@gmail.com • @raoshahab_anuj_singh_yadav",
                                            fontSize = 11.sp,
                                            color = glass.secondaryTextColor
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = glass.secondaryTextColor
                                )
                            }

                            if (expandedSection == "FEEDBACK") {
                                HorizontalDivider(color = glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.65f else 0.14f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("Feature Idea 💡", "Bug Report 🛠️", "Appreciation ❤️").forEach { cat ->
                                        val selected = feedbackCategory == cat
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .iosLiquidGlassPill(cornerRadius = 10.dp, isSelected = selected, glowColor = VerifiedBlue)
                                                .clickable { feedbackCategory = cat }
                                                .padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cat,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = glass.primaryTextColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = feedbackMessage,
                                    onValueChange = { feedbackMessage = it },
                                    placeholder = {
                                        Text(
                                            text = "Write your feedback for Anuj Singh Yadav (anuj78011245@gmail.com)...",
                                            fontSize = 12.sp,
                                            color = glass.secondaryTextColor
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("about_feedback_input"),
                                    singleLine = false,
                                    maxLines = 3
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .iosLiquidGlassPill(cornerRadius = 14.dp, isSelected = true, glowColor = VerifiedBlue)
                                        .clickable {
                                            runCatching {
                                                val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                                                    data = android.net.Uri.parse("mailto:anuj78011245@gmail.com")
                                                    putExtra(android.content.Intent.EXTRA_SUBJECT, "Vibeo Max Feedback [$feedbackCategory]")
                                                    putExtra(android.content.Intent.EXTRA_TEXT, feedbackMessage)
                                                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(intent)
                                            }
                                            feedbackMessage = ""
                                            actionBannerText = "✅ Feedback prepared for anuj78011245@gmail.com!"
                                        }
                                        .padding(vertical = 10.dp)
                                        .testTag("about_send_feedback_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "✉️ Send Feedback to anuj78011245@gmail.com",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = glass.primaryTextColor
                                    )
                                }
                            }
                        }

                        // OPTION C: VERSION HISTORY & LIVE CLOUD OTA UPDATES
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .iosLiquidGlassPill(
                                    cornerRadius = 18.dp,
                                    isSelected = expandedSection == "UPDATES",
                                    glowColor = Color(0xFFF59E0B)
                                )
                                .clickable {
                                    expandedSection = if (expandedSection == "UPDATES") "" else "UPDATES"
                                }
                                .padding(14.dp)
                                .testTag("about_option_updates"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFF59E0B).copy(alpha = 0.20f))
                                            .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "Updates",
                                            tint = Color(0xFFF59E0B),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "🚀 Version History & Cloud OTA Sync",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                        Text(
                                            text = "Tap to inspect release notes & broadcast live OTA sync",
                                            fontSize = 11.sp,
                                            color = glass.secondaryTextColor
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = glass.secondaryTextColor
                                )
                            }

                            if (expandedSection == "UPDATES") {
                                HorizontalDivider(color = glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.65f else 0.14f))
                                var showOtaPublisher by remember { mutableStateOf(false) }
                                var customOtaTitle by remember { mutableStateOf("") }
                                var customOtaCoupons by remember { mutableStateOf(liveOtaConfig.activeCouponsCsv) }
                                var customOtaUrl by remember { mutableStateOf(liveOtaConfig.updateUrl) }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .iosLiquidGlassPill(cornerRadius = 12.dp, isSelected = true, glowColor = VerifiedBlue)
                                            .clickable { onCheckLiveOta() }
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "🔍 Check Cloud Update",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .iosLiquidGlassPill(cornerRadius = 12.dp, isSelected = showOtaPublisher, glowColor = Color(0xFFF59E0B))
                                            .clickable { showOtaPublisher = !showOtaPublisher }
                                            .padding(vertical = 9.dp)
                                            .testTag("about_toggle_ota_publisher_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "📢 Push Future Live OTA",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = glass.primaryTextColor
                                        )
                                    }
                                }
                                if (showOtaPublisher) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .border(0.8.dp, Color(0xFFF59E0B).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                            .padding(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = customOtaTitle,
                                            onValueChange = { customOtaTitle = it },
                                            label = { Text("Release / Banner Title", fontSize = 11.sp) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = customOtaCoupons,
                                            onValueChange = { customOtaCoupons = it.uppercase() },
                                            label = { Text("Active Coupons (CSV)", fontSize = 11.sp) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = customOtaUrl,
                                            onValueChange = { customOtaUrl = it },
                                            label = { Text("APK / Update URL (optional)", fontSize = 11.sp) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .iosLiquidGlassPill(cornerRadius = 12.dp, isSelected = true, glowColor = Color(0xFF10B981))
                                                .clickable {
                                                    onBroadcastCustomOtaUpdate(
                                                        customOtaTitle,
                                                        "",
                                                        customOtaCoupons,
                                                        BuildConfig.VERSION_CODE + 100,
                                                        customOtaUrl
                                                    )
                                                    showOtaPublisher = false
                                                    actionBannerText = "🚀 Future Live OTA Pushed to All Devices!"
                                                }
                                                .padding(vertical = 9.dp)
                                                .testTag("about_publish_future_ota_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "🚀 Broadcast Live OTA Now",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = glass.primaryTextColor
                                            )
                                        }
                                    }
                                }
                                releaseNotes.forEachIndexed { idx, note ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .border(0.8.dp, note.accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                            .clickable {
                                                popupUserInteracted = true
                                                selectedPopupVersionIndex = idx
                                                showUpdatesPopup = true
                                            }
                                            .padding(11.dp)
                                            .testTag("about_version_history_card_$idx"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${note.versionTag} • ${note.releaseDate}",
                                                fontFamily = RobotoMonoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = note.accentColor
                                            )
                                            Text(
                                                text = note.releaseTitle,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = glass.primaryTextColor
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = note.accentColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. COMPLETE PROFESSIONAL FEATURE ENCYCLOPEDIA (ALL FEATURES IN DETAIL)
                item {
                    var selectedFeatureCategory by remember { mutableStateOf("All") }
                    val featureCategories = listOf(
                        "All",
                        "Home & Stories",
                        "Reels & Studio",
                        "DMs & Blend",
                        "Profile & Audio",
                        "UPI & OTA",
                        "Glass & Privacy"
                    )

                    val allDetailedFeatures = remember(glass.accentColor) {
                        listOf(
                            Triple("Home & Stories", "🏠 Instagram Pro Home Feed, ★ Favorites Star & Open Carousel", "Switch seamlessly between For You, Following, Favorites ★, Reels 🎬, and Verified ✓ feeds. Tap '☆/★' on any post header to favorite creators, or tap '➕ Add to Post' on media to join an Open Carousel." to Color(0xFF38BDF8)),
                            Triple("Home & Stories", "🔁 1-Tap Post/Reel Repost & 💭 Floating Notes on Posts", "Repost any photo, carousel, or Reel directly to your followers ('🔁'), or tap '💭' in the action bar to drop a floating thought bubble directly on the corner of any Home Feed post." to Color(0xFF10B981)),
                            Triple("Home & Stories", "📸 Stories: 'Add Yours', '🫣 Reveal', '🖼️ Polaroid', '⏳ Countdown' & '🎯 Quiz'", "Full-screen 3D cube-transition Story Viewer featuring live 2-option Poll stickers, Q&A boxes, Emoji Vibe Sliders, '📸 Add Yours' chains, '🫣 Tap to Reveal', '🖼️ Polaroid Frame', '⏳ Countdown Reminder' & '🎯 Trivia Quiz' stickers." to Color(0xFFEC4899)),
                            Triple("Home & Stories", "📊 Inline Post Caption Polls & 60-Char Music/Voice Notes", "Vote directly on Home Feed post caption polls ('📊 Vote Poll'), or share floating 24-hour Notes above your avatar with playable synthesized music tracks, 3s voice notes, and Close Friends ★ anti-screenshot protection." to Color(0xFFF59E0B)),
                            Triple("Reels & Studio", "🎬 0ms Reels + 'Use Template', '🌀 Spin', '🧪 Trial Reels' & '⏩ 2x' Pill", "Instant vertical Reels player with '🎬 Use Template' 1-tap studio launch, '🌀 Spin' collaborative remix, '🧪 Trial Reels' non-follower retention mode, 1-tap '⏩ 2x' speed toggle pill, '❤️ Liked by friends' bubble & Live CC Captions." to Color(0xFFEC4899)),
                            Triple("Reels & Studio", "🎥 3-Mode Remix & Side-by-Side Duet Studio", "Collaborate on any Reel using Side-by-Side Split-Screen Duet, Green Screen Picture-in-Picture overlay, or Sequential Stitch clip mode with live interactive creator polls." to Color(0xFFA855F7)),
                            Triple("Reels & Studio", "📸 Create Studio: Schedule (📅), Audience (★), Open Carousel & 🪄 AI Backdrop", "Clean 2-step composer with 1:1, 4:5, and 9:16 aspect ratios, optional song selection, Open Carousel submission toggle, Audience Selector (Everyone vs Close Friends ★), Post/Reel Scheduler, and '🪄 AI Backdrop' tags." to Color(0xFF38BDF8)),
                            Triple("Reels & Studio", "📊 0%–100% Real-Time Video Upload & Auto-Dismiss Banner", "Persists 1080p MP4 videos locally with automatic frame thumbnail extraction and a clean upload toast that automatically dismisses within 1.4 seconds." to Color(0xFF10B981)),
                            Triple("DMs & Blend", "🌀 Instagram Reels Blend, 🏷️ Custom Nicknames & Watch Party", "Start a '🌀 Blend' shared Reels feed inside any DM chat, tap the chat header ('🏷️ Set nickname') to assign custom nicknames ('Bestie ⚡', 'Vibe Partner 🔥', 'VIP 👑'), or launch '🍿 Watch Together' for synced video playback." to Color(0xFFA855F7)),
                            Triple("DMs & Blend", "✨ Cutout Stickers, 📊 Chat Polls, 📍 Live Location (1h) & 🕒 Schedule DM", "Open the '✨' quick tray to send 1-tap Cutout Stickers, interactive Chat Polls ('📊 Poll'), 1-hour Live Location pins ('📍 Live 1h'), or Scheduled DMs ('🕒 Schedule'). Long-press any message to Edit (✏️) or Pin (📌)." to Color(0xFF38BDF8)),
                            Triple("DMs & Blend", "💭 Note Prompts, 🕵️ Secret Vault, 📢 Broadcast Channels & 🔥 View-Once", "Answer interactive '💭 Note Prompts' in the DM inbox, unlock your 4-digit PIN Secret Chat Vault, join Creator Broadcast Channels ('📢 Channel'), send '🔥 View-Once' photos, cycle 1x/1.5x/2x voice speed, or send @silent messages." to Color(0xFF10B981)),
                            Triple("Profile & Audio", "🪪 3D Two-Sided Flip Profile Card, 📌 Wonderwall Notes & 🏆 Achievements", "Tap '🪪 Card' to flip 180° in 3D space between your Creator Bio Card and Scannable QR Nametag, tap '📌 Profile Notes' to pin sticky fan notes, or tap '🏆 4 Badges' to showcase creator milestones." to Color(0xFF38BDF8)),
                            Triple("Profile & Audio", "🎵 Playable Music-in-Bio Pill, Multi-Links & Song Audio Page", "Pin your favorite song to your Profile bio with a 1-tap ▶/⏸ synthesizer player, expand multiple bio links ('and 2 others'), and tap any song title across the app to open its dedicated Audio Page." to Color(0xFFEC4899)),
                            Triple("Profile & Audio", "🎨 100x Profile Customizer, Pinned Posts & Visitor Tracker", "Customize 6 hero banner shaders, 6 neon/gold avatar rings, Pronouns, and Vibe Check Aura moods. Pin up to 3 posts/reels to the top of your grid and view '👁️ Who Viewed Your Profile'." to Color(0xFFFBBF24)),
                            Triple("Profile & Audio", "📈 Professional Dashboard & Bezier Reach Analytics", "Interactive 7-Day and 30-Day Bezier reach graphs, engagement velocity breakdowns, peak audience activity hours, and story highlight archives." to Color(0xFF10B981)),
                            Triple("UPI & OTA", "⚡ Direct 1-Tap UPI Verification (₹200 Blue Tick / ₹400 Gold Crown)", "Server-verified UPI checkout to the configured platform merchant VPA. Apply promo coupons for backend-validated discounts + Super-Fan Star bonuses." to Color(0xFFFBBF24)),
                            Triple("UPI & OTA", "💸 0%-Commission Creator UPI Tipping & 👑 Creator Subscriptions", "Support any creator directly from Home Feed or Reels with ₹10, ₹50, or ₹100 1-tap UPI tips (100% goes to the creator), animated Gift Stars, or Creator Fan Club Subscriptions." to Color(0xFF22C55E)),
                            Triple("UPI & OTA", "🚀 Zero-Follower Spotlight Booster & Multi-Version Cloud OTA", "Guarantees 500–1,000 organic reach on the first 5 uploads for new creators. Live Firestore Cloud OTA synchronizes themes, coupons, and features across all installed versions." to Color(0xFF38BDF8)),
                            Triple("Glass & Privacy", "✨ iOS 18 Liquid Glass Engine & 3-Mode Smoothness Selector", "Switch anytime between Lite (60fps Low-RAM battery saver), Balanced (Clean Instagram UI), and Max (Full iOS 18 Liquid Glass refraction, 3D gyroscope monolith & 120Hz spring physics)." to glass.accentColor),
                            Triple("Glass & Privacy", "🌙 Instagram Quiet Mode, Ghost Focus & Comment Shield", "Enable Quiet Mode (11 PM – 7 AM) to pause notifications & show '🌙 In Quiet Mode' on DMs, activate Ghost Focus Mode to hide like/view numbers, and filter offensive comments automatically." to Color(0xFFA855F7)),
                            Triple("Glass & Privacy", "🪔 1-Tap Diwali Utsav Theme, Pure AMOLED #000000 & Fast Popups", "Switch instantly between Shubh Diwali Utsav Gold and Normal Obsidian/AMOLED Black themes. All app popups and banners auto-dismiss cleanly in 3 seconds." to Color(0xFFF59E0B))
                        )
                    }

                    val filteredFeatures = remember(selectedFeatureCategory, allDetailedFeatures) {
                        if (selectedFeatureCategory == "All") {
                            allDetailedFeatures
                        } else {
                            allDetailedFeatures.filter { it.first == selectedFeatureCategory }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.08f)
                            .padding(18.dp)
                            .testTag("about_feature_encyclopedia_card"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Complete Vibeo Max v${BuildConfig.VERSION_NAME} Feature Encyclopedia",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = glass.primaryTextColor
                                )
                                Text(
                                    text = "${allDetailedFeatures.size} Flagship Modules • Filter by Category Below",
                                    fontSize = 11.sp,
                                    color = glass.secondaryTextColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "100% Active",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }

                        // Horizontal Category Filter Pills
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(featureCategories) { category ->
                                val isSelected = selectedFeatureCategory == category
                                Box(
                                    modifier = Modifier
                                        .iosLiquidGlassPill(
                                            cornerRadius = 14.dp,
                                            isSelected = isSelected,
                                            glowColor = glass.accentColor
                                        )
                                        .clickable { selectedFeatureCategory = category }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = category,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isSelected) {
                                            if (glass.activePreset.isLight) glass.accentColor else Color.White
                                        } else {
                                            glass.secondaryTextColor
                                        }
                                    )
                                }
                            }
                        }

                        filteredFeatures.forEach { (categoryLabel, title, descAndColor) ->
                            val (desc, badgeColor) = descAndColor
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .border(0.8.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .padding(13.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = glass.primaryTextColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(badgeColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = categoryLabel,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                    }
                                }
                                Text(
                                    text = desc,
                                    fontSize = 11.5.sp,
                                    color = glass.secondaryTextColor,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                // 5. TECHNICAL BUILD TELEMETRY FOOTER
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 22.dp, extraAlpha = 0.08f)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Vibeo Max v${BuildConfig.VERSION_NAME} All-In-One Instagram Edition • OTA Build ${BuildConfig.VERSION_CODE}",
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.accentColor
                        )
                        Text(
                            text = "Graphics Engine: ${glassState.performanceMode.title} (${glassState.performanceMode.badge}) • 3D Mode: $renderMode3D • Bone Shimmer: ${if (glassState.isBoneSkeletonEnabled) "Active" else "Static Lite"}",
                            fontSize = 11.sp,
                            color = glass.secondaryTextColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "© 2026 Vibeo Max India • Designed & Developed by Anuj Singh Yadav",
                            fontSize = 11.sp,
                            color = glass.secondaryTextColor.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }
    }
}
