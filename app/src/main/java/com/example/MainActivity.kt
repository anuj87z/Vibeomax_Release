package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.notifications.VibeoDeepLink
import com.example.notifications.VibeoNotificationManager
import com.example.security.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.LocalSessionManager
import com.example.ui.auth.signOutVibeo
import com.example.ui.components.VibeoBottomNavigationBar
import com.example.ui.components.VibeoTopHeaderBar
import com.example.ui.navigation.VibeoGlobalModalsHost
import com.example.ui.navigation.VibeoMaxNavGraph
import com.example.ui.navigation.VibeoNavRoutes
import com.example.ui.navigation.navigateSingleTopToTab
import com.example.ui.theme.IosLiquidAuroraBackground
import com.example.ui.theme.LocalBottomDockClearance
import com.example.ui.theme.UiPerformanceMode
import com.example.ui.theme.VibeoMaxTheme
import com.example.ui.viewmodel.VibeoMaxViewModel
import com.example.ui.viewmodel.VibeoTab
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private val pendingDeepLinkState = mutableStateOf<VibeoDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        VibeoNotificationManager.ensureChannelsCreated(applicationContext)
        com.example.ui.components.VibeoPipController.init(applicationContext)
        com.example.ui.components.VibeoAppShortcutsManager.registerDynamicShortcuts(applicationContext)
        com.example.ui.components.VibeoVideoDiskCacheEngine.refreshCacheStats(applicationContext)
        pendingDeepLinkState.value = VibeoNotificationManager.parseDeepLink(intent)
        coil.Coil.setImageLoader {
            coil.ImageLoader.Builder(applicationContext)
                .memoryCache {
                    coil.memory.MemoryCache.Builder(applicationContext)
                        .maxSizePercent(0.25)
                        .build()
                }
                .diskCache {
                    coil.disk.DiskCache.Builder()
                        .directory(applicationContext.cacheDir.resolve("vibeo_image_cache"))
                        .maxSizeBytes(64L * 1024L * 1024L)
                        .build()
                }
                .allowHardware(true)
                .allowRgb565(true)
                .respectCacheHeaders(false)
                .crossfade(false)
                .build()
        }
        LocalSessionManager.init(applicationContext)
        setContent {
            VibeoMaxRootApp(
                pendingDeepLink = pendingDeepLinkState.value,
                onDeepLinkConsumed = { pendingDeepLinkState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkState.value = VibeoNotificationManager.parseDeepLink(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (com.example.ui.components.VibeoPipController.autoPipEnabledFlow.value &&
            com.example.ui.components.VibeoPlaybackCoordinator.activeVideoOwnerId.value != null
        ) {
            com.example.ui.components.VibeoPipController.enterPipMode(this, 9, 16)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: android.content.res.Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        com.example.ui.components.VibeoPipController.onSystemPipModeChanged(isInPictureInPictureMode)
    }
}

@Composable
fun VibeoMaxRootApp(
    pendingDeepLink: VibeoDeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    var currentFirebaseUid by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }
    val localUsername by LocalSessionManager.localUsernameFlow.collectAsStateWithLifecycle()
    val isOfflinePreview by LocalSessionManager.isOfflinePreviewFlow.collectAsStateWithLifecycle()
    val isCustomizingGoogleProfile by LocalSessionManager.isCustomizingProfileFlow.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentFirebaseUid = firebaseAuth.currentUser?.uid
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val effectiveUserId = when {
        isCustomizingGoogleProfile -> null
        !currentFirebaseUid.isNullOrBlank() -> currentFirebaseUid
        isOfflinePreview && !localUsername.isNullOrBlank() -> "offline_${localUsername!!.lowercase()}"
        else -> null
    }

    if (effectiveUserId == null) {
        VibeoMaxTheme {
            AuthScreen(
                onAuthSuccess = {
                    currentFirebaseUid = Firebase.auth.currentUser?.uid
                }
            )
        }
    } else {
        key(effectiveUserId) {
            VibeoAuthenticatedShell(
                userId = effectiveUserId,
                pendingDeepLink = pendingDeepLink,
                onDeepLinkConsumed = onDeepLinkConsumed
            )
        }
    }
}

@Composable
fun VibeoAuthenticatedShell(
    userId: String,
    pendingDeepLink: VibeoDeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val navController = rememberNavController()

    val viewModel: VibeoMaxViewModel = viewModel(
        key = "vm_$userId",
        factory = VibeoMaxViewModel.factory(userId)
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission outcome is handled gracefully by VibeoNotificationManager before posting.
    }

    LaunchedEffect(userId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(pendingDeepLink) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        viewModel.handleExternalDeepLink(link)
        when (link) {
            is VibeoDeepLink.Chat -> navController.navigate(VibeoNavRoutes.DMS) { launchSingleTop = true }
            is VibeoDeepLink.Profile -> if (link.username.isBlank()) navController.navigateSingleTopToTab(VibeoTab.PROFILE)
            is VibeoDeepLink.Post,
            is VibeoDeepLink.IncomingCall,
            VibeoDeepLink.Notifications -> navController.navigateSingleTopToTab(VibeoTab.HOME)
            is VibeoDeepLink.AppShortcut -> {
                when (link.targetAction.uppercase()) {
                    "RECORD_REEL" -> navController.navigateSingleTopToTab(VibeoTab.CREATE)
                    "DMS" -> navController.navigate(VibeoNavRoutes.DMS) { launchSingleTop = true }
                    "TRENDING" -> navController.navigateSingleTopToTab(VibeoTab.EXPLORE)
                    else -> navController.navigateSingleTopToTab(VibeoTab.HOME)
                }
            }
            is VibeoDeepLink.ExternalShare -> {
                // External share modal is displayed by VibeoGlobalModalsHost over the current destination
            }
        }
        onDeepLinkConsumed()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: VibeoNavRoutes.HOME

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val homeFeedFilter by viewModel.homeFeedFilter.collectAsStateWithLifecycle()
    val liquidGlassState by viewModel.liquidGlassState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val hasUnreadNotifications by viewModel.hasUnreadNotifications.collectAsStateWithLifecycle()
    val activeChatThreadId by viewModel.activeChatThreadId.collectAsStateWithLifecycle()
    val viewedPeerProfile by viewModel.viewedPeerProfile.collectAsStateWithLifecycle()
    val activeStoryIndex by viewModel.activeStoryIndex.collectAsStateWithLifecycle()
    val activeCallState by viewModel.activeCallState.collectAsStateWithLifecycle()
    val isInPipMode by com.example.ui.components.VibeoPipController.isInPipModeFlow.collectAsStateWithLifecycle()

    // Keep ViewModel selectedTab and overlay flags in sync with NavController route changes
    LaunchedEffect(currentRoute) {
        VibeoNavRoutes.toTabOrNull(currentRoute)?.let { tab ->
            if (selectedTab != tab) {
                viewModel.selectTab(tab)
            }
        }
        if (currentRoute != VibeoNavRoutes.DMS) {
            viewModel.openDmsScreen(false)
        }
        if (currentRoute != VibeoNavRoutes.SETTINGS) {
            viewModel.openInstagramSettings(false)
        }
    }

    // Back stack handling for Peer Profile inspection and non-home tabs
    val canInterceptBack = viewedPeerProfile != null ||
        (currentRoute == VibeoNavRoutes.DMS && activeChatThreadId != null) ||
        (currentRoute != VibeoNavRoutes.HOME &&
            currentRoute != VibeoNavRoutes.DMS &&
            currentRoute != VibeoNavRoutes.SETTINGS &&
            activeStoryIndex == null &&
            activeCallState == null)

    BackHandler(enabled = canInterceptBack) {
        when {
            viewedPeerProfile != null -> viewModel.openPeerProfileSheet(null)
            currentRoute == VibeoNavRoutes.DMS && activeChatThreadId != null -> viewModel.openChatThread(null)
            else -> {
                viewModel.selectTab(VibeoTab.HOME)
                navController.navigateSingleTopToTab(VibeoTab.HOME)
            }
        }
    }

    val isTopHeaderVisible = currentRoute == VibeoNavRoutes.HOME && viewedPeerProfile == null && !isInPipMode
    val isBottomNavVisible = currentRoute != VibeoNavRoutes.DMS &&
        currentRoute != VibeoNavRoutes.SETTINGS &&
        viewedPeerProfile == null &&
        !isInPipMode
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomDockHeight = if (liquidGlassState.performanceMode == UiPerformanceMode.LITE) 52.dp else 80.dp
    val bottomDockClearance = if (isBottomNavVisible) bottomDockHeight + navBarBottomPadding else navBarBottomPadding

    VibeoMaxTheme(liquidGlassState = liquidGlassState) {
        CompositionLocalProvider(LocalBottomDockClearance provides bottomDockClearance) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                IosLiquidAuroraBackground(
                    modifier = Modifier.fillMaxSize(),
                    primaryOrbColor = liquidGlassState.accentColor,
                    secondaryOrbColor = liquidGlassState.secondaryAccentColor
                )

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        val unreadDms = messages.count {
                            !it.isSeen && !it.senderUsername.equals(userProfile.username, ignoreCase = true)
                        }
                        VibeoTopHeaderBar(
                            visible = isTopHeaderVisible,
                            currentFilter = homeFeedFilter,
                            hasUnreadNotifications = hasUnreadNotifications,
                            unreadDmCount = unreadDms,
                            onSelectFilter = viewModel::setHomeFeedFilter,
                            onOpenSettingsAndTheme = {
                                viewModel.openInstagramSettings(true)
                                navController.navigate(VibeoNavRoutes.SETTINGS) { launchSingleTop = true }
                            },
                            onOpenNotifications = { viewModel.openNotificationsSheet(true) },
                            onOpenDms = {
                                viewModel.openDmsScreen(true)
                                navController.navigate(VibeoNavRoutes.DMS) { launchSingleTop = true }
                            },
                            onLongPressSecretSpace = { viewModel.openSecretSpaceGesture() },
                            onToggleGhostFocusMode = viewModel::toggleGhostFocusMode,
                            onToggleDiwaliTheme = viewModel::toggleDiwaliFestiveMode
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = if (isTopHeaderVisible) innerPadding.calculateTopPadding() else 0.dp
                            )
                    ) {
                        VibeoMaxNavGraph(
                            navController = navController,
                            viewModel = viewModel,
                            onSignOut = {
                                signOutVibeo(context, credentialManager, {}, scope)
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (isBottomNavVisible) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                            ) {
                                VibeoBottomNavigationBar(
                                    selectedTab = selectedTab,
                                    userAvatarUrl = userProfile.avatarUrl,
                                    hasActiveStory = stories.any {
                                        it.creatorUsername.equals(userProfile.username, ignoreCase = true)
                                    },
                                    onSelectTab = { tab ->
                                        viewModel.selectTab(tab)
                                        navController.navigateSingleTopToTab(tab)
                                    }
                                )
                            }
                        }
                    }
                }

                VibeoGlobalModalsHost(viewModel = viewModel)
            }
        }
    }
}
