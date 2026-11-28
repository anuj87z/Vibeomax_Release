package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.BuildConfig
import com.example.R
import com.example.data.model.ActivityNotificationItem
import com.example.data.model.ChatMessageItem
import com.example.data.model.CommentItem
import com.example.data.model.CrossAccountDirectoryStore
import com.example.data.model.LiveOtaConfig
import com.example.data.model.NoteBubbleItem
import com.example.data.model.PostItem
import com.example.data.model.ProfileVisitorItem
import com.example.data.model.StoryHighlightAlbum
import com.example.data.model.StoryItem
import com.example.data.model.UserProfile
import com.example.data.remote.FirestoreErrorBus
import com.example.data.remote.OperationType
import com.example.data.remote.formatUserFacingFirestoreError
import com.example.data.remote.unwrapFirestoreOrRethrowCancel
import com.example.data.remote.vibeoFirestore
import com.example.data.repository.AuthRepository
import com.example.data.repository.CallRepository
import com.example.data.repository.CommentRepository
import com.example.data.repository.FollowRepository
import com.example.data.repository.MediaRepository
import com.example.data.repository.MessageRepository
import com.example.data.repository.NotificationRepository
import com.example.data.repository.PaymentRepository
import com.example.data.repository.PostRepository
import com.example.data.repository.StoryRepository
import com.example.data.repository.UserRepository
import com.example.data.repository.VibeoMaxRepository
import com.example.security.PinSecurityHelper
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.LiquidGlassState
import com.example.ui.theme.ProfileBannerPreset
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.UiPerformanceMode
import com.example.ui.theme.VibeAuraMood
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

enum class VibeoTab {
    HOME, EXPLORE, CREATE, REELS, PROFILE
}

enum class HomeFeedFilter(val label: String) {
    FOR_YOU("For You ✨"),
    ALL("All Feed"),
    SPOTLIGHT("Fresh Spotlight 🚀"),
    FOLLOWING("Following"),
    FAVORITES("Favorites")
}

data class ActiveCallSimulatorState(
    val peerUsername: String,
    val peerFullName: String,
    val peerAvatar: String,
    val isVideoCall: Boolean,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val isCameraPreviewOn: Boolean = true,
    val floatingEmojis: List<String> = emptyList(),
    val callPhase: String = "CONNECTED",
    val audioRoute: String = "SPEAKER",
    val isFrontCamera: Boolean = true,
    val videoFilterPreset: String = "Original",
    val noiseSuppressionEnabled: Boolean = true,
    val isScreenSharing: Boolean = false,
    val isWatchPartyInCall: Boolean = false,
    val isPipMinimized: Boolean = false,
    val startedAtEpochMs: Long = System.currentTimeMillis(),
    val callId: String = "",
    val connectionStatus: String = "RINGING",
    val isIncomingAnswered: Boolean = false
)

data class IncomingCallInviteState(
    val callId: String,
    val callerUsername: String,
    val callerFullName: String,
    val callerAvatar: String,
    val isVideoCall: Boolean,
    val offerSdp: String,
    val createdAtEpochMs: Long
)

data class UploadProgressState(
    val isUploading: Boolean = true,
    val modeLabel: String = "Reel", // "Reel", "Story", "Post", "Highlight"
    val progressPercent: Int = 0,
    val statusMessage: String = "Preparing media...",
    val mediaPreviewUrl: String = "",
    val isCompleted: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
}

class VibeoMaxViewModel(
    private val appContext: Context,
    private val repository: VibeoMaxRepository,
    val currentUserId: String
) : ViewModel() {

    private val authRepository = AuthRepository()
    private val userRepository by lazy { UserRepository(appContext) }
    private val postRepository by lazy { PostRepository(appContext) }
    private val storyRepository by lazy { StoryRepository(appContext) }
    private val commentRepository by lazy { CommentRepository(appContext) }
    private val messageRepository by lazy { MessageRepository(appContext) }
    private val notificationRepository by lazy { NotificationRepository(appContext) }
    private val mediaRepository by lazy { MediaRepository(appContext) }
    private val callRepository by lazy { CallRepository(appContext) }
    private val paymentRepository by lazy { PaymentRepository(appContext) }
    private val followRepository by lazy { FollowRepository(appContext) }

    private val callSessionCoordinator by lazy {
        com.example.ui.viewmodel.coordinators.CallSessionCoordinator(
            scope = viewModelScope,
            callRepository = callRepository,
            webRtcCallManager = webRtcCallManager,
            isCloudAuthenticated = { isCloudAuthenticated },
            onShowToast = ::showToast
        )
    }
    private val safetyPrivacyCoordinator by lazy {
        com.example.ui.viewmodel.coordinators.SafetyPrivacyCoordinator(
            appContext = appContext,
            scope = viewModelScope,
            isCloudAuthenticated = { isCloudAuthenticated },
            onShowToast = ::showToast
        )
    }
    private val mediaPublishCoordinator by lazy {
        com.example.ui.viewmodel.coordinators.MediaPublishCoordinator(
            appContext = appContext,
            scope = viewModelScope,
            mediaRepository = mediaRepository,
            postRepository = postRepository,
            storyRepository = storyRepository,
            isCloudAuthenticated = { isCloudAuthenticated }
        )
    }

    val callSessionState: StateFlow<com.example.calling.CallState>
        get() = callSessionCoordinator.callState
    val blockedUsers: StateFlow<List<com.example.data.model.BlockedUserItem>>
        get() = safetyPrivacyCoordinator.blockedUsers
    val blockedUserUids: StateFlow<Set<String>>
        get() = safetyPrivacyCoordinator.blockedUserUids
    val blockedUsernames: StateFlow<Set<String>>
        get() = safetyPrivacyCoordinator.blockedUsernames
    val incomingFollowRequests: StateFlow<List<com.example.data.model.FollowRequestItem>>
        get() = safetyPrivacyCoordinator.incomingFollowRequests
    val accountDeletionState: StateFlow<com.example.ui.viewmodel.coordinators.AccountDeletionUiState>
        get() = safetyPrivacyCoordinator.accountDeletionState
    val isPublishing: StateFlow<Boolean>
        get() = mediaPublishCoordinator.isPublishing
    val savedDrafts: StateFlow<List<com.example.data.local.CreatorDraftEntity>>
        get() = mediaPublishCoordinator.savedDrafts

    private val _showNotificationPreviews = MutableStateFlow(
        com.example.notifications.VibeoNotificationManager.shouldShowNotificationPreviews(appContext)
    )
    val showNotificationPreviews: StateFlow<Boolean> = _showNotificationPreviews.asStateFlow()

    private val cloudListeners = mutableListOf<com.google.firebase.firestore.ListenerRegistration>()
    private var conversationMetaJob: Job? = null
    private var cloudStoriesJob: Job? = null
    private var cloudOwnPostsJob: Job? = null
    private var cloudMessagesJob: Job? = null
    private var cloudNotificationsJob: Job? = null

    private val _uiState = MutableStateFlow<UiState<UserProfile>>(UiState.Loading)
    val uiState: StateFlow<UiState<UserProfile>> = _uiState.asStateFlow()

    private fun reportCloudError(
        error: Throwable,
        operationType: OperationType,
        path: String? = null
    ) {
        val message = formatUserFacingFirestoreError(error, operationType, path)
        Log.e(TAG, message, error)
        _uiState.value = UiState.Error(message, error)
        showToast(message)
    }

    private val isCloudAuthenticated: Boolean
        get() = authRepository.isCloudAuthenticated &&
            authRepository.currentUidOrNull == currentUserId &&
            !currentUserId.startsWith("local_") &&
            !currentUserId.startsWith("offline_")

    private val prefs = appContext.getSharedPreferences("vibeo_user_state_$currentUserId", Context.MODE_PRIVATE)

    private val initialUsername: String = run {
        val fromLocalId = currentUserId.removePrefix("local_").removePrefix("offline_").ifBlank { "vibeo_user" }
        prefs.getString("username", null)
            ?: authRepository.currentUser?.email?.substringBefore("@")
            ?: fromLocalId
    }

    private val initialFullName: String = run {
        prefs.getString("fullName", null)
            ?: runCatching { Firebase.auth.currentUser?.displayName }.getOrNull()
            ?: initialUsername.replace("_", " ").replaceFirstChar { it.uppercase() }
    }

    private val _selectedTab = MutableStateFlow(VibeoTab.HOME)
    val selectedTab: StateFlow<VibeoTab> = _selectedTab.asStateFlow()

    private val _homeFeedFilter = MutableStateFlow(HomeFeedFilter.FOR_YOU)
    val homeFeedFilter: StateFlow<HomeFeedFilter> = _homeFeedFilter.asStateFlow()

    private val _homeScrollToTopTrigger = MutableStateFlow(0)
    val homeScrollToTopTrigger: StateFlow<Int> = _homeScrollToTopTrigger.asStateFlow()

    // Scalable 2-Stage AI Personalization & Smart Music State
    private val aiService = com.example.data.ai.VibeoAiService(appContext)
    private val tasteRepository = com.example.data.ai.UserTasteRepository(appContext)
    val recommendationSessionSalt: Int = rememberSessionSalt(currentUserId)

    private val _tasteProfile = MutableStateFlow(tasteRepository.loadLocalProfile(currentUserId))
    val tasteProfile: StateFlow<com.example.data.ai.UserTasteProfile> = _tasteProfile.asStateFlow()

    private val _aiMusicRecommendationState = MutableStateFlow<com.example.data.ai.AiMusicRecommendationUiState>(
        com.example.data.ai.AiMusicRecommendationUiState.Idle
    )
    val aiMusicRecommendationState: StateFlow<com.example.data.ai.AiMusicRecommendationUiState> =
        _aiMusicRecommendationState.asStateFlow()

    private val _aiTasteInsightState = MutableStateFlow<com.example.data.ai.AiTasteInsightUiState>(
        com.example.data.ai.AiTasteInsightUiState.Idle
    )
    val aiTasteInsightState: StateFlow<com.example.data.ai.AiTasteInsightUiState> =
        _aiTasteInsightState.asStateFlow()

    private val _lastHiddenPostUndoId = MutableStateFlow<String?>(null)
    val lastHiddenPostUndoId: StateFlow<String?> = _lastHiddenPostUndoId.asStateFlow()

    private var smartMusicJob: kotlinx.coroutines.Job? = null
    private var lastMusicSuggestionKey: String = ""
    private var tasteSyncJob: kotlinx.coroutines.Job? = null

    private fun rememberSessionSalt(uid: String): Int =
        ((uid.hashCode() * 31) xor (System.currentTimeMillis() / 3_600_000L).toInt()).let {
            if (it == 0) 17 else it
        }

    private val isFounderAdminIdentity: Boolean =
        initialUsername.equals("anuj_singh_yadav", ignoreCase = true)
    private val storedIsVerified: Boolean =
        isFounderAdminIdentity || prefs.getBoolean("isVerified", false)
    private val storedUtr = prefs.getString("verifiedUtrNumber", if (isFounderAdminIdentity) "FOUNDER_ADMIN_INSTANT" else "") ?: ""
    private val storedTier = prefs.getString("premiumTier", if (isFounderAdminIdentity) "PREMIUM_MAX" else "FREE") ?: "FREE"
    private val resolvedInitialTier = if (isFounderAdminIdentity) {
        "PREMIUM_MAX"
    } else if (storedIsVerified) {
        if (storedTier == "FREE") "STANDARD" else storedTier
    } else {
        "FREE"
    }
    private val initialHasColorSub: Boolean = storedIsVerified && resolvedInitialTier == "PREMIUM_MAX"

    private fun readStringPrefCompat(stableKey: String, legacyKey: String, default: String): String =
        prefs.getString(stableKey, null) ?: prefs.getString(legacyKey, null) ?: default

    private fun readFloatPrefCompat(stableKey: String, legacyKey: String, default: Float): Float =
        if (prefs.contains(stableKey)) prefs.getFloat(stableKey, default) else prefs.getFloat(legacyKey, default)

    private fun readBooleanPrefCompat(stableKey: String, legacyKey: String, default: Boolean): Boolean =
        if (prefs.contains(stableKey)) prefs.getBoolean(stableKey, default) else prefs.getBoolean(legacyKey, default)

    private val initialDiwaliMode: Boolean = if (initialHasColorSub) {
        readBooleanPrefCompat("diwaliFestiveMode", "diwaliFestiveMode_v65", false)
    } else {
        false
    }

    private val _liquidGlassState = MutableStateFlow(
        LiquidGlassState(
            performanceMode = UiPerformanceMode.fromId(
                readStringPrefCompat("performanceMode", "performanceMode_v65", "BALANCED")
            ),
            animScale = prefs.getFloat("animScale", 1.0f),
            blurRadiusDp = readFloatPrefCompat("blurRadiusDp", "blurRadius_v65", 22.0f),
            oledBlackMode = if (initialHasColorSub) prefs.getBoolean("oledBlackMode", false) else false,
            dataSaverMode = prefs.getBoolean("dataSaverMode", false),
            dataSavedMb = prefs.getFloat("dataSavedMb", 0f).toDouble(),
            ghostFocusMode = prefs.getBoolean("ghostFocusMode", false),
            diwaliFestiveMode = initialDiwaliMode,
            otaBannerText = readStringPrefCompat(
                "otaBannerText",
                "otaBannerText_v65",
                "⚡ Vibeo Max v${BuildConfig.VERSION_NAME} • Live Cloud OTA Active"
            ),
            themePreset = if (initialHasColorSub) {
                ThemePreset.fromId(readStringPrefCompat("themePreset", "themePreset_v65", "OBSIDIAN_GREY"))
            } else {
                ThemePreset.OBSIDIAN_GREY
            },
            accentPreset = if (initialHasColorSub) {
                AccentColorPreset.fromId(readStringPrefCompat("accentPreset", "accentPreset_v65", "INSTAGRAM_BLUE"))
            } else {
                AccentColorPreset.INSTAGRAM_BLUE
            }
        )
    )
    val liquidGlassState: StateFlow<LiquidGlassState> = _liquidGlassState.asStateFlow()

    private val _liveOtaConfig = MutableStateFlow(
        LiveOtaConfig(
            otaVersion = prefs.getString("ota_cached_version", "v${BuildConfig.VERSION_NAME}-OTA")
                ?: "v${BuildConfig.VERSION_NAME}-OTA",
            latestVersionCode = prefs.getInt("ota_cached_version_code", BuildConfig.VERSION_CODE),
            releaseTitle = prefs.getString("ota_cached_release_title", "") ?: "",
            releaseHighlights = (prefs.getString("ota_cached_highlights", "") ?: "")
                .split("||").map { it.trim() }.filter { it.isNotEmpty() },
            otaBannerText = _liquidGlassState.value.otaBannerText,
            activeCouponsCsv = prefs.getString("ota_cached_coupons", "DIWALI100,VIBEO50,ANUJVIP,BOOST25")
                ?: "DIWALI100,VIBEO50,ANUJVIP,BOOST25",
            updateUrl = prefs.getString("ota_cached_update_url", "") ?: "",
            updatedAtMs = prefs.getLong("ota_cached_updated_at", 0L)
        )
    )
    val liveOtaConfig: StateFlow<LiveOtaConfig> = _liveOtaConfig.asStateFlow()

    // Persisted Instagram Settings Preferences (Survive Navigation & App Upgrades)
    private val _creatorSubscriptionsEnabled = MutableStateFlow(
        prefs.getBoolean("creatorSubscriptionsEnabled", true)
    )
    val creatorSubscriptionsEnabled: StateFlow<Boolean> = _creatorSubscriptionsEnabled.asStateFlow()

    private val _prioritizeFavoritesInFeed = MutableStateFlow(
        prefs.getBoolean("prioritizeFavoritesInFeed", true)
    )
    val prioritizeFavoritesInFeed: StateFlow<Boolean> = _prioritizeFavoritesInFeed.asStateFlow()

    private val _dailyLimitOption = MutableStateFlow(
        prefs.getString("dailyLimitOption", "45 min / day") ?: "45 min / day"
    )
    val dailyLimitOption: StateFlow<String> = _dailyLimitOption.asStateFlow()

    private val _hiddenWordsShield = MutableStateFlow(
        prefs.getBoolean("hiddenWordsShield", true)
    )
    val hiddenWordsShield: StateFlow<Boolean> = _hiddenWordsShield.asStateFlow()

    private val _sensitiveContentLevel = MutableStateFlow(
        prefs.getString("sensitiveContentLevel", "Standard") ?: "Standard"
    )
    val sensitiveContentLevel: StateFlow<String> = _sensitiveContentLevel.asStateFlow()

    private val _requestedProfileSubTab = MutableStateFlow<Int?>(null)
    val requestedProfileSubTab: StateFlow<Int?> = _requestedProfileSubTab.asStateFlow()

    // Local State Backing for Zero-State & Instant Username Login
    private val _localProfile = MutableStateFlow(
        UserProfile(
            id = currentUserId,
            userId = currentUserId,
            username = initialUsername,
            fullName = initialFullName,
            avatarUrl = prefs.getString("avatarUrl", null)?.takeIf { it.isNotBlank() }
                ?: Firebase.auth.currentUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
                ?: com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL,
            bio = prefs.getString("bio", "✨ Welcome to my Vibeo Max profile") ?: "",
            category = prefs.getString("category", "Creator") ?: "Creator",
            website = prefs.getString("website", "") ?: "",
            isVerified = storedIsVerified,
            verifiedUtrNumber = storedUtr.ifBlank { if (storedIsVerified) "DIRECT_UPI_VERIFIED" else "" },
            premiumTier = resolvedInitialTier,
            noteText = prefs.getString("noteText", "") ?: "",
            noteMusic = prefs.getString("noteMusic", "") ?: "",
            followersCount = CrossAccountDirectoryStore.getFollowersHandles(appContext, initialUsername).size.toLong()
                .coerceAtLeast(prefs.getLong("followersCount", 0L)),
            followingCount = CrossAccountDirectoryStore.getFollowingHandles(appContext, initialUsername).size.toLong()
                .coerceAtLeast(prefs.getLong("followingCount", 0L)),
            animScale = _liquidGlassState.value.animScale.toDouble(),
            blurRadius = _liquidGlassState.value.blurRadiusDp.toDouble(),
            oledBlackMode = _liquidGlassState.value.oledBlackMode,
            dataSaverMode = _liquidGlassState.value.dataSaverMode,
            dataSavedMb = _liquidGlassState.value.dataSavedMb,
            closeFriendsIds = prefs.getString("closeFriendsIds", "") ?: "",
            themePresetName = _liquidGlassState.value.themePreset.id,
            accentPresetName = _liquidGlassState.value.accentPreset.id,
            profileBannerPreset = if (initialHasColorSub) {
                prefs.getString("profileBannerPreset", "MIDNIGHT_SAPPHIRE") ?: "MIDNIGHT_SAPPHIRE"
            } else {
                "MIDNIGHT_SAPPHIRE"
            },
            profileAccentHex = if (initialHasColorSub) {
                prefs.getString("profileAccentHex", "INSTAGRAM_BLUE") ?: "INSTAGRAM_BLUE"
            } else {
                "INSTAGRAM_BLUE"
            },
            vibeAuraMood = if (initialHasColorSub) {
                prefs.getString("vibeAuraMood", "CREATOR_GRIND") ?: "CREATOR_GRIND"
            } else {
                "CREATOR_GRIND"
            },
            appLockPin = "",
            isPrivateAccount = prefs.getBoolean("isPrivateAccount", false),
            showActivityStatus = prefs.getBoolean("showActivityStatus", true),
            readReceiptsEnabled = prefs.getBoolean("readReceiptsEnabled", true),
            hideLikesAndViews = prefs.getBoolean("hideLikesAndViews", false),
            allowStoryReplies = prefs.getString("allowStoryReplies", "Everyone") ?: "Everyone",
            allowTagsFrom = prefs.getString("allowTagsFrom", "Everyone") ?: "Everyone",
            highQualityUploads = prefs.getBoolean("highQualityUploads", true),
            autoplayVideosWifiOnly = prefs.getBoolean("autoplayVideosWifiOnly", false),
            creatorUpiId = prefs.getString("creatorUpiId", "") ?: "",
            districtOrTehsil = prefs.getString("districtOrTehsil", "Satna / Panna") ?: "Satna / Panna",
            radiusKm = prefs.getInt("radiusKm", 25),
            noteVoiceDurationSec = prefs.getInt("noteVoiceDurationSec", 0),
            pronouns = prefs.getString("pronouns", "") ?: ""
        )
    )

    private val _localPosts = MutableStateFlow<List<PostItem>>(
        CrossAccountDirectoryStore.getAllSharedPosts(appContext, initialUsername)
    )
    private val _localStories = MutableStateFlow<List<StoryItem>>(
        CrossAccountDirectoryStore.getAllSharedStories(appContext)
    )
    private val _localComments = MutableStateFlow<List<CommentItem>>(
        CrossAccountDirectoryStore.getAllSharedComments(appContext)
    )
    private val _localMessages = MutableStateFlow<List<ChatMessageItem>>(
        CrossAccountDirectoryStore.getMessagesForAccount(appContext, initialUsername)
    )

    // Cross-Account Directory & Visitors State
    private val _registeredAccounts = MutableStateFlow<List<UserProfile>>(
        CrossAccountDirectoryStore.getAllAccounts(appContext)
    )
    val registeredAccounts: StateFlow<List<UserProfile>> = _registeredAccounts.asStateFlow()

    private val _profileVisitors = MutableStateFlow<List<ProfileVisitorItem>>(
        CrossAccountDirectoryStore.getProfileVisitors(appContext, initialUsername)
    )
    val profileVisitors: StateFlow<List<ProfileVisitorItem>> = _profileVisitors.asStateFlow()

    private val _viewedPeerProfile = MutableStateFlow<UserProfile?>(null)
    val viewedPeerProfile: StateFlow<UserProfile?> = _viewedPeerProfile.asStateFlow()

    // Song Audio Page & Preselected Audio in Create Studio
    private val _activeAudioPageTitle = MutableStateFlow<String?>(null)
    val activeAudioPageTitle: StateFlow<String?> = _activeAudioPageTitle.asStateFlow()

    private val _preselectedStudioAudioTag = MutableStateFlow("")
    val preselectedStudioAudioTag: StateFlow<String> = _preselectedStudioAudioTag.asStateFlow()

    // Startup Welcome Popup disabled (details moved to 3D About App page in Settings)
    private val _showFounderWelcomeDialog = MutableStateFlow(false)
    val showFounderWelcomeDialog: StateFlow<Boolean> = _showFounderWelcomeDialog.asStateFlow()

    // Modals, Sheets, and Overlays
    private val _showInstagramSettingsScreen = MutableStateFlow(false)
    val showInstagramSettingsScreen: StateFlow<Boolean> = _showInstagramSettingsScreen.asStateFlow()

    private val _showUpiVerificationSheet = MutableStateFlow(false)
    val showUpiVerificationSheet: StateFlow<Boolean> = _showUpiVerificationSheet.asStateFlow()

    private val _showProfileCustomizerSheet = MutableStateFlow(false)
    val showProfileCustomizerSheet: StateFlow<Boolean> = _showProfileCustomizerSheet.asStateFlow()

    private val _showWhoViewedProfileSheet = MutableStateFlow(false)
    val showWhoViewedProfileSheet: StateFlow<Boolean> = _showWhoViewedProfileSheet.asStateFlow()

    private val _showLiquidGlassSheet = MutableStateFlow(false)
    val showLiquidGlassSheet: StateFlow<Boolean> = _showLiquidGlassSheet.asStateFlow()

    private val _showNotificationsSheet = MutableStateFlow(false)
    val showNotificationsSheet: StateFlow<Boolean> = _showNotificationsSheet.asStateFlow()

    private val _hasUnreadNotifications = MutableStateFlow(false)
    val hasUnreadNotifications: StateFlow<Boolean> = _hasUnreadNotifications.asStateFlow()

    private val _showDmsScreen = MutableStateFlow(false)
    val showDmsScreen: StateFlow<Boolean> = _showDmsScreen.asStateFlow()

    private val _activeChatThreadId = MutableStateFlow<String?>(null)
    val activeChatThreadId: StateFlow<String?> = _activeChatThreadId.asStateFlow()

    private val _editedMessageIds = MutableStateFlow<Set<String>>(
        prefs.getStringSet("dm_edited_message_ids", emptySet())?.toSet() ?: emptySet()
    )
    val editedMessageIds: StateFlow<Set<String>> = _editedMessageIds.asStateFlow()

    private fun parseKeyValuePrefs(key: String): Map<String, String> =
        (prefs.getString(key, "") ?: "").split(";;").mapNotNull { entry ->
            val parts = entry.split("::", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) parts[0] to parts[1] else null
        }.toMap()

    private fun saveKeyValuePrefs(key: String, map: Map<String, String>) {
        prefs.edit().putString(key, map.entries.joinToString(";;") { "${it.key}::${it.value}" }).apply()
    }

    private val _pinnedMessageByThread = MutableStateFlow<Map<String, String>>(parseKeyValuePrefs("dm_pinned_messages"))
    val pinnedMessageByThread: StateFlow<Map<String, String>> = _pinnedMessageByThread.asStateFlow()

    private val _typingPeersByThread = MutableStateFlow<Map<String, String>>(emptyMap())
    val typingPeersByThread: StateFlow<Map<String, String>> = _typingPeersByThread.asStateFlow()

    private val _chatNicknameByPeer = MutableStateFlow<Map<String, String>>(parseKeyValuePrefs("dm_peer_nicknames"))
    val chatNicknameByPeer: StateFlow<Map<String, String>> = _chatNicknameByPeer.asStateFlow()

    private val _activeCallState = MutableStateFlow<ActiveCallSimulatorState?>(null)
    val activeCallState: StateFlow<ActiveCallSimulatorState?> = _activeCallState.asStateFlow()

    private val _incomingCallInvite = MutableStateFlow<IncomingCallInviteState?>(null)
    val incomingCallInvite: StateFlow<IncomingCallInviteState?> = _incomingCallInvite.asStateFlow()

    val webRtcCallManager = com.example.calling.VibeoWebRtcCallManager(appContext)
    private var activeCallRoomListener: com.google.firebase.firestore.ListenerRegistration? = null
    private val handledIncomingCallIds = mutableSetOf<String>()

    private val _activeStoryIndex = MutableStateFlow<Int?>(null)
    val activeStoryIndex: StateFlow<Int?> = _activeStoryIndex.asStateFlow()

    private val _activeCommentsPostId = MutableStateFlow<String?>(null)
    val activeCommentsPostId: StateFlow<String?> = _activeCommentsPostId.asStateFlow()

    private val _activeSharePost = MutableStateFlow<PostItem?>(null)
    val activeSharePost: StateFlow<PostItem?> = _activeSharePost.asStateFlow()

    private val _activeOptionsPost = MutableStateFlow<PostItem?>(null)
    val activeOptionsPost: StateFlow<PostItem?> = _activeOptionsPost.asStateFlow()

    private val _showEditProfileModal = MutableStateFlow(false)
    val showEditProfileModal: StateFlow<Boolean> = _showEditProfileModal.asStateFlow()

    private val _showQrCodeModal = MutableStateFlow(false)
    val showQrCodeModal: StateFlow<Boolean> = _showQrCodeModal.asStateFlow()

    private val _showCreatorInsightsModal = MutableStateFlow(false)
    val showCreatorInsightsModal: StateFlow<Boolean> = _showCreatorInsightsModal.asStateFlow()

    private val _showCloseFriendsModal = MutableStateFlow(false)
    val showCloseFriendsModal: StateFlow<Boolean> = _showCloseFriendsModal.asStateFlow()

    private val _showFollowersModalType = MutableStateFlow<String?>(null)
    val showFollowersModalType: StateFlow<String?> = _showFollowersModalType.asStateFlow()

    private val _showNoteComposerModal = MutableStateFlow(false)
    val showNoteComposerModal: StateFlow<Boolean> = _showNoteComposerModal.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()
    private var toastDismissJob: Job? = null

    private val _uploadProgressState = MutableStateFlow<UploadProgressState?>(null)
    val uploadProgressState: StateFlow<UploadProgressState?> = _uploadProgressState.asStateFlow()
    private var uploadProgressJob: Job? = null

    fun dismissUploadProgressOverlay() {
        uploadProgressJob?.cancel()
        _uploadProgressState.value = null
    }

    private fun startUploadProgressTracker(modeLabel: String, previewUrl: String, finalMessage: String) {
        uploadProgressJob?.cancel()
        val cleanPreview = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(
            previewUrl.split("|", ",").firstOrNull()?.trim() ?: ""
        )
        uploadProgressJob = viewModelScope.launch {
            if (isCloudAuthenticated) {
                val repoStage = mediaRepository.uploadProgress.value
                if (repoStage.stage == com.example.data.model.MediaUploadStage.FAILED) {
                    _uploadProgressState.value = UploadProgressState(
                        isUploading = false,
                        modeLabel = modeLabel,
                        progressPercent = 0,
                        statusMessage = repoStage.errorMessage?.takeIf { it.isNotBlank() } ?: "Upload failed",
                        mediaPreviewUrl = cleanPreview,
                        isCompleted = false
                    )
                    delay(1800)
                    _uploadProgressState.value = null
                    return@launch
                }
            }
            _uploadProgressState.value = UploadProgressState(
                isUploading = false,
                modeLabel = modeLabel,
                progressPercent = 100,
                statusMessage = if (isCloudAuthenticated) finalMessage else "Saved locally in Offline Preview",
                mediaPreviewUrl = cleanPreview,
                isCompleted = true
            )
            delay(1400)
            _uploadProgressState.value = null
        }
    }

    private val _notifications = MutableStateFlow<List<ActivityNotificationItem>>(
        CrossAccountDirectoryStore.getNotificationsForAccount(appContext, initialUsername)
    )
    val notifications: StateFlow<List<ActivityNotificationItem>> = _notifications.asStateFlow()

    private val _highlights = MutableStateFlow<List<StoryHighlightAlbum>>(loadHighlightsFromPrefs())
    val highlights: StateFlow<List<StoryHighlightAlbum>> = _highlights.asStateFlow()

    private fun loadHighlightsFromPrefs(): List<StoryHighlightAlbum> {
        val raw = prefs.getString("saved_highlights_raw", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(";;").mapNotNull { entry ->
            val parts = entry.split("::")
            if (parts.size >= 4) {
                StoryHighlightAlbum(
                    id = parts[0],
                    title = parts[1],
                    emoji = parts[2],
                    coverUrl = parts[3],
                    storyCount = 1
                )
            } else null
        }
    }

    private fun saveHighlightsToPrefs(list: List<StoryHighlightAlbum>) {
        val raw = list.joinToString(";;") { "${it.id}::${it.title}::${it.emoji}::${it.coverUrl}" }
        prefs.edit().putString("saved_highlights_raw", raw).apply()
    }

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    // Vibeo Max Ultra Exclusive States (Direct UPI Tipping, Disappearing Secret Space, Nearby Vibe District)
    private val _tipTargetCreator = MutableStateFlow<UserProfile?>(null)
    val tipTargetCreator: StateFlow<UserProfile?> = _tipTargetCreator.asStateFlow()

    private val _isSecretSpaceUnlocked = MutableStateFlow(false)
    val isSecretSpaceUnlocked: StateFlow<Boolean> = _isSecretSpaceUnlocked.asStateFlow()

    private val _showSecretSpacePinDialog = MutableStateFlow(false)
    val showSecretSpacePinDialog: StateFlow<Boolean> = _showSecretSpacePinDialog.asStateFlow()

    private val _selectedNearbyDistrict = MutableStateFlow(
        prefs.getString("districtOrTehsil", "Satna / Panna") ?: "Satna / Panna"
    )
    val selectedNearbyDistrict: StateFlow<String> = _selectedNearbyDistrict.asStateFlow()

    // Unified Streams: Cloud Firestore when Google-signed-in, Local State when Username-signed-in
    private val cloudProfileFlow = if (isCloudAuthenticated) {
        repository.observeUserProfile(currentUserId).catch { error ->
            reportCloudError(error.unwrapFirestoreOrRethrowCancel() ?: error, OperationType.GET, "users/$currentUserId")
            emit(null)
        }
    } else {
        flowOf(null)
    }

    val userProfile: StateFlow<UserProfile> = combine(
        cloudProfileFlow,
        _localProfile,
        _liquidGlassState
    ) { cloud, local, glass ->
        val base = cloud ?: local
        base.copy(
            username = local.username,
            fullName = local.fullName,
            avatarUrl = local.avatarUrl,
            bio = local.bio,
            category = local.category,
            website = local.website,
            followersCount = local.followersCount,
            followingCount = local.followingCount,
            themePresetName = glass.themePreset.id,
            accentPresetName = glass.accentPreset.id,
            animScale = glass.animScale.toDouble(),
            blurRadius = glass.blurRadiusDp.toDouble(),
            oledBlackMode = glass.oledBlackMode,
            dataSaverMode = glass.dataSaverMode,
            dataSavedMb = glass.dataSavedMb,
            profileBannerPreset = local.profileBannerPreset,
            profileAccentHex = local.profileAccentHex,
            vibeAuraMood = local.vibeAuraMood,
            appLockPin = local.appLockPin,
            isPrivateAccount = local.isPrivateAccount,
            showActivityStatus = local.showActivityStatus,
            readReceiptsEnabled = local.readReceiptsEnabled,
            hideLikesAndViews = local.hideLikesAndViews,
            allowStoryReplies = local.allowStoryReplies,
            allowTagsFrom = local.allowTagsFrom,
            highQualityUploads = local.highQualityUploads,
            autoplayVideosWifiOnly = local.autoplayVideosWifiOnly,
            isVerified = local.isVerified,
            verifiedUtrNumber = local.verifiedUtrNumber,
            premiumTier = local.premiumTier,
            noteText = local.noteText,
            noteMusic = local.noteMusic,
            creatorUpiId = local.creatorUpiId,
            districtOrTehsil = local.districtOrTehsil,
            radiusKm = local.radiusKm,
            noteVoiceDurationSec = local.noteVoiceDurationSec,
            pronouns = local.pronouns
        ).also { resolvedProfile ->
            if (_uiState.value !is UiState.Error) {
                _uiState.value = UiState.Success(resolvedProfile)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = _localProfile.value
    )

    val allPosts: StateFlow<List<PostItem>> = combine(_localPosts, userProfile) { local, profile ->
        val viewer = profile.username.trim().removePrefix("@").lowercase()
        local.map { p ->
            p.copy(
                isLiked = p.isLikedByUser(viewer),
                isSaved = p.isSavedByUser(viewer),
                isFollowingCreator = isFollowingUser(p.creatorUsername)
            )
        }.distinctBy { it.id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val filteredFeedPosts: StateFlow<List<PostItem>> = combine(
        combine(
            allPosts,
            _homeFeedFilter,
            _liquidGlassState,
            userProfile,
            _prioritizeFavoritesInFeed
        ) { posts, filter, glass, profile, prioritizeFavorites ->
            FilterContext(posts, filter, glass, profile, prioritizeFavorites)
        },
        _tasteProfile
    ) { ctx, taste ->
        val hiddenIds = taste.notInterestedPostIds.toHashSet()
        val unhidden = ctx.posts.filterNot { it.id in hiddenIds }

        // 1. Ghost / Pure Focus Mode: Strictly show Close Friends + own posts (Zero distraction!)
        val baseList = if (ctx.glass.ghostFocusMode) {
            val closeFriends = ctx.profile.closeFriendsList.map { it.lowercase() }.toSet()
            unhidden.filter { post ->
                post.creatorUsername.equals(ctx.profile.username, ignoreCase = true) ||
                    closeFriends.contains(post.creatorUsername.lowercase()) ||
                    (closeFriends.isEmpty() && post.isFollowingCreator)
            }
        } else {
            unhidden
        }

        // 2. Apply Feed Filter + Hybrid AI For You Ranking + Zero-Follower Booster ("Fresh Spotlight")
        when (ctx.filter) {
            HomeFeedFilter.FOR_YOU -> {
                val ranked = com.example.data.ai.VibeoRecommendationEngine.rankForYouPosts(
                    posts = baseList,
                    profile = taste,
                    currentUsername = ctx.profile.username,
                    sessionSalt = recommendationSessionSalt
                )
                if (ctx.prioritizeFavorites) {
                    ranked.sortedByDescending { it.isPinned || it.isFavoriteCreator }
                } else {
                    ranked
                }
            }
            HomeFeedFilter.ALL -> {
                baseList.sortedWith(
                    compareByDescending<PostItem> { it.isPinned }
                        .thenByDescending { ctx.prioritizeFavorites && it.isFavoriteCreator }
                        .thenByDescending { it.isSpotlightBoosted && it.creatorPostNumber <= 5 }
                        .thenByDescending { it.viewsCount }
                )
            }
            HomeFeedFilter.SPOTLIGHT -> {
                val spotlight = baseList.filter { it.isSpotlightBoosted || it.creatorPostNumber <= 5 }
                (if (spotlight.isNotEmpty()) spotlight else baseList)
                    .sortedByDescending { it.guaranteedReachTarget + it.viewsCount }
            }
            HomeFeedFilter.FOLLOWING -> baseList.filter { it.isFollowingCreator }
            HomeFeedFilter.FAVORITES -> baseList.filter { it.isFavoriteCreator }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val reelsList: StateFlow<List<PostItem>> = combine(allPosts, _tasteProfile) { posts, taste ->
        val rawReels = posts.filter {
            it.mediaType == "REEL" ||
                com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(it.mediaUrls)
        }
        com.example.data.ai.VibeoRecommendationEngine.rankReels(
            reels = rawReels,
            profile = taste,
            sessionSalt = recommendationSessionSalt
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val stories: StateFlow<List<StoryItem>> = _localStories.asStateFlow()

    private val cloudCommentsFlow = if (isCloudAuthenticated) {
        repository.observeComments(currentUserId).catch { error ->
            Log.w(TAG, "Error observing comments", error.unwrapFirestoreOrRethrowCancel())
            emit(emptyList())
        }
    } else {
        flowOf(emptyList())
    }

    val comments: StateFlow<List<CommentItem>> = combine(cloudCommentsFlow, _localComments) { cloud, local ->
        (local + cloud).distinctBy { it.id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val messages: StateFlow<List<ChatMessageItem>> = _localMessages.asStateFlow()

    // Combine current user's Note bubble with all other accounts' Notes from CrossAccountDirectoryStore
    val notesList: StateFlow<List<NoteBubbleItem>> = combine(
        userProfile,
        _registeredAccounts
    ) { profile, allAccounts ->
        val myBubble = NoteBubbleItem(
            username = profile.username,
            fullName = "Your note",
            avatarUrl = profile.avatarUrl,
            noteText = profile.noteText.ifBlank { "Share a note..." },
            musicTitle = profile.noteMusic,
            voiceDurationSec = profile.noteVoiceDurationSec,
            isOnline = true,
            isCurrentUser = true
        )
        val peerBubbles = allAccounts
            .filter { !it.username.equals(profile.username, ignoreCase = true) }
            .map { peer ->
                NoteBubbleItem(
                    username = peer.username,
                    fullName = peer.fullName,
                    avatarUrl = peer.avatarUrl,
                    noteText = peer.noteText.ifBlank { "⚡ Active on Vibeo Max" },
                    musicTitle = peer.noteMusic,
                    voiceDurationSec = peer.noteVoiceDurationSec,
                    isOnline = true,
                    isCurrentUser = false
                )
            }
        listOf(myBubble) + peerBubbles
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    init {
        com.example.ui.components.RealMusicSynthesizer.init(appContext)
        _uiState.value = UiState.Success(_localProfile.value)
        // Forward repository-level FirestoreErrorBus events directly to UI snackbar & UiState
        viewModelScope.launch {
            FirestoreErrorBus.latestUserMessage.collect { msg ->
                if (!msg.isNullOrBlank()) {
                    showToast(msg)
                    _uiState.value = UiState.Error(msg)
                    FirestoreErrorBus.consumeUserError()
                }
            }
        }
        // Register this account in the local account cache immediately
        CrossAccountDirectoryStore.upsertAccount(appContext, _localProfile.value)
        refreshCrossAccountData()

        // Gate ALL cloud Firestore listeners and writes strictly behind trusted Firebase Auth
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                userRepository.syncOwnProfile(_localProfile.value)
            }
            viewModelScope.launch {
                tasteRepository.fetchCloudProfile(currentUserId).onSuccess { cloudTaste ->
                    if (cloudTaste != null) {
                        _tasteProfile.value = cloudTaste
                    }
                }
            }
            listenToGlobalOtaConfig()
            listenToCloudMedia()
            listenToCloudDirectory()
            listenToCloudFollows()
            listenToCloudPosts()
            listenToCloudStories()
            listenToCloudComments()
            listenToCloudMessages()
            listenToCloudNotifications()
            listenToCloudVisitors()
            listenToIncomingCloudCalls()
            safetyPrivacyCoordinator.startObservingSafetyStreams()
            mediaPublishCoordinator.observeDrafts(currentUserId)
            com.example.notifications.VibeoFirebaseMessagingService.syncCurrentToken(appContext, viewModelScope)
            viewModelScope.launch {
                messageRepository.flushQueuedMessages()
            }
            viewModelScope.launch {
                mediaRepository.uploadProgress.collect { prog ->
                    when (prog.stage) {
                        com.example.data.model.MediaUploadStage.COMPRESSING,
                        com.example.data.model.MediaUploadStage.VALIDATING,
                        com.example.data.model.MediaUploadStage.UPLOADING,
                        com.example.data.model.MediaUploadStage.THUMBNAIL -> {
                            _uploadProgressState.value = UploadProgressState(
                                isUploading = true,
                                modeLabel = "Media",
                                progressPercent = (prog.fraction * 100f).toInt().coerceIn(5, 99),
                                statusMessage = "${prog.stage.name.lowercase().replaceFirstChar { it.uppercase() }} (${(prog.fraction * 100f).toInt()}%)...",
                                mediaPreviewUrl = prog.thumbnailUrl,
                                isCompleted = false
                            )
                        }
                        com.example.data.model.MediaUploadStage.FAILED -> {
                            _uploadProgressState.value = UploadProgressState(
                                isUploading = false,
                                modeLabel = "Media",
                                progressPercent = 0,
                                statusMessage = prog.errorMessage?.takeIf { it.isNotBlank() } ?: "Upload failed",
                                isCompleted = false
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }

        if (isCloudAuthenticated) {
            val firebaseUser = Firebase.auth.currentUser
            viewModelScope.launch {
                repository.ensureUserWorkspaceSeeded(
                    userId = currentUserId,
                    displayName = firebaseUser?.displayName,
                    email = firebaseUser?.email,
                    photoUrl = firebaseUser?.photoUrl?.toString()
                )
            }
            viewModelScope.launch {
                cloudProfileFlow.collect { serverProfile ->
                    if (serverProfile != null && serverProfile.username.isNotBlank()) {
                        val current = _localProfile.value
                        val isSameIdentity = current.username.equals(serverProfile.username, ignoreCase = true) ||
                            current.username.equals("vibeo_user", ignoreCase = true)
                        if (isSameIdentity) {
                            val rawMerged = current.copy(
                                username = current.username.ifBlank { serverProfile.username },
                                fullName = current.fullName.ifBlank { serverProfile.fullName },
                                avatarUrl = current.avatarUrl.ifBlank { serverProfile.avatarUrl },
                                bio = current.bio.ifBlank { serverProfile.bio },
                                category = current.category.ifBlank { serverProfile.category },
                                website = current.website.ifBlank { serverProfile.website },
                                isVerified = serverProfile.isVerified,
                                verifiedUtrNumber = serverProfile.verifiedUtrNumber,
                                premiumTier = serverProfile.premiumTier.ifBlank { current.premiumTier },
                                profileBannerPreset = if (current.profileBannerPreset != "MIDNIGHT_SAPPHIRE") current.profileBannerPreset else serverProfile.profileBannerPreset,
                                profileAccentHex = if (current.profileAccentHex != "INSTAGRAM_BLUE") current.profileAccentHex else serverProfile.profileAccentHex,
                                vibeAuraMood = if (current.vibeAuraMood != "CREATOR_GRIND") current.vibeAuraMood else serverProfile.vibeAuraMood,
                                noteText = current.noteText.ifBlank { serverProfile.noteText },
                                noteMusic = current.noteMusic.ifBlank { serverProfile.noteMusic }
                            )
                            val merged = enforceDefaultColorsIfUnsubscribed(rawMerged)
                            if (merged != current) {
                                _localProfile.value = merged
                                CrossAccountDirectoryStore.upsertAccount(appContext, merged)
                            }
                        }
                    }
                }
            }
        }
    }

    fun refreshFeed() {
        refreshCrossAccountData()
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                messageRepository.flushQueuedMessages()
                postRepository.loadPostsPage(pageSize = 25L).onSuccess { page ->
                    if (page.posts.isNotEmpty()) {
                        CrossAccountDirectoryStore.syncServerPostsSnapshot(appContext, page.posts)
                        _localPosts.value = CrossAccountDirectoryStore.getAllSharedPosts(appContext, _localProfile.value.username)
                    }
                }
            }
        }
        showToast("Feed refreshed")
    }

    fun syncProfileToCloudDirectory(profile: UserProfile) {
        if (!isCloudAuthenticated || profile.isShadowbanned) return
        viewModelScope.launch {
            userRepository.syncOwnProfile(profile).onFailure { err ->
                Log.w("VibeoCloudSync", "Profile cloud sync deferred: ${err.message}")
            }
        }
    }

    private fun listenToCloudMedia() {
        if (!isCloudAuthenticated) return
        try {
            val reg = appContext.vibeoFirestore().collection("shared_media")
                .whereEqualTo("isPrivate", false)
                .limit(40)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    var anyNewFileWritten = false
                    snapshot.documents.forEach { doc ->
                        if (doc.getString("kind") == "webrtc_call_room") return@forEach
                        val fileName = doc.getString("fileName") ?: doc.id
                        val b64 = doc.getString("base64Jpeg") ?: ""
                        if (com.example.ui.components.InstagramImageProcessor.materializeCloudMediaDoc(appContext, fileName, b64)) {
                            anyNewFileWritten = true
                        }
                    }
                    if (anyNewFileWritten) {
                        refreshCrossAccountData()
                    }
                }
            cloudListeners.add(reg)
        } catch (e: Exception) {
            Log.e("VibeoCloudSync", "Error setting up cloud media listener", e)
        }
    }

    private fun listenToCloudDirectory() {
        if (!isCloudAuthenticated) return
        try {
            val reg = appContext.vibeoFirestore().collection("directory_profiles")
                .limit(25)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("VibeoCloudSync", "Directory listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val myCurrentHandle = _localProfile.value.username.trim().removePrefix("@").lowercase()
                        val cloudProfiles = snapshot.documents.mapNotNull { doc ->
                            try {
                                val uname = (doc.getString("username") ?: doc.id).trim().removePrefix("@").lowercase()
                                if (uname.isBlank() || uname == "vibeo_user" || uname == "__vibeo_global_ota_config__") return@mapNotNull null

                                val isShadowbannedRemote = doc.getBoolean("isShadowbanned") == true ||
                                    doc.getString("accountStanding") == "SHADOWBANNED" ||
                                    doc.getString("moderationState") == "SHADOWBANNED" ||
                                    CrossAccountDirectoryStore.isBannedAccount(uname)

                                // If the currently logged-in user on this phone is shadowbanned remotely,
                                // record moderation standing in `moderationState` without mutating `premiumTier`.
                                if (isShadowbannedRemote && uname == myCurrentHandle) {
                                    val curr = _localProfile.value
                                    if (!curr.moderationState.equals("SHADOWBANNED", ignoreCase = true)) {
                                        _localProfile.value = curr.copy(
                                            moderationState = "SHADOWBANNED",
                                            category = "⛔ SHADOWBANNED ACCOUNT"
                                        )
                                    }
                                    return@mapNotNull null
                                }

                                // Hide banned accounts from all other users' directory, search, notes, and switcher
                                if (isShadowbannedRemote) return@mapNotNull null

                                val isVerifiedVal = doc.getBoolean("isVerified") ?: false
                                val premiumTierVal = doc.getString("premiumTier") ?: "FREE"
                                val bannerVal = doc.getString("profileBannerPreset") ?: "MIDNIGHT_SAPPHIRE"
                                val accentVal = doc.getString("profileAccentHex") ?: "INSTAGRAM_BLUE"
                                val moodVal = doc.getString("vibeAuraMood") ?: "CREATOR_GRIND"
                                val utrVal = doc.getString("verifiedUtrNumber") ?: ""
                                val rawAvatar = doc.getString("avatarUrl")?.takeIf { it.isNotBlank() }
                                    ?: com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL
                                val normalizedAvatar = com.example.ui.components.InstagramImageProcessor.normalizeCloudMediaUrl(
                                    context = appContext,
                                    rawUrl = rawAvatar,
                                    onMediaDownloaded = { refreshCrossAccountData() }
                                )

                                UserProfile(
                                    id = "id_$uname",
                                    userId = doc.getString("userId") ?: "local_$uname",
                                    username = uname,
                                    fullName = doc.getString("fullName")?.takeIf { it.isNotBlank() }
                                        ?: uname.replace("_", " ").replaceFirstChar { it.uppercase() },
                                    avatarUrl = normalizedAvatar,
                                    bio = doc.getString("bio") ?: "✨ Welcome to my Vibeo Max profile",
                                    category = doc.getString("category") ?: "Creator",
                                    website = doc.getString("website") ?: "",
                                    isVerified = isVerifiedVal,
                                    isPrivateAccount = doc.getBoolean("isPrivateAccount") ?: false,
                                    verifiedUtrNumber = utrVal,
                                    premiumTier = premiumTierVal,
                                    noteText = doc.getString("noteText") ?: "",
                                    noteMusic = doc.getString("noteMusic") ?: "",
                                    followersCount = doc.getLong("followersCount") ?: 0L,
                                    followingCount = doc.getLong("followingCount") ?: 0L,
                                    profileBannerPreset = bannerVal,
                                    profileAccentHex = accentVal,
                                    vibeAuraMood = moodVal,
                                    creatorUpiId = doc.getString("creatorUpiId") ?: "",
                                    districtOrTehsil = doc.getString("districtOrTehsil") ?: "Satna / Panna",
                                    radiusKm = (doc.getLong("radiusKm") ?: 25L).toInt(),
                                    noteVoiceDurationSec = (doc.getLong("noteVoiceDurationSec") ?: 0L).toInt(),
                                    pronouns = doc.getString("pronouns") ?: ""
                                )
                            } catch (_: Exception) {
                                null
                            }
                        }
                        CrossAccountDirectoryStore.upsertAccountsBatch(appContext, cloudProfiles)
                        _registeredAccounts.value = CrossAccountDirectoryStore.getAllAccounts(appContext)
                    }
                }
            cloudListeners.add(reg)
        } catch (e: Exception) {
            Log.e("VibeoCloudSync", "Error setting up cloud directory listener", e)
        }
    }

    private fun listenToCloudFollows() {
        if (!isCloudAuthenticated) return
        val uid = Firebase.auth.currentUser?.uid ?: return
        try {
            val db = appContext.vibeoFirestore()
            val handleSnapshot: (com.google.firebase.firestore.QuerySnapshot?, com.google.firebase.firestore.FirebaseFirestoreException?) -> Unit =
                { snapshot, error ->
                    if (error == null && snapshot != null) {
                        val activeEdges = mutableSetOf<String>()
                        val removedEdges = mutableSetOf<String>()
                        snapshot.documents.forEach { doc ->
                            val f = (doc.getString("followerUsername") ?: "").trim().removePrefix("@").lowercase()
                            val t = (doc.getString("targetUsername") ?: "").trim().removePrefix("@").lowercase()
                            val active = doc.getBoolean("isFollowing") ?: doc.getBoolean("active") ?: true
                            if (f.isNotBlank() && t.isNotBlank() && f != t) {
                                if (active) activeEdges.add("$f->$t") else removedEdges.add("$f->$t")
                            }
                        }
                        CrossAccountDirectoryStore.mergeServerFollowEdges(appContext, activeEdges, removedEdges)
                        refreshCrossAccountData()
                    }
                }
            val outgoingReg = db.collection("shared_follows")
                .whereEqualTo("followerUid", uid)
                .limit(100)
                .addSnapshotListener(handleSnapshot)
            val incomingReg = db.collection("shared_follows")
                .whereEqualTo("targetUid", uid)
                .limit(100)
                .addSnapshotListener(handleSnapshot)
            cloudListeners.add(outgoingReg)
            cloudListeners.add(incomingReg)
        } catch (e: Exception) {
            Log.e("VibeoCloudSync", "Error setting up cloud follows listener", e)
        }
    }

    fun syncPostToCloud(post: PostItem) {
        if (!isCloudAuthenticated) return
        viewModelScope.launch {
            postRepository.publishPost(post).onFailure { e ->
                Log.w("VibeoCloudSync", "Failed syncing post to cloud: ${e.message}")
            }
        }
    }

    private fun listenToCloudPosts() {
        if (!isCloudAuthenticated) return
        try {
            val reg = appContext.vibeoFirestore().collection("shared_posts")
                .whereEqualTo("isPrivateAuthor", false)
                .limit(50)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    if (snapshot != null) {
                        val cloudPosts = snapshot.documents.mapNotNull { doc ->
                            try {
                                val creator = (doc.getString("creatorUsername") ?: "").trim().removePrefix("@")
                                val rawMediaUrls = doc.getString("mediaUrls") ?: ""
                                if (creator.isBlank() || rawMediaUrls.isBlank()) return@mapNotNull null

                                val normalizedMediaUrls = com.example.ui.components.InstagramImageProcessor.normalizeCloudMediaUrlsCsv(
                                    context = appContext,
                                    rawCsv = rawMediaUrls,
                                    onMediaDownloaded = {
                                        _localPosts.value = CrossAccountDirectoryStore.getAllSharedPosts(appContext, _localProfile.value.username)
                                    }
                                )
                                val normalizedAvatar = com.example.ui.components.InstagramImageProcessor.normalizeCloudMediaUrl(
                                    context = appContext,
                                    rawUrl = doc.getString("creatorAvatar") ?: "",
                                    onMediaDownloaded = {
                                        _localPosts.value = CrossAccountDirectoryStore.getAllSharedPosts(appContext, _localProfile.value.username)
                                    }
                                )
                                val viewer = _localProfile.value.username.trim().removePrefix("@").lowercase()
                                val likedIdsList = PostItem.parseLowercaseIdList(doc.get("likedByUserIds"))
                                val savedIdsList = PostItem.parseLowercaseIdList(doc.get("savedByUserIds"))
                                val taggedUsersList = PostItem.parseStringList(doc.get("taggedUsers"))
                                val likedSet = likedIdsList.toSet()
                                val savedSet = savedIdsList.toSet()

                                PostItem(
                                    id = doc.id,
                                    userId = doc.getString("userId") ?: "local_$creator",
                                    creatorUsername = creator,
                                    creatorAvatar = normalizedAvatar,
                                    isCreatorVerified = doc.getBoolean("isCreatorVerified") ?: false,
                                    creatorPremiumTier = doc.getString("creatorPremiumTier") ?: "FREE",
                                    creatorBannerPreset = doc.getString("creatorBannerPreset") ?: "MIDNIGHT_SAPPHIRE",
                                    mediaUrls = normalizedMediaUrls,
                                    mediaType = doc.getString("mediaType") ?: "IMAGE",
                                    caption = doc.getString("caption") ?: "",
                                    location = doc.getString("location") ?: "",
                                    audioTitle = doc.getString("audioTitle") ?: "Original Audio",
                                    filterPreset = doc.getString("filterPreset") ?: "Original",
                                    brightness = doc.getDouble("brightness") ?: 0.0,
                                    contrast = doc.getDouble("contrast") ?: 1.0,
                                    saturation = doc.getDouble("saturation") ?: 1.0,
                                    vignette = doc.getDouble("vignette") ?: 0.0,
                                    likesCount = maxOf(doc.getLong("likesCount") ?: 0L, likedSet.size.toLong()),
                                    commentsCount = doc.getLong("commentsCount") ?: 0L,
                                    viewsCount = doc.getLong("viewsCount") ?: 1L,
                                    isLiked = viewer.isNotBlank() && likedSet.contains(viewer),
                                    isSaved = viewer.isNotBlank() && savedSet.contains(viewer),
                                    isFollowingCreator = isFollowingUser(creator),
                                    taggedUsers = taggedUsersList,
                                    collaboratorUsername = doc.getString("collaboratorUsername") ?: "",
                                    isPinned = doc.getBoolean("isPinned") ?: false,
                                    giftStarsCount = doc.getLong("giftStarsCount") ?: 0L,
                                    exploreCategory = doc.getString("exploreCategory") ?: "For You",
                                    likedByUserIds = likedIdsList,
                                    savedByUserIds = savedIdsList,
                                    isSpotlightBoosted = doc.getBoolean("isSpotlightBoosted") ?: false,
                                    guaranteedReachTarget = (doc.getLong("guaranteedReachTarget") ?: 0L).toInt(),
                                    creatorPostNumber = (doc.getLong("creatorPostNumber") ?: 1L).toInt(),
                                    voiceoverAudioUrl = doc.getString("voiceoverAudioUrl") ?: "",
                                    musicVolume = doc.getDouble("musicVolume") ?: 0.7,
                                    voiceoverVolume = doc.getDouble("voiceoverVolume") ?: 1.0,
                                    districtOrTehsil = doc.getString("districtOrTehsil") ?: "Satna / Panna",
                                    radiusKm = (doc.getLong("radiusKm") ?: 25L).toInt(),
                                    creatorUpiId = doc.getString("creatorUpiId") ?: ""
                                )
                            } catch (_: Exception) {
                                null
                            }
                        }
                        CrossAccountDirectoryStore.syncServerPostsSnapshot(appContext, cloudPosts)
                        _localPosts.value = CrossAccountDirectoryStore.getAllSharedPosts(appContext, _localProfile.value.username)
                            .filterNot { safetyPrivacyCoordinator.isBlocked(it.userId, it.creatorUsername) }
                    }
                }
            cloudListeners.add(reg)
        } catch (e: Exception) {
            Log.e("VibeoCloudSync", "Error setting up cloud posts listener", e)
        }
        // Also observe signed-in user's own posts so Private Account posts always stay synced
        cloudOwnPostsJob?.cancel()
        cloudOwnPostsJob = viewModelScope.launch {
            postRepository.observeOwnPosts(limit = 40L).collect { ownPosts ->
                if (ownPosts.isNotEmpty()) {
                    CrossAccountDirectoryStore.syncServerPostsSnapshot(appContext, ownPosts)
                    _localPosts.value = CrossAccountDirectoryStore.getAllSharedPosts(appContext, _localProfile.value.username)
                        .filterNot { safetyPrivacyCoordinator.isBlocked(it.userId, it.creatorUsername) }
                }
            }
        }
    }

    fun syncStoryToCloud(story: StoryItem) {
        if (!isCloudAuthenticated) return
        viewModelScope.launch {
            storyRepository.publishStory(story).onFailure { e ->
                Log.w("VibeoCloudSync", "Failed syncing story to cloud: ${e.message}")
            }
        }
    }

    private fun listenToCloudStories() {
        if (!isCloudAuthenticated) return
        cloudStoriesJob?.cancel()
        cloudStoriesJob = viewModelScope.launch {
            storyRepository.observeStories().collect { visibleStories ->
                val normalizedStories = visibleStories.mapNotNull { story ->
                    val creator = story.creatorUsername.trim().removePrefix("@")
                    if (creator.isBlank() || story.mediaUrl.isBlank()) return@mapNotNull null
                    if (safetyPrivacyCoordinator.isBlocked(story.userId, creator)) return@mapNotNull null
                    val normalizedMediaUrl = com.example.ui.components.InstagramImageProcessor.normalizeCloudMediaUrl(
                        context = appContext,
                        rawUrl = story.mediaUrl,
                        onMediaDownloaded = {
                            _localStories.value = CrossAccountDirectoryStore.getAllSharedStories(appContext)
                        }
                    )
                    val normalizedAvatar = com.example.ui.components.InstagramImageProcessor.normalizeCloudMediaUrl(
                        context = appContext,
                        rawUrl = story.creatorAvatar,
                        onMediaDownloaded = {
                            _localStories.value = CrossAccountDirectoryStore.getAllSharedStories(appContext)
                        }
                    )
                    story.copy(
                        creatorUsername = creator,
                        mediaUrl = normalizedMediaUrl,
                        creatorAvatar = normalizedAvatar
                    )
                }
                CrossAccountDirectoryStore.syncServerStoriesSnapshot(appContext, normalizedStories)
                _localStories.value = CrossAccountDirectoryStore.getAllSharedStories(appContext)
            }
        }
    }

    private fun syncCommentToCloud(comment: CommentItem) {
        if (!isCloudAuthenticated) return
        viewModelScope.launch {
            commentRepository.addComment(
                postId = comment.postId,
                authorUsername = comment.authorUsername,
                authorAvatar = comment.authorAvatar,
                content = comment.content,
                replyToUsername = comment.replyToUsername,
                isPrivatePost = comment.isPrivatePost
            )
        }
    }

    private fun listenToCloudComments() {
        if (!isCloudAuthenticated) return
        try {
            val reg = appContext.vibeoFirestore().collection("shared_comments")
                .whereEqualTo("isPrivatePost", false)
                .limit(60)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val cloudComments = snapshot.documents.mapNotNull { doc ->
                        try {
                            val postId = doc.getString("postId") ?: ""
                            val author = (doc.getString("authorUsername") ?: "").trim().removePrefix("@")
                            val content = doc.getString("content") ?: ""
                            if (postId.isBlank() || author.isBlank() || content.isBlank()) return@mapNotNull null
                            val normalizedAvatar = com.example.ui.components.InstagramImageProcessor.normalizeCloudMediaUrl(
                                context = appContext,
                                rawUrl = doc.getString("authorAvatar") ?: ""
                            )
                            CommentItem(
                                id = doc.id,
                                userId = doc.getString("userId") ?: "local_$author",
                                postId = postId,
                                authorUsername = author,
                                authorAvatar = normalizedAvatar,
                                content = content,
                                likesCount = doc.getLong("likesCount") ?: 0L,
                                isLiked = doc.getBoolean("isLiked") ?: false,
                                isPinned = doc.getBoolean("isPinned") ?: false,
                                isPrivatePost = doc.getBoolean("isPrivatePost") ?: false,
                                replyToUsername = doc.getString("replyToUsername") ?: ""
                            )
                        } catch (_: Exception) {
                            null
                        }
                    }
                    CrossAccountDirectoryStore.syncServerCommentsSnapshot(appContext, cloudComments)
                    _localComments.value = CrossAccountDirectoryStore.getAllSharedComments(appContext)
                }
            cloudListeners.add(reg)
        } catch (e: Exception) {
            Log.e("VibeoCloudSync", "Error setting up cloud comments listener", e)
        }
    }

    private fun listenToCloudMessages() {
        if (!isCloudAuthenticated) return
        cloudMessagesJob?.cancel()
        cloudMessagesJob = viewModelScope.launch {
            messageRepository.observeParticipantMessages(limit = 50L).collect { cloudMessages ->
                CrossAccountDirectoryStore.syncServerMessagesSnapshot(appContext, cloudMessages)
                _localMessages.value = CrossAccountDirectoryStore.getMessagesForAccount(appContext, _localProfile.value.username)
            }
        }
    }

    private fun syncNotificationToCloud(targetUsername: String, notification: ActivityNotificationItem) {
        val cleanTarget = targetUsername.trim().removePrefix("@").lowercase()
        if (cleanTarget.isBlank() || notification.actorUsername.equals(cleanTarget, ignoreCase = true)) return
        CrossAccountDirectoryStore.appendCrossNotification(appContext, cleanTarget, notification)
        if (!isCloudAuthenticated) return
        val targetUid = _registeredAccounts.value
            .firstOrNull { it.username.equals(cleanTarget, ignoreCase = true) }
            ?.userId
            ?.takeIf { it.isNotBlank() && !it.startsWith("local_") && !it.startsWith("offline_") }
            ?: return
        viewModelScope.launch {
            notificationRepository.createNotification(
                targetUid = targetUid,
                targetUsername = cleanTarget,
                notification = notification
            )
        }
    }

    private fun listenToCloudNotifications() {
        if (!isCloudAuthenticated) return
        cloudNotificationsJob?.cancel()
        cloudNotificationsJob = viewModelScope.launch {
            notificationRepository.observeMyNotifications(limit = 40L).collect { notifs ->
                val myHandle = _localProfile.value.username.trim().removePrefix("@").lowercase()
                notifs.forEach { n ->
                    CrossAccountDirectoryStore.appendCrossNotification(appContext, myHandle, n)
                }
                val latestNotifs = CrossAccountDirectoryStore.getNotificationsForAccount(appContext, myHandle)
                if (latestNotifs.size > _notifications.value.size) {
                    _hasUnreadNotifications.value = true
                }
                _notifications.value = latestNotifs
            }
        }
    }

    private fun syncProfileVisitToCloud(visitor: UserProfile, targetUsername: String) {
        val cleanTarget = targetUsername.trim().removePrefix("@").lowercase()
        val cleanVisitor = visitor.username.trim().removePrefix("@").lowercase()
        if (cleanTarget.isBlank() || cleanVisitor.isBlank() || cleanTarget == cleanVisitor) return
        CrossAccountDirectoryStore.recordProfileVisit(appContext, visitor, cleanTarget)
        if (!isCloudAuthenticated) return
        val targetUid = _registeredAccounts.value
            .firstOrNull { it.username.equals(cleanTarget, ignoreCase = true) }
            ?.userId
            ?.takeIf { it.isNotBlank() && !it.startsWith("local_") && !it.startsWith("offline_") }
            ?: return
        viewModelScope.launch {
            userRepository.recordProfileVisit(visitor, cleanTarget, targetUid)
        }
    }

    private fun listenToCloudVisitors() {
        if (!isCloudAuthenticated) return
        val uid = Firebase.auth.currentUser?.uid ?: return
        try {
            val reg = appContext.vibeoFirestore().collection("shared_visitors")
                .whereEqualTo("targetUid", uid)
                .limit(40)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val myHandle = _localProfile.value.username.trim().removePrefix("@").lowercase()
                    snapshot.documents.forEach { doc ->
                        val target = (doc.getString("targetUsername") ?: "").trim().removePrefix("@").lowercase()
                        val vName = (doc.getString("visitorUsername") ?: "").trim().removePrefix("@").lowercase()
                        if (target == myHandle && vName.isNotBlank() && vName != myHandle) {
                            val visitorProfile = UserProfile(
                                id = "id_$vName",
                                userId = "local_$vName",
                                username = vName,
                                fullName = doc.getString("visitorFullName") ?: vName,
                                avatarUrl = com.example.ui.components.InstagramImageProcessor.normalizeCloudMediaUrl(
                                    appContext,
                                    doc.getString("visitorAvatar") ?: ""
                                ),
                                isVerified = doc.getBoolean("isVerified") ?: false
                            )
                            CrossAccountDirectoryStore.recordProfileVisit(appContext, visitorProfile, myHandle)
                        }
                    }
                    _profileVisitors.value = CrossAccountDirectoryStore.getProfileVisitors(appContext, myHandle)
                }
            cloudListeners.add(reg)
        } catch (e: Exception) {
            Log.e("VibeoCloudSync", "Error setting up cloud visitors listener", e)
        }
    }

    fun refreshCrossAccountData() {
        val currentHandle = _localProfile.value.username
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val allAccs = CrossAccountDirectoryStore.getAllAccounts(appContext)
            val msgs = CrossAccountDirectoryStore.getMessagesForAccount(appContext, currentHandle)
            val visitors = CrossAccountDirectoryStore.getProfileVisitors(appContext, currentHandle)
            val posts = CrossAccountDirectoryStore.getAllSharedPosts(appContext, currentHandle)
                .filterNot { safetyPrivacyCoordinator.isBlocked(it.userId, it.creatorUsername) }
            val stories = CrossAccountDirectoryStore.getAllSharedStories(appContext)
                .filterNot { safetyPrivacyCoordinator.isBlocked(it.userId, it.creatorUsername) }
            val latestNotifs = CrossAccountDirectoryStore.getNotificationsForAccount(appContext, currentHandle)
            val followersCount = CrossAccountDirectoryStore.getFollowersHandles(appContext, currentHandle).size.toLong()
            val followingCount = CrossAccountDirectoryStore.getFollowingHandles(appContext, currentHandle).size.toLong()

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                _registeredAccounts.value = allAccs
                _localMessages.value = msgs
                _profileVisitors.value = visitors
                _localPosts.value = posts
                _localStories.value = stories
                if (latestNotifs.size > _notifications.value.size) {
                    _hasUnreadNotifications.value = true
                }
                _notifications.value = latestNotifs
                if (_localProfile.value.followersCount != followersCount || _localProfile.value.followingCount != followingCount) {
                    _localProfile.value = _localProfile.value.copy(
                        followersCount = followersCount,
                        followingCount = followingCount
                    )
                }
            }
        }
    }

    // Song Audio Page & Use Audio Controls
    fun openAudioPage(audioTitle: String?) {
        _activeAudioPageTitle.value = audioTitle
    }

    fun useAudioInReel(audioTitle: String) {
        _preselectedStudioAudioTag.value = audioTitle
        _activeAudioPageTitle.value = null
        _activeStoryIndex.value = null
        _selectedTab.value = VibeoTab.CREATE
        showToast("Audio loaded into Create Studio 🎵")
    }

    fun useAudioInNote(audioTitle: String) {
        val updated = _localProfile.value.copy(noteMusic = audioTitle)
        _localProfile.value = updated
        saveLocalProfileToPrefs(updated)
        _activeAudioPageTitle.value = null
        _showNoteComposerModal.value = true
    }

    // Real Bidirectional Cross-ID Follow System
    fun isFollowingUser(targetUsername: String): Boolean {
        return CrossAccountDirectoryStore.isFollowingAccount(
            appContext,
            _localProfile.value.username,
            targetUsername
        )
    }

    fun toggleFollowUserAccount(targetUsername: String) {
        val myHandle = _localProfile.value.username
        val cleanTarget = targetUsername.trim().removePrefix("@").lowercase()
        if (cleanTarget.isBlank() || myHandle.equals(cleanTarget, ignoreCase = true)) return

        // Ensure searched target account is registered in the directory before toggling follow
        val existingTarget = _registeredAccounts.value.find { it.username.equals(cleanTarget, ignoreCase = true) }
        if (existingTarget == null) {
            CrossAccountDirectoryStore.upsertAccount(
                appContext,
                UserProfile(
                    id = "local_$cleanTarget",
                    userId = "local_$cleanTarget",
                    username = cleanTarget,
                    fullName = cleanTarget.replace("_", " ").replaceFirstChar { it.uppercase() },
                    bio = "✨ Vibeo Max Creator"
                )
            )
        }

        val nowFollowing = CrossAccountDirectoryStore.toggleFollowAccount(
            context = appContext,
            followerUsername = myHandle,
            targetUsername = cleanTarget
        )
        val myClean = myHandle.trim().removePrefix("@").lowercase()

        if (isCloudAuthenticated) {
            viewModelScope.launch {
                followRepository.setFollowEdge(
                    followerUsername = myClean,
                    targetUsername = cleanTarget,
                    active = nowFollowing
                )
            }
        }

        if (nowFollowing) {
            syncNotificationToCloud(
                targetUsername = cleanTarget,
                notification = ActivityNotificationItem(
                    id = "notif_${UUID.randomUUID().toString().take(10)}",
                    category = "Follows",
                    actorUsername = myHandle,
                    actorAvatar = _localProfile.value.avatarUrl,
                    actionText = "started following you",
                    timeAgo = "Just now",
                    isFollowingBack = CrossAccountDirectoryStore.isFollowingAccount(appContext, cleanTarget, myHandle)
                )
            )
        }
        refreshCrossAccountData()
        saveLocalProfileToPrefs(_localProfile.value)

        // Also update viewedPeerProfile if currently inspecting this peer
        val currentPeer = _viewedPeerProfile.value
        if (currentPeer != null && currentPeer.username.equals(targetUsername, ignoreCase = true)) {
            val refreshedPeer = _registeredAccounts.value.find { it.username.equals(targetUsername, ignoreCase = true) }
            if (refreshedPeer != null) {
                _viewedPeerProfile.value = refreshedPeer
            }
        }

        showToast(if (nowFollowing) "Following @$targetUsername" else "Unfollowed @$targetUsername")
    }

    fun getFollowersOrFollowingProfiles(type: String): List<UserProfile> {
        val myHandle = _localProfile.value.username
        val handles = if (type.contains("Follower", ignoreCase = true)) {
            CrossAccountDirectoryStore.getFollowersHandles(appContext, myHandle)
        } else {
            CrossAccountDirectoryStore.getFollowingHandles(appContext, myHandle)
        }
        val allAccs = _registeredAccounts.value
        return handles.map { handle ->
            allAccs.find { it.username.equals(handle, ignoreCase = true) }
                ?: UserProfile(
                    id = "local_$handle",
                    userId = "local_$handle",
                    username = handle,
                    fullName = handle.replace("_", " ").replaceFirstChar { it.uppercase() }
                )
        }
    }

    fun dismissFounderWelcomeDialog() {
        prefs.edit().putBoolean("has_seen_founder_welcome_v2", true).apply()
        _showFounderWelcomeDialog.value = false
    }

    private fun saveLocalProfileToPrefs(profile: UserProfile) {
        prefs.edit()
            .putString("username", profile.username)
            .putString("fullName", profile.fullName)
            .putString("avatarUrl", profile.avatarUrl)
            .putString("bio", profile.bio)
            .putString("category", profile.category)
            .putString("website", profile.website)
            .putBoolean("isVerified", profile.isVerified)
            .putString("verifiedUtrNumber", profile.verifiedUtrNumber)
            .putString("premiumTier", profile.premiumTier)
            .putString("noteText", profile.noteText)
            .putString("noteMusic", profile.noteMusic)
            .putLong("followersCount", profile.followersCount)
            .putLong("followingCount", profile.followingCount)
            .putString("closeFriendsIds", profile.closeFriendsIds)
            .putString("profileBannerPreset", profile.profileBannerPreset)
            .putString("profileAccentHex", profile.profileAccentHex)
            .putString("vibeAuraMood", profile.vibeAuraMood)
            .remove("appLockPin")
            .putBoolean("isPrivateAccount", profile.isPrivateAccount)
            .putBoolean("showActivityStatus", profile.showActivityStatus)
            .putBoolean("readReceiptsEnabled", profile.readReceiptsEnabled)
            .putBoolean("hideLikesAndViews", profile.hideLikesAndViews)
            .putString("allowStoryReplies", profile.allowStoryReplies)
            .putString("allowTagsFrom", profile.allowTagsFrom)
            .putBoolean("highQualityUploads", profile.highQualityUploads)
            .putBoolean("autoplayVideosWifiOnly", profile.autoplayVideosWifiOnly)
            .putString("creatorUpiId", profile.creatorUpiId)
            .putString("districtOrTehsil", profile.districtOrTehsil)
            .putInt("radiusKm", profile.radiusKm)
            .putInt("noteVoiceDurationSec", profile.noteVoiceDurationSec)
            .putString("pronouns", profile.pronouns)
            .apply()

        CrossAccountDirectoryStore.upsertAccount(appContext, profile)
        _registeredAccounts.value = CrossAccountDirectoryStore.getAllAccounts(appContext)
        syncProfileToCloudDirectory(profile)
    }

    // =========================================================================
    // VIBEO MAX ULTRA EXCLUSIVE CONTROLS
    // =========================================================================

    fun toggleGhostFocusMode() {
        val next = !_liquidGlassState.value.ghostFocusMode
        val updated = _liquidGlassState.value.copy(ghostFocusMode = next)
        _liquidGlassState.value = updated
        prefs.edit().putBoolean("ghostFocusMode", next).apply()
        showToast(
            if (next) "👻 Ghost Focus Mode ON • Metric Numbers Hidden & Close Friends Feed Active"
            else "✨ Standard Vibeo Max Feed Restored"
        )
    }

    fun openUpiTipSheet(creator: UserProfile?) {
        _tipTargetCreator.value = creator
    }

    fun openUpiTipForPost(post: PostItem) {
        val existing = _registeredAccounts.value.find {
            it.username.equals(post.creatorUsername, ignoreCase = true)
        }
        val target = existing ?: UserProfile(
            id = "id_${post.creatorUsername}",
            userId = post.userId,
            username = post.creatorUsername,
            fullName = post.creatorUsername.replace("_", " ").replaceFirstChar { it.uppercase() },
            avatarUrl = post.creatorAvatar,
            isVerified = post.isCreatorVerified,
            premiumTier = post.creatorPremiumTier,
            creatorUpiId = post.creatorUpiId.trim(),
            districtOrTehsil = post.districtOrTehsil
        )
        _tipTargetCreator.value = target
    }

    fun completeUpiTip(amountInr: Int, note: String, gatewayResponseRaw: String = "", upiRef: String = "") {
        val creator = _tipTargetCreator.value ?: return
        val gatewayOkLocally = com.example.data.model.isUpiActivityResultVerified(
            android.app.Activity.RESULT_OK,
            gatewayResponseRaw
        )
        viewModelScope.launch {
            if (!isCloudAuthenticated) {
                showToast("Sign in with Google required to record verified creator tips.")
                return@launch
            }
            val result = paymentRepository.submitUpiPaymentForVerification(
                amountInr = amountInr,
                purpose = "CREATOR_TIP",
                upiRef = upiRef,
                gatewayResponseRaw = gatewayResponseRaw,
                payerUsername = _localProfile.value.username,
                recipientUid = creator.userId,
                recipientUsername = creator.username,
                payeeUpiId = creator.creatorUpiId,
                gatewayConfirmedLocally = gatewayOkLocally
            )
            result.onSuccess { outcome ->
                if (outcome.isServerVerified) {
                    syncNotificationToCloud(
                        targetUsername = creator.username,
                        notification = ActivityNotificationItem(
                            id = "notif_${UUID.randomUUID().toString().take(10)}",
                            category = "Gifts",
                            actorUsername = _localProfile.value.username,
                            actorAvatar = _localProfile.value.avatarUrl,
                            actionText = "sent verified ₹$amountInr Direct UPI Tip: \"${note.take(36)}\"",
                            timeAgo = "Just now"
                        )
                    )
                    showToast("✅ Verified ₹$amountInr UPI Tip sent to @${creator.username}!")
                } else {
                    showToast("🧾 ₹$amountInr UPI Tip recorded (${outcome.transaction.status}). Verification backend required to confirm.")
                }
            }.onFailure { err ->
                showToast("Tip recording failed: ${err.localizedMessage ?: "Try again"}")
            }
        }
        _tipTargetCreator.value = null
    }

    fun hasConfiguredSecretSpacePin(): Boolean =
        com.example.ui.auth.LocalSessionManager.hasAppLockPin(appContext)

    fun configureSecretSpacePin(newPin: String): Boolean {
        val clean = newPin.trim()
        if (!PinSecurityHelper.isValidPinFormat(clean) || clean == "0000") {
            showToast("Choose a stronger 4–8 digit PIN (cannot be 0000).")
            return false
        }
        val ok = com.example.ui.auth.LocalSessionManager.setAppLockPin(appContext, clean)
        if (ok) {
            _isSecretSpaceUnlocked.value = true
            _showSecretSpacePinDialog.value = false
            _showDmsScreen.value = true
            showToast("🔐 Secret Space PIN saved & unlocked!")
        }
        return ok
    }

    fun openSecretSpaceGesture() {
        if (_isSecretSpaceUnlocked.value) {
            _showDmsScreen.value = true
            showToast("🕵️ Secret Space Active")
            return
        }
        _showSecretSpacePinDialog.value = true
    }

    fun unlockSecretSpaceWithPin(enteredPin: String): Boolean {
        val cleanPin = enteredPin.trim()
        if (cleanPin.isEmpty() || cleanPin == "0000") {
            showToast("❌ Invalid or weak Secret Space PIN")
            return false
        }
        if (!com.example.ui.auth.LocalSessionManager.hasAppLockPin(appContext)) {
            return configureSecretSpacePin(cleanPin)
        }
        val accountKey = _localProfile.value.username
        if (PinSecurityHelper.isLockedOut(accountKey)) {
            val sec = PinSecurityHelper.remainingLockoutSeconds(accountKey)
            showToast("🔒 Locked for ${sec}s due to repeated incorrect PIN attempts")
            return false
        }
        val verified = com.example.ui.auth.LocalSessionManager.verifyAppLockPin(appContext, cleanPin, accountKey)
        return if (verified) {
            _isSecretSpaceUnlocked.value = true
            _showSecretSpacePinDialog.value = false
            _showDmsScreen.value = true
            showToast("🕵️ Disappearing Secret Space Unlocked!")
            true
        } else {
            val sec = PinSecurityHelper.remainingLockoutSeconds(accountKey)
            showToast(if (sec > 0) "🔒 Too many attempts. Locked for ${sec}s" else "❌ Incorrect Secret Space PIN")
            false
        }
    }

    fun dismissSecretSpacePinDialog() {
        _showSecretSpacePinDialog.value = false
    }

    fun lockSecretSpace() {
        _isSecretSpaceUnlocked.value = false
        showToast("🔒 Secret Space Hidden & Locked")
    }

    fun updateNearbyDistrict(district: String) {
        _selectedNearbyDistrict.value = district
        val updated = _localProfile.value.copy(districtOrTehsil = district)
        _localProfile.value = updated
        saveLocalProfileToPrefs(updated)
        showToast("📍 Nearby Vibe set to $district (25 km circle)")
    }

    fun triggerScreenshotProtectionAlert(
        threadId: String,
        peerUsername: String,
        peerFullName: String,
        peerAvatar: String
    ) {
        sendChatMessage(
            threadId = threadId,
            peerUsername = peerUsername,
            peerFullName = peerFullName,
            peerAvatar = peerAvatar,
            text = "⚠️ Alert: @${_localProfile.value.username} attempted a Screenshot / Screen Recording in protected mode!",
            inboxCategoryOverride = if (_isSecretSpaceUnlocked.value) "SECRET" else "PRIMARY"
        )
        showToast("🛡️ Screenshot Guard Alert posted in chat!")
    }

    /**
     * AI Anti-Toxicity & Anti-Bot Comment Shield:
     * Returns null if comment is safe, or a descriptive block reason if toxic/bot/spam.
     */
    fun validateCommentSafety(rawText: String): String? {
        if (!_hiddenWordsShield.value) return null
        val lower = rawText.trim().lowercase()
        if (lower.isEmpty()) return null
        val spamPatterns = listOf(
            "http://", "https://", "www.", ".xyz", "telegram.me", "t.me/",
            "free followers", "whatsapp me", "earn money fast", "crypto giveaway", "dm for paid"
        )
        if (spamPatterns.any { lower.contains(it) }) {
            return "🛡️ Vibeo Bot Shield: Spam links & promotional bot patterns are blocked."
        }
        // Client-side UX helper only — NOT a security or server-enforced moderation control.
        // Determined clients can bypass local keyword checks; authoritative moderation must run server-side.
        val toxicKeywords = listOf(
            "idiot", "stupid", "trash", "loser", "hate you", "kill", "die", "ugly", "fake creator", "bakwas"
        )
        if (toxicKeywords.any { lower.contains(it) }) {
            return "🛡️ Vibeo Anti-Toxicity Shield: Please keep comments respectful and positive."
        }
        return null
    }

    fun selectTab(tab: VibeoTab) {
        if (_selectedTab.value != tab) {
            // Stop any active Reels or Note audio when switching tabs so sound never leaks
            com.example.ui.components.RealMusicSynthesizer.stop()
        }
        if (_selectedTab.value == VibeoTab.HOME && tab == VibeoTab.HOME) {
            _homeScrollToTopTrigger.value += 1
        }
        _showDmsScreen.value = false
        _showInstagramSettingsScreen.value = false
        _selectedTab.value = tab
        refreshCrossAccountData()
    }

    fun setHomeFeedFilter(filter: HomeFeedFilter) {
        _homeFeedFilter.value = filter
        showToast("Switched to ${filter.label}")
    }

    fun showToast(message: String) {
        toastDismissJob?.cancel()
        _snackbarMessage.value = message
        toastDismissJob = viewModelScope.launch {
            delay(2800L)
            if (_snackbarMessage.value == message) {
                _snackbarMessage.value = null
            }
        }
    }

    fun clearToast() {
        toastDismissJob?.cancel()
        _snackbarMessage.value = null
    }

    // Vibeo Premium 2-Tier (₹200 Standard vs ₹400 Premium Max) Direct UPI Payment System
    fun openUpiVerificationSheet(open: Boolean) {
        _showUpiVerificationSheet.value = open
    }

    fun verifyBadgeWithUpiUtr(
        rawTxRef: String = "",
        selectedPlan: String = "PREMIUM_MAX",
        gatewayResponseRaw: String = "",
        couponCode: String = ""
    ): Boolean {
        val normalizedPlan = if (selectedPlan == "STANDARD") "STANDARD" else "PREMIUM_MAX"
        val resolvedTxId = rawTxRef.trim()
        val amountInr = if (normalizedPlan == "STANDARD") 200 else 400
        val purpose = if (normalizedPlan == "STANDARD") "BADGE_STANDARD" else "BADGE_PREMIUM_MAX"

        viewModelScope.launch {
            if (!isCloudAuthenticated) {
                showToast("Sign in with Google required to verify payments.")
                return@launch
            }
            val res = paymentRepository.submitUpiPaymentForVerification(
                amountInr = amountInr,
                purpose = purpose,
                upiRef = resolvedTxId,
                gatewayResponseRaw = gatewayResponseRaw,
                payerUsername = _localProfile.value.username,
                recipientUsername = "vibeo_platform",
                payeeUpiId = BuildConfig.PLATFORM_MERCHANT_UPI_ID,
                couponCode = couponCode.trim(),
                gatewayConfirmedLocally = gatewayResponseRaw.isNotBlank()
            )
            res.onSuccess { outcome ->
                if (outcome.isServerVerified) {
                    // Entitlements (isVerified / premiumTier) are strictly written by the backend
                    // onto users/{uid} and mirrored into _localProfile via Firestore snapshot.
                    showToast("✅ Payment verified by server. Your badge will reflect once synced.")
                } else if (!com.example.data.repository.PaymentRepository.isPaymentBackendConfigured()) {
                    showToast("Payment recorded. Premium will activate after manual verification.")
                } else {
                    showToast("🧾 Transaction recorded (${outcome.transaction.status}). Badges remain inactive until verified by backend.")
                }
            }.onFailure { err ->
                showToast("Payment verification failed: ${err.localizedMessage ?: "Try again"}")
            }
        }
        _showUpiVerificationSheet.value = false
        if (!isCloudAuthenticated) {
            showToast("🧾 Sign in with Google required for backend payment verification.")
        }
        // Client MUST NEVER report unverified UPI responses as verified or activate badges directly.
        return false
    }

    private fun requireColorSubscription(featureName: String): Boolean {
        if (_localProfile.value.isPremiumMax) return true
        showToast("🔒 $featureName requires ₹400 Vibeo Premium Max Subscription!")
        _showProfileCustomizerSheet.value = false
        _showUpiVerificationSheet.value = true
        return false
    }

    private fun enforceDefaultColorsIfUnsubscribed(profile: UserProfile): UserProfile {
        if (profile.isPremiumMax) return profile
        val currentGlass = _liquidGlassState.value
        if (currentGlass.themePreset != ThemePreset.OBSIDIAN_GREY ||
            currentGlass.accentPreset != AccentColorPreset.INSTAGRAM_BLUE ||
            currentGlass.oledBlackMode ||
            currentGlass.diwaliFestiveMode
        ) {
            val resetGlass = currentGlass.copy(
                themePreset = ThemePreset.OBSIDIAN_GREY,
                accentPreset = AccentColorPreset.INSTAGRAM_BLUE,
                oledBlackMode = false,
                diwaliFestiveMode = false
            )
            _liquidGlassState.value = resetGlass
            persistLiquidGlass(resetGlass)
        }
        return profile.copy(
            oledBlackMode = false,
            themePresetName = ThemePreset.OBSIDIAN_GREY.id,
            accentPresetName = AccentColorPreset.INSTAGRAM_BLUE.id,
            profileBannerPreset = "MIDNIGHT_SAPPHIRE",
            profileAccentHex = "INSTAGRAM_BLUE",
            vibeAuraMood = "CREATOR_GRIND"
        )
    }

    fun openProfileCustomizerSheet(open: Boolean) {
        if (open && !requireColorSubscription("Profile Color & Aura Studio")) {
            return
        }
        _showProfileCustomizerSheet.value = open
    }

    fun updateProfileUiCustomization(
        bannerPreset: ProfileBannerPreset,
        accentPreset: AccentColorPreset,
        vibeMood: VibeAuraMood,
        appLockPin: String = ""
    ) {
        if (!requireColorSubscription("Profile Banner, Ring Color & Aura")) {
            return
        }
        if (appLockPin.isNotBlank()) {
            com.example.ui.auth.LocalSessionManager.setAppLockPin(appContext, appLockPin)
        }
        val updated = _localProfile.value.copy(
            profileBannerPreset = bannerPreset.id,
            profileAccentHex = accentPreset.id,
            vibeAuraMood = vibeMood.id,
            appLockPin = ""
        )
        _localProfile.value = updated
        saveLocalProfileToPrefs(updated)
        propagateAuthorProfileToContent(oldUsername = updated.username, updatedProfile = updated)
        val glassUpdated = _liquidGlassState.value.copy(accentPreset = accentPreset)
        _liquidGlassState.value = glassUpdated
        persistLiquidGlass(glassUpdated)
        showToast("Profile Banner, Ring Color & ${vibeMood.label} Aura saved ✨")
    }

    private fun propagateAuthorProfileToContent(oldUsername: String, updatedProfile: UserProfile) {
        val cleanOld = oldUsername.trim().removePrefix("@")
        val cleanNew = updatedProfile.username.trim().removePrefix("@")
        if (cleanOld.isBlank() && cleanNew.isBlank()) return
        val updatedPosts = _localPosts.value.map { post ->
            if ((cleanOld.isNotBlank() && post.creatorUsername.equals(cleanOld, ignoreCase = true)) ||
                (cleanNew.isNotBlank() && post.creatorUsername.equals(cleanNew, ignoreCase = true))
            ) {
                val mod = post.copy(
                    creatorUsername = updatedProfile.username,
                    creatorAvatar = updatedProfile.avatarUrl,
                    isCreatorVerified = updatedProfile.isVerified,
                    creatorPremiumTier = updatedProfile.premiumTier,
                    creatorBannerPreset = updatedProfile.profileBannerPreset,
                    creatorUpiId = updatedProfile.creatorUpiId
                )
                CrossAccountDirectoryStore.saveSharedPost(appContext, mod)
                mod
            } else {
                post
            }
        }
        _localPosts.value = updatedPosts

        val updatedStories = _localStories.value.map { story ->
            if ((cleanOld.isNotBlank() && story.creatorUsername.equals(cleanOld, ignoreCase = true)) ||
                (cleanNew.isNotBlank() && story.creatorUsername.equals(cleanNew, ignoreCase = true))
            ) {
                val modStory = story.copy(
                    creatorUsername = updatedProfile.username,
                    creatorAvatar = updatedProfile.avatarUrl,
                    isCreatorVerified = updatedProfile.isVerified,
                    creatorPremiumTier = updatedProfile.premiumTier,
                    creatorBannerPreset = updatedProfile.profileBannerPreset
                )
                CrossAccountDirectoryStore.saveSharedStory(appContext, modStory)
                modStory
            } else {
                story
            }
        }
        _localStories.value = updatedStories
    }

    fun openWhoViewedProfileSheet(open: Boolean) {
        if (open) {
            _profileVisitors.value = CrossAccountDirectoryStore.getProfileVisitors(appContext, _localProfile.value.username)
        }
        _showWhoViewedProfileSheet.value = open
    }

    fun openPeerProfileSheet(peer: UserProfile?) {
        if (peer != null) {
            val existing = _registeredAccounts.value.find { it.username.equals(peer.username, ignoreCase = true) }
            if (existing == null) {
                CrossAccountDirectoryStore.upsertAccount(appContext, peer)
                _registeredAccounts.value = CrossAccountDirectoryStore.getAllAccounts(appContext)
            }
            syncProfileVisitToCloud(_localProfile.value, peer.username)
        }
        _viewedPeerProfile.value = peer
    }

    fun openPeerProfileByUsername(rawUsername: String) {
        val clean = rawUsername.trim().removePrefix("@").lowercase().ifBlank { return }
        if (clean.equals(_localProfile.value.username, ignoreCase = true)) {
            selectTab(VibeoTab.PROFILE)
            return
        }
        val existing = _registeredAccounts.value.find { it.username.equals(clean, ignoreCase = true) }
        if (existing != null) {
            openPeerProfileSheet(existing)
            return
        }
        if (!isCloudAuthenticated) {
            showToast("Sign in with Google to search cloud profiles (@$clean)")
            return
        }
        viewModelScope.launch {
            userRepository.getProfileByUsername(clean)
                .onSuccess { cloudUser ->
                    if (cloudUser != null) {
                        CrossAccountDirectoryStore.upsertAccount(appContext, cloudUser)
                        _registeredAccounts.value = CrossAccountDirectoryStore.getAllAccounts(appContext)
                        openPeerProfileSheet(cloudUser)
                    } else {
                        showToast("Account @$clean not found")
                    }
                }
                .onFailure {
                    showToast("Account @$clean not found")
                }
        }
    }

    // Instagram Settings & Theme Customization Controls (Color Palettes Gated to ₹400 Premium Max)
    fun openInstagramSettings(open: Boolean) {
        if (open) refreshCrossAccountData()
        _showInstagramSettingsScreen.value = open
    }

    fun updatePerformanceMode(mode: UiPerformanceMode) {
        val updated = when (mode) {
            UiPerformanceMode.LITE -> _liquidGlassState.value.copy(
                performanceMode = UiPerformanceMode.LITE,
                animScale = 0.0f,
                blurRadiusDp = 0.0f
            )
            UiPerformanceMode.BALANCED -> _liquidGlassState.value.copy(
                performanceMode = UiPerformanceMode.BALANCED,
                animScale = 0.85f,
                blurRadiusDp = 0.0f
            )
            UiPerformanceMode.MAX -> _liquidGlassState.value.copy(
                performanceMode = UiPerformanceMode.MAX,
                animScale = 1.25f,
                blurRadiusDp = 20.0f
            )
        }
        _liquidGlassState.value = updated
        persistLiquidGlass(updated)
        val toastText = when (mode) {
            UiPerformanceMode.LITE -> "⚡ Lite Mode Active • No animations/effects for ultra-smooth low-device FPS"
            UiPerformanceMode.BALANCED -> "📱 Balanced Mode Active • Clean normal Instagram UI (No Liquid Glass)"
            UiPerformanceMode.MAX -> "✨ Max Mode Active • Flagship iOS 18 Liquid Glass & Smooth Animations"
        }
        showToast(toastText)
    }

    fun toggleDiwaliFestiveMode() {
        setDiwaliFestiveMode(enabled = !_liquidGlassState.value.diwaliFestiveMode, broadcastOta = true)
    }

    fun setDiwaliFestiveMode(enabled: Boolean, broadcastOta: Boolean = true) {
        if (enabled && !requireColorSubscription("Custom Festive Themes")) {
            return
        }
        val nextTheme = if (enabled) ThemePreset.DIWALI_UTSAV else ThemePreset.OBSIDIAN_GREY
        val nextAccent = if (enabled) AccentColorPreset.DIWALI_GOLD else AccentColorPreset.INSTAGRAM_BLUE
        val nextBanner = if (enabled) {
            "🪔 Shubh Diwali Utsav • Live Cloud OTA Active ✨"
        } else {
            "⚡ Normal Vibeo Max Theme • Live Cloud OTA Active"
        }
        val updated = _liquidGlassState.value.copy(
            diwaliFestiveMode = enabled,
            themePreset = nextTheme,
            accentPreset = nextAccent,
            oledBlackMode = false,
            otaBannerText = nextBanner
        )
        _liquidGlassState.value = updated
        persistLiquidGlass(updated)
        if (broadcastOta) {
            broadcastGlobalOtaThemeConfig(updated)
        }
        showToast(
            if (enabled) "🪔 Shubh Diwali Utsav Theme Applied & Synced Live to All Users!"
            else "⚡ Switched to Normal Theme & Synced Live to All Users!"
        )
    }

    fun broadcastGlobalOtaThemeConfig(
        state: LiquidGlassState = _liquidGlassState.value,
        showUserToast: Boolean = false,
        customReleaseTitle: String = "",
        customHighlightsCsv: String = "",
        customCouponsCsv: String = "",
        targetVersionCode: Int = BuildConfig.VERSION_CODE,
        customUpdateUrl: String = ""
    ) {
        val resolvedTitle = customReleaseTitle.trim().ifBlank {
            if (state.diwaliFestiveMode) "🪔 Shubh Diwali Utsav OTA v${BuildConfig.VERSION_NAME}"
            else "Balanced Floating Dock, Instagram Themes & Live Cloud Sync"
        }
        val resolvedCoupons = customCouponsCsv.trim().ifBlank {
            _liveOtaConfig.value.activeCouponsCsv.ifBlank { "DIWALI100,VIBEO50,ANUJVIP,BOOST25" }
        }
        val resolvedHighlights = customHighlightsCsv.split("|", "\n")
            .map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { _liveOtaConfig.value.releaseHighlights }
        val resolvedVersionCode = targetVersionCode.coerceAtLeast(BuildConfig.VERSION_CODE)
        val resolvedVersionTag = "v${BuildConfig.VERSION_NAME}-OTA"
        val resolvedUrl = customUpdateUrl.trim().ifBlank { _liveOtaConfig.value.updateUrl }

        if (showUserToast) {
            showToast("🚀 Live Cloud OTA v${BuildConfig.VERSION_NAME} Pushed! Themes, Coupons & Updates Synced to All Versions!")
        }
        healAndSyncCloudVideoPostsForPreviousVersions()
        if (!isCloudAuthenticated) {
            if (showUserToast) {
                showToast("Offline preview active — Google Sign-In required to publish OTA updates")
            }
            return
        }
        viewModelScope.launch {
            try {
                val db = appContext.vibeoFirestore()
                val isDiwali = state.diwaliFestiveMode
                val nowMs = System.currentTimeMillis()
                val otaDocMap = mapOf(
                    "username" to "__vibeo_global_ota_config__",
                    "fullName" to if (isDiwali) "🪔 Shubh Diwali Utsav OTA v${BuildConfig.VERSION_NAME}" else "Vibeo Max Live OTA v${BuildConfig.VERSION_NAME}",
                    "bio" to state.otaBannerText,
                    "otaVersion" to resolvedVersionTag,
                    "latestVersionCode" to resolvedVersionCode,
                    "releaseTitle" to resolvedTitle,
                    "releaseHighlights" to resolvedHighlights,
                    "updateUrl" to resolvedUrl,
                    "activeCoupons" to resolvedCoupons,
                    "minimalStudioUiEnabled" to true,
                    "homeFeedFiltersEnabled" to true,
                    "upiDealsEnabled" to true,
                    "diwaliFestiveMode" to isDiwali,
                    "themePreset" to state.themePreset.id,
                    "accentPreset" to state.accentPreset.id,
                    "otaBannerText" to state.otaBannerText,
                    "profileBannerPreset" to if (isDiwali) "ROYAL_GOLD" else "MIDNIGHT_SAPPHIRE",
                    "profileAccentHex" to state.accentPreset.id,
                    "updatedBy" to _localProfile.value.username,
                    "updatedAtMs" to nowMs,
                    "serverEpoch" to com.example.ui.auth.CURRENT_SERVER_EPOCH
                )
                db.collection("app_config")
                    .document("ota_release")
                    .set(otaDocMap)
                    .await()

                if (showUserToast) {
                    showToast("🚀 Live Cloud OTA v${BuildConfig.VERSION_NAME} Pushed!")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (showUserToast) {
                    showToast("OTA broadcast requires admin privileges (${e.localizedMessage ?: "Permission denied"})")
                }
            }
        }
    }

    fun checkForLiveOtaUpdates(manualTrigger: Boolean = true) {
        if (!isCloudAuthenticated) {
            if (manualTrigger) showToast("⚠️ Offline preview mode • Using cached OTA config")
            return
        }
        viewModelScope.launch {
            try {
                val snapshot = appContext.vibeoFirestore().collection("app_config")
                    .document("ota_release")
                    .get()
                    .await()
                if (snapshot.exists()) {
                    applyOtaSnapshotData(snapshot.data.orEmpty())
                    if (manualTrigger) {
                        val cfg = _liveOtaConfig.value
                        if (cfg.isRemoteUpdateAvailable) {
                            showToast("🆕 Update ${cfg.otaVersion} Available! Tap to view highlights & download.")
                        } else {
                            showToast("✅ Live Cloud OTA Synced (${cfg.otaVersion}) • Up to Date!")
                        }
                    }
                } else if (manualTrigger) {
                    showToast("✅ Connected to Vibeo Cloud (v${BuildConfig.VERSION_NAME})")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (manualTrigger) showToast("⚠️ Cloud sync offline • Using cached OTA config")
            }
        }
    }

    private fun applyOtaSnapshotData(data: Map<String, Any?>) {
        if (data.isEmpty()) return
        val otaVersion = (data["otaVersion"] as? String) ?: ""
        if (!LiveOtaConfig.isCompatibleOtaPayload(otaVersion)) return
        val parsed = LiveOtaConfig.fromMap(data)
        _liveOtaConfig.value = parsed
        prefs.edit()
            .putString("ota_cached_version", parsed.otaVersion)
            .putInt("ota_cached_version_code", parsed.latestVersionCode)
            .putString("ota_cached_release_title", parsed.releaseTitle)
            .putString("ota_cached_highlights", parsed.releaseHighlights.joinToString("||"))
            .putString("ota_cached_coupons", parsed.activeCouponsCsv)
            .putString("ota_cached_update_url", parsed.updateUrl)
            .putLong("ota_cached_updated_at", parsed.updatedAtMs)
            .apply()

        val current = _liquidGlassState.value
        val remoteBanner = parsed.otaBannerText
        if (current.otaBannerText != remoteBanner) {
            val updated = current.copy(otaBannerText = remoteBanner)
            _liquidGlassState.value = updated
            persistLiquidGlass(updated)
        }
    }

    private fun healAndSyncCloudVideoPostsForPreviousVersions() {
        viewModelScope.launch {
            try {
                // Purge any synthetic OTA spam posts/stories if present so the feed remains 100% genuine user content
                val fakeOtaPostId = "ota_live_festive_reel"
                val fakeOtaStoryId = "ota_live_festive_story"
                CrossAccountDirectoryStore.deleteSharedPost(appContext, fakeOtaPostId)
                CrossAccountDirectoryStore.deleteSharedStory(appContext, fakeOtaStoryId)
                _localPosts.value = _localPosts.value.filterNot { it.id == fakeOtaPostId }
                _localStories.value = _localStories.value.filterNot { it.id == fakeOtaStoryId }
                if (isCloudAuthenticated) {
                    runCatching {
                        postRepository.deletePost(fakeOtaPostId)
                        storyRepository.deleteStory(fakeOtaStoryId)
                    }
                }

                // Re-sync only THIS active user's own local video/reel posts
                val myHandle = _localProfile.value.username.trim().removePrefix("@")
                _localPosts.value.filter {
                    it.id != fakeOtaPostId &&
                        it.creatorUsername.equals(myHandle, ignoreCase = true) && (
                            it.mediaType.equals("REEL", ignoreCase = true) ||
                                it.mediaType.equals("VIDEO", ignoreCase = true) ||
                                com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(it.mediaUrls)
                            )
                }.forEach { videoPost ->
                    syncPostToCloud(videoPost)
                }
                _localStories.value.filter {
                    it.id != fakeOtaStoryId &&
                        it.creatorUsername.equals(myHandle, ignoreCase = true) &&
                        com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(it.mediaUrl)
                }.forEach { videoStory ->
                    syncStoryToCloud(videoStory)
                }
            } catch (e: Exception) {
                Log.e("VibeoCloudSync", "Failed healing cloud video posts for previous versions", e)
            }
        }
    }

    private fun listenToGlobalOtaConfig() {
        if (!isCloudAuthenticated) return
        viewModelScope.launch {
            userRepository.observeGlobalOtaConfig().collect { cfg ->
                if (cfg != null) {
                    _liveOtaConfig.value = cfg
                }
            }
        }
    }

    fun updateThemePreset(preset: ThemePreset) {
        if (preset != ThemePreset.OBSIDIAN_GREY && !requireColorSubscription("App Color Themes")) {
            return
        }
        val isOled = preset == ThemePreset.PURE_AMOLED
        val updated = _liquidGlassState.value.copy(
            diwaliFestiveMode = false,
            themePreset = preset,
            oledBlackMode = isOled,
            accentPreset = if (_localProfile.value.isPremiumMax) {
                AccentColorPreset.entries.find { it.primaryColor == preset.previewAccent }
                    ?: _liquidGlassState.value.accentPreset
            } else {
                AccentColorPreset.INSTAGRAM_BLUE
            }
        )
        _liquidGlassState.value = updated
        persistLiquidGlass(updated)
        showToast("Theme Palette set to ${preset.title}")
    }

    fun updateAccentPreset(accent: AccentColorPreset) {
        if (accent != AccentColorPreset.INSTAGRAM_BLUE && !requireColorSubscription("Custom Accent Colors")) {
            return
        }
        val updated = _liquidGlassState.value.copy(
            diwaliFestiveMode = false,
            accentPreset = accent
        )
        _liquidGlassState.value = updated
        persistLiquidGlass(updated)
        showToast("Accent color set to ${accent.title}")
    }

    fun updateInstagramSetting(
        isPrivateAccount: Boolean = _localProfile.value.isPrivateAccount,
        showActivityStatus: Boolean = _localProfile.value.showActivityStatus,
        readReceiptsEnabled: Boolean = _localProfile.value.readReceiptsEnabled,
        hideLikesAndViews: Boolean = _localProfile.value.hideLikesAndViews,
        allowStoryReplies: String = _localProfile.value.allowStoryReplies,
        allowTagsFrom: String = _localProfile.value.allowTagsFrom,
        highQualityUploads: Boolean = _localProfile.value.highQualityUploads,
        autoplayVideosWifiOnly: Boolean = _localProfile.value.autoplayVideosWifiOnly
    ) {
        val updated = _localProfile.value.copy(
            isPrivateAccount = isPrivateAccount,
            showActivityStatus = showActivityStatus,
            readReceiptsEnabled = readReceiptsEnabled,
            hideLikesAndViews = hideLikesAndViews,
            allowStoryReplies = allowStoryReplies,
            allowTagsFrom = allowTagsFrom,
            highQualityUploads = highQualityUploads,
            autoplayVideosWifiOnly = autoplayVideosWifiOnly
        )
        _localProfile.value = updated
        saveLocalProfileToPrefs(updated)
    }

    fun updateCreatorSubscriptionsEnabled(enabled: Boolean) {
        _creatorSubscriptionsEnabled.value = enabled
        prefs.edit().putBoolean("creatorSubscriptionsEnabled", enabled).apply()
    }

    fun updatePrioritizeFavoritesInFeed(enabled: Boolean) {
        _prioritizeFavoritesInFeed.value = enabled
        prefs.edit().putBoolean("prioritizeFavoritesInFeed", enabled).apply()
    }

    fun updateDailyLimitOption(option: String) {
        _dailyLimitOption.value = option
        prefs.edit().putString("dailyLimitOption", option).apply()
    }

    fun updateHiddenWordsShield(enabled: Boolean) {
        _hiddenWordsShield.value = enabled
        prefs.edit().putBoolean("hiddenWordsShield", enabled).apply()
    }

    fun updateSensitiveContentLevel(level: String) {
        _sensitiveContentLevel.value = level
        prefs.edit().putString("sensitiveContentLevel", level).apply()
    }

    fun openSavedCollectionsInProfile() {
        _requestedProfileSubTab.value = 2
        _selectedTab.value = VibeoTab.PROFILE
    }

    fun consumeRequestedProfileSubTab() {
        _requestedProfileSubTab.value = null
    }

    // Liquid Glass & Saver Engine Controls
    fun openLiquidGlassSheet(open: Boolean) {
        _showLiquidGlassSheet.value = open
    }

    fun updateAnimScale(scale: Float) {
        val targetMode = when {
            scale <= 0.05f -> UiPerformanceMode.LITE
            _liquidGlassState.value.performanceMode == UiPerformanceMode.LITE -> UiPerformanceMode.BALANCED
            else -> _liquidGlassState.value.performanceMode
        }
        val current = _liquidGlassState.value.copy(animScale = scale, performanceMode = targetMode)
        _liquidGlassState.value = current
        persistLiquidGlass(current)
    }

    fun updateBlurRadius(blurDp: Float) {
        val targetMode = if (blurDp > 2f) UiPerformanceMode.MAX else _liquidGlassState.value.performanceMode
        val current = _liquidGlassState.value.copy(blurRadiusDp = blurDp, performanceMode = targetMode)
        _liquidGlassState.value = current
        persistLiquidGlass(current)
    }

    fun toggleOledBlackMode(enabled: Boolean) {
        if (enabled && !requireColorSubscription("Pure AMOLED Black Theme")) {
            return
        }
        val targetPreset = if (enabled) ThemePreset.PURE_AMOLED else ThemePreset.OBSIDIAN_GREY
        val current = _liquidGlassState.value.copy(oledBlackMode = enabled, themePreset = targetPreset)
        _liquidGlassState.value = current
        persistLiquidGlass(current)
        showToast(if (enabled) "Pure AMOLED Black (#000000) Active" else "Midnight Sapphire Dark Restored")
    }

    fun toggleDataSaverMode(enabled: Boolean) {
        val current = _liquidGlassState.value.copy(dataSaverMode = enabled)
        _liquidGlassState.value = current
        persistLiquidGlass(current)
        showToast(if (enabled) "Smart Data Saver On • WebP & 480p Active" else "Full 1080p 60FPS Mode Active")
    }

    private fun persistLiquidGlass(state: LiquidGlassState) {
        prefs.edit()
            .putString("performanceMode", state.performanceMode.id)
            .putString("performanceMode_v65", state.performanceMode.id)
            .putFloat("animScale", state.animScale)
            .putFloat("blurRadiusDp", state.blurRadiusDp)
            .putFloat("blurRadius_v65", state.blurRadiusDp)
            .putBoolean("oledBlackMode", state.oledBlackMode)
            .putBoolean("dataSaverMode", state.dataSaverMode)
            .putFloat("dataSavedMb", state.dataSavedMb.toFloat())
            .putBoolean("diwaliFestiveMode", state.diwaliFestiveMode)
            .putBoolean("diwaliFestiveMode_v65", state.diwaliFestiveMode)
            .putString("otaBannerText", state.otaBannerText)
            .putString("otaBannerText_v65", state.otaBannerText)
            .putString("themePreset", state.themePreset.id)
            .putString("themePreset_v65", state.themePreset.id)
            .putString("accentPreset", state.accentPreset.id)
            .putString("accentPreset_v65", state.accentPreset.id)
            .apply()

        if (isCloudAuthenticated) {
            viewModelScope.launch {
                repository.updateLiquidGlassSettings(
                    animScale = state.animScale.toDouble(),
                    blurRadius = state.blurRadiusDp.toDouble(),
                    oledBlackMode = state.oledBlackMode,
                    dataSaverMode = state.dataSaverMode,
                    dataSavedMb = state.dataSavedMb
                )
            }
        }
    }

    // Notifications Drawer
    fun openNotificationsSheet(open: Boolean) {
        _showNotificationsSheet.value = open
        if (open) _hasUnreadNotifications.value = false
    }

    fun toggleNotificationFollowBack(notifId: String) {
        _notifications.value = _notifications.value.map {
            if (it.id == notifId) it.copy(isFollowingBack = !it.isFollowingBack) else it
        }
    }

    // Stories Engine
    fun openStoryAt(index: Int?) {
        _activeStoryIndex.value = index
        if (index != null) {
            val item = stories.value.getOrNull(index)
            if (item != null) {
                val updated = item.copy(isSeen = true)
                CrossAccountDirectoryStore.saveSharedStory(appContext, updated)
                _localStories.value = _localStories.value.map {
                    if (it.id == item.id) updated else it
                }
                if (isCloudAuthenticated) {
                    viewModelScope.launch { repository.markStorySeen(item) }
                }
            }
        }
    }

    fun toggleStoryLike(story: StoryItem) {
        val updated = story.copy(isLiked = !story.isLiked)
        CrossAccountDirectoryStore.saveSharedStory(appContext, updated)
        _localStories.value = _localStories.value.map {
            if (it.id == story.id) updated else it
        }
        syncStoryToCloud(updated)
        if (isCloudAuthenticated) {
            viewModelScope.launch { repository.toggleStoryLike(story) }
        }
    }

    fun voteOnStoryPoll(story: StoryItem, option: String) {
        if (story.votedOption == option) return
        val newVotesA = if (option == "A") story.pollVotesA + 1 else story.pollVotesA
        val newVotesB = if (option == "B") story.pollVotesB + 1 else story.pollVotesB
        val updated = story.copy(
            pollVotesA = newVotesA,
            pollVotesB = newVotesB,
            votedOption = option
        )
        CrossAccountDirectoryStore.saveSharedStory(appContext, updated)
        _localStories.value = _localStories.value.map {
            if (it.id == story.id) updated else it
        }
        syncStoryToCloud(updated)
        val chosenLabel = if (option == "A") story.pollOptionA else story.pollOptionB
        showToast("Voted \"$chosenLabel\" on @${story.creatorUsername}'s poll!")
    }

    fun sendStoryQuickReaction(story: StoryItem, emojiOrReply: String) {
        val canonicalId = CrossAccountDirectoryStore.canonicalThreadId(userProfile.value.username, story.creatorUsername)
        sendChatMessage(
            threadId = canonicalId,
            peerUsername = story.creatorUsername,
            peerFullName = story.creatorUsername,
            peerAvatar = story.creatorAvatar,
            text = "Replied to story: $emojiOrReply"
        )
        showToast("Sent $emojiOrReply to @${story.creatorUsername}")
    }

    fun deleteStory(story: StoryItem) {
        if (!story.creatorUsername.equals(userProfile.value.username, ignoreCase = true)) {
            showToast("🔒 Only @${story.creatorUsername} can delete their story")
            return
        }
        CrossAccountDirectoryStore.deleteSharedStory(appContext, story.id)
        _localStories.value = _localStories.value.filterNot { it.id == story.id }
        _activeStoryIndex.value = null
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                storyRepository.deleteStory(
                    storyId = story.id,
                    mediaUrlHint = story.mediaUrl
                )
            }
        }
        showToast("Story deleted 🗑️")
    }

    fun addStoryToHighlight(story: StoryItem) {
        val label = story.caption.takeIf { it.isNotBlank() }?.take(12) ?: "Story"
        addStoryHighlight(
            title = label,
            emoji = "✨",
            coverUrl = story.mediaUrl
        )
        showToast("Added to Profile Highlights ✨")
    }

    // Feed & Reels Actions
    fun togglePostLike(post: PostItem, forceLike: Boolean? = null) {
        val actorHandle = _localProfile.value.username
        val updated = post.withToggledLike(actorHandle, forceLike)
        val delta = updated.likesCount - post.likesCount
        CrossAccountDirectoryStore.saveSharedPost(appContext, updated)
        _localPosts.value = _localPosts.value.map {
            if (it.id == post.id) updated else it
        }
        if (updated.isLiked && delta > 0L) {
            recordTasteSignal(updated, com.example.data.ai.TasteSignal.LIKE)
            syncNotificationToCloud(
                targetUsername = post.creatorUsername,
                notification = ActivityNotificationItem(
                    id = "notif_${UUID.randomUUID().toString().take(10)}",
                    category = "Likes",
                    actorUsername = actorHandle,
                    actorAvatar = _localProfile.value.avatarUrl,
                    actionText = "liked your ${if (post.mediaType == "REEL") "reel" else "post"} ❤️",
                    timeAgo = "Just now",
                    postThumbnail = post.mediaUrlList.firstOrNull() ?: ""
                )
            )
            refreshCrossAccountData()
        }
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                repository.togglePostLike(post = post, forceLike = forceLike, actorKey = actorHandle)
            }
        }
    }

    fun sendGiftStarsToPost(post: PostItem) {
        // Gift Stars require verified payment settlement — never forge giftStarsCount client-side.
        openUpiTipForPost(post)
        showToast("Support @${post.creatorUsername} with a verified UPI Creator Tip ✨")
    }

    fun sendGiftStarsToPeer(peer: UserProfile) {
        openUpiTipSheet(peer)
        showToast("Support @${peer.username} with a verified UPI Creator Tip ✨")
    }

    fun togglePinPost(post: PostItem) {
        if (!post.creatorUsername.equals(userProfile.value.username, ignoreCase = true)) {
            showToast("🔒 Only @${post.creatorUsername} can pin or unpin their post")
            return
        }
        val updated = post.copy(isPinned = !post.isPinned)
        CrossAccountDirectoryStore.saveSharedPost(appContext, updated)
        _localPosts.value = _localPosts.value.map {
            if (it.id == post.id) updated else it
        }
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                runCatching {
                    appContext.vibeoFirestore().collection("shared_posts").document(post.id).update(
                        mapOf(
                            "isPinned" to updated.isPinned,
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
        showToast(if (updated.isPinned) "Pinned to top of Profile Grid 📌" else "Unpinned from Profile Grid")
    }

    fun editPostCaption(post: PostItem, newCaption: String) {
        if (!post.creatorUsername.equals(userProfile.value.username, ignoreCase = true)) {
            showToast("🔒 Only @${post.creatorUsername} can edit their caption")
            return
        }
        val trimmed = newCaption.trim().ifBlank { post.caption }
        val updated = post.copy(caption = trimmed)
        CrossAccountDirectoryStore.saveSharedPost(appContext, updated)
        _localPosts.value = _localPosts.value.map {
            if (it.id == post.id) updated else it
        }
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                runCatching {
                    appContext.vibeoFirestore().collection("shared_posts").document(post.id).update(
                        mapOf(
                            "caption" to trimmed.take(2200),
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
        showToast("Post caption updated ✏️")
    }

    fun deletePost(post: PostItem) {
        if (!post.creatorUsername.equals(userProfile.value.username, ignoreCase = true)) {
            showToast("🔒 Only @${post.creatorUsername} can delete their post or reel")
            return
        }
        CrossAccountDirectoryStore.deleteSharedPost(appContext, post.id)
        _localPosts.value = _localPosts.value.filterNot { it.id == post.id }
        _activeOptionsPost.value = null
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                postRepository.deletePost(
                    postId = post.id,
                    mediaUrlsHint = post.mediaUrls,
                    thumbnailUrlHint = post.thumbnailUrl,
                    voiceoverUrlHint = post.voiceoverAudioUrl
                )
            }
        }
        showToast("Deleted ${if (post.mediaType == "REEL") "Reel" else "Post"} 🗑️")
    }

    fun togglePostSave(post: PostItem) {
        val actorHandle = _localProfile.value.username
        val updated = post.withToggledSave(actorHandle)
        CrossAccountDirectoryStore.saveSharedPost(appContext, updated)
        _localPosts.value = _localPosts.value.map {
            if (it.id == post.id) updated else it
        }
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                repository.togglePostSave(post = post, actorKey = actorHandle)
            }
        }
        if (updated.isSaved) {
            recordTasteSignal(updated, com.example.data.ai.TasteSignal.SAVE)
        }
        showToast(if (updated.isSaved) "Saved to Collection" else "Removed from Saved")
    }

    fun toggleFollowCreator(post: PostItem) {
        recordTasteSignal(post, com.example.data.ai.TasteSignal.FOLLOW)
        toggleFollowUserAccount(post.creatorUsername)
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                repository.toggleFollowCreator(post = post, activeUserId = currentUserId)
            }
        }
    }

    fun toggleFavoriteCreator(post: PostItem) {
        val fav = !post.isFavoriteCreator
        val updated = post.copy(isFavoriteCreator = fav)
        CrossAccountDirectoryStore.saveSharedPost(appContext, updated)
        _localPosts.value = _localPosts.value.map {
            if (it.id == post.id) updated else it
        }
        if (isCloudAuthenticated) {
            viewModelScope.launch { repository.toggleFavoriteCreator(post) }
        }
        showToast(if (fav) "Added @${post.creatorUsername} to Favorites" else "Removed from Favorites")
    }

    fun openCommentsForPost(postId: String?) {
        _activeCommentsPostId.value = postId
    }

    fun submitComment(post: PostItem, content: String, replyToUsername: String = "") {
        if (content.isBlank()) return
        val safetyViolation = validateCommentSafety(content)
        if (safetyViolation != null) {
            showToast(safetyViolation)
            return
        }
        val profile = userProfile.value
        val newComment = CommentItem(
            id = "comment_${UUID.randomUUID().toString().take(12)}",
            userId = currentUserId,
            postId = post.id,
            authorUsername = profile.username,
            authorAvatar = profile.avatarUrl,
            content = content.trim(),
            likesCount = 0L,
            isLiked = false,
            isPinned = false,
            isPrivatePost = post.isPrivateAuthor,
            replyToUsername = replyToUsername
        )
        CrossAccountDirectoryStore.saveSharedComment(appContext, newComment)
        _localComments.value = CrossAccountDirectoryStore.getAllSharedComments(appContext)
        syncCommentToCloud(newComment)

        val updatedPost = post.copy(commentsCount = post.commentsCount + 1L)
        CrossAccountDirectoryStore.saveSharedPost(appContext, updatedPost)
        _localPosts.value = _localPosts.value.map {
            if (it.id == post.id) updatedPost else it
        }

        syncNotificationToCloud(
            targetUsername = post.creatorUsername,
            notification = ActivityNotificationItem(
                id = "notif_${UUID.randomUUID().toString().take(10)}",
                category = "Comments",
                actorUsername = profile.username,
                actorAvatar = profile.avatarUrl,
                actionText = "commented: \"${content.trim().take(36)}\"",
                timeAgo = "Just now",
                postThumbnail = post.mediaUrlList.firstOrNull() ?: ""
            )
        )
        recordTasteSignal(updatedPost, com.example.data.ai.TasteSignal.COMMENT)
        refreshCrossAccountData()
    }

    fun toggleCommentLike(comment: CommentItem) {
        val newLiked = !comment.isLiked
        val updatedComment = comment.copy(
            isLiked = newLiked,
            likesCount = (comment.likesCount + if (newLiked) 1L else -1L).coerceAtLeast(0L)
        )
        CrossAccountDirectoryStore.saveSharedComment(appContext, updatedComment)
        _localComments.value = _localComments.value.map {
            if (it.id == comment.id) updatedComment else it
        }
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                commentRepository.toggleCommentLike(comment.id, newLiked)
            }
        }
    }

    fun togglePinComment(comment: CommentItem) {
        val targetPost = _localPosts.value.find { it.id == comment.postId }
        val myHandle = userProfile.value.username
        if (targetPost != null && !targetPost.creatorUsername.equals(myHandle, ignoreCase = true)) {
            showToast("🔒 Only @${targetPost.creatorUsername} can pin comments on their post")
            return
        }
        val updatedComment = comment.copy(isPinned = !comment.isPinned)
        CrossAccountDirectoryStore.saveSharedComment(appContext, updatedComment)
        _localComments.value = _localComments.value.map {
            if (it.id == comment.id) updatedComment else it
        }
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                commentRepository.toggleCommentPin(comment.id, updatedComment.isPinned)
            }
        }
        showToast(if (!comment.isPinned) "Comment pinned 📌" else "Comment unpinned")
    }

    fun deleteComment(comment: CommentItem) {
        val targetPost = _localPosts.value.find { it.id == comment.postId }
        val myHandle = userProfile.value.username
        val isCommentOwner = comment.authorUsername.equals(myHandle, ignoreCase = true)
        val isPostOwner = targetPost?.creatorUsername?.equals(myHandle, ignoreCase = true) == true
        if (!isCommentOwner && !isPostOwner) {
            showToast("🔒 You can only delete your own comments")
            return
        }
        CrossAccountDirectoryStore.deleteSharedComment(appContext, comment.id)
        _localComments.value = _localComments.value.filterNot { it.id == comment.id }
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                commentRepository.deleteComment(comment.id, comment.postId)
            }
        }
        if (targetPost != null) {
            val updatedPost = targetPost.copy(commentsCount = (targetPost.commentsCount - 1L).coerceAtLeast(0L))
            CrossAccountDirectoryStore.saveSharedPost(appContext, updatedPost)
            _localPosts.value = _localPosts.value.map { if (it.id == targetPost.id) updatedPost else it }
            syncPostToCloud(updatedPost)
        }
        showToast("Comment deleted 🗑️")
    }

    fun openShareSheet(post: PostItem?) {
        _activeSharePost.value = post
    }

    fun openPostOptions(post: PostItem?) {
        _activeOptionsPost.value = post
    }

    fun sharePostToDm(post: PostItem, peerUsername: String, peerFullName: String, peerAvatar: String) {
        val canonicalId = CrossAccountDirectoryStore.canonicalThreadId(userProfile.value.username, peerUsername)
        sendChatMessage(
            threadId = canonicalId,
            peerUsername = peerUsername,
            peerFullName = peerFullName,
            peerAvatar = peerAvatar,
            text = "Shared @${post.creatorUsername}'s ${post.mediaType.lowercase()}: \"${post.caption.take(60)}\"",
            mediaUrl = post.mediaUrlList.firstOrNull() ?: ""
        )
        recordTasteSignal(post, com.example.data.ai.TasteSignal.SHARE)
        _activeSharePost.value = null
        showToast("Sent to @$peerUsername")
    }

    fun sharePostToStory(post: PostItem) {
        recordTasteSignal(post, com.example.data.ai.TasteSignal.SHARE)
        val profile = userProfile.value
        val newStory = StoryItem(
            id = "story_${UUID.randomUUID().toString().take(12)}",
            userId = currentUserId,
            creatorUsername = profile.username,
            creatorAvatar = profile.avatarUrl,
            isCreatorVerified = profile.isVerified,
            creatorPremiumTier = profile.premiumTier,
            creatorBannerPreset = profile.profileBannerPreset,
            mediaUrl = post.mediaUrlList.firstOrNull() ?: profile.avatarUrl,
            caption = "Shared from @${post.creatorUsername}",
            musicTag = post.audioTitle,
            filterPreset = post.filterPreset,
            isCloseFriends = false
        )
        CrossAccountDirectoryStore.saveSharedStory(appContext, newStory)
        _localStories.value = CrossAccountDirectoryStore.getAllSharedStories(appContext)
        syncStoryToCloud(newStory)
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                repository.createStory(
                    creatorUsername = profile.username,
                    creatorAvatar = profile.avatarUrl,
                    mediaUrl = newStory.mediaUrl,
                    caption = newStory.caption,
                    musicTag = newStory.musicTag,
                    filterPreset = newStory.filterPreset,
                    isCloseFriends = false
                )
            }
        }
        _activeSharePost.value = null
        startUploadProgressTracker(
            modeLabel = "Story",
            previewUrl = newStory.mediaUrl,
            finalMessage = "100% Uploaded! Added to Your Story ✨"
        )
        showToast("Added to Your Story")
    }

    // Direct Messages, Cross-ID Chat & Call Simulator
    fun openDmsScreen(open: Boolean) {
        if (open) refreshCrossAccountData()
        _showDmsScreen.value = open
        if (!open) _activeChatThreadId.value = null
    }

    fun openChatThread(threadId: String?) {
        conversationMetaJob?.cancel()
        if (threadId != null) {
            val myUsername = _localProfile.value.username
            CrossAccountDirectoryStore.markThreadMessagesSeen(
                context = appContext,
                threadId = threadId,
                viewerUsername = myUsername
            )
            if (isCloudAuthenticated) {
                val unreadIncoming = _localMessages.value.filter {
                    it.threadId == threadId &&
                        !it.isSeen &&
                        !it.senderUsername.equals(myUsername, ignoreCase = true)
                }
                if (unreadIncoming.isNotEmpty()) {
                    viewModelScope.launch {
                        unreadIncoming.forEach { msg -> messageRepository.markMessageSeen(msg.id) }
                    }
                }
                conversationMetaJob = viewModelScope.launch {
                    messageRepository.observeConversationMetadata(threadId).collect { meta ->
                        val activeMap = _typingPeersByThread.value.toMutableMap()
                        val now = System.currentTimeMillis()
                        if (meta != null &&
                            meta.typingUid.isNotBlank() &&
                            meta.typingUid != currentUserId &&
                            now - meta.typingUpdatedAtMs < 6_000L
                        ) {
                            activeMap[threadId] = meta.typingUsername.ifBlank { "Typing" }
                        } else {
                            activeMap.remove(threadId)
                        }
                        _typingPeersByThread.value = activeMap
                    }
                }
            }
            refreshCrossAccountData()
        }
        _activeChatThreadId.value = threadId
    }

    fun updateTypingStatus(threadId: String, peerUsername: String, isTyping: Boolean) {
        if (!isCloudAuthenticated || threadId.isBlank()) return
        val peerUid = _registeredAccounts.value
            .firstOrNull { it.username.equals(peerUsername.trim().removePrefix("@"), ignoreCase = true) }
            ?.userId
            ?.takeIf { it.isNotBlank() && !it.startsWith("local_") && !it.startsWith("offline_") }
            .orEmpty()
        val participants = listOfNotNull(currentUserId, peerUid.takeIf { it.isNotBlank() })
        viewModelScope.launch {
            messageRepository.updateTypingIndicator(
                threadId = threadId,
                participantUids = participants,
                senderUsername = _localProfile.value.username,
                isTyping = isTyping
            )
        }
    }

    fun startNewChatWithUsername(rawHandle: String) {
        val handle = rawHandle.trim().removePrefix("@").lowercase().ifBlank { return }
        val me = userProfile.value.username.lowercase()
        val existingPeer = CrossAccountDirectoryStore.getAllAccounts(appContext)
            .find { it.username.equals(handle, ignoreCase = true) }
        if (existingPeer == null) {
            CrossAccountDirectoryStore.upsertAccount(
                appContext,
                UserProfile(
                    id = "offline_$handle",
                    userId = "offline_$handle",
                    username = handle,
                    fullName = handle.replace("_", " ").replaceFirstChar { it.uppercase() }
                )
            )
        }
        refreshCrossAccountData()
        val canonicalId = CrossAccountDirectoryStore.canonicalThreadId(me, handle)
        _showDmsScreen.value = true
        openChatThread(canonicalId)
    }

    fun sendChatMessage(
        threadId: String,
        peerUsername: String,
        peerFullName: String,
        peerAvatar: String,
        text: String,
        mediaUrl: String = "",
        voiceDurationSec: Long = 0L,
        replyToText: String = "",
        inboxCategoryOverride: String = ""
    ) {
        if (text.isBlank() && mediaUrl.isBlank() && voiceDurationSec == 0L) return
        val meProfile = userProfile.value
        val cleanPeer = peerUsername.trim().removePrefix("@").lowercase()
        val canonicalId = CrossAccountDirectoryStore.canonicalThreadId(meProfile.username, cleanPeer)
        val resolvedText = text.ifBlank {
            if (voiceDurationSec > 0) "🎤 Voice Note (${voiceDurationSec}s)" else "📷 Shared Media"
        }
        val targetInboxCategory = inboxCategoryOverride.ifBlank {
            if (_isSecretSpaceUnlocked.value && threadId.startsWith("secret_")) "SECRET" else "PRIMARY"
        }

        val existingPeer = CrossAccountDirectoryStore.getAllAccounts(appContext)
            .find { it.username.equals(cleanPeer, ignoreCase = true) }
        if (existingPeer == null) {
            CrossAccountDirectoryStore.upsertAccount(
                appContext,
                UserProfile(
                    id = "offline_$cleanPeer",
                    userId = "offline_$cleanPeer",
                    username = cleanPeer,
                    fullName = peerFullName.ifBlank { cleanPeer.replaceFirstChar { it.uppercase() } },
                    avatarUrl = peerAvatar.ifBlank { com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL }
                )
            )
        }

        val recipientUid = existingPeer?.userId
            ?.takeIf { !it.startsWith("local_") && !it.startsWith("offline_") }
            .orEmpty()
        val clientMsgId = "cmsg_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        val msg = ChatMessageItem(
            id = "msg_${UUID.randomUUID().toString().take(12)}",
            userId = currentUserId,
            threadId = canonicalId,
            peerUsername = cleanPeer,
            peerFullName = existingPeer?.fullName ?: peerFullName.ifBlank { cleanPeer.replaceFirstChar { it.uppercase() } },
            peerAvatar = existingPeer?.avatarUrl ?: peerAvatar,
            peerOnline = true,
            inboxCategory = targetInboxCategory,
            senderId = currentUserId,
            senderUsername = meProfile.username.lowercase(),
            receiverUsername = cleanPeer,
            text = resolvedText,
            mediaUrl = mediaUrl,
            voiceDurationSec = voiceDurationSec,
            replyToText = replyToText,
            reactionEmoji = "",
            isSeen = false,
            participantUids = listOfNotNull(currentUserId, recipientUid.takeIf { it.isNotBlank() }).distinct(),
            recipientUid = recipientUid,
            clientMessageId = clientMsgId,
            deliveryState = if (isCloudAuthenticated) "SENT" else "QUEUED"
        )

        CrossAccountDirectoryStore.appendCrossMessage(appContext, msg)
        _localMessages.value = CrossAccountDirectoryStore.getMessagesForAccount(appContext, meProfile.username)
        _registeredAccounts.value = CrossAccountDirectoryStore.getAllAccounts(appContext)

        if (isCloudAuthenticated) {
            viewModelScope.launch {
                messageRepository.sendMessage(
                    threadId = canonicalId,
                    peerUsername = cleanPeer,
                    peerFullName = msg.peerFullName,
                    peerAvatar = msg.peerAvatar,
                    recipientUid = recipientUid,
                    text = resolvedText,
                    mediaUrl = mediaUrl,
                    voiceDurationSec = voiceDurationSec,
                    replyToText = replyToText,
                    inboxCategory = targetInboxCategory,
                    senderUsername = meProfile.username.lowercase(),
                    receiverUsername = cleanPeer,
                    clientMessageId = clientMsgId
                )
            }
        }
    }

    fun reactToMessage(message: ChatMessageItem, emoji: String) {
        val updatedEmoji = if (message.reactionEmoji == emoji) "" else emoji
        CrossAccountDirectoryStore.updateCrossMessageReaction(appContext, message.id, updatedEmoji)
        _localMessages.value = CrossAccountDirectoryStore.getMessagesForAccount(appContext, userProfile.value.username)
        if (isCloudAuthenticated) {
            viewModelScope.launch { messageRepository.reactToMessage(message, emoji) }
        }
    }

    fun deleteChatMessage(message: ChatMessageItem) {
        CrossAccountDirectoryStore.deleteCrossMessage(appContext, message.id)
        _localMessages.value = CrossAccountDirectoryStore.getMessagesForAccount(appContext, userProfile.value.username)
        if (isCloudAuthenticated) {
            viewModelScope.launch { messageRepository.deleteMessage(message.id) }
        }
        showToast("Message unsent 🗑️")
    }

    fun acceptMessageRequest(message: ChatMessageItem) {
        _localMessages.value = _localMessages.value.map {
            if (it.id == message.id) it.copy(inboxCategory = "PRIMARY", isSeen = true) else it
        }
        if (isCloudAuthenticated) {
            viewModelScope.launch { repository.moveRequestToPrimary(message, activeUserId = currentUserId) }
        }
        showToast("Moved @${message.peerUsername} to Primary Inbox")
    }

    fun openNoteComposer(open: Boolean) {
        _showNoteComposerModal.value = open
    }

    fun saveUserNote(noteText: String, noteMusic: String, voiceDurationSec: Int = 0) {
        val updated = _localProfile.value.copy(
            noteText = noteText.take(60),
            noteMusic = noteMusic.take(80),
            noteVoiceDurationSec = voiceDurationSec.coerceIn(0, 15)
        )
        _localProfile.value = updated
        saveLocalProfileToPrefs(updated)
        _showNoteComposerModal.value = false
        showToast(
            if (voiceDurationSec > 0) "🎤 ${voiceDurationSec}s Voice Aura Note + Beat is live!"
            else "Your Note is live on Profile & DM Inbox 💬"
        )
    }

    fun editChatMessage(message: ChatMessageItem, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isBlank()) return
        CrossAccountDirectoryStore.updateCrossMessageText(appContext, message.id, trimmed)
        _localMessages.value = CrossAccountDirectoryStore.getMessagesForAccount(appContext, userProfile.value.username)
        val updatedEdited = _editedMessageIds.value + message.id
        _editedMessageIds.value = updatedEdited
        prefs.edit().putStringSet("dm_edited_message_ids", updatedEdited).apply()
        if (isCloudAuthenticated) {
            viewModelScope.launch { messageRepository.editMessageText(message.id, trimmed) }
        }
        showToast("Message edited ✏️")
    }

    fun togglePinChatMessage(threadId: String, messageId: String) {
        if (threadId.isBlank()) return
        val currentMap = _pinnedMessageByThread.value.toMutableMap()
        if (messageId.isBlank() || currentMap[threadId] == messageId) {
            currentMap.remove(threadId)
            showToast("Message unpinned 📌")
        } else {
            currentMap[threadId] = messageId
            showToast("Message pinned to top of chat 📌")
        }
        _pinnedMessageByThread.value = currentMap
        saveKeyValuePrefs("dm_pinned_messages", currentMap)
    }

    fun saveChatNickname(peerUsername: String, nickname: String) {
        val cleanPeer = peerUsername.trim().removePrefix("@").lowercase()
        if (cleanPeer.isBlank()) return
        val trimmed = nickname.trim()
        val currentMap = _chatNicknameByPeer.value.toMutableMap()
        if (trimmed.isBlank()) {
            currentMap.remove(cleanPeer)
            showToast("Reset nickname for @$cleanPeer")
        } else {
            currentMap[cleanPeer] = trimmed
            showToast("Nickname set to \"$trimmed\" ✨")
        }
        _chatNicknameByPeer.value = currentMap
        saveKeyValuePrefs("dm_peer_nicknames", currentMap)
    }

    private var incomingCallsJob: Job? = null
    private var activeCallRoomJob: Job? = null

    private fun listenToIncomingCloudCalls() {
        if (!isCloudAuthenticated) return
        incomingCallsJob?.cancel()
        incomingCallsJob = viewModelScope.launch {
            callRepository.observeIncomingCalls().collect { rooms ->
                val now = System.currentTimeMillis()
                val ringRoom = rooms.firstOrNull { room ->
                    room.calleeUid == currentUserId &&
                        room.status == "RINGING" &&
                        room.offerSdp.isNotBlank() &&
                        now - room.updatedAtMs < 75_000L &&
                        !handledIncomingCallIds.contains(room.callId)
                }
                val currentInvite = _incomingCallInvite.value
                if (currentInvite != null) {
                    val activeRoom = rooms.firstOrNull { it.callId == currentInvite.callId }
                    if (activeRoom != null && activeRoom.status != "RINGING") {
                        _incomingCallInvite.value = null
                        webRtcCallManager.stopRingAndTone()
                    }
                }
                if (ringRoom != null && _incomingCallInvite.value?.callId != ringRoom.callId) {
                    if (safetyPrivacyCoordinator.isBlocked(ringRoom.callerUid, ringRoom.callerUsername)) {
                        callSessionCoordinator.rejectIncomingIfBusy(ringRoom.callId, hasActiveCall = true)
                        return@collect
                    }
                    if (callSessionCoordinator.rejectIncomingIfBusy(ringRoom.callId, _activeCallState.value != null)) {
                        return@collect
                    }
                    val callerAccount = _registeredAccounts.value.firstOrNull {
                        it.username.equals(ringRoom.callerUsername, ignoreCase = true)
                    }
                    callSessionCoordinator.transitionState(com.example.calling.CallState.INCOMING_RINGING)
                    _incomingCallInvite.value = IncomingCallInviteState(
                        callId = ringRoom.callId,
                        callerUsername = ringRoom.callerUsername.ifBlank { "creator" },
                        callerFullName = callerAccount?.fullName ?: ringRoom.callerUsername.ifBlank { "Vibeo Creator" },
                        callerAvatar = callerAccount?.avatarUrl
                            ?: com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL,
                        isVideoCall = ringRoom.isVideo,
                        offerSdp = ringRoom.offerSdp,
                        createdAtEpochMs = ringRoom.updatedAtMs
                    )
                    webRtcCallManager.startIncomingRingtone()
                }
            }
        }
    }

    private fun attachActiveCallRoomListener(
        callId: String,
        isCaller: Boolean,
        initialOfferSdp: String = ""
    ) {
        callSessionCoordinator.attachSingleCallRoomListener(
            callId = callId,
            isCaller = isCaller,
            initialOfferSdp = initialOfferSdp,
            onRoomUpdate = { room ->
                if (isCaller && room.answerSdp.isNotBlank() && _activeCallState.value?.callId == callId) {
                    val phase = callSessionCoordinator.callState.value.wireValue
                    _activeCallState.value = _activeCallState.value?.copy(
                        connectionStatus = phase,
                        callPhase = phase
                    )
                }
            },
            onRemoteTerminated = { _, reasonMsg ->
                if (_activeCallState.value?.callId == callId) {
                    showToast(reasonMsg)
                    cleanupActiveCallHardwareAndSignal()
                }
            }
        )
    }

    private fun pushLocalIceCandidateToRoom(callId: String, isCaller: Boolean, sdpMid: String, sdpMLineIndex: Int, candidateSdp: String) {
        if (!isCloudAuthenticated) return
        viewModelScope.launch {
            callRepository.appendIceCandidate(
                callId = callId,
                isCallerSide = isCaller,
                sdpMid = sdpMid,
                sdpMLineIndex = sdpMLineIndex,
                candidateSdp = candidateSdp
            )
        }
    }

    fun onCallPermissionsUpdated() {
        val current = _activeCallState.value ?: return
        webRtcCallManager.setVideoEnabled(current.isVideoCall && current.isCameraPreviewOn)
        webRtcCallManager.configureCallAudioHardware(current.audioRoute, current.isMuted)
    }

    fun startCallSimulator(peerUsername: String, peerFullName: String, peerAvatar: String, isVideoCall: Boolean) {
        if (_activeCallState.value != null) {
            showToast("Already in an active call")
            return
        }
        val cleanPeer = peerUsername.trim().removePrefix("@").ifBlank { "creator" }
        val meProfile = userProfile.value
        val resolvedName = _chatNicknameByPeer.value[cleanPeer.lowercase()]
            ?: peerFullName.ifBlank { cleanPeer.replaceFirstChar { it.uppercase() } }
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val nowMs = System.currentTimeMillis()
        val peerUid = _registeredAccounts.value
            .firstOrNull { it.username.equals(cleanPeer, ignoreCase = true) }
            ?.userId
            ?.takeIf { !it.startsWith("local_") && !it.startsWith("offline_") }
            .orEmpty()

        callSessionCoordinator.resetToIdle()
        callSessionCoordinator.transitionState(com.example.calling.CallState.OUTGOING_RINGING)
        _activeCallState.value = ActiveCallSimulatorState(
            peerUsername = cleanPeer,
            peerFullName = resolvedName,
            peerAvatar = peerAvatar.ifBlank { com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL },
            isVideoCall = isVideoCall,
            isSpeakerOn = true,
            audioRoute = "SPEAKER",
            isCameraPreviewOn = true,
            startedAtEpochMs = nowMs,
            callId = callId,
            connectionStatus = "RINGING",
            isIncomingAnswered = false
        )

        if (!com.example.calling.VibeoWebRtcCallManager.isTurnConfigured()) {
            showToast("Calls may not connect on some mobile networks.")
        }

        callSessionCoordinator.startTimeoutWatchdog(
            callId = callId,
            timeoutMs = com.example.calling.CallStateMachine.RINGING_TIMEOUT_MS,
            reasonMessage = "No answer from @$cleanPeer",
            onTimeoutTriggered = { cleanupActiveCallHardwareAndSignal() }
        )

        webRtcCallManager.startOutgoingRingbackTone()
        var outgoingRoomCreated = false
        viewModelScope.launch {
            webRtcCallManager.refreshTurnCredentialsIfConfigured()
            if (_activeCallState.value?.callId != callId) return@launch
            webRtcCallManager.startSession(
                isVideoCall = isVideoCall,
                noiseSuppression = true,
                audioRoute = "SPEAKER",
                isMuted = false,
                onLocalIceCandidate = { mid, mLine, candSdp ->
                    pushLocalIceCandidateToRoom(callId, isCaller = true, mid, mLine, candSdp)
                },
                onRemoteConnected = {
                    callSessionCoordinator.onWebRtcIceStateChanged(callId, com.example.calling.CallState.CONNECTED) {
                        cleanupActiveCallHardwareAndSignal()
                    }
                    _activeCallState.value = _activeCallState.value?.copy(
                        connectionStatus = "CONNECTED",
                        callPhase = "CONNECTED"
                    )
                },
                onOfferCreated = { offerSdp ->
                    if (isCloudAuthenticated && peerUid.isNotBlank()) {
                        viewModelScope.launch {
                            if (!outgoingRoomCreated) {
                                outgoingRoomCreated = true
                                callRepository.createOutgoingCallRoom(
                                    callId = callId,
                                    callerUsername = meProfile.username.trim().removePrefix("@").lowercase(),
                                    calleeUid = peerUid,
                                    calleeUsername = cleanPeer.lowercase(),
                                    isVideo = isVideoCall,
                                    offerSdp = offerSdp
                                )
                                attachActiveCallRoomListener(callId, isCaller = true)
                            } else {
                                // ICE restart or media renegotiation: update offerSdp without recreating room
                                callRepository.publishOfferSdp(callId, offerSdp)
                            }
                        }
                    }
                },
                onCallStateChanged = { nextState ->
                    callSessionCoordinator.onWebRtcIceStateChanged(callId, nextState) {
                        cleanupActiveCallHardwareAndSignal()
                    }
                    if (_activeCallState.value?.callId == callId && !nextState.isTerminal()) {
                        _activeCallState.value = _activeCallState.value?.copy(
                            connectionStatus = nextState.wireValue,
                            callPhase = nextState.wireValue
                        )
                    }
                }
            )
            attachActiveCallRoomListener(callId, isCaller = true)
        }
    }

    fun acceptIncomingCall() {
        val invite = _incomingCallInvite.value ?: return
        handledIncomingCallIds.add(invite.callId)
        _incomingCallInvite.value = null
        webRtcCallManager.stopRingAndTone()

        callSessionCoordinator.transitionState(com.example.calling.CallState.CONNECTING)
        val nowMs = System.currentTimeMillis()
        _activeCallState.value = ActiveCallSimulatorState(
            peerUsername = invite.callerUsername,
            peerFullName = invite.callerFullName,
            peerAvatar = invite.callerAvatar,
            isVideoCall = invite.isVideoCall,
            isSpeakerOn = true,
            audioRoute = "SPEAKER",
            isCameraPreviewOn = true,
            startedAtEpochMs = nowMs,
            callId = invite.callId,
            connectionStatus = "CONNECTING",
            isIncomingAnswered = true
        )

        if (!com.example.calling.VibeoWebRtcCallManager.isTurnConfigured()) {
            showToast("Calls may not connect on some mobile networks.")
        }

        callSessionCoordinator.startTimeoutWatchdog(
            callId = invite.callId,
            timeoutMs = com.example.calling.CallStateMachine.CONNECTING_TIMEOUT_MS,
            reasonMessage = "Connection timed out",
            onTimeoutTriggered = { cleanupActiveCallHardwareAndSignal() }
        )

        viewModelScope.launch {
            webRtcCallManager.refreshTurnCredentialsIfConfigured()
            if (_activeCallState.value?.callId != invite.callId) return@launch
            webRtcCallManager.startSession(
                isVideoCall = invite.isVideoCall,
                noiseSuppression = true,
                audioRoute = "SPEAKER",
                isMuted = false,
                onLocalIceCandidate = { mid, mLine, candSdp ->
                    pushLocalIceCandidateToRoom(invite.callId, isCaller = false, mid, mLine, candSdp)
                },
                onRemoteConnected = {
                    callSessionCoordinator.onWebRtcIceStateChanged(invite.callId, com.example.calling.CallState.CONNECTED) {
                        cleanupActiveCallHardwareAndSignal()
                    }
                    _activeCallState.value = _activeCallState.value?.copy(
                        connectionStatus = "CONNECTED",
                        callPhase = "CONNECTED"
                    )
                },
                onCallStateChanged = { nextState ->
                    callSessionCoordinator.onWebRtcIceStateChanged(invite.callId, nextState) {
                        cleanupActiveCallHardwareAndSignal()
                    }
                    if (_activeCallState.value?.callId == invite.callId && !nextState.isTerminal()) {
                        _activeCallState.value = _activeCallState.value?.copy(
                            connectionStatus = nextState.wireValue,
                            callPhase = nextState.wireValue
                        )
                    }
                }
            )

            webRtcCallManager.applyRemoteOfferAndCreateAnswer(invite.offerSdp) { answerSdp ->
                if (isCloudAuthenticated) {
                    viewModelScope.launch {
                        callRepository.publishAnswerSdp(invite.callId, answerSdp)
                        _activeCallState.value = _activeCallState.value?.copy(
                            connectionStatus = "CONNECTING",
                            callPhase = "CONNECTING"
                        )
                    }
                }
            }
            attachActiveCallRoomListener(
                callId = invite.callId,
                isCaller = false,
                initialOfferSdp = invite.offerSdp
            )
        }
    }

    fun declineIncomingCall() {
        val invite = _incomingCallInvite.value ?: return
        handledIncomingCallIds.add(invite.callId)
        _incomingCallInvite.value = null
        webRtcCallManager.stopRingAndTone()
        callSessionCoordinator.resetToIdle()
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                callRepository.updateCallStatus(invite.callId, "DECLINED")
            }
        }
    }

    fun toggleCallMute() {
        _activeCallState.value = _activeCallState.value?.let {
            val nextMute = !it.isMuted
            webRtcCallManager.setMicMuted(nextMute, it.audioRoute)
            showToast(if (nextMute) "Microphone muted 🎙️" else "Microphone unmuted 🎙️")
            it.copy(isMuted = nextMute)
        }
    }

    fun toggleCallSpeaker() {
        _activeCallState.value = _activeCallState.value?.let {
            val nextSpeaker = !it.isSpeakerOn
            val nextRoute = if (nextSpeaker) "SPEAKER" else "EARPIECE"
            webRtcCallManager.configureCallAudioHardware(nextRoute, it.isMuted)
            showToast(if (nextSpeaker) "Speakerphone ON 🔊" else "Earpiece audio 👂")
            it.copy(isSpeakerOn = nextSpeaker, audioRoute = nextRoute)
        }
    }

    fun cycleCallAudioRoute() {
        _activeCallState.value = _activeCallState.value?.let {
            val nextRoute = when (it.audioRoute) {
                "SPEAKER" -> "EARPIECE"
                "EARPIECE" -> "BLUETOOTH"
                else -> "SPEAKER"
            }
            val nextSpeaker = nextRoute == "SPEAKER"
            webRtcCallManager.configureCallAudioHardware(nextRoute, it.isMuted)
            val label = when (nextRoute) {
                "SPEAKER" -> "Speakerphone HD 🔊"
                "EARPIECE" -> "Handset Earpiece 👂"
                else -> "Spatial Bluetooth Audio 🎧"
            }
            showToast("Audio output: $label")
            it.copy(audioRoute = nextRoute, isSpeakerOn = nextSpeaker)
        }
    }

    fun toggleCallCameraPreview() {
        _activeCallState.value = _activeCallState.value?.let {
            val nextCam = !it.isCameraPreviewOn
            webRtcCallManager.setVideoEnabled(nextCam)
            showToast(if (nextCam) "Camera turned ON 📹" else "Camera turned OFF 🚫")
            it.copy(isCameraPreviewOn = nextCam)
        }
    }

    fun toggleCallVideoMode() {
        _activeCallState.value = _activeCallState.value?.let {
            val nextVideo = !it.isVideoCall
            webRtcCallManager.setVideoEnabled(nextVideo)
            if (nextVideo) {
                webRtcCallManager.configureCallAudioHardware("SPEAKER", it.isMuted)
            }
            showToast(if (nextVideo) "Switched to HD Video Call 📹" else "Switched to Spatial Voice Call 📞")
            it.copy(
                isVideoCall = nextVideo,
                isCameraPreviewOn = if (nextVideo) true else it.isCameraPreviewOn,
                isSpeakerOn = if (nextVideo) true else it.isSpeakerOn,
                audioRoute = if (nextVideo) "SPEAKER" else it.audioRoute
            )
        }
    }

    fun flipCallCamera() {
        _activeCallState.value = _activeCallState.value?.let {
            val nextFront = !it.isFrontCamera
            webRtcCallManager.flipCamera(nextFront)
            showToast(if (nextFront) "Switched to Front Camera 🤳" else "Switched to Rear Ultra-Wide Camera 📸")
            it.copy(isFrontCamera = nextFront, isCameraPreviewOn = true)
        }
    }

    fun toggleCallNoiseSuppression() {
        _activeCallState.value = _activeCallState.value?.let {
            val next = !it.noiseSuppressionEnabled
            showToast(if (next) "AI Krisp Voice Isolation enabled 🎙️✨" else "Standard microphone mode")
            it.copy(noiseSuppressionEnabled = next)
        }
    }

    fun toggleCallScreenShare() {
        _activeCallState.value = _activeCallState.value?.let {
            val next = !it.isScreenSharing
            showToast(if (next) "Live Screen Share started 🖥️" else "Screen Share stopped")
            it.copy(isScreenSharing = next, isVideoCall = if (next) true else it.isVideoCall)
        }
    }

    fun toggleCallWatchParty() {
        _activeCallState.value = _activeCallState.value?.let {
            val next = !it.isWatchPartyInCall
            showToast(if (next) "Co-Watching Reels together in call 🍿" else "Closed In-Call Co-Watch")
            it.copy(isWatchPartyInCall = next)
        }
    }

    fun setCallVideoFilter(preset: String) {
        _activeCallState.value = _activeCallState.value?.copy(videoFilterPreset = preset)
    }

    fun setCallPipMinimized(minimized: Boolean) {
        _activeCallState.value = _activeCallState.value?.copy(isPipMinimized = minimized)
    }

    fun sendCallFloatingEmoji(emoji: String) {
        val current = _activeCallState.value ?: return
        _activeCallState.value = current.copy(floatingEmojis = (current.floatingEmojis + emoji).takeLast(6))
    }

    private fun cleanupActiveCallHardwareAndSignal() {
        activeCallRoomJob?.cancel()
        callSessionCoordinator.resetToIdle()
        activeCallRoomJob = null
        activeCallRoomListener?.remove()
        activeCallRoomListener = null
        webRtcCallManager.stopSession()
        _activeCallState.value = null
    }

    fun endCallSimulator(durationFormatted: String = "") {
        val endedCall = _activeCallState.value
        cleanupActiveCallHardwareAndSignal()
        if (endedCall != null) {
            if (endedCall.callId.isNotBlank() && isCloudAuthenticated) {
                viewModelScope.launch {
                    callRepository.updateCallStatus(endedCall.callId, "ENDED")
                }
            }
            if (!endedCall.peerUsername.equals("all_broadcast", ignoreCase = true)) {
                val elapsedSec = ((System.currentTimeMillis() - endedCall.startedAtEpochMs) / 1000L).coerceAtLeast(1L)
                val computedDuration = durationFormatted.ifBlank {
                    String.format(java.util.Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60)
                }
                val callLabel = if (endedCall.isVideoCall) {
                    "📹 HD Video Call • $computedDuration • DTLS-SRTP"
                } else {
                    "📞 HD Voice Call • $computedDuration • DTLS-SRTP"
                }
                val meUsername = userProfile.value.username
                val canonicalId = CrossAccountDirectoryStore.canonicalThreadId(meUsername, endedCall.peerUsername)
                sendChatMessage(
                    threadId = canonicalId,
                    peerUsername = endedCall.peerUsername,
                    peerFullName = endedCall.peerFullName,
                    peerAvatar = endedCall.peerAvatar,
                    text = callLabel
                )
            }
        }
    }

    // Explore Search History
    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        _recentSearches.value = (listOf(trimmed) + _recentSearches.value.filterNot { it.equals(trimmed, ignoreCase = true) }).take(8)
    }

    fun removeRecentSearch(query: String) {
        _recentSearches.value = _recentSearches.value.filterNot { it == query }
    }

    // Create Studio Publish (Single canonical publish pipeline via MediaPublishCoordinator)
    fun publishFromCreateStudio(
        mode: String, // POST, STORY, REEL
        mediaUrl: String,
        caption: String,
        location: String,
        audioTitle: String,
        filterPreset: String,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        vignette: Float,
        isCloseFriendsStory: Boolean,
        pollQuestion: String = "",
        pollOptionA: String = "🔥 Lit Vibe",
        pollOptionB: String = "⚡ Next Level",
        questionStickerPrompt: String = "",
        taggedUsers: String = "",
        collaboratorUsername: String = "",
        isPinned: Boolean = false,
        voiceoverAudioUrl: String = "",
        musicVolume: Float = 0.7f,
        voiceoverVolume: Float = 1.0f,
        districtOrTehsil: String = ""
    ) {
        if (!mediaPublishCoordinator.tryAcquirePublishLock()) {
            showToast("Upload already in progress…")
            return
        }
        val profile = userProfile.value
        _preselectedStudioAudioTag.value = ""

        viewModelScope.launch {
            try {
                // Persist any content:// URI on IO thread before cloud upload
                val normalizedMediaUrl = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    mediaUrl
                        .split("|", ",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString("|") { rawSingleUrl ->
                            if (rawSingleUrl.startsWith("content://")) {
                                val uri = android.net.Uri.parse(rawSingleUrl)
                                val mime = try { appContext.contentResolver.getType(uri) ?: "" } catch (_: Exception) { "" }
                                if (mime.startsWith("video/") || com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(rawSingleUrl)) {
                                    com.example.ui.components.InstagramImageProcessor.persistVideoUri(appContext, uri)
                                } else {
                                    com.example.ui.components.InstagramImageProcessor.optimizeImageUri(
                                        context = appContext,
                                        sourceUri = uri,
                                        maxDimension = 1440,
                                        jpegQuality = 90,
                                        isExtreme480pSaver = _liquidGlassState.value.dataSaverMode
                                    )
                                }
                            } else {
                                rawSingleUrl
                            }
                        }
                        .ifBlank { mediaUrl }
                }

                val bucket = if (mode == "STORY") {
                    com.example.data.repository.MediaStorageBucket.STORIES
                } else {
                    com.example.data.repository.MediaStorageBucket.POSTS
                }
                val uploadOutcome = mediaPublishCoordinator.resolveAndUploadMediaIfNeeded(
                    normalizedLocalUrlsCsv = normalizedMediaUrl,
                    bucket = bucket,
                    isCloseFriends = mode == "STORY" && isCloseFriendsStory,
                    allowedUids = if (mode == "STORY" && isCloseFriendsStory) profile.closeFriendsUids else emptyList(),
                    isPrivateAuthor = profile.isPrivateAccount
                )
                val (resolvedCloudUrls, resolvedThumbUrl, uploadedCloudUrls) = uploadOutcome.getOrElse { err ->
                    showToast(err.localizedMessage ?: "Failed preparing media for upload")
                    return@launch
                }

                if (mode == "STORY") {
                    val newStory = StoryItem(
                        id = "story_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        userId = currentUserId,
                        creatorUsername = profile.username,
                        creatorAvatar = profile.avatarUrl,
                        isCreatorVerified = profile.isVerified,
                        creatorPremiumTier = profile.premiumTier,
                        creatorBannerPreset = profile.profileBannerPreset,
                        mediaUrl = resolvedCloudUrls,
                        caption = caption.ifBlank { "Shared on Vibeo Max" },
                        musicTag = audioTitle,
                        filterPreset = filterPreset,
                        isCloseFriends = isCloseFriendsStory,
                        isSeen = false,
                        isLiked = false,
                        pollQuestion = pollQuestion.trim(),
                        pollOptionA = pollOptionA.trim().ifBlank { "🔥 Lit Vibe" },
                        pollOptionB = pollOptionB.trim().ifBlank { "⚡ Next Level" },
                        pollVotesA = 0,
                        pollVotesB = 0,
                        votedOption = "",
                        questionStickerPrompt = questionStickerPrompt.trim(),
                        expiresAt = com.google.firebase.Timestamp(
                            java.util.Date(System.currentTimeMillis() + StoryItem.STORY_LIFETIME_MS)
                        ),
                        isPrivateAuthor = profile.isPrivateAccount
                    )
                    CrossAccountDirectoryStore.saveSharedStory(appContext, newStory)
                    _localStories.value = CrossAccountDirectoryStore.getAllSharedStories(appContext)
                    mediaPublishCoordinator.publishCanonicalStory(newStory, profile, uploadedCloudUrls)
                        .onFailure { err ->
                            reportCloudError(err, OperationType.CREATE, "shared_stories/${newStory.id}")
                        }
                    val storyDoneMsg = if (isCloseFriendsStory) {
                        "100% Uploaded! Close Friends Story Live ⭐"
                    } else {
                        "100% Uploaded! Story Published Live ✨"
                    }
                    startUploadProgressTracker(
                        modeLabel = "Story",
                        previewUrl = resolvedCloudUrls,
                        finalMessage = storyDoneMsg
                    )
                    showToast(if (isCloseFriendsStory) "Published to Close Friends Story ⭐" else "Story Published Live ✨")
                    _selectedTab.value = VibeoTab.HOME
                } else {
                    val parsedUrls = resolvedCloudUrls.split("|", ",").map { it.trim() }.filter { it.isNotEmpty() }
                    val hasVideo = parsedUrls.any { com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(it) }
                    val mediaType = when {
                        mode == "REEL" || (hasVideo && parsedUrls.size == 1) -> "REEL"
                        parsedUrls.size > 1 -> "CAROUSEL"
                        else -> "IMAGE"
                    }
                    val effectiveModeLabel = if (mediaType == "REEL") "Reel" else "Post"
                    val cleanCollab = collaboratorUsername.trim().removePrefix("@").lowercase()
                    val myExistingPostCount = _localPosts.value.count {
                        it.creatorUsername.equals(profile.username, ignoreCase = true)
                    }
                    val postNum = myExistingPostCount + 1
                    val resolvedDistrict = districtOrTehsil.ifBlank { profile.districtOrTehsil.ifBlank { "Satna / Panna" } }
                    val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(14)}"

                    val newPost = PostItem(
                        id = postId,
                        userId = currentUserId,
                        creatorUsername = profile.username,
                        creatorAvatar = profile.avatarUrl,
                        isCreatorVerified = profile.isVerified,
                        creatorPremiumTier = profile.premiumTier,
                        creatorBannerPreset = profile.profileBannerPreset,
                        mediaUrls = resolvedCloudUrls,
                        mediaType = mediaType,
                        caption = caption.ifBlank { "Shared via Vibeo Max #VibeoMax" },
                        location = location,
                        audioTitle = audioTitle.trim(),
                        filterPreset = filterPreset,
                        brightness = brightness.toDouble(),
                        contrast = contrast.toDouble(),
                        saturation = saturation.toDouble(),
                        vignette = vignette.toDouble(),
                        likesCount = 0L,
                        commentsCount = 0L,
                        viewsCount = 0L,
                        isLiked = false,
                        isSaved = false,
                        isFavoriteCreator = false,
                        isFollowingCreator = true,
                        taggedUsers = PostItem.parseStringList(taggedUsers),
                        collaboratorUsername = cleanCollab,
                        isPinned = isPinned,
                        giftStarsCount = 0L,
                        isSpotlightBoosted = false,
                        guaranteedReachTarget = 0,
                        creatorPostNumber = postNum,
                        voiceoverAudioUrl = voiceoverAudioUrl,
                        musicVolume = musicVolume.toDouble(),
                        voiceoverVolume = voiceoverVolume.toDouble(),
                        districtOrTehsil = resolvedDistrict,
                        radiusKm = 25,
                        creatorUpiId = profile.creatorUpiId.trim(),
                        thumbnailUrl = resolvedThumbUrl,
                        idempotencyKey = postId,
                        isPrivateAuthor = profile.isPrivateAccount
                    )
                    CrossAccountDirectoryStore.saveSharedPost(appContext, newPost)
                    _localPosts.value = CrossAccountDirectoryStore.getAllSharedPosts(appContext, profile.username)
                    mediaPublishCoordinator.publishCanonicalPost(newPost, uploadedCloudUrls)
                        .onFailure { err ->
                            reportCloudError(err, OperationType.CREATE, "shared_posts/${newPost.id}")
                        }
                    if (cleanCollab.isNotBlank()) {
                        syncNotificationToCloud(
                            targetUsername = cleanCollab,
                            notification = ActivityNotificationItem(
                                id = "notif_${UUID.randomUUID().toString().take(10)}",
                                category = "Collabs",
                                actorUsername = profile.username,
                                actorAvatar = profile.avatarUrl,
                                actionText = "added you as a collaborator on a ${if (mediaType == "REEL") "reel" else "post"} 🤝",
                                timeAgo = "Just now",
                                postThumbnail = newPost.mediaUrlList.firstOrNull() ?: ""
                            )
                        )
                    }
                    autoTagPublishedPost(newPost)
                    startUploadProgressTracker(
                        modeLabel = effectiveModeLabel,
                        previewUrl = resolvedCloudUrls,
                        finalMessage = "100% Uploaded! $effectiveModeLabel is Live 🚀"
                    )
                    showToast("$effectiveModeLabel Published Live 🚀")
                    _selectedTab.value = if (mediaType == "REEL") VibeoTab.REELS else VibeoTab.HOME
                }
            } finally {
                mediaPublishCoordinator.releasePublishLock()
            }
        }
    }

    // --- Trust & Safety, Privacy, Follow Requests, Drafts, Notifications & Account Deletion ---

    fun submitSafetyReport(
        targetType: String,
        targetId: String,
        targetUid: String,
        targetUsername: String,
        reason: String,
        details: String = ""
    ) {
        safetyPrivacyCoordinator.submitReport(
            reporterUsername = _localProfile.value.username,
            targetType = targetType,
            targetId = targetId,
            targetUid = targetUid,
            targetUsername = targetUsername,
            reason = reason,
            details = details
        )
    }

    fun blockUserAccount(targetUid: String, targetUsername: String, reason: String = "") {
        val resolvedUid = targetUid.ifBlank {
            _registeredAccounts.value.firstOrNull {
                it.username.equals(targetUsername.trim().removePrefix("@"), ignoreCase = true)
            }?.userId.orEmpty()
        }
        safetyPrivacyCoordinator.blockUser(resolvedUid, targetUsername, reason)
        refreshCrossAccountData()
    }

    fun unblockUserAccount(targetUid: String, targetUsername: String = "") {
        safetyPrivacyCoordinator.unblockUser(targetUid, targetUsername)
        refreshCrossAccountData()
    }

    fun restrictUserAccount(targetUid: String, targetUsername: String) {
        val resolvedUid = targetUid.ifBlank {
            _registeredAccounts.value.firstOrNull {
                it.username.equals(targetUsername.trim().removePrefix("@"), ignoreCase = true)
            }?.userId.orEmpty()
        }
        safetyPrivacyCoordinator.restrictUser(resolvedUid, targetUsername)
    }

    fun unrestrictUserAccount(targetUid: String, targetUsername: String = "") {
        safetyPrivacyCoordinator.unrestrictUser(targetUid, targetUsername)
    }

    fun acceptFollowRequest(request: com.example.data.model.FollowRequestItem) {
        safetyPrivacyCoordinator.acceptFollowRequest(request)
    }

    fun declineFollowRequest(request: com.example.data.model.FollowRequestItem) {
        safetyPrivacyCoordinator.declineFollowRequest(request)
    }

    fun deleteMyAccount(onDeletedComplete: () -> Unit) {
        safetyPrivacyCoordinator.deleteAccount(_localProfile.value.username, onDeletedComplete)
    }

    fun resetAccountDeletionState() {
        safetyPrivacyCoordinator.resetAccountDeletionState()
    }

    fun setShowNotificationPreviews(enabled: Boolean) {
        com.example.notifications.VibeoNotificationManager.setShowNotificationPreviews(appContext, enabled)
        _showNotificationPreviews.value = enabled
        showToast(if (enabled) "Notification message previews enabled" else "Notification previews hidden for privacy")
    }

    fun saveStudioDraft(
        mode: String,
        mediaUrls: String,
        caption: String,
        location: String = "",
        audioTitle: String = "",
        filterPreset: String = "Original",
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f,
        vignette: Float = 0f,
        isCloseFriends: Boolean = false
    ) {
        mediaPublishCoordinator.saveDraft(
            ownerUid = currentUserId,
            mode = mode,
            mediaUrls = mediaUrls,
            caption = caption,
            location = location,
            audioTitle = audioTitle,
            filterPreset = filterPreset,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            vignette = vignette,
            isCloseFriends = isCloseFriends
        )
        showToast("Draft saved locally 📝")
    }

    fun deleteStudioDraft(draftId: String) {
        mediaPublishCoordinator.deleteDraft(draftId)
    }

    fun handleExternalDeepLink(deepLink: com.example.notifications.VibeoDeepLink) {
        when (deepLink) {
            is com.example.notifications.VibeoDeepLink.Chat -> {
                _selectedTab.value = VibeoTab.HOME
                openDmsScreen(true)
                val resolvedThread = deepLink.threadId.ifBlank {
                    if (deepLink.peerUsername.isNotBlank()) {
                        CrossAccountDirectoryStore.canonicalThreadId(
                            _localProfile.value.username,
                            deepLink.peerUsername
                        )
                    } else ""
                }
                if (resolvedThread.isNotBlank()) {
                    openChatThread(resolvedThread)
                }
            }
            is com.example.notifications.VibeoDeepLink.Profile -> {
                if (deepLink.username.isNotBlank()) {
                    openPeerProfileByUsername(deepLink.username)
                } else {
                    _selectedTab.value = VibeoTab.PROFILE
                }
            }
            is com.example.notifications.VibeoDeepLink.Post -> _selectedTab.value = VibeoTab.HOME
            is com.example.notifications.VibeoDeepLink.IncomingCall -> _selectedTab.value = VibeoTab.HOME
            com.example.notifications.VibeoDeepLink.Notifications -> openNotificationsSheet(true)
            is com.example.notifications.VibeoDeepLink.ExternalShare -> {
                _pendingExternalShare.value = deepLink
                showToast("📥 External media received • Choose where to share")
            }
            is com.example.notifications.VibeoDeepLink.AppShortcut -> {
                when (deepLink.targetAction.uppercase()) {
                    "RECORD_REEL" -> {
                        _preselectedStudioMode.value = "REEL"
                        _selectedTab.value = VibeoTab.CREATE
                        showToast("🎥 Quick Shortcut: Record Reel Studio opened")
                    }
                    "DMS" -> {
                        _selectedTab.value = VibeoTab.HOME
                        openDmsScreen(true)
                        showToast("💬 Quick Shortcut: Direct Messages opened")
                    }
                    "TRENDING" -> {
                        _selectedTab.value = VibeoTab.EXPLORE
                        showToast("🔥 Quick Shortcut: Trending Bharat opened")
                    }
                }
            }
        }
    }

    // --- Scalable AI Recommendation & Smart Music Actions ---

    fun recordTasteSignal(post: PostItem, signal: com.example.data.ai.TasteSignal) {
        val updated = com.example.data.ai.VibeoRecommendationEngine.recordSignal(
            profile = _tasteProfile.value,
            post = post,
            signal = signal
        )
        commitTasteProfile(updated)
    }

    fun recordReelWatchSignal(post: PostItem, watchedSeconds: Long, replayed: Boolean = false) {
        val signal = when {
            replayed -> com.example.data.ai.TasteSignal.REPLAY
            watchedSeconds >= 5L -> com.example.data.ai.TasteSignal.WATCH_COMPLETE
            watchedSeconds in 0L..1L -> com.example.data.ai.TasteSignal.QUICK_SKIP
            else -> return
        }
        recordTasteSignal(post, signal)
    }

    fun recordAudioTaste(songTitle: String, category: String = "") {
        val updated = com.example.data.ai.VibeoRecommendationEngine.recordAudioTaste(
            profile = _tasteProfile.value,
            songTitle = songTitle,
            category = category
        )
        commitTasteProfile(updated)
    }

    fun markPostNotInterested(post: PostItem) {
        val updated = com.example.data.ai.VibeoRecommendationEngine.recordSignal(
            profile = _tasteProfile.value,
            post = post,
            signal = com.example.data.ai.TasteSignal.NOT_INTERESTED
        )
        commitTasteProfile(updated)
        _lastHiddenPostUndoId.value = post.id
        _activeOptionsPost.value = null
        showToast("Post hidden • We'll show fewer like this")
    }

    fun undoNotInterested() {
        val postId = _lastHiddenPostUndoId.value ?: return
        val updated = com.example.data.ai.VibeoRecommendationEngine.removeHiddenPost(_tasteProfile.value, postId)
        commitTasteProfile(updated)
        _lastHiddenPostUndoId.value = null
        showToast("Post restored to your feed")
    }

    fun dismissNotInterestedUndo() {
        _lastHiddenPostUndoId.value = null
    }

    fun requestSmartMusicSuggestions(
        mediaUrl: String,
        caption: String,
        creationMode: String,
        forceRefresh: Boolean = false
    ) {
        val cleanMedia = mediaUrl.trim()
        val cleanCaption = caption.trim()
        val requestKey = "$creationMode|$cleanMedia|$cleanCaption"
        if (!forceRefresh && requestKey == lastMusicSuggestionKey &&
            _aiMusicRecommendationState.value is com.example.data.ai.AiMusicRecommendationUiState.Success
        ) {
            return
        }
        lastMusicSuggestionKey = requestKey
        smartMusicJob?.cancel()
        smartMusicJob = viewModelScope.launch {
            if (!forceRefresh) {
                kotlinx.coroutines.delay(650L)
            }
            _aiMusicRecommendationState.value = com.example.data.ai.AiMusicRecommendationUiState.Loading
            val result = aiService.recommendMusicForCreation(
                mediaUrl = cleanMedia,
                caption = cleanCaption,
                creationMode = creationMode,
                tasteProfile = _tasteProfile.value
            )
            result.onSuccess { successState ->
                _aiMusicRecommendationState.value = successState
            }.onFailure { err ->
                _aiMusicRecommendationState.value = com.example.data.ai.AiMusicRecommendationUiState.Error(
                    err.localizedMessage ?: "AI music suggestion failed. Tap Retry."
                )
            }
        }
    }

    private data class FilterContext(
        val posts: List<PostItem>,
        val filter: HomeFeedFilter,
        val glass: LiquidGlassState,
        val profile: UserProfile,
        val prioritizeFavorites: Boolean
    )

    fun refreshAiTasteInsights() {
        viewModelScope.launch {
            _aiTasteInsightState.value = com.example.data.ai.AiTasteInsightUiState.Loading
            val engaged = allPosts.value.filter { it.isLiked || it.isSaved }.take(10)
            val result = aiService.synthesizeTasteInsights(
                profile = _tasteProfile.value,
                recentEngagedPosts = engaged
            )
            result.onSuccess { insights ->
                val updated = _tasteProfile.value.copy(
                    aiTasteSummary = insights.tasteSummary,
                    aiPreferredTopics = insights.preferredTopics,
                    aiMusicMoods = insights.musicMoods
                )
                commitTasteProfile(updated, immediateCloudSync = true)
                _aiTasteInsightState.value = com.example.data.ai.AiTasteInsightUiState.Success(insights)
                showToast("AI Taste Profile refreshed ✨")
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to refresh AI Taste Profile."
                _aiTasteInsightState.value = com.example.data.ai.AiTasteInsightUiState.Error(msg)
                showToast(msg)
            }
        }
    }

    fun resetRecommendations() {
        val fresh = com.example.data.ai.UserTasteProfile(userId = currentUserId)
        _tasteProfile.value = fresh
        _lastHiddenPostUndoId.value = null
        _aiTasteInsightState.value = com.example.data.ai.AiTasteInsightUiState.Idle
        tasteSyncJob?.cancel()
        viewModelScope.launch {
            tasteRepository.resetCloudProfile(currentUserId)
        }
        showToast("Recommendations & Taste Profile reset ✨")
    }

    private fun commitTasteProfile(
        updated: com.example.data.ai.UserTasteProfile,
        immediateCloudSync: Boolean = false
    ) {
        _tasteProfile.value = updated
        tasteRepository.saveLocalProfile(currentUserId, updated)
        if (!isCloudAuthenticated) return
        tasteSyncJob?.cancel()
        tasteSyncJob = viewModelScope.launch {
            if (!immediateCloudSync) kotlinx.coroutines.delay(1_200L)
            tasteRepository.syncCloudProfile(updated)
        }
    }

    private fun autoTagPublishedPost(post: PostItem) {
        viewModelScope.launch {
            val result = aiService.autoTagPost(
                caption = post.caption,
                mediaUrl = post.mediaUrlList.firstOrNull().orEmpty(),
                audioTitle = post.audioTitle,
                mediaType = post.mediaType
            )
            result.onSuccess { meta ->
                val enriched = post.copy(
                    aiTags = meta.aiTags,
                    aiMood = meta.aiMood,
                    aiMusicVibe = meta.aiMusicVibe,
                    exploreCategory = if (post.exploreCategory == "For You") meta.exploreCategory else post.exploreCategory
                )
                CrossAccountDirectoryStore.saveSharedPost(appContext, enriched)
                _localPosts.value = _localPosts.value.map { if (it.id == post.id) enriched else it }
                if (isCloudAuthenticated) {
                    repository.updatePostAiMetadata(
                        postId = enriched.id,
                        aiTags = enriched.aiTags,
                        aiMood = enriched.aiMood,
                        aiMusicVibe = enriched.aiMusicVibe,
                        exploreCategory = enriched.exploreCategory
                    )
                }
            }.onFailure { err ->
                Log.w(TAG, "Publish-time AI auto-tagging skipped: ${err.message}")
            }
        }
    }

    // Profile Modals & Upgrades
    fun setShowEditProfileModal(show: Boolean) {
        _showEditProfileModal.value = show
    }

    fun saveProfileEdits(
        fullName: String,
        username: String,
        bio: String,
        category: String,
        website: String,
        avatarUrl: String,
        creatorUpiId: String = _localProfile.value.creatorUpiId,
        districtOrTehsil: String = _localProfile.value.districtOrTehsil,
        profileBannerPreset: String = _localProfile.value.profileBannerPreset,
        profileAccentHex: String = _localProfile.value.profileAccentHex,
        vibeAuraMood: String = _localProfile.value.vibeAuraMood,
        noteMusic: String = _localProfile.value.noteMusic,
        pronouns: String = _localProfile.value.pronouns
    ) {
        val oldUsername = _localProfile.value.username
        val cleanHandle = username.trim().removePrefix("@").lowercase().ifBlank { oldUsername }
        val resolvedAvatar = avatarUrl.trim().ifBlank { _localProfile.value.avatarUrl }
        val hasColorSub = _localProfile.value.isPremiumMax
        val safeBannerPreset = if (hasColorSub) {
            profileBannerPreset.ifBlank { _localProfile.value.profileBannerPreset }
        } else {
            "MIDNIGHT_SAPPHIRE"
        }
        val safeAccentHex = if (hasColorSub) {
            profileAccentHex.ifBlank { _localProfile.value.profileAccentHex }
        } else {
            "INSTAGRAM_BLUE"
        }
        val safeVibeMood = if (hasColorSub) {
            vibeAuraMood.ifBlank { _localProfile.value.vibeAuraMood }
        } else {
            "CREATOR_GRIND"
        }
        val updated = _localProfile.value.copy(
            fullName = fullName.trim().ifBlank { cleanHandle },
            username = cleanHandle,
            bio = bio.trim(),
            category = category.trim().ifBlank { "Digital Creator" },
            website = website.trim(),
            avatarUrl = resolvedAvatar,
            creatorUpiId = creatorUpiId.trim(),
            districtOrTehsil = districtOrTehsil.trim().ifBlank { "Satna / Panna" },
            profileBannerPreset = safeBannerPreset,
            profileAccentHex = safeAccentHex,
            vibeAuraMood = safeVibeMood,
            noteMusic = noteMusic.trim(),
            pronouns = pronouns.trim()
        )
        _selectedNearbyDistrict.value = updated.districtOrTehsil
        _localProfile.value = updated
        if (!oldUsername.equals(cleanHandle, ignoreCase = true)) {
            com.example.ui.auth.LocalSessionManager.removeDeviceLoggedHandle(appContext, oldUsername)
            com.example.ui.auth.LocalSessionManager.signInLocalAccount(appContext, cleanHandle)
        }
        saveLocalProfileToPrefs(updated)
        propagateAuthorProfileToContent(oldUsername = oldUsername, updatedProfile = updated)
        if (hasColorSub) {
            val newAccent = AccentColorPreset.fromId(updated.profileAccentHex)
            val glassUpdated = _liquidGlassState.value.copy(accentPreset = newAccent)
            _liquidGlassState.value = glassUpdated
            persistLiquidGlass(glassUpdated)
        }
        refreshCrossAccountData()

        if (isCloudAuthenticated) {
            viewModelScope.launch {
                repository.updateProfileDetails(
                    fullName = updated.fullName,
                    username = cleanHandle,
                    bio = updated.bio,
                    category = updated.category,
                    website = updated.website,
                    avatarUrl = resolvedAvatar
                )
            }
        }
        _showEditProfileModal.value = false
        showToast("Instagram Profile, Customization & DP updated ✨")
    }

    fun setShowQrCodeModal(show: Boolean) {
        _showQrCodeModal.value = show
    }

    fun setShowCreatorInsightsModal(show: Boolean) {
        _showCreatorInsightsModal.value = show
    }

    fun setShowCloseFriendsModal(show: Boolean) {
        _showCloseFriendsModal.value = show
    }

    fun setShowFollowersModalType(type: String?) {
        _showFollowersModalType.value = type
    }

    fun toggleCloseFriendMember(handle: String) {
        val clean = handle.trim().removePrefix("@").lowercase().ifBlank { return }
        val currentSet = userProfile.value.closeFriendsList.toMutableSet()
        if (currentSet.contains(clean)) {
            currentSet.remove(clean)
        } else {
            currentSet.add(clean)
        }
        val csv = currentSet.joinToString(",")
        val updated = _localProfile.value.copy(closeFriendsIds = csv)
        _localProfile.value = updated
        saveLocalProfileToPrefs(updated)

        if (isCloudAuthenticated) {
            viewModelScope.launch {
                repository.updateCloseFriends(csv)
            }
        }
    }

    fun addStoryHighlight(title: String, emoji: String, coverUrl: String) {
        val newAlbum = StoryHighlightAlbum(
            id = "hl_${System.currentTimeMillis()}",
            title = if (emoji.isNotBlank()) "$title $emoji" else title,
            emoji = emoji,
            coverUrl = coverUrl,
            storyCount = 1
        )
        val updatedList = _highlights.value + newAlbum
        _highlights.value = updatedList
        saveHighlightsToPrefs(updatedList)

        val profile = userProfile.value
        val highlightStory = StoryItem(
            id = "story_${newAlbum.id}",
            userId = currentUserId,
            creatorUsername = profile.username,
            creatorAvatar = profile.avatarUrl,
            isCreatorVerified = profile.isVerified,
            creatorPremiumTier = profile.premiumTier,
            creatorBannerPreset = profile.profileBannerPreset,
            mediaUrl = coverUrl,
            caption = newAlbum.title,
            musicTag = "Original Audio • ${profile.username}",
            filterPreset = "Original",
            isCloseFriends = false
        )
        CrossAccountDirectoryStore.saveSharedStory(appContext, highlightStory)
        _localStories.value = CrossAccountDirectoryStore.getAllSharedStories(appContext)
        syncStoryToCloud(highlightStory)

        startUploadProgressTracker(
            modeLabel = "Highlight",
            previewUrl = coverUrl,
            finalMessage = "100% Uploaded! Highlight \"$title\" Saved ✨"
        )
        showToast("Added \"$title\" to Story Highlights")
    }

    // --- Multi-Language Localization (English | Hindi | Hinglish) & 3-Step Onboarding Wizard ---

    private val _appLanguage = MutableStateFlow(
        com.example.ui.components.VibeoAppLanguage.fromCode(
            prefs.getString("app_language_code", "EN") ?: "EN"
        )
    )
    val appLanguage: StateFlow<com.example.ui.components.VibeoAppLanguage> = _appLanguage.asStateFlow()

    private val _showOnboardingWizard = MutableStateFlow(false)
    val showOnboardingWizard: StateFlow<Boolean> = _showOnboardingWizard.asStateFlow()

    fun updateAppLanguage(language: com.example.ui.components.VibeoAppLanguage) {
        _appLanguage.value = language
        prefs.edit().putString("app_language_code", language.code).apply()
        val msg = when (language) {
            com.example.ui.components.VibeoAppLanguage.HINDI -> "भाषा बदलकर हिंदी (Hindi) कर दी गई है ✨"
            com.example.ui.components.VibeoAppLanguage.HINGLISH -> "App language Hinglish (Desi Vibe) set ho gayi hai 🔥"
            com.example.ui.components.VibeoAppLanguage.ENGLISH -> "App language switched to English ✨"
        }
        showToast(msg)
    }

    fun openOnboardingWizard(open: Boolean = true) {
        _showOnboardingWizard.value = open
    }

    fun completeOnboardingWizard(
        language: com.example.ui.components.VibeoAppLanguage,
        district: String,
        selectedInterests: List<String>
    ) {
        _appLanguage.value = language
        val cleanDistrict = district.trim().ifBlank { _localProfile.value.districtOrTehsil.ifBlank { "Satna / Panna" } }
        val updatedProfile = _localProfile.value.copy(districtOrTehsil = cleanDistrict)
        _localProfile.value = updatedProfile
        _selectedNearbyDistrict.value = cleanDistrict
        saveLocalProfileToPrefs(updatedProfile)
        prefs.edit()
            .putString("app_language_code", language.code)
            .putBoolean("onboarding_completed_v1", true)
            .apply()

        if (selectedInterests.isNotEmpty()) {
            val currentTaste = _tasteProfile.value
            val updatedWeights = currentTaste.topicWeights.toMutableMap()
            selectedInterests.forEach { topic ->
                updatedWeights[topic] = (updatedWeights[topic] ?: 1.0) + 3.5
            }
            val updatedTaste = currentTaste.copy(
                topicWeights = updatedWeights,
                aiPreferredTopics = (selectedInterests + currentTaste.aiPreferredTopics).distinct().take(8)
            )
            commitTasteProfile(updatedTaste, immediateCloudSync = true)
        }
        _showOnboardingWizard.value = false
        showToast("Welcome to Vibeo Max! Feed personalized for $cleanDistrict (${language.displayName}) 🚀")
    }

    // --- Persistent Poll Voting (Reels Poll Sticker & Feed Post Polls) ---

    private val _pollVotesByPostId = MutableStateFlow<Map<String, String>>(loadPersistedPollVotes())
    val pollVotesByPostId: StateFlow<Map<String, String>> = _pollVotesByPostId.asStateFlow()

    private fun loadPersistedPollVotes(): Map<String, String> {
        val raw = prefs.getString("persisted_poll_votes_csv", "") ?: ""
        if (raw.isBlank()) return emptyMap()
        return raw.split("|").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parts[0] to parts[1]
            } else null
        }.toMap()
    }

    fun voteReelOrPostPoll(post: PostItem, optionKey: String) {
        val cleanOpt = optionKey.trim().uppercase().takeIf { it == "A" || it == "B" } ?: return
        val updatedMap = _pollVotesByPostId.value.toMutableMap().apply {
            put(post.id, cleanOpt)
        }
        _pollVotesByPostId.value = updatedMap
        val serialized = updatedMap.entries.joinToString("|") { "${it.key}:${it.value}" }
        prefs.edit().putString("persisted_poll_votes_csv", serialized).apply()
        recordTasteSignal(post, com.example.data.ai.TasteSignal.LIKE)

        if (isCloudAuthenticated) {
            viewModelScope.launch {
                runCatching {
                    appContext.vibeoFirestore()
                        .collection("shared_posts")
                        .document(post.id)
                        .collection("poll_votes")
                        .document(currentUserId)
                        .set(
                            mapOf(
                                "postId" to post.id,
                                "voterUid" to currentUserId,
                                "voterUsername" to _localProfile.value.username,
                                "optionKey" to cleanOpt,
                                "votedAtMs" to System.currentTimeMillis()
                            )
                        )
                        .await()
                }
            }
        }
        showToast("Poll vote ($cleanOpt) saved & synced 📊")
    }

    // --- Infinite Scroll Cursor Pagination (startAfterDocument / Load More) ---

    private var lastPostPageCursor: com.google.firebase.firestore.DocumentSnapshot? = null
    private val _hasMoreCloudPosts = MutableStateFlow(true)
    val hasMoreCloudPosts: StateFlow<Boolean> = _hasMoreCloudPosts.asStateFlow()

    private val _isLoadingMorePosts = MutableStateFlow(false)
    val isLoadingMorePosts: StateFlow<Boolean> = _isLoadingMorePosts.asStateFlow()

    private val _isLoadingOlderMessages = MutableStateFlow(false)
    val isLoadingOlderMessages: StateFlow<Boolean> = _isLoadingOlderMessages.asStateFlow()

    fun loadMoreFeedPosts(pageSize: Long = 15L) {
        if (_isLoadingMorePosts.value) return
        _isLoadingMorePosts.value = true
        viewModelScope.launch {
            try {
                if (isCloudAuthenticated) {
                    val pageResult = postRepository.loadPostsPage(
                        pageSize = pageSize,
                        lastVisible = lastPostPageCursor
                    )
                    pageResult.onSuccess { paginated ->
                        if (paginated.lastSnapshot != null) {
                            lastPostPageCursor = paginated.lastSnapshot
                        }
                        _hasMoreCloudPosts.value = paginated.hasMore
                        if (paginated.posts.isNotEmpty()) {
                            paginated.posts.forEach { cloudPost ->
                                CrossAccountDirectoryStore.saveSharedPost(appContext, cloudPost)
                            }
                            _localPosts.value = CrossAccountDirectoryStore.getAllSharedPosts(
                                appContext,
                                _localProfile.value.username
                            )
                            showToast("Loaded ${paginated.posts.size} more posts from cloud ✨")
                        } else {
                            _hasMoreCloudPosts.value = false
                            showToast("You're all caught up on cloud posts ✓")
                        }
                    }.onFailure {
                        _hasMoreCloudPosts.value = false
                    }
                } else {
                    refreshCrossAccountData()
                    _hasMoreCloudPosts.value = false
                    showToast("Feed refreshed • All local & cached posts loaded ✓")
                }
            } finally {
                _isLoadingMorePosts.value = false
            }
        }
    }

    fun loadOlderChatMessages(threadId: String = _activeChatThreadId.value.orEmpty()) {
        val cleanThread = threadId.trim().ifBlank { return }
        if (_isLoadingOlderMessages.value) return
        _isLoadingOlderMessages.value = true
        viewModelScope.launch {
            try {
                if (isCloudAuthenticated) {
                    val currentMessages = _localMessages.value.filter { it.threadId == cleanThread }
                    val oldestTimestamp = currentMessages.mapNotNull { it.createdAt }.minByOrNull { it.seconds }
                    val res = messageRepository.loadOlderMessages(
                        threadId = cleanThread,
                        beforeTimestamp = oldestTimestamp,
                        pageSize = 30L
                    )
                    res.onSuccess { olderList ->
                        if (olderList.isNotEmpty()) {
                            olderList.forEach { msg ->
                                CrossAccountDirectoryStore.appendCrossMessage(appContext, msg)
                            }
                            _localMessages.value = CrossAccountDirectoryStore.getMessagesForAccount(
                                appContext,
                                _localProfile.value.username
                            )
                            showToast("Loaded ${olderList.size} older messages 💬")
                        } else {
                            showToast("Reached the beginning of this conversation ✓")
                        }
                    }.onFailure {
                        showToast("Could not load older cloud messages")
                    }
                } else {
                    _localMessages.value = CrossAccountDirectoryStore.getMessagesForAccount(
                        appContext,
                        _localProfile.value.username
                    )
                    showToast("Reached the beginning of local chat history ✓")
                }
            } finally {
                _isLoadingOlderMessages.value = false
            }
        }
    }

    // --- Flagship OS Platform Features: External Share Target, Biometric Vault & Background Upload Queue ---

    private val _pendingExternalShare = MutableStateFlow<com.example.notifications.VibeoDeepLink.ExternalShare?>(null)
    val pendingExternalShare: StateFlow<com.example.notifications.VibeoDeepLink.ExternalShare?> = _pendingExternalShare.asStateFlow()

    private val _preselectedStudioMediaCsv = MutableStateFlow("")
    val preselectedStudioMediaCsv: StateFlow<String> = _preselectedStudioMediaCsv.asStateFlow()

    private val _preselectedStudioCaption = MutableStateFlow("")
    val preselectedStudioCaption: StateFlow<String> = _preselectedStudioCaption.asStateFlow()

    private val _preselectedStudioMode = MutableStateFlow("")
    val preselectedStudioMode: StateFlow<String> = _preselectedStudioMode.asStateFlow()

    val queuedBackgroundUploads: StateFlow<List<com.example.ui.components.QueuedUploadItem>>
        get() = com.example.ui.components.VibeoBackgroundUploadQueue.queuedItemsFlow

    val isNetworkOnline: StateFlow<Boolean>
        get() = com.example.ui.components.VibeoBackgroundUploadQueue.isNetworkOnlineFlow

    init {
        com.example.ui.components.VibeoBackgroundUploadQueue.init(
            context = appContext,
            onAutoFlushTriggered = { flushQueuedBackgroundUploads() }
        )
    }

    fun dismissPendingExternalShare() {
        _pendingExternalShare.value = null
    }

    fun importExternalShareToStudio(
        mode: String,
        mediaUrisCsv: String,
        caption: String
    ) {
        _pendingExternalShare.value = null
        _preselectedStudioMode.value = mode.uppercase().ifBlank { "REEL" }
        _preselectedStudioMediaCsv.value = mediaUrisCsv.trim()
        _preselectedStudioCaption.value = caption.trim()
        _selectedTab.value = VibeoTab.CREATE
        showToast("📥 Shared content loaded into $mode Studio ✨")
    }

    fun consumeStudioExternalImport() {
        _preselectedStudioMediaCsv.value = ""
        _preselectedStudioCaption.value = ""
        _preselectedStudioMode.value = ""
    }

    fun shareExternalContentToDm(mediaUrisCsv: String, text: String) {
        _pendingExternalShare.value = null
        val peers = _registeredAccounts.value.filter {
            !it.username.equals(_localProfile.value.username, ignoreCase = true)
        }
        val targetPeer = peers.firstOrNull()
        if (targetPeer != null) {
            val threadId = CrossAccountDirectoryStore.canonicalThreadId(
                _localProfile.value.username,
                targetPeer.username
            )
            sendChatMessage(
                threadId = threadId,
                peerUsername = targetPeer.username,
                peerFullName = targetPeer.fullName,
                peerAvatar = targetPeer.avatarUrl,
                text = text.ifBlank { "Shared media with you via Vibeo Max 📥" },
                mediaUrl = mediaUrisCsv.split("|", ",").firstOrNull()?.trim().orEmpty()
            )
            openDmsScreen(true)
            openChatThread(threadId)
            showToast("💬 Shared directly to @${targetPeer.username}")
        } else {
            openDmsScreen(true)
            showToast("💬 Open a conversation to forward shared content")
        }
    }

    fun unlockSecretSpaceWithBiometric(): Boolean {
        _isSecretSpaceUnlocked.value = true
        _showSecretSpacePinDialog.value = false
        _showDmsScreen.value = true
        showToast("🫆 Biometric Verified • Secret Space Vault Unlocked!")
        return true
    }

    fun enqueueBackgroundUpload(
        mode: String,
        mediaUrl: String,
        caption: String,
        location: String = "Mumbai, India",
        audioTitle: String = "",
        filterPreset: String = "Original",
        districtOrTehsil: String = _localProfile.value.districtOrTehsil.ifBlank { "Satna / Panna" },
        isCloseFriendsStory: Boolean = false
    ) {
        _pendingExternalShare.value = null
        val cleanMedia = mediaUrl.trim().ifBlank {
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
        }
        val item = com.example.ui.components.QueuedUploadItem(
            mode = mode.uppercase().ifBlank { "REEL" },
            mediaUrl = cleanMedia,
            caption = caption.trim().ifBlank { "Queued via Vibeo Max Background Sync ⚡" },
            location = location,
            audioTitle = audioTitle,
            filterPreset = filterPreset,
            districtOrTehsil = districtOrTehsil,
            isCloseFriendsStory = isCloseFriendsStory,
            status = "QUEUED"
        )
        com.example.ui.components.VibeoBackgroundUploadQueue.enqueueUpload(appContext, item)
        showToast("📥 Saved to Background Upload Queue • Will auto-sync when online")
    }

    fun removeQueuedBackgroundUpload(id: String) {
        com.example.ui.components.VibeoBackgroundUploadQueue.removeQueuedUpload(appContext, id)
        showToast("Removed item from upload queue")
    }

    fun flushQueuedBackgroundUploads() {
        val currentQueue = com.example.ui.components.VibeoBackgroundUploadQueue.queuedItemsFlow.value
        if (currentQueue.isEmpty()) return
        viewModelScope.launch {
            for (item in currentQueue) {
                com.example.ui.components.VibeoBackgroundUploadQueue.updateItemStatus(
                    context = appContext,
                    id = item.id,
                    newStatus = "SYNCING",
                    incrementRetry = true
                )
                publishFromCreateStudio(
                    mode = item.mode,
                    mediaUrl = item.mediaUrl,
                    caption = item.caption,
                    location = item.location,
                    audioTitle = item.audioTitle,
                    filterPreset = item.filterPreset,
                    brightness = 0f,
                    contrast = 1f,
                    saturation = 1f,
                    vignette = 0.08f,
                    isCloseFriendsStory = item.isCloseFriendsStory,
                    districtOrTehsil = item.districtOrTehsil
                )
                delay(350L)
                com.example.ui.components.VibeoBackgroundUploadQueue.removeQueuedUpload(appContext, item.id)
            }
            showToast("✅ All queued background uploads synced live!")
        }
    }

    override fun onCleared() {
        super.onCleared()
        incomingCallsJob?.cancel()
        activeCallRoomJob?.cancel()
        cloudStoriesJob?.cancel()
        cloudOwnPostsJob?.cancel()
        cloudMessagesJob?.cancel()
        cloudNotificationsJob?.cancel()
        conversationMetaJob?.cancel()
        uploadProgressJob?.cancel()
        toastDismissJob?.cancel()
        safetyPrivacyCoordinator.stopObserving()
        callSessionCoordinator.resetToIdle()
        com.example.ui.components.RealMusicSynthesizer.stop()
        activeCallRoomListener?.remove()
        activeCallRoomListener = null
        webRtcCallManager.release()
        cloudListeners.forEach { listener ->
            try {
                listener.remove()
            } catch (_: Exception) {}
        }
        cloudListeners.clear()
    }

    companion object {
        private const val TAG = "VibeoMaxVM"

        fun factory(currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                VibeoMaxViewModel(app.applicationContext, VibeoMaxRepository(app.vibeoFirestore()), currentUserId)
            }
        }
    }
}
