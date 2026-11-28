package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.LocalMediaPlaybackActive
import com.example.ui.components.VibeoPlaybackCoordinator
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.ColorGraderEngine
import com.example.ui.theme.LocalBottomDockClearance
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.VerifiedBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Minimalist Authentic Instagram Creation Studio (New Post • New Reel • New Story)
 * - Step 1: Clean Top Header, Edge-to-Edge Live Preview with Floating Minimal Pills,
 *   "Recents ▾" Bar with Sleek Monochrome Capsules, 3-Column Gallery Grid, and
 *   Instagram Capsule Mode Switcher (POST | REEL | STORY).
 * - Step 2: Clean Instagram "New post / New reel / New story" Share Screen with
 *   Cover Thumbnail + Caption Input, Hairline-Divided Setting Rows, and Full-Width Share CTA.
 */
@Composable
fun CreateStudioScreen(
    preselectedAudioTag: String = "",
    onPublish: (
        mode: String,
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
        pollQuestion: String,
        pollOptionA: String,
        pollOptionB: String,
        questionStickerPrompt: String,
        taggedUsers: String,
        collaboratorUsername: String,
        isPinned: Boolean,
        voiceoverAudioUrl: String,
        musicVolume: Float,
        voiceoverVolume: Float,
        districtOrTehsil: String
    ) -> Unit,
    aiMusicState: com.example.data.ai.AiMusicRecommendationUiState = com.example.data.ai.AiMusicRecommendationUiState.Idle,
    onRequestAiMusicSuggestions: (mediaUrl: String, caption: String, mode: String, forceRefresh: Boolean) -> Unit = { _, _, _, _ -> },
    onAudioSelectedTaste: (songTitle: String, category: String) -> Unit = { _, _ -> },
    preselectedMediaCsv: String = "",
    preselectedCaption: String = "",
    preselectedMode: String = "",
    onConsumeExternalImport: () -> Unit = {},
    onQueueOfflineUpload: (
        mode: String,
        mediaUrl: String,
        caption: String,
        location: String,
        audioTitle: String,
        filterPreset: String,
        districtOrTehsil: String,
        isCloseFriendsStory: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()

    var selectedMode by remember { mutableStateOf("REEL") } // POST, REEL, STORY
    var studioStep by remember { mutableIntStateOf(1) } // 1 = Gallery & Preview, 2 = Share Details
    var activeToolPanel by remember { mutableStateOf("NONE") } // NONE, DUAL_AUDIO, TEXT, FILTERS, ADJUST, STICKERS
    var showFullMusicPicker by remember { mutableStateOf(false) }
    var showCameraXRecorderModal by remember { mutableStateOf(false) }

    // Expandable inline editors on Step 2 Share screen
    var showTagPeopleField by remember { mutableStateOf(false) }
    var showLocationField by remember { mutableStateOf(false) }
    var showCollaboratorField by remember { mutableStateOf(false) }

    // Live 0%..100% Media Loading / Preparation Progress State
    var isPreparingMedia by remember { mutableStateOf(false) }
    var mediaPrepProgress by remember { mutableIntStateOf(100) }
    var mediaPrepLabel by remember { mutableStateOf("Ready to share") }

    val studioMediaTemplates = remember {
        listOf(
            Triple("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4", "Cyber Blaze", "0:15"),
            Triple("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4", "Ocean Drone", "0:20"),
            Triple("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4", "Night Festival", "0:15"),
            Triple("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4", "Sunset Skyline", "0:15"),
            Triple("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WeAreGoingOnBullrun.mp4", "Street Drift", "0:30"),
            Triple("https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=1080&auto=format&fit=crop&q=80", "Midnight Concert", ""),
            Triple("https://images.unsplash.com/photo-1509198397868-475647b2a1e5?w=1080&auto=format&fit=crop&q=80", "Neon Studio", ""),
            Triple("https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=1080&auto=format&fit=crop&q=80", "City Lights", ""),
            Triple("https://images.unsplash.com/photo-1524492412937-b28074a5d7da?w=1080&auto=format&fit=crop&q=80", "Royal Heritage", "")
        )
    }

    var selectedMediaUrls by remember { mutableStateOf(listOf(studioMediaTemplates.first().first)) }

    if (studioStep == 2) {
        BackHandler { studioStep = 1 }
    }

    val handleIncomingVideoUri: (Uri) -> Unit = { uri ->
        if (selectedMode == "POST") {
            selectedMode = "REEL"
        }
        selectedMediaUrls = listOf(uri.toString())
        scope.launch {
            isPreparingMedia = true
            mediaPrepProgress = 8
            mediaPrepLabel = "Loading video..."
            val persistedVideoUrl = withContext(Dispatchers.IO) {
                com.example.ui.components.InstagramImageProcessor.persistVideoUri(
                    context = context,
                    sourceUri = uri,
                    onProgress = { pct ->
                        mediaPrepProgress = pct
                        mediaPrepLabel = "Optimizing video ($pct%)"
                    }
                )
            }
            selectedMediaUrls = listOf(persistedVideoUrl)
            mediaPrepProgress = 100
            mediaPrepLabel = "Ready to share"
            delay(250)
            isPreparingMedia = false
        }
    }

    val recordOrGenerateStudioVideo: (String, String) -> Unit = { clipKey, labelText ->
        if (selectedMode == "POST") {
            selectedMode = "REEL"
        }
        scope.launch {
            isPreparingMedia = true
            mediaPrepProgress = 10
            mediaPrepLabel = "Recording $labelText..."
            val localVideoUri = withContext(Dispatchers.IO) {
                com.example.ui.components.InstagramImageProcessor.createStudioLiveVideoClip(
                    context = context,
                    clipKey = clipKey,
                    onProgress = { pct ->
                        mediaPrepProgress = pct
                        mediaPrepLabel = "Encoding clip ($pct%)"
                    }
                )
            }
            selectedMediaUrls = listOf(localVideoUri)
            mediaPrepProgress = 100
            mediaPrepLabel = "Ready to share"
            delay(250)
            isPreparingMedia = false
        }
    }

    val optimizeAndMuxSelectedVideo: (String, Float, Float, Float, String) -> Unit = { filterName, br, ct, sat, _ ->
        val currentUrl = selectedMediaUrls.firstOrNull().orEmpty()
        if (currentUrl.isNotBlank()) {
            scope.launch {
                isPreparingMedia = true
                mediaPrepProgress = 10
                mediaPrepLabel = "Remuxing & grading MP4..."
                val exportedUriStr = withContext(Dispatchers.IO) {
                    val localFile = when {
                        currentUrl.startsWith("file://") -> java.io.File(Uri.parse(currentUrl).path ?: "")
                        currentUrl.startsWith("/") -> java.io.File(currentUrl)
                        else -> null
                    }
                    if (localFile != null && localFile.exists()) {
                        com.example.ui.components.VibeoVideoProcessorEngine.optimizeAndExportVideoFile(
                            context = context,
                            sourcePath = localFile.absolutePath,
                            filterPreset = filterName,
                            brightness = br,
                            contrast = ct,
                            saturation = sat,
                            onProgress = { pct ->
                                mediaPrepProgress = pct
                                mediaPrepLabel = "Remuxing H.264 MP4 ($pct%)"
                            }
                        )
                    } else {
                        val rawUriStr = com.example.ui.components.InstagramImageProcessor.createStudioLiveVideoClip(
                            context = context,
                            clipKey = "graded_studio",
                            onProgress = { pct ->
                                mediaPrepProgress = (pct * 0.5f).toInt()
                                mediaPrepLabel = "Preparing H.264 source ($pct%)"
                            }
                        )
                        com.example.ui.components.VibeoVideoProcessorEngine.optimizeAndExportVideoFile(
                            context = context,
                            sourcePath = rawUriStr,
                            filterPreset = filterName,
                            brightness = br,
                            contrast = ct,
                            saturation = sat,
                            onProgress = { pct ->
                                mediaPrepProgress = 50 + (pct / 2)
                                mediaPrepLabel = "Remuxing H.264 MP4 ($pct%)"
                            }
                        )
                    }
                }
                if (exportedUriStr.isNotBlank()) {
                    if (selectedMode == "POST") selectedMode = "REEL"
                    selectedMediaUrls = listOf(exportedUriStr)
                }
                mediaPrepProgress = 100
                mediaPrepLabel = "H.264 MP4 + Cover Ready"
                delay(300)
                isPreparingMedia = false
            }
        }
    }

    val photoGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            selectedMediaUrls = uris.map { it.toString() }
            scope.launch {
                isPreparingMedia = true
                mediaPrepProgress = 8
                mediaPrepLabel = "Loading photo..."
                val total = uris.size.coerceAtLeast(1)
                val processed = withContext(Dispatchers.IO) {
                    uris.mapIndexed { idx, uri ->
                        com.example.ui.components.InstagramImageProcessor.optimizeImageUri(
                            context = context,
                            sourceUri = uri,
                            maxDimension = 1080,
                            jpegQuality = 90,
                            isExtreme480pSaver = glass.dataSaverMode,
                            onProgress = { itemPct ->
                                val overall = (((idx * 100) + itemPct) / total).coerceIn(10, 99)
                                mediaPrepProgress = overall
                                mediaPrepLabel = "Optimizing photo ($overall%)"
                            }
                        )
                    }
                }
                selectedMediaUrls = processed
                mediaPrepProgress = 100
                mediaPrepLabel = "Ready to share"
                delay(250)
                isPreparingMedia = false
            }
        }
    }

    val videoGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            handleIncomingVideoUri(uri)
        }
    }

    val fallbackVideoDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            handleIncomingVideoUri(uri)
        }
    }

    val multiGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            selectedMediaUrls = uris.map { it.toString() }
            scope.launch {
                isPreparingMedia = true
                mediaPrepProgress = 6
                mediaPrepLabel = "Loading media..."
                val total = uris.size.coerceAtLeast(1)
                var hasAnyVideo = false
                val processed = withContext(Dispatchers.IO) {
                    uris.mapIndexed { idx, uri ->
                        val mime = try { context.contentResolver.getType(uri) ?: "" } catch (_: Exception) { "" }
                        val isVid = mime.startsWith("video/") ||
                            com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(uri.toString())
                        if (isVid) {
                            hasAnyVideo = true
                            com.example.ui.components.InstagramImageProcessor.persistVideoUri(
                                context = context,
                                sourceUri = uri,
                                onProgress = { itemPct ->
                                    val overall = (((idx * 100) + itemPct) / total).coerceIn(8, 99)
                                    mediaPrepProgress = overall
                                    mediaPrepLabel = "Optimizing video ($overall%)"
                                }
                            )
                        } else {
                            com.example.ui.components.InstagramImageProcessor.optimizeImageUri(
                                context = context,
                                sourceUri = uri,
                                maxDimension = 1080,
                                jpegQuality = 90,
                                isExtreme480pSaver = glass.dataSaverMode,
                                onProgress = { itemPct ->
                                    val overall = (((idx * 100) + itemPct) / total).coerceIn(8, 99)
                                    mediaPrepProgress = overall
                                    mediaPrepLabel = "Optimizing photo ($overall%)"
                                }
                            )
                        }
                    }
                }
                if (hasAnyVideo && processed.size == 1 && selectedMode == "POST") {
                    selectedMode = "REEL"
                }
                selectedMediaUrls = processed
                mediaPrepProgress = 100
                mediaPrepLabel = "Ready to share"
                delay(250)
                isPreparingMedia = false
            }
        }
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: android.graphics.Bitmap? ->
        if (bitmap != null) {
            scope.launch {
                isPreparingMedia = true
                mediaPrepProgress = 15
                mediaPrepLabel = "Saving photo..."
                val uriStr = withContext(Dispatchers.IO) {
                    com.example.ui.components.InstagramImageProcessor.optimizeBitmapToFile(
                        context = context,
                        bitmap = bitmap,
                        maxDimension = 1080,
                        jpegQuality = 92,
                        onProgress = { pct ->
                            mediaPrepProgress = pct
                            mediaPrepLabel = "Saving photo ($pct%)"
                        }
                    )
                }
                if (uriStr.isNotBlank()) {
                    selectedMediaUrls = if (selectedMode == "POST" && selectedMediaUrls.size < 10) {
                        listOf(uriStr) + selectedMediaUrls
                    } else {
                        listOf(uriStr)
                    }
                }
                mediaPrepProgress = 100
                mediaPrepLabel = "Ready to share"
                delay(250)
                isPreparingMedia = false
            }
        }
    }

    val activeMediaCsv = remember(selectedMediaUrls) {
        selectedMediaUrls.joinToString("|")
    }

    var selectedFilter by remember { mutableStateOf("Original") }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var vignette by remember { mutableFloatStateOf(0.08f) }
    var cineMatchSummary by remember { mutableStateOf("") }

    val cineMatchGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = ColorGraderEngine.analyzeBitmapCineVibe(context, uri)
                selectedFilter = result.matchedPreset
                brightness = result.brightness
                contrast = result.contrast
                saturation = result.saturation
                cineMatchSummary = result.toneSummary
            }
        }
    }

    var voiceoverAudioUrl by remember { mutableStateOf("") }
    var isRecordingVoiceover by remember { mutableStateOf(false) }
    var musicVolume by remember { mutableFloatStateOf(0.75f) }
    var voiceoverVolume by remember { mutableFloatStateOf(1.0f) }

    var canvasOverlayText by remember { mutableStateOf("") }
    var selectedStickerBadge by remember { mutableStateOf("") }
    var pollQuestion by remember { mutableStateOf("") }
    var pollOptionA by remember { mutableStateOf("🔥 Lit Vibe") }
    var pollOptionB by remember { mutableStateOf("⚡ Next Level") }
    var questionStickerPrompt by remember { mutableStateOf("") }
    var selectedSpeed by remember { mutableStateOf("1x") }

    // Step 2 Metadata
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Mumbai, India") }
    var districtOrTehsil by remember { mutableStateOf("Satna / Panna") }
    var taggedUsersInput by remember { mutableStateOf("") }
    var collaboratorInput by remember { mutableStateOf("") }
    var isPinnedToProfile by remember { mutableStateOf(false) }
    var alsoShareToFeed by remember { mutableStateOf(true) }
    var isCloseFriendsStory by remember { mutableStateOf(false) }

    var audioTitle by remember(preselectedAudioTag) {
        mutableStateOf(preselectedAudioTag.trim())
    }
    var postAspectRatioMode by remember { mutableStateOf("4:5") } // "1:1", "4:5", "9:16"

    LaunchedEffect(preselectedMediaCsv, preselectedCaption, preselectedMode) {
        if (preselectedMode.isNotBlank() || preselectedMediaCsv.isNotBlank() || preselectedCaption.isNotBlank()) {
            if (preselectedMode in listOf("POST", "REEL", "STORY")) {
                selectedMode = preselectedMode
            }
            if (preselectedMediaCsv.isNotBlank()) {
                val parsed = preselectedMediaCsv.split("|", ",").map { it.trim() }.filter { it.isNotEmpty() }
                if (parsed.isNotEmpty()) {
                    selectedMediaUrls = parsed
                }
            }
            if (preselectedCaption.isNotBlank()) {
                caption = preselectedCaption
            }
            onConsumeExternalImport()
        }
    }

    val draftsPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("vibeo_studio_drafts_v4", android.content.Context.MODE_PRIVATE)
    }
    var savedDraftTitle by remember {
        mutableStateOf(draftsPrefs.getString("draft_caption", "") ?: "")
    }
    var savedDraftMedia by remember {
        mutableStateOf(draftsPrefs.getString("draft_media", "") ?: "")
    }
    var draftSavedBanner by remember { mutableStateOf(false) }

    val smartHooks = remember {
        listOf(
            "Built different. Zero noise, pure vision ⚡ #VibeoMax #CreatorMode",
            "Late night energy hitting different tonight ✨ #ReelsIndia #VibeCheck",
            "New chapter unlocked. Drop a 🔥 if you feel the vibe!",
            "Minimal aesthetics & unstoppable grind 🖤 #ViralReels #Trending",
            "POV: You stopped scrolling and found the realest vibe 💫 #Explore"
        )
    }

    val triggerFinalPublish = {
        VibeoPlaybackCoordinator.releaseOwner("create_studio")
        com.example.ui.components.RealMusicSynthesizer.stop()
        val finalCaption = buildString {
            if (canvasOverlayText.isNotBlank()) append("[$canvasOverlayText] ")
            if (selectedStickerBadge.isNotBlank()) append("$selectedStickerBadge • ")
            append(caption)
        }.trim()

        val cleanTags = taggedUsersInput
            .split(",")
            .map { it.trim().removePrefix("@").lowercase() }
            .filter { it.isNotBlank() }
            .joinToString(",")
        val cleanCollab = collaboratorInput.trim().removePrefix("@").lowercase()

        onPublish(
            selectedMode,
            activeMediaCsv,
            finalCaption,
            location,
            audioTitle,
            selectedFilter,
            brightness,
            contrast,
            saturation,
            vignette,
            isCloseFriendsStory,
            pollQuestion.trim(),
            pollOptionA.trim().ifBlank { "🔥 Lit Vibe" },
            pollOptionB.trim().ifBlank { "⚡ Next Level" },
            questionStickerPrompt.trim(),
            cleanTags,
            cleanCollab,
            isPinnedToProfile,
            voiceoverAudioUrl,
            musicVolume,
            voiceoverVolume,
            districtOrTehsil
        )
    }

    val isStudioActive = LocalMediaPlaybackActive.current
    val bottomDockClearance = LocalBottomDockClearance.current
    val primaryMediaUrl = selectedMediaUrls.firstOrNull().orEmpty()
    LaunchedEffect(studioStep, activeToolPanel, primaryMediaUrl, caption, selectedMode, isStudioActive) {
        if (isStudioActive && primaryMediaUrl.isNotBlank() && (studioStep == 2 || activeToolPanel == "DUAL_AUDIO")) {
            onRequestAiMusicSuggestions(primaryMediaUrl, caption, selectedMode, false)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            VibeoPlaybackCoordinator.releaseOwner("create_studio")
        }
    }

    val igSurfacePill = Color(0xFF1E1E1E)
    val igElevatedPill = Color(0xFF262626)
    val igDividerColor = Color.White.copy(alpha = 0.09f)
    val igMutedText = Color(0xFF8E8E93)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomDockClearance + 24.dp)
                .testTag("create_studio_screen")
        ) {
            // =========================================================================
            // AUTHENTIC INSTAGRAM MINIMAL TOP BAR
            // =========================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (studioStep == 1) {
                    IconButton(
                        onClick = {
                            selectedMediaUrls = listOf(studioMediaTemplates.first().first)
                            activeToolPanel = "NONE"
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = { studioStep = 1 },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Text(
                    text = when (selectedMode) {
                        "REEL" -> "New reel"
                        "STORY" -> "New story"
                        else -> "New post"
                    },
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                )

                if (studioStep == 1) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { studioStep = 2 }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("studio_next_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Next",
                            color = VerifiedBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { triggerFinalPublish() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("studio_header_share_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Share",
                            color = VerifiedBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            // =========================================================================
            // STEP 1: INSTAGRAM MINIMAL PREVIEW, MODE SWITCHER & RECENTS GRID
            // =========================================================================
            if (studioStep == 1) {
                val targetAspect = when {
                    postAspectRatioMode == "1:1" -> 1.15f
                    postAspectRatioMode == "9:16" -> 0.95f
                    else -> 1.08f
                }
                val animatedAspect by animateFloatAsState(
                    targetValue = targetAspect,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "igPreviewAspect"
                )

                // 1. EDGE-TO-EDGE INSTAGRAM MEDIA PREVIEW CANVAS
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(animatedAspect)
                        .background(Color(0xFF0A0A0A))
                ) {
                    val mediaUrl = selectedMediaUrls.firstOrNull() ?: studioMediaTemplates.first().first
                    val isVideoUrl = com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(mediaUrl) ||
                        selectedMode == "REEL"

                    if (isVideoUrl) {
                        com.example.ui.components.VibeoVideoPlayer(
                            videoUrl = mediaUrl,
                            thumbnailUrl = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(mediaUrl),
                            isPaused = !isStudioActive || studioStep != 1 || showFullMusicPicker || isPreparingMedia,
                            isMuted = true,
                            filterPreset = selectedFilter,
                            brightness = brightness,
                            contrast = contrast,
                            saturation = saturation,
                            showLiveBadge = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = mediaUrl,
                            contentDescription = "Preview",
                            contentScale = ContentScale.Crop,
                            colorFilter = ColorGraderEngine.buildColorFilter(
                                preset = selectedFilter,
                                brightness = brightness,
                                contrast = contrast,
                                saturation = saturation
                            ),
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Subtle Vignette
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = vignette.coerceIn(0f, 0.55f))
                                    )
                                )
                            )
                    )

                    // Minimal Processing Overlay (0%..100%)
                    if (isPreparingMedia) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.65f))
                                .testTag("studio_media_loading_overlay"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF1C1C1E))
                                    .padding(horizontal = 24.dp, vertical = 18.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { (mediaPrepProgress / 100f).coerceIn(0.05f, 1f) },
                                    color = Color.White,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = "$mediaPrepLabel (${mediaPrepProgress}%)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Top-Center Minimal Audio Pill (Only attaches song when user selects one; 1-tap X to remove)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(
                                width = 0.5.dp,
                                color = if (audioTitle.isNotBlank()) VerifiedBlue.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { showFullMusicPicker = true }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("studio_top_audio_pill"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "Audio",
                            tint = if (audioTitle.isNotBlank()) VerifiedBlue else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = audioTitle.ifBlank { "Add audio" },
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (audioTitle.isNotBlank()) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 185.dp)
                        )
                        if (audioTitle.isNotBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .clickable {
                                        audioTitle = ""
                                        VibeoPlaybackCoordinator.releaseOwner("create_studio")
                                    }
                                    .testTag("studio_remove_audio_pill_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove song",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }

                    // Center Canvas Text Overlay
                    if (canvasOverlayText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = canvasOverlayText,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Bottom-Left Instagram Aspect-Ratio Toggle Circle
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable {
                                postAspectRatioMode = when (postAspectRatioMode) {
                                    "4:5" -> "1:1"
                                    "1:1" -> "9:16"
                                    else -> "4:5"
                                }
                            }
                            .testTag("studio_aspect_ratio_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = postAspectRatioMode,
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Bottom-Right Minimal Instagram Floating Tool Pills
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MinimalToolIconButton(
                            icon = Icons.Default.MusicNote,
                            contentDescription = "Audio",
                            active = showFullMusicPicker,
                            onClick = { showFullMusicPicker = true }
                        )
                        MinimalToolIconButton(
                            icon = Icons.Default.TextFields,
                            contentDescription = "Text",
                            active = activeToolPanel == "TEXT" || canvasOverlayText.isNotBlank(),
                            onClick = { activeToolPanel = if (activeToolPanel == "TEXT") "NONE" else "TEXT" }
                        )
                        MinimalToolIconButton(
                            icon = Icons.Default.AutoFixHigh,
                            contentDescription = "Filters",
                            active = activeToolPanel == "FILTERS" || selectedFilter != "Original",
                            onClick = { activeToolPanel = if (activeToolPanel == "FILTERS") "NONE" else "FILTERS" }
                        )
                        MinimalToolIconButton(
                            icon = Icons.Default.Tune,
                            contentDescription = "Adjust",
                            active = activeToolPanel == "ADJUST",
                            onClick = { activeToolPanel = if (activeToolPanel == "ADJUST") "NONE" else "ADJUST" }
                        )
                        MinimalToolIconButton(
                            icon = Icons.Default.GraphicEq,
                            contentDescription = "Voice Mix",
                            active = activeToolPanel == "DUAL_AUDIO" || voiceoverAudioUrl.isNotBlank(),
                            onClick = { activeToolPanel = if (activeToolPanel == "DUAL_AUDIO") "NONE" else "DUAL_AUDIO" }
                        )
                        MinimalToolIconButton(
                            icon = Icons.Default.EmojiEmotions,
                            contentDescription = "Poll",
                            active = activeToolPanel == "STICKERS" || pollQuestion.isNotBlank(),
                            onClick = { activeToolPanel = if (activeToolPanel == "STICKERS") "NONE" else "STICKERS" }
                        )
                        if (selectedMode != "POST") {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (selectedSpeed != "1x") Color.White else Color.Transparent)
                                    .clickable {
                                        val speeds = listOf("0.5x", "1x", "2x", "3x")
                                        val next = (speeds.indexOf(selectedSpeed) + 1) % speeds.size
                                        selectedSpeed = speeds[next]
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = selectedSpeed,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedSpeed != "1x") Color.Black else Color.White
                                )
                            }
                        }
                    }
                }

                // Expandable Minimal Tool Drawer (Only appears when a tool icon is tapped)
                AnimatedVisibility(
                    visible = activeToolPanel != "NONE",
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF121212))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (activeToolPanel) {
                            "DUAL_AUDIO" -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Voiceover & Audio Mix",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (isRecordingVoiceover) Color(0xFFED4956) else igElevatedPill)
                                            .clickable {
                                                isRecordingVoiceover = !isRecordingVoiceover
                                                if (!isRecordingVoiceover && voiceoverAudioUrl.isBlank()) {
                                                    voiceoverAudioUrl = "Voiceover • 15s"
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("studio_record_voiceover_button")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Mic,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isRecordingVoiceover) "Stop" else if (voiceoverAudioUrl.isNotBlank()) "Recorded" else "Record",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                MinimalSliderRow(
                                    label = "Music",
                                    value = musicVolume,
                                    range = 0f..1f
                                ) {
                                    musicVolume = it
                                    com.example.ui.components.RealMusicSynthesizer.setMixVolumes(musicVolume, voiceoverVolume)
                                }
                                MinimalSliderRow(
                                    label = "Voice",
                                    value = voiceoverVolume,
                                    range = 0f..1f
                                ) {
                                    voiceoverVolume = it
                                    com.example.ui.components.RealMusicSynthesizer.setMixVolumes(musicVolume, voiceoverVolume)
                                }
                            }
                            "TEXT" -> {
                                OutlinedTextField(
                                    value = canvasOverlayText,
                                    onValueChange = { canvasOverlayText = it },
                                    placeholder = { Text("Add text overlay...", color = igMutedText, fontSize = 13.sp) },
                                    singleLine = true,
                                    colors = studioFieldColors(0.25f, 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            "FILTERS" -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Filters", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(igElevatedPill)
                                            .clickable {
                                                cineMatchGalleryLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                            .testTag("match_cine_vibe_button")
                                    ) {
                                        Text(
                                            text = "Match reference tone",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                if (cineMatchSummary.isNotBlank()) {
                                    Text(
                                        text = cineMatchSummary,
                                        color = igMutedText,
                                        fontSize = 11.sp
                                    )
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ColorGraderEngine.presets) { preset ->
                                        val active = selectedFilter == preset
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (active) Color.White else igElevatedPill)
                                                .clickable { selectedFilter = preset }
                                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = preset,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (active) Color.Black else Color.White
                                            )
                                        }
                                    }
                                }
                            }
                            "ADJUST" -> {
                                MinimalSliderRow("Brightness", brightness, -0.3f..0.3f) { brightness = it }
                                MinimalSliderRow("Contrast", contrast, 0.7f..1.5f) { contrast = it }
                                MinimalSliderRow("Saturation", saturation, 0.5f..1.8f) { saturation = it }
                            }
                            "STICKERS" -> {
                                OutlinedTextField(
                                    value = pollQuestion,
                                    onValueChange = { pollQuestion = it },
                                    placeholder = { Text("Ask a poll question...", color = igMutedText, fontSize = 13.sp) },
                                    singleLine = true,
                                    colors = studioFieldColors(0.25f, 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // 2. INSTAGRAM MODE CAPSULE SWITCHER (POST | REEL | STORY)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A0A0A))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(igSurfacePill)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val modes = listOf("POST", "REEL", "STORY")
                        modes.forEach { mode ->
                            val isSelected = selectedMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) Color(0xFF333336) else Color.Transparent)
                                    .clickable {
                                        selectedMode = mode
                                        activeToolPanel = "NONE"
                                    }
                                    .padding(vertical = 7.dp)
                                    .testTag("studio_mode_tab_$mode"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else igMutedText
                                )
                            }
                        }
                    }
                }

                // 3. INSTAGRAM "RECENTS ▾" BAR WITH MINIMAL DARK CAPSULE ACTIONS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable {
                                multiGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "Recents",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "All Albums",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Photo Picker Capsule
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(igElevatedPill)
                                .clickable {
                                    photoGalleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                                .testTag("studio_pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "Photo",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Photo",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Video Picker Capsule
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(igElevatedPill)
                                .clickable {
                                    try {
                                        videoGalleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    } catch (_: Exception) {
                                        fallbackVideoDocumentLauncher.launch("video/*")
                                    }
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                                .testTag("studio_pick_video_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Video",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Camera Icon Circle
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(igElevatedPill)
                                .clickable { cameraCaptureLauncher.launch(null) }
                                .testTag("studio_camera_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Camera",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Minimal Secondary Action Strip (CameraX Multi-Clip, Record Clip, Export MP4, Drafts, Files)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(VerifiedBlue.copy(alpha = 0.25f))
                                .border(0.8.dp, VerifiedBlue, RoundedCornerShape(50))
                                .clickable {
                                    showCameraXRecorderModal = true
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("studio_open_camerax_multiclip_button")
                        ) {
                            Text(
                                text = "🎥 CameraX Multi-Clip",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(igSurfacePill)
                                .clickable {
                                    recordOrGenerateStudioVideo("cyber_live", "Camera Reel")
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("studio_record_video_clip_button")
                        ) {
                            Text(
                                text = "Record 5s clip",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(igSurfacePill)
                                .clickable {
                                    optimizeAndMuxSelectedVideo(
                                        selectedFilter,
                                        brightness,
                                        contrast,
                                        saturation,
                                        canvasOverlayText
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("studio_optimize_h264_mp4_button")
                        ) {
                            Text(
                                text = "⚡ Optimize H.264 MP4",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF38BDF8)
                            )
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(igSurfacePill)
                                .clickable {
                                    fallbackVideoDocumentLauncher.launch("video/*")
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("studio_browse_mp4_button")
                        ) {
                            Text(
                                text = "Browse files",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(igSurfacePill)
                                .clickable {
                                    val draftCap = caption.ifBlank { canvasOverlayText.ifBlank { "Draft • $selectedMode" } }
                                    val draftUrl = selectedMediaUrls.firstOrNull() ?: ""
                                    draftsPrefs.edit()
                                        .putString("draft_caption", draftCap)
                                        .putString("draft_media", draftUrl)
                                        .putString("draft_filter", selectedFilter)
                                        .putString("draft_audio", audioTitle)
                                        .apply()
                                    savedDraftTitle = draftCap
                                    savedDraftMedia = draftUrl
                                    draftSavedBanner = true
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("studio_save_draft_button")
                        ) {
                            Text(
                                text = if (draftSavedBanner) "Saved draft" else "Save draft",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (draftSavedBanner) VerifiedBlue else igMutedText
                            )
                        }
                    }
                    if (savedDraftMedia.isNotBlank()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(igSurfacePill)
                                    .clickable {
                                        selectedMediaUrls = listOf(savedDraftMedia)
                                        caption = savedDraftTitle
                                        selectedFilter = draftsPrefs.getString("draft_filter", "Original") ?: "Original"
                                        audioTitle = draftsPrefs.getString("draft_audio", audioTitle) ?: audioTitle
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("studio_restore_draft_button")
                            ) {
                                Text(
                                    text = "Drafts (1)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 4. INSTAGRAM 3-COLUMN EDGE-TO-EDGE GALLERY GRID
                val chunkedTemplates = remember(studioMediaTemplates) {
                    studioMediaTemplates.chunked(3)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    chunkedTemplates.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            rowItems.forEach { (url, label, durationBadge) ->
                                val isSelected = selectedMediaUrls.contains(url)
                                val isVidItem = durationBadge.isNotBlank()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .background(Color(0xFF141414))
                                        .clickable {
                                            if (isVidItem && selectedMode == "POST") {
                                                selectedMode = "REEL"
                                            }
                                            selectedMediaUrls = listOf(url)
                                            mediaPrepProgress = 100
                                            mediaPrepLabel = "Ready to share"
                                        }
                                ) {
                                    AsyncImage(
                                        model = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(url),
                                        contentDescription = label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.White.copy(alpha = 0.18f))
                                        )
                                    }

                                    // Instagram Top-Right Selection Circle
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) VerifiedBlue else Color.Black.copy(alpha = 0.35f)
                                            )
                                            .border(
                                                width = 1.5.dp,
                                                color = if (isSelected) VerifiedBlue else Color.White.copy(alpha = 0.85f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }

                                    // Instagram Bottom-Right Video Duration Label
                                    if (isVidItem) {
                                        Text(
                                            text = durationBadge,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // STEP 2: INSTAGRAM MINIMAL SHARE SCREEN
            // =========================================================================
            if (studioStep == 2) {
                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                // Slim Minimal Media Status & Quick Change Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A0A0A))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("studio_step2_upload_status_card"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isPreparingMedia) VerifiedBlue else Color(0xFF34C759))
                            )
                            Text(
                                text = mediaPrepLabel,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${mediaPrepProgress}%",
                                color = igMutedText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = RobotoMonoFontFamily
                            )
                        }

                        // Minimal Quick-Replace Capsules
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(igElevatedPill)
                                    .clickable {
                                        photoGalleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("step2_pick_photo_button")
                            ) {
                                Text(
                                    text = "Photo",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(igElevatedPill)
                                    .clickable {
                                        try {
                                            videoGalleryLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        } catch (_: Exception) {
                                            fallbackVideoDocumentLauncher.launch("video/*")
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("step2_pick_video_button")
                            ) {
                                Text(
                                    text = "Video",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(igElevatedPill)
                                    .clickable { cameraCaptureLauncher.launch(null) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("step2_camera_button")
                            ) {
                                Text(
                                    text = "Camera",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (isPreparingMedia) {
                        LinearProgressIndicator(
                            progress = { (mediaPrepProgress / 100f).coerceIn(0.05f, 1f) },
                            color = VerifiedBlue,
                            trackColor = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                        )
                    }
                }

                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                // Instagram Cover Thumbnail + Caption Input Area
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val rawThumbUrl = selectedMediaUrls.firstOrNull() ?: ""
                    val isVideoThumb = com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(rawThumbUrl) ||
                        selectedMode == "REEL"
                    val resolvedThumbModel = com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(rawThumbUrl)

                    Box(
                        modifier = Modifier
                            .size(width = 78.dp, height = 104.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF141414))
                            .clickable {
                                multiGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                    ) {
                        if (isVideoThumb) {
                            com.example.ui.components.VibeoVideoPlayer(
                                videoUrl = rawThumbUrl,
                                thumbnailUrl = resolvedThumbModel,
                                isPaused = !isStudioActive || studioStep != 2 || showFullMusicPicker,
                                isMuted = true,
                                filterPreset = selectedFilter,
                                brightness = brightness,
                                contrast = contrast,
                                saturation = saturation,
                                showLiveBadge = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = resolvedThumbModel,
                                contentDescription = "Cover",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Edit cover",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            placeholder = {
                                Text(
                                    text = "Write a caption or add a poll...",
                                    fontSize = 14.sp,
                                    color = igMutedText
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_caption_input")
                        )
                    }
                }

                // Minimal Instagram Pill Strip (# Hashtags | ✨ AI Caption)
                var hookIndex by remember { mutableIntStateOf(0) }
                val quickTags = listOf("#ReelsIndia", "#Trending", "#Aesthetic", "#Explore", "#VibeoMax")
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(igSurfacePill)
                                .clickable {
                                    caption = smartHooks[hookIndex % smartHooks.size]
                                    hookIndex += 1
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "✨ Suggest caption",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    items(quickTags) { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(igSurfacePill)
                                .clickable {
                                    if (!caption.contains(tag)) {
                                        caption = "${caption.trim()} $tag".trim()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 12.sp,
                                color = igMutedText,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                // =====================================================================
                // AUTHENTIC INSTAGRAM EDGE-TO-EDGE SETTINGS LIST
                // =====================================================================

                // 1. Add Music / Audio Row (Optional — No song attached unless selected)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFullMusicPicker = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("step2_add_audio_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Add audio",
                        tint = if (audioTitle.isNotBlank()) VerifiedBlue else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (audioTitle.isNotBlank()) "Selected audio" else "Add audio",
                            color = Color.White,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp
                        )
                        Text(
                            text = audioTitle.ifBlank { "No music attached (Original / Silent)" },
                            color = if (audioTitle.isNotBlank()) VerifiedBlue else igMutedText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (audioTitle.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF262626))
                                .clickable {
                                    audioTitle = ""
                                    VibeoPlaybackCoordinator.releaseOwner("create_studio")
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("step2_remove_audio_button")
                        ) {
                            Text(
                                text = "Remove ✕",
                                color = Color(0xFFED4956),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 1B. AI Smart Music Picks Strip (Auto-matched from selected media & caption)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF141418))
                        .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                        .testTag("studio_ai_music_strip"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Music Picks",
                                tint = VerifiedBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "AI Smart Music Picks",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (aiMusicState is com.example.data.ai.AiMusicRecommendationUiState.Success) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(VerifiedBlue.copy(alpha = 0.22f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = aiMusicState.detectedMood,
                                        color = Color(0xFF93C5FD),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(igElevatedPill)
                                .clickable {
                                    onRequestAiMusicSuggestions(
                                        selectedMediaUrls.firstOrNull().orEmpty(),
                                        caption,
                                        selectedMode,
                                        true
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("studio_ai_music_refresh_button")
                        ) {
                            Text(
                                text = "Refresh ✨",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    when (aiMusicState) {
                        is com.example.data.ai.AiMusicRecommendationUiState.Idle -> {
                            Text(
                                text = "Tap Refresh ✨ or write a caption to auto-match the best music for your ${selectedMode.lowercase()}.",
                                color = igMutedText,
                                fontSize = 11.5.sp
                            )
                        }
                        is com.example.data.ai.AiMusicRecommendationUiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .testTag("studio_ai_music_loading")
                            ) {
                                CircularProgressIndicator(
                                    color = VerifiedBlue,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Analyzing media & caption mood for top tracks...",
                                    color = igMutedText,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        is com.example.data.ai.AiMusicRecommendationUiState.Error -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("studio_ai_music_error"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = aiMusicState.message,
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(VerifiedBlue)
                                        .clickable {
                                            onRequestAiMusicSuggestions(
                                                selectedMediaUrls.firstOrNull().orEmpty(),
                                                caption,
                                                selectedMode,
                                                true
                                            )
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("studio_ai_music_retry_button")
                                ) {
                                    Text(
                                        text = "Retry",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        is com.example.data.ai.AiMusicRecommendationUiState.Success -> {
                            if (aiMusicState.reasonSummary.isNotBlank()) {
                                Text(
                                    text = aiMusicState.reasonSummary,
                                    color = igMutedText,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(aiMusicState.tracks, key = { it.song.id }) { pick ->
                                    val tag = pick.song.formatAudioTag()
                                    val isAttached = audioTitle == tag
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .widthIn(min = 176.dp, max = 230.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isAttached) VerifiedBlue.copy(alpha = 0.24f) else igSurfacePill
                                            )
                                            .border(
                                                width = if (isAttached) 1.2.dp else 0.7.dp,
                                                color = if (isAttached) VerifiedBlue else Color.White.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                audioTitle = tag
                                                onAudioSelectedTaste(pick.song.title, pick.song.category)
                                                VibeoPlaybackCoordinator.claimOwner("create_studio")
                                                com.example.ui.components.RealMusicSynthesizer.playTrack(
                                                    pick.song,
                                                    pick.song.defaultClipStartSec
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                            .testTag("studio_ai_track_${pick.song.id}")
                                    ) {
                                        AsyncImage(
                                            model = pick.song.albumArt,
                                            contentDescription = pick.song.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pick.song.title,
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = pick.matchReason.ifBlank { "${pick.song.artist} • ${pick.moodTag}" },
                                                color = if (isAttached) Color(0xFF93C5FD) else igMutedText,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isAttached) Icons.Default.Check else Icons.Default.MusicNote,
                                            contentDescription = if (isAttached) "Selected" else "Use song",
                                            tint = if (isAttached) VerifiedBlue else Color.White.copy(alpha = 0.75f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                // 2. Tag People Row
                InstagramMinimalOptionRow(
                    icon = Icons.Default.Person,
                    title = "Tag people",
                    valueText = taggedUsersInput.ifBlank { "" },
                    onClick = { showTagPeopleField = !showTagPeopleField }
                )
                AnimatedVisibility(visible = showTagPeopleField) {
                    OutlinedTextField(
                        value = taggedUsersInput,
                        onValueChange = { taggedUsersInput = it },
                        placeholder = { Text("Add usernames (e.g. @arjun, @priya)", fontSize = 13.sp, color = igMutedText) },
                        singleLine = true,
                        colors = studioFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                // 3. Add Location + Suggested Location Pills (Exact Instagram Style)
                InstagramMinimalOptionRow(
                    icon = Icons.Default.LocationOn,
                    title = "Add location",
                    valueText = location,
                    onClick = { showLocationField = !showLocationField }
                )
                AnimatedVisibility(visible = showLocationField) {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        placeholder = { Text("Search location...", fontSize = 13.sp, color = igMutedText) },
                        singleLine = true,
                        colors = studioFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                val districts = listOf("Mumbai", "Delhi NCR", "Satna / Panna", "Rewa / Maihar", "Jabalpur", "Bhopal / Indore")
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 50.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(districts) { dist ->
                        val isDistSelected = districtOrTehsil == dist || location.startsWith(dist)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDistSelected) Color.White else igSurfacePill)
                                .clickable {
                                    districtOrTehsil = dist
                                    location = "$dist, India"
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = dist,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDistSelected) Color.Black else igMutedText
                            )
                        }
                    }
                }
                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                // 4. Invite Collaborators Row
                InstagramMinimalOptionRow(
                    icon = Icons.Default.AutoAwesome,
                    title = "Invite collaborators",
                    valueText = collaboratorInput.ifBlank { "" },
                    onClick = { showCollaboratorField = !showCollaboratorField }
                )
                AnimatedVisibility(visible = showCollaboratorField) {
                    OutlinedTextField(
                        value = collaboratorInput,
                        onValueChange = { collaboratorInput = it },
                        placeholder = { Text("Enter collaborator username...", fontSize = 13.sp, color = igMutedText) },
                        singleLine = true,
                        colors = studioFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                // 5. Pin to Profile Toggle Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pin",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Pin to main grid",
                            color = Color.White,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp
                        )
                    }
                    Switch(
                        checked = isPinnedToProfile,
                        onCheckedChange = { isPinnedToProfile = it },
                        colors = studioSwitchColors(VerifiedBlue, igElevatedPill)
                    )
                }

                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                // 6. Instagram Open Carousel Toggle ("Allow others to add to this post")
                var allowOpenCarouselSubmissions by remember { mutableStateOf(true) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("step2_open_carousel_toggle_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "➕ Allow friends to add to post (Open Carousel)",
                            color = Color.White,
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.5.sp
                        )
                        Text(
                            text = "Followers can submit photos/videos to join your carousel",
                            color = igMutedText,
                            fontSize = 11.5.sp
                        )
                    }
                    Switch(
                        checked = allowOpenCarouselSubmissions,
                        onCheckedChange = { allowOpenCarouselSubmissions = it },
                        colors = studioSwitchColors(VerifiedBlue, igElevatedPill)
                    )
                }

                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                // 7. Instagram Audience Selector (Everyone vs Close Friends ★) + Schedule Post/Reel + AI Backdrop
                var selectedAudience by remember { mutableStateOf("Everyone") }
                var selectedScheduleSlot by remember { mutableStateOf("Now") }
                var aiBackdropStyle by remember { mutableStateOf("Off") }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "👥 Audience",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Everyone" to "🌍 Everyone", "Close Friends" to "★ Close Friends").forEach { (audKey, audLabel) ->
                                val isSel = selectedAudience == audKey
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSel) {
                                                if (audKey == "Close Friends") CloseFriendsGreen else VerifiedBlue
                                            } else igSurfacePill
                                        )
                                        .clickable {
                                            selectedAudience = audKey
                                            isCloseFriendsStory = (audKey == "Close Friends")
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("step2_audience_${audKey.lowercase().replace(" ", "_")}")
                                ) {
                                    Text(
                                        text = audLabel,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📅 Schedule",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Now", "Tonight 8 PM", "Tomorrow 9 AM").forEach { slot ->
                                val isSel = selectedScheduleSlot == slot
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) VerifiedBlue else igSurfacePill)
                                        .clickable { selectedScheduleSlot = slot }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                        .testTag("step2_schedule_slot_${slot.lowercase().replace(" ", "_")}")
                                ) {
                                    Text(
                                        text = slot,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🪄 AI Backdrop",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Off", "Cyber Neon", "Golden Hour", "Tokyo Night").forEach { backdrop ->
                                val isSel = aiBackdropStyle == backdrop
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) Color(0xFFA855F7) else igSurfacePill)
                                        .clickable {
                                            aiBackdropStyle = backdrop
                                            if (backdrop != "Off" && !caption.contains("🪄 AI Backdrop")) {
                                                caption = "${caption.trim()} • 🪄 AI Backdrop: $backdrop".trim()
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                        .testTag("step2_ai_backdrop_${backdrop.lowercase().replace(" ", "_")}")
                                ) {
                                    Text(
                                        text = backdrop,
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedMode == "REEL") {
                    HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Also share to Feed",
                                color = Color.White,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Your reel will appear on your main profile grid",
                                color = igMutedText,
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = alsoShareToFeed,
                            onCheckedChange = { alsoShareToFeed = it },
                            colors = studioSwitchColors(VerifiedBlue, igElevatedPill)
                        )
                    }
                }

                if (selectedMode == "STORY") {
                    HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Close Friends",
                                color = Color.White,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Share only with your Close Friends list",
                                color = igMutedText,
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = isCloseFriendsStory,
                            onCheckedChange = { isCloseFriendsStory = it },
                            colors = studioSwitchColors(CloseFriendsGreen, igElevatedPill)
                        )
                    }
                }

                HorizontalDivider(color = igDividerColor, thickness = 0.5.dp)

                Spacer(modifier = Modifier.height(24.dp))

                // Instagram Full-Width Primary Blue Share Button
                Button(
                    onClick = triggerFinalPublish,
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(48.dp)
                        .testTag("publish_create_button")
                ) {
                    Text(
                        text = "Share",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Resilient Background Upload Queue Action (Offline Auto-Sync)
                Button(
                    onClick = {
                        onQueueOfflineUpload(
                            selectedMode,
                            activeMediaCsv,
                            caption,
                            location,
                            audioTitle,
                            selectedFilter,
                            districtOrTehsil,
                            isCloseFriendsStory
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = igSurfacePill),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(44.dp)
                        .testTag("queue_offline_upload_button")
                ) {
                    Text(
                        text = "📥 Save to Background Auto-Sync Queue",
                        color = Color(0xFF38BDF8),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showFullMusicPicker) {
        com.example.ui.components.InstagramMusicPickerSheet(
            currentAudioTag = audioTitle,
            targetContextLabel = selectedMode,
            onSelectSongWithClip = { formattedTag, _, _, _ ->
                audioTitle = formattedTag
                showFullMusicPicker = false
            },
            onDismiss = { showFullMusicPicker = false }
        )
    }

    if (showCameraXRecorderModal) {
        com.example.ui.components.VibeoCameraXMultiClipRecorderModal(
            filterPreset = selectedFilter,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            onVideoExported = { exportedUriStr ->
                if (exportedUriStr.isNotBlank()) {
                    if (selectedMode == "POST") {
                        selectedMode = "REEL"
                    }
                    selectedMediaUrls = listOf(exportedUriStr)
                    mediaPrepProgress = 100
                    mediaPrepLabel = "CameraX H.264 MP4 Ready"
                }
                showCameraXRecorderModal = false
            },
            onPhotoCaptured = { capturedBmp ->
                showCameraXRecorderModal = false
                scope.launch {
                    isPreparingMedia = true
                    mediaPrepProgress = 25
                    mediaPrepLabel = "Saving CameraX photo..."
                    val uriStr = withContext(Dispatchers.IO) {
                        com.example.ui.components.InstagramImageProcessor.optimizeBitmapToFile(
                            context = context,
                            bitmap = capturedBmp,
                            maxDimension = 1080,
                            jpegQuality = 92
                        )
                    }
                    if (uriStr.isNotBlank()) {
                        selectedMediaUrls = listOf(uriStr)
                    }
                    mediaPrepProgress = 100
                    mediaPrepLabel = "CameraX Photo Ready"
                    delay(200)
                    isPreparingMedia = false
                }
            },
            onDismiss = { showCameraXRecorderModal = false }
        )
    }
}

@Composable
private fun MinimalToolIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun MinimalSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = Color(0xFF8E8E93),
            modifier = Modifier.width(68.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = String.format(java.util.Locale.US, "%.2f", value),
            fontFamily = RobotoMonoFontFamily,
            fontSize = 11.sp,
            color = Color.White,
            modifier = Modifier.width(38.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun InstagramMinimalOptionRow(
    icon: ImageVector,
    title: String,
    valueText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        if (valueText.isNotBlank()) {
            Text(
                text = valueText,
                color = Color(0xFF8E8E93),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 160.dp)
                    .padding(end = 6.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFF8E8E93),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun studioFieldColors(focusedAlpha: Float = 0.2f, unfocusedAlpha: Float = 0.1f) =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color.White.copy(alpha = focusedAlpha),
        unfocusedBorderColor = Color.White.copy(alpha = unfocusedAlpha),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White
    )

@Composable
private fun studioSwitchColors(checkedTrack: Color, uncheckedTrack: Color) =
    SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = checkedTrack,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = uncheckedTrack
    )

