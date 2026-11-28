package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.LocalMediaPlaybackActive
import com.example.ui.components.VibeoPlaybackCoordinator
import com.example.ui.theme.LocalBottomDockClearance
import com.example.ui.theme.VibeoPink
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlipCameraIos
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.ChatMessageItem
import com.example.data.model.CrossAccountDirectoryStore
import com.example.data.model.NoteBubbleItem
import com.example.data.model.UserProfile
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.HeartRed
import com.example.ui.theme.IosLiquidAuroraBackground
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ProfileBannerPreset
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.iosSpringClickable
import com.example.ui.theme.liquidGlassPanel
import com.example.ui.viewmodel.ActiveCallSimulatorState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DirectMessagesScreen(
    currentUserId: String,
    userProfile: UserProfile,
    registeredAccounts: List<UserProfile> = emptyList(),
    notes: List<NoteBubbleItem>,
    messages: List<ChatMessageItem>,
    reels: List<com.example.data.model.PostItem> = emptyList(),
    isSecretSpaceUnlocked: Boolean = false,
    onToggleSecretSpaceLock: () -> Unit = {},
    onTriggerScreenshotAlert: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    activeThreadId: String?,
    onBackFromInbox: () -> Unit,
    onOpenThread: (String?) -> Unit,
    onOpenNoteComposer: () -> Unit,
    onSendMessage: (
        threadId: String,
        peerUsername: String,
        peerFullName: String,
        peerAvatar: String,
        text: String,
        mediaUrl: String,
        voiceDurationSec: Long,
        replyToText: String
    ) -> Unit,
    onReactMessage: (ChatMessageItem, String) -> Unit,
    onDeleteMessage: (ChatMessageItem) -> Unit = {},
    onAcceptRequest: (ChatMessageItem) -> Unit,
    onStartCall: (String, String, String, Boolean) -> Unit,
    editedMessageIds: Set<String> = emptySet(),
    pinnedMessageByThread: Map<String, String> = emptyMap(),
    chatNicknameByPeer: Map<String, String> = emptyMap(),
    onEditMessage: (ChatMessageItem, String) -> Unit = { _, _ -> },
    onTogglePinMessage: (String, String) -> Unit = { _, _ -> },
    onSaveNickname: (String, String) -> Unit = { _, _ -> },
    onOpenUpgradePremium: () -> Unit = {},
    typingPeersByThread: Map<String, String> = emptyMap(),
    onTypingChanged: (String, String, Boolean) -> Unit = { _, _, _ -> },
    isLoadingOlderMessages: Boolean = false,
    onLoadOlderMessages: (String) -> Unit = {}
) {
    val glass = LocalLiquidGlass.current
    var selectedInboxTab by remember(isSecretSpaceUnlocked) {
        mutableStateOf(if (isSecretSpaceUnlocked) "SECRET" else "PRIMARY")
    } // PRIMARY, GENERAL, BROADCAST, REQUESTS, SECRET
    var searchHandleQuery by remember { mutableStateOf("") }
    var selectedNoteForReply by remember { mutableStateOf<NoteBubbleItem?>(null) }
    var noteReplyInputText by remember { mutableStateOf("") }

    BackHandler {
        if (activeThreadId != null) {
            onOpenThread(null)
        } else {
            onBackFromInbox()
        }
    }

    if (activeThreadId != null) {
        val threadMessages = messages.filter { it.threadId == activeThreadId }
        val samplePeer = threadMessages.lastOrNull()
        val isBroadcast = activeThreadId == "broadcast_channel"
        val fallbackHandle = if (isBroadcast) {
            "ALL_BROADCAST"
        } else {
            activeThreadId
                .removePrefix("dm_")
                .split("__")
                .firstOrNull { !it.equals(userProfile.username, ignoreCase = true) }
                ?: activeThreadId.removePrefix("thread_")
        }
        val directoryPeer = registeredAccounts.find { it.username.equals(fallbackHandle, ignoreCase = true) }

        val peerUsername = if (isBroadcast) "ALL_BROADCAST" else (samplePeer?.peerUsername?.ifBlank { null }
            ?: directoryPeer?.username
            ?: fallbackHandle)
        val peerFullName = if (isBroadcast) "📢 Creator Broadcast Channel" else (samplePeer?.peerFullName?.ifBlank { null }
            ?: directoryPeer?.fullName
            ?: peerUsername.replace("_", " ").replaceFirstChar { it.uppercase() })
        val peerAvatar = samplePeer?.peerAvatar?.ifBlank { null }
            ?: directoryPeer?.avatarUrl
            ?: com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL

        ActiveChatConversationView(
            currentUserId = currentUserId,
            currentUsername = userProfile.username,
            threadId = activeThreadId,
            peerUsername = peerUsername,
            peerFullName = peerFullName,
            peerAvatar = peerAvatar,
            peerNoteText = directoryPeer?.noteText ?: "",
            peerUserProfile = directoryPeer,
            messages = threadMessages,
            reels = reels,
            isSecretSpaceMode = selectedInboxTab == "SECRET" || isSecretSpaceUnlocked,
            onBack = { onOpenThread(null) },
            onSendMessage = { text, mediaUrl, voiceSec, replyTo ->
                onSendMessage(activeThreadId, peerUsername, peerFullName, peerAvatar, text, mediaUrl, voiceSec, replyTo)
            },
            onTriggerScreenshotAlert = {
                onTriggerScreenshotAlert(activeThreadId, peerUsername, peerFullName, peerAvatar)
            },
            onReactMessage = onReactMessage,
            onDeleteMessage = onDeleteMessage,
            onStartAudioCall = { onStartCall(peerUsername, peerFullName, peerAvatar, false) },
            onStartVideoCall = { onStartCall(peerUsername, peerFullName, peerAvatar, true) },
            editedMessageIds = editedMessageIds,
            serverPinnedMessageId = pinnedMessageByThread[activeThreadId],
            serverPeerNickname = chatNicknameByPeer[peerUsername.trim().removePrefix("@").lowercase()] ?: "",
            onEditMessage = onEditMessage,
            onTogglePinMessage = { msgId -> onTogglePinMessage(activeThreadId, msgId) },
            onSaveNickname = { nick -> onSaveNickname(peerUsername, nick) },
            isPremiumMax = userProfile.isPremiumMax,
            onOpenUpgradePremium = onOpenUpgradePremium,
            typingPeerUsername = typingPeersByThread[activeThreadId] ?: "",
            onTypingChanged = { isTyping ->
                onTypingChanged(activeThreadId, peerUsername, isTyping)
            },
            isLoadingOlderMessages = isLoadingOlderMessages,
            onLoadOlderMessages = { onLoadOlderMessages(activeThreadId) }
        )
        return
    }

    val threadSummaries = remember(messages, selectedInboxTab, searchHandleQuery) {
        messages
            .filter { it.inboxCategory.equals(selectedInboxTab, ignoreCase = true) }
            .groupBy { it.threadId }
            .mapNotNull { (_, list) -> list.lastOrNull() }
            .filter { summary ->
                val q = searchHandleQuery.trim().removePrefix("@")
                q.isBlank() ||
                    summary.peerUsername.contains(q, ignoreCase = true) ||
                    summary.peerFullName.contains(q, ignoreCase = true) ||
                    summary.text.contains(q, ignoreCase = true)
            }
    }

    val searchableOtherAccounts = remember(registeredAccounts, userProfile.username, searchHandleQuery) {
        val q = searchHandleQuery.trim().removePrefix("@")
        registeredAccounts
            .filter { !it.username.equals(userProfile.username, ignoreCase = true) }
            .filter {
                q.isBlank() ||
                    it.username.contains(q, ignoreCase = true) ||
                    it.fullName.contains(q, ignoreCase = true)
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
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("dm_inbox_screen")
        ) {
            // Minimalist Instagram DM Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    IconButton(
                        onClick = onBackFromInbox,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = glass.primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = userProfile.username,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Disappearing Secret Space Vault Pill
                    Box(
                        modifier = Modifier
                            .liquidGlassPanel(cornerRadius = 14.dp, extraAlpha = 0.08f)
                            .border(
                                0.8.dp,
                                if (isSecretSpaceUnlocked) Color(0xFF10B981) else glass.borderColor,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onToggleSecretSpaceLock() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("secret_space_vault_button")
                    ) {
                        Text(
                            text = if (isSecretSpaceUnlocked) "🕵️ Vault" else "🔒 Vault",
                            color = if (isSecretSpaceUnlocked) Color(0xFF10B981) else glass.primaryTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onOpenNoteComposer,
                        modifier = Modifier
                            .size(34.dp)
                            .liquidGlassPanel(cornerRadius = 12.dp, extraAlpha = 0.08f)
                            .testTag("open_note_composer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Share Note",
                            tint = glass.primaryTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Live Cross-ID Search Bar + Direct "@username" Message Launcher
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.08f)
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = glass.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchHandleQuery.isEmpty()) {
                                Text(
                                    text = "Search any @username ID to message...",
                                    color = glass.secondaryTextColor,
                                    fontSize = 13.sp
                                )
                            }
                            BasicTextField(
                                value = searchHandleQuery,
                                onValueChange = { searchHandleQuery = it },
                                textStyle = TextStyle(color = glass.primaryTextColor, fontSize = 13.sp),
                                cursorBrush = SolidColor(glass.accentColor),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dm_search_username_input")
                            )
                        }
                        if (searchHandleQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = glass.secondaryTextColor,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { searchHandleQuery = "" }
                            )
                        }
                    }
                }

                if (searchHandleQuery.trim().removePrefix("@").isNotBlank()) {
                    val targetHandle = searchHandleQuery.trim().removePrefix("@").lowercase()
                    Button(
                        onClick = {
                            val canonical = CrossAccountDirectoryStore.canonicalThreadId(userProfile.username, targetHandle)
                            searchHandleQuery = ""
                            onOpenThread(canonical)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Chat @$targetHandle",
                            color = glass.backgroundColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // 60-Char Music & Thought Notes Tray (Interactive Instagram Notes)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                items(notes.distinctBy { it.username.lowercase() }, key = { it.username.lowercase() }) { note ->
                    NoteBubbleColumn(
                        note = note,
                        onClick = {
                            if (note.isCurrentUser) {
                                onOpenNoteComposer()
                            } else {
                                noteReplyInputText = ""
                                selectedNoteForReply = note
                            }
                        }
                    )
                }
            }

            // Interactive Instagram Note Quick-Reply Sheet Modal
            val activeNoteReply = selectedNoteForReply
            if (activeNoteReply != null) {
                androidx.compose.ui.window.Dialog(
                    onDismissRequest = { selectedNoteForReply = null }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .liquidGlassPanel(cornerRadius = 26.dp, extraAlpha = 0.22f)
                            .border(1.2.dp, glass.accentColor.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                            .padding(18.dp)
                            .testTag("dm_note_reply_dialog"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reply to @${activeNoteReply.username}'s Note",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = glass.primaryTextColor
                            )
                            IconButton(
                                onClick = { selectedNoteForReply = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = glass.secondaryTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Quoted Note Cloud Bubble + Avatar
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(glass.elevatedSurfaceColor)
                                .border(1.dp, glass.borderColor, RoundedCornerShape(18.dp))
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "\"${activeNoteReply.noteText}\"",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.primaryTextColor,
                                    textAlign = TextAlign.Center
                                )
                                if (activeNoteReply.musicTitle.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "🎵 ${activeNoteReply.musicTitle}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VibeoPink
                                    )
                                }
                            }
                        }

                        // 1-Tap Quick Emoji Reaction Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            listOf("❤️", "🔥", "😂", "👏", "🥺", "💯").forEach { emoji ->
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(glass.surfaceColor)
                                        .border(0.8.dp, glass.borderColor, CircleShape)
                                        .clickable {
                                            val canonical = CrossAccountDirectoryStore.canonicalThreadId(
                                                userProfile.username,
                                                activeNoteReply.username
                                            )
                                            onSendMessage(
                                                canonical,
                                                activeNoteReply.username,
                                                activeNoteReply.fullName,
                                                activeNoteReply.avatarUrl,
                                                "Reacted $emoji to your note",
                                                "",
                                                0L,
                                                "Note: ${activeNoteReply.noteText}"
                                            )
                                            selectedNoteForReply = null
                                            onOpenThread(canonical)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = emoji, fontSize = 18.sp)
                                }
                            }
                        }

                        // Direct Note Reply Input Field + Send
                        OutlinedTextField(
                            value = noteReplyInputText,
                            onValueChange = { noteReplyInputText = it },
                            placeholder = { Text("Send a message about this note...", fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = glass.accentColor,
                                unfocusedBorderColor = glass.borderColor,
                                focusedTextColor = glass.primaryTextColor,
                                unfocusedTextColor = glass.primaryTextColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val canonical = CrossAccountDirectoryStore.canonicalThreadId(
                                        userProfile.username,
                                        activeNoteReply.username
                                    )
                                    val msg = noteReplyInputText.trim().ifBlank { "🔥 Loved your note!" }
                                    onSendMessage(
                                        canonical,
                                        activeNoteReply.username,
                                        activeNoteReply.fullName,
                                        activeNoteReply.avatarUrl,
                                        msg,
                                        "",
                                        0L,
                                        "Note: ${activeNoteReply.noteText}"
                                    )
                                    selectedNoteForReply = null
                                    onOpenThread(canonical)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Send Reply",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // Instagram Note Prompts Strip ("💭 Prompt: Drop your weekend anthem")
            var joinedNotePrompt by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 3.dp)
                    .liquidGlassPanel(cornerRadius = 14.dp, extraAlpha = 0.06f)
                    .clickable {
                        joinedNotePrompt = !joinedNotePrompt
                        if (joinedNotePrompt) {
                            onOpenNoteComposer()
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("dm_note_prompt_banner"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "💭 Note Prompt: Drop your weekend song or mood 🎵",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = glass.primaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (joinedNotePrompt) "✓ Answered" else "+ Add Answer",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (joinedNotePrompt) CloseFriendsGreen else VerifiedBlue
                )
            }

            // Minimal Quick-Chat Strip for Registered Accounts
            if (searchableOtherAccounts.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchableOtherAccounts.distinctBy { it.username.lowercase() }, key = { it.username.lowercase() }) { peer ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.06f)
                                .iosSpringClickable {
                                    val canonical = CrossAccountDirectoryStore.canonicalThreadId(userProfile.username, peer.username)
                                    onOpenThread(canonical)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            AsyncImage(
                                model = peer.avatarUrl,
                                contentDescription = peer.username,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "@${peer.username}",
                                color = glass.primaryTextColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            )
                            if (peer.isVerified) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified",
                                    tint = if (peer.isPremiumMax) Color(0xFFFBBF24) else VerifiedBlue,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Inbox Category Tabs: Primary | General | Broadcast | Requests | (Secret Vault)
            val inboxTabs = remember(isSecretSpaceUnlocked) {
                if (isSecretSpaceUnlocked) {
                    listOf("PRIMARY", "GENERAL", "BROADCAST", "REQUESTS", "SECRET")
                } else {
                    listOf("PRIMARY", "GENERAL", "BROADCAST", "REQUESTS")
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                inboxTabs.forEach { tab ->
                    val isSelected = selectedInboxTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isSelected && tab == "SECRET" -> Color(0xFF10B981)
                                    isSelected -> glass.primaryTextColor
                                    else -> glass.surfaceColor
                                }
                            )
                            .border(1.dp, if (tab == "SECRET") Color(0xFF10B981) else glass.borderColor, RoundedCornerShape(14.dp))
                            .iosSpringClickable {
                                if (tab == "BROADCAST") {
                                    onOpenThread("broadcast_channel")
                                } else {
                                    selectedInboxTab = tab
                                }
                            }
                            .padding(vertical = 9.dp)
                            .testTag("dm_tab_$tab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (tab) {
                                "BROADCAST" -> "📢 Channel"
                                "SECRET" -> "🕵️ Secret"
                                else -> tab.lowercase().replaceFirstChar { it.uppercase() }
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                isSelected && tab == "SECRET" -> Color.Black
                                isSelected -> glass.backgroundColor
                                else -> glass.secondaryTextColor
                            }
                        )
                    }
                }
            }

            // Conversation List or Empty State
            if (threadSummaries.isEmpty()) {
                var newChatHandle by remember { mutableStateOf("") }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 26.dp, extraAlpha = 0.08f)
                            .padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = null,
                            tint = glass.accentColor,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Message Another Vibeo Max ID",
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Enter any @username below to start a cross-account chat. When you log into that @username, your messages will be waiting in their inbox!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.secondaryTextColor,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = newChatHandle,
                            onValueChange = { newChatHandle = it },
                            placeholder = { Text("Enter @username (e.g. rahul_07)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = glass.accentColor,
                                unfocusedBorderColor = glass.borderColor,
                                focusedTextColor = glass.primaryTextColor,
                                unfocusedTextColor = glass.primaryTextColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val cleaned = newChatHandle.trim().removePrefix("@").lowercase()
                                if (cleaned.isNotBlank()) {
                                    val canonical = CrossAccountDirectoryStore.canonicalThreadId(userProfile.username, cleaned)
                                    onOpenThread(canonical)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Start Cross-ID Chat",
                                color = glass.backgroundColor,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else {
                val bottomDockClearance = LocalBottomDockClearance.current
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomDockClearance + 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(
                        items = threadSummaries.distinctBy { it.threadId },
                        key = { it.threadId },
                        contentType = { "dm_thread_row" }
                    ) { summary ->
                        ConversationRowCard(
                            summary = summary,
                            isRequest = selectedInboxTab == "REQUESTS",
                            onClick = { onOpenThread(summary.threadId) },
                            onAcceptRequest = { onAcceptRequest(summary) },
                            onQuickAudioCall = {
                                onStartCall(summary.peerUsername, summary.peerFullName, summary.peerAvatar, false)
                            },
                            onQuickCall = {
                                onStartCall(summary.peerUsername, summary.peerFullName, summary.peerAvatar, true)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteBubbleColumn(
    note: NoteBubbleItem,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(92.dp)
            .iosSpringClickable(onClick = onClick)
    ) {
        // Fixed-height slot locks the 64.dp avatar circle to the exact same baseline on every card;
        // the Note cloud grows upward above the avatar rim and never shifts or obscures the circle.
        Box(
            modifier = Modifier
                .width(92.dp)
                .height(126.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(64.dp)
            ) {
                AsyncImage(
                    model = note.avatarUrl,
                    contentDescription = note.username,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(
                            width = 1.5.dp,
                            color = if (note.isCurrentUser) glass.accentColor else glass.borderColor,
                            shape = CircleShape
                        )
                )
                if (note.isOnline) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(CloseFriendsGreen)
                            .border(2.dp, glass.backgroundColor, CircleShape)
                    )
                }
            }

            // Floating Cloud Note Bubble anchored above the avatar circle
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 58.dp)
                    .widthIn(min = 52.dp, max = 92.dp)
                    .heightIn(max = 66.dp)
                    .liquidGlassPanel(cornerRadius = 14.dp, extraAlpha = 0.25f)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = note.noteText,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        color = glass.primaryTextColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (note.voiceDurationSec > 0) {
                        Text(
                            text = "🎙️ ılılılı ${note.voiceDurationSec}s Aura",
                            fontSize = 8.5.sp,
                            color = Color(0xFF10B981),
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (note.musicTitle.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    val resolved = com.example.ui.components.VibeoMusicCatalog.resolveTrackByTag(note.musicTitle)
                                    val noteOwner = "dm_note_${note.username}"
                                    if (com.example.ui.components.RealMusicSynthesizer.isTrackPlaying(resolved.id) && VibeoPlaybackCoordinator.isOwner(noteOwner)) {
                                        VibeoPlaybackCoordinator.releaseOwner(noteOwner)
                                    } else {
                                        VibeoPlaybackCoordinator.claimOwner(noteOwner)
                                        com.example.ui.components.RealMusicSynthesizer.playTrack(resolved)
                                    }
                                }
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = "Play Note Song",
                                tint = glass.accentColor,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = note.musicTitle,
                                fontSize = 8.sp,
                                color = glass.accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (note.isCurrentUser) "Your note" else note.username,
            fontSize = 11.sp,
            color = glass.primaryTextColor,
            fontWeight = if (note.isCurrentUser) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ConversationRowCard(
    summary: ChatMessageItem,
    isRequest: Boolean,
    onClick: () -> Unit,
    onAcceptRequest: () -> Unit,
    onQuickAudioCall: () -> Unit = {},
    onQuickCall: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val isCallSummary = summary.text.startsWith("📞") || summary.text.startsWith("📹")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 16.dp, extraAlpha = 0.05f)
            .iosSpringClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(modifier = Modifier.size(48.dp)) {
                AsyncImage(
                    model = summary.peerAvatar,
                    contentDescription = summary.peerUsername,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
                if (summary.peerOnline) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(CloseFriendsGreen)
                            .border(2.dp, glass.backgroundColor, CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = summary.peerUsername,
                        style = MaterialTheme.typography.bodyLarge,
                        color = glass.primaryTextColor,
                        fontWeight = if (!summary.isSeen) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!summary.isSeen) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(VerifiedBlue)
                        )
                    }
                }
                Text(
                    text = summary.text,
                    fontSize = 12.5.sp,
                    color = when {
                        isCallSummary -> CloseFriendsGreen
                        !summary.isSeen -> glass.primaryTextColor
                        else -> glass.secondaryTextColor
                    },
                    fontWeight = if (!summary.isSeen || isCallSummary) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isRequest) {
            Button(
                onClick = onAcceptRequest,
                colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Accept", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onQuickAudioCall,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CloseFriendsGreen.copy(alpha = 0.14f))
                        .testTag("dm_inbox_audio_call_${summary.peerUsername}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Quick Voice Call",
                        tint = CloseFriendsGreen,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onQuickCall,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(glass.accentColor.copy(alpha = 0.14f))
                        .testTag("dm_inbox_video_call_${summary.peerUsername}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Camera / Video Call",
                        tint = glass.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveChatConversationView(
    currentUserId: String,
    currentUsername: String,
    threadId: String,
    peerUsername: String,
    peerFullName: String,
    peerAvatar: String,
    peerNoteText: String,
    peerUserProfile: UserProfile? = null,
    messages: List<ChatMessageItem>,
    reels: List<com.example.data.model.PostItem> = emptyList(),
    isSecretSpaceMode: Boolean = false,
    onBack: () -> Unit,
    onSendMessage: (String, String, Long, String) -> Unit,
    onTriggerScreenshotAlert: () -> Unit = {},
    onReactMessage: (ChatMessageItem, String) -> Unit,
    onDeleteMessage: (ChatMessageItem) -> Unit = {},
    onStartAudioCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    editedMessageIds: Set<String> = emptySet(),
    serverPinnedMessageId: String? = null,
    serverPeerNickname: String = "",
    onEditMessage: (ChatMessageItem, String) -> Unit = { _, _ -> },
    onTogglePinMessage: (String) -> Unit = {},
    onSaveNickname: (String) -> Unit = {},
    isPremiumMax: Boolean = false,
    onOpenUpgradePremium: () -> Unit = {},
    typingPeerUsername: String = "",
    onTypingChanged: (Boolean) -> Unit = {},
    isLoadingOlderMessages: Boolean = false,
    onLoadOlderMessages: () -> Unit = {}
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    var textInput by remember { mutableStateOf("") }
    var replyingToMessage by remember { mutableStateOf<ChatMessageItem?>(null) }
    var activeReactionTargetId by remember { mutableStateOf<String?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordedSeconds by remember { mutableIntStateOf(1) }
    var vanishModeActive by remember { mutableStateOf(isSecretSpaceMode) }
    var watchPartyActive by remember { mutableStateOf(false) }
    var watchPartyReelIndex by remember { mutableIntStateOf(0) }
    var watchPartyFloatingEmoji by remember { mutableStateOf("") }
    var selectedChatTheme by remember(isPremiumMax, glass.diwaliFestiveMode) {
        mutableStateOf(if (isPremiumMax && glass.diwaliFestiveMode) "DIWALI_GOLD" else "DEFAULT")
    }
    var showChatThemePicker by remember { mutableStateOf(false) }
    var viewOncePhotoMode by remember { mutableStateOf(false) }
    var openedViewOnceIds by remember { mutableStateOf(setOf<String>()) }
    var playingVoiceMsgId by remember { mutableStateOf<String?>(null) }
    var playingVoiceProgressSec by remember { mutableIntStateOf(0) }
    // New Instagram DM Features State:
    var voicePlaybackSpeed by remember { mutableFloatStateOf(1.0f) } // 1.0f, 1.5f, 2.0f
    var localPinnedMessageId by remember(threadId) { mutableStateOf<String?>(null) }
    val pinnedMessageId = serverPinnedMessageId ?: localPinnedMessageId
    var editingMessage by remember { mutableStateOf<ChatMessageItem?>(null) }
    var editedMessageTexts by remember { mutableStateOf(mapOf<String, String>()) }
    var silentSendMode by remember { mutableStateOf(false) }
    var blendFeedActive by remember { mutableStateOf(false) }
    var localPeerNickname by remember(peerUsername) { mutableStateOf("") }
    val customPeerNickname = serverPeerNickname.ifBlank { localPeerNickname }
    var showNicknamePicker by remember { mutableStateOf(false) }

    val isDmActive = LocalMediaPlaybackActive.current
    val dmLifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(threadId) {
        onDispose {
            playingVoiceMsgId = null
            playingVoiceProgressSec = 0
            VibeoPlaybackCoordinator.releaseOwner("dm_voice")
        }
    }
    DisposableEffect(dmLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                playingVoiceMsgId = null
                playingVoiceProgressSec = 0
                VibeoPlaybackCoordinator.releaseOwner("dm_voice")
            }
        }
        dmLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            dmLifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    LaunchedEffect(isDmActive) {
        if (!isDmActive) {
            playingVoiceMsgId = null
            playingVoiceProgressSec = 0
            VibeoPlaybackCoordinator.releaseOwner("dm_voice")
        }
    }

    LaunchedEffect(playingVoiceMsgId, voicePlaybackSpeed, isDmActive) {
        val activeId = playingVoiceMsgId ?: return@LaunchedEffect
        if (!isDmActive) {
            playingVoiceMsgId = null
            playingVoiceProgressSec = 0
            return@LaunchedEffect
        }
        VibeoPlaybackCoordinator.claimOwner("dm_voice")
        val duration = messages.find { it.id == activeId }?.voiceDurationSec?.toInt()?.coerceAtLeast(1) ?: 5
        val tickDelayMs = (1000L / voicePlaybackSpeed).toLong().coerceAtLeast(350L)
        while (playingVoiceMsgId == activeId && playingVoiceProgressSec < duration && isDmActive) {
            delay(tickDelayMs)
            playingVoiceProgressSec += 1
        }
        if (playingVoiceMsgId == activeId && playingVoiceProgressSec >= duration) {
            playingVoiceMsgId = null
            playingVoiceProgressSec = 0
            VibeoPlaybackCoordinator.releaseOwner("dm_voice")
        }
    }

    val chatThemeBackgroundBrush = remember(selectedChatTheme, vanishModeActive, glass.backgroundColor) {
        when {
            vanishModeActive -> Brush.verticalGradient(listOf(Color(0xFF050508), Color(0xFF0B0F19)))
            selectedChatTheme == "DIWALI_GOLD" -> Brush.verticalGradient(listOf(Color(0xFF1F0D05), Color(0xFF120603), Color(0xFF2B1206)))
            selectedChatTheme == "CYBER_NEON" -> Brush.verticalGradient(listOf(Color(0xFF0F0728), Color(0xFF090418), Color(0xFF1B0B3B)))
            selectedChatTheme == "LOVE_ROSE" -> Brush.verticalGradient(listOf(Color(0xFF280818), Color(0xFF14040C), Color(0xFF330A1F)))
            selectedChatTheme == "STARRY_NIGHT" -> Brush.verticalGradient(listOf(Color(0xFF040D21), Color(0xFF020612), Color(0xFF091B3A)))
            else -> Brush.verticalGradient(listOf(glass.backgroundColor, glass.backgroundColor))
        }
    }

    val chatThemeBubbleBrush = remember(selectedChatTheme, glass.accentBrush) {
        when (selectedChatTheme) {
            "DIWALI_GOLD" -> Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFFF8C00)))
            "CYBER_NEON" -> Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFF06B6D4)))
            "LOVE_ROSE" -> Brush.linearGradient(listOf(Color(0xFFF43F5E), Color(0xFFEC4899)))
            "STARRY_NIGHT" -> Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF6366F1)))
            else -> glass.accentBrush
        }
    }
    val sentBubbleContentColor = remember(selectedChatTheme, glass.onAccentColor) {
        when (selectedChatTheme) {
            "DIWALI_GOLD" -> Color.Black
            "CYBER_NEON", "LOVE_ROSE", "STARRY_NIGHT" -> Color.White
            else -> glass.onAccentColor
        }
    }

    // Real-time typing indicator sync (debounced + cleared when leaving thread)
    LaunchedEffect(threadId, textInput) {
        val activeTyping = textInput.isNotBlank()
        onTypingChanged(activeTyping)
        if (activeTyping) {
            delay(3500L)
            onTypingChanged(false)
        }
    }
    androidx.compose.runtime.DisposableEffect(threadId) {
        onDispose { onTypingChanged(false) }
    }

    // Anti-Screenshot & Screen Recording Protection (FLAG_SECURE) when Vanish Mode or Secret Space is active
    androidx.compose.runtime.DisposableEffect(vanishModeActive, isSecretSpaceMode) {
        val window = (context as? android.app.Activity)?.window
        if (vanishModeActive || isSecretSpaceMode) {
            window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val dmMediaScope = rememberCoroutineScope()
    // Real Android Photo Picker for sending media in chat (Supports View-Once Mode & Cloud Persistence)
    val chatMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val isViewOnce = viewOncePhotoMode
            val replyTextSnapshot = replyingToMessage?.text ?: ""
            replyingToMessage = null
            dmMediaScope.launch {
                val resolvedUrl = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val mime = try { context.contentResolver.getType(uri) ?: "" } catch (_: Exception) { "" }
                    if (mime.startsWith("video/")) {
                        com.example.ui.components.InstagramImageProcessor.persistVideoUri(context, uri)
                    } else {
                        com.example.ui.components.InstagramImageProcessor.optimizeImageUri(
                            context = context,
                            sourceUri = uri,
                            maxDimension = 1080,
                            jpegQuality = 88
                        )
                    }
                }.ifBlank { uri.toString() }
                val isVid = com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(resolvedUrl)
                val captionLabel = when {
                    isViewOnce -> "🔥 [VIEW_ONCE] Sent a View-Once photo"
                    isVid -> "🎬 Sent a video"
                    else -> "📷 Sent a photo"
                }
                onSendMessage(captionLabel, resolvedUrl, 0L, replyTextSnapshot)
            }
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordedSeconds = 1
            while (isRecordingVoice && recordedSeconds < 60) {
                delay(1000)
                recordedSeconds += 1
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = chatThemeBackgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag("active_chat_screen")
    ) {
        // Conversation Header Bar (Focused on Peer Identity + Prominent HD Voice & Video Call Actions)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .liquidGlassPanel(cornerRadius = 20.dp, extraAlpha = 0.14f)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = glass.primaryTextColor)
                }

                val isGoldPeer = peerUserProfile?.isPremiumMax == true
                val peerBanner = if (isGoldPeer) {
                    ProfileBannerPreset.fromId(peerUserProfile?.profileBannerPreset ?: "MIDNIGHT_SAPPHIRE")
                } else {
                    ProfileBannerPreset.MIDNIGHT_SAPPHIRE
                }
                val isVerifiedPeer = peerUserProfile?.isVerified == true

                Box(modifier = Modifier.size(42.dp)) {
                    AsyncImage(
                        model = peerAvatar,
                        contentDescription = peerUsername,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(
                                2.dp,
                                if (isGoldPeer) Color(0xFFFBBF24) else peerBanner.ringColor,
                                CircleShape
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(CloseFriendsGreen)
                            .border(1.8.dp, glass.backgroundColor, CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showNicknamePicker = !showNicknamePicker }
                        .testTag("dm_nickname_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = customPeerNickname.ifBlank { peerFullName },
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isVerifiedPeer) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = if (isGoldPeer) "Vibeo Premium Gold Verified" else "Verified",
                                tint = if (isGoldPeer) Color(0xFFFBBF24) else VerifiedBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = if (vanishModeActive) {
                            "🤫 Vanish Mode Active"
                        } else if (customPeerNickname.isNotBlank()) {
                            "@$peerUsername • Online • 🏷️ Edit"
                        } else {
                            "@$peerUsername • Online • 🏷️ Nickname"
                        },
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (vanishModeActive) Color(0xFF10B981) else CloseFriendsGreen
                    )
                }
            }

            if (!peerUsername.equals("ALL_BROADCAST", ignoreCase = true)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    // Prominent Voice Call Capsule Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(CloseFriendsGreen.copy(alpha = 0.16f))
                            .border(1.dp, CloseFriendsGreen.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .iosSpringClickable(onClick = onStartAudioCall)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("start_audio_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Audio Call",
                            tint = CloseFriendsGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Voice",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor
                        )
                    }

                    // Prominent Video Call Capsule Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(glass.accentBrush)
                            .iosSpringClickable(onClick = onStartVideoCall)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("start_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "Video Call",
                            tint = glass.onAccentColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Video",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.onAccentColor
                        )
                    }
                }
            }
        }

        // Scrollable Quick Chat Features Strip (Blend, Watch Together, Theme, Vanish Mode, Nickname)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                ChatFeatureChip(
                    label = "🌀 Blend",
                    active = blendFeedActive,
                    activeBg = VibeoPink,
                    inactiveBg = glass.surfaceColor,
                    borderColor = VibeoPink,
                    textColor = if (blendFeedActive) Color.White else VibeoPink,
                    testTag = "dm_blend_button",
                    onClick = { blendFeedActive = !blendFeedActive }
                )
            }
            item {
                ChatFeatureChip(
                    label = "🍿 Watch",
                    active = watchPartyActive,
                    activeBg = Color(0xFFFBBF24),
                    inactiveBg = glass.surfaceColor,
                    borderColor = Color(0xFFFBBF24),
                    textColor = if (watchPartyActive) Color.Black else Color(0xFFFBBF24),
                    testTag = "watch_party_button",
                    onClick = { watchPartyActive = !watchPartyActive }
                )
            }
            item {
                ChatFeatureChip(
                    label = "🎨 Theme",
                    active = showChatThemePicker,
                    activeBg = glass.accentColor,
                    inactiveBg = glass.surfaceColor,
                    borderColor = glass.borderColor,
                    textColor = if (showChatThemePicker) glass.onAccentColor else glass.primaryTextColor,
                    testTag = "chat_theme_selector_button",
                    onClick = { showChatThemePicker = !showChatThemePicker }
                )
            }
            item {
                ChatFeatureChip(
                    label = if (vanishModeActive) "🤫 Vanish ON" else "🤫 Vanish",
                    active = vanishModeActive,
                    activeBg = Color(0xFF10B981),
                    inactiveBg = glass.surfaceColor,
                    borderColor = if (vanishModeActive) Color(0xFF10B981) else glass.borderColor,
                    textColor = if (vanishModeActive) Color.Black else glass.secondaryTextColor,
                    testTag = "dm_vanish_mode_button",
                    onClick = { vanishModeActive = !vanishModeActive }
                )
            }
            item {
                ChatFeatureChip(
                    label = "🏷️ Nickname",
                    active = showNicknamePicker,
                    activeBg = VerifiedBlue,
                    inactiveBg = glass.surfaceColor,
                    borderColor = glass.borderColor,
                    textColor = if (showNicknamePicker) Color.White else glass.primaryTextColor,
                    onClick = { showNicknamePicker = !showNicknamePicker }
                )
            }
        }

        // Instagram Custom Chat Nicknames Strip
        AnimatedVisibility(visible = showNicknamePicker) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .liquidGlassPanel(cornerRadius = 14.dp, extraAlpha = 0.12f)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("dm_nickname_picker_strip"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "" to "Original",
                    "Bestie ⚡" to "Bestie ⚡",
                    "Vibe Partner 🔥" to "Vibe 🔥",
                    "Creator VIP 👑" to "VIP 👑"
                ).forEach { (nickValue, chipLabel) ->
                    val selected = customPeerNickname == nickValue
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) VerifiedBlue else glass.surfaceColor)
                            .clickable {
                                localPeerNickname = nickValue
                                onSaveNickname(nickValue)
                                showNicknamePicker = false
                            }
                            .padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chipLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else glass.primaryTextColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Instagram Reels Blend Banner (Shared Personalized Reels Feed for Both Friends)
        AnimatedVisibility(visible = blendFeedActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .liquidGlassPanel(cornerRadius = 16.dp, extraAlpha = 0.14f)
                    .border(0.8.dp, VibeoPink.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("dm_blend_active_card"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🌀 @$currentUsername + @$peerUsername Blend",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = glass.primaryTextColor
                    )
                    Text(
                        text = "Shared Reels feed based on Reels you both love • Updated daily",
                        fontSize = 10.5.sp,
                        color = glass.secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(VibeoPink)
                            .clickable {
                                onSendMessage("🌀 Invited @$peerUsername to our shared Reels Blend!", "", 0L, "")
                                blendFeedActive = false
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("dm_send_blend_invite_btn")
                    ) {
                        Text(
                            text = "Invite",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "✕",
                        fontSize = 12.sp,
                        color = glass.secondaryTextColor,
                        modifier = Modifier.clickable { blendFeedActive = false }
                    )
                }
            }
        }

        // Pinned Message Banner at Top of Chat
        val pinnedMsg = remember(messages, pinnedMessageId) {
            messages.find { it.id == pinnedMessageId }
        }
        if (pinnedMsg != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 3.dp)
                    .liquidGlassPanel(cornerRadius = 12.dp, extraAlpha = 0.10f)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("dm_pinned_message_banner"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📌 Pinned: ${editedMessageTexts[pinnedMsg.id] ?: pinnedMsg.text}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = glass.primaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Unpin ✕",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.accentColor,
                    modifier = Modifier.clickable {
                        localPinnedMessageId = null
                        onTogglePinMessage(pinnedMsg.id)
                    }
                )
            }
        }

        // Expandable Chat Wallpaper / Theme Strip
        AnimatedVisibility(visible = showChatThemePicker) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .liquidGlassPanel(cornerRadius = 16.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "DEFAULT" to "✨ Glass",
                    "DIWALI_GOLD" to "🪔 Diwali",
                    "CYBER_NEON" to "💜 Neon",
                    "LOVE_ROSE" to "💖 Rose",
                    "STARRY_NIGHT" to "🌌 Night"
                ).forEach { (themeKey, label) ->
                    val isLockedChatTheme = !isPremiumMax && themeKey != "DEFAULT"
                    val active = selectedChatTheme == themeKey && !isLockedChatTheme
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) VibeoPink else glass.surfaceColor)
                            .clickable {
                                if (isLockedChatTheme) {
                                    showChatThemePicker = false
                                    onOpenUpgradePremium()
                                } else {
                                    selectedChatTheme = themeKey
                                    showChatThemePicker = false
                                }
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isLockedChatTheme) "🔒 $label" else label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (active) Color.White else glass.primaryTextColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Anti-Screenshot & Screen Recording Protection Banner + Test Trigger when Protected Mode is ON
        AnimatedVisibility(visible = vanishModeActive || isSecretSpaceMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF10B981).copy(alpha = 0.14f))
                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🛡️ Anti-Screenshot Guard Active • Watermark @$currentUsername",
                    color = Color(0xFF10B981),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(HeartRed.copy(alpha = 0.22f))
                        .border(0.8.dp, HeartRed, RoundedCornerShape(8.dp))
                        .clickable { onTriggerScreenshotAlert() }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("simulate_screenshot_alert_button")
                ) {
                    Text(
                        text = "Test Alert",
                        color = HeartRed,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // "Watch Together" Live Synchronized Reel Watch Party Floating Player inside DM Chat
        AnimatedVisibility(visible = watchPartyActive) {
            val partyReels = remember(reels) {
                reels.ifEmpty {
                    listOf(
                        com.example.data.model.PostItem(
                            id = "party_demo_1",
                            creatorUsername = peerUsername,
                            caption = "Late night Watch Party vibes with @$peerUsername 🍿🔥 #WatchTogether",
                            mediaUrls = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=900&auto=format&fit=crop&q=80",
                            audioTitle = "Kesariya • Arijit Singh [0:42-0:57]"
                        )
                    )
                }
            }
            val currentPartyReel = partyReels[watchPartyReelIndex % partyReels.size]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF11131A))
                    .border(1.2.dp, Color(0xFFFBBF24).copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                    .padding(12.dp)
                    .testTag("watch_together_player_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🍿 Watch Together • Synced with @$peerUsername (${(watchPartyReelIndex % partyReels.size) + 1}/${partyReels.size})",
                        color = Color(0xFFFBBF24),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Close ✕",
                        color = glass.secondaryTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { watchPartyActive = false }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                ) {
                    AsyncImage(
                        model = currentPartyReel.mediaUrlList.firstOrNull() ?: "",
                        contentDescription = currentPartyReel.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "@${currentPartyReel.creatorUsername} • 🎵 ${currentPartyReel.audioTitle.substringBefore(" [")}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = currentPartyReel.caption,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (watchPartyFloatingEmoji.isNotBlank()) {
                        Text(
                            text = watchPartyFloatingEmoji,
                            fontSize = 42.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("🔥", "😂", "😍", "🍿", "💯").forEach { emo ->
                            Text(
                                text = emo,
                                fontSize = 18.sp,
                                modifier = Modifier.clickable {
                                    watchPartyFloatingEmoji = emo
                                    onSendMessage("🍿 Reacted $emo in Watch Party to @${currentPartyReel.creatorUsername}'s Reel", "", 0L, "")
                                }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(glass.surfaceColor)
                                .clickable {
                                    watchPartyReelIndex = if (watchPartyReelIndex > 0) watchPartyReelIndex - 1 else partyReels.lastIndex
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("◀ Prev", color = glass.primaryTextColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFBBF24))
                                .clickable {
                                    watchPartyReelIndex = (watchPartyReelIndex + 1) % partyReels.size
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("Next Reel ▶", color = Color.Black, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Peer Active Note Banner inside Chat
        if (peerNoteText.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .liquidGlassPanel(cornerRadius = 14.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "💬 @$peerUsername's Note: \"$peerNoteText\"",
                    fontSize = 12.sp,
                    color = glass.primaryTextColor,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Reply",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.accentColor,
                    modifier = Modifier.clickable {
                        textInput = "Replying to your note \"$peerNoteText\": "
                    }
                )
            }
        }

        // Creator Broadcast Channel Interactive Fan Poll & Reaction Card (when inside broadcast_channel)
        if (threadId == "broadcast_channel") {
            var broadcastVotedOption by remember { mutableStateOf("") }
            var fireCount by remember { mutableIntStateOf(42) }
            var heartCount by remember { mutableIntStateOf(89) }
            var rocketCount by remember { mutableIntStateOf(31) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.14f)
                    .border(1.dp, VerifiedBlue.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(12.dp)
                    .testTag("broadcast_channel_poll_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📢 CREATOR BROADCAST POLL • LIVE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = VerifiedBlue
                    )
                    Text(
                        text = "1.4K Members",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = glass.secondaryTextColor
                    )
                }
                Text(
                    text = "Which Reel series should we drop this weekend? 🎬🔥",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = glass.primaryTextColor
                )
                val optAPct = if (broadcastVotedOption == "A") 69 else 68
                val optBPct = 100 - optAPct
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("A", "🎬 Cinematic Vlog", optAPct),
                        Triple("B", "⚡ Behind-The-Scenes", optBPct)
                    ).forEach { (key, label, pct) ->
                        val picked = broadcastVotedOption == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (picked) VerifiedBlue.copy(alpha = 0.28f) else glass.surfaceColor
                                )
                                .border(
                                    width = if (picked) 1.2.dp else 0.8.dp,
                                    color = if (picked) VerifiedBlue else glass.borderColor,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { broadcastVotedOption = key }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.primaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (broadcastVotedOption.isNotEmpty()) {
                                    Text(
                                        text = "$pct%",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VerifiedBlue
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Triple("🔥", fireCount) { fireCount += 1 },
                        Triple("❤️", heartCount) { heartCount += 1 },
                        Triple("🚀", rocketCount) { rocketCount += 1 }
                    ).forEach { (emoji, count, onIncrement) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(glass.surfaceColor)
                                .border(0.8.dp, glass.borderColor, RoundedCornerShape(50))
                                .clickable { onIncrement() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$emoji $count",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = glass.primaryTextColor
                            )
                        }
                    }
                }
            }
        }

        val incomingBubbleBrush = remember(glass.cardColor, glass.surfaceColor) {
            Brush.linearGradient(colors = listOf(glass.cardColor, glass.surfaceColor))
        }
        val sentBubbleShape = remember {
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 4.dp)
        }
        val receivedBubbleShape = remember {
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 20.dp)
        }

        // Messages List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("dm_messages_lazy_column"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isNotEmpty()) {
                item(key = "dm_load_older_messages_header") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(glass.surfaceColor)
                                .border(0.8.dp, glass.borderColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                                .clickable(enabled = !isLoadingOlderMessages) { onLoadOlderMessages() }
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                                .testTag("dm_load_older_messages_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isLoadingOlderMessages) "⏳ Loading history..." else "↻ Load older messages",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = glass.secondaryTextColor
                            )
                        }
                    }
                }
            }
            if (messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AsyncImage(
                                model = peerAvatar,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, glass.accentColor, CircleShape)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "@$peerUsername",
                                color = glass.primaryTextColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Send a message from @$currentUsername to @$peerUsername.\nSwitch to @$peerUsername anytime to reply!",
                                color = glass.secondaryTextColor,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            items(
                items = messages.distinctBy { it.id },
                key = { it.id },
                contentType = { "dm_message_bubble" }
            ) { msg ->
                val isSentByMe = msg.senderUsername.equals(currentUsername, ignoreCase = true) ||
                    (msg.senderUsername.isBlank() && msg.senderId == currentUserId)
                var swipeOffsetX by remember(msg.id) { mutableFloatStateOf(0f) }
                val animatedSwipeXState = androidx.compose.animation.core.animateFloatAsState(
                    targetValue = swipeOffsetX,
                    animationSpec = glass.scaledSpring(),
                    label = "swipe_to_reply"
                )
                val showSwipeReplyIcon by remember(msg.id) {
                    derivedStateOf { !isSentByMe && animatedSwipeXState.value > 14f }
                }
                val showOutgoingSwipeReplyIcon by remember(msg.id) {
                    derivedStateOf { isSentByMe && animatedSwipeXState.value < -14f }
                }
                val bubbleShape = if (isSentByMe) sentBubbleShape else receivedBubbleShape

                Column(
                    horizontalAlignment = if (isSentByMe) Alignment.End else Alignment.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(msg.id) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (kotlin.math.abs(swipeOffsetX) > 48f) {
                                        replyingToMessage = msg
                                    }
                                    swipeOffsetX = 0f
                                },
                                onDragCancel = { swipeOffsetX = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    val next = swipeOffsetX + dragAmount * 0.65f
                                    swipeOffsetX = if (isSentByMe) {
                                        next.coerceIn(-76f, 0f)
                                    } else {
                                        next.coerceIn(0f, 76f)
                                    }
                                }
                            )
                        }
                ) {
                    if (msg.replyToText.isNotBlank()) {
                        Text(
                            text = "↪ Replying to: ${msg.replyToText}",
                            fontSize = 10.sp,
                            color = glass.secondaryTextColor,
                            modifier = Modifier.padding(bottom = 3.dp, start = 6.dp, end = 6.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showSwipeReplyIcon) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = "Swipe Reply",
                                tint = VibeoPink,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Box(
                            modifier = Modifier.offset {
                                IntOffset(animatedSwipeXState.value.roundToInt(), 0)
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .clip(bubbleShape)
                                    .background(
                                        brush = if (isSentByMe) chatThemeBubbleBrush else incomingBubbleBrush
                                    )
                                    .border(
                                        width = if (isSentByMe) 0.dp else 1.dp,
                                        color = if (isSentByMe) Color.Transparent else glass.borderColor,
                                        shape = bubbleShape
                                    )
                                    .pointerInput(msg.id) {
                                        detectTapGestures(
                                            onTap = {
                                                activeReactionTargetId = if (activeReactionTargetId == msg.id) null else msg.id
                                            },
                                            onDoubleTap = { onReactMessage(msg, "❤️") },
                                            onLongPress = {
                                                activeReactionTargetId = if (activeReactionTargetId == msg.id) null else msg.id
                                            }
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                            if (msg.mediaUrl.isNotBlank()) {
                                val isViewOnceMsg = msg.text.contains("[VIEW_ONCE]")
                                val isAlreadyOpened = openedViewOnceIds.contains(msg.id)
                                if (isViewOnceMsg && isAlreadyOpened) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.25f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "🔒 Opened • View Once Expired",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSentByMe) sentBubbleContentColor else glass.secondaryTextColor
                                        )
                                    }
                                } else {
                                    AsyncImage(
                                        model = msg.mediaUrl,
                                        contentDescription = "Shared Media",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 200.dp, height = 145.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = isViewOnceMsg) {
                                                openedViewOnceIds = openedViewOnceIds + msg.id
                                            }
                                    )
                                    if (isViewOnceMsg) {
                                        Text(
                                            text = "🔥 View Once Photo • Tap image to mark opened",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSentByMe) sentBubbleContentColor else VibeoPink,
                                            modifier = Modifier.padding(top = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }

                            if (msg.voiceDurationSec > 0) {
                                val isPlayingThisVoice = playingVoiceMsgId == msg.id
                                val totalDur = msg.voiceDurationSec.toInt().coerceAtLeast(1)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clickable {
                                            playingVoiceMsgId = if (isPlayingThisVoice) null else msg.id
                                        }
                                        .testTag("voice_note_bubble_${msg.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (isSentByMe) Color.Black.copy(alpha = 0.2f) else VibeoPink),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isPlayingThisVoice) "⏸" else "▶",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (isPlayingThisVoice) "ılılılı🔊ılılılı" else "ılılılılılılı",
                                            fontFamily = RobotoMonoFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSentByMe) sentBubbleContentColor else glass.primaryTextColor
                                        )
                                        Text(
                                            text = if (isPlayingThisVoice) "${playingVoiceProgressSec}s / ${totalDur}s • Playing" else "${totalDur}s • Tap to Play",
                                            fontFamily = RobotoMonoFontFamily,
                                            fontSize = 9.5.sp,
                                            color = if (isSentByMe) sentBubbleContentColor.copy(alpha = 0.78f) else glass.secondaryTextColor
                                        )
                                    }
                                    // Instagram 1x / 1.5x / 2x Voice Note Speed Pill
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.22f))
                                            .clickable {
                                                voicePlaybackSpeed = when (voicePlaybackSpeed) {
                                                    1.0f -> 1.5f
                                                    1.5f -> 2.0f
                                                    else -> 1.0f
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                            .testTag("voice_speed_pill_${msg.id}")
                                    ) {
                                        Text(
                                            text = if (voicePlaybackSpeed == 1.5f) "1.5x" else "${voicePlaybackSpeed.toInt()}x",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            } else {
                                val displayedMsgText = (editedMessageTexts[msg.id] ?: msg.text)
                                    .replace("[VIEW_ONCE] ", "")
                                val isEdited = editedMessageIds.contains(msg.id) || editedMessageTexts.containsKey(msg.id)
                                val isPinned = pinnedMessageId == msg.id
                                val isVideoCallLog = displayedMsgText.startsWith("📹")
                                val isVoiceCallLog = displayedMsgText.startsWith("📞")

                                if (isVideoCallLog || isVoiceCallLog) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .padding(vertical = 2.dp)
                                            .testTag("dm_call_log_card_${msg.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isVideoCallLog) VibeoPink.copy(alpha = 0.22f)
                                                    else CloseFriendsGreen.copy(alpha = 0.22f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isVideoCallLog) Icons.Default.Videocam else Icons.Default.Call,
                                                contentDescription = null,
                                                tint = if (isVideoCallLog) Color.White else CloseFriendsGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f, fill = false)) {
                                            Text(
                                                text = displayedMsgText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSentByMe) sentBubbleContentColor else glass.primaryTextColor
                                            )
                                            Text(
                                                text = "🔒 Private Call Log • TLS Protected • Tap to call back",
                                                fontSize = 10.sp,
                                                color = if (isSentByMe) sentBubbleContentColor.copy(alpha = 0.78f) else glass.secondaryTextColor
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.Black.copy(alpha = 0.25f))
                                                .clickable {
                                                    if (isVideoCallLog) onStartVideoCall() else onStartAudioCall()
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("dm_call_again_button_${msg.id}")
                                        ) {
                                            Text(
                                                text = "Call Again",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                } else {
                                    Column {
                                        Text(
                                            text = displayedMsgText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSentByMe) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSentByMe) sentBubbleContentColor else glass.primaryTextColor
                                        )
                                        val deliveryLabel = when {
                                            !isSentByMe -> null
                                            msg.isSeen || msg.deliveryState == "SEEN" -> "✓✓ Seen"
                                            msg.deliveryState == "DELIVERED" -> "✓✓"
                                            msg.deliveryState == "QUEUED" -> "⏳ Queued"
                                            else -> "✓ Sent"
                                        }
                                        if (isEdited || isPinned || deliveryLabel != null) {
                                            Text(
                                                text = listOfNotNull(
                                                    if (isPinned) "📌 Pinned" else null,
                                                    if (isEdited) "Edited" else null,
                                                    deliveryLabel
                                                ).joinToString(" • "),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSentByMe) sentBubbleContentColor.copy(alpha = 0.72f) else glass.secondaryTextColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                            if (msg.reactionEmoji.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(y = 10.dp)
                                        .clip(CircleShape)
                                        .background(glass.cardColor)
                                        .border(1.dp, glass.borderColor, CircleShape)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(text = msg.reactionEmoji, fontSize = 12.sp)
                                }
                            }
                        }

                        if (showOutgoingSwipeReplyIcon) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = "Swipe Reply",
                                tint = VibeoPink,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Reaction Picker, Reply, Pin, Edit, Copy & Unsend Bar on Tap/Long Press
                    AnimatedVisibility(visible = activeReactionTargetId == msg.id) {
                        Row(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .liquidGlassPanel(cornerRadius = 18.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("❤️", "😂", "😮", "😢", "👏", "🔥").forEach { emoji ->
                                Text(
                                    text = emoji,
                                    fontSize = 16.sp,
                                    modifier = Modifier.clickable {
                                        onReactMessage(msg, emoji)
                                        activeReactionTargetId = null
                                    }
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = "Reply",
                                tint = glass.primaryTextColor,
                                modifier = Modifier
                                    .size(17.dp)
                                    .clickable {
                                        replyingToMessage = msg
                                        activeReactionTargetId = null
                                    }
                            )
                            Text(
                                text = if (pinnedMessageId == msg.id) "📌 Unpin" else "📌 Pin",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24),
                                modifier = Modifier
                                    .clickable {
                                        localPinnedMessageId = if (localPinnedMessageId == msg.id) null else msg.id
                                        onTogglePinMessage(msg.id)
                                        activeReactionTargetId = null
                                    }
                                    .testTag("dm_pin_message_action")
                            )
                            if (isSentByMe && msg.voiceDurationSec == 0L) {
                                Text(
                                    text = "✏️ Edit",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CloseFriendsGreen,
                                    modifier = Modifier
                                        .clickable {
                                            editingMessage = msg
                                            textInput = editedMessageTexts[msg.id] ?: msg.text
                                            activeReactionTargetId = null
                                        }
                                        .testTag("dm_edit_message_action")
                                )
                            }
                            Text(
                                text = "📋 Copy",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = VerifiedBlue,
                                modifier = Modifier.clickable {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Message", editedMessageTexts[msg.id] ?: msg.text))
                                    activeReactionTargetId = null
                                }
                            )
                            Text(
                                text = "🗑️ Unsend",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = HeartRed,
                                modifier = Modifier.clickable {
                                    onDeleteMessage(msg)
                                    activeReactionTargetId = null
                                }
                            )
                        }
                    }
                }
            }

            // Seen Indicator + Live Typing Wave Footer
            item(key = "chat_seen_and_typing_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    if (messages.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            AsyncImage(
                                model = peerAvatar,
                                contentDescription = "Seen by $peerUsername",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = "Seen by @$peerUsername ✓✓",
                                fontSize = 10.sp,
                                color = glass.secondaryTextColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = typingPeerUsername.isNotBlank(),
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .liquidGlassPanel(cornerRadius = 14.dp)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("dm_peer_typing_indicator")
                        ) {
                            Text(
                                text = "💬 @${typingPeerUsername.ifBlank { peerUsername }} is typing...",
                                fontSize = 10.sp,
                                color = CloseFriendsGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Editing or Replying Banner
        val activeEditTarget = editingMessage
        if (activeEditTarget != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 3.dp)
                    .liquidGlassPanel(cornerRadius = 12.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "✏️ Editing message: ${activeEditTarget.text}",
                    fontSize = 11.sp,
                    color = CloseFriendsGreen,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel Edit",
                    tint = glass.primaryTextColor,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable {
                            editingMessage = null
                            textInput = ""
                        }
                )
            }
        } else {
            replyingToMessage?.let { target ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                        .liquidGlassPanel(cornerRadius = 12.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Replying to: ${target.text}",
                        fontSize = 11.sp,
                        color = glass.secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel Reply",
                        tint = glass.primaryTextColor,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { replyingToMessage = null }
                    )
                }
            }
        }

        // Voice Recording Banner
        AnimatedVisibility(visible = isRecordingVoice) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .liquidGlassPanel(cornerRadius = 16.dp)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🔴 Recording Voice Note... ${recordedSeconds}s",
                    fontFamily = RobotoMonoFontFamily,
                    fontSize = 12.sp,
                    color = HeartRed,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = {
                        isRecordingVoice = false
                        onSendMessage("", "", recordedSeconds.toLong(), replyingToMessage?.text ?: "")
                        replyingToMessage = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CloseFriendsGreen)
                ) {
                    Text("Send Voice", fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }

        var showStickerAndPollTray by remember { mutableStateOf(false) }
        AnimatedVisibility(visible = showStickerAndPollTray) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 3.dp)
                    .liquidGlassPanel(cornerRadius = 14.dp, extraAlpha = 0.12f)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("dm_sticker_poll_tray"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val quickTrayItems = listOf(
                    "📊 Poll" to "📊 Poll: Weekend hangout plan? • Vote 🔥 or ⚡",
                    "📍 Live 1h" to "📍 Live Location Shared (Active for 1h • Real-Time Pin)",
                    "🕒 Schedule" to "🕒 [Scheduled for 8:00 PM] Hey @$peerUsername, check out the new drop! 🔥",
                    "🚀 Vibe" to "✨ [Sticker] 🚀 Vibe Check 100%",
                    "👑 GOAT" to "✨ [Sticker] 👑 Certified GOAT",
                    "💯 Real" to "✨ [Sticker] 💯 Real One"
                )
                items(quickTrayItems) { (chipTitle, payloadText) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(glass.surfaceColor)
                            .border(0.7.dp, glass.borderColor, RoundedCornerShape(10.dp))
                            .clickable {
                                onSendMessage(payloadText, "", 0L, replyingToMessage?.text ?: "")
                                replyingToMessage = null
                                showStickerAndPollTray = false
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chipTitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = glass.primaryTextColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Minimalist Liquid Glass Message Composer Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    chatMediaPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Default.Image, contentDescription = "Send Photo or Video", tint = glass.accentColor)
            }

            // Cutout Stickers & Chat Poll Tray Toggle ("✨")
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (showStickerAndPollTray) glass.accentColor else glass.surfaceColor)
                    .border(0.8.dp, if (showStickerAndPollTray) glass.accentColor else glass.borderColor, RoundedCornerShape(10.dp))
                    .clickable { showStickerAndPollTray = !showStickerAndPollTray }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("dm_sticker_poll_toggle")
            ) {
                Text(
                    text = "✨",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (showStickerAndPollTray) glass.onAccentColor else glass.primaryTextColor
                )
            }

            // View-Once Photo Toggle Chip ("1x 🔥")
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (viewOncePhotoMode) VibeoPink else glass.surfaceColor)
                    .border(0.8.dp, if (viewOncePhotoMode) VibeoPink else glass.borderColor, RoundedCornerShape(10.dp))
                    .clickable { viewOncePhotoMode = !viewOncePhotoMode }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("dm_view_once_toggle")
            ) {
                Text(
                    text = if (viewOncePhotoMode) "🔥1x" else "1x",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (viewOncePhotoMode) Color.White else glass.secondaryTextColor
                )
            }

            // Silent Message Toggle Chip ("🔕 @silent")
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (silentSendMode) Color(0xFF6366F1) else glass.surfaceColor)
                    .border(0.8.dp, if (silentSendMode) Color(0xFF818CF8) else glass.borderColor, RoundedCornerShape(10.dp))
                    .clickable { silentSendMode = !silentSendMode }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("dm_silent_mode_toggle")
            ) {
                Text(
                    text = if (silentSendMode) "🔕 Silent" else "🔕",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (silentSendMode) Color.White else glass.secondaryTextColor
                )
            }

            IconButton(
                onClick = { isRecordingVoice = !isRecordingVoice },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (isRecordingVoice) Icons.Default.Close else Icons.Default.Mic,
                    contentDescription = "Voice Note",
                    tint = if (isRecordingVoice) HeartRed else glass.primaryTextColor
                )
            }

            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = {
                    Text(
                        text = when {
                            editingMessage != null -> "Edit message..."
                            silentSendMode -> "Silent message (@silent)..."
                            else -> "Message @$peerUsername..."
                        },
                        color = glass.secondaryTextColor,
                        fontSize = 13.sp
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = glass.accentColor,
                    unfocusedBorderColor = glass.borderColor,
                    focusedTextColor = glass.primaryTextColor,
                    unfocusedTextColor = glass.primaryTextColor
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("dm_message_input")
            )

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = {
                    val editTarget = editingMessage
                    if (editTarget != null && textInput.isNotBlank()) {
                        val trimmed = textInput.trim()
                        editedMessageTexts = editedMessageTexts + (editTarget.id to trimmed)
                        onEditMessage(editTarget, trimmed)
                        editingMessage = null
                        textInput = ""
                    } else if (textInput.isNotBlank()) {
                        val finalMsgText = if (silentSendMode) "🔕 ${textInput.trim()}" else textInput.trim()
                        onSendMessage(finalMsgText, "", 0L, replyingToMessage?.text ?: "")
                        textInput = ""
                        replyingToMessage = null
                    } else {
                        onSendMessage("❤️", "", 0L, "")
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(glass.accentBrush)
                    .testTag("dm_send_button")
            ) {
                Icon(
                    imageVector = if (textInput.isNotBlank()) Icons.AutoMirrored.Filled.Send else Icons.Default.Favorite,
                    contentDescription = "Send",
                    tint = glass.onAccentColor
                )
            }
        }
    }
}

@Composable
private fun ChatFeatureChip(
    label: String,
    active: Boolean,
    activeBg: Color,
    inactiveBg: Color,
    borderColor: Color,
    textColor: Color,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val baseMod = Modifier
        .clip(RoundedCornerShape(10.dp))
        .background(if (active) activeBg else inactiveBg)
        .border(0.8.dp, borderColor, RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 9.dp, vertical = 5.dp)
    Box(modifier = if (testTag != null) baseMod.testTag(testTag) else baseMod) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
private fun WebRtcVideoSurface(
    eglContext: org.webrtc.EglBase.Context,
    videoTrack: org.webrtc.VideoTrack,
    isMirrored: Boolean,
    isOverlayMedia: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val renderer = remember(eglContext) {
        org.webrtc.SurfaceViewRenderer(context).apply {
            init(eglContext, null)
            setScalingType(org.webrtc.RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            setEnableHardwareScaler(true)
            setZOrderMediaOverlay(isOverlayMedia)
        }
    }

    DisposableEffect(renderer, isMirrored) {
        renderer.setMirror(isMirrored)
        onDispose {}
    }

    DisposableEffect(renderer, videoTrack) {
        try {
            videoTrack.addSink(renderer)
        } catch (_: Throwable) {}
        onDispose {
            try {
                videoTrack.removeSink(renderer)
            } catch (_: Throwable) {}
        }
    }

    DisposableEffect(renderer) {
        onDispose {
            try {
                renderer.release()
            } catch (_: Throwable) {}
        }
    }

    AndroidView(
        factory = { renderer },
        modifier = modifier
    )
}

@Composable
fun IncomingCallOverlay(
    invite: com.example.ui.viewmodel.IncomingCallInviteState,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    LaunchedEffect(invite.callId) {
        VibeoPlaybackCoordinator.stopAll()
    }
    val context = LocalContext.current
    val requiredPerms = remember(invite.isVideoCall) {
        buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (invite.isVideoCall) add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }.toTypedArray()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onAccept()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "incoming_call_ring")
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "incoming_ring_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF070B19), Color(0xFF140D28), Color(0xFF05070E))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("incoming_call_overlay")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(CloseFriendsGreen.copy(alpha = 0.16f))
                    .border(1.dp, CloseFriendsGreen.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (invite.isVideoCall) "📹 Incoming HD Video Call" else "📞 Incoming HD Voice Call",
                    color = CloseFriendsGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                            alpha = (1.3f - ringScale).coerceIn(0f, 0.7f)
                        }
                        .clip(CircleShape)
                        .border(2.5.dp, CloseFriendsGreen, CircleShape)
                )
                AsyncImage(
                    model = invite.callerAvatar,
                    contentDescription = invite.callerUsername,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .border(3.dp, CloseFriendsGreen, CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = invite.callerFullName,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "@${invite.callerUsername} • 🔒 Private Call (DTLS-SRTP)",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 42.dp, start = 28.dp, end = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onDecline,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(HeartRed)
                        .testTag("incoming_call_decline_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "Decline Call",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Decline", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        val allGranted = requiredPerms.all {
                            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                        }
                        if (allGranted) {
                            onAccept()
                        } else {
                            permissionLauncher.launch(requiredPerms)
                        }
                    },
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(CloseFriendsGreen)
                        .testTag("incoming_call_accept_button")
                ) {
                    Icon(
                        imageVector = if (invite.isVideoCall) Icons.Default.Videocam else Icons.Default.Call,
                        contentDescription = "Answer Call",
                        tint = Color.Black,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Answer", color = CloseFriendsGreen, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun CallSimulatorOverlay(
    callState: ActiveCallSimulatorState,
    userAvatarUrl: String,
    reels: List<com.example.data.model.PostItem> = emptyList(),
    eglContext: org.webrtc.EglBase.Context? = null,
    localVideoTrack: org.webrtc.VideoTrack? = null,
    remoteVideoTrack: org.webrtc.VideoTrack? = null,
    liveMicLevel: Float = 0.5f,
    onPermissionsGranted: () -> Unit = {},
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleCameraPreview: () -> Unit,
    onToggleVideoMode: () -> Unit = {},
    onFlipCamera: () -> Unit = {},
    onCycleAudioRoute: () -> Unit = onToggleSpeaker,
    onToggleNoiseSuppression: () -> Unit = {},
    onToggleScreenShare: () -> Unit = {},
    onToggleWatchParty: () -> Unit = {},
    onSelectVideoFilter: (String) -> Unit = {},
    onSetPipMinimized: (Boolean) -> Unit = {},
    onSendCallEmoji: (String) -> Unit,
    onEndCall: (String) -> Unit
) {
    LaunchedEffect(callState.callId) {
        VibeoPlaybackCoordinator.stopAll()
    }
    val glass = LocalLiquidGlass.current
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val callPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasMicPermission = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        onPermissionsGranted()
    }

    LaunchedEffect(callState.callId, callState.isVideoCall) {
        val needed = buildList {
            if (!hasMicPermission) add(Manifest.permission.RECORD_AUDIO)
            if (callState.isVideoCall && !hasCameraPermission) add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }
        if (needed.isNotEmpty()) {
            try {
                callPermLauncher.launch(needed.toTypedArray())
            } catch (_: Throwable) {}
        }
    }

    var elapsedSec by remember(callState.startedAtEpochMs) {
        val initial = ((System.currentTimeMillis() - callState.startedAtEpochMs) / 1000L).toInt().coerceAtLeast(0)
        mutableIntStateOf(initial)
    }
    var localPipMinimized by remember { mutableStateOf(false) }
    val isPipMinimized = callState.isPipMinimized || localPipMinimized

    fun setMinimized(minimized: Boolean) {
        localPipMinimized = minimized
        onSetPipMinimized(minimized)
    }

    LaunchedEffect(callState.startedAtEpochMs) {
        while (true) {
            delay(1000)
            elapsedSec += 1
        }
    }

    val minutes = elapsedSec / 60
    val seconds = elapsedSec % 60
    val formattedTimer = String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)

    // Draggable PiP offset for minimized call bubble
    var pipDragOffsetX by remember { mutableFloatStateOf(0f) }
    var pipDragOffsetY by remember { mutableFloatStateOf(0f) }

    // Draggable Self-Camera Preview offset inside full-screen Video Call
    var selfPreviewOffsetX by remember { mutableFloatStateOf(0f) }
    var selfPreviewOffsetY by remember { mutableFloatStateOf(0f) }

    // Co-Watch Reel Index inside Call
    var coWatchIndex by remember { mutableIntStateOf(0) }
    var showVideoFilterBar by remember { mutableStateOf(false) }

    // Animated rising reaction emoji state
    val latestEmojiCount = callState.floatingEmojis.size
    var showEmojiBurst by remember { mutableStateOf(false) }
    LaunchedEffect(latestEmojiCount) {
        if (latestEmojiCount > 0) {
            showEmojiBurst = true
            delay(2200)
            showEmojiBurst = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "call_studio_pulse")
    val sonarPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonar_ring_pulse"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "voice_waveform_phase"
    )

    if (isPipMinimized) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            contentAlignment = Alignment.TopEnd
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .offset { IntOffset(pipDragOffsetX.roundToInt(), pipDragOffsetY.roundToInt()) }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            pipDragOffsetX = (pipDragOffsetX + dragAmount.x).coerceIn(-680f, 80f)
                            pipDragOffsetY = (pipDragOffsetY + dragAmount.y).coerceIn(-40f, 1200f)
                        }
                    }
                    .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.34f)
                    .border(
                        1.5.dp,
                        if (callState.isVideoCall) VibeoPink else CloseFriendsGreen,
                        RoundedCornerShape(24.dp)
                    )
                    .clickable { setMinimized(false) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("call_pip_minimized_bubble")
            ) {
                Box(modifier = Modifier.size(40.dp)) {
                    AsyncImage(
                        model = callState.peerAvatar,
                        contentDescription = callState.peerUsername,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.5.dp, CloseFriendsGreen, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(if (callState.isVideoCall) VibeoPink else CloseFriendsGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (callState.isVideoCall) Icons.Default.Videocam else Icons.Default.Call,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(8.dp)
                        )
                    }
                }
                Column(modifier = Modifier.clickable { setMinimized(false) }) {
                    Text(
                        text = callState.peerFullName.ifBlank { "@${callState.peerUsername}" },
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = "🟢 ${if (callState.isVideoCall) "HD Video" else "HD Voice"} • $formattedTimer (Tap to Expand)",
                        color = CloseFriendsGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (callState.isMuted) HeartRed else Color.White.copy(alpha = 0.16f))
                        .testTag("call_pip_mute_button")
                ) {
                    Icon(
                        imageVector = if (callState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mute",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(
                    onClick = { onEndCall(formattedTimer) },
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(HeartRed)
                        .testTag("call_pip_end_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "End Call",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        return
    }

    val activeFilterColorFilter = remember(callState.videoFilterPreset) {
        com.example.ui.theme.ColorGraderEngine.buildColorFilter(callState.videoFilterPreset)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060812))
            .testTag("call_simulator_overlay")
    ) {
        // Background Layer: Real Remote WebRTC Video Stream OR Local Camera Preview OR Spatial Avatar Backdrop
        val fullScreenVideoTrack = if (callState.isVideoCall) {
            remoteVideoTrack ?: if (callState.isCameraPreviewOn) localVideoTrack else null
        } else null

        if (fullScreenVideoTrack != null && eglContext != null) {
            WebRtcVideoSurface(
                eglContext = eglContext,
                videoTrack = fullScreenVideoTrack,
                isMirrored = (remoteVideoTrack == null && callState.isFrontCamera),
                isOverlayMedia = false,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = callState.peerAvatar,
                contentDescription = callState.peerUsername,
                contentScale = ContentScale.Crop,
                colorFilter = if (callState.isVideoCall) activeFilterColorFilter else null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val subtleZoom = if (callState.isVideoCall) 1.04f + 0.02f * sin(wavePhase) else 1.15f
                        scaleX = subtleZoom
                        scaleY = subtleZoom
                    }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (callState.isVideoCall) {
                            listOf(
                                Color.Black.copy(alpha = 0.58f),
                                Color.Black.copy(alpha = if (fullScreenVideoTrack != null) 0.04f else 0.18f),
                                Color.Black.copy(alpha = if (fullScreenVideoTrack != null) 0.08f else 0.25f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        } else {
                            listOf(
                                Color(0xFF060916).copy(alpha = 0.88f),
                                Color(0xFF0E1329).copy(alpha = 0.84f),
                                Color(0xFF130B24).copy(alpha = 0.88f),
                                Color(0xFF05070F).copy(alpha = 0.95f)
                            )
                        }
                    )
                )
        )

        // Top Bar: Minimize to PiP + Real Connection Telemetry + Switch Voice/Video Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .liquidGlassPanel(cornerRadius = 16.dp, extraAlpha = 0.22f)
                    .clickable { setMinimized(true) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("call_minimize_pip_button")
            ) {
                Text(
                    text = "↙ PiP Mode",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .liquidGlassPanel(cornerRadius = 16.dp, extraAlpha = 0.22f)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (callState.connectionStatus == "CONNECTED") CloseFriendsGreen
                            else Color(0xFFFBBF24)
                        )
                )
                Text(
                    text = when (callState.connectionStatus) {
                        "CONNECTED" -> if (callState.isVideoCall) "🔒 WebRTC Live • HD" else "🔒 WebRTC Live • 48kHz"
                        "CONNECTING" -> "⚡ Connecting P2P..."
                        else -> "📡 Ringing @${callState.peerUsername}..."
                    },
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (callState.isVideoCall) CloseFriendsGreen.copy(alpha = 0.24f)
                        else VibeoPink.copy(alpha = 0.28f)
                    )
                    .border(
                        1.dp,
                        if (callState.isVideoCall) CloseFriendsGreen else VibeoPink,
                        RoundedCornerShape(16.dp)
                    )
                    .clickable(onClick = onToggleVideoMode)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .testTag("call_switch_mode_button")
            ) {
                Text(
                    text = if (callState.isVideoCall) "📞 Voice Mode" else "📹 Video Mode",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Caller Identity + Voice Call Sonar Rings & Live 24-Bar Spatial Waveform Visualizer
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 64.dp, start = 20.dp, end = 20.dp)
        ) {
            if (!callState.isVideoCall) {
                // Concentric Sonar Aura Pulse Rings around Peer Avatar in Voice Call
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(164.dp)
                ) {
                    val pulseActive = !callState.isMuted
                    if (pulseActive) {
                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .graphicsLayer {
                                    val s = 0.78f + sonarPulse * 0.34f
                                    scaleX = s
                                    scaleY = s
                                    alpha = (1f - sonarPulse).coerceIn(0f, 0.55f)
                                }
                                .clip(CircleShape)
                                .border(2.dp, CloseFriendsGreen, CircleShape)
                        )
                        val secondaryPulse = (sonarPulse + 0.5f) % 1f
                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .graphicsLayer {
                                    val s = 0.78f + secondaryPulse * 0.34f
                                    scaleX = s
                                    scaleY = s
                                    alpha = (1f - secondaryPulse).coerceIn(0f, 0.45f)
                                }
                                .clip(CircleShape)
                                .border(1.5.dp, VibeoPink, CircleShape)
                        )
                    }
                    AsyncImage(
                        model = callState.peerAvatar,
                        contentDescription = callState.peerUsername,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(108.dp)
                            .clip(CircleShape)
                            .border(3.dp, CloseFriendsGreen, CircleShape)
                    )
                }
            } else {
                // Compact Top Caller Pill in Video Call
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .liquidGlassPanel(cornerRadius = 22.dp, extraAlpha = 0.24f)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    AsyncImage(
                        model = callState.peerAvatar,
                        contentDescription = callState.peerUsername,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.8.dp, CloseFriendsGreen, CircleShape)
                    )
                    Column {
                        Text(
                            text = callState.peerFullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "@${callState.peerUsername} • HD Video • $formattedTimer",
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 11.5.sp,
                            color = CloseFriendsGreen
                        )
                    }
                }
            }

            if (!callState.isVideoCall) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = callState.peerFullName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "@${callState.peerUsername} • HD Audio (DTLS-SRTP) • $formattedTimer",
                    fontFamily = RobotoMonoFontFamily,
                    fontSize = 13.sp,
                    color = CloseFriendsGreen
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Live 24-Bar Spatial Voice Waveform Visualizer Card
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassPanel(cornerRadius = 24.dp, extraAlpha = 0.18f)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .testTag("call_voice_waveform_visualizer")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = if (callState.isMuted) HeartRed else CloseFriendsGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                callState.isMuted -> "🔇 Microphone Muted • Peer Audio Active"
                                callState.noiseSuppressionEnabled -> "🎙️ AI Krisp Voice Isolation ON • Crystal Clear"
                                else -> "🎙️ Standard Studio Voice Active"
                            },
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        val barCount = 24
                        val spacing = size.width / (barCount * 1.65f)
                        val barWidth = spacing * 0.95f
                        val totalWidth = barCount * (barWidth + spacing)
                        val startX = (size.width - totalWidth) / 2f
                        val micGain = liveMicLevel.coerceIn(0.25f, 1.15f)
                        for (i in 0 until barCount) {
                            val centerWeight = 1f - kotlin.math.abs(i - barCount / 2f) / (barCount / 2f)
                            val waveVal = if (callState.isMuted) {
                                0.14f + 0.06f * kotlin.math.abs(sin(wavePhase + i * 0.4f))
                            } else {
                                (0.18f + 0.78f * micGain * centerWeight * kotlin.math.abs(sin(wavePhase * 1.4f + i * 0.55f)))
                                    .coerceIn(0.16f, 1f)
                            }
                            val barHeight = size.height * waveVal
                            val x = startX + i * (barWidth + spacing)
                            val y = (size.height - barHeight) / 2f
                            drawRoundRect(
                                color = if (callState.isMuted) {
                                    Color.White.copy(alpha = 0.32f)
                                } else if (i % 3 == 0) {
                                    VibeoPink
                                } else {
                                    CloseFriendsGreen
                                },
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Voice Call Quick Feature Pills (Audio Output Route + AI Krisp Noise Suppression)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val routeLabel = when (callState.audioRoute) {
                            "EARPIECE" -> "👂 Handset Earpiece"
                            "BLUETOOTH" -> "🎧 Spatial Bluetooth"
                            else -> "🔊 Speakerphone HD"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                                .clickable(onClick = onCycleAudioRoute)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("call_audio_route_button")
                        ) {
                            Text(
                                text = routeLabel,
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (callState.noiseSuppressionEnabled) CloseFriendsGreen.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.10f)
                                )
                                .border(
                                    0.8.dp,
                                    if (callState.noiseSuppressionEnabled) CloseFriendsGreen else Color.White.copy(alpha = 0.24f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(onClick = onToggleNoiseSuppression)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("call_noise_suppression_button")
                        ) {
                            Text(
                                text = if (callState.noiseSuppressionEnabled) "✨ AI Krisp ON" else "✨ AI Krisp OFF",
                                color = if (callState.noiseSuppressionEnabled) CloseFriendsGreen else Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Live Screen Share Banner
            AnimatedVisibility(visible = callState.isScreenSharing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.28f)
                        .border(1.2.dp, VerifiedBlue, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("call_screen_share_banner")
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🖥️ Sharing Your Screen Live • 60 FPS",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "@${callState.peerUsername} can view your Vibeo Max feed in real time",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 10.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(HeartRed)
                            .clickable(onClick = onToggleScreenShare)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Stop",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // In-Call Co-Watch Reels Overlay Card
            AnimatedVisibility(visible = callState.isWatchPartyInCall) {
                val activeReel = reels.getOrNull(coWatchIndex % maxOf(1, reels.size))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .liquidGlassPanel(cornerRadius = 20.dp, extraAlpha = 0.28f)
                        .border(1.2.dp, Color(0xFFFBBF24), RoundedCornerShape(20.dp))
                        .padding(10.dp)
                        .testTag("call_watch_together_overlay")
                ) {
                    AsyncImage(
                        model = activeReel?.mediaUrls ?: callState.peerAvatar,
                        contentDescription = "Co-Watch Reel",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 64.dp, height = 84.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🍿 Co-Watching in Call",
                            color = Color(0xFFFBBF24),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = activeReel?.let { "@${it.creatorUsername}: ${it.caption}" }
                                ?: "Synced Reel Party with @${callState.peerUsername}",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFBBF24))
                                    .clickable { coWatchIndex += 1 }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("call_cowatch_next_button")
                            ) {
                                Text(
                                    text = "Next Reel ⏭",
                                    color = Color.Black,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .clickable(onClick = onToggleWatchParty)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Close",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Draggable Self-Camera Preview PiP Window in Video Call
        if (callState.isVideoCall) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 64.dp, end = 16.dp)
                    .offset { IntOffset(selfPreviewOffsetX.roundToInt(), selfPreviewOffsetY.roundToInt()) }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            selfPreviewOffsetX = (selfPreviewOffsetX + dragAmount.x).coerceIn(-620f, 40f)
                            selfPreviewOffsetY = (selfPreviewOffsetY + dragAmount.y).coerceIn(-40f, 880f)
                        }
                    }
                    .size(width = 112.dp, height = 160.dp)
                    .liquidGlassPanel(cornerRadius = 20.dp, extraAlpha = 0.25f)
                    .border(
                        width = 2.dp,
                        color = if (!callState.isMuted && callState.isCameraPreviewOn) CloseFriendsGreen else Color.White.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .testTag("call_self_preview_pip")
            ) {
                if (callState.isCameraPreviewOn) {
                    if (localVideoTrack != null && eglContext != null) {
                        WebRtcVideoSurface(
                            eglContext = eglContext,
                            videoTrack = localVideoTrack,
                            isMirrored = callState.isFrontCamera,
                            isOverlayMedia = true,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp))
                        )
                    } else {
                        AsyncImage(
                            model = userAvatarUrl,
                            contentDescription = "Your Camera",
                            contentScale = ContentScale.Crop,
                            colorFilter = activeFilterColorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp))
                                .graphicsLayer {
                                    scaleX = if (callState.isFrontCamera) 1f else -1f
                                }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (callState.isFrontCamera) "🤳 Front" else "📸 Rear HD",
                            color = Color.White,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onFlipCamera,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .testTag("call_flip_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlipCameraIos,
                            contentDescription = "Flip Camera",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideocamOff,
                            contentDescription = "Camera Off",
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Camera Off",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Animated Rising Emoji Burst Overlay
        AnimatedVisibility(
            visible = showEmojiBurst && callState.floatingEmojis.isNotEmpty(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier
                    .liquidGlassPanel(cornerRadius = 26.dp, extraAlpha = 0.28f)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("call_floating_emoji_burst"),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                callState.floatingEmojis.forEach { emoji ->
                    Text(text = emoji, fontSize = 30.sp)
                }
            }
        }

        // Bottom Controls Dock: Permission Banner (if missing) + Video Filter Strip + Secondary Studio Actions + Primary Call Controls
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 22.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!hasMicPermission || (callState.isVideoCall && !hasCameraPermission)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFBBF24))
                        .clickable {
                            val req = buildList {
                                add(Manifest.permission.RECORD_AUDIO)
                                if (callState.isVideoCall) add(Manifest.permission.CAMERA)
                            }.toTypedArray()
                            callPermLauncher.launch(req)
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("call_grant_permissions_button")
                ) {
                    Text(
                        text = if (callState.isVideoCall) "🎙️📹 Tap to Grant Camera & Mic Permission" else "🎙️ Tap to Grant Microphone Permission",
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            // Video Filter / Studio Lighting Selector Strip
            AnimatedVisibility(visible = callState.isVideoCall && showVideoFilterBar) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.26f)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("call_video_filter_strip"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val filterOptions = listOf("Original", "Cyberpunk", "Warm Sunset", "Teal & Orange", "Noir B&W")
                    items(filterOptions) { preset ->
                        val selected = callState.videoFilterPreset == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) VibeoPink else Color.White.copy(alpha = 0.14f))
                                .clickable { onSelectVideoFilter(preset) }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "✨ $preset",
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Secondary Studio Action Chips Row (Co-Watch, Screen Share, Flip Cam / Filters, Emoji Reactions)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 22.dp, extraAlpha = 0.22f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (callState.isWatchPartyInCall) Color(0xFFFBBF24)
                                else Color.White.copy(alpha = 0.14f)
                            )
                            .clickable(onClick = onToggleWatchParty)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("call_cowatch_button")
                    ) {
                        Text(
                            text = "🍿 Co-Watch",
                            color = if (callState.isWatchPartyInCall) Color.Black else Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (callState.isScreenSharing) VerifiedBlue
                                else Color.White.copy(alpha = 0.14f)
                            )
                            .clickable(onClick = onToggleScreenShare)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("call_screen_share_button")
                    ) {
                        Text(
                            text = if (callState.isScreenSharing) "🖥️ Sharing" else "🖥️ Share",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (callState.isVideoCall) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (showVideoFilterBar) VibeoPink else Color.White.copy(alpha = 0.14f)
                                )
                                .clickable { showVideoFilterBar = !showVideoFilterBar }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                .testTag("call_video_effects_button")
                        ) {
                            Text(
                                text = "✨ FX",
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("❤️", "🔥", "😂", "👏", "💯").forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 18.sp,
                            modifier = Modifier.clickable {
                                showEmojiBurst = true
                                onSendCallEmoji(emoji)
                            }
                        )
                    }
                }
            }

            // Main Primary Call Control Dock (Mute, Audio Route/Speaker, Video Mode/Camera, Flip, End Call)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 30.dp, extraAlpha = 0.28f)
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(if (callState.isMuted) HeartRed else Color.White.copy(alpha = 0.16f))
                        .testTag("call_mute_button")
                ) {
                    Icon(
                        imageVector = if (callState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mute",
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = onCycleAudioRoute,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(if (callState.isSpeakerOn) VerifiedBlue else Color.White.copy(alpha = 0.16f))
                        .testTag("call_speaker_button")
                ) {
                    Icon(
                        imageVector = when (callState.audioRoute) {
                            "BLUETOOTH" -> Icons.Default.Headphones
                            "EARPIECE" -> Icons.Default.PhoneInTalk
                            else -> Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = "Speaker / Audio Route",
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = if (callState.isVideoCall) onToggleCameraPreview else onToggleVideoMode,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !callState.isVideoCall -> Color.White.copy(alpha = 0.16f)
                                callState.isCameraPreviewOn -> Color.White.copy(alpha = 0.26f)
                                else -> HeartRed
                            }
                        )
                        .testTag("call_camera_toggle_button")
                ) {
                    Icon(
                        imageVector = if (!callState.isVideoCall || callState.isCameraPreviewOn) {
                            Icons.Default.Videocam
                        } else {
                            Icons.Default.VideocamOff
                        },
                        contentDescription = "Camera",
                        tint = Color.White
                    )
                }

                if (callState.isVideoCall) {
                    IconButton(
                        onClick = onFlipCamera,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlipCameraIos,
                            contentDescription = "Flip Camera",
                            tint = Color.White
                        )
                    }
                }

                IconButton(
                    onClick = { onEndCall(formattedTimer) },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(HeartRed)
                        .testTag("end_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "End Call",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
